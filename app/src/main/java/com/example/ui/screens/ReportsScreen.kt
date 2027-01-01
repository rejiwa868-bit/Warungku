package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.BadgeTone
import com.example.ui.components.ErrorStateView
import com.example.ui.components.HeroBannerCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MarginBreakdownBar
import com.example.ui.components.PaymentMixBar
import com.example.ui.components.PeriodFilterRow
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosSection
import com.example.ui.components.PosSectionHeader
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StatusBadge
import com.example.ui.components.WarungCard
import com.example.ui.components.WarungSubtleCard
import com.example.ui.components.computePaymentMix
import com.example.ui.components.toneForProfit
import com.example.ui.state.WarungAction
import com.example.ui.state.rememberWarungSlice
import com.example.ui.state.rememberWarungStore
import com.example.ui.swiftui.HStack
import com.example.ui.swiftui.SwiftAlert
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftDisclosureRow
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.VStack
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.ui.theme.warungStrokes
import java.math.BigDecimal

@Composable
fun ReportsScreen() {
    val store = rememberWarungStore()
    val colors = MaterialTheme.warungColors

    val session = rememberWarungSlice { it.session }
    val catalog = rememberWarungSlice { it.catalog }
    val ops = rememberWarungSlice { it.operations }
    val reports = rememberWarungSlice { it.reports }
    val feedback = rememberWarungSlice { it.feedback }

    if (feedback.isDataLoading && reports.periodReport == null) {
        LoadingStateView("Membuka catatan warung...")
        return
    }
    if (feedback.dataError != null && reports.periodReport == null) {
        ErrorStateView(feedback.dataError, onRetry = { store.send(WarungAction.System.RefreshAll) })
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCsvBuilder by remember { mutableStateOf<(() -> String)?>(null) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
        onResult = { uri ->
            val builder = pendingCsvBuilder
            if (uri != null && builder != null) {
                scope.launch {
                    runCatching {
                        val content = withContext(Dispatchers.Default) { builder() }
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(uri)?.use { stream ->
                                stream.write(content.toByteArray(Charsets.UTF_8))
                            }
                        }
                    }.onSuccess {
                        store.send(WarungAction.System.NotifyUser("File CSV berhasil disimpan."))
                    }.onFailure { e ->
                        store.send(WarungAction.System.NotifyUser("Gagal menyimpan CSV: ${e.message}", isError = true))
                    }
                }
            }
        },
    )

    val report = reports.periodReport ?: reports.todayReport
    val periodPaymentMix = remember(ops.sales, report?.startDate, report?.endDate) {
        computePaymentMix(ops.sales, startDate = report?.startDate, endDate = report?.endDate)
    }
    val recentAuditLogs = remember(ops.auditLogs) { ops.auditLogs.take(20) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        PeriodFilterRow(
            selected = reports.selectedPeriod,
            onSelect = { period -> store.send(WarungAction.Reports.SelectPeriod(period)) },
        )

        val layout = MaterialTheme.warungLayout
        LazyColumn(
            contentPadding = PaddingValues(top = layout.itemSpacing, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(layout.itemSpacing),
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .testTag("reports_list"),
        ) {
            if (report != null) {
                item {
                    HeroBannerCard(
                        modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                        contentPadding = PaddingValues(layout.cardPadding),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (report.cogsIsEstimated) "Perkiraan Untung Bersih" else "Untung Bersih Warung",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkSecondary,
                            )
                            StatusBadge(
                                text = if (report.cogsIsEstimated) "Perkiraan" else "Hitungan Pasti",
                                tone = if (report.cogsIsEstimated) BadgeTone.WARNING else BadgeTone.SUCCESS,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        AnimatedRupiahText(
                            amount = report.operatingProfit,
                            color = toneForProfit(report.operatingProfit),
                            hero = true,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${Formatters.formatDisplayDate(report.startDate)} – ${Formatters.formatDisplayDate(report.endDate)} • ${report.txCount} nota",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                        )
                        Spacer(Modifier.height(14.dp))
                        PosHairlineDivider()
                        Spacer(Modifier.height(12.dp))
                        MarginBreakdownBar(
                            netSales = report.netSales,
                            cogsTotal = report.cogsTotal,
                            operatingExpenses = report.operatingExpenses,
                            operatingProfit = report.operatingProfit,
                        )
                        Spacer(Modifier.height(14.dp))
                        PosHairlineDivider()
                        Spacer(Modifier.height(12.dp))
                        PaymentMixBar(
                            items = periodPaymentMix,
                            title = "Cara Bayar",
                        )
                    }
                }

                item {
                    PosSection(contentPadding = PaddingValues(14.dp)) {
                        PosSectionHeader(title = "Catatan Untung & Rugi")
                        Spacer(Modifier.height(10.dp))
                        ReportLedgerRow("Semua Jualan (${report.txCount} nota, ${report.voidCount} batal)", report.grossSales)
                        PosHairlineDivider()
                        ReportLedgerRow("Total Potongan", -report.discounts, valueColor = colors.negative)
                        PosHairlineDivider()
                        ReportLedgerRow("Jualan Bersih", report.netSales, bold = true)
                        PosHairlineDivider()
                        ReportLedgerRow("Modal Masak (${report.cogsSourceLabel})", -report.cogsTotal, valueColor = colors.negative)
                        PosHairlineDivider()
                        ReportLedgerRow("Untung Awal", report.grossProfit, bold = true)
                        PosHairlineDivider()
                        ReportLedgerRow("Pengeluaran Warung", -report.operatingExpenses, valueColor = colors.negative)
                        Spacer(Modifier.height(6.dp))
                        val profitPositive = report.operatingProfit >= BigDecimal.ZERO
                        WarungSubtleCard(
                            containerColor = if (profitPositive) colors.positiveBg else colors.negativeBg,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            ReportLedgerRow(
                                label = if (report.cogsIsEstimated) "Perkiraan Untung Bersih" else "Untung Bersih Warung",
                                amount = report.operatingProfit,
                                bold = true,
                                valueColor = if (profitPositive) colors.positiveDark else colors.negative,
                            )
                        }
                    }
                }

                item {
                    PosSection(contentPadding = PaddingValues(14.dp)) {
                        PosSectionHeader(
                            title = "Uang Masuk & Keluar",
                            subtitle = "Catatan keluar masuk uang di luar hitungan untung",
                        )
                        Spacer(Modifier.height(10.dp))
                        ReportLedgerRow("Uang Masuk", report.cashIn, valueColor = colors.positive)
                        PosHairlineDivider()
                        ReportLedgerRow("Uang Keluar", -report.cashOut, valueColor = colors.negative)
                        PosHairlineDivider()
                        ReportLedgerRow(
                            "Sisa Uang",
                            report.netCashFlow,
                            bold = true,
                            valueColor = toneForProfit(report.netCashFlow),
                        )
                        PosHairlineDivider()
                        ReportLedgerRow("Tambah Modal", report.ownerEquityIn)
                        PosHairlineDivider()
                        ReportLedgerRow("Ambil Uang", report.ownerDrawOut)
                    }
                }

                item {
                    SwiftSection(
                        header = "Simpan Catatan (CSV)",
                        modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                    ) {
                        SwiftDisclosureRow(
                            title = "Catatan Jualan (CSV)",
                            icon = Icons.Outlined.Download,
                            onClick = {
                                val salesSnapshot = ops.sales
                                pendingCsvBuilder = { FinancialEngine.buildSalesCsv(salesSnapshot) }
                                csvLauncher.launch("warung_tiga_siti_jualan_${Formatters.todayJakartaDate()}.csv")
                            },
                            modifier = Modifier.testTag("export_sales_csv"),
                        )
                        SwiftDivider(leadingInset = 56.dp)
                        SwiftDisclosureRow(
                            title = "Catatan Bahan (CSV)",
                            icon = Icons.Outlined.Download,
                            onClick = {
                                val ingredientsSnapshot = catalog.ingredients
                                pendingCsvBuilder = { FinancialEngine.buildInventoryCsv(ingredientsSnapshot) }
                                csvLauncher.launch("warung_tiga_siti_bahan_${Formatters.todayJakartaDate()}.csv")
                            },
                            modifier = Modifier.testTag("export_inventory_csv"),
                        )
                        SwiftDivider(leadingInset = 56.dp)
                        SwiftDisclosureRow(
                            title = "Untung Rugi & Hitung Laci (CSV)",
                            icon = Icons.Outlined.Download,
                            onClick = {
                                val expensesSnapshot = ops.expenses
                                val closingsSnapshot = ops.cashClosings
                                pendingCsvBuilder = {
                                    FinancialEngine.buildFinanceSummaryCsv(report, expensesSnapshot, closingsSnapshot)
                                }
                                csvLauncher.launch("warung_tiga_siti_uang_${Formatters.todayJakartaDate()}.csv")
                            },
                            modifier = Modifier.testTag("export_finance_csv"),
                        )
                    }
                }
            }

            val settings = session.businessSettings
            if (settings != null) {
                item {
                    var bizName by remember(settings.businessName) { mutableStateOf(settings.businessName) }
                    var bizAddr by remember(settings.businessAddress) { mutableStateOf(settings.businessAddress) }
                    PosSection(contentPadding = PaddingValues(14.dp)) {
                        PosSectionHeader(
                            title = "Info Warung",
                            subtitle = "${settings.timezone} • ${settings.currency}",
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = bizName,
                            onValueChange = { bizName = it },
                            label = { Text("Nama Warung") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = bizAddr,
                            onValueChange = { bizAddr = it },
                            label = { Text("Alamat Warung") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                store.send(
                                    WarungAction.Reports.UpdateBusinessSettings(
                                        name = bizName,
                                        address = bizAddr,
                                        autoDeductRecipeStock = settings.autoDeductRecipeStock,
                                    ),
                                )
                            },
                            enabled = bizName.isNotBlank() && !feedback.actionInFlight,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            modifier = Modifier
                                .align(Alignment.End)
                                .heightIn(min = 48.dp),
                        ) { Text("Simpan Info") }
                    }
                }
            }

            item {
                SwiftSection(
                    header = "Catatan Warung",
                    headerTrailing = { StatusBadge(text = "Tersimpan di HP", tone = BadgeTone.SUCCESS) },
                    footer = "Semua catatan Warung Tiga Siti tersimpan di HP ini dan bisa langsung dipakai bersama tanpa login. Reset akan mengosongkan transaksi dan saldo ke Rp0.",
                    contentPadding = PaddingValues(layout.cardPadding),
                    modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                ) {
                    SwiftButton(
                        label = "Kembalikan Catatan Awal",
                        icon = Icons.Outlined.RestartAlt,
                        style = SwiftButtonStyle.SECONDARY,
                        enabled = !feedback.actionInFlight,
                        fullWidth = true,
                        onClick = { showResetConfirmDialog = true },
                        modifier = Modifier.testTag("reset_preview_data_button"),
                    )
                }
            }

            item {
                PosSection(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        "Catatan Perubahan Penting (${ops.auditLogs.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.ink,
                    )
                }
            }

            items(recentAuditLogs, key = { it.id }, contentType = { "audit_log" }) { log ->
                WarungCard(
                    modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                    contentPadding = PaddingValues(layout.cardPaddingCompact),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${Formatters.formatAuditAction(log.action)} • ${Formatters.formatEntityType(log.entityType)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            Formatters.formatDisplayTimestamp(log.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted,
                        )
                    }
                    if (log.newValueSummary.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(log.newValueSummary, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                }
            }
        }
    }

    if (showResetConfirmDialog) {
        SwiftAlert(
            title = "Reset Data Simulasi?",
            message = "Semua transaksi jualan, belanja, pengeluaran, dan saldo kas akan dikosongkan ke Rp0. Daftar menu dan bahan tetap siap dipakai.",
            confirmLabel = "Ya, Reset ke 0",
            isDestructive = true,
            confirmTag = "confirm_reset_preview_button",
            onDismiss = { showResetConfirmDialog = false },
            onConfirm = {
                store.send(WarungAction.Reports.ResetPreviewData)
                showResetConfirmDialog = false
            },
        )
    }
}

@Composable
private fun ReportLedgerRow(
    label: String,
    amount: BigDecimal,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.warungColors.ink,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.warungColors.ink,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        )
        RupiahAmountText(amount = amount, color = valueColor)
    }
}

@Composable
private fun ExportActionRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Download,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}
