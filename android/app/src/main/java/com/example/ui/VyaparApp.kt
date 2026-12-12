package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.signOutMerchant
import com.example.data.GuestDemoRepository
import com.example.data.MerchantProfile
import com.example.data.UiState
import com.example.data.VoiceDialect
import com.example.data.VyaparAiEngine
import com.example.data.VyaparRepository
import com.example.ui.components.AlertBannerCategory
import com.example.ui.components.FloatingDockTab
import com.example.ui.components.FloatingGlassBottomDock
import com.example.ui.components.InAppGlassAlertBanner
import com.example.ui.components.LiveSoundboxSpeakingPill
import com.example.ui.components.VyaparHaptics
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.EodBriefingSheet
import com.example.ui.screens.GrowthCampaignSheet
import com.example.ui.screens.HackathonAdminSheet
import com.example.ui.screens.HelpQuickMenuSheet
import com.example.ui.screens.InteractiveWalkthroughOverlay
import com.example.ui.screens.KhataGstScreen
import com.example.ui.screens.KineticDemoReelOverlay
import com.example.ui.screens.LanguagePickerSheet
import com.example.ui.screens.MerchantProfileSheet
import com.example.ui.screens.NotificationCenterSheet
import com.example.ui.screens.OcenCreditSimulatorSheet
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.SupplierBillScannerSheet
import com.example.ui.screens.UpiQrPosSheet
import com.example.ui.screens.VYAPAR_WALKTHROUGH_STEPS
import com.example.ui.screens.VoiceCommandGuideSheet
import com.example.ui.screens.VoiceHomeScreen
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.ThemePreference
import com.example.util.ArrScrollVelocityEffect
import com.example.util.HighRefreshFramePacingEffect
import com.example.util.LiveFpsHudOverlay
import com.example.util.NetworkConnectivityMonitor
import com.example.util.VoiceSpeechController
import com.example.util.VyaparNotificationManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
data class ExternalPaymentTrigger(
    val id: Long,
    val type: String,
    val party: String,
    val amount: Double?
)

