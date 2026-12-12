package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiExecutionMode
import com.example.data.CatalogDraft
import com.example.data.GstCalculator
import com.example.data.JarvisChatTurn
import com.example.data.JarvisConversationState
import com.example.data.JarvisPendingDraft
import com.example.data.JarvisPhase
import com.example.data.LedgerEntry
import com.example.data.MerchantProfile
import com.example.data.NotificationCategory
import com.example.data.OfflineQueuedAction
import com.example.data.Order
import com.example.data.Product
import com.example.data.isLowStock
import com.example.data.ScheduledRemoteEvent
import com.example.data.SupplierBillDraft
import com.example.data.UiState
import com.example.data.VoiceActionType
import com.example.data.VoiceCommandResult
import com.example.data.VoiceDialect
import com.example.data.VyaparAiEngine
import com.example.data.VyaparDataSource
import com.example.data.VyaparNotificationItem
import com.example.ui.components.AlertBannerCategory
import com.example.ui.components.LiveAlertBannerState
import com.example.util.GstInvoicePdfGenerator
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "VyaparViewModel"
private const val STOP_TIMEOUT_MS = 5000L

@Immutable
data class SpokenEvent(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val listenAfter: Boolean = false
)

@Immutable
data class BusinessMetrics(
    val totalSalesInr: Double = 0.0,
    val totalExpensesInr: Double = 0.0,
    val netProfitInr: Double = 0.0,
    val pendingUdhaarInr: Double = 0.0,
    val totalGstCollectedInr: Double = 0.0,
    val inputTaxCreditInr: Double = 0.0,
    val netGstPayableInr: Double = 0.0,
    val newOrdersCount: Int = 0,
    val lowStockCount: Int = 0,
    val publishedSkuCount: Int = 0,
    val ocenCreditScore: Int = 620,
    val ocenEligibleLimitInr: Double = 25000.0
)

@Immutable
data class VoiceExecutionFeedItem(
    val id: Long = System.currentTimeMillis(),
    val transcript: String,
    val result: VoiceCommandResult,
    val executionBadge: String
)

enum class VoiceDraftSyncStatus {
    SAVED,
    WAITING_TO_SYNC,
    RETRY
}

@Immutable
data class VoiceDraftSaveState(
    val id: Long = System.nanoTime(),
    val status: VoiceDraftSyncStatus,
    val itemName: String,
    val priceInr: Double,
    val quantity: Int,
    val unit: String = "piece",
    val hsnCode: String = "6205",
    val gstRatePercent: Int = 5,
    val detailMessage: String,
    val errorReason: String? = null,
    val recoverableDraft: JarvisPendingDraft? = null
)

@Immutable
data class StarterChecklistState(
    val triedVoiceCommand: Boolean = false,
    val catalogDone: Boolean = false,
    val orderOrBillDone: Boolean = false,
    val dismissed: Boolean = false
) {
    val completedCount: Int
        get() = listOf(triedVoiceCommand, catalogDone, orderOrBillDone).count { it }
    val allDone: Boolean
        get() = triedVoiceCommand && catalogDone && orderOrBillDone
}

data class CatalogStudioState(
    val open: Boolean = false,
    val transcript: String = "",
    val photoBitmap: Bitmap? = null,
    val analyzing: Boolean = false,
    val saving: Boolean = false,
    val draft: CatalogDraft? = null,
    val draftVersion: Long = 0L,
    val publishOndc: Boolean = true,
    val publishWhatsapp: Boolean = true,
    val error: String? = null
)

data class SupplierBillScanState(
    val operationId: String = UUID.randomUUID().toString(),
    val open: Boolean = false,
    val photoBitmap: Bitmap? = null,
    val notes: String = "",
    val scanning: Boolean = false,
    val applying: Boolean = false,
    val draft: SupplierBillDraft? = null,
    val error: String? = null,
    val restockFinished: Boolean = false
)

/** The same gate is used before every stock write, including delayed callbacks. */
internal fun mayBeginSupplierRestock(open: Boolean, currentId: String, reviewedId: String,
    applying: Boolean, finished: Boolean, photoMatches: Boolean, notes: String, reviewedNotes: String): Boolean =
    open && currentId == reviewedId && !applying && !finished && photoMatches &&
        notes == reviewedNotes && notes.isNotBlank() && !notes.contains('\n') && !notes.contains('\r')

internal fun SupplierBillScanState.beginRestock(id: String, reviewedNotes: String, reviewedPhoto: Bitmap?): SupplierBillScanState? {
    if (!mayBeginSupplierRestock(open, operationId, id, applying, restockFinished,
            photoBitmap != null && photoBitmap === reviewedPhoto, notes, reviewedNotes)) return null
    return copy(applying = true, restockFinished = true, error = null)
}

enum class RemoteSimulationType(val label: String) {
    UDHAAR_CLEARANCE("Clear Pending Udhaar"),
    UPI_PAYMENT("UPI Payment Clearance"),
    ONDC_ORDER("Incoming ONDC Order")
}

