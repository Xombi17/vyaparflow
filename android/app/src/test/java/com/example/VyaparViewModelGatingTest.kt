package com.example

import com.example.data.GuestDemoRepository
import com.example.data.JarvisConversationState
import com.example.data.JarvisPendingDraft
import com.example.data.JarvisPhase
import com.example.data.UiState
import com.example.data.VoiceActionType
import com.example.data.VoiceDialect
import com.example.data.VyaparAiEngine
import com.example.ui.VyaparViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VyaparViewModelGatingTest {

    private val testDispatcher = StandardTestDispatcher()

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
    }
}
