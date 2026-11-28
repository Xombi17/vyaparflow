package com.example

import android.os.Build
import android.view.HapticFeedbackConstants
import com.example.data.AiExecutionMode
import com.example.data.CatalogDraft
import com.example.data.GuestDemoRepository
import com.example.data.JarvisConversationState
import com.example.data.JarvisPhase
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
    fun spokenQrOpensWithRequestedAmount() {
        for (transcript in listOf("open five hundred rupees q r code", "पाँच सौ रुपये का क्यू आर कोड खोलो")) {
            val command = requireNotNull(
                agent.processTurn(transcript, VoiceDialect.HINDI, JarvisConversationState(), emptyList(), emptyList(), emptyList()).result
            )
            assertEquals(VoiceActionType.OPEN_UPI_QR, command.actionType)
            assertEquals(500.0, command.amountInr, 0.0)
        }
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
}
