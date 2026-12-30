package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyCoralStart
import com.example.ui.theme.FinexyGreenDot
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyPearl
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneySmallStyle
import java.math.BigDecimal
import kotlin.math.max

data class FinexyChartColumn(
    val label: String,
    val primaryAmount: BigDecimal,
    val hatchedAmount: BigDecimal,
)

@Composable
fun FinexyProfitLossHatchedChart(
    title: String,
    subtitle: String,
    columns: List<FinexyChartColumn>,
    primaryLegend: String = "Pemasukan",
    hatchedLegend: String = "Pengeluaran",
    modifier: Modifier = Modifier,
) {
    var selectedIndex by remember(columns.size) { mutableIntStateOf(columns.lastIndex.coerceAtLeast(0)) }
    val safeIndex = selectedIndex.coerceIn(0, max(0, columns.lastIndex))
    val activeCol = columns.getOrNull(safeIndex)
    val maxTotal = columns.maxOfOrNull {
        (it.primaryAmount.abs() + it.hatchedAmount.abs()).toFloat()
    }?.coerceAtLeast(1f) ?: 1f

    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "finexy_hatched_chart_anim",
    )

    val animatedColIndex by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "finexy_hatched_crosshair_anim",
    )

    FinexyBentoCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = FinexyCharcoal)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FinexyMuted)
            }
            if (activeCol != null) {
                Surface(
                    color = FinexyCoralSoft,
                    border = BorderStroke(1.dp, FinexyCoralMid.copy(alpha = 0.28f)),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(activeCol.label, style = MaterialTheme.typography.labelSmall, color = FinexyMuted)
                        Text(
                            Formatters.formatRupiah(activeCol.primaryAmount),
                            style = MoneySmallStyle,
                            fontFamily = JetBrainsMono,
                            color = FinexyCharcoal,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Surface(
            color = FinexyPearl,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, FinexyBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Laba & Biaya", style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChartLegendDot(hatchedLegend, FinexyCoralMid)
                        ChartLegendDot(primaryLegend, FinexyCharcoal)
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (columns.isNotEmpty()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .pointerInput(columns) {
                                detectTapGestures { offset ->
                                    val colW = size.width.toFloat() / columns.size.coerceAtLeast(1)
                                    val tapped = (offset.x / colW).toInt().coerceIn(0, columns.lastIndex)
                                    selectedIndex = tapped
                                }
                            },
                    ) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        for (i in 0..3) {
                            val y = (h - 10f) * (i / 3f) + 4f
                            drawLine(
                                color = FinexyBorder,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = if (i < 3) dash else null,
                            )
                        }

                        val slotWidth = w / columns.size
                        val barWidth = (slotWidth * 0.56f).coerceIn(18.dp.toPx(), 34.dp.toPx())
                        val gap = 4.dp.toPx()
                        val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())

                        // Spring-animated selection highlight pill + vertical crosshair guide
                        val activeSlotX = animatedColIndex * slotWidth
                        drawRoundRect(
                            color = FinexyWhite,
                            topLeft = Offset(activeSlotX + 3.dp.toPx(), 0f),
                            size = Size(slotWidth - 6.dp.toPx(), h),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        )
                        val centerLineX = activeSlotX + slotWidth / 2f
                        drawLine(
                            color = FinexyCoralMid.copy(alpha = 0.28f),
                            start = Offset(centerLineX, 4.dp.toPx()),
                            end = Offset(centerLineX, h - 4.dp.toPx()),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dash,
                        )

                        columns.forEachIndexed { idx, col ->
                            val primaryH = ((col.primaryAmount.abs().toFloat() / maxTotal) * (h - 18f) * animProgress)
                                .coerceAtLeast(10.dp.toPx())
                            val hatchedH = ((col.hatchedAmount.abs().toFloat() / maxTotal) * (h - 18f) * animProgress)
                                .coerceAtLeast(if (col.hatchedAmount > BigDecimal.ZERO) 12.dp.toPx() else 0f)

                            val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val isSelected = idx == safeIndex

                            val bottomY = h - 4f - primaryH
                            drawRoundRect(
                                color = if (isSelected) FinexyCharcoal else FinexyCharcoal.copy(alpha = 0.82f),
                                topLeft = Offset(x, bottomY),
                                size = Size(barWidth, primaryH),
                                cornerRadius = corner,
                            )

                            if (hatchedH > 0f) {
                                val topBarY = (bottomY - gap - hatchedH).coerceAtLeast(2.dp.toPx())
                                val actualHatchedH = (bottomY - gap - topBarY).coerceAtLeast(6.dp.toPx())
                                val rectPath = Path().apply {
                                    addRoundRect(
                                        RoundRect(
                                            rect = Rect(Offset(x, topBarY), Size(barWidth, actualHatchedH)),
                                            cornerRadius = corner,
                                        ),
                                    )
                                }
                                clipPath(rectPath) {
                                    drawRect(
                                        color = if (isSelected) FinexyCoralMid else FinexyCoralStart.copy(alpha = 0.86f),
                                        topLeft = Offset(x, topBarY),
                                        size = Size(barWidth, actualHatchedH),
                                    )
                                    val step = 6.dp.toPx()
                                    var stripeX = x - actualHatchedH
                                    while (stripeX < x + barWidth + actualHatchedH) {
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.30f),
                                            start = Offset(stripeX, topBarY + actualHatchedH),
                                            end = Offset(stripeX + actualHatchedH, topBarY),
                                            strokeWidth = 1.6.dp.toPx(),
                                        )
                                        stripeX += step
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        columns.forEachIndexed { idx, col ->
                            val isSelected = idx == safeIndex
                            Text(
                                text = col.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) FinexyCharcoal else FinexyMuted,
                                maxLines = 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { selectedIndex = idx }
                                    .padding(vertical = 3.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = FinexyMuted)
    }
}

@Composable
fun FinexyStripedLimitCard(
    title: String,
    spentLabel: String,
    limitLabel: String,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0.04f, 1f)
    val animProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "finexy_striped_limit",
    )

    FinexyBentoCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = FinexyCharcoal)
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50)),
        ) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = FinexyPearl,
                size = size,
                cornerRadius = CornerRadius(h / 2f, h / 2f),
            )
            val trackStep = 8.dp.toPx()
            var tx = -h
            while (tx < w + h) {
                drawLine(
                    color = FinexyBorder.copy(alpha = 0.7f),
                    start = Offset(tx, h),
                    end = Offset(tx + h, 0f),
                    strokeWidth = 1.5.dp.toPx(),
                )
                tx += trackStep
            }

            val fillW = w * animProgress
            val fillPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(Offset.Zero, Size(fillW, h)),
                        cornerRadius = CornerRadius(h / 2f, h / 2f),
                    ),
                )
            }
            clipPath(fillPath) {
                drawRect(color = FinexyCoralMid, size = Size(fillW, h))
                var sx = -h
                while (sx < fillW + h) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = Offset(sx, h),
                        end = Offset(sx + h, 0f),
                        strokeWidth = 1.6.dp.toPx(),
                    )
                    sx += 6.dp.toPx()
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(spentLabel, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono, color = FinexyCharcoal)
            Text(limitLabel, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono, color = FinexyMuted)
        }
    }
}

