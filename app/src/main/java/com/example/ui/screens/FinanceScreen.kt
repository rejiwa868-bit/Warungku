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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftSheet
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.ui.theme.warungStrokes
import java.math.BigDecimal

@Composable
fun FinanceScreen() {
    val store = rememberWarungStore()
    val colors = MaterialTheme.warungColors

    val ops = rememberWarungSlice { it.operations }
    val catalog = rememberWarungSlice { it.catalog }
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
            )
            1 -> ExpensesAndEquityTab(
                expenses = ops.expenses,
                expenseCategories = catalog.expenseCategories,
                accountBalances = ops.accountBalances,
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
            HeroBannerCard(
                modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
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

                Spacer(Modifier.height(14.dp))
                PosHairlineDivider()
                Spacer(Modifier.height(4.dp))
                accountBalances.forEachIndexed { idx, acc ->
                    val (icon, tint) = when (acc.accountType) {
                        AccountType.CASH -> Icons.Outlined.Payments to colors.inkSecondary
                        AccountType.BANK -> Icons.Outlined.AccountBalance to colors.positive
                        AccountType.QRIS_CLEARING -> Icons.Outlined.QrCode2 to colors.accent
                    }
                    val subtitle = when (acc.accountType) {
                        AccountType.CASH -> "Catatan uang di laci"
                        AccountType.BANK -> "Catatan uang transfer"
                        AccountType.QRIS_CLEARING -> "Catatan uang Qris"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.name, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                            )
                        }
                        RupiahAmountText(acc.currentBalance, color = colors.ink)
                    }
                    if (idx < accountBalances.lastIndex) PosHairlineDivider()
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
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_expense_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Catat")
                    }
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
            onDismiss = { showAddDialog = false },
            onConfirm = { action ->
                onPostExpense(action)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NewExpenseDialog(
    expenseCategories: List<ExpenseCategory>,
    accountBalances: List<CashAccountBalance>,
    onDismiss: () -> Unit,
    onConfirm: (WarungAction.Finance.PostExpense) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var selectedCat by remember { mutableStateOf(expenseCategories.firstOrNull()) }
    var catExpanded by remember { mutableStateOf(false) }
    var amountInput by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("cash") }
    var selectedAccId by remember { mutableStateOf(accountBalances.firstOrNull()?.accountId.orEmpty()) }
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
            onConfirm(
                WarungAction.Finance.PostExpense(
                    categoryId = cat.id,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    cashAccountId = selectedAccId,
                    note = note,
                    receiptUrl = receiptUri,
                ),
            )
        },
    ) {
        ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
            OutlinedTextField(
                value = selectedCat?.name ?: "Pilih Jenis",
                onValueChange = {},
                readOnly = true,
                label = { Text("Untuk Apa") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                expenseCategories.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text("${cat.name} (${cat.accountingType.label})") },
                        onClick = { selectedCat = cat; catExpanded = false },
                    )
                }
            }
        }
        OutlinedTextField(
            value = amountInput,
            onValueChange = { amountInput = it.filter { c -> c.isDigit() } },
            label = { Text("Jumlah Uang (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_amount_input"),
        )
        Text("Cara Bayar:", style = MaterialTheme.typography.labelMedium, color = colors.ink)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(selected = paymentMethod == "cash", onClick = { paymentMethod = "cash" }, shape = RoundedCornerShape(8.dp), label = { Text("Uang Cash") })
            FilterChip(selected = paymentMethod == "transfer", onClick = { paymentMethod = "transfer" }, shape = RoundedCornerShape(8.dp), label = { Text("Transfer") })
            FilterChip(selected = paymentMethod == "payable", onClick = { paymentMethod = "payable" }, shape = RoundedCornerShape(8.dp), label = { Text("Bon") })
        }
        if (paymentMethod != "payable") {
            Text("Ambil / Masuk Uang dari:", style = MaterialTheme.typography.labelMedium, color = colors.ink)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                accountBalances.forEach { acc ->
                    FilterChip(
                        selected = selectedAccId == acc.accountId,
                        onClick = { selectedAccId = acc.accountId },
                        shape = RoundedCornerShape(8.dp),
                        label = { Text(acc.name) },
                    )
                }
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Keterangan") },
            singleLine = false,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_note_input"),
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
                        OutlinedTextField(
                            value = actualInputs[acc.accountId].orEmpty(),
                            onValueChange = { raw -> actualInputs[acc.accountId] = raw.filter { c -> c.isDigit() } },
                            label = { Text("Uang Asli ${acc.name} (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("closing_actual_${acc.accountType.apiValue}"),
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

                    OutlinedTextField(
                        value = closingNote,
                        onValueChange = { closingNote = it },
                        label = {
                            Text(if (diff.compareTo(BigDecimal.ZERO) != 0) "Alasan Kenapa Beda (Wajib)" else "Catatan Hitung Laci (Opsional)")
                        },
                        singleLine = false,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("closing_note_input"),
                    )

                    if (validation is ValidationResult.Invalid) {
                        Spacer(Modifier.height(6.dp))
                        Text(validation.reason, color = colors.negative, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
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
                        enabled = !actionInFlight && validation is ValidationResult.Valid,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_cash_closing_button"),
                    ) {
                        Text("Simpan Hitungan Laci", fontWeight = FontWeight.SemiBold)
                    }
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
