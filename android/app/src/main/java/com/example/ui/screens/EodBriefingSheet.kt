package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LedgerEntry
import com.example.data.MerchantProfile
import com.example.data.Order
import com.example.data.VoiceDialect
import com.example.ui.BusinessMetrics
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary
import com.example.util.GstInvoicePdfGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EodBriefingSheet(
    profile: MerchantProfile,
    metrics: BusinessMetrics,
    ledger: List<LedgerEntry>,
    orders: List<Order>,
    dialect: VoiceDialect,
    onSpeakBriefing: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalVyaparGlass.current

    val upiSales = remember(ledger) { ledger.filter { it.entryType == "SALE" && it.paymentMode == "UPI" }.sumOf { it.amountInr } }
    val cashSales = remember(ledger) { ledger.filter { it.entryType == "SALE" && it.paymentMode == "CASH" }.sumOf { it.amountInr } }
    val pendingPickups = remember(orders) { orders.count { it.status == "NEW" || it.status == "PICKUP_SCHEDULED" } }
    val todayLabel = remember { SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()) }

    val voiceScript = remember(metrics, upiSales, cashSales, pendingPickups, dialect) {
        when (dialect) {
            VoiceDialect.MARATHI -> "Shubh ratri! Aajchi dukaan closing report: ekun vikri ${metrics.totalSalesInr.toInt()} rupaye, nafa ${metrics.netProfitInr.toInt()} rupaye, udhaar baki ${metrics.pendingUdhaarInr.toInt()} rupaye, aani udya $pendingPickups courier pickups aahet."
            VoiceDialect.TAMIL -> "Indraiya kadai closing report: mottha virpanai ${metrics.totalSalesInr.toInt()} roobai, labam ${metrics.netProfitInr.toInt()} roobai, kadan baaki ${metrics.pendingUdhaarInr.toInt()} roobai, nalai $pendingPickups courier pickup ulladhu."
            VoiceDialect.ENGLISH_IN -> "End of day Dukaan Close briefing! Total sales ${metrics.totalSalesInr.toInt()} rupees (${upiSales.toInt()} UPI, ${cashSales.toInt()} cash), net profit ${metrics.netProfitInr.toInt()} rupees, net GST payable ${metrics.netGstPayableInr.toInt()} rupees, pending Udhaar ${metrics.pendingUdhaarInr.toInt()} rupees, and $pendingPickups pickups scheduled."
            VoiceDialect.HINDI -> "Shubh ratri! Aaj ki dukaan closing report: kul bikri ${metrics.totalSalesInr.toInt()} rupaye — jisme ${upiSales.toInt()} UPI aur ${cashSales.toInt()} cash. Net profit ${metrics.netProfitInr.toInt()} rupaye, pending udhaar ${metrics.pendingUdhaarInr.toInt()} rupaye, aur kal $pendingPickups courier pickups hain."
        }
    }

    val whatsappSummary = remember(profile, metrics, upiSales, cashSales, pendingPickups, todayLabel) {
        """
        📊 *${profile.shopName} — Dukaan Close Report ($todayLabel)*
        • Total Sales: ${GstInvoicePdfGenerator.formatInr(metrics.totalSalesInr)}
          ↳ UPI: ${GstInvoicePdfGenerator.formatInr(upiSales)} | Cash: ${GstInvoicePdfGenerator.formatInr(cashSales)}
        • Purchases & Expenses: ${GstInvoicePdfGenerator.formatInr(metrics.totalExpensesInr)}
        • Net Profit: ${GstInvoicePdfGenerator.formatInr(metrics.netProfitInr)}
        • Pending Udhaar: ${GstInvoicePdfGenerator.formatInr(metrics.pendingUdhaarInr)}
        • GST Output: ${GstInvoicePdfGenerator.formatInr(metrics.totalGstCollectedInr)} | ITC: -${GstInvoicePdfGenerator.formatInr(metrics.inputTaxCreditInr)} | Net Payable: ${GstInvoicePdfGenerator.formatInr(metrics.netGstPayableInr)}
        • Tomorrow's Pickups: $pendingPickups | Low-Stock SKUs: ${metrics.lowStockCount}
        Generated by VyaparFlow Voice OS
        """.trimIndent()
    }

    // Auto-speak the 15-second closing briefing when opened!
    LaunchedEffect(Unit) {
        onSpeakBriefing(voiceScript)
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
                            .background(glass.emeraldBadgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.NightsStay, contentDescription = null, tint = glass.emeraldBadgeFg)
                    }
                    Column {
                        Text(
                            text = "Dukaan Close • EOD Briefing",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$todayLabel • ${profile.shopName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close EOD Briefing")
                }
            }

            GlassCard(borderAccent = EmeraldVerified, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EodRow("Total Sales", GstInvoicePdfGenerator.formatInr(metrics.totalSalesInr), highlight = true)
                    EodRow("  • UPI Verified", GstInvoicePdfGenerator.formatInr(upiSales))
                    EodRow("  • Cash Counter", GstInvoicePdfGenerator.formatInr(cashSales))
                    EodRow("Purchases & Expenses", GstInvoicePdfGenerator.formatInr(metrics.totalExpensesInr))
                    EodRow("Net Cashflow Profit", GstInvoicePdfGenerator.formatInr(metrics.netProfitInr), highlight = true)
                }
            }

            GlassCard(borderAccent = SaffronPrimary, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EodRow("Pending Udhaar to Collect", GstInvoicePdfGenerator.formatInr(metrics.pendingUdhaarInr))
                    EodRow("Net GST Payable (after ITC)", GstInvoicePdfGenerator.formatInr(metrics.netGstPayableInr))
                    EodRow("Courier Pickups Queued", "$pendingPickups orders")
                    EodRow("Low-Stock SKUs to Reorder", "${metrics.lowStockCount} items")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        VyaparHaptics.tap(view)
                        onSpeakBriefing(voiceScript)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("eod_replay_voice_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Speak Again")
                }

                Button(
                    onClick = {
                        VyaparHaptics.confirm(view)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, whatsappSummary)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Daily Closing Report"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                    modifier = Modifier.weight(1.2f).height(48.dp).testTag("eod_share_whatsapp_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share WhatsApp", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun EodRow(label: String, value: String, highlight: Boolean = false) {
    val glass = LocalVyaparGlass.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = if (highlight) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) glass.positiveText else MaterialTheme.colorScheme.onSurface
        )
    }
}