@Composable
fun ErpMarginStructureGauge(
    netSales: BigDecimal,
    cogsTotal: BigDecimal,
    operatingExpenses: BigDecimal,
    operatingProfit: BigDecimal,
    modifier: Modifier = Modifier,
) {
    val salesFloat = netSales.toFloat().coerceAtLeast(1f)
    val cogsRatio = (cogsTotal.toFloat() / salesFloat).coerceIn(0f, 1f)
    val opexRatio = (operatingExpenses.toFloat() / salesFloat).coerceIn(0f, 1f - cogsRatio)
    val marginRatio = (1f - cogsRatio - opexRatio).coerceAtLeast(0f)

    val animCogs by animateFloatAsState(cogsRatio, tween(480, easing = FastOutSlowInEasing), label = "cogs_gauge")
    val animOpex by animateFloatAsState(opexRatio, tween(480, easing = FastOutSlowInEasing), label = "opex_gauge")
    val animMargin by animateFloatAsState(marginRatio, tween(480, easing = FastOutSlowInEasing), label = "margin_gauge")

    val netMarginPct = if (netSales > BigDecimal.ZERO) {
        ((operatingProfit.toFloat() / netSales.toFloat()) * 100f).toInt()
    } else 0

    FinexyBentoCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Porsi Modal, Biaya & Laba", style = MaterialTheme.typography.titleMedium, color = FinexyCharcoal)
                Text("Perbandingan biaya terhadap total penjualan", style = MaterialTheme.typography.bodySmall, color = FinexyMuted)
            }
            StatusBadge(
                text = "Laba $netMarginPct%",
                tone = if (operatingProfit >= BigDecimal.ZERO) BadgeTone.SUCCESS else BadgeTone.ERROR,
            )
        }

        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(50)),
        ) {
            val w = size.width
            val h = size.height
            drawRect(color = FinexyPearl, size = size)
            if (netSales > BigDecimal.ZERO) {
                val cogsW = w * animCogs
                val opexW = w * animOpex
                val marginW = w * animMargin
                if (cogsW > 0f) {
                    drawRect(color = FinexyCoralMid, topLeft = Offset.Zero, size = Size(cogsW, h))
                }
                if (opexW > 0f) {
                    drawRect(color = FinexyCharcoal, topLeft = Offset(cogsW, 0f), size = Size(opexW, h))
                }
                if (marginW > 0f) {
                    drawRect(color = FinexyGreenDot, topLeft = Offset(cogsW + opexW, 0f), size = Size(marginW, h))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GaugeLegendItem("Modal Bahan ${(cogsRatio * 100).toInt()}%", FinexyCoralMid)
            GaugeLegendItem("Biaya ${(opexRatio * 100).toInt()}%", FinexyCharcoal)
            GaugeLegendItem("Laba ${(marginRatio * 100).toInt()}%", FinexyGreenDot)
        }
    }
}

@Composable
private fun GaugeLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = FinexyMuted)
    }
}

@Composable
fun ErpStockHealthGauge(
    currentStock: BigDecimal,
    minimumStock: BigDecimal,
    isLow: Boolean,
    modifier: Modifier = Modifier,
) {
    val minVal = minimumStock.toFloat().coerceAtLeast(1f)
    val capacity = minVal * 2.5f
    val fillRatio = (currentStock.toFloat() / capacity).coerceIn(0.05f, 1f)
    val animFill by animateFloatAsState(
        targetValue = fillRatio,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "stock_gauge",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(RoundedCornerShape(50)),
    ) {
        val w = size.width
        val h = size.height
        drawRect(color = FinexyPearl, size = size)
        val fillW = w * animFill
        drawRoundRect(
            color = if (isLow) FinexyCoralMid else FinexyGreenDot,
            size = Size(fillW, h),
            cornerRadius = CornerRadius(h / 2f, h / 2f),
        )
    }
}
