package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GstCalculator
import com.example.data.LedgerEntry
import com.example.ui.BusinessMetrics
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TabularMonoCodeStyle
import com.example.util.GstInvoicePdfGenerator

private data class ChartMetricBar(
    val label: String,
    val amount: Double,
    val color: Color
)

@Composable
fun CashflowAnalyticsChartCard(
    metrics: BusinessMetrics,
    modifier: Modifier = Modifier
) {
    val glass = LocalVyaparGlass.current
    val bars = listOf(
        ChartMetricBar("Sales", metrics.totalSalesInr, EmeraldVerified),
        ChartMetricBar("Purchases", metrics.totalExpensesInr, Color(0xFF3E7CB1)),
        ChartMetricBar("Udhaar Due", metrics.pendingUdhaarInr, SaffronPrimary),
        ChartMetricBar("GST Split", metrics.totalGstCollectedInr, MarigoldGold)
    )
    val maxVal = bars.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        imageVector = Icons.Filled.BarChart,
                        contentDescription = null,
                        tint = glass.accentEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Cashflow Pulse Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(color = glass.emeraldBadgeBg, shape = CircleShape) {
                    Text(
                        text = "LIVE LEDGER",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.emeraldBadgeFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                bars.forEach { bar ->
                    val targetRatio = (bar.amount / maxVal).toFloat().coerceIn(0.04f, 1f)
                    val animatedRatioState = animateFloatAsState(
                        targetValue = if (bar.amount <= 0.0) 0.03f else targetRatio,
                        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                        label = "bar_${bar.label}"
                    )
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bar.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = GstInvoicePdfGenerator.formatInr(bar.amount),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .graphicsLayer()
                        ) {
                            val corner = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                color = bar.color,
                                topLeft = Offset.Zero,
                                size = Size(size.width * animatedRatioState.value, size.height),
                                cornerRadius = corner
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Gstr1ReadinessCard(
    ledger: List<LedgerEntry>,
    onShareGstr1: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalVyaparGlass.current
    val view = LocalView.current

    val sales = ledger.filter { it.entryType == "SALE" }
    val grossSales = GstCalculator.round2(sales.sumOf { it.amountInr })
    val totalGst = GstCalculator.round2(sales.sumOf { it.gstAmountInr })
    val taxable = GstCalculator.round2((grossSales - totalGst).coerceAtLeast(0.0))
    val halfGst = GstCalculator.round2(totalGst / 2.0)
    val distinctHsns = sales.mapNotNull { it.hsnCode?.takeIf { c -> c.isNotBlank() } }.distinct()

    GlassCard(
        borderAccent = glass.accentEmerald,
        modifier = modifier.fillMaxWidth()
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
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = glass.accentSaffron,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.gstr1_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(color = glass.saffronBadgeBg, shape = CircleShape) {
                    Text(
                        text = "${sales.size} INVOICES",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.saffronBadgeFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GstrStatBox(
                    label = "Taxable Value",
                    value = GstInvoicePdfGenerator.formatInr(taxable),
                    modifier = Modifier.weight(1f)
                )
                GstrStatBox(
                    label = "CGST + SGST",
                    value = "${GstInvoicePdfGenerator.formatInr(halfGst)} ea",
                    modifier = Modifier.weight(1f)
                )
            }

            if (distinctHsns.isNotEmpty()) {
                Text(
                    text = "HSN Slabs Tracked: ${distinctHsns.take(5).joinToString(" • ")}",
                    style = TabularMonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = {
                    VyaparHaptics.confirm(view)
                    onShareGstr1()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_gstr1_summary_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = stringResource(R.string.cd_share_gstr1),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.gstr1_share_cta))
            }
        }
    }
}

@Composable
private fun GstrStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
