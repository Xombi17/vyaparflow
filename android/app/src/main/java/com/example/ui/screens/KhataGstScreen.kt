package com.example.ui.screens

import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BusinessCategory
import com.example.data.GstCalculator
import com.example.data.LedgerEntry
import com.example.data.MerchantProfile
import com.example.data.UiState
import com.example.data.VoiceDialect
import com.example.ui.BusinessMetrics
import com.example.ui.components.AnimatedInrText
import com.example.ui.components.GlassCard
import com.example.ui.components.SevenDayCashflowAndGstCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TabularMonoCodeStyle
import com.example.ui.theme.ThemePreference
import com.example.util.GstInvoicePdfGenerator
import com.example.util.VoicePersona

@Composable
fun KhataGstScreen(
    profile: MerchantProfile,
    metrics: BusinessMetrics,
    selectedDialect: VoiceDialect,
    ledgerState: UiState<List<LedgerEntry>>,
    listState: LazyListState = rememberLazyListState(),
    onOpenUpiQrPos: () -> Unit = {},
    onOpenBillScanner: () -> Unit = {},
    onOpenOcenSimulator: () -> Unit = {},
    onSettleUdhaar: (LedgerEntry) -> Unit,
    onDeleteEntry: (LedgerEntry) -> Unit,
    onOpenProfileSheet: () -> Unit,
    onExportInvoiceSuccess: () -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalVyaparGlass.current
    var filter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    val loadedLedger = (ledgerState as? UiState.Success)?.data.orEmpty()
    val filteredLedgerEntries = remember(loadedLedger, filter, searchQuery) {
        val q = searchQuery.trim()
        loadedLedger.filter { entry ->
            val matchesType = when (filter) {
                "ALL" -> true
                "PURCHASE" -> entry.entryType == "PURCHASE" || entry.entryType == "EXPENSE"
                else -> entry.entryType == filter
            }
            val matchesQuery = q.isBlank() ||
                entry.partyName.contains(q, ignoreCase = true) ||
                entry.description.contains(q, ignoreCase = true) ||
                (entry.invoiceNumber?.contains(q, ignoreCase = true) == true) ||
                (entry.hsnCode?.contains(q, ignoreCase = true) == true)
            matchesType && matchesQuery
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item(key = "khata_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Khata, GST & OCEN",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Real-time cashflow ledger, GSTR-1 readiness & WhatsApp Udhaar reminders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            VyaparHaptics.confirm(view)
                            onOpenBillScanner()
                        },
                        modifier = Modifier.testTag("khata_bill_scanner_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                            contentDescription = "Scan wholesaler bill for restock and GST ITC",
                            tint = glass.accentEmerald
                        )
                    }
                    IconButton(
                        onClick = {
                            VyaparHaptics.confirm(view)
                            onOpenUpiQrPos()
                        },
                        modifier = Modifier.testTag("khata_upi_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = stringResource(R.string.cd_open_upi_qr),
                            tint = glass.accentSaffron
                        )
                    }
                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            onOpenProfileSheet()
                        },
                        modifier = Modifier.testTag("khata_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.cd_merchant_profile),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // GST & Cashflow Hero Card with Animated Net Profit Counter
        item {
            val halfGst = GstCalculator.round2(metrics.totalGstCollectedInr / 2.0)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldMedium, Color(0xFF4B1D21))))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NET CASHFLOW PROFIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB9CDB8),
                                fontWeight = FontWeight.Bold
                            )
                            AnimatedInrText(
                                targetAmount = metrics.netProfitInr,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "GST COLLECTED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFEADBD6)
                                )
                                Text(
                                    text = GstInvoicePdfGenerator.formatInr(metrics.totalGstCollectedInr),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "CGST ₹${halfGst.toInt()} • SGST ₹${halfGst.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFDAE2D4)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CashflowMiniStat(
                            label = "Sales",
                            value = GstInvoicePdfGenerator.formatInr(metrics.totalSalesInr),
                            modifier = Modifier.weight(1f)
                        )
                        CashflowMiniStat(
                            label = "Purchases",
                            value = GstInvoicePdfGenerator.formatInr(metrics.totalExpensesInr),
                            modifier = Modifier.weight(1f)
                        )
                        CashflowMiniStat(
                            label = "Udhaar Due",
                            value = GstInvoicePdfGenerator.formatInr(metrics.pendingUdhaarInr),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 7-Day Interactive Cashflow & GST ITC Analytics Card (120Hz Canvas)
        item(key = "khata_seven_day_chart") {
            SevenDayCashflowAndGstCard(
                ledger = loadedLedger,
                metrics = metrics
            )
        }

        // GSTR-1 Monthly Tax Filing Readiness Card + 1-Tap CA Summary Share
        item {
            Gstr1ReadinessCard(
                ledger = loadedLedger,
                onShareGstr1 = {
                    GstInvoicePdfGenerator.shareGstr1Summary(context, profile, loadedLedger)
                    onExportInvoiceSuccess()
                }
            )
        }

        // OCEN 4.0 + MSME TEAM Scheme DPI Readiness Card (Tappable -> Interactive EMI Simulator)
        item(key = "khata_ocen_card_item") {
            GlassCard(
                shape = RoundedCornerShape(20.dp),
                contentPadding = 16.dp,
                onClick = {
                    VyaparHaptics.confirm(view)
                    onOpenOcenSimulator()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("khata_ocen_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = glass.accentMarigold
                            )
                            Text(
                                text = "OCEN 4.0 Cashflow Credit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(color = glass.marigoldBadgeBg, shape = CircleShape) {
                            Text(
                                text = "Score ${metrics.ocenCreditScore}/900",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.marigoldBadgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { ((metrics.ocenCreditScore - 300f) / 600f).coerceIn(0.1f, 1f) },
                        color = glass.positiveText,
                        trackColor = glass.emeraldBadgeBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                    )

                    Text(
                        text = "Verified voice ledger unlocks consent-based working capital estimate up to ${GstInvoicePdfGenerator.formatInr(metrics.ocenEligibleLimitInr)} via Account Aggregator.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = glass.positiveText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (profile.udyamNumber.isNotBlank()) {
                                "MSME TEAM ONDC Eligible • Udyam ${profile.udyamNumber}"
                            } else {
                                "Add Udyam & GSTIN in Settings for ₹5,000 ONDC TEAM subsidy"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accentEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Open Interactive EMI Simulator",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accentSaffron,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = glass.accentSaffron,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Search Bar + Filter Chips
        item(key = "khata_search_filters", contentType = "search_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search party, invoice #, description, or HSN…",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.cd_search_khata),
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
                        .testTag("khata_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All Khata",
                        "SALE" to "GST Sales",
                        "UDHAAR_GIVEN" to "Udhaar",
                        "PURCHASE" to "Purchases"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = {
                                VyaparHaptics.tap(view)
                                filter = key
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Ledger Entries
        when (ledgerState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ledgerState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val filtered = filteredLedgerEntries
                if (filtered.isEmpty()) {
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = 24.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = glass.accentEmerald,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = stringResource(R.string.ledger_empty_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(R.string.ledger_empty_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }, contentType = { "ledger_entry" }) { entry ->
                        LedgerEntryCard(
                            entry = entry,
                            onSettle = {
                                VyaparHaptics.confirm(view)
                                onSettleUdhaar(entry)
                            },
                            onRemindUdhaar = {
                                VyaparHaptics.tap(view)
                                GstInvoicePdfGenerator.shareUdhaarReminder(
                                    context = context,
                                    profile = profile,
                                    entry = entry,
                                    dialect = selectedDialect
                                )
                            },
                            onDelete = {
                                VyaparHaptics.tap(view)
                                onDeleteEntry(entry)
                            },
                            onExportPdf = {
                                VyaparHaptics.tap(view)
                                GstInvoicePdfGenerator.generateAndShareLedgerInvoice(context, profile, entry)
                                    .onSuccess { onExportInvoiceSuccess() }
                                    .onFailure { err ->
                                        onShowMessage("Invoice PDF failed: ${err.localizedMessage}")
                                    }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CashflowMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.13f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD4DDCE)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerEntryCard(
    entry: LedgerEntry,
    onSettle: () -> Unit,
    onRemindUdhaar: () -> Unit,
    onDelete: () -> Unit,
    onExportPdf: () -> Unit
) {
    val glass = LocalVyaparGlass.current
    val isInflow = entry.entryType == "SALE" || entry.entryType == "UDHAAR_RECEIVED"
    val isPendingUdhaar = entry.entryType == "UDHAAR_GIVEN" && !entry.settled

    GlassCard(
        shape = RoundedCornerShape(18.dp),
        borderAccent = if (isPendingUdhaar) SaffronPrimary else null,
        contentPadding = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = when {
                                isPendingUdhaar -> glass.saffronBadgeBg
                                isInflow -> glass.emeraldBadgeBg
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = CircleShape
                        ) {
                            Text(
                                text = entry.entryType.replace("_", " "),
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isPendingUdhaar -> glass.saffronBadgeFg
                                    isInflow -> glass.emeraldBadgeFg
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = entry.paymentMode,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (entry.settled && entry.entryType == "UDHAAR_GIVEN") {
                            Text(
                                text = "• SETTLED",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.positiveText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = entry.partyName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = entry.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (isInflow) "+" else "-"}${GstInvoicePdfGenerator.formatInr(entry.amountInr)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isInflow) glass.positiveText else glass.warningText,
                        fontWeight = FontWeight.Bold
                    )
                    if (entry.gstAmountInr > 0.0) {
                        Text(
                            text = "GST ${GstInvoicePdfGenerator.formatInr(entry.gstAmountInr)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isPendingUdhaar) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Button(
                            onClick = onSettle,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("settle_udhaar_button_${entry.id}")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Paid", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onRemindUdhaar,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("remind_udhaar_button_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = stringResource(R.string.cd_udhaar_remind),
                                tint = glass.accentSaffron,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.udhaar_remind_cta),
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accentSaffron
                            )
                        }
                    }
                } else {
                    Text(
                        text = entry.invoiceNumber ?: (entry.hsnCode?.let { "HSN $it" } ?: "Verified Khata"),
                        style = TabularMonoCodeStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.entryType == "SALE") {
                        OutlinedButton(
                            onClick = onExportPdf,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(
                                Icons.Filled.PictureAsPdf,
                                contentDescription = stringResource(R.string.cd_gst_invoice_pdf),
                                tint = glass.accentSaffron,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Delete ledger entry",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MerchantProfileSheet(
    profile: MerchantProfile,
    userEmail: String?,
    isGuestDemo: Boolean = false,
    activePersona: VoicePersona,
    themePreference: ThemePreference,
    onSelectPersona: (VoicePersona) -> Unit,
    onPreviewPersona: (VoicePersona) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalVyaparGlass.current
    val view = LocalView.current

    var shopName by remember(profile) { mutableStateOf(profile.shopName) }
    var ownerName by remember(profile) { mutableStateOf(profile.ownerName) }
    var city by remember(profile) { mutableStateOf(profile.city) }
    var businessCategory by remember(profile) {
        mutableStateOf(BusinessCategory.fromDisplayName(profile.businessCategory))
    }
    var gstin by remember(profile) { mutableStateOf(profile.gstin) }
    var udyam by remember(profile) { mutableStateOf(profile.udyamNumber) }
    var upiId by remember(profile) { mutableStateOf(profile.upiId) }
    var dialect by remember(profile) { mutableStateOf(VoiceDialect.fromLocaleTag(profile.preferredDialect)) }
    var ondcEnabled by remember(profile) { mutableStateOf(profile.ondcSellerEnabled) }
    var whatsappEnabled by remember(profile) { mutableStateOf(profile.whatsappCatalogEnabled) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Merchant Profile & Voice Settings",
                style = MaterialTheme.typography.headlineSmall
            )
            if (isGuestDemo) {
                Surface(
                    color = glass.saffronBadgeBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Demo Store Mode • Pre-seeded local store. Sign in with Google anytime to sync to Cloud Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.saffronBadgeFg,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (!userEmail.isNullOrBlank()) {
                Text(
                    text = "Signed in as $userEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Glass Theme Mode Switcher
            Text("App Glass Theme", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemePreference.entries.forEach { pref ->
                    FilterChip(
                        selected = themePreference == pref,
                        onClick = {
                            VyaparHaptics.tap(view)
                            onSelectTheme(pref)
                        },
                        label = { Text(pref.label) }
                    )
                }
            }

            // Soundbox Voice Persona Selector with 1-tap Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Soundbox Voice Persona", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = {
                        VyaparHaptics.tap(view)
                        onPreviewPersona(activePersona)
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_test_voice),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test ${activePersona.displayName}", style = MaterialTheme.typography.labelSmall)
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoicePersona.entries.forEach { persona ->
                    FilterChip(
                        selected = activePersona == persona,
                        onClick = {
                            VyaparHaptics.tap(view)
                            onSelectPersona(persona)
                        },
                        label = { Text("${persona.displayName} (${persona.subtitle})") }
                    )
                }
            }

            OutlinedTextField(
                value = shopName,
                onValueChange = { shopName = it },
                label = { Text("Shop / Enterprise Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = { Text("Proprietor Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("City & State") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it.trim().lowercase(Locale.ROOT) },
                label = { Text("Shop UPI ID (for Dynamic QR Payments)") },
                placeholder = { Text("e.g., yourname@okhdfcbank or 9876543210@paytm") },
                supportingText = { Text("Customer QR payments deposit directly into this bank account.") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = gstin,
                onValueChange = { gstin = it },
                label = { Text("GSTIN (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = udyam,
                onValueChange = { udyam = it },
                label = { Text("MSME Udyam Number (for TEAM Scheme)") },
                placeholder = { Text("UDYAM-MH-26-0041921") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Business Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BusinessCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = businessCategory == cat,
                        onClick = { businessCategory = cat },
                        label = { Text(cat.displayName) }
                    )
                }
            }

            Text("Default Voice Dialect", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceDialect.entries.forEach { d ->
                    FilterChip(
                        selected = dialect == d,
                        onClick = { dialect = d },
                        label = { Text(d.nativeLabel) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ONDC Seller Network Active", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = ondcEnabled, onCheckedChange = { ondcEnabled = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("WhatsApp Business Catalog Sync", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = whatsappEnabled, onCheckedChange = { whatsappEnabled = it })
            }

            Button(
                onClick = {
                    VyaparHaptics.confirm(view)
                    onSave(
                        shopName,
                        ownerName,
                        city,
                        businessCategory.displayName,
                        gstin,
                        udyam,
                        upiId,
                        dialect,
                        ondcEnabled,
                        whatsappEnabled
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_profile_button")
            ) {
                Text("Save Merchant Profile")
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isGuestDemo) "Exit Demo Store & Sign In" else "Sign Out")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
