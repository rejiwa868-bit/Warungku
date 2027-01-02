package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCcw
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.ui.components.WarungLogoBadge
import com.example.ui.components.WarungSubtleCard
import com.example.ui.components.computePaymentMix
import com.example.ui.components.toneForProfit
import com.example.ui.state.WarungAction
import com.example.ui.state.rememberWarungSlice
import com.example.ui.state.rememberWarungStore
import com.example.ui.swiftui.BentoGridRow
import com.example.ui.swiftui.BentoHeroCard
import com.example.ui.swiftui.BentoStatTile
import com.example.ui.swiftui.BentoTone
import com.example.ui.swiftui.HStack
import com.example.ui.swiftui.SwiftAlert
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftChip
import com.example.ui.swiftui.SwiftDisclosureRow
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftSearchField
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftSegmentedPicker
import com.example.ui.swiftui.SwiftTextField
import com.example.ui.swiftui.VStack
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.core.CateringEngine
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
    val catering = rememberWarungSlice { it.catering }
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

    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    val backupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            val json = pendingBackupJson
            if (uri != null && json != null) {
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(uri)?.use { stream ->
                                stream.write(json.toByteArray(Charsets.UTF_8))
                            }
                        }
                    }.onSuccess {
                        store.send(WarungAction.System.NotifyUser("Cadangan data JSON berhasil diunduh."))
                    }.onFailure { e ->
                        store.send(WarungAction.System.NotifyUser("Gagal menyimpan backup: ${e.message}", isError = true))
                    }
                }
            }
        },
    )

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    runCatching {
                        val json = withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        } ?: throw IllegalStateException("File kosong atau tidak dapat dibaca.")
                        store.send(WarungAction.System.ImportBackupJson(json))
                    }.onFailure { e ->
                        store.send(WarungAction.System.NotifyUser("Gagal membaca file backup: ${e.message}", isError = true))
                    }
                }
            }
        },
    )

    val report = reports.periodReport ?: reports.todayReport
    val periodPaymentMix = remember(ops.sales, report?.startDate, report?.endDate) {
        computePaymentMix(ops.sales, startDate = report?.startDate, endDate = report?.endDate)
    }
    var auditQuery by remember { mutableStateOf("") }
    var auditCategory by remember { mutableStateOf("Semua") }
    val auditCategories = remember { listOf("Semua", "Penjualan", "Catering", "Stok", "Keuangan", "Menu") }
    val recentAuditLogs = remember(ops.auditLogs, auditQuery, auditCategory) {
        val q = auditQuery.trim().lowercase()
        ops.auditLogs.filter { log ->
            val entity = log.entityType.lowercase()
            val action = log.action.lowercase()
            val matchesCat = when (auditCategory) {
                "Penjualan" -> entity.contains("sale") || action.contains("sale")
                "Catering" -> entity.contains("catering") || entity.contains("customer") || entity.contains("delivery") || entity.contains("production") || action.contains("catering")
                "Stok" -> entity.contains("ingredient") || entity.contains("stock") || entity.contains("purchase")
                "Keuangan" -> entity.contains("expense") || entity.contains("cash") || entity.contains("closing") || entity.contains("settlement")
                "Menu" -> entity.contains("menu") || entity.contains("recipe") || entity.contains("package")
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                log.action.lowercase().contains(q) ||
                log.entityType.lowercase().contains(q) ||
                log.newValueSummary.lowercase().contains(q)
            matchesCat && matchesQuery
        }.take(50)
    }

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
                    val profitTone = if (report.operatingProfit >= BigDecimal.ZERO) BentoTone.POSITIVE else BentoTone.NEGATIVE
                    BentoHeroCard(
                        modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                        tone = profitTone,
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
                    Column(
                        modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BentoGridRow(
                            spacing = 8.dp,
                            leftWeight = 1.15f,
                            rightWeight = 1f,
                            left = { mod ->
                                BentoStatTile(
                                    title = "Jualan Bersih",
                                    value = Formatters.formatRupiah(report.netSales),
                                    subtitle = "${report.txCount} nota sah",
                                    tone = BentoTone.ACCENT,
                                    modifier = mod,
                                )
                            },
                            right = { mod ->
                                BentoStatTile(
                                    title = "Modal Masak",
                                    value = Formatters.formatRupiah(report.cogsTotal),
                                    subtitle = report.cogsSourceLabel,
                                    tone = BentoTone.WARNING,
                                    modifier = mod,
                                )
                            },
                        )
                        BentoGridRow(
                            spacing = 8.dp,
                            leftWeight = 1f,
                            rightWeight = 1.15f,
                            left = { mod ->
                                BentoStatTile(
                                    title = "Untung Awal",
                                    value = Formatters.formatRupiah(report.grossProfit),
                                    subtitle = "Sebelum beban",
                                    tone = BentoTone.INFO,
                                    modifier = mod,
                                )
                            },
                            right = { mod ->
                                BentoStatTile(
                                    title = "Pengeluaran",
                                    value = Formatters.formatRupiah(report.operatingExpenses),
                                    subtitle = "Biaya operasional",
                                    tone = BentoTone.NEGATIVE,
                                    valueColor = colors.negative,
                                    modifier = mod,
                                )
                            },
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

                val combined = catering.combinedReports[reports.selectedPeriod]
                if (combined != null) {
                    item(key = "combined_business_report") {
                        PosSection(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PosSectionHeader(title = "Laporan Gabungan", subtitle = "Warung + Catering + Biaya Bersama")
                                StatusBadge(
                                    text = combined.profitBasisLabel,
                                    tone = when (combined.profitBasisLabel) {
                                        "Aktual" -> BadgeTone.SUCCESS
                                        "Estimasi" -> BadgeTone.WARNING
                                        else -> BadgeTone.NEUTRAL
                                    },
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            ReportLedgerRow("Omzet Warung Makan", combined.warungNetSales)
                            PosHairlineDivider()
                            ReportLedgerRow("Omzet Catering (Selesai)", combined.cateringRecognizedRevenue)
                            PosHairlineDivider()
                            ReportLedgerRow("DP / Kas Catering Diterima", combined.cateringDpReceived, valueColor = colors.accentDark)
                            PosHairlineDivider()
                            ReportLedgerRow("Piutang Catering Aktif", combined.cateringTotalReceivable, valueColor = colors.warningDark)
                            PosHairlineDivider()
                            ReportLedgerRow("HPP Catering Aktual", -combined.cateringActualHpp, valueColor = colors.negative)
                            PosHairlineDivider()
                            ReportLedgerRow("Biaya Langsung Catering", -combined.cateringDirectExpenses, valueColor = colors.negative)
                            PosHairlineDivider()
                            ReportLedgerRow("Biaya Bersama", -combined.sharedExpenses, valueColor = colors.negative)
                            PosHairlineDivider()
                            ReportLedgerRow(
                                "Laba Operasional Gabungan",
                                combined.combinedOperatingProfit,
                                bold = true,
                                valueColor = toneForProfit(combined.combinedOperatingProfit),
                            )
                        }
                    }
                }

                if (catering.orders.isNotEmpty()) {
                    item(key = "catering_order_profits") {
                        val profits = remember(catering, catalog, ops.expenses) {
                            val payMap = catering.payments.groupBy { it.cateringOrderId }
                            val batchMap = catering.productionBatches.groupBy { it.cateringOrderId }
                            val expMap = ops.expenses.groupBy { it.cateringOrderId }
                            catering.orders.take(10).map { order ->
                                CateringEngine.calculateOrderProfit(
                                    order = order,
                                    payments = payMap[order.id].orEmpty(),
                                    batches = batchMap[order.id].orEmpty(),
                                    expenses = expMap[order.id].orEmpty(),
                                    packages = catering.packages,
                                    menus = catalog.menus,
                                    menuRecipes = catalog.menuRecipes,
                                    recipes = catering.recipes,
                                    ingredients = catalog.ingredients,
                                )
                            }
                        }
                        PosSection(contentPadding = PaddingValues(14.dp)) {
                            PosSectionHeader(title = "Profit per Order Catering", subtitle = "Aktual / Estimasi / Belum Lengkap")
                            Spacer(Modifier.height(8.dp))
                            profits.forEachIndexed { idx, p ->
                                if (idx > 0) PosHairlineDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    VStack(modifier = Modifier.weight(1f)) {
                                        Text(p.eventName, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                                        Text("${p.orderNumber} • ${p.costBasisLabel} (${p.marginPercent.toPlainString()}%)", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                                    }
                                    RupiahAmountText(
                                        amount = p.contributionMargin,
                                        color = toneForProfit(p.contributionMargin),
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SwiftSection(
                        header = "Simpan Catatan (CSV)",
                        modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                    ) {
                        SwiftDisclosureRow(
                            title = "Catatan Jualan (CSV)",
                            icon = Lucide.Download,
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
                            icon = Lucide.Download,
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
                            icon = Lucide.Download,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            WarungLogoBadge(
                                size = 52.dp,
                                modifier = Modifier.testTag("reports_business_logo"),
                            )
                            PosSectionHeader(
                                title = "Info Warung",
                                subtitle = "${settings.timezone} • ${settings.currency}",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SwiftTextField(
                            value = bizName,
                            onValueChange = { bizName = it },
                            label = "Nama Warung",
                            placeholder = "Warung Tiga Siti",
                        )
                        Spacer(Modifier.height(8.dp))
                        SwiftTextField(
                            value = bizAddr,
                            onValueChange = { bizAddr = it },
                            label = "Alamat Warung",
                            placeholder = "Alamat lengkap...",
                        )
                        Spacer(Modifier.height(12.dp))
                        SwiftButton(
                            label = "Simpan Info",
                            style = SwiftButtonStyle.PRIMARY,
                            enabled = bizName.isNotBlank() && !feedback.actionInFlight,
                            onClick = {
                                store.send(
                                    WarungAction.Reports.UpdateBusinessSettings(
                                        name = bizName,
                                        address = bizAddr,
                                        autoDeductRecipeStock = settings.autoDeductRecipeStock,
                                    ),
                                )
                            },
                            modifier = Modifier.align(Alignment.End),
                        )
                    }
                }
            }

            item {
                val themeController = LocalThemeController.current
                SwiftSection(
                    header = "Tampilan Aplikasi",
                    footer = "Tema otomatis tersimpan di HP ini. Anda juga bisa menggantinya cepat lewat ikon bulan/matahari di header atas.",
                    contentPadding = PaddingValues(layout.cardPadding),
                    modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                ) {
                    SwiftSegmentedPicker(
                        options = AppThemeMode.entries.map { it.label },
                        selectedIndex = AppThemeMode.entries.indexOf(themeController.mode).coerceAtLeast(0),
                        onSelect = { idx ->
                            AppThemeMode.entries.getOrNull(idx)?.let(themeController.onModeChange)
                        },
                        optionTag = { idx -> "reports_theme_mode_$idx" },
                    )
                }
            }

            item {
                SwiftSection(
                    header = "Cadangan & Pemulihan Data (Backup)",
                    footer = "Unduh cadangan data lengkap (JSON) ke perangkat Anda untuk keamanan, atau pulihkan data kapan saja dari file JSON cadangan.",
                    contentPadding = PaddingValues(layout.cardPadding),
                    modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                ) {
                    SwiftButton(
                        label = "Unduh Cadangan (Backup JSON)",
                        icon = Lucide.Download,
                        style = SwiftButtonStyle.SECONDARY,
                        enabled = !feedback.actionInFlight,
                        fullWidth = true,
                        onClick = {
                            scope.launch {
                                store.exportBackupJson().onSuccess { json ->
                                    pendingBackupJson = json
                                    backupCreateLauncher.launch("warung_tiga_siti_backup_${Formatters.todayJakartaDate()}.json")
                                }.onFailure { e ->
                                    store.send(WarungAction.System.NotifyUser("Gagal membuat backup: ${e.message}", isError = true))
                                }
                            }
                        },
                        modifier = Modifier.testTag("export_backup_json_btn"),
                    )
                    Spacer(Modifier.height(8.dp))
                    SwiftButton(
                        label = "Pulihkan Data (Restore JSON)",
                        icon = Lucide.RotateCcw,
                        style = SwiftButtonStyle.SECONDARY,
                        enabled = !feedback.actionInFlight,
                        fullWidth = true,
                        onClick = {
                            backupRestoreLauncher.launch("application/json")
                        },
                        modifier = Modifier.testTag("import_backup_json_btn"),
                    )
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
                        icon = Lucide.RotateCcw,
                        style = SwiftButtonStyle.SECONDARY,
                        enabled = !feedback.actionInFlight,
                        fullWidth = true,
                        onClick = { showResetConfirmDialog = true },
                        modifier = Modifier.testTag("reset_preview_data_button"),
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Catatan Perubahan Penting (${recentAuditLogs.size}/${ops.auditLogs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                    )
                    SwiftSearchField(
                        value = auditQuery,
                        onValueChange = { auditQuery = it },
                        placeholder = "Cari riwayat aktivitas...",
                        modifier = Modifier.fillMaxWidth().testTag("audit_search_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        auditCategories.forEach { cat ->
                            SwiftChip(
                                label = cat,
                                selected = auditCategory == cat,
                                onClick = { auditCategory = cat },
                                modifier = Modifier.testTag("audit_filter_${cat.lowercase()}"),
                            )
                        }
                    }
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
            imageVector = Lucide.Download,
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
            imageVector = Lucide.ChevronRight,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}
