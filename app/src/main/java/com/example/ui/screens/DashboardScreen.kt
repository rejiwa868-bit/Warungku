package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.ShoppingBag
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.TriangleAlert
import com.example.ui.icons.WarungBrandIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.domain.AccountType
import com.example.ui.LocalWarungNavigator
import com.example.ui.WarungDestination
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.BadgeTone
import com.example.ui.components.ErrorStateView
import com.example.ui.components.HeroBannerCard
import com.example.ui.components.KpiTileCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PaymentMixBar
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosSectionHeader
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.SalesByPeriodChart
import com.example.ui.components.StatusBadge
import com.example.ui.components.StockLevelBar
import com.example.ui.components.WarungCard
import com.example.ui.components.WarungLogoBadge
import com.example.ui.components.computePaymentMix
import com.example.ui.components.computeSalesByPeriod
import com.example.ui.components.toneForProfit
import com.example.ui.state.ReportPeriod
import com.example.ui.state.WarungAction
import com.example.ui.state.rememberWarungSlice
import com.example.ui.state.rememberWarungStore
import com.example.ui.swiftui.BentoActionTile
import com.example.ui.swiftui.BentoCard
import com.example.ui.swiftui.BentoEqualRow
import com.example.ui.swiftui.BentoGridRow
import com.example.ui.swiftui.BentoStatTile
import com.example.ui.swiftui.BentoTone
import com.example.ui.swiftui.HStack
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.core.CateringEngine
import com.example.domain.CateringOrderStatus
import com.example.ui.theme.warungStrokes
import java.math.BigDecimal

