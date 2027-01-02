package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.domain.PaymentMethod
import com.example.domain.SaleRecord
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.PosAccent
import com.example.ui.theme.PosInk
import com.example.ui.theme.PosPositive
import com.example.ui.theme.warungColors
import java.math.BigDecimal
import kotlin.math.roundToInt

private fun snapPx(value: Float): Float = value.roundToInt().toFloat()

private fun snapStrokePx(value: Float): Float = value.roundToInt().coerceAtLeast(1).toFloat()

data class SalesTimeBucket(
    val label: String,
    val rangeLabel: String,
    val total: BigDecimal,
    val txCount: Int,
)

data class PaymentMixItem(
    val method: PaymentMethod,
    val label: String,
    val amount: BigDecimal,
    val color: Color,
)

private fun parseHourFromTimestamp(timestamp: String): Int? {
    val timePart = when {
        timestamp.contains("T") -> timestamp.substringAfter("T")
        timestamp.contains(" ") -> timestamp.substringAfter(" ")
        else -> return null
    }
    return timePart.take(2).toIntOrNull()?.takeIf { it in 0..23 }
}

fun computeSalesByPeriod(
    sales: List<SaleRecord>,
    businessDateFilter: String? = null,
): List<SalesTimeBucket> {
    val active = sales.filter {
        it.status != "voided" && (businessDateFilter == null || it.businessDate == businessDateFilter)
    }
    val totals = Array(4) { BigDecimal.ZERO }
    val counts = IntArray(4)

    active.forEach { sale ->
        val hour = parseHourFromTimestamp(sale.createdAt) ?: 12
        val idx = when (hour) {
            in 0..10 -> 0 // Pagi
            in 11..14 -> 1 // Siang
            in 15..17 -> 2 // Sore
            else -> 3 // Malam
        }
        totals[idx] = totals[idx] + sale.total
        counts[idx] += 1
    }

    return listOf(
        SalesTimeBucket("Pagi", "05–10", totals[0], counts[0]),
        SalesTimeBucket("Siang", "11–14", totals[1], counts[1]),
        SalesTimeBucket("Sore", "15–17", totals[2], counts[2]),
        SalesTimeBucket("Malam", "18–23", totals[3], counts[3]),
    )
}

fun computePaymentMix(
    sales: List<SaleRecord>,
    startDate: String? = null,
    endDate: String? = null,
): List<PaymentMixItem> {
    val active = sales.filter { sale ->
        sale.status != "voided" &&
            (startDate == null || sale.businessDate >= startDate) &&
            (endDate == null || sale.businessDate <= endDate)
    }
    var cash = BigDecimal.ZERO
    var qris = BigDecimal.ZERO
    var transfer = BigDecimal.ZERO

    active.forEach { sale ->
        sale.payments.forEach { pay ->
            when (pay.paymentMethod) {
                PaymentMethod.CASH -> cash += pay.amount
                PaymentMethod.QRIS -> qris += pay.amount
                PaymentMethod.TRANSFER -> transfer += pay.amount
            }
        }
    }

    return listOf(
        PaymentMixItem(PaymentMethod.CASH, "Uang Cash", cash, PosInk),
        PaymentMixItem(PaymentMethod.QRIS, "Qris", qris, PosAccent),
        PaymentMixItem(PaymentMethod.TRANSFER, "Transfer", transfer, PosPositive),
    )
}

