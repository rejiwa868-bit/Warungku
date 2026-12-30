package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.core.ValidationResult
import com.example.domain.Ingredient
import com.example.domain.IngredientCategory
import com.example.domain.PurchaseItemDraft
import com.example.domain.StockMovementType
import com.example.domain.UserRole
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosSectionHeader
import com.example.ui.components.PosUnderlineTabs
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StockLevelBar
import com.example.ui.state.WarungUiState
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.PosAccent
import com.example.ui.theme.PosBorder
import com.example.ui.theme.PosBorderStrong
import com.example.ui.theme.PosCanvas
import com.example.ui.theme.PosInk
import com.example.ui.theme.PosInkSecondary
import com.example.ui.theme.PosMuted
import com.example.ui.theme.PosNegative
import com.example.ui.theme.PosPositive
import com.example.ui.theme.PosSubtleBg
import com.example.ui.theme.PosSurface
import com.example.ui.theme.PosWarning
import java.math.BigDecimal

@Composable
fun InventoryScreen(
    state: WarungUiState,
    onAdjustStock: (Ingredient, StockMovementType, BigDecimal, String) -> Unit,
    onSaveIngredient: (String?, String, String, String, BigDecimal, BigDecimal) -> Unit,
    onPostPurchase: (String, String, String?, List<PurchaseItemDraft>, String) -> Unit,
    onSettlePurchasePayable: (String, String) -> Unit,
    onSaveMenu: (String?, String, String, BigDecimal, BigDecimal, Boolean) -> Unit,
    onCreateMenuCategory: (String) -> Unit,
    onAddRecipeIngredient: (String, String, BigDecimal) -> Unit,
    onDeleteRecipeIngredient: (String) -> Unit,
    onUpdateAutoDeductSetting: (String, String, Boolean) -> Unit,
    onRetry: () -> Unit,
    onRequestSwitchRole: () -> Unit,
) {
    val activeRole = state.activeStaff?.role
    if (activeRole == UserRole.CASHIER) {
        PermissionDeniedView(
            title = "Khusus Pemilik & Staf Stok",
            description = "Kasir tidak mengatur stok bahan atau belanja. Ganti peran ke Pemilik atau Staf Stok.",
            onSwitchRole = onRequestSwitchRole,
        )
        return
    }

    if (state.isDataLoading && state.ingredients.isEmpty()) {
        LoadingStateView("Menyiapkan daftar bahan...")
        return
    }
    if (state.dataError != null && state.ingredients.isEmpty()) {
        ErrorStateView(state.dataError, onRetry = onRetry)
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Stok", "Belanja", "Mutasi", "Menu")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PosCanvas),
    ) {
        PosUnderlineTabs(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            tabTag = { idx -> "inv_tab_$idx" },
        )

        when (selectedTab) {
            0 -> IngredientsStockTab(
                state = state,
                onAdjustStock = onAdjustStock,
                onSaveIngredient = onSaveIngredient,
            )
            1 -> PurchasesTab(
                state = state,
                onPostPurchase = onPostPurchase,
                onSettlePurchasePayable = onSettlePurchasePayable,
            )
            2 -> StockMovementsTab(state = state)
            3 -> MenuRecipeSection(
                state = state,
                isOwner = activeRole == UserRole.OWNER,
                onSaveMenu = onSaveMenu,
                onCreateMenuCategory = onCreateMenuCategory,
                onAddRecipeIngredient = onAddRecipeIngredient,
                onDeleteRecipeIngredient = onDeleteRecipeIngredient,
                onUpdateAutoDeductSetting = onUpdateAutoDeductSetting,
                onRequestSwitchRole = onRequestSwitchRole,
            )
        }
    }
}

