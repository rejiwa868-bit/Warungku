package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.domain.UserRole
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.BadgeTone
import com.example.ui.components.ErpMarginStructureGauge
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FinexyBentoCard
import com.example.ui.components.FinexyChartColumn
import com.example.ui.components.FinexyCoralHeroCard
import com.example.ui.components.FinexyProfitLossHatchedChart
import com.example.ui.components.FinexySectionHeader
import com.example.ui.components.FinexyTableHeaderBar
import com.example.ui.components.FinexyTableHeaderText
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.PeriodFilterRow
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StatusBadge
import com.example.ui.components.toneForProfit
import com.example.ui.state.ReportPeriod
import com.example.ui.state.WarungUiState
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralBorder
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyGreenText
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyRedText
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.TableHeaderStyle
import com.example.ui.theme.bentoStaggeredReveal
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

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("reports_list"),
    ) {
        item {
            FinexySectionHeader(
                title = "Laporan Keuangan & Ekspor",
                subtitle = "Ringkasan untung rugi, kas & ekspor",
            )
            Spacer(Modifier.height(8.dp))
            PeriodFilterRow(selected = state.selectedPeriod, onSelect = onSelectPeriod)
        }

        if (report != null) {
            item {
                FinexyCoralHeroCard(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.bentoStaggeredReveal(0),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("RINGKASAN USAHA", style = TableHeaderStyle, color = Color.White.copy(alpha = 0.85f))
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (report.cogsIsEstimated) "Perkiraan Laba Bersih" else "Laba Bersih Usaha",
                                style = MaterialTheme.typography.titleMedium,
                                color = FinexyWhite,
                            )
                            Text(
                                "${Formatters.formatDisplayDate(report.startDate)} – ${Formatters.formatDisplayDate(report.endDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMono,
                                color = Color.White.copy(alpha = 0.82f),
                            )
                        }
                        StatusBadge(
                            text = if (report.cogsIsEstimated) "Perkiraan" else "Tercatat Pasti",
                            tone = if (report.cogsIsEstimated) BadgeTone.WARNING else BadgeTone.SUCCESS,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    AnimatedRupiahText(
                        amount = report.operatingProfit,
                        color = FinexyWhite,
                        large = true,
                    )
                }
            }

            item {
                FinexyProfitLossHatchedChart(
                    title = "Ringkasan Penjualan & Biaya",
                    subtitle = "Penjualan, modal bahan, biaya & laba",
                    columns = listOf(
                        FinexyChartColumn("Jual", report.netSales, report.cogsTotal),
                        FinexyChartColumn("Modal", report.cogsTotal, report.operatingExpenses),
                        FinexyChartColumn("Laba", report.operatingProfit.abs(), report.discounts),
                        FinexyChartColumn("Kas+", report.cashIn, report.cashOut),
                    ),
                    primaryLegend = "Masuk / Laba",
                    hatchedLegend = "Modal / Biaya",
                )
            }

            item {
                ErpMarginStructureGauge(
                    netSales = report.netSales,
                    cogsTotal = report.cogsTotal,
                    operatingExpenses = report.operatingExpenses,
                    operatingProfit = report.operatingProfit,
                )
            }

            item {
                FinexyBentoCard(frosted = true, contentPadding = PaddingValues(14.dp)) {
                    FinexyTableHeaderBar {
                        FinexyTableHeaderText("Rincian Untung & Rugi", modifier = Modifier.weight(1f))
                        FinexyTableHeaderText("Jumlah (Rp)", textAlign = TextAlign.End)
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp),
                    ) {
                        ReportRow("Penjualan Kotor (${report.txCount} nota, ${report.voidCount} batal)", report.grossSales)
                        ReportRow("Total Diskon", -report.discounts, valueColor = FinexyRedText)
                        ReportRow("Penjualan Bersih", report.netSales, bold = true)
                        ReportRow("Modal Bahan (${report.cogsSourceLabel})", -report.cogsTotal, valueColor = FinexyRedText)
                        ReportRow("Laba Kotor", report.grossProfit, bold = true)
                        ReportRow("Biaya Operasional", -report.operatingExpenses, valueColor = FinexyRedText)
                        HorizontalDivider(color = FinexyBorder)
                        ReportRow(
                            label = if (report.cogsIsEstimated) "Perkiraan Laba Bersih" else "Laba Bersih Usaha",
                            amount = report.operatingProfit,
                            bold = true,
                            valueColor = toneForProfit(report.operatingProfit),
                        )
                    }
                }
            }

            item {
                FinexyBentoCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        KpiMetricCard(
                            title = "Total Kas Masuk",
                            value = Formatters.formatRupiah(report.cashIn),
                            numericAmount = report.cashIn,
                            subtitle = "Penjualan & Modal",
                            accentColor = FinexyGreenText,
                            isPositiveDelta = true,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        KpiMetricCard(
                            title = "Total Kas Keluar",
                            value = Formatters.formatRupiah(report.cashOut),
                            numericAmount = report.cashOut,
                            subtitle = "Biaya, Belanja & Tarik Dana",
                            accentColor = FinexyRedText,
                            isPositiveDelta = false,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }

            item {
                FinexyBentoCard(frosted = true, contentPadding = PaddingValues(14.dp)) {
                    FinexyTableHeaderBar {
                        FinexyTableHeaderText("Pergerakan Uang Kas", modifier = Modifier.weight(1f))
                        FinexyTableHeaderText("Jumlah", textAlign = TextAlign.End)
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp),
                    ) {
                        Text(
                            "Uang masuk dan keluar dipisahkan dari hitungan laba agar kondisi kas tetap jelas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinexyMuted,
                        )
                        HorizontalDivider(color = FinexyBorder)
                        ReportRow("Selisih Kas Bersih", report.netCashFlow, bold = true, valueColor = toneForProfit(report.netCashFlow))
                        HorizontalDivider(color = FinexyBorder)
                        ReportRow("Tambah Modal Pemilik (Bukan Penjualan)", report.ownerEquityIn)
                        ReportRow("Tarik Dana Pemilik (Bukan Biaya)", report.ownerDrawOut)
                    }
                }
            }

            // CSV Export Bento Card
            item {
                FinexyBentoCard(contentPadding = PaddingValues(16.dp)) {
                    Text("EKSPOR DATA CSV", style = TableHeaderStyle, color = FinexyCoralMid)
                    Spacer(Modifier.height(2.dp))
                    Text("Ekspor Laporan ke CSV", style = MaterialTheme.typography.titleLarge, color = FinexyCharcoal)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            pendingCsvContent = FinancialEngine.buildSalesCsv(state.sales)
                            csvLauncher.launch("warungku_penjualan_${Formatters.todayJakartaDate()}.csv")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().testTag("export_sales_csv"),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ekspor Laporan Penjualan (CSV)")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            pendingCsvContent = FinancialEngine.buildInventoryCsv(state.ingredients)
                            csvLauncher.launch("warungku_stok_${Formatters.todayJakartaDate()}.csv")
                        },
                        border = BorderStroke(1.dp, FinexyBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = FinexyWhite, contentColor = FinexyCharcoal),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().testTag("export_inventory_csv"),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ekspor Laporan Stok Bahan (CSV)")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            pendingCsvContent = FinancialEngine.buildFinanceSummaryCsv(report, state.expenses, state.cashClosings)
                            csvLauncher.launch("warungku_keuangan_${Formatters.todayJakartaDate()}.csv")
                        },
                        border = BorderStroke(1.dp, FinexyBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = FinexyWhite, contentColor = FinexyCharcoal),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().testTag("export_finance_csv"),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ekspor Laba Rugi & Tutup Kas (CSV)")
                    }
                }
            }
        }

        // Business Profile Settings
        val settings = state.businessSettings
        if (settings != null) {
            item {
                var bizName by remember(settings.businessName) { mutableStateOf(settings.businessName) }
                var bizAddr by remember(settings.businessAddress) { mutableStateOf(settings.businessAddress) }
                FinexyBentoCard(contentPadding = PaddingValues(16.dp)) {
                    Text("PROFIL USAHA", style = TableHeaderStyle, color = FinexyCoralMid)
                    Spacer(Modifier.height(2.dp))
                    Text("Profil Warung (${settings.timezone} • ${settings.currency})", style = MaterialTheme.typography.titleLarge, color = FinexyCharcoal)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = bizName, onValueChange = { bizName = it }, label = { Text("Nama Warung") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = bizAddr, onValueChange = { bizAddr = it }, label = { Text("Alamat Warung") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onUpdateBusinessSettings(bizName, bizAddr, settings.autoDeductRecipeStock) },
                        enabled = bizName.isNotBlank() && !state.actionInFlight,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                        modifier = Modifier.align(Alignment.End),
                    ) { Text("Simpan Profil") }
                }
            }
        }

        // App Mode & Preview Controls
        item {
            FinexyBentoCard(frosted = true, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Mode Data Aplikasi", style = MaterialTheme.typography.titleLarge, color = FinexyCharcoal)
                    StatusBadge(
                        text = if (state.isPreviewMode) "Preview Lokal" else "Cloud Supabase",
                        tone = if (state.isPreviewMode) BadgeTone.EXECUTIVE else BadgeTone.SUCCESS,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (state.isPreviewMode) {
                        "Menu, transaksi kasir, stok, dan keuangan tersimpan langsung di perangkat untuk uji coba cepat tanpa login."
                    } else {
                        "Terhubung ke akun cloud (${state.cloudEmail})."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = FinexyMuted,
                )
                if (state.isPreviewMode) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showResetConfirmDialog = true },
                        enabled = !state.actionInFlight,
                        border = BorderStroke(1.dp, FinexyCoralBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = FinexyCoralSoft, contentColor = FinexyCoralMid),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().testTag("reset_preview_data_button"),
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Data Preview ke Awal")
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onEnableCloudMode,
                        enabled = !state.actionInFlight,
                        colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().testTag("enable_cloud_mode_button"),
                    ) {
                        Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Aktifkan Mode Cloud Supabase")
                    }
                }
            }
        }

        // Audit Trail
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Security, contentDescription = null, tint = FinexyCoralMid, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Audit Log Aktivitas Sensitif (${state.auditLogs.size})", style = MaterialTheme.typography.titleMedium, color = FinexyCharcoal)
            }
        }

        items(state.auditLogs.take(20), key = { it.id }) { log ->
            FinexyBentoCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(FinexyCoralMid),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("${log.action} (${log.entityType})", style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                    }
                    Text(
                        Formatters.formatDisplayTimestamp(log.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMono,
                        color = FinexyMuted,
                    )
                }
                if (log.newValueSummary.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(log.newValueSummary, style = MaterialTheme.typography.bodySmall, color = FinexyMuted)
                }
            }
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            containerColor = FinexyWhite,
            shape = MaterialTheme.shapes.large,
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset Data Preview?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "Semua transaksi percobaan yang Anda buat di mode preview akan dihapus dan dikembalikan ke dataset contoh awal.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetPreviewData()
                        showResetConfirmDialog = false
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyCoralMid),
                    modifier = Modifier.testTag("confirm_reset_preview_button"),
                ) { Text("Reset Sekarang") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun ReportRow(
    label: String,
    amount: BigDecimal,
    bold: Boolean = false,
    valueColor: Color = FinexyCharcoal,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = FinexyCharcoal,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        RupiahAmountText(amount = amount, color = valueColor)
    }
}
