package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.core.ValidationResult
import com.example.domain.AccountType
import com.example.domain.AccountingType
import com.example.domain.CashAccountBalance
import com.example.domain.CashClosing
import com.example.domain.CashTransaction
import com.example.domain.ExpenseCategory
import com.example.domain.ExpenseRecord
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.HeroBannerCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosSection
import com.example.ui.components.PosSectionHeader
import com.example.ui.components.PosUnderlineTabs
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StatusBadge
import com.example.ui.components.WarungCard
import com.example.ui.components.WarungSubtleCard
import com.example.ui.state.WarungAction
import com.example.ui.state.rememberWarungSlice
import com.example.ui.state.rememberWarungStore
import com.example.ui.swiftui.BentoEqualRow
import com.example.ui.swiftui.BentoHeroCard
import com.example.ui.swiftui.BentoStatTile
import com.example.ui.swiftui.BentoTone
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftChip
import com.example.ui.swiftui.SwiftPickerRow
import com.example.ui.swiftui.SwiftPickerSheet
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftSheet
import com.example.ui.swiftui.SwiftTextField
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.core.CateringEngine
import com.example.domain.BusinessUnit
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderStatus
import com.example.domain.ExpenseScope
import com.example.ui.theme.warungStrokes
import java.math.BigDecimal

@Composable
fun FinanceScreen() {
    val store = rememberWarungStore()
    val colors = MaterialTheme.warungColors

    val ops = rememberWarungSlice { it.operations }
    val catalog = rememberWarungSlice { it.catalog }
    val catering = rememberWarungSlice { it.catering }
    val feedback = rememberWarungSlice { it.feedback }

    if (feedback.isDataLoading && ops.accountBalances.isEmpty()) {
        LoadingStateView("Membuka catatan uang warung...")
        return
    }
    if (feedback.dataError != null && ops.accountBalances.isEmpty()) {
        ErrorStateView(feedback.dataError, onRetry = { store.send(WarungAction.System.RefreshAll) })
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Uang Warung", "Keluar & Modal", "Hitung Laci")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        PosUnderlineTabs(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            tabTag = { idx -> "fin_tab_$idx" },
        )

        when (selectedTab) {
            0 -> AccountsAndLedgerTab(
                accountBalances = ops.accountBalances,
                cashTransactions = ops.cashTransactions,
                cateringReceivable = remember(catering.orders, catering.payments) {
                    val byOrder = catering.payments.groupBy { it.cateringOrderId }
                    catering.orders.filter { it.orderStatus != CateringOrderStatus.CANCELLED }
                        .fold(BigDecimal.ZERO) { acc, o ->
                            acc + CateringEngine.calculatePaymentSummary(o.grandTotal, byOrder[o.id].orEmpty(), o.eventDate, orderStatus = o.orderStatus).remaining
                        }
                },
            )
            1 -> ExpensesAndEquityTab(
                expenses = ops.expenses,
                expenseCategories = catalog.expenseCategories,
                accountBalances = ops.accountBalances,
                cateringOrders = catering.orders.filter { it.orderStatus.isActiveOrder },
                onPostExpense = { action -> store.send(action) },
            )
            2 -> CashClosingTab(
                accountBalances = ops.accountBalances,
                cashClosings = ops.cashClosings,
                actionInFlight = feedback.actionInFlight,
                onCloseCashDay = { action -> store.send(action) },
            )
        }
    }
}

