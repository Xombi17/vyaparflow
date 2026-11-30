package com.example

import com.example.data.GuestDemoRepository
import com.example.data.AiExecutionMode
import com.example.data.JarvisConversationState
import com.example.data.JarvisPendingDraft
import com.example.data.JarvisPhase
import com.example.data.LedgerEntry
import com.example.data.OnDeviceVyaparAgent
import com.example.data.UiState
import com.example.data.VoiceActionType
import com.example.data.VoiceDialect
import com.example.data.VyaparAiEngine
import com.example.ui.VyaparViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VyaparViewModelGatingTest {

    private val testDispatcher = StandardTestDispatcher()

    @Test
    fun geminiProposalIsReviewedAndMissingStockIsRequested() {
        val engine = VyaparAiEngine()
        val proposal = JSONObject().put("productName", "Cotton kurta").put("priceInr", 200)
        fun review() = engine.reviewCloudCommand(
            VoiceActionType.ADD_PRODUCT, proposal, VoiceDialect.ENGLISH_IN, emptyList(), emptyList(), emptyList()
        ).getOrThrow()
        assertEquals("stockQty", review().updatedDraft?.missingSlot)
        proposal.put("quantity", 20)
        val complete = review()
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, complete.updatedPhase)
        assertEquals(20, complete.updatedDraft?.stockQty)
        assertEquals(200.0, complete.updatedDraft?.priceInr)
        assertFalse(complete.executeDraftNow)
    }

    @Test
    fun paymentLookupMatchesMarathiScriptAgainstLatinLedgerName() {
        val entry = LedgerEntry(partyName = "Sharmaji", entryType = "UDHAAR_GIVEN", amountInr = 1000.0, settled = false)
        val lookup = OnDeviceVyaparAgent().answerPaymentStatus("शर्मा जी", 1000.0, VoiceDialect.ENGLISH_IN, listOf(entry))
        assertTrue(lookup.result?.spokenReply.orEmpty().contains("pending"))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun signedInModeDisablesSimulationsAndEmitsNotice() = runTest {
        val repo = GuestDemoRepository()
        val viewModel = VyaparViewModel(
            repository = repo,
            aiEngine = VyaparAiEngine(),
            currentUserId = GuestDemoRepository.GUEST_UID,
            defaultOwnerName = "Test Merchant",
            isGuestDemo = false
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.productsState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.ordersState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.ledgerState.collect {}
        }
        testDispatcher.scheduler.advanceUntilIdle()

        val initialOrders = (viewModel.ordersState.value as? UiState.Success)?.data.orEmpty().size
        val initialLedger = (viewModel.ledgerState.value as? UiState.Success)?.data.orEmpty().size

        // 1. simulateStageOrder
        viewModel.simulateStageOrder()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(VyaparViewModel.GUEST_ONLY_SIMULATOR_NOTICE, viewModel.statusBanner.value)
        val ordersAfterSimOrder = (viewModel.ordersState.value as? UiState.Success)?.data.orEmpty().size
        assertEquals(initialOrders, ordersAfterSimOrder)

        // 2. simulateStageUpiUdhaarReceived
        viewModel.simulateStageUpiUdhaarReceived()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(VyaparViewModel.GUEST_ONLY_SIMULATOR_NOTICE, viewModel.statusBanner.value)
        val ledgerAfterSimUdhaar = (viewModel.ledgerState.value as? UiState.Success)?.data.orEmpty().size
        assertEquals(initialLedger, ledgerAfterSimUdhaar)

        // 3. handleExternalDeepLinkPayment
        viewModel.handleExternalDeepLinkPayment(typeRaw = "upi", partyRaw = "Ramesh", amountRaw = 500.0)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(VyaparViewModel.GUEST_ONLY_SIMULATOR_NOTICE, viewModel.statusBanner.value)
        val ledgerAfterDeepLink = (viewModel.ledgerState.value as? UiState.Success)?.data.orEmpty().size
        assertEquals(initialLedger, ledgerAfterDeepLink)
    }

    @Test
    fun guestModePermitsSimulations() = runTest {
        val repo = GuestDemoRepository()
        val viewModel = VyaparViewModel(
            repository = repo,
            aiEngine = VyaparAiEngine(),
            currentUserId = GuestDemoRepository.GUEST_UID,
            defaultOwnerName = "Ananya Deshmukh",
            isGuestDemo = true
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.productsState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.ordersState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.ledgerState.collect {}
        }
        testDispatcher.scheduler.advanceUntilIdle()

        val initialOrders = (viewModel.ordersState.value as? UiState.Success)?.data.orEmpty().size
        assertTrue("Initial orders should be loaded", initialOrders > 0)

        viewModel.simulateStageOrder()
        testDispatcher.scheduler.advanceUntilIdle()

        val ordersAfterSimOrder = (viewModel.ordersState.value as? UiState.Success)?.data.orEmpty().size
        assertTrue(ordersAfterSimOrder > initialOrders)
    }

    @Test
    fun microphonePromptArmsConfirmationAndSpokenYesSavesGuestCredit() = runTest {
        val repository = GuestDemoRepository()
        val user = GuestDemoRepository.GUEST_UID
        val viewModel = VyaparViewModel(repository, VyaparAiEngine(), user, "Test Merchant", isGuestDemo = true)
        val original = repository.observeLedger(user).first()
        viewModel.setDeviceOnline(false)
        viewModel.executeVoiceCommand("सौ रुपये शर्मा जी का उधार", fromMic = true)
        val prompt = viewModel.spokenEvent.filterNotNull().first()
        assertTrue(prompt.listenAfter)
        assertEquals(original.size, repository.observeLedger(user).first().size)
        viewModel.consumeSpokenEvent(prompt.id)
        viewModel.executeVoiceCommand("Ha likto", fromMic = true)
        val saved = viewModel.voiceSaveState.filterNotNull().first()
        assertEquals(com.example.ui.VoiceDraftSyncStatus.SAVED, saved.status)
        val updated = repository.observeLedger(user).first()
        assertEquals(original.size + 1, updated.size)
        assertTrue(updated.any { it.id !in original.map { entry -> entry.id } && it.partyName == "शर्मा जी" && it.amountInr == 100.0 })
        assertFalse(requireNotNull(viewModel.spokenEvent.value).listenAfter)
    }

    @Test
    fun offlineGuestTranscriptOpensQrWithSpokenAmount() = runTest {
        val viewModel = VyaparViewModel(
            repository = GuestDemoRepository(),
            aiEngine = VyaparAiEngine(),
            currentUserId = GuestDemoRepository.GUEST_UID,
            defaultOwnerName = "Test Merchant",
            isGuestDemo = true
        )
        viewModel.setDeviceOnline(false)
        viewModel.executeVoiceCommand("open five hundred rupees q r code")
        val request = viewModel.upiQrLaunchRequest.filterNotNull().first()
        assertEquals(500.0, request.second, 0.0)
    }

    @Test
    fun offlineUdhaarFollowupRemembersPartyWithoutWritingLedger() = runTest {
        val repository = GuestDemoRepository()
        val user = GuestDemoRepository.GUEST_UID
        val viewModel = VyaparViewModel(repository, VyaparAiEngine(), user, "Test Merchant", isGuestDemo = true)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.ledgerState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()
        val original = repository.observeLedger(user).first()
        val due = original.filter { it.partyName == "Suresh Textiles" && it.entryType == "UDHAAR_GIVEN" && !it.settled }
            .sumOf { it.amountInr }
        assertTrue(due > 0)
        viewModel.setDeviceOnline(false)
        suspend fun say(text: String) {
            viewModel.executeVoiceCommand(text)
            viewModel.processingVoice.first { !it }
        }
        say("kitna udhar baki hai")
        say("Suresh Textiles ka kitna udhar baki hai")
        assertEquals("Suresh Textiles", viewModel.jarvisState.value.recentUdhaarParty)
        say("unkeliye qr banao")
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, viewModel.jarvisState.value.phase)
        assertEquals(null, viewModel.upiQrLaunchRequest.value)
        viewModel.confirmJarvisPendingAction()
        val request = requireNotNull(viewModel.upiQrLaunchRequest.value)
        assertEquals(due, request.second, 0.0)
        assertEquals("Suresh Textiles", request.third)
        assertEquals(original, repository.observeLedger(user).first())
        assertEquals(null, viewModel.voiceSaveState.value)

        say("Suresh Textiles ka udhaar kitna baaki hai?")
        viewModel.cancelJarvisSession()
        say("Unke liye QR bana do")
        assertEquals("partyName", viewModel.jarvisState.value.pendingDraft?.missingSlot)
        viewModel.confirmJarvisPendingAction()
        assertEquals(request, viewModel.upiQrLaunchRequest.value)
    }

    @Test
    fun clearedSessionDoesNotRestoreConversationAfterSave() = runTest {
        val guest = GuestDemoRepository()
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        val entered = kotlinx.coroutines.CompletableDeferred<Unit>()
        val repo = object : com.example.data.VyaparDataSource by guest {
            override suspend fun addProduct(userId: String, draft: com.example.data.CatalogDraft, ondcPublished: Boolean,
                whatsappPublished: Boolean, photoThumbnailBase64: String?, documentId: String?): Result<String> {
                entered.complete(Unit)
                gate.await()
                return guest.addProduct(userId, draft, ondcPublished, whatsappPublished, photoThumbnailBase64, documentId)
            }
        }
        val vm = VyaparViewModel(repo, VyaparAiEngine(), GuestDemoRepository.GUEST_UID, "Test", isGuestDemo = true)
        vm.setJarvisStateForTesting(JarvisConversationState(phase = JarvisPhase.AWAITING_CONFIRMATION,
            pendingDraft = JarvisPendingDraft(targetAction = VoiceActionType.ADD_PRODUCT, productName = "Test item", priceInr = 100.0, stockQty = 3)))
        vm.confirmJarvisPendingAction()
        entered.await()
        vm.cancelJarvisSession()
        gate.complete(Unit)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(JarvisPhase.IDLE, vm.jarvisState.value.phase)
        assertTrue(vm.jarvisState.value.turns.isEmpty())
        assertEquals(null, vm.spokenEvent.value)
        assertFalse(vm.processingVoice.value)
        assertNotNull(vm.voiceSaveState.value)
    }

    @Test
    fun rapidDoubleTapConfirmIgnoresSecondCallWhileProcessing() = runTest {
        val repo = GuestDemoRepository()
        val viewModel = VyaparViewModel(
            repository = repo,
            aiEngine = VyaparAiEngine(),
            currentUserId = GuestDemoRepository.GUEST_UID,
            defaultOwnerName = "Test Merchant",
            isGuestDemo = true
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.productsState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.ordersState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.ledgerState.collect {}
        }
        testDispatcher.scheduler.advanceUntilIdle()

        val draft = JarvisPendingDraft(
            targetAction = VoiceActionType.ADD_PRODUCT,
            productName = "Lal Sambalpuri Saree",
            nameRegional = "लाल संबलपुरी साड़ी",
            priceInr = 850.0,
            stockQty = 20,
            unit = "piece",
            hsnCode = "5007",
            gstRatePercent = 5
        )
        viewModel.setJarvisStateForTesting(
            JarvisConversationState(
                phase = JarvisPhase.AWAITING_CONFIRMATION,
                pendingDraft = draft,
                confirmationSummary = "Publish Lal Sambalpuri Saree • ₹850 / piece • Stock: 20 • HSN 5007 (5% GST)"
            )
        )

        val pending = viewModel.jarvisState.value.pendingDraft
        assertNotNull("Expected pending draft", pending)
        assertEquals(JarvisPhase.AWAITING_CONFIRMATION, viewModel.jarvisState.value.phase)

        val initialProductCount = (viewModel.productsState.value as? UiState.Success)?.data.orEmpty().size
        viewModel.setAiMode(AiExecutionMode.CLOUD_GEMINI)
        assertEquals(AiExecutionMode.CLOUD_GEMINI, viewModel.voiceCommandMode)
        viewModel.toggleSimulateAirplaneMode(true)
        assertEquals(AiExecutionMode.OFFLINE_ONLY, viewModel.voiceCommandMode)

        // First confirm sets _processingVoice to true
        viewModel.confirmJarvisPendingAction()
        assertTrue(viewModel.processingVoice.value)

        // Immediate second tap while processingVoice is true is ignored
        viewModel.confirmJarvisPendingAction()

        // Advance to complete the coroutine
        testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.processingVoice.value)

        val finalProductCount = (viewModel.productsState.value as? UiState.Success)?.data.orEmpty().size
        assertEquals("Only one product should be added despite double-tap", initialProductCount + 1, finalProductCount)
        assertTrue(viewModel.offlineQueue.value.isEmpty())
        val reply = requireNotNull(viewModel.spokenEvent.value)
        viewModel.consumeSpokenEvent(reply.id)
        assertEquals(null, viewModel.spokenEvent.value)
        viewModel.toggleSimulateAirplaneMode(false)
        assertEquals(AiExecutionMode.CLOUD_GEMINI, viewModel.voiceCommandMode)
    }
}
