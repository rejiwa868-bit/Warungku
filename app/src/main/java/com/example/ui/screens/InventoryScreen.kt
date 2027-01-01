package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.core.ValidationResult
import com.example.domain.BusinessUnit
import com.example.domain.CashAccountBalance
import com.example.domain.CateringOrder
import com.example.domain.Ingredient
import com.example.domain.IngredientCategory
import com.example.domain.PurchaseItemDraft
import com.example.domain.PurchaseRecord
import com.example.domain.StockMovement
import com.example.domain.StockMovementType
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PosSectionHeader
import com.example.ui.components.PosUnderlineTabs
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StatusBadge
import com.example.ui.components.StockLevelBar
import com.example.ui.components.WarungCard
import com.example.ui.state.WarungAction
import com.example.ui.state.rememberWarungSlice
import com.example.ui.state.rememberWarungStore
import com.example.ui.swiftui.BentoCard
import com.example.ui.swiftui.BentoEqualRow
import com.example.ui.swiftui.BentoStatTile
import com.example.ui.swiftui.BentoTone
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftChip
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftPickerRow
import com.example.ui.swiftui.SwiftPickerSheet
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftSheet
import com.example.ui.swiftui.SwiftTextField
import com.example.ui.theme.CodeMonoSmallStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.ui.theme.warungStrokes
import java.math.BigDecimal

@Composable
fun InventoryScreen() {
    val store = rememberWarungStore()
    val colors = MaterialTheme.warungColors

    val catalog = rememberWarungSlice { it.catalog }
    val ops = rememberWarungSlice { it.operations }
    val cateringOrders = rememberWarungSlice { it.catering.orders }
    val feedback = rememberWarungSlice { it.feedback }

    if (feedback.isDataLoading && catalog.ingredients.isEmpty()) {
        LoadingStateView("Menyiapkan daftar bahan...")
        return
    }
    if (feedback.dataError != null && catalog.ingredients.isEmpty()) {
        ErrorStateView(feedback.dataError, onRetry = { store.send(WarungAction.System.RefreshAll) })
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Sisa Bahan", "Belanja Pasar", "Keluar Masuk", "Menu")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        PosUnderlineTabs(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            tabTag = { idx -> "inv_tab_$idx" },
        )

        when (selectedTab) {
            0 -> IngredientsStockTab(
                ingredients = catalog.ingredients,
                ingredientCategories = catalog.ingredientCategories,
                onAction = store::send,
            )
            1 -> PurchasesTab(
                purchases = ops.purchases,
                ingredients = catalog.ingredients,
                accountBalances = ops.accountBalances,
                cateringOrders = cateringOrders,
                onAction = store::send,
            )
            2 -> StockMovementsTab(
                ingredients = catalog.ingredients,
                stockMovements = ops.stockMovements,
            )
            3 -> MenuRecipeSection()
        }
    }
}

