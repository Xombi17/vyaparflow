package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AiExecutionMode
import com.example.data.BusinessCategory
import com.example.data.JarvisConversationState
import com.example.data.JarvisPhase
import com.example.data.MerchantProfile
import com.example.data.Order
import com.example.data.ScheduledRemoteEvent
import com.example.data.VoiceActionType
import com.example.data.VoiceDialect
import com.example.ui.BusinessMetrics
import com.example.ui.StarterChecklistState
import com.example.ui.VoiceDraftSaveState
import com.example.ui.VoiceDraftSyncStatus
import com.example.ui.VoiceExecutionFeedItem
import com.example.ui.components.AnimatedInrText
import com.example.ui.components.AnimatedIntText
import com.example.ui.components.GlassCard
import com.example.ui.components.MicPermissionRecoveryCard
import com.example.ui.components.VoiceCaptureStage
import com.example.ui.components.VoiceEditableDraftCard
import com.example.ui.components.VoiceErrorRecoveryCard
import com.example.ui.components.VoiceFixturePreviewStrip
import com.example.ui.components.VoiceSaveStatusCard
import com.example.ui.components.VoiceStageStatusPill
import com.example.ui.components.VoiceWaveformEqualizer
import com.example.ui.components.VyaparHaptics
import com.example.ui.components.springPressScale
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronPrimary
import com.example.util.GstInvoicePdfGenerator
import com.example.util.SpeechState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VoiceHomeScreen(
    profile: MerchantProfile,
    metrics: BusinessMetrics,
    selectedDialect: VoiceDialect,
    aiMode: AiExecutionMode = AiExecutionMode.ON_DEVICE_FIRST,
    isGuestDemo: Boolean,
    jarvisState: JarvisConversationState = JarvisConversationState(),
    unreadNotificationsCount: Int = 0,
    scheduledRemoteEvent: ScheduledRemoteEvent? = null,
    isEffectivelyOffline: Boolean = false,
    offlineQueueCount: Int = 0,
    speechState: SpeechState,
    offlineSpeechSetup: com.example.voice.ShrutiSetupState? = null,
    onSetupOfflineSpeech: () -> Unit = {},
    rmsDbFlow: StateFlow<Float> = remember { MutableStateFlow(0f) },
    processingVoice: Boolean,
    voiceError: String?,
    lastVoiceTranscript: String? = null,
    voiceSaveState: VoiceDraftSaveState? = null,
    executionFeed: List<VoiceExecutionFeedItem>,
    pendingOrders: List<Order>,
    starterChecklist: StarterChecklistState,
    listState: LazyListState = rememberLazyListState(),
    onCycleAiMode: () -> Unit = {},
    onSyncOfflineQueue: () -> Unit = {},
    onOpenBillScanner: () -> Unit = {},
    onOpenGrowthCampaign: () -> Unit = {},
    onOpenEodBriefing: () -> Unit = {},
    onOpenOcenSimulator: () -> Unit = {},
    onConfirmJarvisAction: () -> Unit = {},
    onConfirmEditableDraft: (itemName: String, regionalName: String, priceInr: Double, quantity: Int) -> Unit = { _, _, _, _ -> },
    onCancelJarvisSession: () -> Unit = {},
    onRetryFailedVoiceSave: () -> Unit = {},
    onEditFailedVoiceDraft: () -> Unit = {},
    onDismissVoiceSaveState: () -> Unit = {},
    onOpenNotificationCenter: () -> Unit = {},
    onCancelScheduledRemoteEvent: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onOpenUpiQrPos: () -> Unit = {},
    onOpenLanguagePicker: () -> Unit,
    onOpenVoiceGuide: () -> Unit,
    onOpenHelpMenu: () -> Unit,
    onOpenAdminLab: () -> Unit,
    onToggleSoundbox: (Boolean) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit = {},
    onStartVoiceCapture: () -> Unit,
    onLaunchSystemVoiceDialog: () -> Unit = {},
    onStopVoiceCapture: () -> Unit,
    onSubmitCommandText: (String) -> Unit,
    onOpenCatalogStudio: () -> Unit,
    onQuickConfirmPickup: (Order) -> Unit,
    onReplaySpeech: (String) -> Unit,
    onOpenProfileSheet: () -> Unit,
    onDismissError: () -> Unit,
    canRetryVoice: Boolean = false,
    onRetryVoiceCommand: () -> Unit = {},
    onDismissChecklist: () -> Unit,
    onNavigateToCatalog: () -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToKhata: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val glass = LocalVyaparGlass.current
    var manualText by remember { mutableStateOf("") }
    var showTypeBar by remember { mutableStateOf(false) }

    // Interactive fixture preview state (defaults to LIVE with real speech interfaces)
    var previewMode by remember { mutableStateOf(VoicePreviewMode.LIVE) }
    var showPreviewStrip by remember { mutableStateOf(false) }
    var previewDraft by remember { mutableStateOf(VoiceScreenFixtureData.editableKurtaDraft()) }
    var previewSaveState by remember { mutableStateOf<VoiceDraftSaveState?>(null) }

    // Mic permission recovery state (auto-refreshes when returning from Android Settings)
    var micPermissionDenied by remember { mutableStateOf(false) }
    var micPermissionPermanentlyDenied by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    micPermissionDenied = false
                    micPermissionPermanentlyDenied = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openAppSettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDenied = false
            micPermissionPermanentlyDenied = false
            onStartVoiceCapture()
        } else {
            VyaparHaptics.voiceReject(view)
            micPermissionDenied = true
            val activity = context.findHostActivity()
            micPermissionPermanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
        }
    }

    val wakePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            VyaparHaptics.voiceStart(view)
            micPermissionDenied = false
            micPermissionPermanentlyDenied = false
            onToggleWakeWord(true)
        } else {
            VyaparHaptics.voiceReject(view)
            micPermissionDenied = true
            val activity = context.findHostActivity()
            micPermissionPermanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
        }
    }

    val handleWakeToggle = {
        previewMode = VoicePreviewMode.LIVE
        if (speechState.wakeWordEnabled) {
            VyaparHaptics.voicePause(view)
            onToggleWakeWord(false)
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                VyaparHaptics.voiceStart(view)
                onToggleWakeWord(true)
            } else {
                VyaparHaptics.tap(view)
                wakePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val handleMicClick = {
        if (previewMode != VoicePreviewMode.LIVE) {
            VyaparHaptics.tap(view)
            previewMode = VoicePreviewMode.LIVE
        } else if (speechState.listening) {
            // VoiceSpeechController emits capturePauseSeq or captureFinishSeq (if rescuing partial)
            onStopVoiceCapture()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                micPermissionDenied = false
                micPermissionPermanentlyDenied = false
                // VoiceSpeechController emits captureStartSeq for tactile start confirmation
                onStartVoiceCapture()
            } else {
                VyaparHaptics.tap(view)
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val isPreviewActive = previewMode != VoicePreviewMode.LIVE
    val effectiveSpeechState = when (previewMode) {
        VoicePreviewMode.LIVE -> speechState
        VoicePreviewMode.LISTENING -> VoiceScreenFixtureData.listeningSpeechState(speechState)
        VoicePreviewMode.TRANSCRIBING -> VoiceScreenFixtureData.transcribingSpeechState(speechState)
        VoicePreviewMode.MIC_ERROR -> VoiceScreenFixtureData.micErrorSpeechState(speechState)
        else -> speechState.copy(listening = false, partialText = "", errorMessage = null)
    }
    val effectiveProcessing = when (previewMode) {
        VoicePreviewMode.LIVE -> processingVoice || speechState.transcribing
        VoicePreviewMode.TRANSCRIBING -> true
        else -> false
    }
    val effectiveJarvisState = when (previewMode) {
        VoicePreviewMode.LIVE -> jarvisState
        VoicePreviewMode.EDITABLE_DRAFT -> VoiceScreenFixtureData.editableDraftConversation().copy(pendingDraft = previewDraft)
        else -> JarvisConversationState()
    }
    val effectiveSaveState = when (previewMode) {
        VoicePreviewMode.LIVE -> voiceSaveState
        VoicePreviewMode.SAVED -> previewSaveState ?: VoiceScreenFixtureData.savedFixture()
        VoicePreviewMode.WAITING_TO_SYNC -> previewSaveState ?: VoiceScreenFixtureData.waitingToSyncFixture()
        VoicePreviewMode.RETRY -> previewSaveState ?: VoiceScreenFixtureData.retryFixture()
        else -> null
    }
    val effectiveVoiceError = if (previewMode == VoicePreviewMode.LIVE) voiceError else null
    val effectiveCombinedError = effectiveVoiceError ?: effectiveSpeechState.errorMessage
    val effectiveShowMicPermission = previewMode == VoicePreviewMode.MIC_PERMISSION || (previewMode == VoicePreviewMode.LIVE && micPermissionDenied)
    val effectiveTranscriptForHero = when {
        effectiveSpeechState.partialText.isNotBlank() -> effectiveSpeechState.partialText
        effectiveProcessing && !lastVoiceTranscript.isNullOrBlank() -> lastVoiceTranscript
        else -> ""
    }

    val currentCaptureStage = when {
        effectiveSpeechState.listening -> VoiceCaptureStage.LISTENING
        effectiveProcessing -> VoiceCaptureStage.TRANSCRIBING
        effectiveJarvisState.isActive && effectiveJarvisState.pendingDraft != null -> VoiceCaptureStage.REVIEW_DRAFT
        effectiveSaveState?.status == VoiceDraftSyncStatus.SAVED -> VoiceCaptureStage.SAVED
        effectiveSaveState?.status == VoiceDraftSyncStatus.WAITING_TO_SYNC -> VoiceCaptureStage.WAITING_TO_SYNC
        effectiveSaveState?.status == VoiceDraftSyncStatus.RETRY -> VoiceCaptureStage.RETRY
        else -> VoiceCaptureStage.IDLE
    }

    val category = remember(profile.businessCategory) {
        BusinessCategory.fromDisplayName(profile.businessCategory)
    }

    val sampleSaleCmd = remember(selectedDialect, category) {
        when (selectedDialect) {
            VoiceDialect.MARATHI -> "Ramesh la 2 cotton kurta vikle 1700 rupaye UPI var"
            VoiceDialect.TAMIL -> "Karthik ku 2 saree vitren 2500 roobai UPI"
            VoiceDialect.ENGLISH_IN -> category.sampleSaleEnglish
            VoiceDialect.HINDI -> category.sampleSaleHinglish
        }
    }
    val sampleUdhaarCmd = remember(selectedDialect) {
        when (selectedDialect) {
            VoiceDialect.MARATHI -> "Suresh chya navavar 900 rupaye udhaar liha"
            VoiceDialect.TAMIL -> "Murugan kanakkil 800 roobai kadan ezhudhu"
            VoiceDialect.ENGLISH_IN -> "Add 950 rupees credit udhaar for Sharma Traders"
            VoiceDialect.HINDI -> "Suresh ke naam 900 rupaye udhaar likh do"
        }
    }
    val sampleProfitCmd = remember(selectedDialect) {
        selectedDialect.sampleQueryPrompt
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Top Header — Long-press Shop Name opens Stealth Hackathon Demo Lab
        item(key = "home_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = glass.emeraldBadgeBg,
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    VyaparHaptics.tap(view)
                                    onOpenLanguagePicker()
                                }
                                .testTag("language_picker_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${selectedDialect.nativeLabel} • ${speechState.activePersona.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.emeraldBadgeFg,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.cd_switch_language),
                                    tint = glass.emeraldBadgeFg,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = profile.city.substringBefore(","),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = profile.shopName.ifBlank { "VyaparFlow Store" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    VyaparHaptics.heavy(view)
                                    onOpenAdminLab()
                                }
                            )
                            .testTag("shop_name_header")
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            onOpenNotificationCenter()
                        },
                        modifier = Modifier.testTag("home_notification_center_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(containerColor = SaffronPrimary, contentColor = Color.White) {
                                        Text(unreadNotificationsCount.coerceAtMost(99).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = stringResource(R.string.cd_open_notifications),
                                tint = if (unreadNotificationsCount > 0) glass.accentSaffron else glass.accentEmerald
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            onToggleTheme()
                        },
                        modifier = Modifier.testTag("home_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (glass.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme),
                            tint = glass.accentSaffron
                        )
                    }
                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            onOpenHelpMenu()
                        },
                        modifier = Modifier.testTag("open_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = stringResource(R.string.cd_help_guide),
                            tint = glass.accentEmerald
                        )
                    }
                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            onToggleSoundbox(!speechState.soundboxEnabled)
                        },
                        modifier = Modifier.testTag("soundbox_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (speechState.soundboxEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = stringResource(R.string.cd_soundbox_toggle),
                            tint = if (speechState.soundboxEnabled) glass.accentSaffron else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            onOpenProfileSheet()
                        },
                        modifier = Modifier.testTag("open_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = stringResource(R.string.cd_merchant_profile),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }

        // Scheduled External Payment Countdown Banner (when armed in Demo Lab)
        if (scheduledRemoteEvent != null) {
            item(key = "scheduled_remote_countdown") {
                GlassCard(
                    borderAccent = SaffronPrimary,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = glass.accentSaffron,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "${scheduledRemoteEvent.label} in ${scheduledRemoteEvent.remainingSeconds}s…",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Stay idle for Pop-up + Soundbox, or tap Voice Orb to test quiet Notification Center routing!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = onCancelScheduledRemoteEvent) {
                            Text("Cancel", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Live Offline Sync Queue Pill (visible when device offline, Airplane Mode simulated, or items queued)
        if (isEffectivelyOffline || offlineQueueCount > 0) {
            item(key = "offline_sync_pill") {
                GlassCard(
                    borderAccent = if (isEffectivelyOffline) SaffronPrimary else EmeraldVerified,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_sync_status_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isEffectivelyOffline) Icons.Filled.CloudOff else Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = if (isEffectivelyOffline) glass.accentSaffron else glass.positiveText,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = if (isEffectivelyOffline) {
                                        if (offlineQueueCount > 0) "Offline • $offlineQueueCount queued" else "Device offline"
                                    } else {
                                        "Back Online • $offlineQueueCount ready to sync"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isEffectivelyOffline) {
                                        if (isGuestDemo) {
                                            "Voice commands and demo changes work on this device."
                                        } else {
                                            "Voice commands run on-device. Queued changes sync when you reconnect."
                                        }
                                    } else {
                                        "Tap Sync Now to push queued offline entries to Cloud Firestore."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (offlineQueueCount > 0) {
                            Button(
                                onClick = {
                                    VyaparHaptics.confirm(view)
                                    onSyncOfflineQueue()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isEffectivelyOffline) SaffronPrimary else EmeraldDeep
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("offline_sync_now_button")
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sync Now", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 2. Signature Glass Voice Command Orb Hero Card with Listening / Transcribing / Stage Pill
        item(key = "voice_orb_hero", contentType = "voice_orb") {
            VoiceCommandOrbCard(
                dialect = selectedDialect,
                aiMode = aiMode,
                captureStage = currentCaptureStage,
                jarvisActive = effectiveJarvisState.isActive,
                jarvisPhase = effectiveJarvisState.phase,
                sampleHint = VoiceScreenFixtureData.SAMPLE_UTTERANCE,
                capturedTranscript = effectiveTranscriptForHero,
                speechState = effectiveSpeechState,
                rmsDbFlow = rmsDbFlow,
                processing = effectiveProcessing,
                showTypeBar = showTypeBar,
                showPreviewStrip = showPreviewStrip || isPreviewActive,
                onCycleAiMode = {
                    VyaparHaptics.tap(view)
                    onCycleAiMode()
                },
                onToggleWakeWord = handleWakeToggle,
                onMicClick = handleMicClick,
                onTrySampleUtterance = {
                    VyaparHaptics.confirm(view)
                    previewMode = VoicePreviewMode.LIVE
                    onSubmitCommandText(VoiceScreenFixtureData.SAMPLE_UTTERANCE)
                },
                onOpenVoiceGuide = {
                    VyaparHaptics.tap(view)
                    onOpenVoiceGuide()
                },
                onToggleTypeBar = {
                    VyaparHaptics.tap(view)
                    showTypeBar = !showTypeBar
                },
                onTogglePreviewStrip = {
                    VyaparHaptics.tap(view)
                    if (showPreviewStrip && isPreviewActive) {
                        previewMode = VoicePreviewMode.LIVE
                        previewSaveState = null
                    }
                    showPreviewStrip = !showPreviewStrip
                }
            )
        }

        if (offlineSpeechSetup != null && !isPreviewActive) {
            item(key = "offline_speech_setup") {
                if (offlineSpeechSetup.canSetup) {
                    TextButton(onClick = onSetupOfflineSpeech) { Text(offlineSpeechSetup.message) }
                } else {
                    Text(
                        text = offlineSpeechSetup.message,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        if (!isPreviewActive) {
            speechState.readbackError?.let { message ->
                item(key = "soundbox_error") {
                    Text(
                        text = message,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Interactive Fictional Fixture Preview Strip (toggleable so merchants/reviewers can inspect every state)
        if (showPreviewStrip || isPreviewActive) {
            item(key = "voice_fixture_preview_strip", contentType = "preview_strip") {
                VoiceFixturePreviewStrip(
                    activeMode = previewMode,
                    onSelectMode = { mode ->
                        when (mode) {
                            VoicePreviewMode.LISTENING -> VyaparHaptics.voiceStart(view)
                            VoicePreviewMode.TRANSCRIBING -> VyaparHaptics.voicePause(view)
                            VoicePreviewMode.SAVED,
                            VoicePreviewMode.WAITING_TO_SYNC -> VyaparHaptics.voiceComplete(view)
                            VoicePreviewMode.MIC_ERROR,
                            VoicePreviewMode.RETRY,
                            VoicePreviewMode.MIC_PERMISSION -> VyaparHaptics.voiceReject(view)
                            else -> VyaparHaptics.tap(view)
                        }
                        previewMode = mode
                        when (mode) {
                            VoicePreviewMode.EDITABLE_DRAFT -> {
                                previewDraft = VoiceScreenFixtureData.editableKurtaDraft()
                                previewSaveState = null
                            }
                            VoicePreviewMode.SAVED -> previewSaveState = VoiceScreenFixtureData.savedFixture()
                            VoicePreviewMode.WAITING_TO_SYNC -> previewSaveState = VoiceScreenFixtureData.waitingToSyncFixture()
                            VoicePreviewMode.RETRY -> previewSaveState = VoiceScreenFixtureData.retryFixture()
                            else -> previewSaveState = null
                        }
                    }
                )
            }
        }

        // Easy-to-Recover Microphone Permission Card
        if (effectiveShowMicPermission) {
            item(key = "mic_permission_recovery", contentType = "permission_recovery") {
                MicPermissionRecoveryCard(
                    permanentlyDenied = if (previewMode == VoicePreviewMode.MIC_PERMISSION) false else micPermissionPermanentlyDenied,
                    onRequestPermission = {
                        VyaparHaptics.tap(view)
                        if (previewMode == VoicePreviewMode.MIC_PERMISSION) {
                            previewMode = VoicePreviewMode.LISTENING
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onOpenSettings = {
                        VyaparHaptics.tap(view)
                        openAppSettings()
                    },
                    onUseSystemMic = {
                        VyaparHaptics.tap(view)
                        previewMode = VoicePreviewMode.LIVE
                        onLaunchSystemVoiceDialog()
                    },
                    onTypeInstead = {
                        VyaparHaptics.tap(view)
                        previewMode = VoicePreviewMode.LIVE
                        micPermissionDenied = false
                        showTypeBar = true
                    },
                    onDismiss = {
                        previewMode = VoicePreviewMode.LIVE
                        micPermissionDenied = false
                    }
                )
            }
        }

        // Prominent Speech / Command Error Recovery Card (placed directly under Voice Orb)
        if (effectiveCombinedError != null) {
            item(key = "voice_error_banner", contentType = "error_banner") {
                VoiceErrorRecoveryCard(
                    message = effectiveCombinedError,
                    isSpeechError = effectiveVoiceError == null && effectiveSpeechState.errorMessage != null,
                    canRetryTranscript = canRetryVoice && effectiveVoiceError != null,
                    processingVoice = effectiveProcessing,
                    onSpeakAgain = {
                        if (previewMode == VoicePreviewMode.MIC_ERROR) {
                            previewMode = VoicePreviewMode.LISTENING
                        } else {
                            onDismissError()
                            handleMicClick()
                        }
                    },
                    onRetryCommand = {
                        VyaparHaptics.tap(view)
                        onRetryVoiceCommand()
                    },
                    onUseSystemMic = {
                        VyaparHaptics.tap(view)
                        previewMode = VoicePreviewMode.LIVE
                        onDismissError()
                        onLaunchSystemVoiceDialog()
                    },
                    onTypeInstead = {
                        VyaparHaptics.tap(view)
                        previewMode = VoicePreviewMode.LIVE
                        onDismissError()
                        showTypeBar = true
                    },
                    onDismiss = {
                        previewMode = VoicePreviewMode.LIVE
                        onDismissError()
                    }
                )
            }
        }

        // Editable Inventory Draft Card (Item Name, Price ₹, Quantity + Confirm) or Multi-Turn Jarvis Card
        if (effectiveJarvisState.isActive) {
            val activeDraft = effectiveJarvisState.pendingDraft
            val showInlineEditableDraft = activeDraft != null &&
                activeDraft.targetAction == VoiceActionType.ADD_PRODUCT &&
                effectiveJarvisState.phase == JarvisPhase.AWAITING_CONFIRMATION

            if (showInlineEditableDraft && activeDraft != null) {
                item(key = "voice_editable_draft_card", contentType = "editable_draft") {
                    val lastMerchantUtterance = effectiveJarvisState.turns
                        .lastOrNull { it.isMerchant }
                        ?.text
                        ?: lastVoiceTranscript
                        ?: VoiceScreenFixtureData.SAMPLE_UTTERANCE
                    VoiceEditableDraftCard(
                        draft = activeDraft,
                        capturedTranscript = lastMerchantUtterance,
                        engineBadge = effectiveJarvisState.engineBadge,
                        isPreviewFixture = isPreviewActive,
                        saving = effectiveProcessing,
                        onConfirm = { editedName, editedRegional, editedPrice, editedQty ->
                            if (isPreviewActive) {
                                VyaparHaptics.voiceComplete(view)
                                previewDraft = activeDraft.copy(
                                    productName = editedName,
                                    nameRegional = editedRegional,
                                    priceInr = editedPrice,
                                    stockQty = editedQty,
                                    quantity = editedQty
                                )
                                previewSaveState = VoiceScreenFixtureData.savedFixture(
                                    itemName = editedName,
                                    priceInr = editedPrice,
                                    quantity = editedQty
                                )
                                previewMode = VoicePreviewMode.SAVED
                            } else {
                                VyaparHaptics.tap(view)
                                onConfirmEditableDraft(editedName, editedRegional, editedPrice, editedQty)
                            }
                        },
                        onRespeak = {
                            if (isPreviewActive) {
                                VyaparHaptics.voiceStart(view)
                                previewMode = VoicePreviewMode.LISTENING
                            } else {
                                // Keep draft active so spoken corrections ("price 800 kar do", "stock 25", or "Haan") apply directly!
                                handleMicClick()
                            }
                        },
                        onDiscard = {
                            VyaparHaptics.voicePause(view)
                            if (isPreviewActive) {
                                previewMode = VoicePreviewMode.LIVE
                            } else {
                                onCancelJarvisSession()
                            }
                        }
                    )
                }
            } else {
                item(key = "jarvis_active_session") {
                    JarvisActiveConversationCard(
                        state = effectiveJarvisState,
                        listening = effectiveSpeechState.listening,
                        onConfirm = {
                            VyaparHaptics.voiceComplete(view)
                            onConfirmJarvisAction()
                        },
                        onCancel = {
                            VyaparHaptics.voicePause(view)
                            onCancelJarvisSession()
                        },
                        onSpeakReply = handleMicClick
                    )
                }
            }
        }

        // Distinct Save / Sync Status Card (SAVED, WAITING_TO_SYNC, RETRY)
        if (effectiveSaveState != null) {
            item(key = "voice_save_status_${effectiveSaveState.id}", contentType = "save_status") {
                VoiceSaveStatusCard(
                    saveState = effectiveSaveState,
                    onViewCatalog = {
                        VyaparHaptics.tap(view)
                        previewMode = VoicePreviewMode.LIVE
                        onNavigateToCatalog()
                    },
                    onAddAnother = {
                        VyaparHaptics.tap(view)
                        if (isPreviewActive) {
                            previewMode = VoicePreviewMode.LISTENING
                        } else {
                            onDismissVoiceSaveState()
                            handleMicClick()
                        }
                    },
                    onSyncNow = {
                        VyaparHaptics.confirm(view)
                        if (isPreviewActive) {
                            previewSaveState = VoiceScreenFixtureData.savedFixture(
                                itemName = effectiveSaveState.itemName,
                                priceInr = effectiveSaveState.priceInr,
                                quantity = effectiveSaveState.quantity
                            )
                            previewMode = VoicePreviewMode.SAVED
                        } else {
                            onSyncOfflineQueue()
                        }
                    },
                    onRetrySave = {
                        VyaparHaptics.confirm(view)
                        if (isPreviewActive) {
                            previewSaveState = VoiceScreenFixtureData.savedFixture(
                                itemName = effectiveSaveState.itemName,
                                priceInr = effectiveSaveState.priceInr,
                                quantity = effectiveSaveState.quantity
                            )
                            previewMode = VoicePreviewMode.SAVED
                        } else {
                            onRetryFailedVoiceSave()
                        }
                    },
                    onEditDraft = {
                        VyaparHaptics.tap(view)
                        if (isPreviewActive) {
                            previewDraft = effectiveSaveState.recoverableDraft ?: VoiceScreenFixtureData.editableKurtaDraft()
                            previewSaveState = null
                            previewMode = VoicePreviewMode.EDITABLE_DRAFT
                        } else {
                            onEditFailedVoiceDraft()
                        }
                    },
                    onDismiss = {
                        if (isPreviewActive) {
                            previewSaveState = null
                            previewMode = VoicePreviewMode.LIVE
                        } else {
                            onDismissVoiceSaveState()
                        }
                    }
                )
            }
        }

        // Collapsible Type-to-Command Field
        if (showTypeBar) {
            item(key = "type_command_bar", contentType = "type_bar") {
                OutlinedTextField(
                    value = manualText,
                    onValueChange = { manualText = it },
                    placeholder = {
                        Text(
                            text = "Type a command in ${selectedDialect.nativeLabel} / Hinglish…",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (manualText.isNotBlank() && !processingVoice) {
                                VyaparHaptics.confirm(view)
                                onSubmitCommandText(manualText)
                                manualText = ""
                            }
                        }
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (manualText.isNotBlank() && !processingVoice) {
                                    VyaparHaptics.confirm(view)
                                    onSubmitCommandText(manualText)
                                    manualText = ""
                                }
                            },
                            enabled = manualText.isNotBlank() && !processingVoice,
                            modifier = Modifier.testTag("voice_text_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Execute voice command",
                                tint = glass.accentSaffron
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_command_input")
                )
            }
        }

        // 3. Crisp 1-Tap Frosted Glass Action Shortcuts (split into individual LazyColumn items for zero scroll hitch)
        item(key = "quick_actions_header", contentType = "section_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "QUICK VOICE ACTIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = {
                        VyaparHaptics.tap(view)
                        onOpenVoiceGuide()
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("see_all_phrases_button")
                ) {
                    Text(
                        text = "See all phrases →",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentSaffron,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        item(key = "quick_row_1", contentType = "quick_action_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.AutoAwesome,
                    title = "Log Sale",
                    subtitle = "UPI + GST Bill",
                    accent = glass.emeraldBadgeFg,
                    bg = glass.emeraldBadgeBg,
                    enabled = !processingVoice,
                    tag = "quick_action_sale",
                    onClick = {
                        VyaparHaptics.tap(view)
                        onSubmitCommandText(sampleSaleCmd)
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "Add Udhaar",
                    subtitle = "Credit Khata",
                    accent = glass.saffronBadgeFg,
                    bg = glass.saffronBadgeBg,
                    enabled = !processingVoice,
                    tag = "quick_action_udhaar",
                    onClick = {
                        VyaparHaptics.tap(view)
                        onSubmitCommandText(sampleUdhaarCmd)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item(key = "quick_row_2", contentType = "quick_action_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.QrCode2,
                    title = "UPI QR POS",
                    subtitle = "Instant Counter QR",
                    accent = glass.emeraldBadgeFg,
                    bg = glass.emeraldBadgeBg,
                    enabled = true,
                    tag = "home_upi_qr_pos_button",
                    onClick = {
                        VyaparHaptics.confirm(view)
                        onOpenUpiQrPos()
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Filled.AddAPhoto,
                    title = "15s Photo SKU",
                    subtitle = "ONDC + HSN",
                    accent = glass.saffronBadgeFg,
                    bg = glass.saffronBadgeBg,
                    enabled = !processingVoice,
                    tag = "home_scan_sku_button",
                    onClick = {
                        VyaparHaptics.tap(view)
                        onOpenCatalogStudio()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item(key = "quick_row_3", contentType = "quick_action_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.AddCircleOutline,
                    title = "Add Product (Jarvis)",
                    subtitle = "Multi-turn voice Q&A",
                    accent = glass.saffronBadgeFg,
                    bg = glass.saffronBadgeBg,
                    enabled = !processingVoice,
                    tag = "quick_action_jarvis_product",
                    onClick = {
                        VyaparHaptics.confirm(view)
                        onSubmitCommandText("Add my product to catalog")
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Filled.Storefront,
                    title = "Profit & Stock",
                    subtitle = "Instant Edge CFO",
                    accent = glass.emeraldBadgeFg,
                    bg = glass.emeraldBadgeBg,
                    enabled = !processingVoice,
                    tag = "quick_action_profit",
                    onClick = {
                        VyaparHaptics.tap(view)
                        onSubmitCommandText(sampleProfitCmd)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item(key = "quick_row_4", contentType = "quick_action_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.ReceiptLong,
                    title = "Scan Bill (ITC)",
                    subtitle = "Auto-Restock + Tax",
                    accent = glass.emeraldBadgeFg,
                    bg = glass.emeraldBadgeBg,
                    enabled = true,
                    tag = "quick_action_bill_scanner",
                    onClick = {
                        VyaparHaptics.confirm(view)
                        onOpenBillScanner()
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Filled.Campaign,
                    title = "WhatsApp Offers",
                    subtitle = "Festive & Restock",
                    accent = glass.saffronBadgeFg,
                    bg = glass.saffronBadgeBg,
                    enabled = true,
                    tag = "quick_action_growth_campaign",
                    onClick = {
                        VyaparHaptics.tap(view)
                        onOpenGrowthCampaign()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item(key = "quick_row_5", contentType = "quick_action_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.NightsStay,
                    title = "Dukaan Close (EOD)",
                    subtitle = "Voice Closing Report",
                    accent = glass.emeraldBadgeFg,
                    bg = glass.emeraldBadgeBg,
                    enabled = true,
                    tag = "quick_action_eod_briefing",
                    onClick = {
                        VyaparHaptics.confirm(view)
                        onOpenEodBriefing()
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "OCEN Credit",
                    subtitle = "EMI & Limit Sim",
                    accent = glass.marigoldBadgeFg,
                    bg = glass.marigoldBadgeBg,
                    enabled = true,
                    tag = "quick_action_ocen_sim",
                    onClick = {
                        VyaparHaptics.tap(view)
                        onOpenOcenSimulator()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // (Error recovery banner now renders directly beneath the Voice Orb for immediate visibility)

        // 4. Compact "Start Here" 3-Step Getting Started Checklist
        if (!starterChecklist.dismissed && !starterChecklist.allDone) {
            item(key = "starter_checklist", contentType = "checklist") {
                StarterChecklistCard(
                    state = starterChecklist,
                    onTryVoice = onOpenVoiceGuide,
                    onTryCatalog = onOpenCatalogStudio,
                    onTryOrdersOrKhata = {
                        if (pendingOrders.isNotEmpty()) onNavigateToOrders() else onNavigateToKhata()
                    },
                    onDismiss = onDismissChecklist
                )
            }
        }

        // 5. Pending Voice-Alert Order Glass Banner (Theme-safe)
        if (pendingOrders.isNotEmpty()) {
            val latestNew = pendingOrders.first()
            item(key = "pending_order_alert", contentType = "order_alert") {
                GlassCard(
                    borderAccent = SaffronPrimary,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = glass.accentSaffron
                                )
                                Text(
                                    text = "${pendingOrders.size} NEW ${latestNew.channel} ORDER${if (pendingOrders.size > 1) "S" else ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.accentSaffron
                                )
                            }
                            TextButton(
                                onClick = {
                                    VyaparHaptics.tap(view)
                                    onNavigateToOrders()
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text("View All →", style = MaterialTheme.typography.labelMedium, color = glass.accentSaffron)
                            }
                        }
                        Text(
                            text = "${latestNew.buyerCity}: ${latestNew.quantity}x ${latestNew.productName} (${GstInvoicePdfGenerator.formatInr(latestNew.totalAmountInr)})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    VyaparHaptics.confirm(view)
                                    onQuickConfirmPickup(latestNew)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("home_confirm_pickup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalShipping,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Book Pickup (10 AM)")
                            }
                            OutlinedButton(
                                onClick = {
                                    VyaparHaptics.tap(view)
                                    onReplaySpeech(
                                        "${latestNew.buyerCity} se order aaya hai — ${latestNew.quantity} ${latestNew.productName}, ${latestNew.totalAmountInr.toInt()} rupaye ${latestNew.paymentMode}. Pickup book karein?"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Hear")
                            }
                        }
                    }
                }
            }
        }

        // 6. Live Business & DPI Pulse Strip (Glass Tiles + Animated Count-Up Numerals!)
        item(key = "business_pulse_strip", contentType = "pulse_strip") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PulseInrMetricTile(
                    label = "Total Sales",
                    amount = metrics.totalSalesInr,
                    subtext = "GST ${GstInvoicePdfGenerator.formatInr(metrics.totalGstCollectedInr)}",
                    accent = glass.positiveText,
                    onClick = {
                        VyaparHaptics.tap(view)
                        onNavigateToKhata()
                    },
                    modifier = Modifier.weight(1f)
                )
                PulseInrMetricTile(
                    label = "Udhaar Due",
                    amount = metrics.pendingUdhaarInr,
                    subtext = "${metrics.newOrdersCount} new orders",
                    accent = glass.accentSaffron,
                    onClick = {
                        VyaparHaptics.tap(view)
                        onNavigateToKhata()
                    },
                    modifier = Modifier.weight(1f)
                )
                PulseIntMetricTile(
                    label = "OCEN Score",
                    value = metrics.ocenCreditScore,
                    subtext = "${metrics.publishedSkuCount} live SKUs",
                    accent = glass.accentMarigold,
                    onClick = {
                        VyaparHaptics.tap(view)
                        onNavigateToCatalog()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7. Autonomous Execution Receipts Feed
        if (executionFeed.isNotEmpty()) {
            item(key = "execution_feed_header", contentType = "section_header") {
                Text(
                    text = "RECENT VOICE ACTIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
            items(executionFeed, key = { it.id }, contentType = { "execution_receipt" }) { item ->
                ExecutionReceiptCard(
                    item = item,
                    onReplay = {
                        VyaparHaptics.tap(view)
                        onReplaySpeech(item.result.spokenReply)
                    },
                    onDeepLink = {
                        VyaparHaptics.tap(view)
                        when (item.result.actionType) {
                            VoiceActionType.ADD_SALE,
                            VoiceActionType.ADD_UDHAAR,
                            VoiceActionType.SETTLE_UDHAAR,
                            VoiceActionType.ADD_EXPENSE,
                            VoiceActionType.BUSINESS_QUERY -> onNavigateToKhata()

                            VoiceActionType.CONFIRM_PICKUP,
                            VoiceActionType.ADVANCE_ORDER -> onNavigateToOrders()

                            VoiceActionType.CATALOG_INTENT,
                            VoiceActionType.ADD_PRODUCT,
                            VoiceActionType.UPDATE_STOCK -> onNavigateToCatalog()

                            VoiceActionType.OPEN_UPI_QR -> onOpenUpiQrPos()
                            VoiceActionType.OPEN_BILL_SCANNER -> onOpenBillScanner()
                            VoiceActionType.OPEN_CAMPAIGN -> onOpenGrowthCampaign()
                            VoiceActionType.OPEN_OCEN -> onOpenOcenSimulator()
                            VoiceActionType.EOD_BRIEFING -> onOpenEodBriefing()
                            VoiceActionType.NAVIGATE_TAB -> {
                                when (item.result.targetTabIndex) {
                                    1 -> onNavigateToCatalog()
                                    2 -> onNavigateToOrders()
                                    3 -> onNavigateToKhata()
                                }
                            }
                            else -> onNavigateToKhata()
                        }
                    }
                )
            }
        }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
private fun VoiceCommandOrbCard(
    dialect: VoiceDialect,
    aiMode: AiExecutionMode,
    captureStage: VoiceCaptureStage,
    jarvisActive: Boolean,
    jarvisPhase: JarvisPhase,
    sampleHint: String,
    capturedTranscript: String,
    speechState: SpeechState,
    rmsDbFlow: StateFlow<Float>,
    processing: Boolean,
    showTypeBar: Boolean,
    showPreviewStrip: Boolean,
    onCycleAiMode: () -> Unit,
    onToggleWakeWord: () -> Unit,
    onMicClick: () -> Unit,
    onTrySampleUtterance: () -> Unit,
    onOpenVoiceGuide: () -> Unit,
    onToggleTypeBar: () -> Unit,
    onTogglePreviewStrip: () -> Unit
) {
    val orbInteraction = remember { MutableInteractionSource() }
    val cardBgBrush = remember {
        Brush.linearGradient(colors = listOf(EmeraldDeep, EmeraldMedium, Color(0xFF4B1D21)))
    }
    val cardBorderBrush = remember {
        Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.34f), Color(0xFF7BC49A).copy(alpha = 0.16f))
        )
    }
    val orbFillBrush = remember {
        Brush.radialGradient(colors = listOf(SaffronBright, SaffronPrimary))
    }

    val ringColor = when {
        speechState.listening -> SaffronBright
        processing -> Color(0xFFF0D79B)
        speechState.speaking -> Color(0xFF7BC49A)
        else -> SaffronBright
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(cardBgBrush)
            .border(width = 1.2.dp, brush = cardBorderBrush, shape = RoundedCornerShape(26.dp))
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "JARVIS VOICE OS • ${dialect.nativeLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFB6CBB5),
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onCycleAiMode)
                        .testTag("orb_ai_mode_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Memory,
                            contentDescription = stringResource(R.string.cd_cycle_ai_mode),
                            tint = Color(0xFF7BC49A),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = aiMode.shortBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clear Live Pipeline Stage Pill (Ready / Listening / Transcribing / Draft / Saved / Waiting Sync / Retry)
            VoiceStageStatusPill(stage = captureStage)

            Spacer(modifier = Modifier.height(8.dp))

            // Interactive "Hey Vyapar" Hands-Free Wake-Word Toggle Pill
            Surface(
                color = if (speechState.wakeWordEnabled) {
                    Color(0xFF6E2C33)
                } else {
                    Color.White.copy(alpha = 0.12f)
                },
                shape = CircleShape,
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = if (speechState.wakeWordEnabled) {
                            Color(0xFF7BC49A).copy(alpha = 0.72f)
                        } else {
                            Color.White.copy(alpha = 0.22f)
                        },
                        shape = CircleShape
                    )
                    .clip(CircleShape)
                    .clickable(onClick = onToggleWakeWord)
                    .testTag("hey_vyapar_toggle_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (speechState.wakeWordEnabled) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF7BC49A))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = stringResource(R.string.cd_hey_vyapar_toggle),
                            tint = Color(0xFFD6DECF),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = if (speechState.wakeWordEnabled) {
                            "“Hey Vyapar” Listening • Tap to Pause"
                        } else {
                            "Enable “Hey Vyapar” Hands-Free"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Large 104.dp Mic Button + 120 FPS Isolated GPU Concentric Soundwave Halo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(152.dp)
            ) {
                OrbSoundwaveHalo(
                    listening = speechState.listening,
                    speaking = speechState.speaking,
                    processing = processing,
                    ringColor = ringColor,
                    rmsDbFlow = rmsDbFlow
                )
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .springPressScale(orbInteraction, pressedScale = 0.91f)
                        .clip(CircleShape)
                        .background(orbFillBrush)
                        .border(2.5.dp, Color.White.copy(alpha = 0.48f), CircleShape)
                        .clickable(
                            interactionSource = orbInteraction,
                            indication = androidx.compose.material3.ripple(color = Color.White),
                            enabled = !processing,
                            onClick = onMicClick
                        )
                        .testTag("voice_orb_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (processing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.5.dp,
                            modifier = Modifier.size(38.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (speechState.listening) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.cd_voice_mic),
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Isolated Live Audio Waveform Equalizer (reads rmsDbFlow only in its own leaf!)
            VoiceWaveformEqualizer(
                listening = speechState.listening,
                speaking = speechState.speaking,
                processing = processing,
                rmsDbFlow = rmsDbFlow
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when {
                    processing -> stringResource(R.string.voice_orb_transcribing)
                    speechState.listening -> if (jarvisActive) "Listening for your reply…" else stringResource(R.string.voice_orb_listening)
                    speechState.speaking -> "${speechState.activePersona.displayName} is speaking…"
                    jarvisPhase == JarvisPhase.AWAITING_CONFIRMATION -> "Review & edit your draft below, then confirm"
                    jarvisPhase == JarvisPhase.AWAITING_INFO -> "Tap Mic or speak your answer to continue"
                    speechState.wakeWordEnabled -> "Say “Hey Vyapar” or Tap Mic to Speak"
                    else -> stringResource(R.string.voice_orb_prompt)
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            AnimatedVisibility(visible = capturedTranscript.isNotBlank()) {
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(
                        text = if (processing) "Transcribing: “$capturedTranscript”" else "“$capturedTranscript”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF3E6E2),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 1-Tap Suggested Utterance Chip ("Add 20 cotton kurtas at ₹800 each.")
            Surface(
                color = Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .border(1.dp, Color(0xFF7BC49A).copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !processing, onClick = onTrySampleUtterance)
                    .testTag("try_kurta_sample_chip")
            ) {
                Text(
                    text = "Tap to try: “$sampleHint”",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE0E8DB),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenVoiceGuide)
                        .testTag("what_can_i_say_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Phrases",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    color = if (showTypeBar) SaffronPrimary else Color.White.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onToggleTypeBar)
                        .testTag("toggle_type_command_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Keyboard,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (showTypeBar) "Hide" else "Type",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    color = if (showPreviewStrip) SaffronPrimary else Color.White.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePreviewStrip)
                        .testTag("voice_preview_states_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Preview",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Isolated GPU-only soundwave halo leaf.
 * Collects [rmsDbFlow] ONLY while [listening] is true and pauses infinite transitions completely when idle,
 * ensuring 0% parent recomposition in VoiceCommandOrbCard / VoiceHomeScreen / VyaparApp.
 */
@Composable
private fun OrbSoundwaveHalo(
    listening: Boolean,
    speaking: Boolean,
    processing: Boolean,
    ringColor: Color,
    rmsDbFlow: StateFlow<Float>
) {
    val isActive = listening || speaking || processing
    val wavePhaseState: State<Float>? = if (isActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "orbHaloWave")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (listening) 1150 else 1600,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "haloPhase"
        )
    } else {
        null
    }

    val liveRms = if (listening) rmsDbFlow.collectAsStateWithLifecycle().value else 0f
    val rmsScaleState: State<Float> = animateFloatAsState(
        targetValue = if (listening) (liveRms / 10f).coerceIn(0.15f, 1f) else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "orbRms"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer()
    ) {
        val baseR = size.minDimension * 0.36f
        val maxR = size.minDimension * 0.50f
        if (wavePhaseState != null) {
            val p = wavePhaseState.value
            val rmsBoost = rmsScaleState.value * 12.dp.toPx()
            for (ring in 0 until 3) {
                val progress = (p + ring / 3f) % 1f
                val radius = baseR + (maxR - baseR + rmsBoost) * progress
                val alpha = (1f - progress) * 0.45f
                drawCircle(
                    color = ringColor.copy(alpha = alpha),
                    radius = radius,
                    style = Stroke(width = 2.2.dp.toPx())
                )
            }
            drawCircle(
                color = ringColor.copy(alpha = 0.24f + rmsScaleState.value * 0.18f),
                radius = baseR + 10.dp.toPx() + rmsBoost * 0.5f
            )
        } else {
            drawCircle(
                color = ringColor.copy(alpha = 0.16f),
                radius = baseR + 11.dp.toPx()
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = baseR + 18.dp.toPx(),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    bg: Color,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        shape = RoundedCornerShape(16.dp),
        contentPadding = 11.dp,
        onClick = if (enabled) onClick else null,
        modifier = modifier.testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StarterChecklistCard(
    state: StarterChecklistState,
    onTryVoice: () -> Unit,
    onTryCatalog: () -> Unit,
    onTryOrdersOrKhata: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalVyaparGlass.current
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        borderAccent = glass.accentEmerald,
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("starter_checklist_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "START HERE • ${state.completedCount}/3 DONE",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.accentEmerald,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("dismiss_checklist_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss starter checklist",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            ChecklistMissionRow(
                done = state.triedVoiceCommand,
                label = "Try a voice command (log sale or ask profit)",
                onClick = onTryVoice
            )
            ChecklistMissionRow(
                done = state.catalogDone,
                label = "Add a product with 15s Photo + Voice Studio",
                onClick = onTryCatalog
            )
            ChecklistMissionRow(
                done = state.orderOrBillDone,
                label = "Book a courier pickup or export a GST PDF invoice",
                onClick = onTryOrdersOrKhata
            )
        }
    }
}

@Composable
private fun ChecklistMissionRow(
    done: Boolean,
    label: String,
    onClick: () -> Unit
) {
    val glass = LocalVyaparGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !done, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) glass.positiveText else glass.accentSaffron,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (!done) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = glass.accentSaffron,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun PulseInrMetricTile(
    label: String,
    amount: Double,
    subtext: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        shape = RoundedCornerShape(16.dp),
        contentPadding = 12.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedInrText(
                targetAmount = amount,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PulseIntMetricTile(
    label: String,
    value: Int,
    subtext: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        shape = RoundedCornerShape(16.dp),
        contentPadding = 12.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedIntText(
                targetValue = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun JarvisActiveConversationCard(
    state: JarvisConversationState,
    listening: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onSpeakReply: () -> Unit
) {
    val glass = LocalVyaparGlass.current
    val isConfirmPhase = state.phase == JarvisPhase.AWAITING_CONFIRMATION

    GlassCard(
        shape = RoundedCornerShape(22.dp),
        borderAccent = if (isConfirmPhase) EmeraldVerified else SaffronPrimary,
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("jarvis_conversation_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (isConfirmPhase) glass.positiveText else glass.accentSaffron,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isConfirmPhase) "JARVIS • READY TO EXECUTE" else "JARVIS • FOLLOW-UP",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isConfirmPhase) glass.positiveText else glass.accentSaffron,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(color = glass.emeraldBadgeBg, shape = CircleShape) {
                    Text(
                        text = state.engineBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.emeraldBadgeFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // Conversation turns
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.turns.takeLast(4).forEach { turn ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (turn.isMerchant) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (turn.isMerchant) glass.saffronBadgeBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = turn.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (turn.isMerchant) glass.saffronBadgeFg else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Collected Slots Pill Summary (when adding a product / sale / udhaar)
            val draft = state.pendingDraft
            if (draft != null) {
                val chips = buildList {
                    if (draft.productName.isNotBlank()) add("Item: ${draft.productName}")
                    if (draft.priceInr != null && draft.priceInr > 0) add("₹${draft.priceInr.toInt()}")
                    if (draft.stockQty != null) add("Stock: ${draft.stockQty}")
                    if (draft.partyName.isNotBlank()) add("Party: ${draft.partyName}")
                    if (draft.amountInr != null && draft.amountInr.isFinite() && draft.amountInr > 0) add("Amt: ${GstInvoicePdfGenerator.formatInr(draft.amountInr)}")
                    if (draft.hsnCode.isNotBlank()) add("HSN ${draft.hsnCode}")
                }
                if (chips.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chips.take(4).forEach { chip ->
                            Surface(color = glass.marigoldBadgeBg, shape = CircleShape) {
                                Text(
                                    text = chip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.marigoldBadgeFg,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!state.confirmationSummary.isNullOrBlank()) {
                Surface(
                    color = glass.emeraldBadgeBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.confirmationSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.emeraldBadgeFg,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isConfirmPhase) {
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("jarvis_confirm_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yes, Confirm")
                    }
                } else {
                    Button(
                        onClick = onSpeakReply,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color(0xFF2B0F11)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("jarvis_reply_mic_button")
                    ) {
                        Icon(
                            imageVector = if (listening) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (listening) "Listening…" else "Speak Answer")
                    }
                }
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("jarvis_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
private fun ExecutionReceiptCard(
    item: VoiceExecutionFeedItem,
    onReplay: () -> Unit,
    onDeepLink: () -> Unit
) {
    val glass = LocalVyaparGlass.current
    val deepLinkLabel = when (item.result.actionType) {
        VoiceActionType.ADD_SALE,
        VoiceActionType.ADD_UDHAAR,
        VoiceActionType.SETTLE_UDHAAR,
        VoiceActionType.ADD_EXPENSE -> "View in Khata"

        VoiceActionType.CONFIRM_PICKUP,
        VoiceActionType.ADVANCE_ORDER -> "Open Orders"

        VoiceActionType.CATALOG_INTENT,
        VoiceActionType.ADD_PRODUCT,
        VoiceActionType.UPDATE_STOCK -> "View in Catalog"

        VoiceActionType.OPEN_UPI_QR -> "Open UPI QR POS"
        VoiceActionType.OPEN_BILL_SCANNER -> "Open Bill Scanner"
        VoiceActionType.OPEN_CAMPAIGN -> "Open Growth Studio"
        VoiceActionType.OPEN_OCEN -> "Open OCEN Simulator"
        VoiceActionType.EOD_BRIEFING -> "Open EOD Briefing"
        else -> "Open Khata & GST"
    }

    GlassCard(
        shape = RoundedCornerShape(18.dp),
        contentPadding = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = glass.emeraldBadgeBg,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = glass.positiveText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = item.executionBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.emeraldBadgeFg,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        color = glass.marigoldBadgeBg,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${item.result.engineBadge} • ${item.result.latencyMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.marigoldBadgeFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onReplay,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Replay voice response",
                        tint = glass.accentSaffron,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = "“${item.transcript}”",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = item.result.summaryTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (item.result.summaryDetail.isNotBlank()) {
                Text(
                    text = item.result.summaryDetail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storefront,
                        contentDescription = null,
                        tint = glass.accentEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = item.result.spokenReply,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDeepLink,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$deepLinkLabel →",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accentSaffron,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
