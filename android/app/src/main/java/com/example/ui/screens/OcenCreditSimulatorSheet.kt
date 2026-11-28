package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MerchantProfile
import com.example.ui.BusinessMetrics
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary
import com.example.util.GstInvoicePdfGenerator
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcenCreditSimulatorSheet(
    profile: MerchantProfile,
    metrics: BusinessMetrics,
    onSimulateSanction: (Double, Int, Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current
    val glass = LocalVyaparGlass.current

    val maxLimit = metrics.ocenEligibleLimitInr.coerceAtLeast(25_000.0).toFloat()
    var loanAmount by remember(maxLimit) { mutableFloatStateOf((maxLimit * 0.6f).coerceIn(10_000f, maxLimit)) }
    var tenureMonths by remember { mutableIntStateOf(6) }
    var simulatedSuccess by remember { mutableStateOf(false) }

    // Dynamic annual interest rate discounted by verified OCEN cashflow score
    val annualRatePercent = remember(metrics.ocenCreditScore) {
        when {
            metrics.ocenCreditScore >= 800 -> 11.2
            metrics.ocenCreditScore >= 740 -> 12.5
            metrics.ocenCreditScore >= 680 -> 14.0
            else -> 15.8
        }
    }

    val monthlyEmi = remember(loanAmount, tenureMonths, annualRatePercent) {
        val r = (annualRatePercent / 12.0) / 100.0
        val n = tenureMonths.toDouble()
        val factor = (1.0 + r).pow(n)
        loanAmount.toDouble() * r * factor / (factor - 1.0)
    }
    val totalRepayable = monthlyEmi * tenureMonths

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
                            .background(glass.marigoldBadgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = glass.marigoldBadgeFg)
                    }
                    Column {
                        Text(
                            text = "OCEN 4.0 Credit Simulator",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Consent-based Account Aggregator MSME working capital preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close OCEN Simulator")
                }
            }

            // Live 4-Factor Score Breakdown
            GlassCard(borderAccent = EmeraldVerified, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "VyaparFlow Trust Score",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(color = glass.emeraldBadgeBg, shape = CircleShape) {
                            Text(
                                text = "${metrics.ocenCreditScore} / 900",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.emeraldBadgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    ScoreFactorRow("UPI Verified Cashflow", if (metrics.totalSalesInr > 5000) 0.92f else 0.65f, "Strong")
                    ScoreFactorRow("GST & HSN Compliance", if (metrics.totalGstCollectedInr > 0) 0.88f else 0.60f, "GSTR-1 Ready")
                    ScoreFactorRow("ONDC Catalog Depth", (metrics.publishedSkuCount / 10f).coerceIn(0.35f, 1f), "${metrics.publishedSkuCount} Live SKUs")
                    ScoreFactorRow("Udyam / MSME Identity", if (profile.udyamNumber.isNotBlank()) 1f else 0.55f, if (profile.udyamNumber.isNotBlank()) "Verified" else "Add Udyam")
                }
            }

            // Interactive Loan Amount & Tenure Sliders
            GlassCard(borderAccent = SaffronPrimary, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Working Capital Amount", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = GstInvoicePdfGenerator.formatInr(loanAmount.toDouble()),
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.accentEmerald,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Slider(
                        value = loanAmount,
                        onValueChange = { loanAmount = (it / 1000f).toInt() * 1000f },
                        valueRange = 10_000f..maxLimit,
                        modifier = Modifier.testTag("ocen_amount_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tenure:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        listOf(3, 6, 12).forEach { m ->
                            FilterChip(
                                selected = tenureMonths == m,
                                onClick = {
                                    VyaparHaptics.tap(view)
                                    tenureMonths = m
                                },
                                label = { Text("$m Months") },
                                modifier = Modifier.testTag("ocen_tenure_$m")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Est. Interest", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${annualRatePercent}% p.a.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = glass.positiveText)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Monthly EMI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(GstInvoicePdfGenerator.formatInr(monthlyEmi), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Payable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(GstInvoicePdfGenerator.formatInr(totalRepayable), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (simulatedSuccess) {
                Surface(
                    color = glass.emeraldBadgeBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = glass.emeraldBadgeFg)
                        Text(
                            text = "Pre-Qualified! ${GstInvoicePdfGenerator.formatInr(loanAmount.toDouble())} working capital preview ready at ${annualRatePercent}% p.a. via Account Aggregator.",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.emeraldBadgeFg,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Button(
                onClick = {
                    VyaparHaptics.confirm(view)
                    simulatedSuccess = true
                    onSimulateSanction(loanAmount.toDouble(), tenureMonths, annualRatePercent, monthlyEmi)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ocen_simulate_sanction_button")
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Simulate Instant OCEN Sanction", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ScoreFactorRow(label: String, progress: Float, badge: String) {
    val glass = LocalVyaparGlass.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(badge, style = MaterialTheme.typography.labelSmall, color = glass.positiveText, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0.05f, 1f) },
            color = glass.positiveText,
            trackColor = glass.emeraldBadgeBg,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        )
    }
}