private enum class VyaparDestination(
    val routeId: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    VOICE_OS("voice_os", R.string.tab_voice_os, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    CATALOG("catalog", R.string.tab_catalog, Icons.Filled.Storefront, Icons.Outlined.Storefront),
    ORDERS("orders", R.string.tab_orders, Icons.Filled.LocalShipping, Icons.Outlined.LocalShipping),
    KHATA("khata", R.string.tab_khata, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
}

@Composable
fun VyaparAppRoot(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    onSelectTheme: (ThemePreference) -> Unit = {},
    externalTrigger: ExternalPaymentTrigger? = null,
    onConsumeExternalTrigger: () -> Unit = {},
    auth: FirebaseAuth = Firebase.auth
) {
    HighRefreshFramePacingEffect()
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isGuestDemoMode by rememberSaveable { mutableStateOf(false) }
    var showDemoReel by rememberSaveable { mutableStateOf(false) }

    val user = currentUser
    LaunchedEffect(user) {
        if (user != null && isGuestDemoMode) {
            isGuestDemoMode = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            user != null -> {
                key(user.uid) {
                    VyaparSessionApp(
                        currentUserId = user.uid,
                        userDisplayName = user.displayName ?: "Bharat Merchant",
                        userEmail = user.email,
                        isGuestDemo = false,
                        themePreference = themePreference,
                        onSelectTheme = onSelectTheme,
                        externalTrigger = externalTrigger,
                        onConsumeExternalTrigger = onConsumeExternalTrigger,
                        onWatchDemoReel = { showDemoReel = true },
                        onExitGuestDemo = {}
                    )
                }
            }

            isGuestDemoMode -> {
                key(GuestDemoRepository.GUEST_UID) {
                    VyaparSessionApp(
                        currentUserId = GuestDemoRepository.GUEST_UID,
                        userDisplayName = "Ananya Deshmukh",
                        userEmail = null,
                        isGuestDemo = true,
                        themePreference = themePreference,
                        onSelectTheme = onSelectTheme,
                        externalTrigger = externalTrigger,
                        onConsumeExternalTrigger = onConsumeExternalTrigger,
                        onWatchDemoReel = { showDemoReel = true },
                        onExitGuestDemo = { isGuestDemoMode = false }
                    )
                }
            }

            else -> {
                val isDarkNow = LocalVyaparGlass.current.isDark
                AuthScreen(
                    onAuthSuccess = { isGuestDemoMode = false },
                    onEnterGuestDemo = { isGuestDemoMode = true },
                    onWatchDemoReel = { showDemoReel = true },
                    onToggleTheme = {
                        onSelectTheme(if (isDarkNow) ThemePreference.LIGHT else ThemePreference.DARK)
                    }
                )
            }
        }

        if (showDemoReel) {
            KineticDemoReelOverlay(
                onDismiss = { showDemoReel = false }
            )
        }
    }
}

@Composable
private fun VyaparSessionApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    isGuestDemo: Boolean,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    externalTrigger: ExternalPaymentTrigger?,
    onConsumeExternalTrigger: () -> Unit,
    onWatchDemoReel: () -> Unit,
    onExitGuestDemo: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalVyaparGlass.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var notificationsGranted by remember {
        mutableStateOf(VyaparNotificationManager.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted || VyaparNotificationManager.hasNotificationPermission(context)
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val viewModel: VyaparViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val dataSource = if (isGuestDemo) {
                    GuestDemoRepository()
                } else {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    VyaparRepository(db)
                }
                VyaparViewModel(
                    repository = dataSource,
                    aiEngine = VyaparAiEngine(),
                    currentUserId = currentUserId,
                    defaultOwnerName = userDisplayName,
                    isGuestDemo = isGuestDemo
                )
            }
        }
    )

    DisposableEffect(viewModel) {
        onDispose { viewModel.cancelJarvisSession() }
    }

    val speechController = remember(context.applicationContext) {
        VoiceSpeechController(context.applicationContext)
    }
    val offlineSpeechSetup by speechController.offlineSpeechSetup.collectAsStateWithLifecycle()
    LaunchedEffect(speechController) { speechController.prepareOfflineSpeech() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, speechController) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> speechController.setAppForeground(true)
                Lifecycle.Event.ON_PAUSE -> speechController.setAppForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            speechController.release()
        }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val ledgerState by viewModel.ledgerState.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val selectedDialect by viewModel.selectedDialect.collectAsStateWithLifecycle()
    val aiMode by viewModel.aiMode.collectAsStateWithLifecycle()
    val jarvisState by viewModel.jarvisState.collectAsStateWithLifecycle()
    val speechState by speechController.state.collectAsStateWithLifecycle()
    val processingVoice by viewModel.processingVoice.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val lastVoiceTranscript by viewModel.lastVoiceTranscript.collectAsStateWithLifecycle()
    val voiceSaveState by viewModel.voiceSaveState.collectAsStateWithLifecycle()
    val executionFeed by viewModel.executionFeed.collectAsStateWithLifecycle()
    val studioState by viewModel.catalogStudio.collectAsStateWithLifecycle()
    val latestAddedProductId by viewModel.latestAddedProductId.collectAsStateWithLifecycle()
    val navigationRequest by viewModel.navigationRequest.collectAsStateWithLifecycle()
    val upiQrLaunchRequest by viewModel.upiQrLaunchRequest.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val liveAlertBanner by viewModel.liveAlertBanner.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val scheduledRemoteEvent by viewModel.scheduledRemoteEvent.collectAsStateWithLifecycle()
    val spokenEvent by viewModel.spokenEvent.collectAsStateWithLifecycle()
    val savingOnboarding by viewModel.savingOnboarding.collectAsStateWithLifecycle()
    val starterChecklist by viewModel.starterChecklist.collectAsStateWithLifecycle()
    val supplierBillState by viewModel.supplierBillState.collectAsStateWithLifecycle()
    val isEffectivelyOffline by viewModel.isEffectivelyOffline.collectAsStateWithLifecycle()
    val simulateAirplaneMode by viewModel.simulateAirplaneMode.collectAsStateWithLifecycle()
    val offlineQueue by viewModel.offlineQueue.collectAsStateWithLifecycle()
    val openCampaignRequest by viewModel.openCampaignRequest.collectAsStateWithLifecycle()
    val openOcenRequest by viewModel.openOcenRequest.collectAsStateWithLifecycle()
    val openEodBriefingRequest by viewModel.openEodBriefingRequest.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(VyaparDestination.VOICE_OS) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showVoiceGuideSheet by remember { mutableStateOf(false) }
    var showLanguagePickerSheet by remember { mutableStateOf(false) }
    var showHelpMenuSheet by remember { mutableStateOf(false) }
    var showAdminLabSheet by remember { mutableStateOf(false) }
    var showNotificationCenter by remember { mutableStateOf(false) }
    var showUpiQrPosSheet by remember { mutableStateOf(false) }
    var showGrowthCampaignSheet by remember { mutableStateOf(false) }
    var showOcenSimulatorSheet by remember { mutableStateOf(false) }
    var showEodBriefingSheet by remember { mutableStateOf(false) }
    var upiQrInitialAmount by remember { mutableDoubleStateOf(850.0) }
    var upiQrInitialCustomer by remember { mutableStateOf("") }
    var showFpsHud by rememberSaveable { mutableStateOf(false) }

    // Preserved warm LazyListState per tab so switching tabs never drops scroll position!
    val homeListState = rememberLazyListState()
    val catalogListState = rememberLazyListState()
    val ordersListState = rememberLazyListState()
    val khataListState = rememberLazyListState()

    // Lock root Compose view to hardware-accelerated high-refresh pacing & feed ARR fling velocity
    HighRefreshFramePacingEffect()
    val activeListState = when (currentTab) {
        VyaparDestination.VOICE_OS -> homeListState
        VyaparDestination.CATALOG -> catalogListState
        VyaparDestination.ORDERS -> ordersListState
        VyaparDestination.KHATA -> khataListState
    }
    ArrScrollVelocityEffect(activeListState)

    val toggleQuickTheme: () -> Unit = {
        onSelectTheme(if (glass.isDark) ThemePreference.LIGHT else ThemePreference.DARK)
    }

    var showWalkthrough by rememberSaveable { mutableStateOf(false) }
    var walkthroughStep by rememberSaveable { mutableIntStateOf(0) }
    var autoTourTriggered by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Native Android System Voice Input Dialog fallback (bulletproof when headless SpeechRecognizer fails)
    var systemVoiceForStudio by remember { mutableStateOf(false) }
    val systemVoiceDialogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull { !it.isNullOrBlank() }
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                VyaparHaptics.voiceComplete(view)
                speechController.clearError()
                viewModel.clearVoiceError()
                if (systemVoiceForStudio) {
                    viewModel.updateStudioTranscript(spoken)
                } else {
                    viewModel.executeVoiceCommand(spoken, fromMic = true)
                }
            } else {
                VyaparHaptics.voicePause(view)
            }
        } else {
            VyaparHaptics.voicePause(view)
        }
    }
    val launchSystemVoiceDialog: (Boolean) -> Unit = { forStudio ->
        systemVoiceForStudio = forStudio
        speechController.stopListening(resumeWake = false)
        speechController.stopSpeaking()
        speechController.clearError()
        val prompt = if (forStudio) {
            "Describe your product, price & stock…"
        } else {
            "Speak your VyaparFlow command (${selectedDialect.nativeLabel})…"
        }
        val intent = speechController.buildCleanSpeechIntent(
            localeTag = selectedDialect.localeTag,
            prompt = prompt
        )
        try {
            VyaparHaptics.voiceStart(view)
            systemVoiceDialogLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            VyaparHaptics.voiceReject(view)
            scope.launch {
                snackbarHostState.showSnackbar("System voice input is not installed on this device. Use the Type bar or quick chips.")
            }
        }
    }

    val loadedProfile = (profileState as? UiState.Success)?.data
    val profile = loadedProfile ?: MerchantProfile(
        id = currentUserId,
        userId = currentUserId,
        ownerName = userDisplayName
    )

    // Keep "Hey Vyapar" wake-word recognizer synced with the merchant's selected dialect
    LaunchedEffect(selectedDialect) {
        speechController.updateWakeWordDialect(selectedDialect)
    }

    // Tactile HapticFeedbackConstants patterns for voice command start, pause, finish, and error across all screens
    LaunchedEffect(speechState.captureStartSeq) {
        if (speechState.captureStartSeq > 0L) {
            VyaparHaptics.voiceStart(view)
        }
    }
    LaunchedEffect(speechState.capturePauseSeq) {
        if (speechState.capturePauseSeq > 0L) {
            VyaparHaptics.voicePause(view)
        }
    }
    LaunchedEffect(speechState.captureFinishSeq) {
        if (speechState.captureFinishSeq > 0L) {
            VyaparHaptics.voiceComplete(view)
        }
    }
    LaunchedEffect(speechState.captureErrorSeq) {
        if (speechState.captureErrorSeq > 0L) {
            VyaparHaptics.voiceReject(view)
        }
    }
    LaunchedEffect(speechState.wakeWordTriggeredAt) {
        if (speechState.wakeWordTriggeredAt > 0L) {
            VyaparHaptics.voiceStart(view)
        }
    }
    LaunchedEffect(voiceSaveState?.id, voiceSaveState?.status) {
        when (voiceSaveState?.status) {
            VoiceDraftSyncStatus.SAVED,
            VoiceDraftSyncStatus.WAITING_TO_SYNC -> VyaparHaptics.voiceComplete(view)
            VoiceDraftSyncStatus.RETRY -> VyaparHaptics.voiceReject(view)
            null -> Unit
        }
    }
    LaunchedEffect(voiceError) {
        if (!voiceError.isNullOrBlank()) {
            VyaparHaptics.voiceReject(view)
        }
    }

    // Real-time Android network connectivity monitor for Offline Sync Queue
    LaunchedEffect(context) {
        NetworkConnectivityMonitor.observeOnlineState(context).collect { online ->
            viewModel.setDeviceOnline(online)
        }
    }

    // Real-time merchant busy state tracking: when busy, incoming payments route quietly to Notification Center
    LaunchedEffect(
        speechState.listening,
        speechState.speaking,
        processingVoice,
        jarvisState.isActive,
        studioState.open,
        supplierBillState.open,
        showUpiQrPosSheet,
        showGrowthCampaignSheet,
        showOcenSimulatorSheet,
        showEodBriefingSheet
    ) {
        viewModel.setMerchantBusy(
            speechState.listening ||
                speechState.speaking ||
                processingVoice ||
                jarvisState.isActive ||
                studioState.open ||
                supplierBillState.open ||
                showUpiQrPosSheet ||
                showGrowthCampaignSheet ||
                showOcenSimulatorSheet ||
                showEodBriefingSheet
        )
    }

    // Consume external deep-link payment triggers (vyaparflow://payment?type=udhaar&party=...&amount=...)
    LaunchedEffect(externalTrigger?.id) {
        val trigger = externalTrigger ?: return@LaunchedEffect
        viewModel.handleExternalDeepLinkPayment(
            typeRaw = trigger.type,
            partyRaw = trigger.party,
            amountRaw = trigger.amount
        )
        onConsumeExternalTrigger()
    }

    // Autonomous Jarvis navigation requests (e.g. open Catalog on new product, Orders, Khata)
    LaunchedEffect(navigationRequest?.first) {
        val req = navigationRequest ?: return@LaunchedEffect
        currentTab = VyaparDestination.entries.getOrElse(req.second) { VyaparDestination.VOICE_OS }
        viewModel.consumeNavigationRequest()
    }

    // Autonomous Jarvis UPI QR POS launch with spoken amount
    LaunchedEffect(upiQrLaunchRequest?.first) {
        val req = upiQrLaunchRequest ?: return@LaunchedEffect
        upiQrInitialAmount = req.second
        upiQrInitialCustomer = req.third
        showUpiQrPosSheet = true
        viewModel.consumeUpiQrLaunchRequest()
    }

    // Voice-triggered Growth Campaign Studio, OCEN Simulator & EOD Dukaan Close Briefing
    LaunchedEffect(openCampaignRequest) {
        if (openCampaignRequest != null) {
            showGrowthCampaignSheet = true
            viewModel.consumeOpenCampaignRequest()
        }
    }
    LaunchedEffect(openOcenRequest) {
        if (openOcenRequest != null) {
            showOcenSimulatorSheet = true
            viewModel.consumeOpenOcenRequest()
        }
    }
    LaunchedEffect(openEodBriefingRequest) {
        if (openEodBriefingRequest != null) {
            showEodBriefingSheet = true
            viewModel.consumeOpenEodBriefingRequest()
        }
    }

    // Auto-launch 5-step walkthrough once after onboarding or upon entering Demo Store
    LaunchedEffect(loadedProfile?.onboardingCompleted, loadedProfile?.walkthroughCompleted) {
        val p = loadedProfile ?: return@LaunchedEffect
        if (p.onboardingCompleted && !p.walkthroughCompleted && !autoTourTriggered) {
            autoTourTriggered = true
            walkthroughStep = 0
            showWalkthrough = true
        }
    }

    LaunchedEffect(showWalkthrough, walkthroughStep) {
        if (showWalkthrough) {
            val targetTabIdx = VYAPAR_WALKTHROUGH_STEPS
                .getOrNull(walkthroughStep)
                ?.tabTarget ?: 0
            currentTab = VyaparDestination.entries.getOrElse(targetTabIdx) { VyaparDestination.VOICE_OS }
        }
    }

    // Fire Android push notification & auto-dismiss in-app glass banner ONLY when idle (liveAlertBanner is null when busy!)
    LaunchedEffect(liveAlertBanner?.id) {
        val alert = liveAlertBanner ?: return@LaunchedEffect
        when (alert.category) {
            AlertBannerCategory.ORDER -> VyaparNotificationManager.notifyNewOrder(context, alert.title, alert.subtitle)
            AlertBannerCategory.PAYMENT -> VyaparNotificationManager.notifyUpiPayment(context, alert.title, alert.subtitle)
            AlertBannerCategory.LOW_STOCK -> VyaparNotificationManager.notifyLowStock(context, alert.title, alert.subtitle)
        }
        delay(5500L)
        if (viewModel.liveAlertBanner.value?.id == alert.id) {
            viewModel.dismissLiveAlertBanner()
        }
    }

    if (!isGuestDemo && profileState is UiState.Loading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = glass.accentEmerald)
        }
        return
    }

    if (!isGuestDemo && loadedProfile != null && !loadedProfile.onboardingCompleted) {
        OnboardingScreen(
            initialProfile = loadedProfile,
            saving = savingOnboarding,
            onComplete = { shop, owner, city, category, dialect, gstin, upi, ondc, wa ->
                viewModel.completeOnboarding(
                    shopName = shop,
                    ownerName = owner,
                    city = city,
                    businessCategory = category,
                    dialect = dialect,
                    gstin = gstin,
                    upiId = upi,
                    ondcEnabled = ondc,
                    whatsappEnabled = wa
                )
            }
        )
        return
    }

    BackHandler(
        enabled = currentTab != VyaparDestination.VOICE_OS &&
            !studioState.open &&
            !supplierBillState.open &&
            !showProfileSheet &&
            !showVoiceGuideSheet &&
            !showLanguagePickerSheet &&
            !showHelpMenuSheet &&
            !showAdminLabSheet &&
            !showNotificationCenter &&
            !showUpiQrPosSheet &&
            !showGrowthCampaignSheet &&
            !showOcenSimulatorSheet &&
            !showEodBriefingSheet &&
            !showWalkthrough
    ) {
        currentTab = VyaparDestination.VOICE_OS
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(spokenEvent?.id) {
        val event = spokenEvent ?: return@LaunchedEffect
        val promptedDraft = viewModel.jarvisState.value
        viewModel.consumeSpokenEvent(event.id)
        speechController.speak(
            text = event.text,
            dialect = selectedDialect,
            onComplete = if (event.listenAfter) {
                {
                    if (promptedDraft.isActive && viewModel.jarvisState.value == promptedDraft &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        speechController.startListening(
                            dialect = selectedDialect,
                            onFallbackToSystemDialog = { launchSystemVoiceDialog(false) }
                        ) { reply -> viewModel.executeVoiceCommand(reply, fromMic = true) }
                    }
                }
            } else null
        )
    }

    val pendingNewOrders = remember(ordersState) {
        (ordersState as? UiState.Success)?.data
            ?.filter { it.status == "NEW" }
            .orEmpty()
    }

    val voiceTabLabel = stringResource(R.string.tab_voice_os)
    val catalogTabLabel = stringResource(R.string.tab_catalog)
    val ordersTabLabel = stringResource(R.string.tab_orders)
    val khataTabLabel = stringResource(R.string.tab_khata)

    val dockTabs = remember(metrics.newOrdersCount, voiceTabLabel, catalogTabLabel, ordersTabLabel, khataTabLabel) {
        listOf(
            FloatingDockTab(
                id = VyaparDestination.VOICE_OS.routeId,
                label = voiceTabLabel,
                selectedIcon = VyaparDestination.VOICE_OS.selectedIcon,
                unselectedIcon = VyaparDestination.VOICE_OS.unselectedIcon
            ),
            FloatingDockTab(
                id = VyaparDestination.CATALOG.routeId,
                label = catalogTabLabel,
                selectedIcon = VyaparDestination.CATALOG.selectedIcon,
                unselectedIcon = VyaparDestination.CATALOG.unselectedIcon
            ),
            FloatingDockTab(
                id = VyaparDestination.ORDERS.routeId,
                label = ordersTabLabel,
                selectedIcon = VyaparDestination.ORDERS.selectedIcon,
                unselectedIcon = VyaparDestination.ORDERS.unselectedIcon,
                badgeCount = metrics.newOrdersCount
            ),
            FloatingDockTab(
                id = VyaparDestination.KHATA.routeId,
                label = khataTabLabel,
                selectedIcon = VyaparDestination.KHATA.selectedIcon,
                unselectedIcon = VyaparDestination.KHATA.unselectedIcon
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    if (isGuestDemo) {
                        Surface(
                            color = glass.saffronBadgeBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.guest_demo_banner),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.saffronBadgeFg,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = {
                                            if (isGuestDemo) {
                                                VyaparHaptics.tap(view)
                                                showAdminLabSheet = true
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("demo_banner_lab_button")
                                    ) {
                                        Text(
                                            text = "Demo Lab",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = glass.accentEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            speechController.stopListening()
                                            onExitGuestDemo()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("exit_guest_demo_button")
                                    ) {
                                        Text(
                                            text = "Sign In",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = glass.saffronBadgeFg,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (useNavRail) 12.dp else 88.dp)
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = glass.navGlassBg,
                                modifier = Modifier.statusBarsPadding()
                            ) {
                                VyaparDestination.entries.forEach { dest ->
                                    val selected = currentTab == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            VyaparHaptics.tap(view)
                                            currentTab = dest
                                        },
                                        icon = {
                                            DestinationBadgeIcon(
                                                dest = dest,
                                                selected = selected,
                                                pendingOrdersCount = metrics.newOrdersCount
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag("rail_${dest.routeId}")
                                    )
                                }
                            }
                        }

                        // Adaptive centered container so tablets/foldables stay crisp and balanced
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    fadeIn(tween(150)) togetherWith fadeOut(tween(110))
                                },
                                label = "vyaparTabTransition",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 680.dp)
                            ) { tab ->
                                when (tab) {
                                    VyaparDestination.VOICE_OS -> {
                                        VoiceHomeScreen(
                                            profile = profile,
                                            metrics = metrics,
                                            selectedDialect = selectedDialect,
                                            aiMode = viewModel.voiceCommandMode,
                                            isGuestDemo = isGuestDemo,
                                            jarvisState = jarvisState,
                                            unreadNotificationsCount = unreadNotificationCount,
                                            scheduledRemoteEvent = scheduledRemoteEvent,
                                            isEffectivelyOffline = isEffectivelyOffline,
                                            offlineQueueCount = offlineQueue.size,
                                            speechState = speechState,
                                            offlineSpeechSetup = offlineSpeechSetup,
                                            onSetupOfflineSpeech = { speechController.prepareOfflineSpeech(allowDownload = true) },
                                            rmsDbFlow = speechController.rmsDbFlow,
                                            processingVoice = processingVoice,
                                            voiceError = voiceError,
                                            lastVoiceTranscript = lastVoiceTranscript,
                                            voiceSaveState = voiceSaveState,
                                            executionFeed = executionFeed,
                                            pendingOrders = pendingNewOrders,
                                            starterChecklist = starterChecklist,
                                            listState = homeListState,
                                            onCycleAiMode = { viewModel.cycleAiMode() },
                                            onSyncOfflineQueue = { viewModel.syncOfflineQueueNow() },
                                            onOpenBillScanner = { viewModel.openSupplierBillScanner() },
                                            onOpenGrowthCampaign = { showGrowthCampaignSheet = true },
                                            onOpenEodBriefing = { showEodBriefingSheet = true },
                                            onOpenOcenSimulator = { showOcenSimulatorSheet = true },
                                            onConfirmJarvisAction = {
                                                speechController.stopListening(resumeWake = false)
                                                viewModel.confirmJarvisPendingAction()
                                            },
                                            onConfirmEditableDraft = { name, regionalName, price, qty ->
                                                speechController.stopListening(resumeWake = false)
                                                viewModel.confirmEditableVoiceDraft(
                                                    itemName = name,
                                                    regionalName = regionalName,
                                                    priceInr = price,
                                                    quantity = qty
                                                )
                                            },
                                            onCancelJarvisSession = {
                                                speechController.stopListening(resumeWake = false)
                                                viewModel.cancelJarvisSession()
                                            },
                                            onRetryFailedVoiceSave = { viewModel.retryFailedVoiceSave() },
                                            onEditFailedVoiceDraft = { viewModel.editFailedVoiceDraft() },
                                            onDismissVoiceSaveState = { viewModel.dismissVoiceSaveState() },
                                            onOpenNotificationCenter = { showNotificationCenter = true },
                                            onCancelScheduledRemoteEvent = { viewModel.cancelScheduledRemoteEvent() },
                                            onToggleTheme = toggleQuickTheme,
                                            onOpenUpiQrPos = {
                                                upiQrInitialAmount = 850.0
                                                showUpiQrPosSheet = true
                                            },
                                            onOpenLanguagePicker = { showLanguagePickerSheet = true },
                                            onOpenVoiceGuide = { showVoiceGuideSheet = true },
                                            onOpenHelpMenu = { showHelpMenuSheet = true },
                                            onOpenAdminLab = { if (isGuestDemo) showAdminLabSheet = true },
                                            onToggleSoundbox = { speechController.toggleSoundbox(it) },
                                            onToggleWakeWord = { enabled ->
                                                speechController.setWakeWordEnabled(
                                                    enabled = enabled,
                                                    dialect = selectedDialect,
                                                    onWakeCommand = { command ->
                                                        viewModel.executeVoiceCommand(command, fromMic = true)
                                                    },
                                                    onWakeOnly = {
                                                        val wakePrompt = when (selectedDialect) {
                                                            VoiceDialect.MARATHI -> "Ho, bola!"
                                                            VoiceDialect.TAMIL -> "Sollungal!"
                                                            VoiceDialect.ENGLISH_IN -> "Yes, listening!"
                                                            VoiceDialect.HINDI -> "Ji, boliye!"
                                                        }
                                                        speechController.speak(
                                                            text = wakePrompt,
                                                            dialect = selectedDialect,
                                                            onComplete = {
                                                                val hasMic = ContextCompat.checkSelfPermission(
                                                                    context,
                                                                    Manifest.permission.RECORD_AUDIO
                                                                ) == PackageManager.PERMISSION_GRANTED
                                                                if (hasMic) {
                                                                    speechController.startListening(selectedDialect) { transcript ->
                                                                        viewModel.executeVoiceCommand(transcript, fromMic = true)
                                                                    }
                                                                }
                                                            }
                                                        )
                                                    }
                                                )
                                            },
                                            onStartVoiceCapture = {
                                                speechController.startListening(
                                                    dialect = selectedDialect,
                                                    onFallbackToSystemDialog = { launchSystemVoiceDialog(false) }
                                                ) { transcript ->
                                                    viewModel.executeVoiceCommand(transcript, fromMic = true)
                                                }
                                            },
                                            onLaunchSystemVoiceDialog = { launchSystemVoiceDialog(false) },
                                            onStopVoiceCapture = { speechController.stopListening() },
                                            onSubmitCommandText = { viewModel.executeVoiceCommand(it) },
                                            onOpenCatalogStudio = {
                                                currentTab = VyaparDestination.CATALOG
                                                viewModel.openCatalogStudio()
                                            },
                                            onQuickConfirmPickup = { order ->
                                                viewModel.bookCourierPickup(order, "Shiprocket Express", "Tomorrow 10:00 AM")
                                            },
                                            onReplaySpeech = { viewModel.replaySpeech(it) },
                                            onOpenProfileSheet = { showProfileSheet = true },
                                            onDismissError = {
                                                viewModel.clearVoiceError()
                                                speechController.clearError()
                                            },
                                            canRetryVoice = !lastVoiceTranscript.isNullOrBlank(),
                                            onRetryVoiceCommand = { viewModel.retryLastVoiceCommand() },
                                            onDismissChecklist = { viewModel.dismissStarterChecklist() },
                                            onNavigateToCatalog = { currentTab = VyaparDestination.CATALOG },
                                            onNavigateToOrders = { currentTab = VyaparDestination.ORDERS },
                                            onNavigateToKhata = { currentTab = VyaparDestination.KHATA }
                                        )
                                    }

                                    VyaparDestination.CATALOG -> {
                                        CatalogScreen(
                                            profile = profile,
                                            productsState = productsState,
                                            studioState = studioState,
                                            selectedDialect = selectedDialect,
                                            speechState = speechState,
                                            listState = catalogListState,
                                            latestAddedProductId = latestAddedProductId,
                                            onOpenStudio = { viewModel.openCatalogStudio() },
                                            onCloseStudio = { viewModel.closeCatalogStudio() },
                                            onUpdateStudioTranscript = { viewModel.updateStudioTranscript(it) },
                                            onUpdateStudioPhoto = { viewModel.updateStudioPhoto(it) },
                                            onUpdateStudioChannels = { ondc, wa -> viewModel.updateStudioChannels(ondc, wa) },
                                            onAnalyzeCatalog = { viewModel.analyzeCatalogDraft() },
                                            onUpdateDraftFields = { name, price, stock, hsn, gst ->
                                                viewModel.updateDraftFields(name, price, stock, hsn, gst)
                                            },
                                            onPublishDraft = { viewModel.publishCatalogDraft() },
                                            onStartStudioSpeech = {
                                                speechController.startListening(
                                                    dialect = selectedDialect,
                                                    onFallbackToSystemDialog = { launchSystemVoiceDialog(true) }
                                                ) { spoken ->
                                                    viewModel.updateStudioTranscript(spoken)
                                                }
                                            },
                                            onStopStudioSpeech = { speechController.stopListening() },
                                            onAdjustStock = { p, delta -> viewModel.adjustProductStock(p, delta) },
                                            onToggleChannels = { p, ondc, wa -> viewModel.toggleProductChannels(p, ondc, wa) },
                                            onDeleteProduct = { viewModel.deleteProduct(it) },
                                            onPlaceBuyerOrder = { p, buyer, city, qty, ch ->
                                                viewModel.placeStorefrontOrder(p, buyer, city, qty, ch)
                                                currentTab = VyaparDestination.ORDERS
                                            }
                                        )
                                    }

                                    VyaparDestination.ORDERS -> {
                                        OrdersScreen(
                                            profile = profile,
                                            ordersState = ordersState,
                                            listState = ordersListState,
                                            onBookPickup = { order, partner, slot ->
                                                viewModel.bookCourierPickup(order, partner, slot)
                                            },
                                            onUpdateStatus = { order, status ->
                                                viewModel.updateOrderStatus(order, status)
                                            },
                                            onReplayOrderAlert = { viewModel.replaySpeech(it) },
                                            onShowMessage = { msg -> viewModel.replaySpeech(msg) }
                                        )
                                    }

                                    VyaparDestination.KHATA -> {
                                        KhataGstScreen(
                                            profile = profile,
                                            metrics = metrics,
                                            selectedDialect = selectedDialect,
                                            ledgerState = ledgerState,
                                            listState = khataListState,
                                            onOpenUpiQrPos = {
                                                upiQrInitialAmount = 850.0
                                                showUpiQrPosSheet = true
                                            },
                                            onOpenBillScanner = { viewModel.openSupplierBillScanner() },
                                            onOpenOcenSimulator = { showOcenSimulatorSheet = true },
                                            onSettleUdhaar = { viewModel.settleUdhaar(it) },
                                            onDeleteEntry = { viewModel.deleteLedgerEntry(it) },
                                            onOpenProfileSheet = { showProfileSheet = true },
                                            onExportInvoiceSuccess = { viewModel.markChecklistOrderOrBillDone() },
                                            onShowMessage = { msg -> viewModel.replaySpeech(msg) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Overlay Column: Floating Live Soundbox Pill + Floating Liquid Glass Pill Dock
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LiveSoundboxSpeakingPill(
                            speaking = speechState.speaking,
                            personaName = speechState.activePersona.displayName,
                            onStopSpeaking = {
                                VyaparHaptics.tap(view)
                                speechController.stopSpeaking()
                            }
                        )
                        if (!useNavRail) {
                            FloatingGlassBottomDock(
                                tabs = dockTabs,
                                selectedIndex = currentTab.ordinal,
                                onSelectTab = { index ->
                                    VyaparHaptics.tap(view)
                                    currentTab = VyaparDestination.entries.getOrElse(index) { VyaparDestination.VOICE_OS }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Optional Choreographer Live 120Hz FPS & Frame-Time Telemetry Badge (toggled in Demo Lab)
        LiveFpsHudOverlay(
            visible = showFpsHud,
            modifier = Modifier.align(Alignment.TopEnd)
        )

        // Top Floating In-App Glass Notification Banner (drops down on incoming orders / UPI payments when idle)
        InAppGlassAlertBanner(
            alert = liveAlertBanner,
            onActionClick = { tabIdx ->
                currentTab = VyaparDestination.entries.getOrElse(tabIdx) { VyaparDestination.VOICE_OS }
            },
            onDismiss = { viewModel.dismissLiveAlertBanner() },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Interactive 5-Step Walkthrough Overlay
        if (showWalkthrough) {
            InteractiveWalkthroughOverlay(
                currentStep = walkthroughStep,
                onStepChange = { walkthroughStep = it },
                onFinish = {
                    showWalkthrough = false
                    currentTab = VyaparDestination.VOICE_OS
                    viewModel.markWalkthroughCompleted()
                }
            )
        }
    }

    if (showNotificationCenter) {
        NotificationCenterSheet(
            notifications = notifications,
            onMarkRead = { viewModel.markNotificationRead(it) },
            onMarkAllRead = { viewModel.markAllNotificationsRead() },
            onClearAll = { viewModel.clearNotifications() },
            onReplayVoice = { viewModel.replaySpeech(it) },
            onNavigateTab = { tabIdx ->
                currentTab = VyaparDestination.entries.getOrElse(tabIdx) { VyaparDestination.VOICE_OS }
            },
            onDismiss = { showNotificationCenter = false }
        )
    }

    if (showVoiceGuideSheet) {
        VoiceCommandGuideSheet(
            dialect = selectedDialect,
            businessCategory = profile.businessCategory,
            onDismiss = { showVoiceGuideSheet = false },
            onTryCommand = { phrase ->
                currentTab = VyaparDestination.VOICE_OS
                viewModel.executeVoiceCommand(phrase)
            },
            onOpenCatalogStudio = {
                currentTab = VyaparDestination.CATALOG
                viewModel.openCatalogStudio()
            }
        )
    }

    if (showLanguagePickerSheet) {
        LanguagePickerSheet(
            selectedDialect = selectedDialect,
            activePersona = speechState.activePersona,
            onSelect = { viewModel.selectDialect(it) },
            onSelectPersona = { speechController.selectPersona(it) },
            onPreviewPersona = { speechController.previewPersona(it, selectedDialect) },
            onDismiss = { showLanguagePickerSheet = false }
        )
    }

    if (showHelpMenuSheet) {
        HelpQuickMenuSheet(
            isGuestDemo = isGuestDemo,
            onDismiss = { showHelpMenuSheet = false },
            onOpenVoiceGuide = { showVoiceGuideSheet = true },
            onReplayWalkthrough = {
                walkthroughStep = 0
                showWalkthrough = true
            },
            onOpenAdminLab = { if (isGuestDemo) showAdminLabSheet = true },
            onWatchDemoReel = onWatchDemoReel,
            onResetDemoData = { viewModel.resetDemoData() }
        )
    }

    if (showAdminLabSheet && isGuestDemo) {
        HackathonAdminSheet(
            isGuestDemo = isGuestDemo,
            notificationsEnabled = notificationsGranted,
            showFpsHud = showFpsHud,
            simulateAirplaneMode = simulateAirplaneMode,
            offlineQueueCount = offlineQueue.size,
            aiMode = aiMode,
            unreadNotificationsCount = unreadNotificationCount,
            activePersona = speechState.activePersona,
            selectedDialect = selectedDialect,
            themePreference = themePreference,
            onRequestNotificationPermission = requestNotificationPermission,
            onToggleFpsHud = { showFpsHud = it },
            onToggleSimulateAirplaneMode = { viewModel.toggleSimulateAirplaneMode(it) },
            onSyncOfflineQueue = { viewModel.syncOfflineQueueNow() },
            onOpenBillScanner = { viewModel.openSupplierBillScanner() },
            onOpenGrowthCampaign = { showGrowthCampaignSheet = true },
            onOpenOcenSimulator = { showOcenSimulatorSheet = true },
            onOpenEodBriefing = { showEodBriefingSheet = true },
            onWatchDemoReel = onWatchDemoReel,
            onSelectAiMode = { viewModel.setAiMode(it) },
            onOpenNotificationCenter = { showNotificationCenter = true },
            onScheduleExternalEvent = { type, delaySec, party, amount ->
                viewModel.scheduleExternalEvent(type, delaySec, party, amount)
            },
            onOpenUpiQrPos = {
                upiQrInitialAmount = 850.0
                showUpiQrPosSheet = true
            },
            onSimulateOndcOrder = { viewModel.simulateStageOrder("ONDC") },
            onSimulateWhatsappOrder = { viewModel.simulateStageOrder("WHATSAPP") },
            onSimulateUpiPayment = { viewModel.simulateStageUpiUdhaarReceived() },
            onTriggerLowStockAlert = { viewModel.triggerStageLowStockAlert() },
            onSelectPersona = { speechController.selectPersona(it) },
            onPreviewPersona = { speechController.previewPersona(it, selectedDialect) },
            onSelectTheme = onSelectTheme,
            onResetDemoData = { viewModel.resetDemoData() },
            onDismiss = { showAdminLabSheet = false }
        )
    }

    if (showUpiQrPosSheet) {
        UpiQrPosSheet(
            profile = profile,
            initialAmount = upiQrInitialAmount,
            initialCustomerName = upiQrInitialCustomer,
            onConfirmPaymentReceived = { amount, customer, gstRate, note ->
                viewModel.recordUpiQrCounterPayment(amount, customer, gstRate, note)
            },
            onUpdateUpiId = { newUpiId ->
                viewModel.updateProfile(
                    shopName = profile.shopName,
                    ownerName = profile.ownerName,
                    city = profile.city,
                    businessCategory = profile.businessCategory,
                    gstin = profile.gstin,
                    udyamNumber = profile.udyamNumber,
                    upiId = newUpiId,
                    dialect = VoiceDialect.fromLocaleTag(profile.preferredDialect),
                    ondcEnabled = profile.ondcSellerEnabled,
                    whatsappEnabled = profile.whatsappCatalogEnabled
                )
            },
            onDismiss = {
                showUpiQrPosSheet = false
                upiQrInitialCustomer = ""
            }
        )
    }

    if (supplierBillState.open) {
        SupplierBillScannerSheet(
            state = supplierBillState,
            speechController = speechController,
            currentUserId = currentUserId,
            cloudAllowed = !isGuestDemo && aiMode == com.example.data.AiExecutionMode.CLOUD_GEMINI && !isEffectivelyOffline,
            products = (productsState as? UiState.Success)?.data.orEmpty(),
            onConfirmRestock = { id, notes, photo, product, quantity -> viewModel.confirmSupplierRestock(id, notes, photo, product, quantity) },
            onRestockPhoto = { id, photo -> viewModel.updateSupplierRestockPhoto(id, photo) },
            onUpdatePhoto = { viewModel.updateSupplierBillPhoto(it) },
            onUpdateNotes = { viewModel.updateSupplierBillNotes(it) },
            onScanBill = { viewModel.scanSupplierBill() },
            onLoadSampleBill = { viewModel.loadSampleSupplierBill() },
            onApplyRestockAndItc = { viewModel.applySupplierBillRestockAndItc(it) },
            onDismiss = { viewModel.closeSupplierBillScanner() }
        )
    }

    if (showGrowthCampaignSheet) {
        val loadedProducts = (productsState as? UiState.Success)?.data.orEmpty()
        GrowthCampaignSheet(
            profile = profile,
            products = loadedProducts,
            dialect = selectedDialect,
            onBroadcastSent = { msg -> viewModel.notifyCampaignSent(msg) },
            onDismiss = { showGrowthCampaignSheet = false }
        )
    }

    if (showOcenSimulatorSheet) {
        OcenCreditSimulatorSheet(
            profile = profile,
            metrics = metrics,
            onSimulateSanction = { amt, months, rate, emi ->
                viewModel.announceOcenSanction(amt, months, rate, emi)
            },
            onDismiss = { showOcenSimulatorSheet = false }
        )
    }

    if (showEodBriefingSheet) {
        val loadedLedger = (ledgerState as? UiState.Success)?.data.orEmpty()
        val loadedOrders = (ordersState as? UiState.Success)?.data.orEmpty()
        EodBriefingSheet(
            profile = profile,
            metrics = metrics,
            ledger = loadedLedger,
            orders = loadedOrders,
            dialect = selectedDialect,
            onSpeakBriefing = { script -> viewModel.replaySpeech(script) },
            onDismiss = { showEodBriefingSheet = false }
        )
    }

    if (showProfileSheet) {
        MerchantProfileSheet(
            profile = profile,
            userEmail = userEmail,
            isGuestDemo = isGuestDemo,
            activePersona = speechState.activePersona,
            themePreference = themePreference,
            onSelectPersona = { speechController.selectPersona(it) },
            onPreviewPersona = { speechController.previewPersona(it, selectedDialect) },
            onSelectTheme = onSelectTheme,
            onDismiss = { showProfileSheet = false },
            onSave = { shop, owner, city, category, gstin, udyam, upi, dialect, ondc, wa ->
                viewModel.updateProfile(shop, owner, city, category, gstin, udyam, upi, dialect, ondc, wa)
            },
            onSignOut = {
                speechController.release()
                if (isGuestDemo) {
                    onExitGuestDemo()
                } else {
                    signOutMerchant(credentialManager, scope)
                }
            }
        )
    }
}

@Composable
private fun DestinationBadgeIcon(
    dest: VyaparDestination,
    selected: Boolean,
    pendingOrdersCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest == VyaparDestination.ORDERS && pendingOrdersCount > 0) {
        BadgedBox(badge = { Badge { Text(pendingOrdersCount.toString()) } }) {
            Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
    }
}
