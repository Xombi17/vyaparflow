package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MerchantProfile
import com.example.data.Product
import com.example.data.VoiceDialect
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary
import com.example.util.GstInvoicePdfGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrowthCampaignSheet(
    profile: MerchantProfile,
    products: List<Product>,
    dialect: VoiceDialect,
    onBroadcastSent: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalVyaparGlass.current

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Festive Offers, 1 = Smart Supplier Restock
    var discountPercent by remember { mutableIntStateOf(15) }
    var occasion by remember { mutableStateOf("Festive Dhamaka") }

    val featuredProducts = remember(products) {
        products.sortedByDescending { it.stockQty }.take(3)
    }
    val lowStockProducts = remember(products) {
        products.filter { it.stockQty <= 5L }.ifEmpty { products.sortedBy { it.stockQty }.take(3) }
    }

    val promoMessage = remember(profile, featuredProducts, discountPercent, occasion, dialect) {
        val itemsText = featuredProducts.joinToString("\n") { p ->
            val discounted = (p.priceInr * (100 - discountPercent) / 100.0).toInt()
            "• ${p.nameEnglish}: ₹$discounted (MRP ₹${p.priceInr.toInt()})"
        }.ifBlank { "• Handpicked Store Specials — Flat $discountPercent% OFF!" }

        val greeting = when (dialect) {
            VoiceDialect.MARATHI -> "Namaskar! ${profile.shopName} madhe $occasion suru aahe!"
            VoiceDialect.TAMIL -> "Vanakkam! ${profile.shopName} il $occasion sirappu thallupadi!"
            VoiceDialect.ENGLISH_IN -> "Hello from ${profile.shopName}! Our $occasion is live!"
            VoiceDialect.HINDI -> "Namaste! ${profile.shopName} par $occasion shuru ho gaya hai!"
        }
        val upiLine = if (profile.upiId.isNotBlank()) "\nInstant UPI: ${profile.upiId}" else ""
        "$greeting\n\nFlat $discountPercent% OFF on our top picks:\n$itemsText\n\nReply to order directly on WhatsApp or ONDC!$upiLine"
    }

    val restockPoMessage = remember(profile, lowStockProducts) {
        val lines = lowStockProducts.joinToString("\n") { p ->
            val reorderQty = (20L - p.stockQty).coerceAtLeast(10L)
            "• ${p.nameEnglish} (HSN ${p.hsnCode}) — Reorder $reorderQty ${p.unit} (Current stock: ${p.stockQty})"
        }.ifBlank { "• Please share latest wholesale rate list." }
        "Purchase Order from ${profile.shopName} (${profile.city}):\n\nPlease dispatch the following restock items with GST invoice:\n$lines\n\nGSTIN: ${profile.gstin.ifBlank { "Registered MSME" }}"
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
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = glass.saffronBadgeFg)
                    }
                    Column {
                        Text(
                            text = "WhatsApp Growth & Restock",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "1-tap customer offer broadcasts & automated supplier restock POs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Growth Studio")
                }
            }

            // Mode Switch Chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = {
                        VyaparHaptics.tap(view)
                        activeTab = 0
                    },
                    leadingIcon = { Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Festive Offers") },
                    modifier = Modifier.testTag("campaign_tab_offers")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = {
                        VyaparHaptics.tap(view)
                        activeTab = 1
                    },
                    leadingIcon = { Icon(Icons.Filled.Inventory, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Smart Restock (${lowStockProducts.size})") },
                    modifier = Modifier.testTag("campaign_tab_restock")
                )
            }

            if (activeTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Festive Dhamaka", "Weekend Sale", "Clearance Deal", "New Arrivals").forEach { occ ->
                        FilterChip(
                            selected = occasion == occ,
                            onClick = { occasion = occ },
                            label = { Text(occ) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Discount:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    listOf(10, 15, 20, 25).forEach { pct ->
                        FilterChip(
                            selected = discountPercent == pct,
                            onClick = { discountPercent = pct },
                            label = { Text("$pct% OFF") }
                        )
                    }
                }

                GlassCard(borderAccent = SaffronPrimary, contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("WHATSAPP BROADCAST PREVIEW", style = MaterialTheme.typography.labelSmall, color = glass.accentSaffron, fontWeight = FontWeight.Bold)
                        Text(text = promoMessage, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Button(
                    onClick = {
                        VyaparHaptics.confirm(view)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, promoMessage)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Send Offer on WhatsApp"))
                        onBroadcastSent("WhatsApp $occasion ($discountPercent% OFF) campaign ready to share!")
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("send_whatsapp_campaign_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Broadcast Offer on WhatsApp", fontWeight = FontWeight.Bold)
                }
            } else {
                GlassCard(borderAccent = EmeraldVerified, contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AUTO-GENERATED SUPPLIER PO", style = MaterialTheme.typography.labelSmall, color = glass.positiveText, fontWeight = FontWeight.Bold)
                            Surface(color = glass.saffronBadgeBg, shape = CircleShape) {
                                Text(
                                    text = "${lowStockProducts.size} Low SKUs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.saffronBadgeFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        lowStockProducts.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(p.nameEnglish, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(
                                    text = "Left: ${p.stockQty} • Order +${(20L - p.stockQty).coerceAtLeast(10L)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.accentSaffron
                                )
                            }
                        }
                        Text(
                            text = restockPoMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = {
                        VyaparHaptics.confirm(view)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, restockPoMessage)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Send Restock PO to Wholesaler"))
                        onBroadcastSent("Smart Restock Purchase Order shared for ${lowStockProducts.size} low-stock SKUs!")
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("send_restock_po_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send Restock PO on WhatsApp", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