@Composable
private fun IngredientsStockTab(
    ingredients: List<Ingredient>,
    ingredientCategories: List<IngredientCategory>,
    onAction: (WarungAction.Inventory) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var search by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(false) }
    var adjustTarget by remember { mutableStateOf<Ingredient?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Ingredient?>(null) }

    val lowCount = remember(ingredients) { ingredients.count { it.isLowStock } }
    val stockValue = remember(ingredients) {
        ingredients.fold(BigDecimal.ZERO) { acc, ing ->
            acc + (ing.currentStock.max(BigDecimal.ZERO) * ing.averageCost)
        }
    }
    val filtered = remember(ingredients, search, lowStockOnly) {
        ingredients.filter { ing ->
            val matchesQuery = search.isBlank() || ing.name.contains(search, ignoreCase = true)
            val matchesLow = !lowStockOnly || ing.isLowStock
            matchesQuery && matchesLow
        }
    }

    val layout = MaterialTheme.warungLayout
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = layout.screenHorizontalPadding, vertical = layout.itemSpacing),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SwiftTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Cari bahan masakan...",
                    leadingIcon = Icons.Outlined.Search,
                    inputTag = "inv_search_input",
                    modifier = Modifier.weight(1f),
                )
                SwiftButton(
                    label = "Bahan",
                    icon = Icons.Outlined.Add,
                    style = SwiftButtonStyle.PRIMARY,
                    onClick = {
                        editTarget = null
                        showEditDialog = true
                    },
                    modifier = Modifier.testTag("add_ingredient_button"),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SwiftChip(
                    label = "Semua (${ingredients.size})",
                    selected = !lowStockOnly,
                    onClick = { lowStockOnly = false },
                )
                SwiftChip(
                    label = "Hampir Habis ($lowCount)",
                    selected = lowStockOnly,
                    onClick = { lowStockOnly = !lowStockOnly },
                    modifier = Modifier.testTag("filter_low_stock_chip"),
                )
            }
        }
        HorizontalDivider(thickness = MaterialTheme.warungStrokes.hairline, color = colors.border)

        if (filtered.isEmpty()) {
            EmptyStateView(
                title = "Bahan Tidak Ditemukan",
                description = "Coba kata lain atau tambahkan bahan baru.",
                icon = Icons.Outlined.Inventory2,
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
                item(key = "inv_bento_summary") {
                    BentoEqualRow(spacing = 8.dp) {
                        BentoStatTile(
                            title = "Total Bahan",
                            value = "${ingredients.size}",
                            subtitle = "Item aktif",
                            icon = Icons.Outlined.Inventory2,
                            tone = BentoTone.ACCENT,
                            onClick = { lowStockOnly = false },
                            modifier = Modifier.weight(1f),
                        )
                        BentoStatTile(
                            title = "Hampir Habis",
                            value = "$lowCount",
                            subtitle = if (lowCount > 0) "Perlu belanja" else "Semua aman",
                            tone = if (lowCount > 0) BentoTone.WARNING else BentoTone.POSITIVE,
                            valueColor = if (lowCount > 0) colors.warningDark else colors.positiveDark,
                            onClick = { lowStockOnly = !lowStockOnly },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "inv_bento_value") {
                    BentoStatTile(
                        title = "Estimasi Nilai Stok Gudang",
                        value = Formatters.formatRupiah(stockValue),
                        subtitle = "Berdasarkan harga beli rata-rata",
                        icon = Icons.Outlined.ShoppingBag,
                        tone = BentoTone.INFO,
                    )
                }
                val lowStockList = ingredients.filter { it.isLowStock }
                if (lowStockList.isNotEmpty()) {
                    item(key = "inv_auto_shopping_list") {
                        val context = LocalContext.current
                        val recommendedItems = lowStockList.map { ing ->
                            val targetQty = (ing.minimumStock * BigDecimal(2)).max(ing.minimumStock + BigDecimal.ONE)
                            val buyQty = (targetQty - ing.currentStock).max(BigDecimal.ONE)
                            val estCost = buyQty * ing.averageCost
                            Triple(ing, buyQty, estCost)
                        }
                        val totalEstBuy = recommendedItems.fold(BigDecimal.ZERO) { acc, t -> acc + t.third }
                        BentoCard(
                            tone = BentoTone.WARNING,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.testTag("inv_shopping_list_card"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Rekomendasi Daftar Belanja",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink,
                                    )
                                    Text(
                                        text = "${recommendedItems.size} bahan kurang • Est. ${Formatters.formatRupiah(totalEstBuy)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.warningDark,
                                    )
                                }
                                SwiftButton(
                                    label = "Kirim WA",
                                    icon = Icons.Outlined.Share,
                                    style = SwiftButtonStyle.TINTED,
                                    onClick = {
                                        val shareText = buildString {
                                            appendLine("Daftar Belanja Warung Tiga Siti (${Formatters.formatDisplayDate(Formatters.todayJakartaDate())})")
                                            appendLine()
                                            recommendedItems.forEach { (ing, buyQty, estCost) ->
                                                appendLine("• ${ing.name}: beli ${Formatters.formatStock(buyQty, ing.baseUnit)} (est. ${Formatters.formatRupiah(estCost)})")
                                            }
                                            appendLine()
                                            append("Estimasi Total: ${Formatters.formatRupiah(totalEstBuy)}")
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Bagikan daftar belanja"))
                                    },
                                    modifier = Modifier.testTag("inv_share_shopping_list_btn"),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            recommendedItems.take(4).forEach { (ing, buyQty, _) ->
                                Text(
                                    text = "• ${ing.name}: stok ${Formatters.formatStock(ing.currentStock, ing.baseUnit)} → saran beli ${Formatters.formatStock(buyQty, ing.baseUnit)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (recommendedItems.size > 4) {
                                Text(
                                    text = "+${recommendedItems.size - 4} bahan lainnya dalam daftar kirim",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
                                )
                            }
                        }
                    }
                }
                items(filtered, key = { it.id }, contentType = { "ingredient_card" }) { ing ->
                    WarungCard(
                        borderColor = if (ing.isLowStock) colors.warning.copy(alpha = 0.4f) else colors.border,
                        contentPadding = PaddingValues(layout.cardPaddingCompact),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ing.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (ing.isLowStock) {
                                        Spacer(Modifier.width(6.dp))
                                        StatusBadge(text = "Hampir Habis", tone = BadgeTone.WARNING)
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Harga beli rata-rata ${Formatters.formatRupiah(ing.averageCost)} / ${ing.baseUnit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Formatters.formatStock(ing.currentStock, ing.baseUnit),
                                    style = MoneySmallStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ing.isLowStock) colors.warning else colors.positive,
                                )
                                Text(
                                    text = "Min ${Formatters.formatStock(ing.minimumStock, ing.baseUnit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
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
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            SwiftButton(
                                label = "Ubah Jumlah",
                                style = if (ing.isLowStock) SwiftButtonStyle.TINTED else SwiftButtonStyle.SECONDARY,
                                onClick = { adjustTarget = ing },
                                modifier = Modifier.testTag("adjust_stock_${ing.id}"),
                            )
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
                onAction(WarungAction.Inventory.AdjustStock(target, type, qty, note))
                adjustTarget = null
            },
        )
    }

    if (showEditDialog) {
        IngredientEditDialog(
            existing = editTarget,
            categories = ingredientCategories,
            onDismiss = { showEditDialog = false },
            onSave = { catId, name, unit, minStock, avgCost ->
                onAction(
                    WarungAction.Inventory.SaveIngredient(
                        existingId = editTarget?.id,
                        categoryId = catId,
                        name = name,
                        baseUnit = unit,
                        minimumStock = minStock,
                        averageCost = avgCost,
                    ),
                )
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
    val colors = MaterialTheme.warungColors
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

    SwiftSheet(
        title = "Ubah Jumlah: ${ingredient.name}",
        onDismiss = onDismiss,
        trailingLabel = "Simpan",
        trailingEnabled = validation is ValidationResult.Valid,
        trailingTag = "confirm_stock_adjust_button",
        onTrailingClick = { onConfirm(selectedType, qty, noteInput) },
    ) {
        Text(
            "Sisa sekarang: ${Formatters.formatStock(ingredient.currentStock, ingredient.baseUnit)}",
            style = MoneySmallStyle,
            fontWeight = FontWeight.SemiBold,
            color = colors.accent,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            allowedTypes.forEach { t ->
                SwiftChip(
                    label = t.label,
                    selected = selectedType == t,
                    onClick = { selectedType = t },
                )
            }
        }
        SwiftTextField(
            value = qtyInput,
            onValueChange = { qtyInput = it },
            label = "Jumlah (${ingredient.baseUnit})",
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            inputTag = "stock_adjust_qty_input",
        )
        SwiftTextField(
            value = noteInput,
            onValueChange = { noteInput = it },
            label = "Keterangan / Alasan (Wajib)",
            placeholder = "Misal: terpakai masak harian",
            singleLine = false,
            minLines = 2,
            inputTag = "stock_adjust_note_input",
        )
        if (qty > BigDecimal.ZERO && validation is ValidationResult.Invalid) {
            Text(validation.reason, color = colors.negative, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun IngredientEditDialog(
    existing: Ingredient?,
    categories: List<IngredientCategory>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, BigDecimal, BigDecimal) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var selectedCatId by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var catExpanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var unit by remember { mutableStateOf(existing?.baseUnit ?: "kg") }
    var minStock by remember { mutableStateOf(existing?.minimumStock?.stripTrailingZeros()?.toPlainString() ?: "5") }
    var avgCost by remember { mutableStateOf(existing?.averageCost?.setScale(0)?.toPlainString() ?: "0") }

    SwiftSheet(
        title = if (existing == null) "Tambah Bahan" else "Ubah Bahan",
        onDismiss = onDismiss,
        trailingLabel = "Simpan",
        trailingEnabled = selectedCatId.isNotBlank() && name.isNotBlank() && unit.isNotBlank(),
        onTrailingClick = {
            onSave(
                selectedCatId,
                name,
                unit,
                minStock.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO,
                avgCost.toBigDecimalOrNull() ?: BigDecimal.ZERO,
            )
        },
    ) {
        val catName = categories.firstOrNull { it.id == selectedCatId }?.name ?: "Pilih Jenis Bahan"
        SwiftSection {
            SwiftPickerRow(
                label = "Jenis Bahan",
                selectedValue = catName,
                onClick = { catExpanded = true },
            )
        }
        SwiftTextField(value = name, onValueChange = { name = it }, label = "Nama Bahan", placeholder = "Misal: Beras")
        SwiftTextField(value = unit, onValueChange = { unit = it }, label = "Satuan (kg, liter, potong)", placeholder = "kg")
        SwiftTextField(
            value = minStock,
            onValueChange = { minStock = it },
            label = "Ingatkan Jika Sisa Kurang Dari",
            placeholder = "5",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        SwiftTextField(
            value = avgCost,
            onValueChange = { avgCost = it.filter { c -> c.isDigit() } },
            label = "Harga Beli Perkiraan (Rp)",
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }

    if (catExpanded) {
        SwiftPickerSheet(
            title = "Pilih Jenis Bahan",
            options = categories,
            selectedOption = categories.firstOrNull { it.id == selectedCatId },
            labelOf = { it.name },
            onSelect = { selectedCatId = it.id },
            onDismiss = { catExpanded = false },
        )
    }
}

@Composable
private fun PurchasesTab(
    purchases: List<PurchaseRecord>,
    ingredients: List<Ingredient>,
    accountBalances: List<CashAccountBalance>,
    cateringOrders: List<CateringOrder>,
    onAction: (WarungAction.Inventory) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var showCreatePurchase by remember { mutableStateOf(false) }
    var settleTargetId by remember { mutableStateOf<String?>(null) }

    val layout = MaterialTheme.warungLayout
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = layout.screenHorizontalPadding, vertical = layout.itemSpacing),
        ) {
            PosSectionHeader(
                title = "Belanja Pasar",
                subtitle = "Catatan belanja & bon bayar nanti",
                trailing = {
                    SwiftButton(
                        label = "Belanja",
                        icon = Icons.Outlined.Add,
                        style = SwiftButtonStyle.PRIMARY,
                        onClick = { showCreatePurchase = true },
                        modifier = Modifier.testTag("new_purchase_button"),
                    )
                },
            )
        }
        HorizontalDivider(thickness = MaterialTheme.warungStrokes.hairline, color = colors.border)

        if (purchases.isEmpty()) {
            EmptyStateView(
                title = "Belum Ada Catatan Belanja",
                description = "Catat belanja pasar atau toko supaya sisa bahan bertambah otomatis.",
                icon = Icons.Outlined.ShoppingBag,
                actionLabel = "Catat Belanja",
                onAction = { showCreatePurchase = true },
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
                items(purchases, key = { it.id }, contentType = { "purchase_card" }) { po ->
                    val isPaid = po.paymentStatus == "paid"
                    WarungCard(contentPadding = PaddingValues(layout.cardPadding)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                po.purchaseNumber,
                                style = CodeMonoSmallStyle,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink,
                            )
                            StatusBadge(
                                text = if (isPaid) "Sudah Bayar" else "Bon",
                                tone = if (isPaid) BadgeTone.SUCCESS else BadgeTone.WARNING,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${Formatters.formatDisplayDate(po.purchaseDate)} • ${po.supplierName.ifBlank { "Pasar / Toko" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RupiahAmountText(po.totalAmount, color = colors.ink)
                            if (!isPaid) {
                                SwiftButton(
                                    label = "Bayar Bon",
                                    style = SwiftButtonStyle.TINTED,
                                    onClick = { settleTargetId = po.id },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePurchase) {
        NewPurchaseDialog(
            ingredients = ingredients,
            accountBalances = accountBalances,
            cateringOrders = cateringOrders.filter { it.orderStatus.isActiveOrder },
            onDismiss = { showCreatePurchase = false },
            onSave = { action ->
                onAction(action)
                showCreatePurchase = false
            },
        )
    }

    val settleId = settleTargetId
    if (settleId != null) {
        var chosenAcc by remember { mutableStateOf(accountBalances.firstOrNull()?.accountId.orEmpty()) }
        SwiftSheet(
            title = "Bayar Bon Belanja",
            onDismiss = { settleTargetId = null },
            trailingLabel = "Bayar",
            trailingEnabled = chosenAcc.isNotBlank(),
            onTrailingClick = {
                onAction(WarungAction.Inventory.SettlePurchasePayable(settleId, chosenAcc))
                settleTargetId = null
            },
        ) {
            Text("Pilih pakai uang mana untuk bayar bon:", style = MaterialTheme.typography.bodySmall, color = colors.muted)
            accountBalances.forEach { acc ->
                SwiftChip(
                    label = "${acc.name} (${Formatters.formatRupiah(acc.currentBalance)})",
                    selected = chosenAcc == acc.accountId,
                    onClick = { chosenAcc = acc.accountId },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewPurchaseDialog(
    ingredients: List<Ingredient>,
    accountBalances: List<CashAccountBalance>,
    cateringOrders: List<CateringOrder>,
    onDismiss: () -> Unit,
    onSave: (WarungAction.Inventory.PostPurchase) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var supplier by remember { mutableStateOf("") }
    var paymentStatus by remember { mutableStateOf("paid") }
    var selectedAccountId by remember { mutableStateOf(accountBalances.firstOrNull()?.accountId.orEmpty()) }
    var selectedUnit by remember { mutableStateOf(BusinessUnit.WARUNG) }
    var selectedOrderId by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    val draftItems = remember { mutableStateListOf<PurchaseItemDraft>() }

    var selectedIng by remember { mutableStateOf(ingredients.firstOrNull()) }
    var ingExpanded by remember { mutableStateOf(false) }
    var qtyInput by remember { mutableStateOf("1") }
    var unitPriceInput by remember { mutableStateOf("") }

    SwiftSheet(
        title = "Catat Belanja Pasar",
        onDismiss = onDismiss,
        trailingLabel = "Simpan",
        trailingEnabled = draftItems.isNotEmpty(),
        trailingTag = "confirm_purchase_button",
        onTrailingClick = {
            onSave(
                WarungAction.Inventory.PostPurchase(
                    supplierName = supplier,
                    paymentStatus = paymentStatus,
                    cashAccountId = selectedAccountId,
                    items = draftItems.toList(),
                    note = note,
                    businessUnit = selectedUnit,
                    cateringOrderId = if (selectedUnit == BusinessUnit.CATERING) selectedOrderId else null,
                    purchasePurpose = if (selectedUnit == BusinessUnit.CATERING) "catering_order" else "general",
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
            Text("Order Catering (opsional):", style = MaterialTheme.typography.labelSmall, color = colors.muted)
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
        SwiftTextField(value = supplier, onValueChange = { supplier = it }, label = "Nama Toko / Pasar", placeholder = "Misal: Pasar Baru")

        SwiftSection {
            SwiftPickerRow(
                label = "Nama Bahan",
                selectedValue = selectedIng?.name ?: "Pilih Bahan",
                onClick = { ingExpanded = true },
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SwiftTextField(
                value = qtyInput,
                onValueChange = { qtyInput = it },
                label = "Jumlah (${selectedIng?.baseUnit ?: ""})",
                placeholder = "1",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            SwiftTextField(
                value = unitPriceInput,
                onValueChange = { unitPriceInput = it.filter { c -> c.isDigit() } },
                label = "Harga / Satuan",
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }

        SwiftButton(
            label = "+ Tambah ke Daftar Belanja",
            style = SwiftButtonStyle.TINTED,
            fullWidth = true,
            onClick = {
                val ing = selectedIng ?: return@SwiftButton
                val q = qtyInput.replace(',', '.').toBigDecimalOrNull() ?: return@SwiftButton
                val p = unitPriceInput.toBigDecimalOrNull() ?: return@SwiftButton
                if (q > BigDecimal.ZERO && p >= BigDecimal.ZERO) {
                    draftItems.add(PurchaseItemDraft(ing, q, ing.baseUnit, BigDecimal.ONE, p))
                    qtyInput = "1"
                    unitPriceInput = ""
                }
            },
        )

        if (draftItems.isNotEmpty()) {
            SwiftDivider()
            draftItems.forEachIndexed { idx, item ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${idx + 1}. ${item.ingredient.name} (${Formatters.formatStock(item.qty, item.unit)})", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    Text(Formatters.formatRupiah(item.subtotal), style = MoneySmallStyle, color = colors.ink)
                }
            }
            Text(
                "Total: ${Formatters.formatRupiah(FinancialEngine.calculatePurchaseTotal(draftItems))}",
                style = MoneySmallStyle,
                fontWeight = FontWeight.SemiBold,
                color = colors.accent,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SwiftChip(label = "Bayar Langsung", selected = paymentStatus == "paid", onClick = { paymentStatus = "paid" })
            SwiftChip(label = "Bon (Bayar Nanti)", selected = paymentStatus == "unpaid", onClick = { paymentStatus = "unpaid" })
        }

        if (paymentStatus == "paid") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                accountBalances.forEach { acc ->
                    SwiftChip(
                        label = acc.name,
                        selected = selectedAccountId == acc.accountId,
                        onClick = { selectedAccountId = acc.accountId },
                    )
                }
            }
        }
        SwiftTextField(value = note, onValueChange = { note = it }, label = "Catatan", placeholder = "Opsional...")
    }

    if (ingExpanded) {
        SwiftPickerSheet(
            title = "Pilih Bahan Belanja",
            options = ingredients,
            selectedOption = selectedIng,
            labelOf = { "${it.name} (${it.baseUnit})" },
            onSelect = { selectedIng = it },
            onDismiss = { ingExpanded = false },
        )
    }
}

@Composable
private fun StockMovementsTab(
    ingredients: List<Ingredient>,
    stockMovements: List<StockMovement>,
) {
    val colors = MaterialTheme.warungColors
    val ingMap = remember(ingredients) { ingredients.associateBy { it.id } }
    if (stockMovements.isEmpty()) {
        EmptyStateView(
            title = "Belum Ada Catatan Bahan",
            description = "Setiap belanja pasar, bahan dipakai masak, atau perubahan jumlah akan muncul di sini.",
            icon = Icons.Outlined.History,
            modifier = Modifier.padding(top = 12.dp),
        )
        return
    }
    val layout = MaterialTheme.warungLayout
    LazyColumn(
        contentPadding = PaddingValues(horizontal = layout.screenHorizontalPadding, vertical = layout.itemSpacing),
        verticalArrangement = Arrangement.spacedBy(layout.itemSpacing),
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        items(stockMovements, key = { it.id }, contentType = { "movement_card" }) { mv ->
            val ing = ingMap[mv.ingredientId]
            val unit = ing?.baseUnit ?: ""
            val isPositive = mv.quantity > BigDecimal.ZERO
            WarungCard(contentPadding = PaddingValues(horizontal = layout.cardPadding, vertical = layout.cardPaddingCompact)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            ing?.name ?: "Bahan",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink,
                        )
                        Text(
                            "${mv.movementType.label}${if (mv.note.isNotBlank()) " • ${mv.note}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        Text(
                            Formatters.formatDisplayTimestamp(mv.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = (if (isPositive) "+" else "") + Formatters.formatStock(mv.quantity, unit),
                        style = MoneySmallStyle,
                        fontWeight = FontWeight.Bold,
                        color = if (isPositive) colors.positive else colors.negative,
                    )
                }
            }
        }
    }
}
