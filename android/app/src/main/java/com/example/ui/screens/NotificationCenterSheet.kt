package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NotificationCategory
import com.example.data.VyaparNotificationItem
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronPrimary
import com.example.util.GstInvoicePdfGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NotificationFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    PAYMENTS("Payments & Udhaar"),
    ORDERS("Orders")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterSheet(
    notifications: List<VyaparNotificationItem>,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit,
    onReplayVoice: (String) -> Unit,
    onNavigateTab: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalVyaparGlass.current
    val view = LocalView.current
    var activeFilter by remember { mutableStateOf(NotificationFilter.ALL) }

    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    val filtered = remember(notifications, activeFilter) {
        when (activeFilter) {
            NotificationFilter.ALL -> notifications
            NotificationFilter.UNREAD -> notifications.filter { !it.read }
            NotificationFilter.PAYMENTS -> notifications.filter {
                it.category == NotificationCategory.PAYMENT || it.category == NotificationCategory.UDHAAR_CLEARED
            }
            NotificationFilter.ORDERS -> notifications.filter { it.category == NotificationCategory.ORDER }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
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
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = glass.saffronBadgeFg
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.notification_center_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            if (unreadCount > 0) {
                                Surface(color = SaffronPrimary, shape = CircleShape) {
                                    Text(
                                        text = "$unreadCount new",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.notification_center_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Notification Center")
                }
            }

            // Filter Strip + Bulk Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotificationFilter.entries.forEach { f ->
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = {
                            VyaparHaptics.tap(view)
                            activeFilter = f
                        },
                        label = {
                            val labelText = if (f == NotificationFilter.UNREAD && unreadCount > 0) {
                                "${f.label} ($unreadCount)"
                            } else f.label
                            Text(labelText)
                        }
                    )
                }
            }

            if (notifications.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            onMarkAllRead()
                        },
                        enabled = unreadCount > 0,
                        modifier = Modifier.testTag("notif_mark_all_read_button")
                    ) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mark all read")
                    }
                    TextButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            onClearAll()
                        },
                        modifier = Modifier.testTag("notif_clear_all_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear history")
                    }
                }
            }

            if (filtered.isEmpty()) {
                GlassCard(
                    contentPadding = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "All caught up!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Payments, cleared Udhaar, and incoming orders appear here — even when saved quietly while you are busy on another task.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        NotificationCenterRow(
                            item = item,
                            onClick = {
                                VyaparHaptics.tap(view)
                                onMarkRead(item.id)
                                item.targetTabIndex?.let { tabIdx ->
                                    onDismiss()
                                    onNavigateTab(tabIdx)
                                }
                            },
                            onReplay = {
                                VyaparHaptics.tap(view)
                                onMarkRead(item.id)
                                item.voiceScript?.let(onReplayVoice)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun NotificationCenterRow(
    item: VyaparNotificationItem,
    onClick: () -> Unit,
    onReplay: () -> Unit
) {
    val glass = LocalVyaparGlass.current
    val timeLabel = remember(item.timestampMs) {
        SimpleDateFormat("hh:mm a", Locale.US).format(Date(item.timestampMs))
    }

    val (icon, accent, badgeBg) = when (item.category) {
        NotificationCategory.PAYMENT, NotificationCategory.UDHAAR_CLEARED ->
            Triple(Icons.Filled.Payments, EmeraldVerified, glass.emeraldBadgeBg)
        NotificationCategory.ORDER ->
            Triple(Icons.Filled.ShoppingBag, SaffronPrimary, glass.saffronBadgeBg)
        NotificationCategory.LOW_STOCK ->
            Triple(Icons.Filled.Inventory, MarigoldGold, glass.marigoldBadgeBg)
        NotificationCategory.SYSTEM ->
            Triple(Icons.Filled.CheckCircle, glass.accentEmerald, glass.emeraldBadgeBg)
    }

    GlassCard(
        shape = RoundedCornerShape(18.dp),
        borderAccent = if (!item.read) accent else null,
        contentPadding = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notif_item_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.sourceLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (!item.read) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(SaffronPrimary)
                            )
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    if (item.amountInr != null && item.amountInr > 0.0) {
                        Surface(color = glass.emeraldBadgeBg, shape = CircleShape) {
                            Text(
                                text = GstInvoicePdfGenerator.formatInr(item.amountInr),
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.emeraldBadgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (item.routedQuietlyBecauseBusy) {
                        Surface(color = glass.marigoldBadgeBg, shape = CircleShape) {
                            Text(
                                text = "Quietly saved while busy",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.marigoldBadgeFg,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (!item.voiceScript.isNullOrBlank()) {
                IconButton(
                    onClick = onReplay,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_replay_voice),
                        tint = glass.accentSaffron,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