@Composable
fun DashboardScreen() {
    val store = rememberWarungStore()
    val navigateTo = LocalWarungNavigator.current
    val colors = MaterialTheme.warungColors

    val session = rememberWarungSlice { it.session }
    val catalog = rememberWarungSlice { it.catalog }
    val ops = rememberWarungSlice { it.operations }
    val reports = rememberWarungSlice { it.reports }
    val catering = rememberWarungSlice { it.catering }
    val isDataLoading = rememberWarungSlice { it.feedback.isDataLoading }
    val dataError = rememberWarungSlice { it.feedback.dataError }

    if (isDataLoading && reports.todayReport == null && ops.accountBalances.isEmpty()) {
        LoadingStateView("Membuka catatan warung...")
        return
    }
    if (dataError != null && reports.todayReport == null) {
        ErrorStateView(dataError, onRetry = { store.send(WarungAction.System.RefreshAll) })
        return
    }

    val today = remember { Formatters.todayJakartaDate() }
    val report = reports.todayReport
    val cashBalance = remember(ops.accountBalances) {
        ops.accountBalances
            .filter { it.accountType == AccountType.CASH }
            .fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    }
    val bankBalance = remember(ops.accountBalances) {
        ops.accountBalances
            .filter { it.accountType == AccountType.BANK }
            .fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    }
    val qrisBalance = remember(ops.accountBalances) {
        ops.accountBalances
            .filter { it.accountType == AccountType.QRIS_CLEARING }
            .fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    }
    val totalLiquidity = remember(cashBalance, bankBalance, qrisBalance) {
        cashBalance + bankBalance + qrisBalance
    }
    val lowStockItems = remember(catalog.ingredients) {
        catalog.ingredients.filter { it.isLowStock }
    }
    val displayedLowStock = remember(lowStockItems) { lowStockItems.take(5) }
    val todayLabel = remember(today) { Formatters.formatDisplayDate(today) }

    val netSales = report?.netSales ?: BigDecimal.ZERO
    val cogsTotal = report?.cogsTotal ?: BigDecimal.ZERO
    val opExpenses = report?.operatingExpenses ?: BigDecimal.ZERO
    val operatingProfit = report?.operatingProfit ?: BigDecimal.ZERO
    val txCount = report?.txCount ?: 0

    val todayBuckets = remember(ops.sales, today) {
        computeSalesByPeriod(ops.sales, businessDateFilter = today)
    }
    val todayPaymentMix = remember(ops.sales, today) {
        computePaymentMix(ops.sales, startDate = today, endDate = today)
    }

    val layout = MaterialTheme.warungLayout
    LazyColumn(
        contentPadding = PaddingValues(top = layout.itemSpacing, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(layout.sectionSpacing),
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        item(key = "dash_hero", contentType = "hero") {
            HeroBannerCard(
                modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                contentPadding = PaddingValues(layout.cardPadding),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        WarungLogoBadge(
                            size = 42.dp,
                            modifier = Modifier.testTag("dash_hero_logo"),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.businessSettings?.businessName ?: "Warung Tiga Siti",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Makanan Khas Banjarmasin • $todayLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (session.isPreviewMode) {
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(
                            text = "Offline",
                            tone = BadgeTone.EXECUTIVE,
                            modifier = Modifier.testTag("preview_mode_badge"),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Penjualan Hari Ini",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                )
                Spacer(Modifier.height(2.dp))
                AnimatedRupiahText(
                    amount = netSales,
                    color = colors.ink,
                    hero = true,
                    modifier = Modifier.testTag("kpi_omzet"),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (txCount > 0) {
                        "$txCount nota selesai • ${report?.cogsSourceLabel?.ifBlank { "Perkiraan modal masak" } ?: "Catatan hari ini"}"
                    } else {
                        "Belum ada yang beli hari ini"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )

                Spacer(Modifier.height(14.dp))
                HStack(
                    spacing = 10.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SwiftButton(
                        label = "Buka Kasir",
                        icon = Lucide.ShoppingBag,
                        style = SwiftButtonStyle.PRIMARY,
                        onClick = { navigateTo(WarungDestination.POS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_goto_pos"),
                    )
                    SwiftButton(
                        label = "Hitung Laci",
                        style = SwiftButtonStyle.TINTED,
                        onClick = { navigateTo(WarungDestination.FINANCE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_goto_closing"),
                    )
                }

                Spacer(Modifier.height(14.dp))
                PosHairlineDivider()
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    SummaryStatColumn(
                        label = if (report?.cogsIsEstimated == true) "Perkiraan Untung" else "Untung Bersih",
                        amount = operatingProfit,
                        amountColor = toneForProfit(operatingProfit),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_profit"),
                    )
                    VerticalDivider(
                        thickness = MaterialTheme.warungStrokes.hairline,
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    SummaryStatColumn(
                        label = "Pengeluaran",
                        amount = opExpenses,
                        amountColor = if (opExpenses > BigDecimal.ZERO) colors.negative else colors.ink,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_expense"),
                    )
                    VerticalDivider(
                        thickness = MaterialTheme.warungStrokes.hairline,
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    SummaryStatColumn(
                        label = "Modal Masak",
                        amount = cogsTotal,
                        amountColor = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "dash_bento_actions", contentType = "bento_actions") {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layout.screenHorizontalPadding),
            ) {
                if (maxWidth < 480.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BentoEqualRow(spacing = 8.dp) {
                            BentoActionTile(
                                label = "Kasir",
                                subtitle = "Catat jual",
                                icon = Lucide.ShoppingBag,
                                tone = BentoTone.ACCENT,
                                onClick = { navigateTo(WarungDestination.POS) },
                                modifier = Modifier.weight(1f).testTag("dash_bento_pos"),
                            )
                            BentoActionTile(
                                label = "Catering",
                                subtitle = "12 paket",
                                icon = Lucide.Store,
                                tone = BentoTone.INFO,
                                onClick = { navigateTo(WarungDestination.CATERING) },
                                modifier = Modifier.weight(1f).testTag("dash_bento_catering"),
                            )
                        }
                        BentoEqualRow(spacing = 8.dp) {
                            BentoActionTile(
                                label = "Bahan",
                                subtitle = if (lowStockItems.isNotEmpty()) "${lowStockItems.size} menipis" else "Stok aman",
                                icon = Lucide.TriangleAlert,
                                tone = if (lowStockItems.isNotEmpty()) BentoTone.WARNING else BentoTone.POSITIVE,
                                onClick = { navigateTo(WarungDestination.INVENTORY) },
                                modifier = Modifier.weight(1f).testTag("dash_bento_inventory"),
                            )
                            BentoActionTile(
                                label = "Uang",
                                subtitle = "Kas & bon",
                                icon = WarungBrandIcons.Tunai,
                                tone = BentoTone.NEUTRAL,
                                onClick = { navigateTo(WarungDestination.FINANCE) },
                                modifier = Modifier.weight(1f).testTag("dash_bento_finance"),
                            )
                        }
                    }
                } else {
                    BentoEqualRow(spacing = 8.dp) {
                        BentoActionTile(
                            label = "Kasir",
                            subtitle = "Catat jual",
                            icon = Lucide.ShoppingBag,
                            tone = BentoTone.ACCENT,
                            onClick = { navigateTo(WarungDestination.POS) },
                            modifier = Modifier.weight(1f).testTag("dash_bento_pos"),
                        )
                        BentoActionTile(
                            label = "Catering",
                            subtitle = "12 paket",
                            icon = Lucide.Store,
                            tone = BentoTone.INFO,
                            onClick = { navigateTo(WarungDestination.CATERING) },
                            modifier = Modifier.weight(1f).testTag("dash_bento_catering"),
                        )
                        BentoActionTile(
                            label = "Bahan",
                            subtitle = if (lowStockItems.isNotEmpty()) "${lowStockItems.size} menipis" else "Stok aman",
                            icon = Lucide.TriangleAlert,
                            tone = if (lowStockItems.isNotEmpty()) BentoTone.WARNING else BentoTone.POSITIVE,
                            onClick = { navigateTo(WarungDestination.INVENTORY) },
                            modifier = Modifier.weight(1f).testTag("dash_bento_inventory"),
                        )
                        BentoActionTile(
                            label = "Uang",
                            subtitle = "Kas & bon",
                            icon = WarungBrandIcons.Tunai,
                            tone = BentoTone.NEUTRAL,
                            onClick = { navigateTo(WarungDestination.FINANCE) },
                            modifier = Modifier.weight(1f).testTag("dash_bento_finance"),
                        )
                    }
                }
            }
        }

        item(key = "dash_catering_summary", contentType = "catering_summary") {
            val cateringSummary = remember(catering.orders, catering.payments, today) {
                val active = catering.orders.filter { it.orderStatus.isActiveOrder }
                val payByOrder = catering.payments.groupBy { it.cateringOrderId }
                var receivable = BigDecimal.ZERO
                for (o in catering.orders) {
                    if (o.orderStatus != CateringOrderStatus.CANCELLED) {
                        receivable += CateringEngine.calculatePaymentSummary(
                            o.grandTotal, payByOrder[o.id].orEmpty(), o.eventDate, today, o.orderStatus,
                        ).remaining
                    }
                }
                val nearest = active.filter { it.eventDate >= today }.minByOrNull { it.eventDate }
                Triple(active.size, receivable, nearest)
            }
            Column(
                modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ringkasan Catering",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                        )
                        Text(
                            text = if (cateringSummary.third != null) {
                                "Terdekat: ${cateringSummary.third!!.eventName} (${Formatters.formatDisplayDate(cateringSummary.third!!.eventDate)})"
                            } else {
                                "Belum ada acara mendatang"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    SwiftButton(
                        label = "Buka Catering",
                        style = SwiftButtonStyle.TINTED,
                        onClick = { navigateTo(WarungDestination.CATERING) },
                        modifier = Modifier.testTag("dash_goto_catering"),
                    )
                }
                BentoGridRow(
                    spacing = 10.dp,
                    leftWeight = 1f,
                    rightWeight = 1.25f,
                    left = { mod ->
                        BentoStatTile(
                            title = "Order Aktif",
                            value = "${cateringSummary.first}",
                            subtitle = "Pesanan berjalan",
                            icon = Lucide.ReceiptText,
                            tone = BentoTone.ACCENT,
                            valueColor = colors.accentDark,
                            onClick = { navigateTo(WarungDestination.CATERING) },
                            modifier = mod,
                        )
                    },
                    right = { mod ->
                        val hasReceivable = cateringSummary.second > BigDecimal.ZERO
                        BentoStatTile(
                            title = "Piutang Catering",
                            value = Formatters.formatRupiah(cateringSummary.second),
                            subtitle = if (hasReceivable) "Perlu penagihan" else "Semua lunas",
                            icon = Lucide.Landmark,
                            tone = if (hasReceivable) BentoTone.WARNING else BentoTone.POSITIVE,
                            valueColor = if (hasReceivable) colors.warningDark else colors.positiveDark,
                            onClick = { navigateTo(WarungDestination.CATERING) },
                            modifier = mod,
                        )
                    },
                )
            }
        }

        item(key = "dash_warung_vs_catering", contentType = "revenue_compare") {
            val monthCombo = catering.combinedReports[ReportPeriod.MONTH]
            val warungMonthRev = monthCombo?.warungNetSales ?: netSales
            val cateringMonthRev = monthCombo?.cateringRecognizedRevenue ?: BigDecimal.ZERO
            val totalMonthRev = (warungMonthRev + cateringMonthRev).coerceAtLeast(BigDecimal.ZERO)
            val warungPct = if (totalMonthRev > BigDecimal.ZERO) {
                (warungMonthRev.toFloat() / totalMonthRev.toFloat()).coerceIn(0f, 1f)
            } else 0.5f
            val cateringPct = if (totalMonthRev > BigDecimal.ZERO) (1f - warungPct) else 0.5f
            val warungPctInt = if (totalMonthRev > BigDecimal.ZERO) (warungPct * 100f).toInt() else 0
            val cateringPctInt = if (totalMonthRev > BigDecimal.ZERO) (100 - warungPctInt) else 0

            BentoCard(
                modifier = Modifier
                    .padding(horizontal = layout.screenHorizontalPadding)
                    .testTag("dash_revenue_compare_card"),
                tone = BentoTone.NEUTRAL,
                contentPadding = PaddingValues(layout.cardPadding),
            ) {
                Text(
                    text = "Perbandingan Pendapatan Bulan Ini",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                )
                Text(
                    text = "Kontribusi Warung Makan vs Catering",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.subtleBg),
                ) {
                    if (totalMonthRev > BigDecimal.ZERO) {
                        if (warungPct > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(warungPct.coerceAtLeast(0.02f))
                                    .height(10.dp)
                                    .background(colors.accent),
                            )
                        }
                        if (cateringPct > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(cateringPct.coerceAtLeast(0.02f))
                                    .height(10.dp)
                                    .background(colors.info),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(8.dp).clip(RoundedCornerShape(3.dp)).background(colors.accent))
                            Text("Warung ($warungPctInt%)", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                        }
                        Text(
                            Formatters.formatRupiah(warungMonthRev),
                            style = MoneySmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(8.dp).clip(RoundedCornerShape(3.dp)).background(colors.info))
                            Text("Catering ($cateringPctInt%)", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                        }
                        Text(
                            Formatters.formatRupiah(cateringMonthRev),
                            style = MoneySmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = colors.info,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (reports.periodReports.isNotEmpty()) {
            item(key = "dash_period_summary", contentType = "period_summary") {
                WarungCard(
                    modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                    contentPadding = PaddingValues(layout.cardPadding),
                ) {
                    PosSectionHeader(
                        title = "Ringkasan Periode",
                        subtitle = "Ketuk untuk buka catatan lengkap",
                    )
                    Spacer(Modifier.height(10.dp))
                    val periods = remember { ReportPeriod.entries }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (rowIndex in 0..1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for (colIndex in 0..1) {
                                    val p = periods[rowIndex * 2 + colIndex]
                                    val pRep = reports.periodReports[p]
                                    Surface(
                                        onClick = {
                                            store.send(WarungAction.Reports.SelectPeriod(p))
                                            navigateTo(WarungDestination.REPORTS)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (p == ReportPeriod.TODAY) colors.accentSoft.copy(alpha = 0.65f) else colors.subtleBg,
                                        border = BorderStroke(
                                            MaterialTheme.warungStrokes.border,
                                            if (p == ReportPeriod.TODAY) colors.accent.copy(alpha = 0.65f) else colors.borderStrong,
                                        ),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 62.dp)
                                            .testTag("dash_period_${p.name.lowercase()}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = p.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (p == ReportPeriod.TODAY) colors.accentDark else colors.inkSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Lucide.ChevronRight,
                                                    contentDescription = null,
                                                    tint = if (p == ReportPeriod.TODAY) colors.accent else colors.muted,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = Formatters.formatRupiah(pRep?.netSales ?: BigDecimal.ZERO),
                                                style = MoneySmallStyle,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${pRep?.txCount ?: 0} transaksi",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.muted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "dash_cash", contentType = "cash") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layout.screenHorizontalPadding),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Uang di Warung",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink,
                        )
                        Text(
                            text = "Total semua uang ${Formatters.formatRupiah(totalLiquidity)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { navigateTo(WarungDestination.FINANCE) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text("Atur", color = colors.accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Icon(Lucide.ChevronRight, contentDescription = "Buka Uang", tint = colors.accent, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 540.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            KpiTileCard(
                                label = "Uang Cash",
                                amount = cashBalance,
                                subtitle = "Di laci kasir",
                                icon = WarungBrandIcons.Tunai,
                                iconTint = colors.brandTunai,
                                iconBg = colors.brandTunaiBg,
                                onClick = { navigateTo(WarungDestination.FINANCE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_cash"),
                            )
                            KpiTileCard(
                                label = "Transfer",
                                amount = bankBalance,
                                subtitle = "Di rekening",
                                icon = Lucide.Landmark,
                                iconTint = colors.brandTransfer,
                                iconBg = colors.brandTransferBg,
                                onClick = { navigateTo(WarungDestination.FINANCE) },
                                modifier = Modifier.weight(1f),
                            )
                            KpiTileCard(
                                label = "Qris",
                                amount = qrisBalance,
                                subtitle = "Catatan uang Qris",
                                icon = WarungBrandIcons.Qris,
                                iconTint = colors.brandQris,
                                iconBg = colors.brandQrisBg,
                                amountColor = colors.ink,
                                onClick = { navigateTo(WarungDestination.FINANCE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_qris"),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                KpiTileCard(
                                    label = "Uang Cash",
                                    amount = cashBalance,
                                    subtitle = "Di laci kasir",
                                    icon = WarungBrandIcons.Tunai,
                                    iconTint = colors.brandTunai,
                                    iconBg = colors.brandTunaiBg,
                                    onClick = { navigateTo(WarungDestination.FINANCE) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("kpi_cash"),
                                )
                                KpiTileCard(
                                    label = "Transfer",
                                    amount = bankBalance,
                                    subtitle = "Di rekening",
                                    icon = Lucide.Landmark,
                                    iconTint = colors.brandTransfer,
                                    iconBg = colors.brandTransferBg,
                                    onClick = { navigateTo(WarungDestination.FINANCE) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            CashPositionRowCard(
                                icon = WarungBrandIcons.Qris,
                                iconTint = colors.brandQris,
                                title = "Qris",
                                subtitle = "Catatan uang Qris",
                                amount = qrisBalance,
                                amountColor = colors.ink,
                                highlightWarning = false,
                                onClick = { navigateTo(WarungDestination.FINANCE) },
                                modifier = Modifier.testTag("kpi_qris"),
                            )
                        }
                    }
                }
            }
        }

        item(key = "dash_charts", contentType = "charts") {
            WarungCard(
                modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                contentPadding = PaddingValues(layout.cardPadding),
            ) {
                SalesByPeriodChart(buckets = todayBuckets)
                Spacer(Modifier.height(layout.sectionSpacing))
                PosHairlineDivider()
                Spacer(Modifier.height(layout.itemSpacing))
                PaymentMixBar(items = todayPaymentMix, title = "Cara Bayar Hari Ini")
            }
        }

        if (lowStockItems.isNotEmpty()) {
            item(key = "dash_low_stock", contentType = "low_stock") {
                WarungCard(
                    modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                    borderColor = colors.warning.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(layout.cardPadding),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kpi_low_stock"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Lucide.TriangleAlert,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Bahan Hampir Habis",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink,
                                )
                                Text(
                                    text = "${lowStockItems.size} bahan hampir habis, perlu belanja",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.warningDark,
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { navigateTo(WarungDestination.INVENTORY) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text("Bahan", color = colors.accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Icon(Lucide.ChevronRight, contentDescription = "Buka Bahan", tint = colors.accent, modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    displayedLowStock.forEachIndexed { idx, ing ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { navigateTo(WarungDestination.INVENTORY) }
                                .padding(vertical = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = ing.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "${Formatters.formatStock(ing.currentStock, ing.baseUnit)} / ${Formatters.formatStock(ing.minimumStock, ing.baseUnit)}",
                                    style = MoneySmallStyle,
                                    color = colors.warningDark,
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            StockLevelBar(
                                currentStock = ing.currentStock,
                                minimumStock = ing.minimumStock,
                                isLow = ing.isLowStock,
                            )
                        }
                        if (idx < displayedLowStock.lastIndex) PosHairlineDivider()
                    }
                }
            }
        }

        item(key = "dash_top_menus", contentType = "top_menus") {
            val topMenus = report?.topMenus.orEmpty()
            WarungCard(
                modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                contentPadding = PaddingValues(layout.cardPadding),
            ) {
                PosSectionHeader(
                    title = "Menu Paling Laku Hari Ini",
                    subtitle = if (topMenus.isNotEmpty()) "Menu paling banyak dibeli" else "Urutan menu paling laku",
                )
                Spacer(Modifier.height(8.dp))
                if (topMenus.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    ) {
                        Icon(Lucide.ReceiptText, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Urutan menu paling laku muncul otomatis setelah ada yang beli.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                        )
                    }
                } else {
                    topMenus.forEachIndexed { idx, top ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = if (idx == 0) colors.accentSoft else colors.subtleBg,
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.size(26.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MoneySmallStyle,
                                        fontWeight = FontWeight.Bold,
                                        color = if (idx == 0) colors.accentDark else colors.inkSecondary,
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = top.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${top.qtySold} porsi laku",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            RupiahAmountText(amount = top.revenue, color = colors.ink)
                        }
                        if (idx < topMenus.lastIndex) PosHairlineDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatColumn(
    label: String,
    amount: BigDecimal,
    amountColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.warungColors.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = Formatters.formatRupiah(amount),
            style = MoneySmallStyle,
            fontWeight = FontWeight.Bold,
            color = amountColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CashPositionRowCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    amount: BigDecimal,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    amountColor: Color = MaterialTheme.warungColors.ink,
    highlightWarning: Boolean = false,
) {
    val colors = MaterialTheme.warungColors
    WarungCard(
        containerColor = if (highlightWarning) colors.warningBg else colors.surface,
        borderColor = if (highlightWarning) colors.warning.copy(alpha = 0.35f) else colors.border,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (highlightWarning) colors.warningDark else colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            RupiahAmountText(amount = amount, color = amountColor)
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = if (highlightWarning) colors.warningDark else colors.accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
