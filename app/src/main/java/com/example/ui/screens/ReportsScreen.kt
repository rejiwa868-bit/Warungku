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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.domain.UserRole
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MarginBreakdownBar
import com.example.ui.components.PaymentMixBar
import com.example.ui.components.PeriodFilterRow
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosSection
import com.example.ui.components.PosSectionHeader
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.computePaymentMix
import com.example.ui.components.toneForProfit
import com.example.ui.state.ReportPeriod
import com.example.ui.state.WarungUiState
import com.example.ui.theme.PosAccent
import com.example.ui.theme.PosBorderStrong
import com.example.ui.theme.PosCanvas
import com.example.ui.theme.PosInk
import com.example.ui.theme.PosInkSecondary
import com.example.ui.theme.PosMuted
import com.example.ui.theme.PosNegative
import com.example.ui.theme.PosPositive
import com.example.ui.theme.PosSurface
import com.example.ui.theme.PosWarning
import java.math.BigDecimal

@Composable
fun ReportsScreen(
    state: WarungUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onUpdateBusinessSettings: (String, String, Boolean) -> Unit,
    onExportFeedback: (String) -> Unit,
    onRetry: () -> Unit,
    onRequestSwitchRole: () -> Unit,
    onResetPreviewData: () -> Unit = {},
    onEnableCloudMode: () -> Unit = {},
) {
    if (state.activeStaff?.role != UserRole.OWNER) {
        PermissionDeniedView(
            title = "Laporan Usaha Khusus Pemilik",
            description = "Laporan laba rugi, arus kas, dan ekspor data hanya bisa dibuka oleh Pemilik.",
            onSwitchRole = onRequestSwitchRole,
        )
        return
    }

    if (state.isDataLoading && state.periodReport == null) {
        LoadingStateView("Menyiapkan laporan usaha...")
        return
    }
    if (state.dataError != null && state.periodReport == null) {
        ErrorStateView(state.dataError, onRetry = onRetry)
        return
    }

    val context = LocalContext.current
    var pendingCsvContent by remember { mutableStateOf("") }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
        onResult = { uri ->
            if (uri != null && pendingCsvContent.isNotEmpty()) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(pendingCsvContent.toByteArray(Charsets.UTF_8))
                    }
                    onExportFeedback("File CSV berhasil disimpan.")
                } catch (e: Exception) {
                    onExportFeedback("Gagal menyimpan CSV: ${e.message}")
                }
            }
        },
    )

    val report = state.periodReport ?: state.todayReport
    val periodPaymentMix = remember(state.sales, report?.startDate, report?.endDate) {
        computePaymentMix(state.sales, startDate = report?.startDate, endDate = report?.endDate)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PosCanvas),
    ) {
        PeriodFilterRow(selected = state.selectedPeriod, onSelect = onSelectPeriod)

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("reports_list"),
        ) {
            if (report != null) {
                // Hero Profit Summary (flat white, zero solid orange banners)
                item {
                    PosSection(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (report.cogsIsEstimated) "Perkiraan Laba Bersih" else "Laba Bersih Usaha",
                                style = MaterialTheme.typography.labelMedium,
                                color = PosInkSecondary,
                            )
                            Text(
                                text = if (report.cogsIsEstimated) "Estimasi" else "Aktual",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (report.cogsIsEstimated) PosWarning else PosPositive,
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
                            text = "${Formatters.formatDisplayDate(report.startDate)} – ${Formatters.formatDisplayDate(report.endDate)} • ${report.txCount} transaksi",
                            style = MaterialTheme.typography.bodySmall,
                            color = PosMuted,
                        )
                        Spacer(Modifier.height(18.dp))
                        PosHairlineDivider()
                        Spacer(Modifier.height(14.dp))
                        MarginBreakdownBar(
                            netSales = report.netSales,
                            cogsTotal = report.cogsTotal,
                            operatingExpenses = report.operatingExpenses,
                            operatingProfit = report.operatingProfit,
                        )
                        Spacer(Modifier.height(18.dp))
                        PosHairlineDivider()
                        Spacer(Modifier.height(14.dp))
                        PaymentMixBar(
                            items = periodPaymentMix,
                            title = "Metode Bayar Periode Ini",
                        )
                    }
                }

                // Profit & Loss Ledger Table
                item {
                    PosSection(showTopDivider = true) {
                        PosSectionHeader(title = "Rincian Laba & Rugi")
                        Spacer(Modifier.height(10.dp))
                        ReportLedgerRow("Penjualan Kotor (${report.txCount} nota, ${report.voidCount} batal)", report.grossSales)
                        PosHairlineDivider()
                        ReportLedgerRow("Total Diskon", -report.discounts, valueColor = PosNegative)
                        PosHairlineDivider()
                        ReportLedgerRow("Penjualan Bersih", report.netSales, bold = true)
                        PosHairlineDivider()
                        ReportLedgerRow("Modal Bahan (${report.cogsSourceLabel})", -report.cogsTotal, valueColor = PosNegative)
                        PosHairlineDivider()
                        ReportLedgerRow("Laba Kotor", report.grossProfit, bold = true)
                        PosHairlineDivider()
                        ReportLedgerRow("Biaya Operasional", -report.operatingExpenses, valueColor = PosNegative)
                        PosHairlineDivider()
                        ReportLedgerRow(
                            label = if (report.cogsIsEstimated) "Perkiraan Laba Bersih" else "Laba Bersih Usaha",
                            amount = report.operatingProfit,
                            bold = true,
                            valueColor = toneForProfit(report.operatingProfit),
                        )
                    }
                }

                // Cash Flow Ledger Table (kept strictly separate from Profit)
                item {
                    PosSection(showTopDivider = true) {
                        PosSectionHeader(
                            title = "Arus Kas",
                            subtitle = "Dipisahkan dari hitungan laba usaha",
                        )
                        Spacer(Modifier.height(10.dp))
                        ReportLedgerRow("Total Kas Masuk", report.cashIn, valueColor = PosPositive)
                        PosHairlineDivider()
                        ReportLedgerRow("Total Kas Keluar", -report.cashOut, valueColor = PosNegative)
                        PosHairlineDivider()
                        ReportLedgerRow(
                            "Selisih Kas Bersih",
                            report.netCashFlow,
                            bold = true,
                            valueColor = toneForProfit(report.netCashFlow),
                        )
                        PosHairlineDivider()
                        ReportLedgerRow("Setoran Modal Pemilik", report.ownerEquityIn)
                        PosHairlineDivider()
                        ReportLedgerRow("Penarikan Dana Pemilik", report.ownerDrawOut)
                    }
                }

                // CSV Exports
                item {
                    PosSection(
                        showTopDivider = true,
                        contentPadding = PaddingValues(top = 16.dp, bottom = 6.dp),
                    ) {
                        PosSectionHeader(
                            title = "Unduh Laporan CSV",
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        ExportActionRow(
                            label = "Laporan Penjualan (CSV)",
                            onClick = {
                                pendingCsvContent = FinancialEngine.buildSalesCsv(state.sales)
                                csvLauncher.launch("warungku_penjualan_${Formatters.todayJakartaDate()}.csv")
                            },
                            modifier = Modifier.testTag("export_sales_csv"),
                        )
                        PosHairlineDivider(startIndent = 48.dp)
                        ExportActionRow(
                            label = "Laporan Stok Bahan (CSV)",
                            onClick = {
                                pendingCsvContent = FinancialEngine.buildInventoryCsv(state.ingredients)
                                csvLauncher.launch("warungku_stok_${Formatters.todayJakartaDate()}.csv")
                            },
                            modifier = Modifier.testTag("export_inventory_csv"),
                        )
                        PosHairlineDivider(startIndent = 48.dp)
                        ExportActionRow(
                            label = "Laba Rugi & Tutup Kas (CSV)",
                            onClick = {
                                pendingCsvContent = FinancialEngine.buildFinanceSummaryCsv(report, state.expenses, state.cashClosings)
                                csvLauncher.launch("warungku_keuangan_${Formatters.todayJakartaDate()}.csv")
                            },
                            modifier = Modifier.testTag("export_finance_csv"),
                        )
                    }
                }
            }

            // Business Profile Settings
            val settings = state.businessSettings
            if (settings != null) {
                item {
                    var bizName by remember(settings.businessName) { mutableStateOf(settings.businessName) }
                    var bizAddr by remember(settings.businessAddress) { mutableStateOf(settings.businessAddress) }
                    PosSection(showTopDivider = true) {
                        PosSectionHeader(
                            title = "Profil Warung",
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
                            onClick = { onUpdateBusinessSettings(bizName, bizAddr, settings.autoDeductRecipeStock) },
                            enabled = bizName.isNotBlank() && !state.actionInFlight,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                            modifier = Modifier
                                .align(Alignment.End)
                                .heightIn(min = 48.dp),
                        ) { Text("Simpan Profil") }
                    }
                }
            }

            // App Mode Controls
            item {
                PosSection(showTopDivider = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Mode Data Aplikasi", style = MaterialTheme.typography.titleLarge, color = PosInk)
                        Text(
                            text = if (state.isPreviewMode) "Mode Simulasi" else "Cloud Supabase",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.isPreviewMode) PosAccent else PosPositive,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (state.isPreviewMode) {
                            "Data tersimpan di perangkat ini untuk mencoba seluruh fitur tanpa masuk akun."
                        } else {
                            "Terhubung ke akun cloud (${state.cloudEmail})."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PosMuted,
                    )
                    if (state.isPreviewMode) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showResetConfirmDialog = true },
                            enabled = !state.actionInFlight,
                            border = BorderStroke(1.dp, PosBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PosInk),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("reset_preview_data_button"),
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Atur Ulang Data Simulasi")
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onEnableCloudMode,
                            enabled = !state.actionInFlight,
                            colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("enable_cloud_mode_button"),
                        ) {
                            Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Hubungkan ke Cloud")
                        }
                    }
                }
            }

            // Audit Trail — Exact title preserved per test contract
            item {
                PosSection(
                    showTopDivider = true,
                    showBottomDivider = false,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        "Audit Log Aktivitas Sensitif (${state.auditLogs.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = PosInk,
                    )
                }
            }

            items(state.auditLogs.take(20), key = { it.id }) { log ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PosSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${Formatters.formatAuditAction(log.action)} • ${Formatters.formatEntityType(log.entityType)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = PosInk,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            Formatters.formatDisplayTimestamp(log.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = PosMuted,
                        )
                    }
                    if (log.newValueSummary.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(log.newValueSummary, style = MaterialTheme.typography.bodySmall, color = PosInkSecondary)
                    }
                }
                PosHairlineDivider(startIndent = 16.dp)
            }
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            containerColor = PosSurface,
            shape = MaterialTheme.shapes.large,
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Atur Ulang Data Simulasi?", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
            text = {
                Text(
                    "Semua transaksi percobaan akan dihapus dan data dikembalikan ke contoh awal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetPreviewData()
                        showResetConfirmDialog = false
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PosAccent, contentColor = PosSurface),
                    modifier = Modifier.testTag("confirm_reset_preview_button"),
                ) { Text("Atur Ulang") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) { Text("Batal", color = PosInk) }
            },
        )
    }
}

@Composable
private fun ReportLedgerRow(
    label: String,
    amount: BigDecimal,
    bold: Boolean = false,
    valueColor: Color = PosInk,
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
            color = PosInk,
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Download,
            contentDescription = null,
            tint = PosInkSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = PosInk,
        )
    }
}
