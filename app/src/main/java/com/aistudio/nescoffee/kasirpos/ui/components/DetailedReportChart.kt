package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.domain.ChartPointUi
import com.aistudio.nescoffee.kasirpos.domain.ReportChartData
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlin.math.abs

enum class ReportChartMetric(val label: String) {
    OMZET("Omzet"),
    LABA_KOTOR("Laba Kotor"),
    CUP("Cup")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailedReportChartCard(
    data: ReportChartData,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    var metric by remember { mutableIntStateOf(0) }
    val selectedMetric = ReportChartMetric.entries[metric]
    var selectedIdx by remember(data.points, selectedMetric) { mutableIntStateOf(-1) }

    val values: List<Double> = remember(data.points, selectedMetric) {
        data.points.map { p ->
            when (selectedMetric) {
                ReportChartMetric.OMZET -> p.totalRevenue.toDouble()
                ReportChartMetric.LABA_KOTOR -> p.grossProfit.toDouble().coerceAtLeast(0.0)
                ReportChartMetric.CUP -> p.cups.toDouble()
            }
        }
    }
    val avgValue: Double = when (selectedMetric) {
        ReportChartMetric.OMZET -> data.avgRevenue.toDouble()
        ReportChartMetric.LABA_KOTOR -> data.avgGrossProfit.toDouble().coerceAtLeast(0.0)
        ReportChartMetric.CUP -> data.avgCups
    }
    val maxValue = remember(values, avgValue) {
        maxOf(values.maxOrNull() ?: 1.0, avgValue, 1.0)
    }
    val deltaPct = when (selectedMetric) {
        ReportChartMetric.OMZET -> data.revenueDeltaPct
        ReportChartMetric.LABA_KOTOR -> data.grossProfitDeltaPct
        ReportChartMetric.CUP -> data.cupsDeltaPct
    }

    val activePoint: ChartPointUi? = selectedIdx.takeIf { it in data.points.indices }?.let { data.points[it] }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (data.isHourly) "Grafik Detail per Jam" else "Grafik Detail per Hari",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
                val deltaText = if (deltaPct == null) {
                    "Periode sebelumnya kosong"
                } else {
                    val sign = if (deltaPct >= 0) "+" else "-"
                    "$sign${Formatters.formatQty(abs(deltaPct))}% vs periode lalu"
                }
                Text(
                    deltaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        deltaPct == null -> tokens.textSecondary
                        deltaPct >= 0 -> BrandColors.SuccessSoft
                        else -> BrandColors.Danger
                    }
                )
            }
        }

        SlidingPillRow(
            items = ReportChartMetric.entries,
            selectedItem = selectedMetric,
            labelProvider = { it.label },
            onSelect = { metric = it.ordinal },
            modifier = Modifier.fillMaxWidth(),
            tagPrefix = "chart_metric"
        )

        // Stacked/Bar Chart Canvas (RenderEffect tidak pernah menyentuh teks/ikon)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .pointerInput(data.points.size) {
                    detectTapGestures { offset ->
                        val count = data.points.size
                        if (count <= 0) return@detectTapGestures
                        val idx = ((offset.x / size.width) * count).toInt().coerceIn(0, count - 1)
                        selectedIdx = if (selectedIdx == idx) -1 else idx
                    }
                }
        ) {
            val count = data.points.size.coerceAtLeast(1)
            val gap = (size.width / count) * 0.22f
            val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
            val dashed = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

            // Horizontal reference lines (0, 50%, 100%)
            drawLine(color = Color.Gray.copy(alpha = 0.2f), start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 1f)
            drawLine(color = Color.Gray.copy(alpha = 0.2f), start = Offset(0f, size.height * 0.5f), end = Offset(size.width, size.height * 0.5f), strokeWidth = 1f)
            drawLine(color = Color.Gray.copy(alpha = 0.28f), start = Offset(0f, size.height), end = Offset(size.width, size.height), strokeWidth = 1.5f)

            val cashBrush = Brush.verticalGradient(listOf(BrandColors.CrimsonLight, BrandColors.CrimsonDeep))
            val qrisColor = Color(0xFF0284C7)

            data.points.forEachIndexed { idx, p ->
                val x = idx * (barW + gap)
                val v = values[idx]
                val totalH = ((v / maxValue).toFloat() * size.height).coerceIn(if (v > 0.0) 6f else 0f, size.height)
                val isSelected = idx == selectedIdx
                val dimAlpha = if (selectedIdx >= 0 && !isSelected) 0.35f else 1f

                if (selectedMetric == ReportChartMetric.OMZET && p.totalRevenue > 0L) {
                    val cashRatio = (p.cashRevenue.toFloat() / p.totalRevenue.toFloat()).coerceIn(0f, 1f)
                    val cashH = totalH * cashRatio
                    val qrisH = totalH - cashH
                    if (cashH > 0f) {
                        drawRoundRect(
                            brush = cashBrush,
                            topLeft = Offset(x, size.height - cashH),
                            size = Size(barW, cashH),
                            cornerRadius = CornerRadius(6f, 6f),
                            alpha = dimAlpha
                        )
                    }
                    if (qrisH > 0f) {
                        drawRoundRect(
                            color = qrisColor.copy(alpha = dimAlpha),
                            topLeft = Offset(x, size.height - cashH - qrisH),
                            size = Size(barW, qrisH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                } else if (totalH > 0f) {
                    drawRoundRect(
                        brush = cashBrush,
                        topLeft = Offset(x, size.height - totalH),
                        size = Size(barW, totalH),
                        cornerRadius = CornerRadius(6f, 6f),
                        alpha = dimAlpha
                    )
                }

                if (isSelected) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(x - 1.5f, (size.height - totalH - 1.5f).coerceAtLeast(0f)),
                        size = Size(barW + 3f, (totalH + 3f).coerceAtMost(size.height)),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f)
                    )
                }
            }

            // Garis rata-rata putus-putus
            if (avgValue > 0.0) {
                val avgY = (size.height - (avgValue / maxValue).toFloat() * size.height).coerceIn(2f, size.height - 2f)
                drawLine(
                    color = BrandColors.WarningSoft.copy(alpha = 0.85f),
                    start = Offset(0f, avgY),
                    end = Offset(size.width, avgY),
                    strokeWidth = 2f,
                    pathEffect = dashed
                )
            }
        }

        // X-axis labels sampled cleanly so never overlapping
        if (data.points.isNotEmpty()) {
            val step = (data.points.size / 6).coerceAtLeast(1)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                data.points.filterIndexed { i, _ -> i % step == 0 || i == data.points.lastIndex }.take(8).forEach { p ->
                    Text(p.label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (selectedMetric == ReportChartMetric.OMZET) {
                LegendDot("Tunai", BrandColors.CrimsonMain)
                LegendDot("QRIS", Color(0xFF0284C7))
            }
            val avgLabel = when (selectedMetric) {
                ReportChartMetric.OMZET -> "Rata-rata ${Formatters.formatRupiah(data.avgRevenue)}"
                ReportChartMetric.LABA_KOTOR -> "Rata-rata ${Formatters.formatRupiah(data.avgGrossProfit)}"
                ReportChartMetric.CUP -> "Rata-rata ${Formatters.formatQty(data.avgCups)} cup"
            }
            LegendDot(avgLabel, BrandColors.WarningSoft)
            data.peakIndex.takeIf { it in data.points.indices }?.let { idx ->
                val p = data.points[idx]
                Text("Puncak: ${p.label} (${Formatters.formatNumberCompact(p.totalRevenue)})", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
        }

        if (activePoint != null) {
            HorizontalDivider(color = tokens.dividerColor)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(activePoint.fullLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Omzet (Tunai + QRIS)", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    AppMoneyText(amount = activePoint.totalRevenue, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tunai • QRIS", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    Text("${Formatters.formatRupiah(activePoint.cashRevenue)} • ${Formatters.formatRupiah(activePoint.qrisRevenue)}", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("HPP • Laba Kotor", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    Text("${Formatters.formatRupiah(activePoint.hpp)} • ${Formatters.formatRupiah(activePoint.grossProfit)}", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Volume", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    Text("${activePoint.orders} transaksi • ${activePoint.cups} cup", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                }
            }
        } else {
            Text(
                "Ketuk batang grafik untuk melihat rincian Tunai, QRIS, HPP, Laba Kotor, dan Cup.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val tokens = LocalLiquidGlassTokens.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
    }
}
