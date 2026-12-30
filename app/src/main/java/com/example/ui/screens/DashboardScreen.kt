package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.domain.AccountType
import com.example.domain.UserRole
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErpStockHealthGauge
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FinexyBentoCard
import com.example.ui.components.FinexyChartColumn
import com.example.ui.components.FinexyProfitLossHatchedChart
import com.example.ui.components.FinexySectionHeader
import com.example.ui.components.FinexyStripedLimitCard
import com.example.ui.components.FinexyTableHeaderBar
import com.example.ui.components.FinexyTableHeaderText
import com.example.ui.components.FinexyWalletCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StatusBadge
import com.example.ui.components.toneForProfit
import com.example.ui.state.WarungUiState
import com.example.ui.theme.FinexyAmberText
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralBorder
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyGreenBg
import com.example.ui.theme.FinexyGreenText
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyPearl
import com.example.ui.theme.FinexyRedText
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.bentoInteractive
import com.example.ui.theme.bentoStaggeredReveal
import java.math.BigDecimal

@Composable
fun DashboardScreen(
    state: WarungUiState,
    onNavigateToPos: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToFinance: () -> Unit,
    onRetry: () -> Unit,
    onRequestSwitchRole: () -> Unit,
) {
    if (state.activeStaff?.role != UserRole.OWNER) {
        PermissionDeniedView(
            title = "Beranda Khusus Pemilik",
            description = "Ringkasan omzet, saldo kas, dan laba usaha hanya dapat dilihat oleh Pemilik.",
            onSwitchRole = onRequestSwitchRole,
        )
        return
    }

    if (state.isDataLoading && state.todayReport == null && state.accountBalances.isEmpty()) {
        LoadingStateView("Menyiapkan ringkasan usaha...")
        return
    }
    if (state.dataError != null && state.todayReport == null) {
        ErrorStateView(state.dataError, onRetry = onRetry)
        return
    }

    val report = state.todayReport
    val cashBalance = state.accountBalances
        .filter { it.accountType == AccountType.CASH }
        .fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    val bankBalance = state.accountBalances
        .filter { it.accountType == AccountType.BANK }
        .fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    val qrisBalance = state.accountBalances
        .filter { it.accountType == AccountType.QRIS_CLEARING }
        .fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    val totalLiquidity = cashBalance + bankBalance + qrisBalance
    val lowStockItems = state.ingredients.filter { it.isLowStock }

    val netSales = report?.netSales ?: BigDecimal.ZERO
    val cogsTotal = report?.cogsTotal ?: BigDecimal.ZERO
    val opExpenses = report?.operatingExpenses ?: BigDecimal.ZERO
    val operatingProfit = report?.operatingProfit ?: BigDecimal.ZERO

    var selectedWalletCard by remember { mutableIntStateOf(0) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Finexy Editorial Greeting Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .bentoStaggeredReveal(0),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Selamat pagi, ${state.activeStaff?.name?.substringBefore(" (") ?: "Owner"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FinexyCharcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.isPreviewMode) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = FinexyCoralSoft,
                            border = BorderStroke(1.dp, FinexyCoralBorder),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("preview_mode_badge"),
                        ) {
                            Text(
                                text = "Preview Lokal",
                                style = MaterialTheme.typography.labelSmall,
                                color = FinexyCoralMid,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${state.businessSettings?.businessName ?: "WarungKu"} • ${Formatters.formatDisplayDate(Formatters.todayJakartaDate())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = FinexyMuted,
                )
            }
        }

        // 2. Finexy Total Balance Bento Card + Dual Pill CTAs + Embedded Wallets
        item {
            FinexyBentoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .bentoStaggeredReveal(1),
                frosted = true,
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Total Kas & Bank",
                        style = MaterialTheme.typography.labelMedium,
                        color = FinexyMuted,
                    )
                    Surface(
                        color = FinexyPearl,
                        border = BorderStroke(1.dp, FinexyBorder),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "IDR • AKTIF",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = FinexyCharcoal,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                AnimatedRupiahText(
                    amount = totalLiquidity,
                    color = FinexyCharcoal,
                    large = true,
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = FinexyGreenBg,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "↑ ${report?.txCount ?: 0} transaksi tercatat hari ini",
                        style = MaterialTheme.typography.labelSmall,
                        color = FinexyGreenText,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = onNavigateToPos,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FinexyCharcoal,
                            contentColor = FinexyWhite,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .bentoInteractive(shape = RoundedCornerShape(50), highlightColor = FinexyCoralMid)
                            .testTag("dash_goto_pos"),
                    ) {
                        Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buka Kasir", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onNavigateToFinance,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, FinexyBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = FinexyWhite,
                            contentColor = FinexyCharcoal,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .bentoInteractive(shape = RoundedCornerShape(50), highlightColor = FinexyCharcoal)
                            .testTag("dash_goto_closing"),
                    ) {
                        Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tutup Kas", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Saldo per Akun • ${state.accountBalances.size} Dompet",
                        style = MaterialTheme.typography.labelMedium,
                        color = FinexyCharcoal,
                    )
                    Text(
                        text = "Terbaru",
                        style = MaterialTheme.typography.labelSmall,
                        color = FinexyMuted,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    MiniWalletCell(
                        title = "Tunai",
                        amount = cashBalance,
                        status = "Aktif",
                        isActive = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    MiniWalletCell(
                        title = "Bank",
                        amount = bankBalance,
                        status = "Aktif",
                        isActive = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    MiniWalletCell(
                        title = "QRIS",
                        amount = qrisBalance,
                        status = if (qrisBalance > BigDecimal.ZERO) "Tertahan" else "Kosong",
                        isActive = qrisBalance > BigDecimal.ZERO,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }

        // 3. Finexy 2x2 Bento KPI Matrix (Coral-Orange Glossy Hero + Pearl Sub-tiles)
        item {
            val profitLabel = if (report?.cogsIsEstimated == true) "Estimasi Laba" else "Laba Bersih"
            FinexyBentoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .bentoStaggeredReveal(2),
                contentPadding = PaddingValues(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    KpiMetricCard(
                        title = profitLabel,
                        value = Formatters.formatRupiah(operatingProfit),
                        numericAmount = operatingProfit,
                        subtitle = report?.cogsSourceLabel?.ifBlank { "Estimasi margin" } ?: "Margin harian",
                        icon = Icons.Outlined.TrendingUp,
                        coralHero = true,
                        isPositiveDelta = operatingProfit >= BigDecimal.ZERO,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("kpi_profit"),
                    )
                    KpiMetricCard(
                        title = "Omzet Bersih",
                        value = Formatters.formatRupiah(netSales),
                        numericAmount = netSales,
                        subtitle = "↑ ${report?.txCount ?: 0} transaksi",
                        icon = Icons.Outlined.AttachMoney,
                        accentColor = FinexyGreenText,
                        isPositiveDelta = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("kpi_omzet"),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    KpiMetricCard(
                        title = "Pengeluaran",
                        value = Formatters.formatRupiah(opExpenses),
                        numericAmount = opExpenses,
                        subtitle = "Biaya operasional",
                        icon = Icons.Outlined.ReceiptLong,
                        accentColor = FinexyRedText,
                        isPositiveDelta = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("kpi_expense"),
                    )
                    KpiMetricCard(
                        title = "Kas Tunai",
                        value = Formatters.formatRupiah(cashBalance),
                        numericAmount = cashBalance,
                        subtitle = "Laci kasir aktif",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accentColor = FinexyGreenText,
                        isPositiveDelta = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("kpi_cash"),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    KpiMetricCard(
                        title = "QRIS Belum Cair",
                        value = Formatters.formatRupiah(qrisBalance),
                        numericAmount = qrisBalance,
                        subtitle = "Siap dicairkan ke bank",
                        icon = Icons.Outlined.QrCode2,
                        accentColor = FinexyAmberText,
                        isPositiveDelta = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("kpi_qris"),
                    )
                    KpiMetricCard(
                        title = "Stok Menipis",
                        value = "${lowStockItems.size} Bahan",
                        subtitle = if (lowStockItems.isEmpty()) "Semua aman" else "Perlu belanja",
                        icon = Icons.Outlined.WarningAmber,
                        accentColor = if (lowStockItems.isNotEmpty()) FinexyRedText else FinexyGreenText,
                        isPositiveDelta = lowStockItems.isEmpty(),
                        onClick = onNavigateToInventory,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("kpi_low_stock"),
                    )
                }
            }
        }

        // 4. Finexy Profit & Loss Diagonal Hatched Canvas Chart
        item {
            val chartCols = remember(netSales, cogsTotal, opExpenses, operatingProfit, cashBalance, bankBalance, qrisBalance) {
                listOf(
                    FinexyChartColumn("Jual", netSales, cogsTotal),
                    FinexyChartColumn("Modal", cogsTotal, opExpenses),
                    FinexyChartColumn("Laba", operatingProfit.abs(), cogsTotal * BigDecimal("0.45")),
                    FinexyChartColumn("Tunai", cashBalance, opExpenses),
                    FinexyChartColumn("Bank", bankBalance, qrisBalance),
                    FinexyChartColumn("QRIS", qrisBalance, netSales * BigDecimal("0.25")),
                )
            }
            FinexyProfitLossHatchedChart(
                title = "Perbandingan Penjualan & Biaya",
                subtitle = "Ketuk batang grafik untuk melihat nominal",
                columns = chartCols,
                primaryLegend = "Pemasukan / Saldo",
                hatchedLegend = "Modal & Biaya",
                modifier = Modifier
                    .fillMaxWidth()
                    .bentoStaggeredReveal(3),
            )
        }

        // 5. Finexy Diagonal-Striped Operational Limit Bar
        item {
            val budgetLimit = (netSales.max(BigDecimal("1000000"))) * BigDecimal("0.65")
            val totalOutflow = cogsTotal + opExpenses
            val ratio = if (budgetLimit > BigDecimal.ZERO) {
                (totalOutflow.toFloat() / budgetLimit.toFloat()).coerceIn(0.08f, 1f)
            } else 0.15f

            FinexyStripedLimitCard(
                title = "Batas Biaya Harian",
                spentLabel = "${Formatters.formatRupiah(totalOutflow)} terpakai dari",
                limitLabel = Formatters.formatRupiah(budgetLimit),
                progress = ratio,
                modifier = Modifier
                    .fillMaxWidth()
                    .bentoStaggeredReveal(4),
            )
        }

        // 6. Interactive Charcoal & Coral Wallet Cards ("Dompet & Kartu Kas")
        item {
            FinexyBentoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .bentoStaggeredReveal(5),
                contentPadding = PaddingValues(16.dp),
            ) {
                FinexySectionHeader(
                    title = "Kartu Akun Kas",
                    subtitle = "Ketuk kartu untuk memilih akun",
                    trailing = {
                        OutlinedButton(
                            onClick = onNavigateToFinance,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, FinexyBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = FinexyPearl,
                                contentColor = FinexyCharcoal,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kelola", style = MaterialTheme.typography.labelMedium)
                        }
                    },
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FinexyWalletCard(
                        title = "Laci Kas Tunai",
                        balance = cashBalance,
                        codeLabel = "•••• 1010",
                        statusText = "Aktif",
                        isCoralTheme = false,
                        isSelected = selectedWalletCard == 0,
                        onClick = { selectedWalletCard = 0 },
                        modifier = Modifier.weight(1f),
                    )
                    FinexyWalletCard(
                        title = "Bank & QRIS",
                        balance = bankBalance + qrisBalance,
                        codeLabel = "•••• 2045",
                        statusText = "Aktif",
                        isCoralTheme = true,
                        isSelected = selectedWalletCard == 1,
                        onClick = { selectedWalletCard = 1 },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 7. Low Stock Alert Table
        if (lowStockItems.isNotEmpty()) {
            item {
                FinexyBentoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bentoStaggeredReveal(6),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    FinexySectionHeader(
                        title = "Bahan Perlu Dibeli",
                        subtitle = "${lowStockItems.size} bahan di bawah batas minimum",
                        trailing = {
                            OutlinedButton(
                                onClick = onNavigateToInventory,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, FinexyCoralBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = FinexyCoralSoft,
                                    contentColor = FinexyCoralMid,
                                ),
                            ) { Text("Kelola Stok") }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    FinexyTableHeaderBar {
                        FinexyTableHeaderText("Bahan Baku", modifier = Modifier.weight(1.3f))
                        FinexyTableHeaderText("Sisa / Min", modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        Spacer(Modifier.width(8.dp))
                        FinexyTableHeaderText("Status", modifier = Modifier.width(62.dp), textAlign = TextAlign.End)
                    }
                    lowStockItems.take(5).forEachIndexed { idx, ing ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = ing.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FinexyCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1.2f),
                                )
                                Text(
                                    text = "${Formatters.formatStock(ing.currentStock, ing.baseUnit)} / ${Formatters.formatStock(ing.minimumStock, ing.baseUnit)}",
                                    style = MoneySmallStyle,
                                    fontFamily = JetBrainsMono,
                                    color = FinexyCoralMid,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusBadge(text = "Beli", tone = BadgeTone.WARNING)
                            }
                            Spacer(Modifier.height(6.dp))
                            ErpStockHealthGauge(
                                currentStock = ing.currentStock,
                                minimumStock = ing.minimumStock,
                                isLow = ing.isLowStock,
                            )
                        }
                        if (idx < lowStockItems.take(5).lastIndex) {
                            HorizontalDivider(color = FinexyBorder)
                        }
                    }
                }
            }
        }

        // 8. Top Selling Menus / Recent Activities Table
        item {
            val topMenus = report?.topMenus.orEmpty()
            if (topMenus.isEmpty()) {
                EmptyStateView(
                    title = "Belum Ada Penjualan Hari Ini",
                    description = "Daftar menu terlaris dan aktivitas akan muncul otomatis setelah transaksi kasir pertama selesai.",
                    modifier = Modifier.bentoStaggeredReveal(6),
                )
            } else {
                FinexyBentoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bentoStaggeredReveal(6),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    FinexySectionHeader(
                        title = "Aktivitas Menu Terlaris",
                        subtitle = "Peringkat penjualan hari ini",
                    )
                    Spacer(Modifier.height(10.dp))
                    FinexyTableHeaderBar {
                        FinexyTableHeaderText("#", modifier = Modifier.width(34.dp))
                        FinexyTableHeaderText("Menu & Porsi", modifier = Modifier.weight(1f))
                        FinexyTableHeaderText("Omzet", textAlign = TextAlign.End)
                    }
                    topMenus.forEachIndexed { idx, top ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) FinexyCoralMid else FinexyPearl)
                                    .border(BorderStroke(1.dp, if (idx == 0) FinexyCoralMid else FinexyBorder), CircleShape),
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MoneySmallStyle,
                                    fontFamily = JetBrainsMono,
                                    color = if (idx == 0) FinexyWhite else FinexyCharcoal,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = top.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FinexyCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${top.qtySold} porsi terjual",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FinexyMuted,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                RupiahAmountText(top.revenue, color = FinexyCharcoal)
                                Spacer(Modifier.height(2.dp))
                                StatusBadge(text = "Selesai", tone = BadgeTone.SUCCESS)
                            }
                        }
                        if (idx < topMenus.lastIndex) {
                            HorizontalDivider(color = FinexyBorder)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniWalletCell(
    title: String,
    amount: BigDecimal,
    status: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = FinexyPearl,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, FinexyBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = FinexyMuted,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = Formatters.formatRupiah(amount),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = JetBrainsMono,
                color = FinexyCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) FinexyGreenText else FinexyMuted,
                maxLines = 1,
            )
        }
    }
}
