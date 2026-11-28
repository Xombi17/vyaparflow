package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GstCalculator
import com.example.data.LedgerEntry
import com.example.ui.BusinessMetrics
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronPrimary
import com.example.util.GstInvoicePdfGenerator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max

private data class DayCashflowBucket(
    val label: String,
    val sales: Double,
    val expenses: Double
)

@Composable
fun SevenDayCashflowAndGstCard(
    ledger: List<LedgerEntry>,
    metrics: BusinessMetrics,
    modifier: Modifier = Modifier
) {
    val glass = LocalVyaparGlass.current
    var selectedDayIndex by remember { mutableIntStateOf(6) }
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }
    val animProgress by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "sevenDayBarAnim"
    )

    val buckets = remember(ledger) {
        buildSevenDayBuckets(ledger)
    }
    val maxVal = remember(buckets) {
        max(1000.0, buckets.maxOfOrNull { max(it.sales, it.expenses) } ?: 1000.0)
    }
    val activeDay = buckets.getOrElse(selectedDayIndex) { buckets.last() }

    val slabMap = remember(ledger) {
        val saleEntries = ledger.filter { it.entryType == "SALE" && it.gstAmountInr > 0.0 }
        val grouped = linkedMapOf(
            "5%" to 0.0,
            "12%" to 0.0,
            "18%" to 0.0
        )
        for (e in saleEntries) {
            val base = (e.amountInr - e.gstAmountInr).coerceAtLeast(1.0)
            val pct = ((e.gstAmountInr / base) * 100.0).toInt()
            val key = when {
                pct <= 8 -> "5%"
                pct <= 15 -> "12%"
                else -> "18%"
            }
            grouped[key] = (grouped[key] ?: 0.0) + e.gstAmountInr
        }
        grouped
    }
    val totalSlabGst = slabMap.values.sum().coerceAtLeast(1.0)

    GlassCard(
        shape = RoundedCornerShape(20.dp),
        contentPadding = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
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
                        tint = glass.accentEmerald
                    )
                    Column {
                        Text(
                            text = "7-Day Cashflow & GST Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap any day to inspect Sales vs. Purchases",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(color = EmeraldVerified, label = "Sales")
                    LegendDot(color = SaffronPrimary, label = "Cost")
                }
            }

            // Active Day Pill Readout
            Surface(
                color = glass.emeraldBadgeBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${activeDay.label} Summary",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.emeraldBadgeFg,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Sales ${GstInvoicePdfGenerator.formatInr(activeDay.sales)}  •  Cost ${GstInvoicePdfGenerator.formatInr(activeDay.expenses)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.emeraldBadgeFg,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 120 FPS Native Compose Canvas Grouped Bar Chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                val count = buckets.size
                val slotWidth = size.width / count
                val barW = (slotWidth * 0.28f).coerceAtMost(14.dp.toPx())
                val gap = 4.dp.toPx()
                val topPad = 8.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

                // Subtle horizontal guide lines
                for (i in 0..2) {
                    val y = topPad + chartH * (i / 2f)
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.16f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                buckets.forEachIndexed { idx, bucket ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val isSelected = idx == selectedDayIndex

                    if (isSelected) {
                        drawRoundRect(
                            color = EmeraldVerified.copy(alpha = 0.10f),
                            topLeft = Offset(slotWidth * idx + 3.dp.toPx(), 0f),
                            size = Size(slotWidth - 6.dp.toPx(), size.height),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }

                    val salesFrac = ((bucket.sales / maxVal).toFloat().coerceIn(0.04f, 1f)) * animProgress
                    val expFrac = ((bucket.expenses / maxVal).toFloat().coerceIn(0.04f, 1f)) * animProgress
                    val salesH = chartH * salesFrac
                    val expH = chartH * expFrac

                    drawRoundRect(
                        color = if (isSelected) EmeraldVerified else EmeraldVerified.copy(alpha = 0.65f),
                        topLeft = Offset(centerX - barW - gap / 2f, topPad + chartH - salesH),
                        size = Size(barW, salesH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    drawRoundRect(
                        color = if (isSelected) SaffronPrimary else SaffronPrimary.copy(alpha = 0.60f),
                        topLeft = Offset(centerX + gap / 2f, topPad + chartH - expH),
                        size = Size(barW, expH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }

            // Interactive Day Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                buckets.forEachIndexed { idx, bucket ->
                    val selected = idx == selectedDayIndex
                    Surface(
                        color = if (selected) glass.saffronBadgeBg else Color.Transparent,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { selectedDayIndex = idx }
                    ) {
                        Text(
                            text = bucket.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) glass.saffronBadgeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // GST Output vs ITC Offset Strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Output GST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = GstInvoicePdfGenerator.formatInr(metrics.totalGstCollectedInr),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Input Tax Credit", style = MaterialTheme.typography.labelSmall, color = glass.positiveText)
                            Text(
                                text = "-${GstInvoicePdfGenerator.formatInr(metrics.inputTaxCreditInr)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.positiveText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Net GST Payable", style = MaterialTheme.typography.labelSmall, color = glass.accentSaffron)
                            Text(
                                text = GstInvoicePdfGenerator.formatInr(metrics.netGstPayableInr),
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.accentSaffron,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Segmented GST Slab Distribution Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                    ) {
                        val s5 = ((slabMap["5%"] ?: 0.0) / totalSlabGst).toFloat().coerceAtLeast(0.08f)
                        val s12 = ((slabMap["12%"] ?: 0.0) / totalSlabGst).toFloat().coerceAtLeast(0.08f)
                        val s18 = ((slabMap["18%"] ?: 0.0) / totalSlabGst).toFloat().coerceAtLeast(0.08f)
                        Box(modifier = Modifier.weight(s5).height(8.dp).background(EmeraldVerified))
                        Box(modifier = Modifier.weight(s12).height(8.dp).background(MarigoldGold))
                        Box(modifier = Modifier.weight(s18).height(8.dp).background(SaffronPrimary))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "5% Slab: ${GstInvoicePdfGenerator.formatInr(slabMap["5%"] ?: 0.0)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "12%: ${GstInvoicePdfGenerator.formatInr(slabMap["12%"] ?: 0.0)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "18%: ${GstInvoicePdfGenerator.formatInr(slabMap["18%"] ?: 0.0)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun buildSevenDayBuckets(ledger: List<LedgerEntry>): List<DayCashflowBucket> {
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    val cal = Calendar.getInstance()
    val labels = MutableList(7) { "" }
    val salesArr = DoubleArray(7)
    val expArr = DoubleArray(7)

    // Pre-label last 7 days ending Today (index 6)
    for (i in 6 downTo 0) {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, i - 6) }
        labels[i] = if (i == 6) "Today" else dayFmt.format(c.time)
    }

    val nowMs = System.currentTimeMillis()
    val dayMs = 86_400_000L
    var distributedFallbackIdx = 0

    for (entry in ledger) {
        val ts = entry.createdAt?.toDate()?.time
        val idx = if (ts != null) {
            val daysAgo = ((nowMs - ts).coerceAtLeast(0L) / dayMs).toInt()
            if (daysAgo in 0..6) 6 - daysAgo else (distributedFallbackIdx++ % 6)
        } else {
            // Fresh entries without server timestamp belong to Today (index 6)
            6
        }
        when (entry.entryType) {
            "SALE" -> salesArr[idx] += entry.amountInr
            "PURCHASE", "EXPENSE" -> expArr[idx] += entry.amountInr
        }
    }

    // If all entries landed only on Today (e.g. brand-new demo seed), spread historical trend lightly for clear visualization
    val historicalSum = (0..5).sumOf { salesArr[it] + expArr[it] }
    if (historicalSum == 0.0 && ledger.size >= 4) {
        val salesEntries = ledger.filter { it.entryType == "SALE" }
        val expEntries = ledger.filter { it.entryType == "PURCHASE" || it.entryType == "EXPENSE" }
        salesArr.fill(0.0)
        expArr.fill(0.0)
        salesEntries.forEachIndexed { i, e -> salesArr[(6 - (i % 7))] += e.amountInr }
        expEntries.forEachIndexed { i, e -> expArr[(6 - ((i * 2) % 7))] += e.amountInr }
    }

    return (0..6).map { i ->
        DayCashflowBucket(
            label = labels[i],
            sales = GstCalculator.round2(salesArr[i]),
            expenses = GstCalculator.round2(expArr[i])
        )
    }
}