@Composable
private fun IngredientsStockTab(
    state: WarungUiState,
    onAdjustStock: (Ingredient, StockMovementType, BigDecimal, String) -> Unit,
    onSaveIngredient: (String?, String, String, String, BigDecimal, BigDecimal) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(false) }
    var adjustTarget by remember { mutableStateOf<Ingredient?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Ingredient?>(null) }

    val lowCount = remember(state.ingredients) { state.ingredients.count { it.isLowStock } }
    val filtered = remember(state.ingredients, search, lowStockOnly) {
        state.ingredients.filter { ing ->
            val matchesQuery = search.isBlank() || ing.name.contains(search, ignoreCase = true)
            val matchesLow = !lowStockOnly || ing.isLowStock
            matchesQuery && matchesLow
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PosSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Cari bahan baku...", color = PosMuted) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = PosMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inv_search_input"),
                )
                Button(
                    onClick = {
                        editTarget = null
                        showEditDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("add_ingredient_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Bahan")
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !lowStockOnly,
                    onClick = { lowStockOnly = false },
                    label = { Text("Semua (${state.ingredients.size})") },
                    shape = RoundedCornerShape(8.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PosInk,
                        selectedLabelColor = PosSurface,
                        containerColor = PosSubtleBg,
                        labelColor = PosInkSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = !lowStockOnly,
                        borderColor = PosBorder,
                        selectedBorderColor = PosInk,
                    ),
                )
                FilterChip(
                    selected = lowStockOnly,
                    onClick = { lowStockOnly = !lowStockOnly },
                    label = { Text("Menipis ($lowCount)") },
                    shape = RoundedCornerShape(8.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PosAccent,
                        selectedLabelColor = PosSurface,
                        containerColor = PosSubtleBg,
                        labelColor = if (lowCount > 0) PosWarning else PosInkSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = lowStockOnly,
                        borderColor = PosBorder,
                        selectedBorderColor = PosAccent,
                    ),
                    modifier = Modifier.testTag("filter_low_stock_chip"),
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = PosBorder)

        if (filtered.isEmpty()) {
            EmptyStateView(
                title = "Bahan Baku Tidak Ditemukan",
                description = "Ubah kata kunci pencarian atau tambahkan bahan baku baru.",
                icon = Icons.Outlined.Inventory2,
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(PosSurface),
            ) {
                items(filtered, key = { it.id }) { ing ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ing.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PosInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Modal rata-rata ${Formatters.formatRupiah(ing.averageCost)} / ${ing.baseUnit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PosMuted,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Formatters.formatStock(ing.currentStock, ing.baseUnit),
                                    style = MoneySmallStyle,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (ing.isLowStock) PosWarning else PosInk,
                                )
                                Text(
                                    text = if (ing.isLowStock) "Batas ${Formatters.formatStock(ing.minimumStock, ing.baseUnit)} • Perlu beli" else "Batas ${Formatters.formatStock(ing.minimumStock, ing.baseUnit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ing.isLowStock) PosWarning else PosMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        StockLevelBar(
                            currentStock = ing.currentStock,
                            minimumStock = ing.minimumStock,
                            isLow = ing.isLowStock,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    editTarget = ing
                                    showEditDialog = true
                                },
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = "Ubah ${ing.name}",
                                    tint = PosInkSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = { adjustTarget = ing },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (ing.isLowStock) PosAccent else PosBorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (ing.isLowStock) PosAccent else PosInk,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("adjust_stock_${ing.id}"),
                            ) {
                                Text("Sesuaikan", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    PosHairlineDivider(startIndent = 16.dp)
                }
            }
        }
    }

    val target = adjustTarget
    if (target != null) {
        StockAdjustmentDialog(
            ingredient = target,
            onDismiss = { adjustTarget = null },
            onConfirm = { type, qty, note ->
                onAdjustStock(target, type, qty, note)
                adjustTarget = null
            },
        )
    }

    if (showEditDialog) {
        IngredientEditDialog(
            existing = editTarget,
            categories = state.ingredientCategories,
            onDismiss = { showEditDialog = false },
            onSave = { catId, name, unit, minStock, avgCost ->
                onSaveIngredient(editTarget?.id, catId, name, unit, minStock, avgCost)
                showEditDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StockAdjustmentDialog(
    ingredient: Ingredient,
    onDismiss: () -> Unit,
    onConfirm: (StockMovementType, BigDecimal, String) -> Unit,
) {
    val allowedTypes = listOf(
        StockMovementType.USAGE,
        StockMovementType.WASTE,
        StockMovementType.ADJUSTMENT_IN,
        StockMovementType.ADJUSTMENT_OUT,
    )
    var selectedType by remember { mutableStateOf(StockMovementType.USAGE) }
    var qtyInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }

    val qty = qtyInput.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
    val validation = FinancialEngine.validateStockAdjustment(ingredient.currentStock, selectedType, qty, noteInput)

    AlertDialog(
        containerColor = PosSurface,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Sesuaikan Stok: ${ingredient.name}", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Stok saat ini: ${Formatters.formatStock(ingredient.currentStock, ingredient.baseUnit)}",
                    style = MoneySmallStyle,
                    fontWeight = FontWeight.SemiBold,
                    color = PosAccent,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    allowedTypes.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label) },
                            shape = RoundedCornerShape(8.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PosInk,
                                selectedLabelColor = PosSurface,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it },
                    label = { Text("Jumlah (${ingredient.baseUnit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_adjust_qty_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Alasan Penyesuaian (Wajib)") },
                    singleLine = false,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_adjust_note_input"),
                )
                if (qty > BigDecimal.ZERO && validation is ValidationResult.Invalid) {
                    Text(validation.reason, color = PosNegative, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedType, qty, noteInput) },
                enabled = validation is ValidationResult.Valid,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                modifier = Modifier.testTag("confirm_stock_adjust_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = PosInk) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IngredientEditDialog(
    existing: Ingredient?,
    categories: List<IngredientCategory>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, BigDecimal, BigDecimal) -> Unit,
) {
    var selectedCatId by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var catExpanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var unit by remember { mutableStateOf(existing?.baseUnit ?: "kg") }
    var minStock by remember { mutableStateOf(existing?.minimumStock?.stripTrailingZeros()?.toPlainString() ?: "5") }
    var avgCost by remember { mutableStateOf(existing?.averageCost?.setScale(0)?.toPlainString() ?: "0") }

    AlertDialog(
        containerColor = PosSurface,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Bahan Baku" else "Ubah Bahan Baku", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    val catName = categories.firstOrNull { it.id == selectedCatId }?.name ?: "Pilih Kategori"
                    OutlinedTextField(
                        value = catName,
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
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCatId = cat.id
                                    catExpanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Bahan") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Satuan Dasar (kg, liter, potong)") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = minStock,
                    onValueChange = { minStock = it },
                    label = { Text("Batas Stok Minimum") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = avgCost,
                    onValueChange = { avgCost = it.filter { c -> c.isDigit() } },
                    label = { Text("Harga Rata-Rata Awal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedCatId,
                        name,
                        unit,
                        minStock.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO,
                        avgCost.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    )
                },
                enabled = selectedCatId.isNotBlank() && name.isNotBlank() && unit.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = PosInk) } },
    )
}

