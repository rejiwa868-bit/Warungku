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
import com.example.ui.theme.PosBorder
import com.example.ui.theme.PosInk
import com.example.ui.theme.PosInkSecondary
import com.example.ui.theme.PosMuted
import com.example.ui.theme.PosPositive
import com.example.ui.theme.PosSubtleBg
import com.example.ui.theme.PosWarning
import java.math.BigDecimal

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
    val defaultIndex = remember(buckets) {
        val peakIdx = buckets.indices.maxByOrNull { buckets[it].total } ?: 0
        if (buckets.getOrNull(peakIdx)?.total ?: BigDecimal.ZERO > BigDecimal.ZERO) peakIdx else 0
    }
    var selectedIndex by remember(buckets) { mutableIntStateOf(defaultIndex) }
    val safeIndex = selectedIndex.coerceIn(0, (buckets.lastIndex).coerceAtLeast(0))
    val active = buckets.getOrNull(safeIndex)
    val maxVal = buckets.maxOfOrNull { it.total.toFloat() }?.coerceAtLeast(1f) ?: 1f
    val hasAnySales = buckets.any { it.total > BigDecimal.ZERO }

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
                    text = "Penjualan per Sesi",
                    style = MaterialTheme.typography.titleLarge,
                    color = PosInk,
                )
                Text(
                    text = if (hasAnySales) "Ketuk batang untuk melihat detail jam" else "Belum ada transaksi selesai hari ini",
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
                )
            }
            if (active != null && hasAnySales) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${active.label} (${active.rangeLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = PosMuted,
                    )
                    Text(
                        text = "${Formatters.formatRupiah(active.total)} • ${active.txCount} nota",
                        style = MoneySmallStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = PosInk,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (buckets.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .pointerInput(buckets) {
                        detectTapGestures { offset ->
                            val colW = size.width.toFloat() / buckets.size.coerceAtLeast(1)
                            selectedIndex = (offset.x / colW).toInt().coerceIn(0, buckets.lastIndex)
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val baselineY = h - 1.dp.toPx()

                // Single clean baseline
                drawLine(
                    color = PosBorder,
                    start = Offset(0f, baselineY),
                    end = Offset(w, baselineY),
                    strokeWidth = 1.dp.toPx(),
                )
                // Single subtle midpoint guide
                drawLine(
                    color = PosBorder.copy(alpha = 0.65f),
                    start = Offset(0f, baselineY * 0.5f),
                    end = Offset(w, baselineY * 0.5f),
                    strokeWidth = 1.dp.toPx(),
                )

                val slotW = w / buckets.size
                val barW = (slotW * 0.48f).coerceIn(24.dp.toPx(), 48.dp.toPx())
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                buckets.forEachIndexed { idx, bucket ->
                    val ratio = (bucket.total.toFloat() / maxVal).coerceIn(0f, 1f)
                    val barH = if (bucket.total > BigDecimal.ZERO) {
                        (ratio * (baselineY - 8.dp.toPx()) * animProgress).coerceAtLeast(6.dp.toPx())
                    } else {
                        3.dp.toPx()
                    }
                    val x = idx * slotW + (slotW - barW) / 2f
                    val y = baselineY - barH
                    val color = when {
                        bucket.total <= BigDecimal.ZERO -> PosSubtleBg
                        idx == safeIndex -> PosAccent
                        else -> PosInk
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
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) PosInk else PosInkSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                        Text(
                            text = bucket.rangeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = PosMuted,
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
    title: String = "Komposisi Metode Bayar",
) {
    val total = items.fold(BigDecimal.ZERO) { acc, item -> acc + item.amount }
    val totalFloat = total.toFloat().coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PosInk,
            )
            Text(
                text = Formatters.formatRupiah(total),
                style = MoneySmallStyle,
                color = PosInkSecondary,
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
            val h = size.height
            drawRect(color = PosSubtleBg, size = size)
            if (total > BigDecimal.ZERO) {
                var startX = 0f
                items.filter { it.amount > BigDecimal.ZERO }.forEachIndexed { idx, item ->
                    val segW = (item.amount.toFloat() / totalFloat) * w
                    if (segW > 0f) {
                        val gap = if (idx > 0) 2.dp.toPx() else 0f
                        drawRect(
                            color = item.color,
                            topLeft = Offset(startX + gap, 0f),
                            size = Size((segW - gap).coerceAtLeast(1f), h),
                        )
                        startX += segW
                    }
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(item.color),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${item.label} $pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = PosInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = Formatters.formatRupiah(item.amount),
                        style = MoneySmallStyle,
                        color = PosInk,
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
    val salesFloat = netSales.toFloat().coerceAtLeast(1f)
    val cogsRatio = (cogsTotal.toFloat() / salesFloat).coerceIn(0f, 1f)
    val opexRatio = (operatingExpenses.toFloat() / salesFloat).coerceIn(0f, 1f - cogsRatio)
    val marginRatio = (1f - cogsRatio - opexRatio).coerceAtLeast(0f)

    val animCogs by animateFloatAsState(cogsRatio, tween(420, easing = FastOutSlowInEasing), label = "cogs_bar")
    val animOpex by animateFloatAsState(opexRatio, tween(420, easing = FastOutSlowInEasing), label = "opex_bar")
    val animMargin by animateFloatAsState(marginRatio, tween(420, easing = FastOutSlowInEasing), label = "margin_bar")

    val netMarginPct = if (netSales > BigDecimal.ZERO) {
        ((operatingProfit.toFloat() / salesFloat) * 100f).toInt()
    } else 0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Struktur Modal, Biaya & Laba",
                style = MaterialTheme.typography.titleMedium,
                color = PosInk,
            )
            StatusBadge(
                text = "Margin $netMarginPct%",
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
            val h = size.height
            drawRect(color = PosSubtleBg, size = size)
            if (netSales > BigDecimal.ZERO) {
                val cogsW = w * animCogs
                val opexW = w * animOpex
                val marginW = w * animMargin
                if (cogsW > 0f) {
                    drawRect(color = PosAccent, topLeft = Offset.Zero, size = Size(cogsW, h))
                }
                if (opexW > 0f) {
                    drawRect(color = PosInk, topLeft = Offset(cogsW, 0f), size = Size(opexW, h))
                }
                if (marginW > 0f) {
                    drawRect(color = PosPositive, topLeft = Offset(cogsW + opexW, 0f), size = Size(marginW, h))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            LegendSwatch("Modal ${(cogsRatio * 100).toInt()}%", PosAccent)
            LegendSwatch("Biaya ${(opexRatio * 100).toInt()}%", PosInk)
            LegendSwatch("Laba ${(marginRatio * 100).toInt()}%", PosPositive)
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
            color = PosInkSecondary,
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
        val h = size.height
        drawRect(color = PosSubtleBg, size = size)
        drawRoundRect(
            color = if (isLow) PosWarning else PosPositive,
            size = Size(w * animFill, h),
            cornerRadius = CornerRadius(h / 2f, h / 2f),
        )
    }
}
