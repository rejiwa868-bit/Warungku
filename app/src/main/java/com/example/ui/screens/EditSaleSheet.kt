package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.domain.CartItem
import com.example.domain.MenuItem
import com.example.domain.PaymentMethod
import com.example.domain.PaymentSplit
import com.example.domain.SaleRecord
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.WarungSubtleCard
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftSegmentedPicker
import com.example.ui.swiftui.SwiftSheet
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.warungColors
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditSaleSheet(
    sale: SaleRecord,
    menus: List<MenuItem>,
    actionInFlight: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        items: List<CartItem>,
        orderDiscount: BigDecimal,
        payments: List<PaymentSplit>,
        note: String,
    ) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val activeMenus = remember(menus) { menus.filter { it.isActive } }

    var draftItems by remember(sale.id) {
        val initial = sale.items.map { sold ->
            val matched = menus.firstOrNull { sold.menuId.isNotBlank() && it.id == sold.menuId }
                ?: menus.firstOrNull { it.name.equals(sold.menuNameSnapshot, ignoreCase = true) }
                ?: MenuItem(
                    id = sold.menuId.ifBlank { "snapshot-${sold.id}" },
                    categoryId = "",
                    name = sold.menuNameSnapshot,
                    price = sold.priceSnapshot,
                    costEstimate = BigDecimal.ZERO,
                    imageUrl = null,
                    isActive = false,
                )
            CartItem(
                menu = matched.copy(price = sold.priceSnapshot),
                qty = sold.qty.coerceAtLeast(1),
                itemDiscount = sold.discount,
            )
        }
        mutableStateOf(initial)
    }

    val initialOrderDiscount = remember(sale.id) {
        val itemDiscSum = sale.items.fold(BigDecimal.ZERO) { acc, it -> acc + it.discount }
        (sale.discount - itemDiscSum).max(BigDecimal.ZERO)
    }
    var orderDiscountText by remember(sale.id) {
        mutableStateOf(
            if (initialOrderDiscount > BigDecimal.ZERO) initialOrderDiscount.setScale(0).toPlainString() else "",
        )
    }
    var noteText by remember(sale.id) { mutableStateOf(sale.note) }

    val methods = remember { listOf(PaymentMethod.CASH, PaymentMethod.QRIS, PaymentMethod.TRANSFER) }
    var useSplitPayment by remember(sale.id) { mutableStateOf(sale.payments.size > 1) }
    var primaryMethodIdx by remember(sale.id) {
        val firstMethod = sale.payments.firstOrNull()?.paymentMethod ?: PaymentMethod.CASH
        mutableIntStateOf(methods.indexOf(firstMethod).coerceAtLeast(0))
    }
    var secondaryMethodIdx by remember(sale.id) {
        val secondMethod = sale.payments.getOrNull(1)?.paymentMethod
            ?: methods.firstOrNull { it != (sale.payments.firstOrNull()?.paymentMethod ?: PaymentMethod.CASH) }
            ?: PaymentMethod.QRIS
        mutableIntStateOf(methods.indexOf(secondMethod).coerceAtLeast(1))
    }
    var primaryAmountText by remember(sale.id) {
        val firstAmt = sale.payments.firstOrNull()?.amount ?: sale.total
        mutableStateOf(firstAmt.setScale(0).toPlainString())
    }

    var addMenuExpanded by remember { mutableStateOf(false) }

    val orderDiscount = orderDiscountText.toBigDecimalOrNull()?.max(BigDecimal.ZERO) ?: BigDecimal.ZERO
    val totals = FinancialEngine.calculateCartTotals(draftItems, orderDiscount)
    val diffVsOld = totals.netTotal - sale.total

    val primaryMethod = methods[primaryMethodIdx.coerceIn(0, methods.lastIndex)]
    val secondaryMethod = methods[secondaryMethodIdx.coerceIn(0, methods.lastIndex)]
    val splitPrimaryAmount = primaryAmountText.toBigDecimalOrNull()?.max(BigDecimal.ZERO) ?: BigDecimal.ZERO
    val splitSecondaryAmount = (totals.netTotal - splitPrimaryAmount).max(BigDecimal.ZERO)

    val computedPayments = remember(useSplitPayment, primaryMethod, secondaryMethod, splitPrimaryAmount, totals.netTotal) {
        if (!useSplitPayment) {
            listOf(PaymentSplit(primaryMethod, totals.netTotal))
        } else {
            buildList {
                if (splitPrimaryAmount > BigDecimal.ZERO) add(PaymentSplit(primaryMethod, splitPrimaryAmount))
                if (splitSecondaryAmount > BigDecimal.ZERO) add(PaymentSplit(secondaryMethod, splitSecondaryAmount))
            }
        }
    }
    val splitError = when {
        !useSplitPayment -> null
        primaryMethod == secondaryMethod -> "Pilih 2 cara bayar yang berbeda."
        splitPrimaryAmount <= BigDecimal.ZERO || splitSecondaryAmount <= BigDecimal.ZERO ->
            "Nominal bayar pertama harus di antara Rp1 dan ${Formatters.formatRupiah((totals.netTotal - BigDecimal.ONE).max(BigDecimal.ZERO))}."
        else -> null
    }
    val canSave = !actionInFlight && draftItems.isNotEmpty() && splitError == null && totals.netTotal >= BigDecimal.ZERO

    SwiftSheet(
        title = "Ubah ${sale.invoiceNumber}",
        onDismiss = onDismiss,
        leadingLabel = "Batal",
        trailingLabel = "Simpan",
        trailingEnabled = canSave,
        trailingTag = "save_edited_sale_button",
        onTrailingClick = {
            onSave(draftItems, orderDiscount, computedPayments, noteText)
        },
    ) {
        Text(
            text = "Isi Pesanan",
            style = MaterialTheme.typography.labelLarge,
            color = colors.ink,
        )
        if (draftItems.isEmpty()) {
            Text(
                text = "Pesanan kosong. Tambahkan minimal 1 menu di bawah.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.negative,
            )
        } else {
            draftItems.forEach { item ->
                WarungSubtleCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.menu.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${Formatters.formatRupiah(item.menu.price)} × ${item.qty} = ${Formatters.formatRupiah(item.lineNet)}",
                                style = MoneySmallStyle,
                                color = colors.muted,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    draftItems = draftItems.mapNotNull { cur ->
                                        if (cur.menu.id != item.menu.id) cur
                                        else if (cur.qty <= 1) null else cur.copy(qty = cur.qty - 1)
                                    }
                                },
                                modifier = Modifier.testTag("edit_sale_dec_${item.menu.id}"),
                            ) {
                                Icon(
                                    Icons.Outlined.Remove,
                                    contentDescription = "Kurangi ${item.menu.name}",
                                    tint = colors.ink,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = item.qty.toString(),
                                style = MoneySmallStyle,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink,
                            )
                            IconButton(
                                onClick = {
                                    draftItems = draftItems.map { cur ->
                                        if (cur.menu.id == item.menu.id) cur.copy(qty = cur.qty + 1) else cur
                                    }
                                },
                                modifier = Modifier.testTag("edit_sale_inc_${item.menu.id}"),
                            ) {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = "Tambah ${item.menu.name}",
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    draftItems = draftItems.filterNot { it.menu.id == item.menu.id }
                                },
                                modifier = Modifier.testTag("edit_sale_remove_${item.menu.id}"),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Hapus ${item.menu.name}",
                                    tint = colors.negative,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeMenus.isNotEmpty()) {
            ExposedDropdownMenuBox(
                expanded = addMenuExpanded,
                onExpandedChange = { addMenuExpanded = it },
            ) {
                OutlinedTextField(
                    value = "Tambah Menu ke Pesanan",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = addMenuExpanded) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("edit_sale_add_menu_dropdown"),
                )
                ExposedDropdownMenu(
                    expanded = addMenuExpanded,
                    onDismissRequest = { addMenuExpanded = false },
                ) {
                    activeMenus.forEach { menu ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(menu.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(8.dp))
                                    Text(Formatters.formatRupiah(menu.price), style = MoneySmallStyle, color = colors.muted)
                                }
                            },
                            onClick = {
                                val existingIdx = draftItems.indexOfFirst { it.menu.id == menu.id }
                                draftItems = if (existingIdx >= 0) {
                                    draftItems.mapIndexed { idx, cur ->
                                        if (idx == existingIdx) cur.copy(qty = cur.qty + 1) else cur
                                    }
                                } else {
                                    draftItems + CartItem(menu = menu, qty = 1)
                                }
                                addMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }

        SwiftDivider()

        OutlinedTextField(
            value = orderDiscountText,
            onValueChange = { orderDiscountText = it.filter { c -> c.isDigit() } },
            label = { Text("Potongan / Diskon Pesanan (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_sale_discount_input"),
        )
        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Catatan Pesanan (Opsional)") },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        SwiftDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Cara Bayar",
                style = MaterialTheme.typography.labelLarge,
                color = colors.ink,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Bagi Bayar",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
                Spacer(Modifier.width(6.dp))
                Switch(
                    checked = useSplitPayment,
                    onCheckedChange = { enabled ->
                        useSplitPayment = enabled
                        if (enabled && primaryAmountText.isBlank()) {
                            primaryAmountText = (totals.netTotal.divideToIntegralValue(BigDecimal(2))).toPlainString()
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                    ),
                )
            }
        }

        SwiftSegmentedPicker(
            options = listOf("Cash", "Qris", "Transfer"),
            selectedIndex = primaryMethodIdx,
            onSelect = { primaryMethodIdx = it },
            optionTag = { idx -> "edit_sale_pay_primary_$idx" },
        )

        if (useSplitPayment) {
            OutlinedTextField(
                value = primaryAmountText,
                onValueChange = { primaryAmountText = it.filter { c -> c.isDigit() } },
                label = { Text("Nominal ${primaryMethod.label} (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Sisa pakai:",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
            )
            SwiftSegmentedPicker(
                options = listOf("Cash", "Qris", "Transfer"),
                selectedIndex = secondaryMethodIdx,
                onSelect = { secondaryMethodIdx = it },
            )
            Text(
                text = "${secondaryMethod.label}: ${Formatters.formatRupiah(splitSecondaryAmount)}",
                style = MoneySmallStyle,
                color = colors.inkSecondary,
            )
            if (splitError != null) {
                Text(
                    text = splitError,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.negative,
                )
            }
        }

        WarungSubtleCard(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Subtotal", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                Text(Formatters.formatRupiah(totals.grossSales), style = MoneySmallStyle, color = colors.ink)
            }
            if (totals.totalDiscount > BigDecimal.ZERO) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Diskon", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                    Text("-${Formatters.formatRupiah(totals.totalDiscount)}", style = MoneySmallStyle, color = colors.negative)
                }
            }
            Spacer(Modifier.height(6.dp))
            PosHairlineDivider()
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Total Baru", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(
                    Formatters.formatRupiah(totals.netTotal),
                    style = MoneyMediumStyle,
                    fontWeight = FontWeight.Bold,
                    color = colors.accent,
                )
            }
            val diffLabel = when {
                diffVsOld > BigDecimal.ZERO -> "Naik ${Formatters.formatRupiah(diffVsOld)} dari nota lama"
                diffVsOld < BigDecimal.ZERO -> "Turun ${Formatters.formatRupiah(diffVsOld.abs())} dari nota lama"
                else -> "Sama dengan total nota lama"
            }
            Text(
                text = diffLabel,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        SwiftButton(
            label = "Simpan Perubahan Pesanan",
            style = SwiftButtonStyle.PRIMARY,
            enabled = canSave,
            fullWidth = true,
            onClick = { onSave(draftItems, orderDiscount, computedPayments, noteText) },
        )
    }
}
