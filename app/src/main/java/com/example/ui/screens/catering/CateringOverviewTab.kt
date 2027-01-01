package com.example.ui.screens.catering

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CateringEngine
import com.example.core.Formatters
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderStatus
import com.example.ui.state.CateringSlice
import com.example.ui.state.ReportPeriod
import com.example.ui.swiftui.BentoGridRow
import com.example.ui.swiftui.BentoStatTile
import com.example.ui.swiftui.BentoTone
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftListRow
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftSegmentedPicker
import com.example.ui.theme.warungColors
import java.math.BigDecimal

@Composable
fun CateringOverviewTab(
    catering: CateringSlice,
    onOpenOrder: (CateringOrder) -> Unit,
    onNewOrder: () -> Unit,
    onGoToMaster: () -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val today = remember { Formatters.todayJakartaDate() }
    val weekEnd = remember { Formatters.daysAgoJakartaDate(-6) }
    val monthStart = remember { Formatters.startOfMonthJakartaDate() }
    var calendarMode by rememberSaveable { mutableIntStateOf(1) } // 0=Hari, 1=Minggu, 2=Bulan

    val paymentsByOrder = remember(catering.payments) {
        catering.payments.groupBy { it.cateringOrderId }
    }

    val summary = remember(catering.orders, paymentsByOrder, today) {
        var activeOrders = 0
        var upcomingPortions = 0
        var totalReceivable = BigDecimal.ZERO
        var overdueCount = 0
        for (o in catering.orders) {
            if (o.orderStatus.isActiveOrder) {
                activeOrders++
                if (o.eventDate >= today) upcomingPortions += o.totalPortions
            }
            if (o.orderStatus != CateringOrderStatus.CANCELLED) {
                val pSum = CateringEngine.calculatePaymentSummary(
                    o.grandTotal, paymentsByOrder[o.id].orEmpty(), o.eventDate, today, o.orderStatus,
                )
                totalReceivable += pSum.remaining
                if (pSum.status.apiValue == "overdue") overdueCount++
            }
        }
        Triple(activeOrders, upcomingPortions, totalReceivable to overdueCount)
    }

    val monthReport = catering.combinedReports[ReportPeriod.MONTH]
    val calendarOrders = remember(catering.orders, calendarMode, today, weekEnd, monthStart) {
        catering.orders
            .filter { it.orderStatus != CateringOrderStatus.CANCELLED }
            .filter { o ->
                when (calendarMode) {
                    0 -> o.eventDate == today
                    1 -> o.eventDate in today..weekEnd
                    else -> o.eventDate >= monthStart
                }
            }
            .sortedWith(compareBy({ it.eventDate }, { it.eventTime }))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("catering_overview_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BentoGridRow(
                spacing = 10.dp,
                leftWeight = 1f,
                rightWeight = 1.25f,
                left = { mod ->
                    BentoStatTile(
                        title = "Pesanan Aktif",
                        value = "${summary.first}",
                        subtitle = "${summary.second} porsi mendatang",
                        icon = Icons.Outlined.ReceiptLong,
                        tone = BentoTone.ACCENT,
                        valueColor = colors.accentDark,
                        modifier = mod,
                    )
                },
                right = { mod ->
                    val hasReceivable = summary.third.first > BigDecimal.ZERO
                    BentoStatTile(
                        title = "Piutang Catering",
                        value = Formatters.formatRupiah(summary.third.first),
                        subtitle = if (summary.third.second > 0) "${summary.third.second} jatuh tempo" else "Semua aman",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        tone = if (hasReceivable) BentoTone.WARNING else BentoTone.POSITIVE,
                        valueColor = if (hasReceivable) colors.warningDark else colors.positiveDark,
                        modifier = mod,
                    )
                },
            )
        }

        item {
            BentoGridRow(
                spacing = 10.dp,
                leftWeight = 1.15f,
                rightWeight = 1f,
                left = { mod ->
                    BentoStatTile(
                        title = "Omzet Bulan Ini",
                        value = Formatters.formatRupiah(monthReport?.cateringRecognizedRevenue ?: BigDecimal.ZERO),
                        subtitle = "Order selesai",
                        icon = Icons.Outlined.TrendingUp,
                        tone = BentoTone.POSITIVE,
                        modifier = mod,
                    )
                },
                right = { mod ->
                    BentoStatTile(
                        title = "DP Diterima",
                        value = Formatters.formatRupiah(monthReport?.cateringDpReceived ?: BigDecimal.ZERO),
                        subtitle = "Kas masuk bulan ini",
                        icon = Icons.Outlined.Payments,
                        tone = BentoTone.INFO,
                        valueColor = colors.info,
                        modifier = mod,
                    )
                },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SwiftButton(
                    label = "Order Baru",
                    icon = Icons.Outlined.Add,
                    onClick = onNewOrder,
                    modifier = Modifier.weight(1f).testTag("catering_new_order_button"),
                )
                SwiftButton(
                    label = "Master (${catering.customers.count { it.isActive }} Pelanggan)",
                    icon = Icons.Outlined.PeopleOutline,
                    style = SwiftButtonStyle.TINTED,
                    onClick = onGoToMaster,
                    modifier = Modifier.weight(1f).testTag("catering_go_master_button"),
                )
            }
        }

        item {
            SwiftSection(
                header = "Kalender Acara Catering",
                contentPadding = PaddingValues(12.dp),
            ) {
                SwiftSegmentedPicker(
                    options = listOf("Hari Ini", "7 Hari", "Bulan Ini"),
                    selectedIndex = calendarMode,
                    onSelect = { calendarMode = it },
                    optionTag = { idx -> "catering_cal_$idx" },
                )
                Spacer(Modifier.height(8.dp))
                if (calendarOrders.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Belum ada jadwal acara pada periode ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                        )
                    }
                } else {
                    calendarOrders.forEachIndexed { idx, order ->
                        if (idx > 0) SwiftDivider(leadingInset = 4.dp)
                        val (bg, fg) = orderStatusColors(order.orderStatus)
                        val pSum = CateringEngine.calculatePaymentSummary(
                            order.grandTotal, paymentsByOrder[order.id].orEmpty(), order.eventDate, today, order.orderStatus,
                        )
                        SwiftListRow(
                            onClick = { onOpenOrder(order) },
                            showDisclosure = true,
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                            trailing = {
                                CateringBadge(order.orderStatus.label, bg, fg)
                            },
                        ) {
                            Text(
                                text = "${Formatters.formatDisplayDate(order.eventDate)} • ${order.eventTime}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accent,
                            )
                            Text(
                                text = order.eventName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${order.customerNameSnapshot} • ${order.totalPortions} porsi • Sisa ${Formatters.formatRupiah(pSum.remaining)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (catering.orders.isEmpty()) {
            item {
                SwiftSection(
                    header = "Mulai Gunakan Catering",
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = colors.accent,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Data catering masih bersih tanpa transaksi simulasi.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                            )
                            Text(
                                text = "Tambahkan pelanggan dan paket di tab Master, lalu buat pesanan acara pertama Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CateringKpiCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.warungColors.ink,
) {
    val colors = MaterialTheme.warungColors
    SwiftSection(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