@Composable
private fun PurchasesTab(
    state: WarungUiState,
    onPostPurchase: (String, String, String?, List<PurchaseItemDraft>, String) -> Unit,
    onSettlePurchasePayable: (String, String) -> Unit,
) {
    var showCreatePurchase by remember { mutableStateOf(false) }
    var settleTargetId by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PosSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            PosSectionHeader(
                title = "Belanja Bahan",
                subtitle = "Pemasok & tagihan tempo",
                trailing = {
                    Button(
                        onClick = { showCreatePurchase = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("new_purchase_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Belanja")
                    }
                },
            )
        }
        HorizontalDivider(thickness = 1.dp, color = PosBorder)

        if (state.purchases.isEmpty()) {
            EmptyStateView(
                title = "Belum Ada Belanja Bahan",
                description = "Catat belanja pasar atau pemasok untuk menambah stok otomatis.",
                icon = Icons.Outlined.ShoppingBag,
                actionLabel = "Catat Belanja",
                onAction = { showCreatePurchase = true },
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(PosSurface),
            ) {
                items(state.purchases, key = { it.id }) { po ->
                    val isPaid = po.paymentStatus == "paid"
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                po.purchaseNumber,
                                style = MoneySmallStyle,
                                fontWeight = FontWeight.SemiBold,
                                color = PosInk,
                            )
                            Text(
                                text = if (isPaid) "Lunas" else "Tempo",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPaid) PosPositive else PosWarning,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${Formatters.formatDisplayDate(po.purchaseDate)} • ${po.supplierName.ifBlank { "Pemasok Umum" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PosMuted,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RupiahAmountText(po.totalAmount, color = PosInk)
                            if (!isPaid) {
                                OutlinedButton(
                                    onClick = { settleTargetId = po.id },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, PosAccent),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PosAccent),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Lunasi")
                                }
                            }
                        }
                    }
                    PosHairlineDivider(startIndent = 16.dp)
                }
            }
        }
    }

    if (showCreatePurchase) {
        NewPurchaseDialog(
            state = state,
            onDismiss = { showCreatePurchase = false },
            onSave = { supplier, payStatus, accountId, items, note ->
                onPostPurchase(supplier, payStatus, accountId, items, note)
                showCreatePurchase = false
            },
        )
    }

    val settleId = settleTargetId
    if (settleId != null) {
        var chosenAcc by remember { mutableStateOf(state.accountBalances.firstOrNull()?.accountId.orEmpty()) }
        AlertDialog(
            containerColor = PosSurface,
            shape = MaterialTheme.shapes.large,
            onDismissRequest = { settleTargetId = null },
            title = { Text("Lunasi Tagihan Belanja", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pilih akun kas yang digunakan untuk pelunasan:", style = MaterialTheme.typography.bodySmall, color = PosMuted)
                    state.accountBalances.forEach { acc ->
                        FilterChip(
                            selected = chosenAcc == acc.accountId,
                            onClick = { chosenAcc = acc.accountId },
                            shape = RoundedCornerShape(8.dp),
                            label = { Text("${acc.name} (${Formatters.formatRupiah(acc.currentBalance)})") },
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSettlePurchasePayable(settleId, chosenAcc)
                        settleTargetId = null
                    },
                    enabled = chosenAcc.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                ) { Text("Bayar & Lunasi") }
            },
            dismissButton = { TextButton(onClick = { settleTargetId = null }) { Text("Batal", color = PosInk) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NewPurchaseDialog(
    state: WarungUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, List<PurchaseItemDraft>, String) -> Unit,
) {
    var supplier by remember { mutableStateOf("") }
    var paymentStatus by remember { mutableStateOf("paid") }
    var selectedAccountId by remember { mutableStateOf(state.accountBalances.firstOrNull()?.accountId.orEmpty()) }
    var note by remember { mutableStateOf("") }
    val draftItems = remember { mutableStateListOf<PurchaseItemDraft>() }

    var selectedIng by remember { mutableStateOf(state.ingredients.firstOrNull()) }
    var ingExpanded by remember { mutableStateOf(false) }
    var qtyInput by remember { mutableStateOf("1") }
    var unitPriceInput by remember { mutableStateOf("") }

    AlertDialog(
        containerColor = PosSurface,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Catat Belanja Bahan", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text("Nama Pemasok / Pasar") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())

                ExposedDropdownMenuBox(expanded = ingExpanded, onExpandedChange = { ingExpanded = it }) {
                    OutlinedTextField(
                        value = selectedIng?.name ?: "Pilih Bahan",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Bahan Baku") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ingExpanded) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = ingExpanded, onDismissRequest = { ingExpanded = false }) {
                        state.ingredients.forEach { ing ->
                            DropdownMenuItem(
                                text = { Text("${ing.name} (${ing.baseUnit})") },
                                onClick = {
                                    selectedIng = ing
                                    ingExpanded = false
                                },
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyInput,
                        onValueChange = { qtyInput = it },
                        label = { Text("Jumlah (${selectedIng?.baseUnit ?: ""})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = unitPriceInput,
                        onValueChange = { unitPriceInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Harga / Satuan") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedButton(
                    onClick = {
                        val ing = selectedIng ?: return@OutlinedButton
                        val q = qtyInput.replace(',', '.').toBigDecimalOrNull() ?: return@OutlinedButton
                        val p = unitPriceInput.toBigDecimalOrNull() ?: return@OutlinedButton
                        if (q > BigDecimal.ZERO && p >= BigDecimal.ZERO) {
                            draftItems.add(PurchaseItemDraft(ing, q, ing.baseUnit, BigDecimal.ONE, p))
                            qtyInput = "1"
                            unitPriceInput = ""
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("+ Tambah ke Daftar Belanja", color = PosInk)
                }

                if (draftItems.isNotEmpty()) {
                    HorizontalDivider(color = PosBorder)
                    draftItems.forEachIndexed { idx, item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${idx + 1}. ${item.ingredient.name} (${Formatters.formatStock(item.qty, item.unit)})", style = MaterialTheme.typography.bodySmall, color = PosInkSecondary)
                            Text(Formatters.formatRupiah(item.subtotal), style = MoneySmallStyle, color = PosInk)
                        }
                    }
                    Text(
                        "Total: ${Formatters.formatRupiah(FinancialEngine.calculatePurchaseTotal(draftItems))}",
                        style = MoneySmallStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = PosAccent,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = paymentStatus == "paid", onClick = { paymentStatus = "paid" }, shape = RoundedCornerShape(8.dp), label = { Text("Lunas") })
                    FilterChip(selected = paymentStatus == "unpaid", onClick = { paymentStatus = "unpaid" }, shape = RoundedCornerShape(8.dp), label = { Text("Tempo") })
                }

                if (paymentStatus == "paid") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        state.accountBalances.forEach { acc ->
                            FilterChip(
                                selected = selectedAccountId == acc.accountId,
                                onClick = { selectedAccountId = acc.accountId },
                                shape = RoundedCornerShape(8.dp),
                                label = { Text(acc.name) },
                            )
                        }
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(supplier, paymentStatus, selectedAccountId, draftItems.toList(), note) },
                enabled = draftItems.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                modifier = Modifier.testTag("confirm_purchase_button"),
            ) {
                Text("Simpan Belanja")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = PosInk) } },
    )
}

@Composable
private fun StockMovementsTab(state: WarungUiState) {
    val ingMap = remember(state.ingredients) { state.ingredients.associateBy { it.id } }
    if (state.stockMovements.isEmpty()) {
        EmptyStateView(
            title = "Belum Ada Catatan Stok",
            description = "Setiap belanja bahan, pemakaian dapur, atau penyesuaian stok akan tercatat di sini.",
            icon = Icons.Outlined.History,
            modifier = Modifier.padding(top = 12.dp),
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(PosSurface),
    ) {
        items(state.stockMovements, key = { it.id }) { mv ->
            val ing = ingMap[mv.ingredientId]
            val unit = ing?.baseUnit ?: ""
            val isPositive = mv.quantity > BigDecimal.ZERO
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        ing?.name ?: "Bahan",
                        style = MaterialTheme.typography.titleSmall,
                        color = PosInk,
                    )
                    Text(
                        "${mv.movementType.label}${if (mv.note.isNotBlank()) " • ${mv.note}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PosInkSecondary,
                    )
                    Text(
                        Formatters.formatDisplayTimestamp(mv.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = PosMuted,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = (if (isPositive) "+" else "") + Formatters.formatStock(mv.quantity, unit),
                    style = MoneySmallStyle,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPositive) PosPositive else PosNegative,
                )
            }
            PosHairlineDivider(startIndent = 16.dp)
        }
    }
}
