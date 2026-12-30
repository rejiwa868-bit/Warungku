package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.domain.AccountType
import com.example.domain.UserRole
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PaymentMixBar
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosSection
import com.example.ui.components.PosSectionHeader
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.SalesByPeriodChart
import com.example.ui.components.StockLevelBar
import com.example.ui.components.computePaymentMix
import com.example.ui.components.computeSalesByPeriod
import com.example.ui.components.toneForProfit
import com.example.ui.state.WarungUiState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.PosAccent
import com.example.ui.theme.PosAccentSoft
import com.example.ui.theme.PosBorder
import com.example.ui.theme.PosBorderStrong
import com.example.ui.theme.PosInk
import com.example.ui.theme.PosInkSecondary
import com.example.ui.theme.PosMuted
import com.example.ui.theme.PosNegative
import com.example.ui.theme.PosSurface
import com.example.ui.theme.PosWarning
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

    val today = remember { Formatters.todayJakartaDate() }
    val report = state.todayReport
    val cashBalance = remember(state.accountBalances) {
        state.accountBalances
            .filter { it.accountType == AccountType.CASH }
            .fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    }
    val bankBalance = remember(state.accountBalances) {
        state.accountBalances
            .filter { it.accountType == AccountType.BANK }
            .fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    }
    val qrisBalance = remember(state.accountBalances) {
        state.accountBalances
            .filter { it.accountType == AccountType.QRIS_CLEARING }
            .fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    }
    val totalLiquidity = cashBalance + bankBalance + qrisBalance
    val lowStockItems = remember(state.ingredients) {
        state.ingredients.filter { it.isLowStock }
    }

    val netSales = report?.netSales ?: BigDecimal.ZERO
    val cogsTotal = report?.cogsTotal ?: BigDecimal.ZERO
    val opExpenses = report?.operatingExpenses ?: BigDecimal.ZERO
    val operatingProfit = report?.operatingProfit ?: BigDecimal.ZERO
    val txCount = report?.txCount ?: 0

    val todayBuckets = remember(state.sales, today) {
        computeSalesByPeriod(state.sales, businessDateFilter = today)
    }
    val todayPaymentMix = remember(state.sales, today) {
        computePaymentMix(state.sales, startDate = today, endDate = today)
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Hero Metric Section — Single clear focus without nested boxes
        item {
            PosSection(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${state.businessSettings?.businessName ?: "WarungKu"} • ${Formatters.formatDisplayDate(today)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PosMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.isPreviewMode) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = PosAccentSoft,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("preview_mode_badge"),
                        ) {
                            Text(
                                text = "Simulasi",
                                style = MaterialTheme.typography.labelSmall,
                                color = PosAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Omzet Bersih Hari Ini",
                    style = MaterialTheme.typography.labelMedium,
                    color = PosInkSecondary,
                )
                Spacer(Modifier.height(4.dp))
                AnimatedRupiahText(
                    amount = netSales,
                    color = PosInk,
                    hero = true,
                    modifier = Modifier.testTag("kpi_omzet"),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (txCount > 0) {
                        "$txCount transaksi selesai • ${report?.cogsSourceLabel?.ifBlank { "Estimasi modal bahan" } ?: "Ringkasan harian"}"
                    } else {
                        "Belum ada transaksi hari ini"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = onNavigateToPos,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PosInk,
                            contentColor = PosSurface,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dash_goto_pos"),
                    ) {
                        Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buka Kasir", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onNavigateToFinance,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PosBorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PosSurface,
                            contentColor = PosInk,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dash_goto_closing"),
                    ) {
                        Text("Tutup Kas", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }

                Spacer(Modifier.height(18.dp))
                PosHairlineDivider()
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    SummaryStatColumn(
                        label = if (report?.cogsIsEstimated == true) "Estimasi Laba" else "Laba Bersih",
                        amount = operatingProfit,
                        amountColor = toneForProfit(operatingProfit),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_profit"),
                    )
                    VerticalDivider(
                        thickness = 1.dp,
                        color = PosBorder,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    SummaryStatColumn(
                        label = "Biaya",
                        amount = opExpenses,
                        amountColor = if (opExpenses > BigDecimal.ZERO) PosNegative else PosInk,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_expense"),
                    )
                    VerticalDivider(
                        thickness = 1.dp,
                        color = PosBorder,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    SummaryStatColumn(
                        label = "Modal Bahan",
                        amount = cogsTotal,
                        amountColor = PosInk,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2. Single-source Cash Position Ledger Rows
        item {
            PosSection(
                showTopDivider = true,
                contentPadding = PaddingValues(top = 16.dp, bottom = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Posisi Kas",
                            style = MaterialTheme.typography.titleLarge,
                            color = PosInk,
                        )
                        Text(
                            text = "Total likuiditas ${Formatters.formatRupiah(totalLiquidity)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PosMuted,
                        )
                    }
                    TextButton(
                        onClick = onNavigateToFinance,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Kelola", color = PosInk, style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = PosInk, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                CashPositionRow(
                    icon = Icons.Outlined.Payments,
                    title = "Kas Tunai Laci",
                    subtitle = "Siap digunakan di kasir",
                    amount = cashBalance,
                    onClick = onNavigateToFinance,
                    modifier = Modifier.testTag("kpi_cash"),
                )
                PosHairlineDivider(startIndent = 52.dp)
                CashPositionRow(
                    icon = Icons.Outlined.AccountBalance,
                    title = "Rekening Bank",
                    subtitle = "Saldo operasional & transfer",
                    amount = bankBalance,
                    onClick = onNavigateToFinance,
                )
                PosHairlineDivider(startIndent = 52.dp)
                CashPositionRow(
                    icon = Icons.Outlined.QrCode2,
                    title = "QRIS Belum Cair",
                    subtitle = if (qrisBalance > BigDecimal.ZERO) "Menunggu pencairan ke bank" else "Semua saldo sudah cair",
                    amount = qrisBalance,
                    amountColor = if (qrisBalance > BigDecimal.ZERO) PosWarning else PosInk,
                    onClick = onNavigateToFinance,
                    modifier = Modifier.testTag("kpi_qris"),
                )
            }
        }

        // 3. Real Time-of-Day Sales Chart & Payment Mix
        item {
            PosSection(showTopDivider = true) {
                SalesByPeriodChart(buckets = todayBuckets)
                Spacer(Modifier.height(18.dp))
                PosHairlineDivider()
                Spacer(Modifier.height(14.dp))
                PaymentMixBar(items = todayPaymentMix, title = "Metode Bayar Hari Ini")
            }
        }

        // 4. Actionable Low-Stock Alerts (only shown when attention is needed)
        if (lowStockItems.isNotEmpty()) {
            item {
                PosSection(
                    showTopDivider = true,
                    contentPadding = PaddingValues(top = 16.dp, bottom = 6.dp),
                ) {
                    PosSectionHeader(
                        title = "Stok Perlu Diisi",
                        subtitle = "${lowStockItems.size} bahan di bawah batas minimum",
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .testTag("kpi_low_stock"),
                        trailing = {
                            TextButton(
                                onClick = onNavigateToInventory,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Stok", color = PosAccent, style = MaterialTheme.typography.labelLarge)
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = PosAccent, modifier = Modifier.size(16.dp))
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    lowStockItems.take(5).forEachIndexed { idx, ing ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onNavigateToInventory)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = ing.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PosInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "${Formatters.formatStock(ing.currentStock, ing.baseUnit)} / ${Formatters.formatStock(ing.minimumStock, ing.baseUnit)}",
                                    style = MoneySmallStyle,
                                    color = PosWarning,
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
                        if (idx < lowStockItems.take(5).lastIndex) {
                            PosHairlineDivider(startIndent = 16.dp)
                        }
                    }
                }
            }
        }

        // 5. Top Selling Menus Ranked List
        item {
            val topMenus = report?.topMenus.orEmpty()
            PosSection(
                showTopDivider = true,
                contentPadding = PaddingValues(top = 16.dp, bottom = 6.dp),
            ) {
                PosSectionHeader(
                    title = "Menu Terlaris Hari Ini",
                    subtitle = if (topMenus.isNotEmpty()) "Berdasarkan omzet selesai" else null,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(8.dp))
                if (topMenus.isEmpty()) {
                    EmptyStateView(
                        title = "Belum Ada Penjualan Hari Ini",
                        description = "Peringkat menu akan terisi otomatis setelah transaksi kasir pertama selesai.",
                        icon = Icons.Outlined.ReceiptLong,
                    )
                } else {
                    topMenus.forEachIndexed { idx, top ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MoneySmallStyle,
                                fontWeight = FontWeight.SemiBold,
                                color = if (idx == 0) PosAccent else PosMuted,
                                modifier = Modifier.width(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = top.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PosInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${top.qtySold} porsi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PosMuted,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            RupiahAmountText(amount = top.revenue, color = PosInk)
                        }
                        if (idx < topMenus.lastIndex) {
                            PosHairlineDivider(startIndent = 40.dp)
                        }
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
    amountColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PosMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = Formatters.formatRupiah(amount),
            style = MoneySmallStyle,
            fontWeight = FontWeight.SemiBold,
            fontFamily = JetBrainsMono,
            color = amountColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CashPositionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    amount: BigDecimal,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    amountColor: androidx.compose.ui.graphics.Color = PosInk,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PosInkSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = PosInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = PosMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        RupiahAmountText(amount = amount, color = amountColor)
    }
}