@Composable
private fun AccountsAndLedgerTab(
    accountBalances: List<CashAccountBalance>,
    cashTransactions: List<CashTransaction>,
    cateringReceivable: BigDecimal,
) {
    val colors = MaterialTheme.warungColors
    val totalTreasury = remember(accountBalances) {
        accountBalances.fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    }

    val layout = MaterialTheme.warungLayout
    LazyColumn(
        contentPadding = PaddingValues(top = layout.itemSpacing, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(layout.itemSpacing),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            BentoHeroCard(
                modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                tone = BentoTone.HERO,
                contentPadding = PaddingValues(layout.cardPadding),
            ) {
                Text(
                    text = "Semua Uang di Warung",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                )
                Spacer(Modifier.height(2.dp))
                AnimatedRupiahText(
                    amount = totalTreasury,
                    color = colors.ink,
                    hero = true,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Catatan gabungan Uang Cash, Qris & Transfer",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
                if (cateringReceivable > BigDecimal.ZERO) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Piutang Catering belum lunas: ${Formatters.formatRupiah(cateringReceivable)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.warningDark,
                    )
                }
            }
        }

        if (accountBalances.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accountBalances.chunked(2).forEach { rowAccounts ->
                        BentoEqualRow(spacing = 8.dp) {
                            rowAccounts.forEach { acc ->
                                val (icon, tone, subtitle) = when (acc.accountType) {
                                    AccountType.CASH -> Triple(Icons.Outlined.Payments, BentoTone.NEUTRAL, "Kas di laci")
                                    AccountType.BANK -> Triple(Icons.Outlined.AccountBalance, BentoTone.POSITIVE, "Rekening transfer")
                                    AccountType.QRIS_CLEARING -> Triple(Icons.Outlined.QrCode2, BentoTone.INFO, "Saldo Qris")
                                }
                                BentoStatTile(
                                    title = acc.name,
                                    value = Formatters.formatRupiah(acc.currentBalance),
                                    subtitle = subtitle,
                                    icon = icon,
                                    tone = tone,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowAccounts.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        item {
            PosSection(
                contentPadding = PaddingValues(layout.cardPadding),
            ) {
                PosSectionHeader(
                    title = "Catatan Uang Masuk & Keluar",
                    subtitle = "Keluar masuk uang tiap tempat",
                )
                Spacer(Modifier.height(10.dp))
                if (cashTransactions.isEmpty()) {
                    Text(
                        text = "Semua jualan, belanja, pengeluaran warung, dan Qris akan tercatat di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    cashTransactions.forEachIndexed { idx, tx ->
                        val isPositive = tx.amount >= BigDecimal.ZERO
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.note.ifBlank { Formatters.formatTransactionType(tx.transactionType) }, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                Text(
                                    "${Formatters.formatDisplayDate(tx.transactionDate)} • ${Formatters.formatTransactionType(tx.transactionType)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            RupiahAmountText(
                                amount = tx.amount,
                                color = if (isPositive) colors.positive else colors.negative,
                            )
                        }
                        if (idx < cashTransactions.lastIndex) {
                            PosHairlineDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpensesAndEquityTab(
    expenses: List<ExpenseRecord>,
    expenseCategories: List<ExpenseCategory>,
    accountBalances: List<CashAccountBalance>,
    cateringOrders: List<CateringOrder>,
    onPostExpense: (WarungAction.Finance.PostExpense) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var showAddDialog by remember { mutableStateOf(false) }
    val catMap = remember(expenseCategories) { expenseCategories.associateBy { it.id } }

    val layout = MaterialTheme.warungLayout
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = layout.screenHorizontalPadding, vertical = layout.itemSpacing),
        ) {
            PosSectionHeader(
                title = "Uang Keluar & Modal",
                subtitle = "Pengeluaran harian, tambah modal & ambil uang",
                trailing = {
                    SwiftButton(
                        label = "Catat",
                        icon = Icons.Outlined.Add,
                        style = SwiftButtonStyle.PRIMARY,
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_expense_button"),
                    )
                },
            )
        }
        HorizontalDivider(thickness = MaterialTheme.warungStrokes.hairline, color = colors.border)

        if (expenses.isEmpty()) {
            EmptyStateView(
                title = "Belum Ada Catatan Uang Keluar",
                description = "Catat pengeluaran gas, listrik, gaji, tambah modal, atau ambil uang di sini.",
                icon = Icons.Outlined.Receipt,
                actionLabel = "Catat Sekarang",
                onAction = { showAddDialog = true },
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = layout.screenHorizontalPadding, vertical = layout.itemSpacing),
                verticalArrangement = Arrangement.spacedBy(layout.itemSpacing),
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvas),
            ) {
                items(expenses, key = { it.id }, contentType = { "expense_card" }) { exp ->
                    val cat = catMap[exp.categoryId]
                    val isEquityIn = cat?.accountingType == AccountingType.OWNER_EQUITY
                    WarungCard(contentPadding = PaddingValues(layout.cardPaddingCompact)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        cat?.name ?: "Kategori",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.ink,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    StatusBadge(
                                        text = cat?.accountingType?.label ?: "Pengeluaran",
                                        tone = when (cat?.accountingType) {
                                            AccountingType.OWNER_EQUITY -> BadgeTone.SUCCESS
                                            AccountingType.OWNER_DRAW -> BadgeTone.WARNING
                                            else -> BadgeTone.NEUTRAL
                                        },
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "${Formatters.formatDisplayDate(exp.expenseDate)} • ${exp.note.ifBlank { Formatters.formatPaymentMethodLabel(exp.paymentMethod) }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            RupiahAmountText(
                                amount = exp.amount,
                                color = if (isEquityIn) colors.positive else colors.negative,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        NewExpenseDialog(
            expenseCategories = expenseCategories,
            accountBalances = accountBalances,
            cateringOrders = cateringOrders,
            onDismiss = { showAddDialog = false },
            onConfirm = { action ->
                onPostExpense(action)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewExpenseDialog(
    expenseCategories: List<ExpenseCategory>,
    accountBalances: List<CashAccountBalance>,
    cateringOrders: List<CateringOrder>,
    onDismiss: () -> Unit,
    onConfirm: (WarungAction.Finance.PostExpense) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var selectedCat by remember { mutableStateOf(expenseCategories.firstOrNull()) }
    var catExpanded by remember { mutableStateOf(false) }
    var amountInput by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("cash") }
    var selectedAccId by remember { mutableStateOf(accountBalances.firstOrNull()?.accountId.orEmpty()) }
    var selectedUnit by remember { mutableStateOf(BusinessUnit.WARUNG) }
    var selectedOrderId by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) receiptUri = uri.toString() },
    )

    val amount = amountInput.toBigDecimalOrNull() ?: BigDecimal.ZERO

    SwiftSheet(
        title = "Catat Uang Keluar / Modal",
        onDismiss = onDismiss,
        trailingLabel = "Simpan",
        trailingEnabled = selectedCat != null && amount > BigDecimal.ZERO,
        trailingTag = "confirm_expense_button",
        onTrailingClick = {
            val cat = selectedCat ?: return@SwiftSheet
            val scope = when (selectedUnit) {
                BusinessUnit.CATERING -> ExpenseScope.DIRECT
                BusinessUnit.SHARED -> ExpenseScope.SHARED
                BusinessUnit.WARUNG -> ExpenseScope.GENERAL
            }
            onConfirm(
                WarungAction.Finance.PostExpense(
                    categoryId = cat.id,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    cashAccountId = selectedAccId,
                    note = note,
                    receiptUrl = receiptUri,
                    businessUnit = selectedUnit,
                    cateringOrderId = if (selectedUnit == BusinessUnit.CATERING) selectedOrderId else null,
                    expenseScope = scope,
                ),
            )
        },
    ) {
        Text("Unit Usaha:", style = MaterialTheme.typography.labelMedium, color = colors.ink)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BusinessUnit.entries.forEach { unit ->
                SwiftChip(
                    label = unit.label,
                    selected = selectedUnit == unit,
                    onClick = {
                        selectedUnit = unit
                        if (unit != BusinessUnit.CATERING) selectedOrderId = null
                    },
                )
            }
        }
        if (selectedUnit == BusinessUnit.CATERING && cateringOrders.isNotEmpty()) {
            Text("Kaitkan Order Catering (opsional):", style = MaterialTheme.typography.labelSmall, color = colors.muted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                cateringOrders.forEach { o ->
                    SwiftChip(
                        label = o.orderNumber,
                        selected = selectedOrderId == o.id,
                        onClick = { selectedOrderId = if (selectedOrderId == o.id) null else o.id },
                    )
                }
            }
        }
        SwiftSection {
            SwiftPickerRow(
                label = "Untuk Apa",
                selectedValue = selectedCat?.name ?: "Pilih Jenis",
                onClick = { catExpanded = true },
            )
        }
        SwiftTextField(
            value = amountInput,
            onValueChange = { amountInput = it.filter { c -> c.isDigit() } },
            label = "Jumlah Uang (Rp)",
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            inputTag = "expense_amount_input",
        )
        Text("Cara Bayar:", style = MaterialTheme.typography.labelMedium, color = colors.ink)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SwiftChip(label = "Uang Cash", selected = paymentMethod == "cash", onClick = { paymentMethod = "cash" })
            SwiftChip(label = "Transfer", selected = paymentMethod == "transfer", onClick = { paymentMethod = "transfer" })
            SwiftChip(label = "Bon", selected = paymentMethod == "payable", onClick = { paymentMethod = "payable" })
        }
        if (paymentMethod != "payable") {
            Text("Ambil / Masuk Uang dari:", style = MaterialTheme.typography.labelMedium, color = colors.ink)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                accountBalances.forEach { acc ->
                    SwiftChip(
                        label = acc.name,
                        selected = selectedAccId == acc.accountId,
                        onClick = { selectedAccId = acc.accountId },
                    )
                }
            }
        }
        SwiftTextField(
            value = note,
            onValueChange = { note = it },
            label = "Keterangan",
            placeholder = "Tulis keterangan...",
            singleLine = false,
            minLines = 2,
            inputTag = "expense_note_input",
        )
        SwiftButton(
            label = if (receiptUri == null) "Lampirkan Foto Nota (Opsional)" else "Foto Nota Terlampir",
            icon = Icons.Outlined.AttachFile,
            style = SwiftButtonStyle.SECONDARY,
            fullWidth = true,
            onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
    }

    if (catExpanded) {
        SwiftPickerSheet(
            title = "Pilih Jenis Pengeluaran",
            options = expenseCategories,
            selectedOption = selectedCat,
            labelOf = { it.name },
            subtitleOf = { it.accountingType.label },
            onSelect = { selectedCat = it },
            onDismiss = { catExpanded = false },
        )
    }
}

@Composable
private fun CashClosingTab(
    accountBalances: List<CashAccountBalance>,
    cashClosings: List<CashClosing>,
    actionInFlight: Boolean,
    onCloseCashDay: (WarungAction.Finance.CloseCashDay) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val today = remember { Formatters.todayJakartaDate() }
    val alreadyClosedToday = cashClosings.any { it.businessDate == today }
    val cashAccount = accountBalances.firstOrNull { it.accountType == AccountType.CASH }
    val expectedCash = cashAccount?.currentBalance ?: BigDecimal.ZERO

    val actualInputs = remember(accountBalances) {
        mutableStateMapOf<String, String>().apply {
            accountBalances.forEach { acc ->
                put(acc.accountId, acc.currentBalance.setScale(0).toPlainString())
            }
        }
    }
    var closingNote by remember { mutableStateOf("") }

    val actualCashVal = cashAccount?.let { actualInputs[it.accountId]?.toBigDecimalOrNull() } ?: BigDecimal.ZERO
    val (diff, validation) = FinancialEngine.calculateCashClosingDifference(expectedCash, actualCashVal, closingNote)

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        item {
            PosSection(contentPadding = PaddingValues(14.dp)) {
                Text(
                    "Hitung Laci Kas • ${Formatters.formatDisplayDate(today)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink,
                )
                Spacer(Modifier.height(6.dp))
                if (alreadyClosedToday) {
                    StatusBadge(text = "Hitungan laci hari ini sudah disimpan", tone = BadgeTone.SUCCESS)
                } else {
                    Text(
                        "Hitung uang asli di laci lalu cocokkan dengan catatan aplikasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                    Spacer(Modifier.height(14.dp))
                    accountBalances.forEach { acc ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(acc.name, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                            Text(
                                "Catatan: ${Formatters.formatRupiah(acc.currentBalance)}",
                                style = MoneySmallStyle,
                                color = colors.muted,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        SwiftTextField(
                            value = actualInputs[acc.accountId].orEmpty(),
                            onValueChange = { raw -> actualInputs[acc.accountId] = raw.filter { c -> c.isDigit() } },
                            label = "Uang Asli ${acc.name} (Rp)",
                            placeholder = "0",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            inputTag = "closing_actual_${acc.accountType.apiValue}",
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    WarungSubtleCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Beda Uang Cash", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                            RupiahAmountText(
                                amount = diff,
                                color = if (diff.compareTo(BigDecimal.ZERO) == 0) colors.positive else colors.negative,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    SwiftTextField(
                        value = closingNote,
                        onValueChange = { closingNote = it },
                        label = if (diff.compareTo(BigDecimal.ZERO) != 0) "Alasan Kenapa Beda (Wajib)" else "Catatan Hitung Laci (Opsional)",
                        placeholder = "Tulis catatan...",
                        singleLine = false,
                        minLines = 2,
                        inputTag = "closing_note_input",
                    )

                    if (validation is ValidationResult.Invalid) {
                        Spacer(Modifier.height(6.dp))
                        Text(validation.reason, color = colors.negative, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(14.dp))
                    SwiftButton(
                        label = "Simpan Hitungan Laci",
                        style = SwiftButtonStyle.PRIMARY,
                        enabled = !actionInFlight && validation is ValidationResult.Valid,
                        fullWidth = true,
                        onClick = {
                            val map = accountBalances.associate { acc ->
                                acc.accountId to (actualInputs[acc.accountId]?.toBigDecimalOrNull() ?: acc.currentBalance)
                            }
                            onCloseCashDay(
                                WarungAction.Finance.CloseCashDay(
                                    expectedCash = expectedCash,
                                    actualBalances = map,
                                    actualCashInput = actualCashVal,
                                    note = closingNote,
                                ),
                            )
                        },
                        modifier = Modifier.testTag("confirm_cash_closing_button"),
                    )
                }
            }
        }

        if (cashClosings.isNotEmpty()) {
            item {
                PosSection(contentPadding = PaddingValues(14.dp)) {
                    PosSectionHeader(title = "Riwayat Hitung Laci")
                    Spacer(Modifier.height(6.dp))
                    cashClosings.forEachIndexed { idx, cl ->
                        val hasDiff = cl.difference.compareTo(BigDecimal.ZERO) != 0
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(Formatters.formatDisplayDate(cl.businessDate), style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                StatusBadge(
                                    text = if (hasDiff) "Beda ${Formatters.formatRupiah(cl.difference)}" else "Pas",
                                    tone = if (hasDiff) BadgeTone.WARNING else BadgeTone.SUCCESS,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Catatan ${Formatters.formatRupiah(cl.expectedCash)} • Uang Asli ${Formatters.formatRupiah(cl.actualCash)}",
                                style = MoneySmallStyle,
                                color = colors.muted,
                            )
                            if (cl.note.isNotBlank()) {
                                Text("Catatan: ${cl.note}", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                            }
                        }
                        if (idx < cashClosings.lastIndex) PosHairlineDivider()
                    }
                }
            }
        }
    }
}
