package com.example

import android.os.Build
import android.view.HapticFeedbackConstants
import com.example.data.AiExecutionMode
import com.example.data.CatalogDraft
import com.example.data.GuestDemoRepository
import com.example.data.JarvisConversationState
import com.example.data.JarvisPhase
import com.example.data.JarvisPendingDraft
import com.example.data.LedgerEntry
import com.example.data.OnDeviceVyaparAgent
import com.example.data.Product
import com.example.data.VoiceActionType
import com.example.data.VoiceDialect
import com.example.data.VyaparAiEngine
import com.example.data.isLowStock
import com.example.ui.components.VoiceHapticEvent
import com.example.ui.components.VyaparHaptics
import com.example.voice.SpeechEndpoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceDraftReviewTest {
    private val agent = OnDeviceVyaparAgent()

    @Test
    fun marathiConfirmationAndCancellationResolveActiveDraft() {
        val pending = JarvisConversationState(
            phase = JarvisPhase.AWAITING_CONFIRMATION,
            pendingDraft = JarvisPendingDraft(VoiceActionType.ADD_UDHAAR, partyName = "Sharmaji", amountInr = 1000.0)
        )
        fun turn(text: String, state: JarvisConversationState = pending) = agent.processTurn(
            text, VoiceDialect.MARATHI, state, emptyList(), emptyList(), emptyList()
        )
        assertTrue(turn("हो।").executeDraftNow)
        assertEquals(VoiceActionType.CANCELLED, turn("नको").result?.actionType)
        assertFalse(turn("हो", JarvisConversationState()).executeDraftNow)
    }

    @Test
    fun mixedLanguagePaymentQuestionUsesMatchingKhataEntry() {
        val transcript = "Sharma ji ने हजार रुपये भेज दिए कि नहीं?"
        val credit = LedgerEntry(id = "credit", partyName = "Sharmaji", entryType = "UDHAAR_GIVEN", amountInr = 1000.0, settled = false)
        val unrelated = credit.copy(id = "other", partyName = "Verma", settled = true)
        fun lookup(row: LedgerEntry) = agent.processTurn(
            transcript, VoiceDialect.HINDI, JarvisConversationState(), emptyList(), emptyList(), listOf(row, unrelated)
        )
        assertTrue(lookup(credit).result?.spokenReply.orEmpty().contains("baaki"))
        assertTrue(lookup(credit.copy(settled = true)).result?.spokenReply.orEmpty().contains("cleared"))
        assertFalse(lookup(credit).executeDraftNow)
    }

    @Test
    fun udhaarStatusQueryReturnsKhataSummaryWithoutClutter() {
        val credit = LedgerEntry(id = "credit", partyName = "Sharma ji", entryType = "UDHAAR_GIVEN", amountInr = 1000.0, settled = false)
        val queries = listOf(
            "I want to know the status about my udhar",
            "what is the status of my udhar",
            "tell me my udhar status",
            "udhar status",
            "how much udhar is pending",
            "total udhar",
            "udhar kitna baaki hai"
        )
        for (q in queries) {
            val outcome = agent.processTurn(q, VoiceDialect.ENGLISH_IN, JarvisConversationState(), emptyList(), emptyList(), listOf(credit))
            assertEquals(VoiceActionType.BUSINESS_QUERY, outcome.result?.actionType)
            assertEquals("KHATA", outcome.result?.engineBadge)
            assertTrue("Expected Udhaar Summary in: ${outcome.result?.summaryTitle}", outcome.result?.summaryTitle.orEmpty().contains("Udhaar"))
            assertTrue("Expected Udhaar balance in: ${outcome.result?.spokenReply}", outcome.result?.spokenReply.orEmpty().contains("1,000"))
            assertFalse("Should not mention sales in: ${outcome.result?.spokenReply}", outcome.result?.spokenReply.orEmpty().lowercase().contains("sales"))
            assertFalse("Should not mention low stock in: ${outcome.result?.spokenReply}", outcome.result?.spokenReply.orEmpty().lowercase().contains("low stock"))
            org.junit.Assert.assertNull(outcome.updatedDraft)
        }
    }

    @Test
    fun paymentStatusQuestionsDisambiguateWithoutAskingForSlots() {
        val credit = LedgerEntry(id = "credit", partyName = "Sharma ji", entryType = "UDHAAR_GIVEN", amountInr = 1000.0, settled = false)
        val questions = listOf(
            "has Sharma ji paid my udhar back or not?",
            "has Sharma ji paid my udhar back or not",
            "Sharma ji paid my udhar back or not",
            "did Sharma ji pay back my udhar",
            "Sharma ji has paid my udhar back or not",
            "check if Sharma ji paid my udhar"
        )
        for (q in questions) {
            val outcome = agent.processTurn(q, VoiceDialect.ENGLISH_IN, JarvisConversationState(), emptyList(), emptyList(), listOf(credit))
            assertEquals("Expected BUSINESS_QUERY for: $q", VoiceActionType.BUSINESS_QUERY, outcome.result?.actionType)
            assertEquals("KHATA", outcome.result?.engineBadge)
            assertTrue("Expected pending balance in: ${outcome.result?.spokenReply}", outcome.result?.spokenReply.orEmpty().contains("pending"))
            org.junit.Assert.assertNull("Draft must not be created for payment question", outcome.updatedDraft)
        }

        // When person is not in ledger
        val emptyOutcome = agent.processTurn("has Sharma ji paid my udhar back or not", VoiceDialect.ENGLISH_IN, JarvisConversationState(), emptyList(), emptyList(), emptyList())
        assertEquals(VoiceActionType.BUSINESS_QUERY, emptyOutcome.result?.actionType)
        assertEquals("KHATA", emptyOutcome.result?.engineBadge)
        assertTrue(emptyOutcome.result?.spokenReply.orEmpty().contains("no matching Udhaar"))
        org.junit.Assert.assertNull(emptyOutcome.updatedDraft)

        // When in AWAITING_INFO from prior turn, a payment question breaks out cleanly
        val hangingState = JarvisConversationState(
            phase = JarvisPhase.AWAITING_INFO,
            pendingDraft = JarvisPendingDraft(targetAction = VoiceActionType.ADD_UDHAAR, missingSlot = "partyName")
        )
        val breakout = agent.processTurn("has Sharma ji paid my udhar back or not", VoiceDialect.ENGLISH_IN, hangingState, emptyList(), emptyList(), listOf(credit))
        assertEquals(VoiceActionType.BUSINESS_QUERY, breakout.result?.actionType)
        assertEquals("KHATA", breakout.result?.engineBadge)
        org.junit.Assert.assertNull(breakout.updatedDraft)
    }

    @Test
    fun repeatedAddInTranscriptionDoesNotTreatPriceAsStock() {
        for (speech in listOf("add twenty cotton kurta at 200 rupees each", "add twenty cotton kurta as add 200 rupees each")) {
            val review = agent.processTurn(
                speech, VoiceDialect.ENGLISH_IN, JarvisConversationState(), emptyList(), emptyList(), emptyList()
            )
            val draft = requireNotNull(review.updatedDraft)
            assertEquals(JarvisPhase.AWAITING_CONFIRMATION, review.updatedPhase)
            assertEquals("cotton kurta", draft.productName.lowercase())
            assertEquals(20, draft.stockQty)
            assertEquals(200.0, draft.priceInr)
            assertFalse(review.executeDraftNow)
        }
    }

    @Test
    fun spokenQrOpensWithRequestedAmount() {
        for (transcript in listOf(
            "open five hundred rupees q r code",
            "पाँच सौ रुपये का क्यू आर कोड खोलो",
            "500 rupaye ka QR code banayein",
            "500 rupaye ka QR banayein"
        )) {
            val command = requireNotNull(
                agent.processTurn(transcript, VoiceDialect.HINDI, JarvisConversationState(), emptyList(), emptyList(), emptyList()).result
            )
            assertEquals(VoiceActionType.OPEN_UPI_QR, command.actionType)
            assertEquals(500.0, command.amountInr, 0.0)
        }
    }

    @Test
    fun udhaarQrFollowsTheConversationWithoutGuessingTheCustomer() {
        val first = com.example.data.LedgerEntry(id = "a", partyName = "Sharma Ji", entryType = "UDHAAR_GIVEN", amountInr = 150.25, settled = false)
        val ledger = listOf(first, first.copy(id = "b", amountInr = 200.0),
            first.copy(id = "c", amountInr = 30.0, settled = true), first.copy(id = "d", partyName = "Verma Ji"))
        fun turn(text: String, state: JarvisConversationState = JarvisConversationState()) =
            agent.processTurn(text, VoiceDialect.HINDI, state, emptyList(), emptyList(), ledger)

        for (question in listOf("kitna udhar baki hai", "कितना उधर बाकी है", "कितनी उधारी बाकी है?", "give me my udhaar balance")) {
            val total = turn(question).result
            assertEquals(question, "Pending Udhaar Summary", total?.summaryTitle)
            assertEquals("", total?.partyName)
            assertTrue(total?.summaryDetail.orEmpty().contains("500.50"))
        }
        for (question in listOf("Sharma ji ka udhaar kitna baaki hai?", "sharmaji ka kitna udhar baki hai", "शर्माजी का कितना उधार बाकी है", "sharmjji ka kitna udhar baki hai")) {
            val specific = turn(question).result
            assertEquals(question, "Sharma Ji", specific?.partyName)
            assertTrue(specific?.spokenReply.orEmpty().contains("350.25"))
            assertFalse(specific?.spokenReply.orEmpty().contains("Verma"))
        }
        for (question in listOf("Mishraji ka kitna udhar baki hai", "मिश्रा जी का कितना बकाया है?")) {
            val unknown = turn(question).result
            assertEquals("", unknown?.partyName)
            assertFalse(unknown?.spokenReply.orEmpty().contains("500"))
            assertTrue(unknown?.spokenReply.orEmpty().contains("poora naam"))
        }
        val ambiguousBalance = agent.processTurn("Sharna ji ka kitna baaki hai", VoiceDialect.HINDI,
            JarvisConversationState(), emptyList(), emptyList(), ledger + first.copy(id = "e", partyName = "Sharda Ji"))
        assertTrue(ambiguousBalance.result?.spokenReply.orEmpty().contains("poora naam"))
        val remembered = JarvisConversationState(recentUdhaarParty = turn("sharmaji ka kitna udhar baki hai").result?.partyName)

        for ((text, state, expected) in listOf(
            Triple("Sharmjji ke liye QR bana do", JarvisConversationState(), 350.25),
            Triple("Unke liye QR bana do", remembered, 350.25),
            Triple("unkeliye qr banao", remembered, 350.25),
            Triple("उनकेलिए क्यूआर बनाओ", remembered, 350.25),
            Triple("Sharma ji ke naam ka 125.75 rupaye ka QR code banayein", JarvisConversationState(), 125.75)
        )) {
            val review = turn(text, state)
            assertEquals(text, JarvisPhase.AWAITING_CONFIRMATION, review.updatedPhase)
            assertFalse(review.executeDraftNow)
            val draft = requireNotNull(review.updatedDraft)
            assertEquals("Sharma Ji", draft.partyName)
            assertEquals(expected, requireNotNull(draft.amountInr), 0.0)
            val pending = state.copy(phase = review.updatedPhase, pendingDraft = draft)
            val confirmed = turn("yes", pending)
            assertTrue(confirmed.executeDraftNow)
            assertEquals(VoiceActionType.OPEN_UPI_QR, confirmed.result?.actionType)
            assertEquals(expected, requireNotNull(confirmed.result).amountInr, 0.0)
            assertEquals(VoiceActionType.CANCELLED, turn("cancel", pending).result?.actionType)
        }

        val ask = turn("Unke liye QR bana do")
        assertEquals("partyName", ask.updatedDraft?.missingSlot)
        val waiting = JarvisConversationState(phase = ask.updatedPhase, pendingDraft = ask.updatedDraft)
        val payment = turn("has Sharma ji paid my udhar back or not", waiting)
        assertEquals(VoiceActionType.BUSINESS_QUERY, payment.result?.actionType)
        assertEquals("Sharma Ji", payment.result?.partyName)
        assertEquals(JarvisPhase.AWAITING_INFO, payment.updatedPhase)
        assertEquals(ask.updatedDraft, payment.updatedDraft)
        val named = turn("Sharma Ji", JarvisConversationState(phase = payment.updatedPhase, pendingDraft = payment.updatedDraft))
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, named.updatedPhase)
        assertEquals("partyName", turn("make QR for Unknown Person", remembered).updatedDraft?.missingSlot)
        val ambiguous = agent.processTurn("QR for Sharna Ji", VoiceDialect.HINDI, remembered, emptyList(), emptyList(),
            ledger + first.copy(id = "e", partyName = "Sharda Ji"))
        assertEquals("partyName", ambiguous.updatedDraft?.missingSlot)
        assertEquals(VoiceActionType.OPEN_UPI_QR, turn("open counter QR").result?.actionType)
        assertEquals(VoiceActionType.OPEN_BILL_SCANNER, turn("open supplier bill scanner").result?.actionType)
    }

    @Test
    fun hindiUdhaarWaitsForConfirmationWithCorrectCustomerAndAmount() {
        val outcome = agent.processTurn(
            "हजार रुपये शर्मा जी का उधार", VoiceDialect.HINDI, JarvisConversationState(),
            emptyList(), emptyList(), emptyList()
        )
        val draft = requireNotNull(outcome.updatedDraft)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, outcome.updatedPhase)
        assertEquals(VoiceActionType.ADD_UDHAAR, draft.targetAction)
        assertEquals("शर्मा जी", draft.partyName)
        assertEquals(1000.0, requireNotNull(draft.amountInr), 0.0)
        assertFalse(outcome.executeDraftNow)

        val pending = JarvisConversationState(phase = outcome.updatedPhase, pendingDraft = draft)
        for (phrase in listOf("हाँ।", "Ha likto", "हाँ लिख दो")) {
            assertTrue(agent.processTurn(phrase, VoiceDialect.HINDI, pending, emptyList(), emptyList(), emptyList()).executeDraftNow)
        }
        assertFalse(agent.processTurn("yes but wait", VoiceDialect.HINDI, pending, emptyList(), emptyList(), emptyList()).executeDraftNow)
    }

    @Test
    fun explicitUdhaarDoesNotFillCatalogPriceAndUnclearNameCanBeTyped() {
        val catalog = JarvisPendingDraft(VoiceActionType.ADD_PRODUCT, productName = "Cotton kurta", missingSlot = "priceInr")
        val active = JarvisConversationState(phase = JarvisPhase.AWAITING_INFO, pendingDraft = catalog)
        fun turn(text: String, state: JarvisConversationState) =
            agent.processTurn(text, VoiceDialect.HINDI, state, emptyList(), emptyList(), emptyList())

        assertEquals(VoiceActionType.ADD_UDHAAR, turn("give Sharma 500 rupees udhaar", JarvisConversationState()).updatedDraft?.targetAction)
        for (verb in listOf("add", "likh", "record")) {
            val draft = requireNotNull(turn("$verb Sharma ka udhaar 500", JarvisConversationState()).updatedDraft)
            assertEquals("Sharma", draft.partyName)
            assertEquals(500.0, requireNotNull(draft.amountInr), 0.0)
        }
        for (phrase in listOf("Dal Chand ka udhaar 500", "dal Sharma ka udhaar 500", "daal Sharma ka udhaar 500")) {
            val result = turn(phrase, JarvisConversationState())
            assertEquals(JarvisPhase.AWAITING_INFO, result.updatedPhase)
            assertEquals("partyName", result.updatedDraft?.missingSlot)
            assertEquals(500.0, requireNotNull(result.updatedDraft?.amountInr), 0.0)
            assertFalse(result.executeDraftNow)
            val followup = turn("Dal Chand", JarvisConversationState(phase = result.updatedPhase, pendingDraft = result.updatedDraft))
            assertEquals("Dal Chand", followup.updatedDraft?.partyName)
            assertEquals(JarvisPhase.AWAITING_CONFIRMATION, followup.updatedPhase)
        }
        val clean = turn("1000rs ka tanmay ke naam ka udhaar dalo", active)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, clean.updatedPhase)
        assertEquals(VoiceActionType.ADD_UDHAAR, clean.updatedDraft?.targetAction)
        assertEquals("Tanmay", clean.updatedDraft?.partyName)
        assertEquals(1000.0, requireNotNull(clean.updatedDraft?.amountInr), 0.0)
        assertFalse(clean.executeDraftNow)

        val unclear = turn("1000rs ka din mei ke naam ka udhaar dalo", active)
        assertEquals(JarvisPhase.AWAITING_INFO, unclear.updatedPhase)
        assertEquals("partyName", unclear.updatedDraft?.missingSlot)
        val waiting = JarvisConversationState(phase = unclear.updatedPhase, pendingDraft = unclear.updatedDraft)
        assertEquals("partyName", turn("din mei", waiting).updatedDraft?.missingSlot)
        val corrected = turn("Tanmay", waiting)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, corrected.updatedPhase)
        assertEquals("Tanmay", corrected.updatedDraft?.partyName)
        assertEquals(1000.0, requireNotNull(corrected.updatedDraft?.amountInr), 0.0)
        assertFalse(corrected.executeDraftNow)
    }

    @Test
    fun recorderEndsAfterTrailingSilenceWithoutEndingDuringShortPauses() {
        val endpoint = SpeechEndpoint()
        assertFalse(endpoint.observe(8_000, voiced = false))
        assertFalse(endpoint.observe(3_200, voiced = true))
        assertFalse(endpoint.observe(14_400, voiced = false))
        assertFalse(endpoint.observe(1_600, voiced = true))
        assertFalse(endpoint.observe(14_400, voiced = false))
        assertTrue(endpoint.observe(1_600, voiced = false))
        assertTrue(endpoint.hasSpeech)
        val empty = SpeechEndpoint()
        assertTrue(empty.observe(80_000, voiced = false))
        assertFalse(empty.hasSpeech)
    }
    @Test
    fun cloudModeStillRoutesKnownQrThroughLocalCommandParser() = runBlocking {
        val response = VyaparAiEngine().interpretJarvisTurn(
            "open five hundred rupees q r code", VoiceDialect.ENGLISH_IN, AiExecutionMode.CLOUD_GEMINI,
            JarvisConversationState(), emptyList(), emptyList(), emptyList()
        ).getOrThrow()
        assertEquals(VoiceActionType.OPEN_UPI_QR, response.result.actionType)
        assertEquals(500.0, response.result.amountInr, 0.0)
    }

    @Test
    fun unknownOfflineCommandReturnsAnErrorInsteadOfBusinessIntelligence() = runBlocking {
        val outcome = VyaparAiEngine().interpretJarvisTurn(
            "purple moon balloon", VoiceDialect.ENGLISH_IN, AiExecutionMode.OFFLINE_ONLY,
            JarvisConversationState(), emptyList(), emptyList(), emptyList()
        )
        assertTrue(outcome.isFailure)
        assertTrue(outcome.exceptionOrNull()?.message.orEmpty().startsWith("Command not recognized."))
    }

    @Test
    fun sampleUtteranceBecomesEditableDraft() {
        val outcome = agent.processTurn(
            transcript = "Add 20 cotton kurtas at ₹800 each.",
            dialect = VoiceDialect.ENGLISH_IN,
            currentState = JarvisConversationState(),
            products = emptyList(),
            orders = emptyList(),
            ledger = emptyList()
        )
        val draft = requireNotNull(outcome.updatedDraft)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, outcome.updatedPhase)
        assertEquals("cotton kurtas", draft.productName.lowercase())
        assertEquals(800.0, requireNotNull(draft.priceInr), 0.0)
        assertEquals(20, draft.stockQty)
    }

    @Test
    fun shrutiMixedScriptTranscriptBecomesEditableDraft() {
        val outcome = agent.processTurn(
            transcript = "add cotton kurta आठ सौ पचास रुपये बीस पीस",
            dialect = VoiceDialect.HINDI,
            currentState = JarvisConversationState(),
            products = emptyList(),
            orders = emptyList(),
            ledger = emptyList()
        )
        val draft = requireNotNull(outcome.updatedDraft)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, outcome.updatedPhase)
        assertEquals("cotton kurta", draft.productName.lowercase())
        assertEquals(850.0, requireNotNull(draft.priceInr), 0.0)
        assertEquals(20, draft.stockQty)
        assertFalse(outcome.executeDraftNow)
    }

    @Test
    fun hinglishSpokenNumberListingExtractsNameRegionalPriceAndStock() {
        val outcome = agent.processTurn(
            transcript = "Lal Sambalpuri saree aath sau pachas rupaye bees piece",
            dialect = VoiceDialect.HINDI,
            currentState = JarvisConversationState(),
            products = emptyList(),
            orders = emptyList(),
            ledger = emptyList()
        )
        val draft = requireNotNull(outcome.updatedDraft)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, outcome.updatedPhase)
        assertEquals("Lal Sambalpuri Saree", draft.productName)
        assertEquals("लाल संबलपुरी साड़ी", draft.nameRegional)
        assertEquals(850.0, requireNotNull(draft.priceInr), 0.0)
        assertEquals(20, draft.stockQty)
        assertEquals("5007", draft.hsnCode)
    }

    @Test
    fun midReviewVoiceCorrectionsUpdateDraftInPlace() {
        val initialOutcome = agent.processTurn(
            transcript = "Lal Sambalpuri saree aath sau pachas rupaye bees piece",
            dialect = VoiceDialect.HINDI,
            currentState = JarvisConversationState(),
            products = emptyList(),
            orders = emptyList(),
            ledger = emptyList()
        )
        val initialState = JarvisConversationState(
            phase = initialOutcome.updatedPhase,
            pendingDraft = initialOutcome.updatedDraft
        )

        val priceCorrected = agent.processTurn(
            transcript = "daam aath sau kar do",
            dialect = VoiceDialect.HINDI,
            currentState = initialState,
            products = emptyList(),
            orders = emptyList(),
            ledger = emptyList()
        )
        val priceDraft = requireNotNull(priceCorrected.updatedDraft)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, priceCorrected.updatedPhase)
        assertEquals(800.0, requireNotNull(priceDraft.priceInr), 0.0)
        assertEquals(20, priceDraft.stockQty)

        val stockCorrected = agent.processTurn(
            transcript = "stock pachis",
            dialect = VoiceDialect.HINDI,
            currentState = JarvisConversationState(
                phase = priceCorrected.updatedPhase,
                pendingDraft = priceDraft
            ),
            products = emptyList(),
            orders = emptyList(),
            ledger = emptyList()
        )
        val stockDraft = requireNotNull(stockCorrected.updatedDraft)
        assertEquals(25, stockDraft.stockQty)
        assertEquals(800.0, requireNotNull(stockDraft.priceInr), 0.0)

        val nameCorrected = agent.processTurn(
            transcript = "name Banarasi Saree",
            dialect = VoiceDialect.HINDI,
            currentState = JarvisConversationState(
                phase = stockCorrected.updatedPhase,
                pendingDraft = stockDraft
            ),
            products = emptyList(),
            orders = emptyList(),
            ledger = emptyList()
        )
        val nameDraft = requireNotNull(nameCorrected.updatedDraft)
        assertEquals("Banarasi Saree", nameDraft.productName)
        assertEquals(25, nameDraft.stockQty)
    }

    @Test
    fun dialectMapsHinglishToHindi() {
        assertEquals(VoiceDialect.HINDI, VoiceDialect.fromLocaleTag("hinglish"))
        assertEquals(VoiceDialect.HINDI, VoiceDialect.fromLocaleTag("Hinglish"))
        assertEquals(VoiceDialect.HINDI, VoiceDialect.fromLocaleTag("hi-IN"))
    }

    @Test
    fun productLowStockRespectsThresholdBoundary() {
        val atThreshold = Product(id = "p1", stockQty = 5L, lowStockThreshold = 5L)
        val aboveThreshold = Product(id = "p2", stockQty = 6L, lowStockThreshold = 5L)
        val customThreshold = Product(id = "p3", stockQty = 8L, lowStockThreshold = 10L)

        assertTrue(atThreshold.isLowStock())
        assertFalse(aboveThreshold.isLowStock())
        assertTrue(customThreshold.isLowStock())
    }

    @Test
    fun guestDemoAddProductWithStableDocumentIdIsIdempotent() = runBlocking {
        val repo = GuestDemoRepository()
        val initialCount = repo.observeProducts(GuestDemoRepository.GUEST_UID).first().size

        val draft1 = CatalogDraft(
            nameEnglish = "Lal Sambalpuri Saree",
            nameRegional = "लाल संबलपुरी साड़ी",
            category = "Handloom & Apparel",
            priceInr = 850.0,
            stockQty = 20,
            lowStockThreshold = 5,
            unit = "piece",
            variants = emptyList(),
            hsnCode = "5007",
            gstRatePercent = 5,
            seoDescriptionEn = "Handwoven saree",
            seoDescriptionRegional = "हैंडलूम साड़ी",
            photoQualityFeedback = "",
            spokenConfirmation = ""
        )
        val draft2 = draft1.copy(priceInr = 800.0, stockQty = 25)

        val firstId = repo.addProduct(
            userId = GuestDemoRepository.GUEST_UID,
            draft = draft1,
            ondcPublished = true,
            whatsappPublished = true,
            photoThumbnailBase64 = null,
            documentId = "vf_test_01"
        ).getOrThrow()

        val secondId = repo.addProduct(
            userId = GuestDemoRepository.GUEST_UID,
            draft = draft2,
            ondcPublished = true,
            whatsappPublished = true,
            photoThumbnailBase64 = null,
            documentId = "vf_test_01"
        ).getOrThrow()

        val productsAfter = repo.observeProducts(GuestDemoRepository.GUEST_UID).first()
        val matching = productsAfter.filter { it.id == "vf_test_01" }

        assertEquals("vf_test_01", firstId)
        assertEquals("vf_test_01", secondId)
        assertEquals(initialCount + 1, productsAfter.size)
        assertEquals(1, matching.size)
        assertEquals(800.0, matching.first().priceInr, 0.0)
        assertEquals(25L, matching.first().stockQty)
        assertEquals(5L, matching.first().lowStockThreshold)
    }

    @Test
    fun voiceHapticsResolveDistinctConstantsAcrossAndroidVersions() {
        // Android 14+ (API 34+)
        assertEquals(
            HapticFeedbackConstants.TOGGLE_ON,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.START, Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        )
        assertEquals(
            HapticFeedbackConstants.TOGGLE_OFF,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.PAUSE, Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        )
        assertEquals(
            HapticFeedbackConstants.CONFIRM,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.COMPLETE, Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        )
        assertEquals(
            HapticFeedbackConstants.REJECT,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.REJECT, Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        )

        // Android 11–13 (API 30–33)
        assertEquals(
            HapticFeedbackConstants.GESTURE_START,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.START, Build.VERSION_CODES.R)
        )
        assertEquals(
            HapticFeedbackConstants.GESTURE_END,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.PAUSE, Build.VERSION_CODES.R)
        )
        assertEquals(
            HapticFeedbackConstants.CONFIRM,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.COMPLETE, Build.VERSION_CODES.R)
        )
        assertEquals(
            HapticFeedbackConstants.REJECT,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.REJECT, Build.VERSION_CODES.R)
        )

        // Mid-range legacy Android (< API 30, e.g. API 26)
        assertEquals(
            HapticFeedbackConstants.VIRTUAL_KEY,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.START, Build.VERSION_CODES.O)
        )
        assertEquals(
            HapticFeedbackConstants.CLOCK_TICK,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.PAUSE, Build.VERSION_CODES.O)
        )
        assertEquals(
            HapticFeedbackConstants.CONTEXT_CLICK,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.COMPLETE, Build.VERSION_CODES.O)
        )
        assertEquals(
            HapticFeedbackConstants.LONG_PRESS,
            VyaparHaptics.resolveVoiceHapticConstant(VoiceHapticEvent.REJECT, Build.VERSION_CODES.O)
        )
    }

    @Test
    fun devanagariQrExtractsPartyAndAmount() {
        val ledger = listOf(
            com.example.data.LedgerEntry(
                id = "sharma_udhaar_1",
                partyName = "Sharma Ji",
                entryType = "UDHAAR_GIVEN",
                amountInr = 350.0,
                settled = false
            )
        )
        // Devanagari numerals: ५०० रुपये का क्यूआर कोड खोलो -> ₹500
        val cmdAmount = requireNotNull(
            agent.processTurn(
                "५०० रुपये का क्यूआर कोड खोलो",
                VoiceDialect.HINDI,
                JarvisConversationState(),
                emptyList(),
                emptyList(),
                ledger
            ).result
        )
        assertEquals(VoiceActionType.OPEN_UPI_QR, cmdAmount.actionType)
        assertEquals(500.0, cmdAmount.amountInr, 0.0)

        // Devanagari party: शर्मा जी के नाम का क्यूआर कोड बनाएं
        val review = agent.processTurn(
            "शर्मा जी के नाम का क्यूआर कोड बनाएं",
            VoiceDialect.HINDI,
            JarvisConversationState(),
            emptyList(),
            emptyList(),
            ledger
        )
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, review.updatedPhase)
        assertFalse(review.executeDraftNow)
        val draft = requireNotNull(review.updatedDraft)
        assertEquals(VoiceActionType.OPEN_UPI_QR, draft.targetAction)
        assertEquals("Sharma Ji", draft.partyName)
        assertEquals(350.0, requireNotNull(draft.amountInr), 0.0)
    }

    @Test
    fun phoneticSpeechRecognitionAddProductDraft() {
        val outcome = agent.processTurn(
            transcript = "एड 20 कॉटन कुर्तस एट 800 रीच",
            dialect = VoiceDialect.HINDI,
            currentState = JarvisConversationState(),
            products = emptyList(),
            orders = emptyList(),
            ledger = emptyList()
        )
        val draft = requireNotNull(outcome.updatedDraft)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, outcome.updatedPhase)
        assertEquals("cotton kurtas", draft.productName.lowercase())
        assertEquals(800.0, requireNotNull(draft.priceInr), 0.0)
        assertEquals(20, draft.stockQty)
        assertFalse(outcome.executeDraftNow)
    }

    @Test
    fun cactusNeedleArtifactManifestValid() {
        assertEquals("needle3.cact", com.example.voice.NeedleArtifactManifest.MODEL_NAME)
        assertEquals(35_335_380L, com.example.voice.NeedleArtifactManifest.MODEL_BYTES)
        val bridge = com.example.voice.CactusShrutiNativeBridge()
        // In JVM unit test sandbox without ARM64 JNI
        assertFalse(bridge.hasTextModel())
    }

    @Test
    fun phoneticMisrecognizedQrIntentDispatchesOpenQr() {
        val ledger = listOf(
            LedgerEntry(
                id = "sharma_udhaar",
                partyName = "Sharma Ji",
                entryType = "UDHAAR_GIVEN",
                amountInr = 850.0,
                settled = false
            )
        )
        // User's exact spoken transcript from Android Speech-to-Text:
        val outcome = agent.processTurn(
            transcript = "eight fifty rupees ke sharma ji ke naam ka ki ओर गुड़ बनाओ",
            dialect = VoiceDialect.HINDI,
            currentState = JarvisConversationState(),
            products = emptyList(),
            orders = emptyList(),
            ledger = ledger
        )
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, outcome.updatedPhase)
        val draft = requireNotNull(outcome.updatedDraft)
        assertEquals(VoiceActionType.OPEN_UPI_QR, draft.targetAction)
        assertEquals(850.0, requireNotNull(draft.amountInr), 0.0)
        assertEquals("Sharma Ji", draft.partyName)

        // Also test: "Sharma ji ke udhaar ka QR code banao"
        val udhaarQrOutcome = agent.processTurn(
            transcript = "Sharma ji ke udhaar ka QR code banao",
            dialect = VoiceDialect.HINDI,
            currentState = JarvisConversationState(),
            products = emptyList(),
            orders = emptyList(),
            ledger = ledger
        )
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, udhaarQrOutcome.updatedPhase)
        val udhaarDraft = requireNotNull(udhaarQrOutcome.updatedDraft)
        assertEquals(VoiceActionType.OPEN_UPI_QR, udhaarDraft.targetAction)
        assertEquals(850.0, requireNotNull(udhaarDraft.amountInr), 0.0)
        assertEquals("Sharma Ji", udhaarDraft.partyName)
    }
}