@Composable
fun SalesByPeriodChart(
    buckets: List<SalesTimeBucket>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val defaultIndex = remember(buckets) {
        val peakIdx = buckets.indices.maxByOrNull { buckets[it].total } ?: 0
        if (buckets.getOrNull(peakIdx)?.total ?: BigDecimal.ZERO > BigDecimal.ZERO) peakIdx else 0
    }
    var selectedIndex by remember(buckets) { mutableIntStateOf(defaultIndex) }
    val safeIndex = selectedIndex.coerceIn(0, (buckets.lastIndex).coerceAtLeast(0))
    val active = buckets.getOrNull(safeIndex)
    val maxVal = remember(buckets) {
        buckets.maxOfOrNull { it.total.toFloat() }?.coerceAtLeast(1f) ?: 1f
    }
    val hasAnySales = remember(buckets) {
        buckets.any { it.total > BigDecimal.ZERO }
    }

    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "sales_period_bars",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Jualan per Waktu",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink,
                )
                Text(
                    text = if (hasAnySales) "Ketuk batang untuk lihat jualan" else "Belum ada jualan hari ini",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
            }
            if (active != null && hasAnySales) {
                Surface(
                    color = colors.accentSoft,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "${active.label} (${active.rangeLabel})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentDark,
                        )
                        Text(
                            text = "${Formatters.formatRupiah(active.total)} • ${active.txCount} nota",
                            style = MoneySmallStyle,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (buckets.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .pointerInput(buckets) {
                        detectTapGestures { offset ->
                            val colW = size.width.toFloat() / buckets.size.coerceAtLeast(1)
                            selectedIndex = (offset.x / colW).toInt().coerceIn(0, buckets.lastIndex)
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val strokePx = snapStrokePx(0.5.dp.toPx())
                val baselineY = snapPx(h - strokePx * 0.5f)
                val midY = snapPx(baselineY * 0.5f)

                drawLine(
                    color = colors.border,
                    start = Offset(0f, baselineY),
                    end = Offset(w, baselineY),
                    strokeWidth = strokePx,
                )
                drawLine(
                    color = colors.border.copy(alpha = 0.65f),
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = strokePx,
                )

                val slotW = w / buckets.size
                val barW = snapPx((slotW * 0.46f).coerceIn(22.dp.toPx(), 44.dp.toPx()))
                val cornerPx = snapPx(6.dp.toPx())
                val corner = CornerRadius(cornerPx, cornerPx)

                buckets.forEachIndexed { idx, bucket ->
                    val ratio = (bucket.total.toFloat() / maxVal).coerceIn(0f, 1f)
                    val barH = snapPx(
                        if (bucket.total > BigDecimal.ZERO) {
                            (ratio * (baselineY - 8.dp.toPx()) * animProgress).coerceAtLeast(6.dp.toPx())
                        } else {
                            3.dp.toPx()
                        },
                    )
                    val x = snapPx(idx * slotW + (slotW - barW) / 2f)
                    val y = snapPx(baselineY - barH)
                    val color = when {
                        bucket.total <= BigDecimal.ZERO -> colors.subtleBg
                        idx == safeIndex -> colors.accent
                        else -> colors.positive
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = corner,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                buckets.forEachIndexed { idx, bucket ->
                    val isSelected = idx == safeIndex && hasAnySales
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { selectedIndex = idx }
                            .padding(top = 6.dp, bottom = 2.dp),
                    ) {
                        Text(
                            text = bucket.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.accent else colors.inkSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = bucket.rangeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = colors.muted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentMixBar(
    items: List<PaymentMixItem>,
    modifier: Modifier = Modifier,
    title: String = "Pembagian Cara Bayar",
) {
    val colors = MaterialTheme.warungColors
    val total = remember(items) {
        items.fold(BigDecimal.ZERO) { acc, item -> acc + item.amount }
    }
    val totalFloat = remember(total) { total.toFloat().coerceAtLeast(1f) }
    val activeItems = remember(items) { items.filter { it.amount > BigDecimal.ZERO } }

    fun colorForMethod(method: PaymentMethod): Color = when (method) {
        PaymentMethod.CASH -> colors.ink
        PaymentMethod.QRIS -> colors.accent
        PaymentMethod.TRANSFER -> colors.positive
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
            )
            Text(
                text = Formatters.formatRupiah(total),
                style = MoneySmallStyle,
                color = colors.inkSecondary,
            )
        }
        Spacer(Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        ) {
            val w = size.width
            val h = snapPx(size.height)
            drawRect(color = colors.subtleBg, size = size)
            if (total > BigDecimal.ZERO) {
                val gapPx = snapStrokePx(2.dp.toPx())
                var cursorX = 0f
                activeItems.forEachIndexed { idx, item ->
                    val rawEnd = cursorX + (item.amount.toFloat() / totalFloat) * w
                    val snappedStart = snapPx(cursorX + if (idx > 0) gapPx else 0f)
                    val snappedEnd = if (idx == activeItems.lastIndex) w else snapPx(rawEnd)
                    val segW = (snappedEnd - snappedStart).coerceAtLeast(1f)
                    drawRect(
                        color = colorForMethod(item.method),
                        topLeft = Offset(snappedStart, 0f),
                        size = Size(segW, h),
                    )
                    cursorX = rawEnd
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items.forEach { item ->
                val pct = if (total > BigDecimal.ZERO) {
                    ((item.amount.toFloat() / totalFloat) * 100f).toInt()
                } else 0
                val swatchColor = colorForMethod(item.method)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(swatchColor),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${item.label} $pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = Formatters.formatRupiah(item.amount),
                        style = MoneySmallStyle,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun MarginBreakdownBar(
    netSales: BigDecimal,
    cogsTotal: BigDecimal,
    operatingExpenses: BigDecimal,
    operatingProfit: BigDecimal,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val salesFloat = remember(netSales) { netSales.toFloat().coerceAtLeast(1f) }
    val cogsRatio = remember(cogsTotal, salesFloat) { (cogsTotal.toFloat() / salesFloat).coerceIn(0f, 1f) }
    val opexRatio = remember(operatingExpenses, salesFloat, cogsRatio) {
        (operatingExpenses.toFloat() / salesFloat).coerceIn(0f, 1f - cogsRatio)
    }
    val marginRatio = remember(cogsRatio, opexRatio) { (1f - cogsRatio - opexRatio).coerceAtLeast(0f) }

    val animCogs by animateFloatAsState(cogsRatio, tween(320, easing = FastOutSlowInEasing), label = "cogs_bar")
    val animOpex by animateFloatAsState(opexRatio, tween(320, easing = FastOutSlowInEasing), label = "opex_bar")
    val animMargin by animateFloatAsState(marginRatio, tween(320, easing = FastOutSlowInEasing), label = "margin_bar")

    val netMarginPct = remember(netSales, operatingProfit, salesFloat) {
        if (netSales > BigDecimal.ZERO) ((operatingProfit.toFloat() / salesFloat) * 100f).toInt() else 0
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Modal, Pengeluaran & Untung",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
            )
            StatusBadge(
                text = "Untung $netMarginPct%",
                tone = if (operatingProfit >= BigDecimal.ZERO) BadgeTone.SUCCESS else BadgeTone.ERROR,
            )
        }

        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        ) {
            val w = size.width
            val h = snapPx(size.height)
            drawRect(color = colors.subtleBg, size = size)
            if (netSales > BigDecimal.ZERO) {
                val cogsEnd = snapPx(w * animCogs)
                val opexEnd = snapPx(w * (animCogs + animOpex))
                val marginEnd = snapPx(w * (animCogs + animOpex + animMargin)).coerceAtMost(w)
                if (cogsEnd > 0f) {
                    drawRect(color = colors.accent, topLeft = Offset.Zero, size = Size(cogsEnd, h))
                }
                if (opexEnd > cogsEnd) {
                    drawRect(color = colors.ink, topLeft = Offset(cogsEnd, 0f), size = Size(opexEnd - cogsEnd, h))
                }
                if (marginEnd > opexEnd) {
                    drawRect(color = colors.positive, topLeft = Offset(opexEnd, 0f), size = Size(marginEnd - opexEnd, h))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            LegendSwatch("Modal Masak ${(cogsRatio * 100).toInt()}%", colors.accent)
            LegendSwatch("Pengeluaran ${(opexRatio * 100).toInt()}%", colors.ink)
            LegendSwatch("Untung ${(marginRatio * 100).toInt()}%", colors.positive)
        }
    }
}

@Composable
private fun LegendSwatch(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.warungColors.inkSecondary,
        )
    }
}

@Composable
fun StockLevelBar(
    currentStock: BigDecimal,
    minimumStock: BigDecimal,
    isLow: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val minVal = minimumStock.toFloat().coerceAtLeast(1f)
    val capacity = minVal * 2.5f
    val fillRatio = (currentStock.toFloat() / capacity).coerceIn(0.04f, 1f)
    val animFill by animateFloatAsState(
        targetValue = fillRatio,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "stock_level",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp)),
    ) {
        val w = size.width
        val h = snapPx(size.height)
        val fillW = snapPx(w * animFill).coerceAtLeast(if (animFill > 0f) 1f else 0f)
        val radius = h / 2f
        drawRect(color = colors.subtleBg, size = Size(w, h))
        drawRoundRect(
            color = if (isLow) colors.warning else colors.positive,
            size = Size(fillW, h),
            cornerRadius = CornerRadius(radius, radius),
        )
    }
}