class VyaparViewModel(
    private val repository: VyaparDataSource,
    private val aiEngine: VyaparAiEngine,
    private val currentUserId: String,
    private val defaultOwnerName: String,
    val isGuestDemo: Boolean = repository is com.example.data.GuestDemoRepository
) : ViewModel() {

    companion object {
        const val GUEST_ONLY_SIMULATOR_NOTICE = "Demo Lab and simulated order/payment actions are disabled in signed-in merchant mode. Switch to Guest mode to run stage simulations."
    }

    val profileState: StateFlow<UiState<MerchantProfile>> = repository.observeProfile(currentUserId)
        .map<MerchantProfile?, UiState<MerchantProfile>> { profile ->
            UiState.Success(
                profile ?: MerchantProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    ownerName = defaultOwnerName.ifBlank { "Bharat Merchant" },
                    shopName = "${defaultOwnerName.substringBefore(" ").ifBlank { "Bharat" }}'s Store"
                )
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load merchant profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts(currentUserId)
        .map<List<Product>, UiState<List<Product>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing products", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load catalog"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val ordersState: StateFlow<UiState<List<Order>>> = repository.observeOrders(currentUserId)
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing orders", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load orders"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val ledgerState: StateFlow<UiState<List<LedgerEntry>>> = repository.observeLedger(currentUserId)
        .map<List<LedgerEntry>, UiState<List<LedgerEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing ledger", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load ledger"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val metrics: StateFlow<BusinessMetrics> = combine(
        productsState,
        ordersState,
        ledgerState
    ) { pState, oState, lState ->
        val products = (pState as? UiState.Success)?.data.orEmpty()
        val orders = (oState as? UiState.Success)?.data.orEmpty()
        val ledger = (lState as? UiState.Success)?.data.orEmpty()

        val sales = ledger.filter { it.entryType == "SALE" }.sumOf { it.amountInr }
        val expenses = ledger.filter { it.entryType == "PURCHASE" || it.entryType == "EXPENSE" }.sumOf { it.amountInr }
        val udhaar = ledger.filter { it.entryType == "UDHAAR_GIVEN" && !it.settled }.sumOf { it.amountInr }
        val gst = ledger.filter { it.entryType == "SALE" }.sumOf { it.gstAmountInr }
        val itc = ledger.filter { it.entryType == "PURCHASE" || it.entryType == "EXPENSE" }.sumOf { it.gstAmountInr }
        val netGstPayable = (gst - itc).coerceAtLeast(0.0)
        val newOrders = orders.count { it.status == "NEW" }
        val lowStock = products.count { it.isLowStock() }
        val publishedSkus = products.count { it.ondcPublished || it.whatsappPublished }

        val scoreBoost = ((ledger.size * 12) + (publishedSkus * 15) + (orders.count { it.status != "CANCELLED" } * 18))
            .coerceAtMost(240)
        val ocenScore = (620 + scoreBoost).coerceAtMost(860)
        val creditLimit = (25_000.0 + (sales * 2.5)).coerceAtMost(500_000.0)

        BusinessMetrics(
            totalSalesInr = GstCalculator.round2(sales),
            totalExpensesInr = GstCalculator.round2(expenses),
            netProfitInr = GstCalculator.round2(sales - expenses),
            pendingUdhaarInr = GstCalculator.round2(udhaar),
            totalGstCollectedInr = GstCalculator.round2(gst),
            inputTaxCreditInr = GstCalculator.round2(itc),
            netGstPayableInr = GstCalculator.round2(netGstPayable),
            newOrdersCount = newOrders,
            lowStockCount = lowStock,
            publishedSkuCount = publishedSkus,
            ocenCreditScore = ocenScore,
            ocenEligibleLimitInr = GstCalculator.round2(creditLimit)
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), BusinessMetrics())

    private val _selectedDialect = MutableStateFlow(VoiceDialect.HINDI)
    val selectedDialect: StateFlow<VoiceDialect> = _selectedDialect.asStateFlow()

    private val _aiMode = MutableStateFlow(AiExecutionMode.ON_DEVICE_FIRST)
    val aiMode: StateFlow<AiExecutionMode> = _aiMode.asStateFlow()

    private val _jarvisState = MutableStateFlow(JarvisConversationState())
    val jarvisState: StateFlow<JarvisConversationState> = _jarvisState.asStateFlow()

    private val _processingVoice = MutableStateFlow(false)
    val processingVoice: StateFlow<Boolean> = _processingVoice.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _lastVoiceTranscript = MutableStateFlow<String?>(null)
    val lastVoiceTranscript: StateFlow<String?> = _lastVoiceTranscript.asStateFlow()

    private val _executionFeed = MutableStateFlow<List<VoiceExecutionFeedItem>>(emptyList())
    val executionFeed: StateFlow<List<VoiceExecutionFeedItem>> = _executionFeed.asStateFlow()

    private val _voiceSaveState = MutableStateFlow<VoiceDraftSaveState?>(null)
    val voiceSaveState: StateFlow<VoiceDraftSaveState?> = _voiceSaveState.asStateFlow()

    private val _catalogStudio = MutableStateFlow(CatalogStudioState())
    val catalogStudio: StateFlow<CatalogStudioState> = _catalogStudio.asStateFlow()

    private val _latestAddedProductId = MutableStateFlow<String?>(null)
    val latestAddedProductId: StateFlow<String?> = _latestAddedProductId.asStateFlow()

    private val _navigationRequest = MutableStateFlow<Pair<Long, Int>?>(null)
    val navigationRequest: StateFlow<Pair<Long, Int>?> = _navigationRequest.asStateFlow()

    private val _upiQrLaunchRequest = MutableStateFlow<Triple<Long, Double, String>?>(null)
    val upiQrLaunchRequest: StateFlow<Triple<Long, Double, String>?> = _upiQrLaunchRequest.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _spokenEvent = MutableStateFlow<SpokenEvent?>(null)
    val spokenEvent: StateFlow<SpokenEvent?> = _spokenEvent.asStateFlow()

    private val _savingOnboarding = MutableStateFlow(false)
    val savingOnboarding: StateFlow<Boolean> = _savingOnboarding.asStateFlow()

    private val _starterChecklist = MutableStateFlow(StarterChecklistState())
    val starterChecklist: StateFlow<StarterChecklistState> = _starterChecklist.asStateFlow()

    private val _liveAlertBanner = MutableStateFlow<LiveAlertBannerState?>(null)
    val liveAlertBanner: StateFlow<LiveAlertBannerState?> = _liveAlertBanner.asStateFlow()

    private val _notifications = MutableStateFlow<List<VyaparNotificationItem>>(emptyList())
    val notifications: StateFlow<List<VyaparNotificationItem>> = _notifications.asStateFlow()

    val unreadNotificationCount: StateFlow<Int> = _notifications
        .map { list -> list.count { !it.read } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    private val _scheduledRemoteEvent = MutableStateFlow<ScheduledRemoteEvent?>(null)
    val scheduledRemoteEvent: StateFlow<ScheduledRemoteEvent?> = _scheduledRemoteEvent.asStateFlow()

    // --- OFFLINE SYNC QUEUE + LIVE NETWORK MONITOR ---
    private val _isDeviceOnline = MutableStateFlow(true)
    private val _simulateAirplaneMode = MutableStateFlow(false)
    val simulateAirplaneMode: StateFlow<Boolean> = _simulateAirplaneMode.asStateFlow()

    val isEffectivelyOffline: StateFlow<Boolean> = combine(_isDeviceOnline, _simulateAirplaneMode) { online, sim ->
        !online || sim
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    private val deviceOffline get() = !_isDeviceOnline.value || _simulateAirplaneMode.value
    private val shouldQueueWrites get() = !isGuestDemo && deviceOffline
    internal val voiceCommandMode get() = if (deviceOffline) AiExecutionMode.OFFLINE_ONLY else _aiMode.value

    private val _offlineQueue = MutableStateFlow<List<OfflineQueuedAction>>(emptyList())
    val offlineQueue: StateFlow<List<OfflineQueuedAction>> = _offlineQueue.asStateFlow()

    // --- SUPPLIER BILL SCANNER (AUTO-RESTOCK + GST ITC) ---
    private val _supplierBillState = MutableStateFlow(SupplierBillScanState())
    val supplierBillState: StateFlow<SupplierBillScanState> = _supplierBillState.asStateFlow()

    // --- VOICE-TRIGGERED SHEET LAUNCHERS ---
    private val _openCampaignRequest = MutableStateFlow<Long?>(null)
    val openCampaignRequest: StateFlow<Long?> = _openCampaignRequest.asStateFlow()

    private val _openOcenRequest = MutableStateFlow<Long?>(null)
    val openOcenRequest: StateFlow<Long?> = _openOcenRequest.asStateFlow()

    private val _openEodBriefingRequest = MutableStateFlow<Long?>(null)
    val openEodBriefingRequest: StateFlow<Long?> = _openEodBriefingRequest.asStateFlow()

    // Tracks whether the merchant is currently busy (active voice mic, speaking, Jarvis conversation, Studio, or UPI POS)
    @Volatile
    private var merchantBusyFlag: Boolean = false
    private var remoteEventJob: Job? = null
    private var stageOrderCounter = 0

    init {
        viewModelScope.launch {
            repository.ensureMerchantProfile(currentUserId, defaultOwnerName)
        }
        viewModelScope.launch {
            var shopName: String? = null
            profileState.collect { state ->
                if (state is UiState.Success) {
                    if (shopName != null && shopName != state.data.shopName) clearVoiceSession()
                    shopName = state.data.shopName
                    _selectedDialect.value = VoiceDialect.fromLocaleTag(state.data.preferredDialect)
                }
            }
        }
    }

    fun setMerchantBusy(busy: Boolean) {
        merchantBusyFlag = busy
    }

    private fun isMerchantCurrentlyBusy(): Boolean =
        merchantBusyFlag ||
            _processingVoice.value ||
            _jarvisState.value.isActive ||
            _catalogStudio.value.open ||
            _supplierBillState.value.open

    fun setAiMode(mode: AiExecutionMode) {
        _aiMode.value = mode
        _statusBanner.value = "AI Engine switched to ${mode.displayName} (${mode.subtitle})"
    }

    fun cycleAiMode() {
        val entries = AiExecutionMode.entries
        val next = entries[(entries.indexOf(_aiMode.value) + 1) % entries.size]
        setAiMode(next)
    }

    private fun triggerSpokenReply(message: String, listenAfter: Boolean = false) {
        if (message.isNotBlank()) {
            _spokenEvent.value = SpokenEvent(
                id = System.nanoTime(),
                text = message,
                listenAfter = listenAfter
            )
        }
    }

    fun consumeSpokenEvent(id: Long) {
        _spokenEvent.update { event -> event?.takeUnless { it.id == id } }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun dismissLiveAlertBanner() {
        _liveAlertBanner.value = null
    }

    fun consumeNavigationRequest() {
        _navigationRequest.value = null
    }

    fun consumeUpiQrLaunchRequest() {
        _upiQrLaunchRequest.value = null
    }

    fun consumeOpenCampaignRequest() {
        _openCampaignRequest.value = null
    }

    fun consumeOpenOcenRequest() {
        _openOcenRequest.value = null
    }

    fun consumeOpenEodBriefingRequest() {
        _openEodBriefingRequest.value = null
    }

    fun setDeviceOnline(online: Boolean) {
        val wasOnline = _isDeviceOnline.value
        _isDeviceOnline.value = online
        if (!wasOnline && online && !_simulateAirplaneMode.value && _offlineQueue.value.isNotEmpty()) {
            syncOfflineQueueNow()
        }
    }

    fun toggleSimulateAirplaneMode(enabled: Boolean) {
        _simulateAirplaneMode.value = enabled
        if (enabled) {
            _statusBanner.value = "Airplane Mode Active • Running 100% On-Device Edge AI"
        } else {
            if (_isDeviceOnline.value && _offlineQueue.value.isNotEmpty()) {
                syncOfflineQueueNow()
            } else {
                _statusBanner.value = "Airplane Mode simulation off"
            }
        }
    }

    private suspend fun runOrQueueOffline(
        label: String,
        detail: String,
        dedupKey: String? = null,
        block: suspend () -> Unit
    ): Boolean {
        if (shouldQueueWrites) {
            val queuedItem = OfflineQueuedAction(
                dedupKey = dedupKey,
                label = label,
                detail = detail,
                execute = block
            )
            _offlineQueue.update { existing ->
                if (!dedupKey.isNullOrBlank() && existing.any { it.dedupKey == dedupKey }) {
                    existing.map { if (it.dedupKey == dedupKey) queuedItem else it }
                } else {
                    existing + queuedItem
                }
            }
            return true
        }
        block()
        return false
    }

    private var syncingOfflineQueue = false

    fun syncOfflineQueueNow() {
        if (syncingOfflineQueue) return
        if (deviceOffline) {
            _statusBanner.value = "Still offline — reconnect or disable Airplane Mode to sync"
            return
        }
        val queued = _offlineQueue.value
        if (queued.isEmpty()) {
            _statusBanner.value = "Everything is already synced to Cloud"
            return
        }
        syncingOfflineQueue = true
        viewModelScope.launch {
            _offlineQueue.value = emptyList()
            var syncedCount = 0
            val failedActions = mutableListOf<OfflineQueuedAction>()
            for (action in queued) {
                runCatching { action.execute() }
                    .onSuccess { syncedCount++ }
                    .onFailure {
                        Log.w(TAG, "Offline queue sync failed for ${action.label}", it)
                        failedActions.add(action)
                    }
            }
            if (failedActions.isNotEmpty()) {
                _offlineQueue.update { failedActions + it }
                _voiceSaveState.value?.let { current ->
                    if (current.status == VoiceDraftSyncStatus.WAITING_TO_SYNC) {
                        _voiceSaveState.value = current.copy(
                            id = System.nanoTime(),
                            status = VoiceDraftSyncStatus.RETRY,
                            recoverableDraft = current.recoverableDraft,
                            detailMessage = "Could not sync to cloud. Your edits are kept safe—tap Retry Save.",
                            errorReason = "Cloud sync failed for ${failedActions.size} pending item(s)."
                        )
                    }
                }
                _statusBanner.value = "Sync failed for ${failedActions.size} item(s). Tap Retry to try again."
                syncingOfflineQueue = false
                return@launch
            }
            _voiceSaveState.value?.let { current ->
                if (current.status == VoiceDraftSyncStatus.WAITING_TO_SYNC) {
                    _voiceSaveState.value = current.copy(
                        id = System.nanoTime(),
                        status = VoiceDraftSyncStatus.SAVED,
                        detailMessage = "Synced to your live catalog & ready on ONDC + WhatsApp.",
                        errorReason = null
                    )
                }
            }
            syncingOfflineQueue = false
            _statusBanner.value = "Synced $syncedCount offline action${if (syncedCount == 1) "" else "s"} to Cloud!"
            triggerSpokenReply(
                when (_selectedDialect.value) {
                    VoiceDialect.MARATHI -> "$syncedCount offline entries cloud var sync zale aahet."
                    VoiceDialect.TAMIL -> "$syncedCount offline padhivugal cloud il sync aagivittana."
                    VoiceDialect.ENGLISH_IN -> "Synced $syncedCount offline actions to your cloud ledger!"
                    VoiceDialect.HINDI -> "$syncedCount offline entries cloud par sync ho gayi hain!"
                }
            )
        }
    }

    // --- SUPPLIER BILL SCANNER (AUTO-RESTOCK + GST INPUT TAX CREDIT) ---

    fun confirmSupplierRestock(operationId: String, reviewedNotes: String, reviewedPhoto: Bitmap?, product: Product, quantity: Long) {
        val state = _supplierBillState.value
        val begun = state.beginRestock(operationId, reviewedNotes, reviewedPhoto) ?: return
        _supplierBillState.value = begun
        viewModelScope.launch {
            // A cancelled or failed attempt remains terminal. No automatic second write.
            val result = try {
                repository.applySupplierRestock(currentUserId, product, quantity)
            } catch (cancelled: CancellationException) {
                if (_supplierBillState.value.operationId == operationId) {
                    _supplierBillState.value = _supplierBillState.value.copy(applying = false,
                        error = "Outcome unresolved. Verify server stock before a new review.")
                }
                throw cancelled
            }
            if (!_supplierBillState.value.open || _supplierBillState.value.operationId != operationId ||
                (!isGuestDemo && com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid != currentUserId)) return@launch
            _supplierBillState.value = _supplierBillState.value.copy(
                applying = false, error = result.fold({ "Stock updated: ${product.stockQty} → ${product.stockQty + quantity}." },
                    { it.localizedMessage ?: "Outcome unresolved. Verify server stock before starting again." })
            )
        }
    }

    fun openSupplierBillScanner() {
        if (_supplierBillState.value.applying) return
        _supplierBillState.value = SupplierBillScanState(open = true)
    }

    fun updateSupplierRestockPhoto(operationId: String, bitmap: Bitmap?) {
        val state = _supplierBillState.value
        if (state.open && state.operationId == operationId && !state.applying && !state.restockFinished)
            _supplierBillState.value = state.copy(photoBitmap = bitmap, error = null)
    }

    fun closeSupplierBillScanner() {
        if (_supplierBillState.value.applying) return
        _supplierBillState.value = SupplierBillScanState(open = false)
    }

    fun updateSupplierBillPhoto(bitmap: Bitmap?) {
        _supplierBillState.value = _supplierBillState.value.copy(photoBitmap = bitmap, error = null)
    }

    fun updateSupplierBillNotes(notes: String) {
        _supplierBillState.value = _supplierBillState.value.copy(notes = notes, error = null)
    }

    fun scanSupplierBill() {
        val cur = _supplierBillState.value
        if (cur.photoBitmap == null && cur.notes.isBlank()) {
            _supplierBillState.value = cur.copy(error = "Capture a bill photo, pick from gallery, or type items first.")
            return
        }
        viewModelScope.launch {
            _supplierBillState.value = cur.copy(scanning = true, error = null)
            val result = aiEngine.parseSupplierBill(
                photoBitmap = cur.photoBitmap,
                notes = cur.notes,
                dialect = _selectedDialect.value,
                aiMode = _aiMode.value
            )
            result.onSuccess { draft ->
                _supplierBillState.value = _supplierBillState.value.copy(
                    scanning = false,
                    draft = draft,
                    error = null
                )
            }.onFailure { err ->
                _supplierBillState.value = _supplierBillState.value.copy(
                    scanning = false,
                    error = err.localizedMessage ?: "Failed to extract supplier bill."
                )
            }
        }
    }

    fun loadSampleSupplierBill() {
        _supplierBillState.value = _supplierBillState.value.copy(
            notes = "Supplier: Jaipur Looms Wholesale\n12 Jaipur Handblock Cotton Kurta at ₹480\n10 Brass Diya Set at ₹360",
            error = null
        )
        scanSupplierBill()
    }

    fun applySupplierBillRestockAndItc(draft: SupplierBillDraft) {
        val currentProducts = (productsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _supplierBillState.value = _supplierBillState.value.copy(applying = true, error = null)
            val avgGst = draft.items.firstOrNull()?.gstRatePercent ?: 5
            val executeBlock: suspend () -> Unit = {
                for (line in draft.items) {
                    val existing = currentProducts.firstOrNull { p ->
                        p.nameEnglish.contains(line.name, ignoreCase = true) ||
                            line.name.contains(p.nameEnglish.substringBefore(" "), ignoreCase = true)
                    }
                    if (existing != null) {
                        repository.updateProductStockAndChannels(
                            userId = currentUserId,
                            productId = existing.id,
                            newStockQty = existing.stockQty + line.quantity,
                            ondcPublished = existing.ondcPublished,
                            whatsappPublished = existing.whatsappPublished
                        )
                    } else {
                        val sellingPrice = GstCalculator.round2(line.unitCostInr * 1.45)
                        repository.addProduct(
                            userId = currentUserId,
                            draft = CatalogDraft(
                                nameEnglish = line.name,
                                nameRegional = line.name,
                                category = "Wholesale Restock",
                                priceInr = sellingPrice,
                                stockQty = line.quantity,
                                unit = "piece",
                                variants = emptyList(),
                                hsnCode = line.hsnCode,
                                gstRatePercent = GstCalculator.normalizeGstRate(line.gstRatePercent),
                                seoDescriptionEn = "${line.name} restocked from ${draft.supplierName}.",
                                seoDescriptionRegional = "${line.name} naya stock uplabdh.",
                                photoQualityFeedback = "Auto-created from supplier bill",
                                spokenConfirmation = "${line.name} catalog mein add ho gaya."
                            ),
                            ondcPublished = true,
                            whatsappPublished = true,
                            photoThumbnailBase64 = null
                        )
                    }
                }
                repository.addLedgerEntry(
                    userId = currentUserId,
                    entryType = "PURCHASE",
                    partyName = draft.supplierName,
                    description = "Wholesaler Bill ${draft.invoiceNumber}: ${draft.items.joinToString(", ") { "${it.quantity}x ${it.name}" }}",
                    amountInr = draft.totalAmountInr,
                    gstRatePercent = avgGst,
                    hsnCode = draft.items.firstOrNull()?.hsnCode ?: "6205",
                    paymentMode = "UPI",
                    settled = true,
                    invoiceNumber = draft.invoiceNumber
                )
            }

            val queuedOffline = runOrQueueOffline(
                label = "Restock Bill • ${draft.supplierName}",
                detail = "${draft.items.size} items • ITC ₹${draft.inputTaxCreditInr.toInt()}",
                block = executeBlock
            )
            _supplierBillState.value = SupplierBillScanState(open = false)
            _starterChecklist.value = _starterChecklist.value.copy(catalogDone = true, orderOrBillDone = true)
            if (queuedOffline) {
                _statusBanner.value = "Queued Offline: ${draft.items.size} items restock & ₹${draft.inputTaxCreditInr.toInt()} ITC"
                triggerSpokenReply("Supplier bill offline queue mein save ho gaya hai. Internet aate hi catalog aur GST ITC update ho jayega.")
            } else {
                _statusBanner.value = "Restocked ${draft.items.size} items & claimed ₹${draft.inputTaxCreditInr.toInt()} GST ITC!"
                triggerSpokenReply(
                    "Restocked ${draft.items.size} items from ${draft.supplierName} and claimed ${draft.inputTaxCreditInr.toInt()} rupees GST Input Tax Credit!"
                )
            }
        }
    }

    fun announceOcenSanction(amount: Double, months: Int, rate: Double, emi: Double) {
        val msg = "OCEN Pre-Sanction: ${GstInvoicePdfGenerator.formatInr(amount)} @ ${String.format("%.1f", rate)}% p.a. (${months}m • EMI ${GstInvoicePdfGenerator.formatInr(emi)}/mo)"
        _statusBanner.value = msg
        triggerSpokenReply(
            when (_selectedDialect.value) {
                VoiceDialect.MARATHI -> "Abhinandan! ${amount.toInt()} rupaye OCEN working capital preview tayar aahe. Mahinyacha EMI ${emi.toInt()} rupaye."
                VoiceDialect.TAMIL -> "Vaazhthukkal! ${amount.toInt()} roobai OCEN kadan thayaar. Maadha EMI ${emi.toInt()} roobai."
                VoiceDialect.ENGLISH_IN -> "OCEN working capital offer preview ready! ${amount.toInt()} rupees for $months months at ${String.format("%.1f", rate)} percent, EMI ${emi.toInt()} rupees per month."
                VoiceDialect.HINDI -> "Badhai ho! ${amount.toInt()} rupaye ka OCEN working capital offer taiyaar hai. Mahine ki EMI ${emi.toInt()} rupaye hogi."
            }
        )
    }

    fun notifyCampaignSent(message: String) {
        _statusBanner.value = message
    }

    fun markNotificationRead(id: Long) {
        _notifications.update { list ->
            list.map { if (it.id == id) it.copy(read = true) else it }
        }
    }

    fun markAllNotificationsRead() {
        _notifications.update { list -> list.map { it.copy(read = true) } }
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    /**
     * Smart Context-Aware Delivery:
     *  - Always logs to the in-app Notification Center.
     *  - If merchant is IDLE -> fires Pop-up Glass Banner + Android Push Notification + Voice Soundbox!
     *  - If merchant is BUSY doing another task (mic, Jarvis multi-turn, Catalog Studio, UPI QR POS)
     *    -> quietly saves into Notification Center with unread badge without interrupting active work!
     */
    private fun deliverSmartEvent(
        title: String,
        subtitle: String,
        bannerCategory: AlertBannerCategory,
        notifCategory: NotificationCategory,
        sourceLabel: String,
        amountInr: Double? = null,
        actionLabel: String? = null,
        targetTabIndex: Int? = null,
        voiceScript: String? = null,
        respectBusyState: Boolean = true
    ) {
        val busy = respectBusyState && isMerchantCurrentlyBusy()
        val notifItem = VyaparNotificationItem(
            id = System.nanoTime(),
            title = title,
            subtitle = subtitle,
            category = notifCategory,
            sourceLabel = sourceLabel,
            amountInr = amountInr,
            timestampMs = System.currentTimeMillis(),
            read = false,
            targetTabIndex = targetTabIndex,
            voiceScript = voiceScript,
            routedQuietlyBecauseBusy = busy
        )
        _notifications.update { (listOf(notifItem) + it).take(40) }

        if (busy) {
            // Do NOT interrupt voice / active task — gently update status banner & bell badge
            _statusBanner.value = "$title • Saved quietly in Notification Center"
        } else {
            _liveAlertBanner.value = LiveAlertBannerState(
                id = System.nanoTime(),
                title = title,
                subtitle = subtitle,
                category = bannerCategory,
                actionLabel = actionLabel,
                targetTabIndex = targetTabIndex
            )
            if (!voiceScript.isNullOrBlank()) {
                triggerSpokenReply(voiceScript)
            }
        }
    }

    fun clearVoiceError() {
        _voiceError.value = null
    }

    fun dismissStarterChecklist() {
        _starterChecklist.value = _starterChecklist.value.copy(dismissed = true)
    }

    fun markChecklistOrderOrBillDone() {
        _starterChecklist.value = _starterChecklist.value.copy(orderOrBillDone = true)
    }

    fun selectDialect(dialect: VoiceDialect) {
        _selectedDialect.value = dialect
        viewModelScope.launch {
            repository.updatePreferredDialect(currentUserId, dialect)
        }
    }

    fun completeOnboarding(
        shopName: String,
        ownerName: String,
        city: String,
        businessCategory: String,
        dialect: VoiceDialect,
        gstin: String,
        upiId: String,
        ondcEnabled: Boolean,
        whatsappEnabled: Boolean
    ) {
        viewModelScope.launch {
            _savingOnboarding.value = true
            val result = repository.completeOnboarding(
                userId = currentUserId,
                shopName = shopName,
                ownerName = ownerName,
                city = city,
                businessCategory = businessCategory,
                preferredDialect = dialect.localeTag,
                gstin = gstin,
                upiId = upiId,
                ondcSellerEnabled = ondcEnabled,
                whatsappCatalogEnabled = whatsappEnabled
            )
            _savingOnboarding.value = false
            result.onSuccess {
                _selectedDialect.value = dialect
                _statusBanner.value = "Welcome to VyaparFlow, ${shopName.ifBlank { "your store" }} is ready!"
                val welcomeSpeech = when (dialect) {
                    VoiceDialect.MARATHI -> "Namaskar! ${shopName.ifBlank { "Tumche dukaan" }} VyaparFlow var tayar aahe."
                    VoiceDialect.TAMIL -> "Vanakkam! ${shopName.ifBlank { "Ungal kadai" }} VyaparFlow il thayaar."
                    VoiceDialect.ENGLISH_IN -> "Welcome to VyaparFlow! ${shopName.ifBlank { "Your store" }} is ready."
                    VoiceDialect.HINDI -> "Namaste! ${shopName.ifBlank { "Aapki dukaan" }} VyaparFlow par taiyaar hai."
                }
                triggerSpokenReply(welcomeSpeech)
            }.onFailure { err ->
                _statusBanner.value = "Setup save failed: ${err.localizedMessage ?: "Please try again"}"
            }
        }
    }

    fun markWalkthroughCompleted() {
        viewModelScope.launch {
            repository.markWalkthroughCompleted(currentUserId)
        }
    }

    fun resetDemoData() {
        repository.resetDemoData()
        _executionFeed.value = emptyList()
        clearVoiceSession()
        _notifications.value = emptyList()
        _latestAddedProductId.value = null
        _starterChecklist.value = StarterChecklistState()
        _statusBanner.value = "Demo store reset: 10 SKUs, 8 orders & 14 Khata entries restored"
    }

    fun updateProfile(
        shopName: String,
        ownerName: String,
        city: String,
        businessCategory: String,
        gstin: String,
        udyamNumber: String,
        upiId: String,
        dialect: VoiceDialect,
        ondcEnabled: Boolean,
        whatsappEnabled: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.updateMerchantProfile(
                userId = currentUserId,
                shopName = shopName,
                ownerName = ownerName,
                city = city,
                businessCategory = businessCategory,
                gstin = gstin,
                udyamNumber = udyamNumber,
                upiId = upiId,
                preferredDialect = dialect.localeTag,
                ondcSellerEnabled = ondcEnabled,
                whatsappCatalogEnabled = whatsappEnabled
            )
            result.onSuccess {
                _selectedDialect.value = dialect
                _statusBanner.value = "Merchant profile & DPI credentials updated"
            }.onFailure { err ->
                _statusBanner.value = "Profile save failed: ${err.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    // --- VOICE + VISION CATALOGING STUDIO ---

    fun openCatalogStudio(prefilledTranscript: String = "") {
        _starterChecklist.value = _starterChecklist.value.copy(catalogDone = true)
        _catalogStudio.value = CatalogStudioState(
            open = true,
            transcript = prefilledTranscript
        )
    }

    fun closeCatalogStudio() {
        _catalogStudio.value = CatalogStudioState(open = false)
    }

    fun updateStudioTranscript(text: String) {
        _catalogStudio.value = _catalogStudio.value.copy(transcript = text, error = null)
    }

    fun updateStudioPhoto(bitmap: Bitmap?) {
        _catalogStudio.value = _catalogStudio.value.copy(photoBitmap = bitmap, error = null)
    }

    fun updateStudioChannels(ondc: Boolean, whatsapp: Boolean) {
        _catalogStudio.value = _catalogStudio.value.copy(publishOndc = ondc, publishWhatsapp = whatsapp)
    }

    fun analyzeCatalogDraft() {
        val current = _catalogStudio.value
        val prompt = current.transcript.trim()
        if (prompt.isBlank() && current.photoBitmap == null) {
            _catalogStudio.value = current.copy(error = "Speak or type product details, or capture a photo first.")
            return
        }
        viewModelScope.launch {
            _catalogStudio.value = _catalogStudio.value.copy(analyzing = true, error = null)
            val result = aiEngine.catalogProduct(
                transcript = prompt.ifBlank { "Identify this product from the photo and estimate standard Indian retail details." },
                photoBitmap = current.photoBitmap,
                dialect = _selectedDialect.value,
                aiMode = _aiMode.value
            )
            result.onSuccess { draft ->
                _catalogStudio.value = _catalogStudio.value.copy(
                    analyzing = false,
                    draft = draft,
                    draftVersion = System.nanoTime(),
                    error = null
                )
                triggerSpokenReply(draft.spokenConfirmation)
            }.onFailure { err ->
                _catalogStudio.value = _catalogStudio.value.copy(
                    analyzing = false,
                    error = err.localizedMessage ?: "AI cataloging failed. Please try again."
                )
            }
        }
    }

    fun updateDraftFields(
        nameEnglish: String,
        priceInr: Double,
        stockQty: Int,
        hsnCode: String,
        gstRatePercent: Int
    ) {
        val existing = _catalogStudio.value.draft ?: return
        _catalogStudio.value = _catalogStudio.value.copy(
            draft = existing.copy(
                nameEnglish = nameEnglish,
                priceInr = priceInr,
                stockQty = stockQty,
                hsnCode = hsnCode,
                gstRatePercent = GstCalculator.normalizeGstRate(gstRatePercent)
            )
        )
    }

    fun publishCatalogDraft() {
        val state = _catalogStudio.value
        val draft = state.draft ?: return
        viewModelScope.launch {
            _catalogStudio.value = state.copy(saving = true, error = null)
            val thumbBase64 = state.photoBitmap?.let { GstInvoicePdfGenerator.bitmapToThumbnailBase64(it) }
            val result = repository.addProduct(
                userId = currentUserId,
                draft = draft,
                ondcPublished = state.publishOndc,
                whatsappPublished = state.publishWhatsapp,
                photoThumbnailBase64 = thumbBase64
            )
            result.onSuccess { newProductId ->
                _catalogStudio.value = CatalogStudioState(open = false)
                _latestAddedProductId.value = newProductId
                _navigationRequest.value = System.nanoTime() to 1
                val channels = buildList {
                    if (state.publishOndc) add("ONDC")
                    if (state.publishWhatsapp) add("WhatsApp")
                }.joinToString(" & ").ifBlank { "Catalog" }
                _statusBanner.value = "${draft.nameEnglish} published live to $channels (HSN ${draft.hsnCode} • ${draft.gstRatePercent}% GST)"
                triggerSpokenReply(
                    "${draft.nameEnglish} $channels par live ho gaya hai. Price ${draft.priceInr.toInt()} rupaye, stock ${draft.stockQty} ${draft.unit}."
                )
            }.onFailure { err ->
                _catalogStudio.value = _catalogStudio.value.copy(
                    saving = false,
                    error = err.localizedMessage ?: "Failed to publish SKU."
                )
            }
        }
    }

    fun adjustProductStock(product: Product, delta: Long) {
        val updated = (product.stockQty + delta).coerceAtLeast(0L)
        viewModelScope.launch {
            if (shouldQueueWrites) {
                runOrQueueOffline(
                    label = "Stock • ${product.nameEnglish}",
                    detail = "Set to $updated ${product.unit}",
                    dedupKey = "stock_${product.id}"
                ) {
                    repository.updateProductStockAndChannels(
                        userId = currentUserId,
                        productId = product.id,
                        newStockQty = updated,
                        ondcPublished = product.ondcPublished,
                        whatsappPublished = product.whatsappPublished
                    ).getOrThrow()
                }
                _statusBanner.value = "Offline: ${product.nameEnglish} stock ($updated) queued to sync"
            } else {
                repository.updateProductStockAndChannels(
                    userId = currentUserId,
                    productId = product.id,
                    newStockQty = updated,
                    ondcPublished = product.ondcPublished,
                    whatsappPublished = product.whatsappPublished
                ).onFailure { err ->
                    _statusBanner.value = "Stock update failed: ${err.localizedMessage}"
                }
            }
        }
    }

    fun toggleProductChannels(product: Product, ondc: Boolean, whatsapp: Boolean) {
        viewModelScope.launch {
            repository.updateProductStockAndChannels(
                userId = currentUserId,
                productId = product.id,
                newStockQty = product.stockQty,
                ondcPublished = ondc,
                whatsappPublished = whatsapp
            ).onFailure { err ->
                _statusBanner.value = "Channel update failed: ${err.localizedMessage}"
            }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(currentUserId, product.id)
                .onSuccess { _statusBanner.value = "Removed ${product.nameEnglish}" }
                .onFailure { err -> _statusBanner.value = "Delete failed: ${err.localizedMessage}" }
        }
    }

    // --- JARVIS MULTI-TURN AUTONOMOUS VOICE OS ---

    fun retryLastVoiceCommand() {
        val last = _lastVoiceTranscript.value
        if (!last.isNullOrBlank() && !_processingVoice.value) {
            executeVoiceCommand(last)
        }
    }

    fun dismissVoiceSaveState() {
        _voiceSaveState.value = null
    }

    fun updateJarvisPendingDraft(
        itemName: String,
        regionalName: String = "",
        priceInr: Double?,
        quantity: Int?
    ) {
        val current = _jarvisState.value
        val existing = current.pendingDraft ?: return
        val cleanName = itemName.trim()
        val cleanRegional = regionalName.trim().ifBlank { existing.nameRegional.ifBlank { cleanName } }
        val updatedDraft = when (existing.targetAction) {
            VoiceActionType.ADD_PRODUCT -> existing.copy(
                productName = cleanName,
                nameRegional = cleanRegional,
                priceInr = priceInr,
                stockQty = quantity,
                quantity = quantity ?: existing.quantity
            )
            VoiceActionType.ADD_SALE -> existing.copy(
                productName = cleanName,
                nameRegional = cleanRegional,
                amountInr = priceInr?.let { p -> p * (quantity ?: existing.quantity).coerceAtLeast(1) } ?: existing.amountInr,
                priceInr = priceInr,
                quantity = (quantity ?: existing.quantity).coerceAtLeast(1)
            )
            else -> existing.copy(
                productName = cleanName.ifBlank { existing.productName },
                nameRegional = cleanRegional,
                priceInr = priceInr ?: existing.priceInr,
                amountInr = priceInr ?: existing.amountInr,
                stockQty = quantity ?: existing.stockQty,
                quantity = (quantity ?: existing.quantity).coerceAtLeast(1)
            )
        }
        val summaryPrice = updatedDraft.priceInr ?: updatedDraft.amountInr ?: 0.0
        val summaryQty = updatedDraft.stockQty ?: updatedDraft.quantity
        val hsn = updatedDraft.hsnCode.ifBlank { "6205" }
        val gst = updatedDraft.gstRatePercent ?: 5
        val updatedSummary = if (updatedDraft.targetAction == VoiceActionType.ADD_PRODUCT) {
            "Publish \"${updatedDraft.productName.ifBlank { "Item" }}\" • ${GstInvoicePdfGenerator.formatInr(summaryPrice)} / ${updatedDraft.unit} • Stock: $summaryQty • HSN $hsn ($gst% GST)"
        } else {
            current.confirmationSummary
        }
        _jarvisState.value = current.copy(
            pendingDraft = updatedDraft,
            confirmationSummary = updatedSummary
        )
    }

    fun confirmEditableVoiceDraft(
        itemName: String,
        regionalName: String = "",
        priceInr: Double,
        quantity: Int
    ) {
        updateJarvisPendingDraft(
            itemName = itemName,
            regionalName = regionalName,
            priceInr = priceInr,
            quantity = quantity
        )
        confirmJarvisPendingAction()
    }

    fun confirmJarvisPendingAction() {
        if (_processingVoice.value) return
        val state = _jarvisState.value
        if (state.phase != JarvisPhase.AWAITING_CONFIRMATION) return
        val draft = state.pendingDraft ?: return
        _processingVoice.value = true
        executeConfirmedDraft(draft)
    }

    fun retryFailedVoiceSave() {
        val failedState = _voiceSaveState.value ?: return
        val recoverable = failedState.recoverableDraft
        if (_offlineQueue.value.isNotEmpty()) {
            _voiceSaveState.value = failedState.copy(status = VoiceDraftSyncStatus.WAITING_TO_SYNC)
            syncOfflineQueueNow()
        } else if (recoverable != null) {
            executeConfirmedDraft(recoverable)
        } else {
            retryLastVoiceCommand()
        }
    }

    fun editFailedVoiceDraft() {
        val failedState = _voiceSaveState.value ?: return
        val draft = failedState.recoverableDraft ?: return
        _voiceSaveState.value = null
        val summaryPrice = draft.priceInr ?: draft.amountInr ?: 0.0
        val summaryQty = draft.stockQty ?: draft.quantity
        val hsn = draft.hsnCode.ifBlank { "6205" }
        val gst = draft.gstRatePercent ?: 5
        _jarvisState.value = JarvisConversationState(
            phase = JarvisPhase.AWAITING_CONFIRMATION,
            pendingDraft = draft,
            confirmationSummary = "Publish \"${draft.productName}\" • ${GstInvoicePdfGenerator.formatInr(summaryPrice)} / ${draft.unit} • Stock: $summaryQty • HSN $hsn ($gst% GST)",
            engineBadge = "EDIT DRAFT"
        )
    }

    private fun executeConfirmedDraft(draft: JarvisPendingDraft) {
        val stableDraftId = draft.draftId.ifBlank {
            "vf_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        }
        val trackedDraft = draft.copy(draftId = stableDraftId)
        val cmd = aiEngine.buildEdgeExecutionResult(trackedDraft, _selectedDialect.value)
        if (cmd.actionType == VoiceActionType.OPEN_UPI_QR) {
            _jarvisState.value = JarvisConversationState()
            _processingVoice.value = false
            _upiQrLaunchRequest.value = Triple(System.nanoTime(), cmd.amountInr, cmd.partyName)
            triggerSpokenReply(cmd.spokenReply)
            return
        }
        val session = voiceSessionGeneration
        viewModelScope.launch {
            _processingVoice.value = true
            val userTurn = JarvisChatTurn(isMerchant = true, text = "Confirmed")
            val badge = performResolvedVoiceAction(cmd, trackedDraft, "Confirmed")
            val aiTurn = JarvisChatTurn(
                isMerchant = false,
                text = cmd.spokenReply,
                engineTag = "${cmd.engineBadge} • ${cmd.latencyMs}ms"
            )
            val isQueued = badge.contains("Queued Offline", ignoreCase = true)
            val isFailed = badge.contains("Error", ignoreCase = true) || badge.contains("Failed", ignoreCase = true)
            val resolvedName = draft.productName.ifBlank { draft.partyName.ifBlank { cmd.summaryTitle } }
            val resolvedPrice = draft.priceInr ?: cmd.amountInr
            val resolvedQty = (draft.stockQty ?: draft.quantity).coerceAtLeast(1)
            val resolvedHsn = draft.hsnCode.ifBlank { cmd.hsnCode.ifBlank { "6205" } }
            val resolvedGst = draft.gstRatePercent ?: cmd.gstRatePercent

            _voiceSaveState.value = when {
                isFailed -> VoiceDraftSaveState(
                    status = VoiceDraftSyncStatus.RETRY,
                    itemName = resolvedName,
                    priceInr = resolvedPrice,
                    quantity = resolvedQty,
                    unit = trackedDraft.unit.ifBlank { "piece" },
                    hsnCode = resolvedHsn,
                    gstRatePercent = resolvedGst,
                    detailMessage = "Your draft wasn't saved. Your edits are kept safe—tap Retry Save.",
                    errorReason = badge,
                    recoverableDraft = trackedDraft
                )
                isQueued -> VoiceDraftSaveState(
                    status = VoiceDraftSyncStatus.WAITING_TO_SYNC,
                    itemName = resolvedName,
                    priceInr = resolvedPrice,
                    quantity = resolvedQty,
                    unit = trackedDraft.unit.ifBlank { "piece" },
                    hsnCode = resolvedHsn,
                    gstRatePercent = resolvedGst,
                    detailMessage = "Saved locally while offline. Will sync automatically without duplicating records.",
                    recoverableDraft = trackedDraft
                )
                else -> VoiceDraftSaveState(
                    status = VoiceDraftSyncStatus.SAVED,
                    itemName = resolvedName,
                    priceInr = resolvedPrice,
                    quantity = resolvedQty,
                    unit = trackedDraft.unit.ifBlank { "piece" },
                    hsnCode = resolvedHsn,
                    gstRatePercent = resolvedGst,
                    detailMessage = "$badge • Ready on ONDC & WhatsApp.",
                    recoverableDraft = null
                )
            }

            if (session != voiceSessionGeneration) {
                _processingVoice.value = false
                return@launch
            }
            _jarvisState.value = JarvisConversationState(
                phase = JarvisPhase.IDLE,
                turns = (_jarvisState.value.turns + userTurn + aiTurn).takeLast(8),
                engineBadge = cmd.engineBadge
            )
            _processingVoice.value = false
            if (!isFailed) {
                appendFeed(transcript = "Confirmed: $resolvedName", cmd = cmd, badge = badge)
                triggerSpokenReply(cmd.spokenReply)
            }
        }
    }

    private var voiceSessionGeneration = 0L

    private fun clearVoiceSession() {
        voiceSessionGeneration++
        _jarvisState.value = JarvisConversationState()
    }

    fun cancelJarvisSession() {
        clearVoiceSession()
        _statusBanner.value = "Cancelled active voice conversation"
    }

    internal fun setJarvisStateForTesting(state: JarvisConversationState) {
        _jarvisState.value = state
    }

    fun executeVoiceCommand(transcript: String, fromMic: Boolean = false) {
        val clean = transcript.trim()
        if (clean.isBlank() || _processingVoice.value) return
        _processingVoice.value = true
        _lastVoiceTranscript.value = clean
        val currentProducts = (productsState.value as? UiState.Success)?.data.orEmpty()
        val currentOrders = (ordersState.value as? UiState.Success)?.data.orEmpty()
        val currentLedger = (ledgerState.value as? UiState.Success)?.data.orEmpty()
        val session = voiceSessionGeneration
        val prevJarvis = _jarvisState.value.let { state ->
            // ponytail: one recent party in memory; no transcript persistence or cross-shop lookup.
            if (System.nanoTime() - state.recentUdhaarAtNanos in 0L..120_000_000_000L) state
            else state.copy(recentUdhaarParty = null)
        }

        viewModelScope.launch {
            _voiceError.value = null
            _voiceSaveState.value = null

            val turnResult = aiEngine.interpretJarvisTurn(
                transcript = clean,
                dialect = _selectedDialect.value,
                aiMode = voiceCommandMode,
                conversationState = prevJarvis,
                products = currentProducts,
                orders = currentOrders,
                ledger = currentLedger
            )

            if (session != voiceSessionGeneration) {
                _processingVoice.value = false
                return@launch
            }
            turnResult.onSuccess { response ->
                val cmd = response.result
                val latencyTag = "${cmd.engineBadge} • ${cmd.latencyMs}ms"
                val merchantTurn = JarvisChatTurn(isMerchant = true, text = clean)
                val assistantTurn = JarvisChatTurn(isMerchant = false, text = cmd.spokenReply, engineTag = latencyTag)
                val baseTurns = if (prevJarvis.isActive) prevJarvis.turns else emptyList()
                val nextTurns = (baseTurns + merchantTurn + assistantTurn).takeLast(8)

                when {
                    response.executeDraftNow && response.updatedDraft != null -> {
                        executeConfirmedDraft(response.updatedDraft)
                    }

                    // Multi-turn follow-up question or confirmation prompt -> stay active & auto-listen after speaking!
                    response.updatedPhase == JarvisPhase.AWAITING_INFO ||
                        response.updatedPhase == JarvisPhase.AWAITING_CONFIRMATION -> {
                        _jarvisState.value = JarvisConversationState(
                            phase = response.updatedPhase,
                            turns = nextTurns,
                            pendingDraft = response.updatedDraft,
                            confirmationSummary = response.confirmationSummary,
                            currentPrompt = cmd.spokenReply,
                            engineBadge = latencyTag,
                            recentUdhaarParty = prevJarvis.recentUdhaarParty,
                            recentUdhaarAtNanos = prevJarvis.recentUdhaarAtNanos
                        )
                        _starterChecklist.value = _starterChecklist.value.copy(triedVoiceCommand = true)
                        _processingVoice.value = false
                        val progressed = prevJarvis.phase != response.updatedPhase ||
                            prevJarvis.pendingDraft?.missingSlot != response.updatedDraft?.missingSlot
                        triggerSpokenReply(
                            cmd.spokenReply,
                            listenAfter = fromMic && progressed && response.updatedDraft != null
                        )
                    }

                    cmd.actionType == VoiceActionType.CANCELLED -> {
                        _jarvisState.value = JarvisConversationState()
                        _processingVoice.value = false
                        triggerSpokenReply(cmd.spokenReply)
                    }

                    else -> {
                        // Ready to execute immediately (either confirmed draft or direct single-turn query/navigation/action)
                        val badge = performResolvedVoiceAction(cmd, response.updatedDraft, clean)
                        if (session != voiceSessionGeneration) {
                            _processingVoice.value = false
                            return@launch
                        }
                        val khataAnswer = cmd.actionType == VoiceActionType.BUSINESS_QUERY && cmd.engineBadge == "KHATA"
                        _jarvisState.value = JarvisConversationState(
                            engineBadge = latencyTag,
                            recentUdhaarParty = if (khataAnswer) cmd.partyName.ifBlank { null } else null,
                            recentUdhaarAtNanos = if (khataAnswer) System.nanoTime() else 0L
                        )
                        appendFeed(clean, cmd, badge)
                        _starterChecklist.value = _starterChecklist.value.copy(triedVoiceCommand = true)
                        _processingVoice.value = false
                        triggerSpokenReply(cmd.spokenReply)
                    }
                }
            }.onFailure { err ->
                _processingVoice.value = false
                _voiceError.value = err.localizedMessage ?: "Voice AI request failed."
            }
        }
    }

    private fun appendFeed(transcript: String, cmd: VoiceCommandResult, badge: String) {
        val feedItem = VoiceExecutionFeedItem(
            id = System.nanoTime(),
            transcript = transcript,
            result = cmd,
            executionBadge = badge
        )
        _executionFeed.value = (listOf(feedItem) + _executionFeed.value).take(12)
    }

    private suspend fun performResolvedVoiceAction(
        cmd: VoiceCommandResult,
        draft: JarvisPendingDraft?,
        rawTranscript: String
    ): String {
        val currentProducts = (productsState.value as? UiState.Success)?.data.orEmpty()
        val currentOrders = (ordersState.value as? UiState.Success)?.data.orEmpty()
        val currentLedger = (ledgerState.value as? UiState.Success)?.data.orEmpty()

        return when (cmd.actionType) {
            VoiceActionType.ADD_PRODUCT -> {
                val stableDocId = draft?.draftId?.takeIf { it.isNotBlank() }
                    ?: "vf_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val fallbackNameEn = cmd.productName.ifBlank { draft?.productName.orEmpty().ifBlank { "New Store Product" } }
                val fallbackNameReg = draft?.nameRegional?.takeIf { it.isNotBlank() } ?: fallbackNameEn
                val catDraft = cmd.productDraft ?: CatalogDraft(
                    nameEnglish = fallbackNameEn,
                    nameRegional = fallbackNameReg,
                    category = draft?.category.orEmpty().ifBlank { "General" },
                    priceInr = cmd.amountInr.takeIf { it > 0.0 } ?: draft?.priceInr ?: 500.0,
                    stockQty = cmd.quantity.coerceAtLeast(1),
                    lowStockThreshold = draft?.lowStockThreshold ?: 5,
                    unit = draft?.unit.orEmpty().ifBlank { "piece" },
                    variants = emptyList(),
                    hsnCode = cmd.hsnCode.ifBlank { "6205" },
                    gstRatePercent = GstCalculator.normalizeGstRate(cmd.gstRatePercent),
                    seoDescriptionEn = "$fallbackNameEn available on ONDC & WhatsApp storefront.",
                    seoDescriptionRegional = "$fallbackNameReg ONDC & WhatsApp par uplabdh.",
                    photoQualityFeedback = "Added via Jarvis Voice OS",
                    spokenConfirmation = cmd.spokenReply
                )
                if (shouldQueueWrites) {
                    runOrQueueOffline(
                        label = "Add SKU • ${catDraft.nameEnglish}",
                        detail = "₹${catDraft.priceInr.toInt()} • Qty ${catDraft.stockQty}",
                        dedupKey = "add_product_$stableDocId"
                    ) {
                        repository.addProduct(
                            userId = currentUserId,
                            draft = catDraft,
                            ondcPublished = true,
                            whatsappPublished = true,
                            photoThumbnailBase64 = null,
                            documentId = stableDocId
                        ).getOrThrow()
                    }
                    _statusBanner.value = "Offline Mode: Queued \"${catDraft.nameEnglish}\" for Cloud Sync"
                    "Queued Offline • Will Auto-Sync"
                } else {
                    val res = repository.addProduct(
                        userId = currentUserId,
                        draft = catDraft,
                        ondcPublished = true,
                        whatsappPublished = true,
                        photoThumbnailBase64 = null,
                        documentId = stableDocId
                    )
                    res.fold(
                        onSuccess = { newId ->
                            _latestAddedProductId.value = newId
                            _starterChecklist.value = _starterChecklist.value.copy(catalogDone = true)
                            _statusBanner.value = "Added \"${catDraft.nameEnglish}\" (${GstInvoicePdfGenerator.formatInr(catDraft.priceInr)}) to Catalog!"
                            "Added to Catalog • HSN ${catDraft.hsnCode}"
                        },
                        onFailure = { "Catalog Save Error" }
                    )
                }
            }

            VoiceActionType.UPDATE_STOCK -> {
                val targetProduct = draft?.matchedProductId?.let { id -> currentProducts.firstOrNull { it.id == id } }
                    ?: currentProducts.firstOrNull {
                        cmd.productName.isNotBlank() && it.nameEnglish.contains(cmd.productName, ignoreCase = true)
                    }
                if (targetProduct != null) {
                    val nextQty = (cmd.absoluteStock?.toLong() ?: (targetProduct.stockQty + cmd.stockDelta)).coerceAtLeast(0L)
                    if (shouldQueueWrites) {
                        runOrQueueOffline(
                            label = "Update Stock • ${targetProduct.nameEnglish}",
                            detail = "New Qty: $nextQty ${targetProduct.unit}"
                        ) {
                            repository.updateProductStockAndChannels(
                                userId = currentUserId,
                                productId = targetProduct.id,
                                newStockQty = nextQty,
                                ondcPublished = targetProduct.ondcPublished,
                                whatsappPublished = targetProduct.whatsappPublished
                            )
                        }
                        "Queued Offline • Will Auto-Sync"
                    } else {
                        val res = repository.updateProductStockAndChannels(
                            userId = currentUserId,
                            productId = targetProduct.id,
                            newStockQty = nextQty,
                            ondcPublished = targetProduct.ondcPublished,
                            whatsappPublished = targetProduct.whatsappPublished
                        )
                        res.fold(
                            onSuccess = {
                                _statusBanner.value = "${targetProduct.nameEnglish} stock updated to $nextQty ${targetProduct.unit}"
                                "Stock → $nextQty ${targetProduct.unit}"
                            },
                            onFailure = { "Stock Update Failed" }
                        )
                    }
                } else {
                    "Product Not Found in Catalog"
                }
            }

            VoiceActionType.ADD_SALE -> {
                val amount = cmd.amountInr.takeIf { it > 0.0 } ?: 500.0
                val itemDesc = cmd.productName.ifBlank { rawTranscript.take(80) }
                val matchedProduct = draft?.matchedProductId?.let { id -> currentProducts.firstOrNull { it.id == id } }
                    ?: currentProducts.firstOrNull {
                        cmd.productName.isNotBlank() &&
                            (it.nameEnglish.contains(cmd.productName, ignoreCase = true) ||
                                cmd.productName.contains(it.nameEnglish.substringBefore(" "), ignoreCase = true))
                    }
                if (shouldQueueWrites) {
                    runOrQueueOffline(
                        label = "Log Sale • ₹${amount.toInt()}",
                        detail = "${cmd.quantity}x $itemDesc (${cmd.paymentMode})"
                    ) {
                        repository.addLedgerEntry(
                            userId = currentUserId,
                            entryType = "SALE",
                            partyName = cmd.partyName.ifBlank { "Walk-in Customer" },
                            description = "${cmd.quantity}x $itemDesc",
                            amountInr = amount,
                            gstRatePercent = cmd.gstRatePercent,
                            hsnCode = cmd.hsnCode,
                            paymentMode = cmd.paymentMode,
                            settled = true
                        )
                        if (matchedProduct != null) {
                            repository.updateProductStockAndChannels(
                                userId = currentUserId,
                                productId = matchedProduct.id,
                                newStockQty = (matchedProduct.stockQty - cmd.quantity).coerceAtLeast(0L),
                                ondcPublished = matchedProduct.ondcPublished,
                                whatsappPublished = matchedProduct.whatsappPublished
                            )
                        }
                    }
                    _starterChecklist.value = _starterChecklist.value.copy(orderOrBillDone = true)
                    "Queued Offline • Will Auto-Sync"
                } else {
                    val res = repository.addLedgerEntry(
                        userId = currentUserId,
                        entryType = "SALE",
                        partyName = cmd.partyName.ifBlank { "Walk-in Customer" },
                        description = "${cmd.quantity}x $itemDesc",
                        amountInr = amount,
                        gstRatePercent = cmd.gstRatePercent,
                        hsnCode = cmd.hsnCode,
                        paymentMode = cmd.paymentMode,
                        settled = true
                    )
                    if (matchedProduct != null) {
                        repository.updateProductStockAndChannels(
                            userId = currentUserId,
                            productId = matchedProduct.id,
                            newStockQty = (matchedProduct.stockQty - cmd.quantity).coerceAtLeast(0L),
                            ondcPublished = matchedProduct.ondcPublished,
                            whatsappPublished = matchedProduct.whatsappPublished
                        )
                    }
                    _starterChecklist.value = _starterChecklist.value.copy(orderOrBillDone = true)
                    res.fold(
                        onSuccess = { inv -> "GST Sale Logged • $inv" },
                        onFailure = { "Sale Save Error" }
                    )
                }
            }

            VoiceActionType.ADD_UDHAAR -> {
                val amount = cmd.amountInr.takeIf { it > 0.0 } ?: 500.0
                if (shouldQueueWrites) {
                    runOrQueueOffline(
                        label = "Add Udhaar • ${cmd.partyName.ifBlank { "Customer" }}",
                        detail = "₹${amount.toInt()}"
                    ) {
                        repository.addLedgerEntry(
                            userId = currentUserId,
                            entryType = "UDHAAR_GIVEN",
                            partyName = cmd.partyName.ifBlank { "Customer" },
                            description = cmd.summaryDetail.ifBlank { rawTranscript.take(120) },
                            amountInr = amount,
                            gstRatePercent = 0,
                            hsnCode = null,
                            paymentMode = "UDHAAR",
                            settled = false
                        )
                    }
                    "Queued Offline • Will Auto-Sync"
                } else {
                    val res = repository.addLedgerEntry(
                        userId = currentUserId,
                        entryType = "UDHAAR_GIVEN",
                        partyName = cmd.partyName.ifBlank { "Customer" },
                        description = cmd.summaryDetail.ifBlank { rawTranscript.take(120) },
                        amountInr = amount,
                        gstRatePercent = 0,
                        hsnCode = null,
                        paymentMode = "UDHAAR",
                        settled = false
                    )
                    res.fold(
                        onSuccess = { "Udhaar Recorded in Khata" },
                        onFailure = { "Udhaar Save Error" }
                    )
                }
            }

            VoiceActionType.SETTLE_UDHAAR -> {
                val targetLedger = draft?.matchedLedgerId?.let { id -> currentLedger.firstOrNull { it.id == id } }
                    ?: currentLedger.firstOrNull {
                        it.entryType == "UDHAAR_GIVEN" && !it.settled &&
                            (cmd.partyName.isBlank() || it.partyName.contains(cmd.partyName, ignoreCase = true))
                    }
                if (targetLedger != null) {
                    val mode = cmd.paymentMode.ifBlank { "UPI" }
                    if (shouldQueueWrites) {
                        runOrQueueOffline(
                            label = "Settle Udhaar • ${targetLedger.partyName}",
                            detail = "₹${targetLedger.amountInr.toInt()} via $mode"
                        ) {
                            repository.settleLedgerEntry(currentUserId, targetLedger.id, mode)
                        }
                        "Queued Offline • Will Auto-Sync"
                    } else {
                        val res = repository.settleLedgerEntry(currentUserId, targetLedger.id, mode)
                        res.fold(
                            onSuccess = {
                                _statusBanner.value = "Cleared ${GstInvoicePdfGenerator.formatInr(targetLedger.amountInr)} Udhaar for ${targetLedger.partyName}"
                                "Udhaar Cleared • $mode"
                            },
                            onFailure = { "Udhaar Settle Error" }
                        )
                    }
                } else {
                    "No Matching Pending Udhaar"
                }
            }

            VoiceActionType.ADD_EXPENSE -> {
                val amount = cmd.amountInr.takeIf { it > 0.0 } ?: 500.0
                if (shouldQueueWrites) {
                    runOrQueueOffline(
                        label = "Log Purchase • ₹${amount.toInt()}",
                        detail = cmd.partyName.ifBlank { "Wholesale Supplier" }
                    ) {
                        repository.addLedgerEntry(
                            userId = currentUserId,
                            entryType = "PURCHASE",
                            partyName = cmd.partyName.ifBlank { "Wholesale Supplier" },
                            description = cmd.productName.ifBlank { cmd.summaryDetail.ifBlank { rawTranscript.take(120) } },
                            amountInr = amount,
                            gstRatePercent = cmd.gstRatePercent,
                            hsnCode = cmd.hsnCode,
                            paymentMode = cmd.paymentMode,
                            settled = true
                        )
                    }
                    "Queued Offline • Will Auto-Sync"
                } else {
                    val res = repository.addLedgerEntry(
                        userId = currentUserId,
                        entryType = "PURCHASE",
                        partyName = cmd.partyName.ifBlank { "Wholesale Supplier" },
                        description = cmd.productName.ifBlank { cmd.summaryDetail.ifBlank { rawTranscript.take(120) } },
                        amountInr = amount,
                        gstRatePercent = cmd.gstRatePercent,
                        hsnCode = cmd.hsnCode,
                        paymentMode = cmd.paymentMode,
                        settled = true
                    )
                    res.fold(
                        onSuccess = { "Expense Logged" },
                        onFailure = { "Expense Save Error" }
                    )
                }
            }

            VoiceActionType.CONFIRM_PICKUP -> {
                val pendingOrder = draft?.matchedOrderId?.let { id -> currentOrders.firstOrNull { it.id == id } }
                    ?: currentOrders.firstOrNull { it.status == "NEW" }
                if (pendingOrder != null) {
                    val res = repository.scheduleOrderPickup(
                        userId = currentUserId,
                        orderId = pendingOrder.id,
                        courierPartner = cmd.courierPartner,
                        pickupSlot = cmd.pickupSlot
                    )
                    res.fold(
                        onSuccess = { awb -> "Pickup Booked • AWB $awb" },
                        onFailure = { "Pickup Booking Failed" }
                    )
                } else {
                    "No Pending Orders to Book"
                }
            }

            VoiceActionType.ADVANCE_ORDER -> {
                val order = draft?.matchedOrderId?.let { id -> currentOrders.firstOrNull { it.id == id } }
                    ?: currentOrders.firstOrNull { it.status == "PICKUP_SCHEDULED" || it.status == "DISPATCHED" }
                if (order != null) {
                    val nextStatus = draft?.description?.ifBlank { "DISPATCHED" } ?: "DISPATCHED"
                    repository.advanceOrderStatus(currentUserId, order.id, nextStatus).fold(
                        onSuccess = { "Order → $nextStatus" },
                        onFailure = { "Order Update Failed" }
                    )
                } else {
                    "No Active Order Found"
                }
            }

            VoiceActionType.OPEN_UPI_QR -> {
                val amt = cmd.amountInr.takeIf { it > 0.0 } ?: 0.0
                val party = cmd.partyName.orEmpty()
                _upiQrLaunchRequest.value = Triple(System.nanoTime(), amt, party)
                if (party.isNotBlank()) "UPI QR for $party" else "Opened UPI QR POS"
            }

            VoiceActionType.OPEN_BILL_SCANNER -> {
                openSupplierBillScanner()
                "Opened Bill Scanner (ITC)"
            }

            VoiceActionType.OPEN_CAMPAIGN -> {
                _openCampaignRequest.value = System.nanoTime()
                "Opened Growth Studio"
            }

            VoiceActionType.OPEN_OCEN -> {
                _openOcenRequest.value = System.nanoTime()
                "Opened OCEN Simulator"
            }

            VoiceActionType.EOD_BRIEFING -> {
                _openEodBriefingRequest.value = System.nanoTime()
                "Opened Dukaan Close Briefing"
            }

            VoiceActionType.NAVIGATE_TAB -> {
                cmd.targetTabIndex?.let { tab ->
                    _navigationRequest.value = System.nanoTime() to tab
                }
                "Navigated"
            }

            VoiceActionType.CATALOG_INTENT -> {
                _navigationRequest.value = System.nanoTime() to 1
                openCatalogStudio(prefilledTranscript = rawTranscript)
                "Opened Photo + Voice Studio"
            }

            else -> "Live Business Intelligence"
        }
    }

    // --- ORDERS & LOGISTICS ---

    fun placeStorefrontOrder(
        product: Product,
        buyerName: String,
        buyerCity: String,
        quantity: Int,
        channel: String = "ONDC",
        paymentMode: String = "UPI_PAID",
        respectBusyState: Boolean = false
    ) {
        viewModelScope.launch {
            val orderResult = repository.createOrder(
                userId = currentUserId,
                buyerName = buyerName,
                buyerCity = buyerCity,
                buyerPhone = null,
                channel = channel,
                productName = product.nameEnglish,
                hsnCode = product.hsnCode,
                gstRatePercent = product.gstRatePercent.toInt(),
                quantity = quantity,
                unitPriceInr = product.priceInr,
                paymentMode = paymentMode
            )
            orderResult.onSuccess { createdOrder ->
                repository.updateProductStockAndChannels(
                    userId = currentUserId,
                    productId = product.id,
                    newStockQty = (product.stockQty - quantity).coerceAtLeast(0L),
                    ondcPublished = product.ondcPublished,
                    whatsappPublished = product.whatsappPublished
                )
                repository.addLedgerEntry(
                    userId = currentUserId,
                    entryType = "SALE",
                    partyName = "${createdOrder.buyerName} (${createdOrder.buyerCity})",
                    description = "${createdOrder.channel} Order ${createdOrder.orderNumber}: ${createdOrder.quantity}x ${createdOrder.productName}",
                    amountInr = createdOrder.totalAmountInr,
                    gstRatePercent = createdOrder.gstRatePercent.toInt(),
                    hsnCode = createdOrder.hsnCode,
                    paymentMode = if (paymentMode == "UPI_PAID") "UPI" else "CASH",
                    settled = paymentMode == "UPI_PAID",
                    invoiceNumber = createdOrder.orderNumber
                )

                val alertSpeech = when (_selectedDialect.value) {
                    VoiceDialect.MARATHI ->
                        "${createdOrder.buyerCity} madhun navin $channel order aali aahe — ${createdOrder.quantity} ${createdOrder.productName}, ${createdOrder.totalAmountInr.toInt()} rupaye UPI paid. Pickup book karaycha ka?"
                    VoiceDialect.TAMIL ->
                        "${createdOrder.buyerCity} il irundhu pudhiya $channel order vandhulladhu — ${createdOrder.quantity} ${createdOrder.productName}, ${createdOrder.totalAmountInr.toInt()} roobai UPI paid. Pickup book pannalama?"
                    VoiceDialect.ENGLISH_IN ->
                        "New $channel order from ${createdOrder.buyerCity}: ${createdOrder.quantity} ${createdOrder.productName}, ${createdOrder.totalAmountInr.toInt()} rupees UPI paid. Shall I book courier pickup?"
                    VoiceDialect.HINDI ->
                        "${createdOrder.buyerCity} se naya $channel order aaya hai — ${createdOrder.quantity} ${createdOrder.productName}, ${createdOrder.totalAmountInr.toInt()} rupaye UPI paid. Pickup book karein?"
                }
                deliverSmartEvent(
                    title = "New $channel Order • ${GstInvoicePdfGenerator.formatInr(createdOrder.totalAmountInr)}",
                    subtitle = "${createdOrder.buyerName} (${createdOrder.buyerCity}) ordered ${createdOrder.quantity}x ${createdOrder.productName}",
                    bannerCategory = AlertBannerCategory.ORDER,
                    notifCategory = NotificationCategory.ORDER,
                    sourceLabel = "$channel Storefront",
                    amountInr = createdOrder.totalAmountInr,
                    actionLabel = "View",
                    targetTabIndex = 2,
                    voiceScript = alertSpeech,
                    respectBusyState = respectBusyState
                )
            }.onFailure { err ->
                _statusBanner.value = "Order creation failed: ${err.localizedMessage}"
            }
        }
    }

    fun bookCourierPickup(order: Order, courierPartner: String, pickupSlot: String) {
        viewModelScope.launch {
            repository.scheduleOrderPickup(
                userId = currentUserId,
                orderId = order.id,
                courierPartner = courierPartner,
                pickupSlot = pickupSlot
            ).onSuccess { trackingId ->
                _statusBanner.value = "Courier pickup booked ($courierPartner • $pickupSlot • AWB $trackingId)"
                _starterChecklist.value = _starterChecklist.value.copy(orderOrBillDone = true)
                triggerSpokenReply(
                    "Pickup confirm ho gaya hai. $courierPartner $pickupSlot ko aayega. Tracking number $trackingId buyer ko WhatsApp par bhej sakte hain."
                )
            }.onFailure { err ->
                _statusBanner.value = "Pickup booking failed: ${err.localizedMessage}"
            }
        }
    }

    fun updateOrderStatus(order: Order, nextStatus: String) {
        viewModelScope.launch {
            repository.advanceOrderStatus(currentUserId, order.id, nextStatus)
                .onSuccess {
                    _statusBanner.value = "Order ${order.orderNumber} marked as ${nextStatus.replace("_", " ")}"
                }
                .onFailure { err ->
                    _statusBanner.value = "Status update failed: ${err.localizedMessage}"
                }
        }
    }

    fun settleUdhaar(
        entry: LedgerEntry,
        mode: String = "UPI",
        sourceLabel: String = "Udhaar Clearance",
        respectBusyState: Boolean = false
    ) {
        viewModelScope.launch {
            repository.settleLedgerEntry(currentUserId, entry.id, mode)
                .onSuccess {
                    val speech = when (_selectedDialect.value) {
                        VoiceDialect.MARATHI -> "${entry.partyName} che ${entry.amountInr.toInt()} rupaye udhaar $mode ne clear zale aahe."
                        VoiceDialect.TAMIL -> "${entry.partyName} in ${entry.amountInr.toInt()} roobai kadan $mode il clear aagivittadhu."
                        VoiceDialect.ENGLISH_IN -> "Payment cleared! Received ${entry.amountInr.toInt()} rupees from ${entry.partyName} via $mode. Udhaar settled."
                        VoiceDialect.HINDI -> "${entry.partyName} ka ${entry.amountInr.toInt()} rupaye udhaar $mode par clear ho gaya hai. Khata update kar diya hai."
                    }
                    deliverSmartEvent(
                        title = "Udhaar Cleared • ${GstInvoicePdfGenerator.formatInr(entry.amountInr)}",
                        subtitle = "${entry.partyName} cleared pending Udhaar via $mode",
                        bannerCategory = AlertBannerCategory.PAYMENT,
                        notifCategory = NotificationCategory.UDHAAR_CLEARED,
                        sourceLabel = sourceLabel,
                        amountInr = entry.amountInr,
                        actionLabel = "Khata",
                        targetTabIndex = 3,
                        voiceScript = speech,
                        respectBusyState = respectBusyState
                    )
                }
                .onFailure { err ->
                    _statusBanner.value = "Settle failed: ${err.localizedMessage}"
                }
        }
    }

    // --- EXTERNAL / REMOTE PAYMENT & UDHAAR CLEARANCE SIMULATOR ---

    fun cancelScheduledRemoteEvent() {
        remoteEventJob?.cancel()
        remoteEventJob = null
        _scheduledRemoteEvent.value = null
    }

    fun scheduleExternalEvent(
        type: RemoteSimulationType,
        delaySeconds: Int,
        customParty: String = "",
        customAmount: Double? = null
    ) {
        remoteEventJob?.cancel()
        val cleanDelay = delaySeconds.coerceIn(0, 60)
        if (cleanDelay == 0) {
            _scheduledRemoteEvent.value = null
            fireExternalEventNow(type, customParty, customAmount, sourceLabel = "Remote Payment Trigger")
            return
        }

        val eventId = System.nanoTime()
        remoteEventJob = viewModelScope.launch {
            for (sec in cleanDelay downTo 1) {
                _scheduledRemoteEvent.value = ScheduledRemoteEvent(
                    id = eventId,
                    label = type.label,
                    remainingSeconds = sec
                )
                delay(1000L)
            }
            _scheduledRemoteEvent.value = null
            fireExternalEventNow(type, customParty, customAmount, sourceLabel = "External Payment Gateway")
        }
    }

    fun handleExternalDeepLinkPayment(
        typeRaw: String,
        partyRaw: String,
        amountRaw: Double?
    ) {
        if (!isGuestDemo) {
            _statusBanner.value = GUEST_ONLY_SIMULATOR_NOTICE
            deliverSmartEvent(
                title = "Guest Mode Required",
                subtitle = GUEST_ONLY_SIMULATOR_NOTICE,
                bannerCategory = AlertBannerCategory.PAYMENT,
                notifCategory = NotificationCategory.SYSTEM,
                sourceLabel = "External Webhook",
                voiceScript = GUEST_ONLY_SIMULATOR_NOTICE
            )
            return
        }
        val type = when (typeRaw.lowercase()) {
            "udhaar", "udhaar_clear", "clear_udhaar" -> RemoteSimulationType.UDHAAR_CLEARANCE
            "order", "ondc" -> RemoteSimulationType.ONDC_ORDER
            else -> RemoteSimulationType.UPI_PAYMENT
        }
        fireExternalEventNow(
            type = type,
            customParty = partyRaw,
            customAmount = amountRaw,
            sourceLabel = "External Deep-Link Webhook"
        )
    }

    private fun fireExternalEventNow(
        type: RemoteSimulationType,
        customParty: String,
        customAmount: Double?,
        sourceLabel: String
    ) {
        when (type) {
            RemoteSimulationType.UDHAAR_CLEARANCE -> {
                val ledger = (ledgerState.value as? UiState.Success)?.data.orEmpty()
                val pendingList = ledger.filter { it.entryType == "UDHAAR_GIVEN" && !it.settled }
                val target = if (customParty.isNotBlank()) {
                    pendingList.firstOrNull { it.partyName.contains(customParty, ignoreCase = true) } ?: pendingList.firstOrNull()
                } else {
                    pendingList.firstOrNull()
                }
                if (target != null) {
                    settleUdhaar(
                        entry = target,
                        mode = "UPI",
                        sourceLabel = sourceLabel,
                        respectBusyState = true
                    )
                } else {
                    val amount = customAmount?.takeIf { it > 0.0 } ?: 1850.0
                    val party = customParty.ifBlank { "Suresh Textiles" }
                    recordRemoteUpiClearance(party, amount, sourceLabel, isUdhaarLabel = true)
                }
            }

            RemoteSimulationType.UPI_PAYMENT -> {
                val amount = customAmount?.takeIf { it > 0.0 } ?: 1450.0
                val party = customParty.ifBlank { "Ankit Verma (GPay UPI)" }
                recordRemoteUpiClearance(party, amount, sourceLabel, isUdhaarLabel = false)
            }

            RemoteSimulationType.ONDC_ORDER -> {
                simulateStageOrder(channel = "ONDC", respectBusyState = true)
            }
        }
    }

    private fun recordRemoteUpiClearance(
        party: String,
        amount: Double,
        sourceLabel: String,
        isUdhaarLabel: Boolean
    ) {
        viewModelScope.launch {
            repository.addLedgerEntry(
                userId = currentUserId,
                entryType = "SALE",
                partyName = party,
                description = if (isUdhaarLabel) "Remote Udhaar UPI Clearance" else "Remote UPI Payment Cleared",
                amountInr = amount,
                gstRatePercent = 5,
                hsnCode = "6205",
                paymentMode = "UPI",
                settled = true
            )
            val titlePrefix = if (isUdhaarLabel) "Udhaar Cleared" else "Payment Cleared"
            val speech = when (_selectedDialect.value) {
                VoiceDialect.MARATHI -> "${amount.toInt()} rupaye $party kadun UPI payment clear zale aahe."
                VoiceDialect.TAMIL -> "${amount.toInt()} roobai $party idam irundhu UPI payment clear aagivittadhu."
                VoiceDialect.ENGLISH_IN -> "$titlePrefix! Received ${amount.toInt()} rupees from $party via UPI. Ledger updated."
                VoiceDialect.HINDI -> "${amount.toInt()} rupaye $party se UPI par clear ho gaye hain. Khata update ho gaya hai."
            }
            deliverSmartEvent(
                title = "$titlePrefix • ${GstInvoicePdfGenerator.formatInr(amount)}",
                subtitle = "$party paid via UPI • Synced automatically to GST Khata",
                bannerCategory = AlertBannerCategory.PAYMENT,
                notifCategory = if (isUdhaarLabel) NotificationCategory.UDHAAR_CLEARED else NotificationCategory.PAYMENT,
                sourceLabel = sourceLabel,
                amountInr = amount,
                actionLabel = "Khata",
                targetTabIndex = 3,
                voiceScript = speech,
                respectBusyState = true
            )
        }
    }

    // --- HACKATHON LIVE STAGE SIMULATOR ACTIONS ---

    fun simulateStageOrder(channel: String = "ONDC", respectBusyState: Boolean = true) {
        if (!isGuestDemo) {
            _statusBanner.value = GUEST_ONLY_SIMULATOR_NOTICE
            deliverSmartEvent(
                title = "Guest Mode Required",
                subtitle = GUEST_ONLY_SIMULATOR_NOTICE,
                bannerCategory = AlertBannerCategory.ORDER,
                notifCategory = NotificationCategory.SYSTEM,
                sourceLabel = "Demo Lab",
                voiceScript = GUEST_ONLY_SIMULATOR_NOTICE
            )
            return
        }
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        val buyers = listOf(
            Triple("Vikram Kulkarni", "Pune", 2),
            Triple("Meenakshi Iyer", "Bengaluru", 1),
            Triple("Rohan Deshpande", "Mumbai", 3),
            Triple("Aditi Joshi", "Jaipur", 2),
            Triple("Karthik Nair", "Kochi", 1)
        )
        val (buyerName, buyerCity, qty) = buyers[stageOrderCounter % buyers.size]
        stageOrderCounter++

        val pickedProduct = products.firstOrNull { it.stockQty >= qty }
            ?: products.firstOrNull()
            ?: Product(
                id = "sim_sku",
                nameEnglish = "Jaipur Handblock Cotton Kurta",
                hsnCode = "6205",
                gstRatePercent = 5L,
                priceInr = 850.0,
                stockQty = 15L
            )

        if (products.isNotEmpty()) {
            placeStorefrontOrder(
                product = pickedProduct,
                buyerName = buyerName,
                buyerCity = buyerCity,
                quantity = qty,
                channel = channel,
                paymentMode = "UPI_PAID",
                respectBusyState = respectBusyState
            )
        } else {
            viewModelScope.launch {
                val res = repository.createOrder(
                    userId = currentUserId,
                    buyerName = buyerName,
                    buyerCity = buyerCity,
                    buyerPhone = null,
                    channel = channel,
                    productName = pickedProduct.nameEnglish,
                    hsnCode = pickedProduct.hsnCode,
                    gstRatePercent = pickedProduct.gstRatePercent.toInt(),
                    quantity = qty,
                    unitPriceInr = pickedProduct.priceInr,
                    paymentMode = "UPI_PAID"
                )
                res.onSuccess { order ->
                    repository.addLedgerEntry(
                        userId = currentUserId,
                        entryType = "SALE",
                        partyName = "${order.buyerName} (${order.buyerCity})",
                        description = "${order.channel} Order ${order.orderNumber}: ${order.quantity}x ${order.productName}",
                        amountInr = order.totalAmountInr,
                        gstRatePercent = order.gstRatePercent.toInt(),
                        hsnCode = order.hsnCode,
                        paymentMode = "UPI",
                        settled = true,
                        invoiceNumber = order.orderNumber
                    )
                    deliverSmartEvent(
                        title = "New $channel Order • ${GstInvoicePdfGenerator.formatInr(order.totalAmountInr)}",
                        subtitle = "$buyerName ($buyerCity) ordered ${qty}x ${order.productName} (UPI Paid)",
                        bannerCategory = AlertBannerCategory.ORDER,
                        notifCategory = NotificationCategory.ORDER,
                        sourceLabel = "$channel Storefront",
                        amountInr = order.totalAmountInr,
                        actionLabel = "View",
                        targetTabIndex = 2,
                        voiceScript = "$buyerCity se naya $channel order aaya hai — $qty ${order.productName}, ${order.totalAmountInr.toInt()} rupaye UPI paid. Pickup book karein?",
                        respectBusyState = respectBusyState
                    )
                }
            }
        }
    }

    fun simulateStageUpiUdhaarReceived() {
        if (!isGuestDemo) {
            _statusBanner.value = GUEST_ONLY_SIMULATOR_NOTICE
            deliverSmartEvent(
                title = "Guest Mode Required",
                subtitle = GUEST_ONLY_SIMULATOR_NOTICE,
                bannerCategory = AlertBannerCategory.PAYMENT,
                notifCategory = NotificationCategory.SYSTEM,
                sourceLabel = "UPI Simulator",
                voiceScript = GUEST_ONLY_SIMULATOR_NOTICE
            )
            return
        }
        fireExternalEventNow(
            type = RemoteSimulationType.UDHAAR_CLEARANCE,
            customParty = "",
            customAmount = null,
            sourceLabel = "UPI Udhaar Clearance"
        )
    }

    fun triggerStageLowStockAlert() {
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        val lowItems = products.filter { it.stockQty <= 5L }
        val topItem = lowItems.firstOrNull() ?: products.minByOrNull { it.stockQty }

        val title = if (lowItems.isNotEmpty()) {
            "Low Stock Alert • ${lowItems.size} SKU${if (lowItems.size > 1) "s" else ""} Running Out"
        } else {
            "Restock Check • Inventory Alert"
        }
        val subtitle = if (topItem != null) {
            "${topItem.nameEnglish} has only ${topItem.stockQty} ${topItem.unit} left. Reorder before festive rush!"
        } else {
            "Add your fast-selling SKUs in Catalog to get automatic low-stock voice alerts."
        }
        val spoken = if (topItem != null) {
            "Dhyan dein! ${topItem.nameEnglish} ka stock sirf ${topItem.stockQty} ${topItem.unit} bacha hai. Jaldi restock karein."
        } else {
            "Aapka stock check complete hai."
        }

        deliverSmartEvent(
            title = title,
            subtitle = subtitle,
            bannerCategory = AlertBannerCategory.LOW_STOCK,
            notifCategory = NotificationCategory.LOW_STOCK,
            sourceLabel = "Inventory Watch",
            actionLabel = "Catalog",
            targetTabIndex = 1,
            voiceScript = spoken,
            respectBusyState = true
        )
    }

    fun recordUpiQrCounterPayment(
        amountInr: Double,
        customerName: String,
        gstRatePercent: Int,
        note: String
    ) {
        val safeAmount = amountInr.coerceAtLeast(1.0)
        val party = customerName.trim().ifBlank { "UPI Counter Customer" }
        val desc = note.trim().ifBlank { "Instant UPI QR Counter Sale" }
        val normalizedGst = GstCalculator.normalizeGstRate(gstRatePercent)

        viewModelScope.launch {
            repository.addLedgerEntry(
                userId = currentUserId,
                entryType = "SALE",
                partyName = party,
                description = desc,
                amountInr = safeAmount,
                gstRatePercent = normalizedGst,
                hsnCode = "9997",
                paymentMode = "UPI",
                settled = true
            ).onSuccess { invoiceNum ->
                _starterChecklist.value = _starterChecklist.value.copy(orderOrBillDone = true)
                val spoken = when (_selectedDialect.value) {
                    VoiceDialect.MARATHI -> "${safeAmount.toInt()} rupaye $party kadun UPI QR var prapt zale. GST bill $invoiceNum save zale aahe."
                    VoiceDialect.TAMIL -> "${safeAmount.toInt()} roobai $party idam irundhu UPI QR vazhiyaga vandhulladhu. GST bill save aagivittadhu."
                    VoiceDialect.ENGLISH_IN -> "Received ${safeAmount.toInt()} rupees from $party via UPI QR. GST sale logged."
                    VoiceDialect.HINDI -> "${safeAmount.toInt()} rupaye $party se UPI QR par prapt hue. GST Khata update ho gaya hai."
                }
                deliverSmartEvent(
                    title = "UPI Soundbox • ${GstInvoicePdfGenerator.formatInr(safeAmount)} Received",
                    subtitle = "$party paid via UPI QR • Logged to GST Khata ($invoiceNum)",
                    bannerCategory = AlertBannerCategory.PAYMENT,
                    notifCategory = NotificationCategory.PAYMENT,
                    sourceLabel = "UPI QR POS",
                    amountInr = safeAmount,
                    actionLabel = "Khata",
                    targetTabIndex = 3,
                    voiceScript = spoken,
                    respectBusyState = false
                )
            }.onFailure { err ->
                _statusBanner.value = "Could not log UPI sale: ${err.localizedMessage}"
            }
        }
    }

    fun deleteLedgerEntry(entry: LedgerEntry) {
        viewModelScope.launch {
            repository.deleteLedgerEntry(currentUserId, entry.id)
                .onSuccess { _statusBanner.value = "Deleted ledger entry" }
                .onFailure { err -> _statusBanner.value = "Delete failed: ${err.localizedMessage}" }
        }
    }

    fun replaySpeech(text: String) {
        triggerSpokenReply(text)
    }
}
