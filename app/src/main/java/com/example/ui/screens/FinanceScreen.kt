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
import androidx.compose.material.icons.outlined.SwapHoriz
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
import com.example.domain.UserRole
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosSection
import com.example.ui.components.PosSectionHeader
import com.example.ui.components.PosUnderlineTabs
import com.example.ui.components.RupiahAmountText
import com.example.ui.state.WarungUiState
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.PosBorder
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
fun FinanceScreen(
    state: WarungUiState,
    onPostExpense: (String, BigDecimal, String, String?, String, String?) -> Unit,
    onTransferCash: (String, String, BigDecimal, String) -> Unit,
    onSettleQris: (String, String, BigDecimal, BigDecimal, String, String) -> Unit,
    onCloseCashDay: (BigDecimal, Map<String, BigDecimal>, BigDecimal, String) -> Unit,
    onRetry: () -> Unit,
    onRequestSwitchRole: () -> Unit,
) {
    if (state.activeStaff?.role != UserRole.OWNER) {
        PermissionDeniedView(
            title = "Keuangan & Tutup Kas Khusus Pemilik",
            description = "Staf kasir tidak dapat melihat seluruh saldo atau menutup kas. Silakan ganti ke akun Pemilik.",
            onSwitchRole = onRequestSwitchRole,
        )
        return
    }

    if (state.isDataLoading && state.accountBalances.isEmpty()) {
        LoadingStateView("Menyiapkan saldo kas & mutasi...")
        return
    }
    if (state.dataError != null && state.accountBalances.isEmpty()) {
        ErrorStateView(state.dataError, onRetry = onRetry)
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Saldo", "Biaya", "QRIS", "Tutup Kas")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PosCanvas),
    ) {
        PosUnderlineTabs(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            tabTag = { idx -> "fin_tab_$idx" },
        )

        when (selectedTab) {
            0 -> AccountsAndLedgerTab(state = state, onTransferCash = onTransferCash)
            1 -> ExpensesAndEquityTab(state = state, onPostExpense = onPostExpense)
            2 -> QrisSettlementTab(state = state, onSettleQris = onSettleQris)
            3 -> CashClosingTab(state = state, onCloseCashDay = onCloseCashDay)
        }
    }
}

