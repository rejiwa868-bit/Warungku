package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LockClock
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.core.ValidationResult
import com.example.domain.AccountType
import com.example.domain.AccountingType
import com.example.domain.UserRole
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FinexyBentoCard
import com.example.ui.components.FinexySectionHeader
import com.example.ui.components.FinexyTableHeaderBar
import com.example.ui.components.FinexyTableHeaderText
import com.example.ui.components.FinexyWalletCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StatusBadge
import com.example.ui.state.WarungUiState
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralBorder
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyGreenBg
import com.example.ui.theme.FinexyGreenDot
import com.example.ui.theme.FinexyGreenText
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyPearl
import com.example.ui.theme.FinexyRedDot
import com.example.ui.theme.FinexyRedText
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.TableHeaderStyle
import com.example.ui.theme.bentoFrostedGlass
import com.example.ui.theme.bentoInteractive
import com.example.ui.theme.bentoStaggeredReveal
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
    val tabs = listOf("Saldo & Mutasi", "Biaya & Modal", "Cairkan QRIS", "Tutup Kas")

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bentoFrostedGlass(shape = RoundedCornerShape(50)),
            ) {
                LazyRow(
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(tabs) { idx, label ->
                        val selected = selectedTab == idx
                        val shape = RoundedCornerShape(50)
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) FinexyCharcoal else Color.Transparent,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "fin_tab_bg",
                        )
                        val pillText by animateColorAsState(
                            targetValue = if (selected) FinexyWhite else FinexyMuted,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                            label = "fin_tab_text",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(shape)
                                .background(pillBg, shape)
                                .bentoInteractive(shape = shape, highlightColor = FinexyCoralMid) { selectedTab = idx }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("fin_tab_$idx"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = pillText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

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
    val totalTreasury = state.accountBalances.fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            FinexyBentoCard(
                frosted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.bentoStaggeredReveal(0),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("TOTAL KAS & BANK", style = TableHeaderStyle, color = FinexyMuted)
                        Spacer(Modifier.height(4.dp))
                        AnimatedRupiahText(
                            amount = totalTreasury,
                            color = FinexyCharcoal,
                            large = true,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Gabungan uang tunai, rekening bank & QRIS belum cair",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinexyMuted,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { showTransferDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FinexyCharcoal,
                            contentColor = FinexyWhite,
                        ),
                        modifier = Modifier.testTag("open_transfer_cash_button"),
                    ) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pindah Saldo")
                    }
                }
            }
        }

        item {
            FinexySectionHeader(
                title = "Dompet Kas & Bank",
                subtitle = "Saldo aktif tiap akun",
            )
        }

        itemsIndexed(state.accountBalances, key = { _, it -> it.accountId }) { idx, acc ->
            val isCoral = acc.accountType == AccountType.QRIS_CLEARING || idx % 2 == 1
            val codeSuffix = when (acc.accountType) {
                AccountType.CASH -> "•••• 1010"
                AccountType.BANK -> "•••• 2045"
                AccountType.QRIS_CLEARING -> "•••• 3088"
            }
            FinexyWalletCard(
                title = "${acc.name} (${acc.accountType.label})",
                balance = acc.currentBalance,
                codeLabel = codeSuffix,
                statusText = if (acc.accountType == AccountType.QRIS_CLEARING) "Belum Cair" else "Aktif",
                isCoralTheme = isCoral,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Spacer(Modifier.height(2.dp))
            FinexySectionHeader(
                title = "Catatan Mutasi Kas",
                subtitle = "Daftar uang masuk & keluar terbaru",
            )
        }

        if (state.cashTransactions.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Belum Ada Catatan Mutasi",
                    description = "Semua penjualan, biaya harian, belanja bahan, dan pencairan QRIS akan tercatat di sini.",
                )
            }
        } else {
            item {
                FinexyBentoCard(contentPadding = PaddingValues(10.dp)) {
                    FinexyTableHeaderBar {
                        FinexyTableHeaderText("Keterangan & Jenis", modifier = Modifier.weight(1f))
                        FinexyTableHeaderText("Jumlah (Rp)", textAlign = TextAlign.End)
                    }
                }
            }
            items(state.cashTransactions, key = { it.id }) { tx ->
                val isPositive = tx.amount >= BigDecimal.ZERO
                FinexyBentoCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (isPositive) FinexyGreenDot else FinexyRedDot),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(tx.note.ifBlank { tx.transactionType }, style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                                Text(
                                    "${Formatters.formatDisplayDate(tx.transactionDate)} • ${tx.transactionType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMono,
                                    color = FinexyMuted,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        RupiahAmountText(
                            amount = tx.amount,
                            color = if (isPositive) FinexyGreenText else FinexyRedText,
                        )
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
        containerColor = FinexyWhite,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Transfer Antar Akun Kas", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transfer antar akun tidak dihitung sebagai omzet maupun pengeluaran.", style = MaterialTheme.typography.bodySmall)
                Text("Dari Akun:", style = MaterialTheme.typography.labelMedium)
                state.accountBalances.forEach { acc ->
                    FilterChip(selected = fromId == acc.accountId, onClick = { fromId = acc.accountId }, shape = RoundedCornerShape(50), label = { Text(acc.name) })
                }
                Text("Ke Akun:", style = MaterialTheme.typography.labelMedium)
                state.accountBalances.forEach { acc ->
                    FilterChip(selected = toId == acc.accountId, onClick = { toId = acc.accountId }, shape = RoundedCornerShape(50), label = { Text(acc.name) })
                }
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal Transfer (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(fromId, toId, amount, note) },
                enabled = fromId.isNotBlank() && toId.isNotBlank() && fromId != toId && amount > BigDecimal.ZERO,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal),
            ) { Text("Transfer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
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
        FinexySectionHeader(
            title = "Biaya, Modal & Tarik Dana",
            subtitle = "Pengeluaran harian, modal masuk & ambil dana pemilik",
            modifier = Modifier.padding(12.dp),
            trailing = {
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                    modifier = Modifier.testTag("add_expense_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Catat")
                }
            },
        )

        if (state.expenses.isEmpty()) {
            Box(modifier = Modifier.padding(12.dp)) {
                EmptyStateView(
                    title = "Belum Ada Catatan Biaya",
                    description = "Catat biaya gas, listrik, gaji, modal masuk, atau ambil dana pemilik agar laporan untung rugi tetap rapi.",
                    icon = Icons.Outlined.Receipt,
                    actionLabel = "Catat Sekarang",
                    onAction = { showAddDialog = true },
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    FinexyBentoCard(contentPadding = PaddingValues(10.dp)) {
                        FinexyTableHeaderBar {
                            FinexyTableHeaderText("Keterangan Biaya / Dana", modifier = Modifier.weight(1f))
                            FinexyTableHeaderText("Jumlah", textAlign = TextAlign.End)
                        }
                    }
                }
                items(state.expenses, key = { it.id }) { exp ->
                    val cat = catMap[exp.categoryId]
                    val tone = when (cat?.accountingType) {
                        AccountingType.OWNER_EQUITY -> BadgeTone.SUCCESS
                        AccountingType.OWNER_DRAW -> BadgeTone.WARNING
                        else -> BadgeTone.EXECUTIVE
                    }
                    FinexyBentoCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat?.name ?: "Kategori", style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                                Text(
                                    "${Formatters.formatDisplayDate(exp.expenseDate)} • ${exp.note.ifBlank { exp.paymentMethod }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FinexyMuted,
                                )
                                Spacer(Modifier.height(6.dp))
                                StatusBadge(text = cat?.accountingType?.label ?: "Operasional", tone = tone)
                            }
                            RupiahAmountText(
                                amount = exp.amount,
                                color = if (cat?.accountingType == AccountingType.OWNER_EQUITY) FinexyGreenText else FinexyRedText,
                            )
                        }
                    }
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

@OptIn(ExperimentalMaterial3Api::class)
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
        containerColor = FinexyWhite,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Catat Biaya / Modal / Tarik Dana", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    OutlinedTextField(
                        value = selectedCat?.name ?: "Pilih Kategori",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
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
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
                )
                Text("Metode Pembayaran:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = paymentMethod == "cash", onClick = { paymentMethod = "cash" }, shape = RoundedCornerShape(50), label = { Text("Tunai") })
                    FilterChip(selected = paymentMethod == "transfer", onClick = { paymentMethod = "transfer" }, shape = RoundedCornerShape(50), label = { Text("Transfer") })
                    FilterChip(selected = paymentMethod == "payable", onClick = { paymentMethod = "payable" }, shape = RoundedCornerShape(50), label = { Text("Utang") })
                }
                if (paymentMethod != "payable") {
                    Text("Akun Kas Terkait:", style = MaterialTheme.typography.labelMedium)
                    state.accountBalances.forEach { acc ->
                        FilterChip(
                            selected = selectedAccId == acc.accountId,
                            onClick = { selectedAccId = acc.accountId },
                            shape = RoundedCornerShape(50),
                            label = { Text(acc.name) },
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Keterangan") },
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth().testTag("expense_note_input"),
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (receiptUri == null) "Lampirkan Foto Nota (Opsional)" else "Foto Nota Terlampir")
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
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = FinexyCoralMid),
                modifier = Modifier.testTag("confirm_expense_button"),
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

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
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KpiMetricCard(
                title = "Dana QRIS Belum Cair",
                value = Formatters.formatRupiah(qrisAccount?.currentBalance ?: BigDecimal.ZERO),
                numericAmount = qrisAccount?.currentBalance ?: BigDecimal.ZERO,
                subtitle = "Terpisah dari kas tunai hingga masuk ke rekening",
                icon = Icons.Outlined.QrCode2,
                coralHero = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            FinexyBentoCard(frosted = true, contentPadding = PaddingValues(16.dp)) {
                Text("PENCAIRAN QRIS", style = TableHeaderStyle, color = FinexyCoralMid)
                Spacer(Modifier.height(2.dp))
                Text("Cairkan Dana QRIS ke Bank", style = MaterialTheme.typography.titleLarge, color = FinexyCharcoal)
                Spacer(Modifier.height(10.dp))
                Text("Rekening Tujuan Cair:", style = MaterialTheme.typography.labelMedium, color = FinexyMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    targetAccounts.forEach { acc ->
                        FilterChip(selected = destId == acc.accountId, onClick = { destId = acc.accountId }, shape = RoundedCornerShape(50), label = { Text(acc.name) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grossInput,
                        onValueChange = { grossInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Total QRIS Masuk (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("qris_gross_input"),
                    )
                    OutlinedTextField(
                        value = feeInput,
                        onValueChange = { feeInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Biaya Admin (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (gross > BigDecimal.ZERO) {
                    Spacer(Modifier.height(10.dp))
                    FinexyBentoCard(
                        containerColor = FinexyGreenBg,
                        borderColor = FinexyGreenText.copy(alpha = 0.25f),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Dana Bersih Masuk Rekening", style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                            RupiahAmountText(net, color = FinexyGreenText)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = refInput, onValueChange = { refInput = it }, label = { Text("Nomor Referensi Bank (Opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = noteInput, onValueChange = { noteInput = it }, label = { Text("Catatan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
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
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_qris_settle_button"),
                ) {
                    Text("Cairkan ke Rekening")
                }
            }
        }

        item {
            FinexySectionHeader(
                title = "Riwayat Pencairan QRIS",
                subtitle = "Dana yang sudah masuk rekening",
            )
        }

        items(state.qrisSettlements, key = { it.id }) { st ->
            FinexyBentoCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(Formatters.formatDisplayDate(st.settlementDate), style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                        Text(
                            "Gross: ${Formatters.formatRupiah(st.grossAmount)} • MDR: ${Formatters.formatRupiah(st.feeAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            color = FinexyMuted,
                        )
                    }
                    RupiahAmountText(st.netAmount, color = FinexyGreenText)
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
    val today = Formatters.todayJakartaDate()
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
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            FinexyBentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (alreadyClosedToday) Icons.Outlined.CheckCircle else Icons.Outlined.LockClock,
                        contentDescription = null,
                        tint = if (alreadyClosedToday) FinexyGreenText else FinexyCoralMid,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Tutup Kas Harian • ${Formatters.formatDisplayDate(today)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = FinexyCharcoal,
                    )
                }

                Spacer(Modifier.height(8.dp))
                if (alreadyClosedToday) {
                    StatusBadge(text = "Hari Ini Sudah Tutup Kas", tone = BadgeTone.SUCCESS)
                } else {
                    Text(
                        "Hitung uang tunai di laci lalu cocokkan dengan catatan aplikasi sebelum menutup hari ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinexyMuted,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = FinexyBorder)
                    state.accountBalances.forEach { acc ->
                        Text(
                            "${acc.name} — Catatan Sistem: ${Formatters.formatRupiah(acc.currentBalance)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMono,
                            color = FinexyCharcoal,
                        )
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = actualInputs[acc.accountId].orEmpty(),
                            onValueChange = { raw -> actualInputs[acc.accountId] = raw.filter { c -> c.isDigit() } },
                            label = { Text("Uang Fisik ${acc.name} (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("closing_actual_${acc.accountType.apiValue}"),
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(FinexyPearl)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Selisih Kas Tunai", style = MaterialTheme.typography.titleMedium, color = FinexyCharcoal)
                        RupiahAmountText(
                            amount = diff,
                            color = if (diff.compareTo(BigDecimal.ZERO) == 0) FinexyGreenText else FinexyRedText,
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = closingNote,
                        onValueChange = { closingNote = it },
                        label = { Text(if (diff.compareTo(BigDecimal.ZERO) != 0) "Alasan Selisih Kas (Wajib)" else "Catatan Tutup Kas (Opsional)") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth().testTag("closing_note_input"),
                    )

                    if (validation is ValidationResult.Invalid) {
                        Spacer(Modifier.height(6.dp))
                        Text(validation.reason, color = FinexyRedText, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val map = state.accountBalances.associate { acc ->
                                acc.accountId to (actualInputs[acc.accountId]?.toBigDecimalOrNull() ?: acc.currentBalance)
                            }
                            onCloseCashDay(expectedCash, map, actualCashVal, closingNote)
                        },
                        enabled = !state.actionInFlight && validation is ValidationResult.Valid,
                        colors = ButtonDefaults.buttonColors(containerColor = FinexyCoralMid, contentColor = FinexyWhite),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_cash_closing_button"),
                    ) {
                        Text("Kunci & Simpan Tutup Kas")
                    }
                }
            }
        }

        item {
            FinexySectionHeader(
                title = "Riwayat Tutup Kas",
                subtitle = "Catatan tutup kas harian",
            )
        }

        items(state.cashClosings, key = { it.id }) { cl ->
            val hasDiff = cl.difference.compareTo(BigDecimal.ZERO) != 0
            FinexyBentoCard(
                borderColor = if (hasDiff) FinexyCoralBorder else FinexyBorder,
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(Formatters.formatDisplayDate(cl.businessDate), style = MaterialTheme.typography.titleMedium, color = FinexyCharcoal)
                    StatusBadge(
                        text = if (hasDiff) "Selisih ${Formatters.formatRupiah(cl.difference)}" else "Cocok",
                        tone = if (hasDiff) BadgeTone.WARNING else BadgeTone.SUCCESS,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Ekspektasi: ${Formatters.formatRupiah(cl.expectedCash)} • Aktual: ${Formatters.formatRupiah(cl.actualCash)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMono,
                    color = FinexyMuted,
                )
                if (cl.note.isNotBlank()) {
                    Text("Catatan: ${cl.note}", style = MaterialTheme.typography.bodySmall, color = FinexyMuted)
                }
            }
        }
    }
}
