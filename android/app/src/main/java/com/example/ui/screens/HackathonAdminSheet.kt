package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScheduleSend
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiExecutionMode
import com.example.data.VoiceDialect
import com.example.ui.RemoteSimulationType
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.ThemePreference
import com.example.util.VoicePersona

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HackathonAdminSheet(
    isGuestDemo: Boolean,
    notificationsEnabled: Boolean,
    showFpsHud: Boolean,
    simulateAirplaneMode: Boolean = false,
    offlineQueueCount: Int = 0,
    aiMode: AiExecutionMode,
    unreadNotificationsCount: Int,
    activePersona: VoicePersona,
    selectedDialect: VoiceDialect,
    themePreference: ThemePreference,
    onRequestNotificationPermission: () -> Unit,
    onToggleFpsHud: (Boolean) -> Unit,
    onToggleSimulateAirplaneMode: (Boolean) -> Unit = {},
    onSyncOfflineQueue: () -> Unit = {},
    onOpenBillScanner: () -> Unit = {},
    onOpenGrowthCampaign: () -> Unit = {},
    onOpenOcenSimulator: () -> Unit = {},
    onOpenEodBriefing: () -> Unit = {},
    onWatchDemoReel: () -> Unit = {},
    onSelectAiMode: (AiExecutionMode) -> Unit,
    onOpenNotificationCenter: () -> Unit,
    onScheduleExternalEvent: (RemoteSimulationType, Int, String, Double?) -> Unit,
    onOpenUpiQrPos: () -> Unit,
    onSimulateOndcOrder: () -> Unit,
    onSimulateWhatsappOrder: () -> Unit,
    onSimulateUpiPayment: () -> Unit,
    onTriggerLowStockAlert: () -> Unit,
    onSelectPersona: (VoicePersona) -> Unit,
    onPreviewPersona: (VoicePersona) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onResetDemoData: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalVyaparGlass.current

    var selectedRemoteType by remember { mutableStateOf(RemoteSimulationType.UDHAAR_CLEARANCE) }
    var selectedDelaySec by remember { mutableIntStateOf(5) }
    var remoteParty by remember { mutableStateOf("Suresh Textiles") }
    var remoteAmountText by remember { mutableStateOf("1850") }

    val deepLinkPreview = remember(selectedRemoteType, remoteParty, remoteAmountText) {
        val typeParam = when (selectedRemoteType) {
            RemoteSimulationType.UDHAAR_CLEARANCE -> "udhaar"
            RemoteSimulationType.UPI_PAYMENT -> "upi"
            RemoteSimulationType.ONDC_ORDER -> "order"
        }
        val cleanParty = Uri.encode(remoteParty.trim().ifBlank { "Suresh Textiles" })
        val cleanAmt = remoteAmountText.trim().filter { it.isDigit() || it == '.' }.ifBlank { "1850" }
        "vyaparflow://payment?type=$typeParam&party=$cleanParty&amount=$cleanAmt"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(glass.saffronBadgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = glass.saffronBadgeFg
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.admin_lab_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.admin_lab_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Demo Lab")
                }
            }

            // Section 0: Hybrid Edge + Cloud AI Processing Engine Selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Memory,
                    contentDescription = null,
                    tint = glass.accentEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "AI PROCESSING ENGINE (ON-DEVICE VS CLOUD)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AiExecutionMode.entries.forEach { mode ->
                    val selected = mode == aiMode
                    val modeIcon = when (mode) {
                        AiExecutionMode.ON_DEVICE_FIRST -> Icons.Filled.Memory
                        AiExecutionMode.OFFLINE_ONLY -> Icons.Filled.WifiOff
                        AiExecutionMode.CLOUD_GEMINI -> Icons.Filled.Cloud
                    }
                    Surface(
                        color = if (selected) glass.emeraldBadgeBg else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) glass.accentEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                VyaparHaptics.tap(view)
                                onSelectAiMode(mode)
                            }
                            .testTag("admin_ai_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                tint = if (selected) glass.emeraldBadgeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) glass.emeraldBadgeFg else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) glass.emeraldBadgeFg.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Surface(
                                    color = EmeraldDeep,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 1: External / Remote Payment & Udhaar Clearance Simulator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ScheduleSend,
                    contentDescription = null,
                    tint = glass.accentSaffron,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "EXTERNAL PAYMENT & UDHAAR SIMULATOR",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }

            GlassCard(
                borderAccent = SaffronPrimary,
                contentPadding = 14.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Simulate a payment cleared from outside the app. Arm a 5s–10s timer, close Demo Lab, and test both modes:\n• Stay idle -> Pop-up Banner + Android Alert + Soundbox speaks\n• Talk to Jarvis or open Studio -> Quietly routes to Notification Center!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RemoteSimulationType.entries.forEach { simType ->
                            FilterChip(
                                selected = selectedRemoteType == simType,
                                onClick = {
                                    VyaparHaptics.tap(view)
                                    selectedRemoteType = simType
                                },
                                label = { Text(simType.label) },
                                modifier = Modifier.testTag("remote_type_${simType.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Delay:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        listOf(0, 5, 10, 15).forEach { sec ->
                            FilterChip(
                                selected = selectedDelaySec == sec,
                                onClick = {
                                    VyaparHaptics.tap(view)
                                    selectedDelaySec = sec
                                },
                                label = { Text(if (sec == 0) "Instant" else "${sec}s") },
                                modifier = Modifier.testTag("remote_delay_$sec")
                            )
                        }
                    }

                    if (selectedRemoteType != RemoteSimulationType.ONDC_ORDER) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = remoteParty,
                                onValueChange = { remoteParty = it },
                                label = { Text("Party / Customer") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("remote_party_input")
                            )
                            OutlinedTextField(
                                value = remoteAmountText,
                                onValueChange = { remoteAmountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Amount (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .testTag("remote_amount_input")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            VyaparHaptics.confirm(view)
                            onScheduleExternalEvent(
                                selectedRemoteType,
                                selectedDelaySec,
                                remoteParty.trim(),
                                remoteAmountText.toDoubleOrNull()
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("arm_remote_clearance_button")
                    ) {
                        Icon(Icons.Filled.ScheduleSend, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedDelaySec == 0) {
                                "Trigger ${selectedRemoteType.label} Now"
                            } else {
                                "Arm ${selectedDelaySec}s External Trigger & Close"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                VyaparHaptics.tap(view)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("VyaparFlow Payment Deep Link", deepLinkPreview))
                                Toast.makeText(
                                    context,
                                    "Copied external link! Open from browser or Notes to trigger live payment.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_external_deeplink_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Deep-Link", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = {
                                VyaparHaptics.tap(view)
                                onDismiss()
                                onOpenNotificationCenter()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_open_notif_center_button")
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (unreadNotificationsCount > 0) "Inbox ($unreadNotificationsCount)" else "Inbox",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Notification Permission Status Card
            GlassCard(
                borderAccent = if (notificationsEnabled) EmeraldVerified else SaffronPrimary,
                contentPadding = 12.dp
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
                            imageVector = if (notificationsEnabled) Icons.Filled.CheckCircle else Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = if (notificationsEnabled) glass.positiveText else glass.saffronBadgeFg,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = if (notificationsEnabled) "Android Push Alerts Active" else "Enable System Push Alerts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (notificationsEnabled) {
                                    "Heads-up notifications + in-app banners fire live"
                                } else {
                                    "Grant permission so simulated orders show in Android status bar"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!notificationsEnabled) {
                        Button(
                            onClick = {
                                VyaparHaptics.tap(view)
                                onRequestNotificationPermission()
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("admin_enable_notifications_button")
                        ) {
                            Text("Enable", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Live 120Hz FPS & Frame-Time HUD Switch
            GlassCard(
                borderAccent = if (showFpsHud) EmeraldVerified else null,
                contentPadding = 12.dp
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
                            imageVector = Icons.Filled.Speed,
                            contentDescription = null,
                            tint = glass.positiveText,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.fps_hud_toggle_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.fps_hud_toggle_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = showFpsHud,
                        onCheckedChange = {
                            VyaparHaptics.tap(view)
                            onToggleFpsHud(it)
                        },
                        modifier = Modifier.testTag("admin_fps_hud_switch")
                    )
                }
            }

            // Simulate Airplane / Offline Edge Queue Mode Toggle
            GlassCard(
                borderAccent = if (simulateAirplaneMode) SaffronPrimary else null,
                contentPadding = 12.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                imageVector = Icons.Filled.AirplanemodeActive,
                                contentDescription = null,
                                tint = if (simulateAirplaneMode) glass.accentSaffron else glass.accentEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Simulate Airplane / Offline Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Proves 100% on-device voice AI + offline sync queue ($offlineQueueCount queued)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = simulateAirplaneMode,
                            onCheckedChange = {
                                VyaparHaptics.confirm(view)
                                onToggleSimulateAirplaneMode(it)
                            },
                            modifier = Modifier.testTag("admin_airplane_mode_switch")
                        )
                    }
                    if (offlineQueueCount > 0) {
                        OutlinedButton(
                            onClick = {
                                VyaparHaptics.confirm(view)
                                onSyncOfflineQueue()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_sync_offline_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync $offlineQueueCount Queued Offline Actions Now")
                        }
                    }
                }
            }

            // Section 2: 1-Tap Live Stage Triggers
            Text(
                text = "1-TAP INSTANT STAGE TRIGGERS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )

            AdminSimulatorTile(
                icon = Icons.Filled.PlayCircleFilled,
                badgeBg = glass.saffronBadgeBg,
                badgeFg = glass.saffronBadgeFg,
                title = "Play Kinetic Motion Demo Video",
                subtitle = "3D phone motion showcase, voiceover, 124 BPM BGM, SFX & Clean mode",
                tag = "sim_watch_demo_reel_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onDismiss()
                    onWatchDemoReel()
                }
            )

            AdminSimulatorTile(
                icon = Icons.Filled.QrCode2,
                badgeBg = glass.emeraldBadgeBg,
                badgeFg = glass.emeraldBadgeFg,
                title = "Open UPI QR Counter POS",
                subtitle = "Generates live scannable Bharat UPI QR • 1-tap GST sale & Soundbox",
                tag = "sim_upi_qr_pos_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onDismiss()
                    onOpenUpiQrPos()
                }
            )

            AdminSimulatorTile(
                icon = Icons.Filled.ShoppingBag,
                badgeBg = glass.saffronBadgeBg,
                badgeFg = glass.saffronBadgeFg,
                title = "Simulate Incoming ONDC Order",
                subtitle = "Creates real UPI-paid order • Fires Push Alert + Soundbox + Khata",
                tag = "sim_ondc_order_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onSimulateOndcOrder()
                    onDismiss()
                }
            )

            AdminSimulatorTile(
                icon = Icons.AutoMirrored.Filled.Chat,
                badgeBg = glass.emeraldBadgeBg,
                badgeFg = glass.emeraldBadgeFg,
                title = "Simulate WhatsApp Express Order",
                subtitle = "Instant WhatsApp buyer checkout • Auto-deducts catalog stock",
                tag = "sim_whatsapp_order_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onSimulateWhatsappOrder()
                    onDismiss()
                }
            )

            AdminSimulatorTile(
                icon = Icons.Filled.Payments,
                badgeBg = glass.emeraldBadgeBg,
                badgeFg = glass.emeraldBadgeFg,
                title = "Simulate UPI Udhaar Received",
                subtitle = "Settles oldest pending Udhaar • Announces Soundbox UPI chime",
                tag = "sim_upi_udhaar_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onSimulateUpiPayment()
                    onDismiss()
                }
            )

            AdminSimulatorTile(
                icon = Icons.Filled.Inventory,
                badgeBg = glass.marigoldBadgeBg,
                badgeFg = glass.marigoldBadgeFg,
                title = "Trigger Low-Stock Restock Alert",
                subtitle = "Posts Android restock alert for your lowest-stock SKU",
                tag = "sim_low_stock_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onTriggerLowStockAlert()
                    onDismiss()
                }
            )

            AdminSimulatorTile(
                icon = Icons.Filled.ReceiptLong,
                badgeBg = glass.emeraldBadgeBg,
                badgeFg = glass.emeraldBadgeFg,
                title = "Snap Wholesaler Bill (Auto-Restock + ITC)",
                subtitle = "Multimodal bill scan • Restocks SKUs & offsets Net GST Payable",
                tag = "sim_bill_scanner_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onDismiss()
                    onOpenBillScanner()
                }
            )

            AdminSimulatorTile(
                icon = Icons.Filled.Campaign,
                badgeBg = glass.saffronBadgeBg,
                badgeFg = glass.saffronBadgeFg,
                title = "WhatsApp Festive & Restock Studio",
                subtitle = "1-tap regional festive broadcast + low-stock supplier PO",
                tag = "sim_growth_studio_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onDismiss()
                    onOpenGrowthCampaign()
                }
            )

            AdminSimulatorTile(
                icon = Icons.Filled.AccountBalance,
                badgeBg = glass.marigoldBadgeBg,
                badgeFg = glass.marigoldBadgeFg,
                title = "OCEN 4.0 Credit & EMI Simulator",
                subtitle = "Interactive working-capital slider + live 4-factor credit score",
                tag = "sim_ocen_simulator_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onDismiss()
                    onOpenOcenSimulator()
                }
            )

            AdminSimulatorTile(
                icon = Icons.Filled.NightsStay,
                badgeBg = glass.emeraldBadgeBg,
                badgeFg = glass.emeraldBadgeFg,
                title = "Dukaan Close End-of-Day Briefing",
                subtitle = "Auto-spoken closing Soundbox report + WhatsApp daily summary",
                tag = "sim_eod_briefing_button",
                onClick = {
                    VyaparHaptics.confirm(view)
                    onDismiss()
                    onOpenEodBriefing()
                }
            )

            // Section 3: Soundbox Voice Personas
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = null,
                    tint = glass.accentSaffron,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "SOUNDBOX VOICE PERSONA (${selectedDialect.nativeLabel})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VoicePersona.entries.forEach { persona ->
                    val selected = persona == activePersona
                    Surface(
                        color = if (selected) glass.emeraldBadgeBg else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) glass.accentEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                VyaparHaptics.tap(view)
                                onSelectPersona(persona)
                            }
                            .testTag("admin_persona_${persona.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${persona.displayName} • ${persona.subtitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) glass.emeraldBadgeFg else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Pitch ${String.format("%.2f", persona.pitch)}x • Speed ${String.format("%.2f", persona.speechRate)}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) glass.emeraldBadgeFg.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    VyaparHaptics.tap(view)
                                    onPreviewPersona(persona)
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("test_persona_${persona.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_test_voice),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Section 4: Live Glass Theme Switcher
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DarkMode,
                    contentDescription = null,
                    tint = glass.accentEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "GLASS THEME MODE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemePreference.entries.forEach { pref ->
                    FilterChip(
                        selected = themePreference == pref,
                        onClick = {
                            VyaparHaptics.tap(view)
                            onSelectTheme(pref)
                        },
                        label = { Text(pref.label) },
                        modifier = Modifier.testTag("theme_chip_${pref.name.lowercase()}")
                    )
                }
            }

            if (isGuestDemo) {
                OutlinedButton(
                    onClick = {
                        VyaparHaptics.heavy(view)
                        onResetDemoData()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_reset_demo_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Pre-Seeded Demo Store")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AdminSimulatorTile(
    icon: ImageVector,
    badgeBg: Color,
    badgeFg: Color,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    GlassCard(
        contentPadding = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = EmeraldDeep,
                shape = CircleShape
            ) {
                Text(
                    text = "RUN",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