@Composable
private fun AccountsAndLedgerTab(
    state: WarungUiState,
    onTransferCash: (String, String, BigDecimal, String) -> Unit,
) {
    var showTransferDialog by remember { mutableStateOf(false) }
    val totalTreasury = remember(state.accountBalances) {
        state.accountBalances.fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            PosSection(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
                Text(
                    text = "Total Saldo Usaha",
                    style = MaterialTheme.typography.labelMedium,
                    color = PosInkSecondary,
                )
                Spacer(Modifier.height(4.dp))
                AnimatedRupiahText(
                    amount = totalTreasury,
                    color = PosInk,
                    hero = true,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Gabungan kas tunai laci, rekening bank & QRIS belum cair",
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { showTransferDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_transfer_cash_button"),
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pindah Saldo")
                }

                Spacer(Modifier.height(16.dp))
                PosHairlineDivider()

                state.accountBalances.forEachIndexed { idx, acc ->
                    val icon = when (acc.accountType) {
                        AccountType.CASH -> Icons.Outlined.Payments
                        AccountType.BANK -> Icons.Outlined.AccountBalance
                        AccountType.QRIS_CLEARING -> Icons.Outlined.QrCode2
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(icon, contentDescription = null, tint = PosInkSecondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.name, style = MaterialTheme.typography.titleSmall, color = PosInk)
                            Text(
                                if (acc.accountType == AccountType.QRIS_CLEARING) "Belum cair ke rekening" else acc.accountType.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (acc.accountType == AccountType.QRIS_CLEARING && acc.currentBalance > BigDecimal.ZERO) PosWarning else PosMuted,
                            )
                        }
                        RupiahAmountText(acc.currentBalance, color = PosInk)
                    }
                    if (idx < state.accountBalances.lastIndex) {
                        PosHairlineDivider(startIndent = 34.dp)
                    }
                }
            }
        }

        item {
            PosSection(
                showTopDivider = true,
                contentPadding = PaddingValues(top = 16.dp, bottom = 4.dp),
            ) {
                PosSectionHeader(
                    title = "Mutasi Kas Terbaru",
                    subtitle = "Uang masuk & keluar tiap akun",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(6.dp))
                if (state.cashTransactions.isEmpty()) {
                    EmptyStateView(
                        title = "Belum Ada Mutasi",
                        description = "Semua penjualan, biaya harian, belanja bahan, dan pencairan QRIS akan tercatat di sini.",
                    )
                } else {
                    state.cashTransactions.forEachIndexed { idx, tx ->
                        val isPositive = tx.amount >= BigDecimal.ZERO
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.note.ifBlank { Formatters.formatTransactionType(tx.transactionType) }, style = MaterialTheme.typography.titleSmall, color = PosInk)
                                Text(
                                    "${Formatters.formatDisplayDate(tx.transactionDate)} • ${Formatters.formatTransactionType(tx.transactionType)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PosMuted,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            RupiahAmountText(
                                amount = tx.amount,
                                color = if (isPositive) PosPositive else PosNegative,
                            )
                        }
                        if (idx < state.cashTransactions.lastIndex) {
                            PosHairlineDivider(startIndent = 16.dp)
                        }
                    }
                }
            }
        }
    }

    if (showTransferDialog) {
        TransferCashDialog(
            state = state,
            onDismiss = { showTransferDialog = false },
            onConfirm = { fromId, toId, amount, note ->
                onTransferCash(fromId, toId, amount, note)
                showTransferDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransferCashDialog(
    state: WarungUiState,
    onDismiss: () -> Unit,
    onConfirm: (String, String, BigDecimal, String) -> Unit,
) {
    var fromId by remember { mutableStateOf(state.accountBalances.firstOrNull()?.accountId.orEmpty()) }
    var toId by remember { mutableStateOf(state.accountBalances.getOrNull(2)?.accountId ?: state.accountBalances.lastOrNull()?.accountId.orEmpty()) }
    var amountInput by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val amount = amountInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
    AlertDialog(
        containerColor = PosSurface,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Pindah Saldo Antar Akun", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pindah saldo tidak dihitung sebagai penjualan maupun biaya.", style = MaterialTheme.typography.bodySmall, color = PosMuted)
                Text("Dari Akun:", style = MaterialTheme.typography.labelMedium, color = PosInk)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.accountBalances.forEach { acc ->
                        FilterChip(selected = fromId == acc.accountId, onClick = { fromId = acc.accountId }, shape = RoundedCornerShape(8.dp), label = { Text(acc.name) })
                    }
                }
                Text("Ke Akun:", style = MaterialTheme.typography.labelMedium, color = PosInk)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.accountBalances.forEach { acc ->
                        FilterChip(selected = toId == acc.accountId, onClick = { toId = acc.accountId }, shape = RoundedCornerShape(8.dp), label = { Text(acc.name) })
                    }
                }
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(fromId, toId, amount, note) },
                enabled = fromId.isNotBlank() && toId.isNotBlank() && fromId != toId && amount > BigDecimal.ZERO,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
            ) { Text("Pindahkan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = PosInk) } },
    )
}

