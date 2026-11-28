package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MerchantProfile
import com.example.data.Order
import com.example.data.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TabularMonoCodeStyle
import com.example.util.GstInvoicePdfGenerator

@Composable
fun OrdersScreen(
    profile: MerchantProfile,
    ordersState: UiState<List<Order>>,
    listState: LazyListState = rememberLazyListState(),
    onBookPickup: (Order, String, String) -> Unit,
    onUpdateStatus: (Order, String) -> Unit,
    onReplayOrderAlert: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalVyaparGlass.current
    var selectedFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var pickupOrderTarget by remember { mutableStateOf<Order?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Orders & Logistics",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Voice-confirmed Shiprocket / Delhivery pickups & instant GST PDF invoices",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = "Search buyer, city, order #, or item…",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.cd_search_orders),
                    modifier = Modifier.size(19.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("orders_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to "All",
                "NEW" to "Action Needed",
                "PICKUP_SCHEDULED" to "Pickup Booked",
                "DISPATCHED" to "Dispatched",
                "DELIVERED" to "Delivered"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = {
                        VyaparHaptics.tap(view)
                        selectedFilter = key
                    },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (ordersState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ordersState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            is UiState.Success -> {
                val filtered = remember(ordersState.data, selectedFilter, searchQuery) {
                    val q = searchQuery.trim()
                    ordersState.data.filter { order ->
                        val matchesStatus = selectedFilter == "ALL" || order.status == selectedFilter
                        val matchesQuery = q.isBlank() ||
                            order.buyerName.contains(q, ignoreCase = true) ||
                            order.buyerCity.contains(q, ignoreCase = true) ||
                            order.orderNumber.contains(q, ignoreCase = true) ||
                            order.productName.contains(q, ignoreCase = true) ||
                            order.channel.contains(q, ignoreCase = true)
                        matchesStatus && matchesQuery
                    }
                }

                if (filtered.isEmpty()) {
                    GlassCard(
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = 28.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = glass.accentEmerald,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.orders_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.orders_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }, contentType = { "order_card" }) { order ->
                            OrderCard(
                                order = order,
                                onReplayAlert = {
                                    VyaparHaptics.tap(view)
                                    onReplayOrderAlert(
                                        "${order.buyerCity} se order ${order.orderNumber}: ${order.quantity} ${order.productName}, ${order.totalAmountInr.toInt()} rupaye ${order.paymentMode}."
                                    )
                                },
                                onBookPickupClick = {
                                    VyaparHaptics.tap(view)
                                    pickupOrderTarget = order
                                },
                                onAdvanceStatus = { next ->
                                    VyaparHaptics.confirm(view)
                                    onUpdateStatus(order, next)
                                },
                                onShareTracking = {
                                    VyaparHaptics.tap(view)
                                    GstInvoicePdfGenerator.shareOrderTracking(context, profile.shopName, order)
                                },
                                onGenerateInvoicePdf = {
                                    VyaparHaptics.tap(view)
                                    GstInvoicePdfGenerator.generateAndShareOrderInvoice(context, profile, order)
                                        .onFailure { err ->
                                            onShowMessage("PDF generation failed: ${err.localizedMessage}")
                                        }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val pickupOrder = pickupOrderTarget
    if (pickupOrder != null) {
        BookCourierPickupDialog(
            order = pickupOrder,
            onDismiss = { pickupOrderTarget = null },
            onConfirm = { partner, slot ->
                VyaparHaptics.confirm(view)
                pickupOrderTarget = null
                onBookPickup(pickupOrder, partner, slot)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderCard(
    order: Order,
    onReplayAlert: () -> Unit,
    onBookPickupClick: () -> Unit,
    onAdvanceStatus: (String) -> Unit,
    onShareTracking: () -> Unit,
    onGenerateInvoicePdf: () -> Unit
) {
    val glass = LocalVyaparGlass.current

    val statusBg = when (order.status) {
        "NEW" -> glass.saffronBadgeBg
        "PICKUP_SCHEDULED" -> glass.marigoldBadgeBg
        "DISPATCHED", "DELIVERED" -> glass.emeraldBadgeBg
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val statusFg = when (order.status) {
        "NEW" -> glass.saffronBadgeFg
        "PICKUP_SCHEDULED" -> glass.marigoldBadgeFg
        "DISPATCHED", "DELIVERED" -> glass.emeraldBadgeFg
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    GlassCard(
        shape = RoundedCornerShape(20.dp),
        borderAccent = if (order.status == "NEW") SaffronPrimary else null,
        contentPadding = 14.dp,
        modifier = Modifier.fillMaxWidth()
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
                    Surface(color = glass.emeraldBadgeBg, shape = CircleShape) {
                        Text(
                            text = order.channel,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.emeraldBadgeFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(color = statusBg, shape = CircleShape) {
                        Text(
                            text = order.status.replace("_", " "),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(onClick = onReplayAlert, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Replay voice alert",
                        tint = glass.accentSaffron,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${order.quantity}x ${order.productName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${order.buyerName} • ${order.buyerCity} • ${order.orderNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = GstInvoicePdfGenerator.formatInr(order.totalAmountInr),
                        style = MaterialTheme.typography.titleLarge,
                        color = glass.accentEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = order.paymentMode.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.positiveText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Tax & Logistics metadata strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "HSN ${order.hsnCode} • Taxable ${GstInvoicePdfGenerator.formatInr(order.taxableAmountInr)} + GST (${order.gstRatePercent}%) ${GstInvoicePdfGenerator.formatInr(order.gstAmountInr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!order.trackingId.isNullOrBlank()) {
                        Text(
                            text = "${order.courierPartner ?: "Courier"} • ${order.pickupSlot ?: "Scheduled"} • AWB ${order.trackingId}",
                            style = TabularMonoCodeStyle,
                            color = glass.accentEmerald
                        )
                    }
                }
            }

            // Responsive Action Row — gracefully wraps on compact 360dp phones while staying clean on wider phones
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (order.status) {
                    "NEW" -> {
                        Button(
                            onClick = onBookPickupClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color(0xFF281608)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("book_pickup_button_${order.id}")
                        ) {
                            Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Book Pickup")
                        }
                    }

                    "PICKUP_SCHEDULED" -> {
                        Button(
                            onClick = { onAdvanceStatus("DISPATCHED") },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Dispatched")
                        }
                    }

                    "DISPATCHED" -> {
                        Button(
                            onClick = { onAdvanceStatus("DELIVERED") },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Delivered")
                        }
                    }
                }

                if (!order.trackingId.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onShareTracking,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = "Share tracking link on WhatsApp",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Track")
                    }
                }

                OutlinedButton(
                    onClick = onGenerateInvoicePdf,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("order_pdf_button_${order.id}")
                ) {
                    Icon(
                        Icons.Filled.PictureAsPdf,
                        contentDescription = stringResource(R.string.cd_gst_invoice_pdf),
                        tint = glass.accentSaffron,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("GST PDF")
                }
            }
        }
    }
}

@Composable
private fun BookCourierPickupDialog(
    order: Order,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var partner by remember { mutableStateOf("Shiprocket Express") }
    var slot by remember { mutableStateOf("Tomorrow 10:00 AM") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Courier Pickup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Order ${order.orderNumber} for ${order.buyerName} (${order.buyerCity})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text("Select Logistics Partner", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Shiprocket Express", "Delhivery Surface", "India Post Parcel").forEach { p ->
                        FilterChip(selected = partner == p, onClick = { partner = p }, label = { Text(p) })
                    }
                }
                Text("Select Pickup Slot", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Today 4:00 PM", "Tomorrow 10:00 AM", "Tomorrow 2:00 PM").forEach { s ->
                        FilterChip(selected = slot == s, onClick = { slot = s }, label = { Text(s) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(partner, slot) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_courier_pickup_button")
            ) {
                Text("Book & Generate AWB")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
