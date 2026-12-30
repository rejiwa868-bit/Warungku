package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.domain.Ingredient
import com.example.domain.PurchaseItemDraft
import com.example.domain.StockMovementType
import com.example.domain.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErpStockHealthGauge
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FinexyBentoCard
import com.example.ui.components.FinexySectionHeader
import com.example.ui.components.FinexyTableHeaderBar
import com.example.ui.components.FinexyTableHeaderText
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StatusBadge
import com.example.ui.state.WarungUiState
import com.example.ui.theme.FinexyAmberText
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralBorder
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyGreenDot
import com.example.ui.theme.FinexyGreenText
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyPearl
import com.example.ui.theme.FinexyRedDot
import com.example.ui.theme.FinexyRedText
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.bentoFrostedGlass
import com.example.ui.theme.bentoInteractive
import com.example.ui.theme.bentoStaggeredReveal
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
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
    val tabs = listOf("Stok Bahan", "Belanja Bahan", "Catatan Stok", "Menu & Resep")

    Column(modifier = Modifier.fillMaxSize()) {
        // Floating Frosted Pill Tab Bar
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
                            label = "inv_tab_bg",
                        )
                        val pillText by animateColorAsState(
                            targetValue = if (selected) FinexyWhite else FinexyMuted,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                            label = "inv_tab_text",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(shape)
                                .background(pillBg, shape)
                                .bentoInteractive(shape = shape, highlightColor = FinexyCoralMid) { selectedTab = idx }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("inv_tab_$idx"),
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

    val lowCount = state.ingredients.count { it.isLowStock }
    val filtered = state.ingredients.filter { ing ->
        val matchesQuery = search.isBlank() || ing.name.contains(search, ignoreCase = true)
        val matchesLow = !lowStockOnly || ing.isLowStock
        matchesQuery && matchesLow
    }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            FinexyBentoCard(frosted = true, contentPadding = PaddingValues(12.dp), modifier = Modifier.bentoStaggeredReveal(0)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    KpiMetricCard(
                        title = "Total Jenis Bahan",
                        value = "${state.ingredients.size}",
                        subtitle = "Bahan baku aktif",
                        icon = Icons.Outlined.Inventory2,
                        coralHero = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    KpiMetricCard(
                        title = "Stok Menipis",
                        value = "$lowCount",
                        subtitle = if (lowCount > 0) "Perlu segera beli" else "Semua stok aman",
                        icon = Icons.Outlined.WarningAmber,
                        accentColor = if (lowCount > 0) FinexyRedText else FinexyGreenText,
                        isPositiveDelta = lowCount == 0,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }

        // Search + Add + Filter Pill Toolbar
        item {
            FinexyBentoCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Cari bahan baku...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = FinexyMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).testTag("inv_search_input"),
                    )
                    Button(
                        onClick = {
                            editTarget = null
                            showEditDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(52.dp).testTag("add_ingredient_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bahan")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !lowStockOnly,
                        onClick = { lowStockOnly = false },
                        label = { Text("Semua (${state.ingredients.size})") },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FinexyCharcoal,
                            selectedLabelColor = FinexyWhite,
                            containerColor = FinexyPearl,
                            labelColor = FinexyMuted,
                        ),
                    )
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = !lowStockOnly },
                        label = { Text("Stok Menipis ($lowCount)") },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FinexyCoralMid,
                            selectedLabelColor = FinexyWhite,
                            containerColor = FinexyPearl,
                            labelColor = FinexyMuted,
                        ),
                        modifier = Modifier.testTag("filter_low_stock_chip"),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Bahan Baku Tidak Ditemukan",
                    description = "Ubah kata kunci pencarian atau tambahkan bahan baku baru.",
                    icon = Icons.Outlined.Inventory2,
                )
            }
        } else {
            item {
                FinexyBentoCard(contentPadding = PaddingValues(10.dp)) {
                    FinexyTableHeaderBar {
                        FinexyTableHeaderText("Nama Bahan & Harga Beli", modifier = Modifier.weight(1.3f))
                        FinexyTableHeaderText("Sisa Stok", modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
                        Spacer(Modifier.width(8.dp))
                        FinexyTableHeaderText("Status", modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
                    }
                }
            }
            itemsIndexed(filtered, key = { _, it -> it.id }) { _, ing ->
                FinexyBentoCard(
                    activeBorder = ing.isLowStock,
                    borderColor = if (ing.isLowStock) FinexyCoralBorder else FinexyBorder,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(ing.name, style = MaterialTheme.typography.titleMedium, color = FinexyCharcoal)
                            Text(
                                "Harga Rata-Rata: ${Formatters.formatRupiah(ing.averageCost)} / ${ing.baseUnit}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMono,
                                color = FinexyMuted,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                Formatters.formatStock(ing.currentStock, ing.baseUnit),
                                style = MoneySmallStyle,
                                fontFamily = JetBrainsMono,
                                color = if (ing.isLowStock) FinexyCoralMid else FinexyCharcoal,
                            )
                            Text(
                                "Min: ${Formatters.formatStock(ing.minimumStock, ing.baseUnit)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMono,
                                color = FinexyMuted,
                            )
                        }
                        StatusBadge(
                            text = if (ing.isLowStock) "Menipis" else "Aman",
                            tone = if (ing.isLowStock) BadgeTone.WARNING else BadgeTone.SUCCESS,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    ErpStockHealthGauge(
                        currentStock = ing.currentStock,
                        minimumStock = ing.minimumStock,
                        isLow = ing.isLowStock,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = {
                            editTarget = ing
                            showEditDialog = true
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Ubah ${ing.name}", tint = FinexyCharcoal)
                        }
                        OutlinedButton(
                            onClick = { adjustTarget = ing },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, FinexyCoralBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = FinexyCoralSoft,
                                contentColor = FinexyCoralMid,
                            ),
                            modifier = Modifier.testTag("adjust_stock_${ing.id}"),
                        ) {
                            Icon(Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cek / Sesuaikan")
                        }
                    }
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
        containerColor = FinexyWhite,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Sesuaikan Stok: ${ingredient.name}", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Stok saat ini: ${Formatters.formatStock(ingredient.currentStock, ingredient.baseUnit)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMono,
                    color = FinexyCoralMid,
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    allowedTypes.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FinexyCharcoal,
                                selectedLabelColor = FinexyWhite,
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
                    modifier = Modifier.fillMaxWidth().testTag("stock_adjust_qty_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Catatan / Alasan (Wajib)") },
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth().testTag("stock_adjust_note_input"),
                )
                if (qty > BigDecimal.ZERO && validation is ValidationResult.Invalid) {
                    Text(validation.reason, color = FinexyRedText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedType, qty, noteInput) },
                enabled = validation is ValidationResult.Valid,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = FinexyCoralMid),
                modifier = Modifier.testTag("confirm_stock_adjust_button"),
            ) {
                Text("Simpan Perubahan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IngredientEditDialog(
    existing: Ingredient?,
    categories: List<com.example.domain.IngredientCategory>,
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
        containerColor = FinexyWhite,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Bahan Baku" else "Ubah Bahan Baku", style = MaterialTheme.typography.headlineSmall) },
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
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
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
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Bahan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Satuan Dasar (kg, liter, potong)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = minStock,
                    onValueChange = { minStock = it },
                    label = { Text("Batas Stok Minimum") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = avgCost,
                    onValueChange = { avgCost = it.filter { c -> c.isDigit() } },
                    label = { Text("Harga Rata-Rata Awal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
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
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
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
        FinexySectionHeader(
            title = "Catatan Belanja Bahan",
            subtitle = "Belanja ke pemasok & tagihan tempo",
            modifier = Modifier.padding(12.dp),
            trailing = {
                Button(
                    onClick = { showCreatePurchase = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                    modifier = Modifier.testTag("new_purchase_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Belanja Bahan")
                }
            },
        )

        if (state.purchases.isEmpty()) {
            Box(modifier = Modifier.padding(12.dp)) {
                EmptyStateView(
                    title = "Belum Ada Pembelian Bahan",
                    description = "Catat belanja pasar/supplier untuk menambah stok dan memperbarui harga rata-rata bahan.",
                    icon = Icons.Outlined.ShoppingBag,
                    actionLabel = "Catat Pembelian",
                    onAction = { showCreatePurchase = true },
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.purchases, key = { it.id }) { po ->
                    val isPaid = po.paymentStatus == "paid"
                    FinexyBentoCard(
                        borderColor = if (isPaid) FinexyBorder else FinexyCoralBorder,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        FinexyTableHeaderBar {
                            Text(
                                po.purchaseNumber,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMono,
                                color = FinexyCharcoal,
                                modifier = Modifier.weight(1f),
                            )
                            StatusBadge(
                                text = if (isPaid) "Lunas" else "Utang",
                                tone = if (isPaid) BadgeTone.SUCCESS else BadgeTone.WARNING,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "${Formatters.formatDisplayDate(po.purchaseDate)} • ${po.supplierName.ifBlank { "Supplier Umum" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinexyMuted,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RupiahAmountText(po.totalAmount, color = FinexyCharcoal)
                            if (!isPaid) {
                                OutlinedButton(
                                    onClick = { settleTargetId = po.id },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, FinexyCoralBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = FinexyCoralSoft,
                                        contentColor = FinexyCoralMid,
                                    ),
                                ) {
                                    Text("Lunasi Utang")
                                }
                            }
                        }
                    }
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
            containerColor = FinexyWhite,
            shape = MaterialTheme.shapes.large,
            onDismissRequest = { settleTargetId = null },
            title = { Text("Lunasi Utang Pembelian", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pilih akun kas yang digunakan untuk pelunasan:", style = MaterialTheme.typography.bodySmall)
                    state.accountBalances.forEach { acc ->
                        FilterChip(
                            selected = chosenAcc == acc.accountId,
                            onClick = { chosenAcc = acc.accountId },
                            shape = RoundedCornerShape(50),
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
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal),
                ) { Text("Bayar & Lunasi") }
            },
            dismissButton = { TextButton(onClick = { settleTargetId = null }) { Text("Batal") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
        containerColor = FinexyWhite,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Catat Belanja Bahan", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text("Nama Pemasok / Pasar") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                ExposedDropdownMenuBox(expanded = ingExpanded, onExpandedChange = { ingExpanded = it }) {
                    OutlinedTextField(
                        value = selectedIng?.name ?: "Pilih Bahan",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Bahan Baku") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ingExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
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
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = unitPriceInput,
                        onValueChange = { unitPriceInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Harga / Satuan") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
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
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("+ Tambah ke Daftar Belanja")
                }

                if (draftItems.isNotEmpty()) {
                    HorizontalDivider(color = FinexyBorder)
                    draftItems.forEachIndexed { idx, item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${idx + 1}. ${item.ingredient.name} (${Formatters.formatStock(item.qty, item.unit)})", style = MaterialTheme.typography.bodySmall)
                            Text(Formatters.formatRupiah(item.subtotal), style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono)
                        }
                    }
                    Text(
                        "Total Belanja: ${Formatters.formatRupiah(FinancialEngine.calculatePurchaseTotal(draftItems))}",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMono,
                        color = FinexyCoralMid,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = paymentStatus == "paid", onClick = { paymentStatus = "paid" }, shape = RoundedCornerShape(50), label = { Text("Bayar Lunas") })
                    FilterChip(selected = paymentStatus == "unpaid", onClick = { paymentStatus = "unpaid" }, shape = RoundedCornerShape(50), label = { Text("Utang (Tempo)") })
                }

                if (paymentStatus == "paid") {
                    Column {
                        state.accountBalances.forEach { acc ->
                            FilterChip(
                                selected = selectedAccountId == acc.accountId,
                                onClick = { selectedAccountId = acc.accountId },
                                shape = RoundedCornerShape(50),
                                label = { Text(acc.name) },
                            )
                        }
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(supplier, paymentStatus, selectedAccountId, draftItems.toList(), note) },
                enabled = draftItems.isNotEmpty(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = FinexyCoralMid),
                modifier = Modifier.testTag("confirm_purchase_button"),
            ) {
                Text("Simpan Pembelian")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun StockMovementsTab(state: WarungUiState) {
    val ingMap = remember(state.ingredients) { state.ingredients.associateBy { it.id } }
    if (state.stockMovements.isEmpty()) {
        Box(modifier = Modifier.padding(12.dp)) {
            EmptyStateView(
                title = "Belum Ada Catatan Stok",
                description = "Setiap belanja bahan, pemakaian dapur, atau penyesuaian stok akan tercatat otomatis di sini.",
                icon = Icons.Outlined.History,
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FinexyBentoCard(contentPadding = PaddingValues(10.dp)) {
                FinexyTableHeaderBar {
                    FinexyTableHeaderText("Catatan Perubahan Stok", modifier = Modifier.weight(1f))
                    FinexyTableHeaderText("Jumlah", textAlign = TextAlign.End)
                }
            }
        }
        items(state.stockMovements, key = { it.id }) { mv ->
            val ing = ingMap[mv.ingredientId]
            val unit = ing?.baseUnit ?: ""
            val isPositive = mv.quantity > BigDecimal.ZERO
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
                            Text(ing?.name ?: "Bahan", style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                            Text("${mv.movementType.label} • ${mv.note}", style = MaterialTheme.typography.bodySmall, color = FinexyMuted)
                            Text(Formatters.formatDisplayTimestamp(mv.createdAt), style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMono, color = FinexyMuted)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(
                        text = (if (isPositive) "+" else "") + Formatters.formatStock(mv.quantity, unit),
                        tone = if (isPositive) BadgeTone.SUCCESS else BadgeTone.ERROR,
                    )
                }
            }
        }
    }
}