@Composable
private fun ExpensesAndEquityTab(
    state: WarungUiState,
    onPostExpense: (String, BigDecimal, String, String?, String, String?) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val catMap = remember(state.expenseCategories) { state.expenseCategories.associateBy { it.id } }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PosSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            PosSectionHeader(
                title = "Biaya & Modal",
                subtitle = "Pengeluaran harian, modal masuk & tarik dana",
                trailing = {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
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
        HorizontalDivider(thickness = 1.dp, color = PosBorder)

        if (state.expenses.isEmpty()) {
            EmptyStateView(
                title = "Belum Ada Catatan Biaya",
                description = "Catat biaya gas, listrik, gaji, modal masuk, atau ambil dana pemilik.",
                icon = Icons.Outlined.Receipt,
                actionLabel = "Catat Sekarang",
                onAction = { showAddDialog = true },
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(PosSurface),
            ) {
                items(state.expenses, key = { it.id }) { exp ->
                    val cat = catMap[exp.categoryId]
                    val isEquityIn = cat?.accountingType == AccountingType.OWNER_EQUITY
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat?.name ?: "Kategori", style = MaterialTheme.typography.titleSmall, color = PosInk)
                            Text(
                                "${Formatters.formatDisplayDate(exp.expenseDate)} • ${exp.note.ifBlank { Formatters.formatPaymentMethodLabel(exp.paymentMethod) }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = PosMuted,
                            )
                            Text(
                                cat?.accountingType?.label ?: "Operasional",
                                style = MaterialTheme.typography.labelSmall,
                                color = when (cat?.accountingType) {
                                    AccountingType.OWNER_EQUITY -> PosPositive
                                    AccountingType.OWNER_DRAW -> PosWarning
                                    else -> PosInkSecondary
                                },
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        RupiahAmountText(
                            amount = exp.amount,
                            color = if (isEquityIn) PosPositive else PosNegative,
                        )
                    }
                    PosHairlineDivider(startIndent = 16.dp)
                }
            }
        }
    }

    if (showAddDialog) {
        NewExpenseDialog(
            state = state,
            onDismiss = { showAddDialog = false },
            onConfirm = { catId, amount, method, accountId, note, receiptUri ->
                onPostExpense(catId, amount, method, accountId, note, receiptUri)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NewExpenseDialog(
    state: WarungUiState,
    onDismiss: () -> Unit,
    onConfirm: (String, BigDecimal, String, String?, String, String?) -> Unit,
) {
    var selectedCat by remember { mutableStateOf(state.expenseCategories.firstOrNull()) }
    var catExpanded by remember { mutableStateOf(false) }
    var amountInput by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("cash") }
    var selectedAccId by remember { mutableStateOf(state.accountBalances.firstOrNull()?.accountId.orEmpty()) }
    var note by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) receiptUri = uri.toString() },
    )

    val amount = amountInput.toBigDecimalOrNull() ?: BigDecimal.ZERO

    AlertDialog(
        containerColor = PosSurface,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Catat Biaya atau Modal", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    OutlinedTextField(
                        value = selectedCat?.name ?: "Pilih Kategori",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        state.expenseCategories.forEach { cat ->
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
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input"),
                )
                Text("Metode Pembayaran:", style = MaterialTheme.typography.labelMedium, color = PosInk)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(selected = paymentMethod == "cash", onClick = { paymentMethod = "cash" }, shape = RoundedCornerShape(8.dp), label = { Text("Tunai") })
                    FilterChip(selected = paymentMethod == "transfer", onClick = { paymentMethod = "transfer" }, shape = RoundedCornerShape(8.dp), label = { Text("Transfer") })
                    FilterChip(selected = paymentMethod == "payable", onClick = { paymentMethod = "payable" }, shape = RoundedCornerShape(8.dp), label = { Text("Tempo") })
                }
                if (paymentMethod != "payable") {
                    Text("Akun Kas Terkait:", style = MaterialTheme.typography.labelMedium, color = PosInk)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        state.accountBalances.forEach { acc ->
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
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = PosInk)
                    Spacer(Modifier.width(6.dp))
                    Text(if (receiptUri == null) "Lampirkan Foto Nota (Opsional)" else "Foto Nota Terlampir", color = PosInk)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cat = selectedCat ?: return@Button
                    onConfirm(cat.id, amount, paymentMethod, selectedAccId, note, receiptUri)
                },
                enabled = selectedCat != null && amount > BigDecimal.ZERO,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                modifier = Modifier.testTag("confirm_expense_button"),
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = PosInk) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QrisSettlementTab(
    state: WarungUiState,
    onSettleQris: (String, String, BigDecimal, BigDecimal, String, String) -> Unit,
) {
    val qrisAccount = state.accountBalances.firstOrNull { it.accountType == AccountType.QRIS_CLEARING }
    val targetAccounts = state.accountBalances.filter { it.accountType != AccountType.QRIS_CLEARING }

    var destId by remember(targetAccounts) {
        mutableStateOf(targetAccounts.firstOrNull { it.accountType == AccountType.BANK }?.accountId ?: targetAccounts.firstOrNull()?.accountId.orEmpty())
    }
    var grossInput by remember { mutableStateOf("") }
    var feeInput by remember { mutableStateOf("0") }
    var refInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }

    val gross = grossInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val fee = feeInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val net = (gross - fee).max(BigDecimal.ZERO)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            PosSection(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
                Text(
                    "Dana QRIS Belum Cair",
                    style = MaterialTheme.typography.labelMedium,
                    color = PosInkSecondary,
                )
                Spacer(Modifier.height(4.dp))
                AnimatedRupiahText(
                    amount = qrisAccount?.currentBalance ?: BigDecimal.ZERO,
                    color = PosInk,
                    hero = true,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Terpisah dari kas tunai hingga dicairkan ke rekening bank.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
                )
            }
        }

        item {
            PosSection(showTopDivider = true) {
                Text("Formulir Pencairan QRIS", style = MaterialTheme.typography.titleLarge, color = PosInk)
                Spacer(Modifier.height(10.dp))
                Text("Rekening Tujuan Cair:", style = MaterialTheme.typography.labelMedium, color = PosInkSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    targetAccounts.forEach { acc ->
                        FilterChip(
                            selected = destId == acc.accountId,
                            onClick = { destId = acc.accountId },
                            shape = RoundedCornerShape(8.dp),
                            label = { Text(acc.name) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grossInput,
                        onValueChange = { grossInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Total QRIS (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qris_gross_input"),
                    )
                    OutlinedTextField(
                        value = feeInput,
                        onValueChange = { feeInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Biaya Admin") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (gross > BigDecimal.ZERO) {
                    Spacer(Modifier.height(12.dp))
                    PosHairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Dana Bersih Diterima", style = MaterialTheme.typography.titleSmall, color = PosInk)
                        RupiahAmountText(net, color = PosPositive)
                    }
                    PosHairlineDivider()
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = refInput, onValueChange = { refInput = it }, label = { Text("Nomor Referensi Bank (Opsional)") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = noteInput, onValueChange = { noteInput = it }, label = { Text("Catatan") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (qrisAccount != null) {
                            onSettleQris(qrisAccount.accountId, destId, gross, fee, refInput, noteInput)
                            grossInput = ""
                            feeInput = "0"
                            refInput = ""
                            noteInput = ""
                        }
                    },
                    enabled = !state.actionInFlight && qrisAccount != null && destId.isNotBlank() && gross > fee && gross > BigDecimal.ZERO,
                    colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_qris_settle_button"),
                ) {
                    Text("Cairkan ke Rekening", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (state.qrisSettlements.isNotEmpty()) {
            item {
                PosSection(
                    showTopDivider = true,
                    contentPadding = PaddingValues(top = 16.dp, bottom = 4.dp),
                ) {
                    PosSectionHeader(
                        title = "Riwayat Pencairan QRIS",
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    state.qrisSettlements.forEachIndexed { idx, st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(Formatters.formatDisplayDate(st.settlementDate), style = MaterialTheme.typography.titleSmall, color = PosInk)
                                Text(
                                    "Total ${Formatters.formatRupiah(st.grossAmount)} • Admin ${Formatters.formatRupiah(st.feeAmount)}",
                                    style = MoneySmallStyle,
                                    color = PosMuted,
                                )
                            }
                            RupiahAmountText(st.netAmount, color = PosPositive)
                        }
                        if (idx < state.qrisSettlements.lastIndex) PosHairlineDivider(startIndent = 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CashClosingTab(
    state: WarungUiState,
    onCloseCashDay: (BigDecimal, Map<String, BigDecimal>, BigDecimal, String) -> Unit,
) {
    val today = remember { Formatters.todayJakartaDate() }
    val alreadyClosedToday = state.cashClosings.any { it.businessDate == today }
    val cashAccount = state.accountBalances.firstOrNull { it.accountType == AccountType.CASH }
    val expectedCash = cashAccount?.currentBalance ?: BigDecimal.ZERO

    val actualInputs = remember(state.accountBalances) {
        mutableStateMapOf<String, String>().apply {
            state.accountBalances.forEach { acc ->
                put(acc.accountId, acc.currentBalance.setScale(0).toPlainString())
            }
        }
    }
    var closingNote by remember { mutableStateOf("") }

    val actualCashVal = cashAccount?.let { actualInputs[it.accountId]?.toBigDecimalOrNull() } ?: BigDecimal.ZERO
    val (diff, validation) = FinancialEngine.calculateCashClosingDifference(expectedCash, actualCashVal, closingNote)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            PosSection {
                Text(
                    "Tutup Kas Harian • ${Formatters.formatDisplayDate(today)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = PosInk,
                )
                Spacer(Modifier.height(6.dp))
                if (alreadyClosedToday) {
                    Text(
                        "Kas hari ini sudah ditutup dan terkunci.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PosPositive,
                    )
                } else {
                    Text(
                        "Hitung uang fisik di laci lalu cocokkan dengan saldo catatan aplikasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PosMuted,
                    )
                    Spacer(Modifier.height(14.dp))
                    state.accountBalances.forEach { acc ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(acc.name, style = MaterialTheme.typography.titleSmall, color = PosInk)
                            Text(
                                "Sistem: ${Formatters.formatRupiah(acc.currentBalance)}",
                                style = MoneySmallStyle,
                                color = PosMuted,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = actualInputs[acc.accountId].orEmpty(),
                            onValueChange = { raw -> actualInputs[acc.accountId] = raw.filter { c -> c.isDigit() } },
                            label = { Text("Uang Fisik ${acc.name} (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("closing_actual_${acc.accountType.apiValue}"),
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    PosHairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Selisih Kas Tunai", style = MaterialTheme.typography.titleMedium, color = PosInk)
                        RupiahAmountText(
                            amount = diff,
                            color = if (diff.compareTo(BigDecimal.ZERO) == 0) PosPositive else PosNegative,
                        )
                    }
                    PosHairlineDivider()
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = closingNote,
                        onValueChange = { closingNote = it },
                        label = {
                            Text(if (diff.compareTo(BigDecimal.ZERO) != 0) "Alasan Selisih Kas (Wajib)" else "Catatan Tutup Kas (Opsional)")
                        },
                        singleLine = false,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("closing_note_input"),
                    )

                    if (validation is ValidationResult.Invalid) {
                        Spacer(Modifier.height(6.dp))
                        Text(validation.reason, color = PosNegative, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val map = state.accountBalances.associate { acc ->
                                acc.accountId to (actualInputs[acc.accountId]?.toBigDecimalOrNull() ?: acc.currentBalance)
                            }
                            onCloseCashDay(expectedCash, map, actualCashVal, closingNote)
                        },
                        enabled = !state.actionInFlight && validation is ValidationResult.Valid,
                        colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_cash_closing_button"),
                    ) {
                        Text("Simpan Tutup Kas", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (state.cashClosings.isNotEmpty()) {
            item {
                PosSection(
                    showTopDivider = true,
                    contentPadding = PaddingValues(top = 16.dp, bottom = 4.dp),
                ) {
                    PosSectionHeader(
                        title = "Riwayat Tutup Kas",
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    state.cashClosings.forEachIndexed { idx, cl ->
                        val hasDiff = cl.difference.compareTo(BigDecimal.ZERO) != 0
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(Formatters.formatDisplayDate(cl.businessDate), style = MaterialTheme.typography.titleSmall, color = PosInk)
                                Text(
                                    text = if (hasDiff) "Selisih ${Formatters.formatRupiah(cl.difference)}" else "Cocok",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasDiff) PosWarning else PosPositive,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Sistem ${Formatters.formatRupiah(cl.expectedCash)} • Fisik ${Formatters.formatRupiah(cl.actualCash)}",
                                style = MoneySmallStyle,
                                color = PosMuted,
                            )
                            if (cl.note.isNotBlank()) {
                                Text("Catatan: ${cl.note}", style = MaterialTheme.typography.bodySmall, color = PosInkSecondary)
                            }
                        }
                        if (idx < state.cashClosings.lastIndex) PosHairlineDivider(startIndent = 16.dp)
                    }
                }
            }
        }
    }
}
