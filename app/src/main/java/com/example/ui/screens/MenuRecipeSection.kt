package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.domain.Ingredient
import com.example.domain.MenuCategory
import com.example.domain.MenuItem
import com.example.domain.MenuRecipeItem
import com.example.ui.components.BadgeTone
import com.example.ui.components.MenuThumbnail
import com.example.ui.components.PosSection
import com.example.ui.components.PosSectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.WarungCard
import com.example.ui.components.copyMenuPhotoToInternalStorage
import com.example.ui.state.WarungAction
import com.example.ui.state.rememberWarungState
import com.example.ui.state.rememberWarungStore
import com.example.ui.swiftui.SwiftAlert
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftPickerRow
import com.example.ui.swiftui.SwiftPickerSheet
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftSheet
import com.example.ui.swiftui.SwiftTextField
import com.example.ui.swiftui.SwiftToggle
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.ui.theme.warungStrokes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import kotlin.math.roundToInt

@Composable
fun MenuRecipeSection() {
    val store = rememberWarungStore()
    val state = rememberWarungState()
    val colors = MaterialTheme.warungColors

    val settings = state.session.businessSettings
    val catalog = state.catalog

    var showMenuDialog by remember { mutableStateOf(false) }
    var editingMenu by remember { mutableStateOf<MenuItem?>(null) }
    var deleteTargetMenu by remember { mutableStateOf<MenuItem?>(null) }
    var recipeMenu by remember { mutableStateOf<MenuItem?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    val categoryNameMap = remember(catalog.menuCategories) {
        catalog.menuCategories.associate { it.id to it.name }
    }
    val recipesByMenuId = remember(catalog.menuRecipes) {
        catalog.menuRecipes.groupBy { it.menuId }
    }

    val layout = MaterialTheme.warungLayout
    LazyColumn(
        contentPadding = PaddingValues(top = layout.itemSpacing, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(layout.itemSpacing),
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        item {
            PosSection(contentPadding = PaddingValues(horizontal = layout.cardPadding, vertical = layout.cardPaddingCompact)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Kurangi Bahan Otomatis Saat Laku",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                        )
                        Text(
                            "Sisa bahan otomatis berkurang sesuai takaran tiap ada yang beli di kasir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    SwiftToggle(
                        checked = settings?.autoDeductRecipeStock ?: false,
                        onCheckedChange = { checked ->
                            if (settings != null) {
                                store.send(
                                    WarungAction.Reports.UpdateBusinessSettings(
                                        name = settings.businessName,
                                        address = settings.businessAddress,
                                        autoDeductRecipeStock = checked,
                                    ),
                                )
                            }
                        },
                    )
                }
            }
        }

        item {
            WarungCard(
                modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                contentPadding = PaddingValues(layout.cardPadding),
            ) {
                PosSectionHeader(
                    title = "Daftar Menu (${catalog.menus.size})",
                    subtitle = "Harga jual, modal masak & untung per porsi",
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SwiftButton(
                        label = "+ Kategori",
                        style = SwiftButtonStyle.SECONDARY,
                        onClick = { showCategoryDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    SwiftButton(
                        label = "Tambah Menu",
                        icon = Icons.Outlined.Add,
                        style = SwiftButtonStyle.PRIMARY,
                        onClick = {
                            editingMenu = null
                            showMenuDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_menu_button"),
                    )
                }
            }
        }

        items(catalog.menus, key = { it.id }, contentType = { "menu_manage_card" }) { menu ->
            val recipes = recipesByMenuId[menu.id].orEmpty()
            val recipeHpp = remember(recipes) { FinancialEngine.calculateRecipeCostPerPortion(recipes) }
            val effectiveCost = if (recipes.isNotEmpty()) recipeHpp else menu.costEstimate
            val margin = menu.price - effectiveCost
            val marginPct = if (menu.price > BigDecimal.ZERO) {
                (margin.toFloat() / menu.price.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val categoryName = categoryNameMap[menu.categoryId] ?: "Menu"

            WarungCard(
                modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
                contentPadding = PaddingValues(layout.cardPaddingCompact),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MenuThumbnail(
                        categoryId = menu.categoryId,
                        categoryName = categoryName,
                        menuName = menu.name,
                        imageUrl = menu.imageUrl,
                        contentDescription = menu.name,
                        modifier = Modifier
                            .size(layout.thumbnailSize)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = menu.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusBadge(
                                text = if (menu.isActive) "Dijual" else "Disimpan",
                                tone = if (menu.isActive) BadgeTone.SUCCESS else BadgeTone.NEUTRAL,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Harga ${Formatters.formatRupiah(menu.price)} • Modal ${Formatters.formatRupiah(effectiveCost)}",
                            style = MoneySmallStyle,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Untung ${Formatters.formatRupiah(margin)} (${(marginPct * 100).toInt()}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.positive,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                ) {
                    val h = size.height.roundToInt().toFloat()
                    val fillW = (size.width * marginPct).roundToInt().toFloat()
                        .coerceAtLeast(if (marginPct > 0f) 1f else 0f)
                    val radius = h / 2f
                    drawRect(color = colors.subtleBg, size = Size(size.width, h))
                    drawRoundRect(
                        color = colors.positive,
                        size = Size(fillW, h),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SwiftToggle(
                            checked = menu.isActive,
                            onCheckedChange = { nextActive ->
                                store.send(
                                    WarungAction.Inventory.SaveMenu(
                                        existingId = menu.id,
                                        categoryId = menu.categoryId,
                                        name = menu.name,
                                        price = menu.price,
                                        costEstimate = menu.costEstimate,
                                        isActive = nextActive,
                                        imageUrl = menu.imageUrl,
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("toggle_menu_${menu.id}"),
                        )
                        Text(
                            text = if (menu.isActive) "Tersedia" else "Habis",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (menu.isActive) colors.positiveDark else colors.muted,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SwiftButton(
                            label = "Takaran (${recipes.size})",
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            style = SwiftButtonStyle.SECONDARY,
                            onClick = { recipeMenu = menu },
                        )
                        Spacer(Modifier.width(2.dp))
                        IconButton(
                            onClick = {
                                store.send(
                                    WarungAction.Inventory.SaveMenu(
                                        existingId = null,
                                        categoryId = menu.categoryId,
                                        name = "${menu.name} (Salinan)",
                                        price = menu.price,
                                        costEstimate = menu.costEstimate,
                                        isActive = menu.isActive,
                                        imageUrl = menu.imageUrl,
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("duplicate_menu_${menu.id}"),
                        ) {
                            Icon(
                                Icons.Outlined.ContentCopy,
                                contentDescription = "Duplikasi menu ${menu.name}",
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                editingMenu = menu
                                showMenuDialog = true
                            },
                            modifier = Modifier.testTag("edit_menu_${menu.id}"),
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Ubah menu ${menu.name}",
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { deleteTargetMenu = menu },
                            modifier = Modifier.testTag("delete_menu_${menu.id}"),
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus menu ${menu.name}",
                                tint = colors.negative,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMenuDialog) {
        MenuUpsertDialog(
            existing = editingMenu,
            categories = catalog.menuCategories,
            onDismiss = { showMenuDialog = false },
            onSave = { catId, name, price, costEst, active, photoUrl ->
                store.send(
                    WarungAction.Inventory.SaveMenu(
                        existingId = editingMenu?.id,
                        categoryId = catId,
                        name = name,
                        price = price,
                        costEstimate = costEst,
                        isActive = active,
                        imageUrl = photoUrl,
                    ),
                )
                showMenuDialog = false
            },
            onRequestDelete = editingMenu?.let { target ->
                {
                    showMenuDialog = false
                    deleteTargetMenu = target
                }
            },
        )
    }

    val pendingDelete = deleteTargetMenu
    if (pendingDelete != null) {
        SwiftAlert(
            title = "Hapus Menu?",
            message = "Menu \"${pendingDelete.name}\" akan dihapus dari daftar kasir beserta takarannya. Catatan pesanan lama tetap aman tersimpan.",
            confirmLabel = "Ya, Hapus",
            cancelLabel = "Batal",
            isDestructive = true,
            confirmTag = "confirm_delete_menu_button",
            onDismiss = { deleteTargetMenu = null },
            onConfirm = {
                store.send(WarungAction.Inventory.DeleteMenu(pendingDelete.id, pendingDelete.name))
                deleteTargetMenu = null
            },
        )
    }

    if (showCategoryDialog) {
        var catName by remember { mutableStateOf("") }
        SwiftSheet(
            title = "Tambah Kategori Menu",
            onDismiss = { showCategoryDialog = false },
            trailingLabel = "Simpan",
            trailingEnabled = catName.isNotBlank(),
            onTrailingClick = {
                store.send(WarungAction.Inventory.CreateMenuCategory(catName))
                showCategoryDialog = false
            },
        ) {
            SwiftTextField(
                value = catName,
                onValueChange = { catName = it },
                label = "Nama Kategori",
                placeholder = "Misal: Lauk Utama",
            )
        }
    }

    val targetRecipeMenu = recipeMenu
    if (targetRecipeMenu != null) {
        RecipeEditorDialog(
            menu = targetRecipeMenu,
            menuRecipes = catalog.menuRecipes,
            ingredients = catalog.ingredients,
            onDismiss = { recipeMenu = null },
            onAddIngredient = { ingId, qty ->
                store.send(WarungAction.Inventory.AddRecipeIngredient(targetRecipeMenu.id, ingId, qty))
            },
            onDeleteIngredient = { recipeItemId ->
                store.send(WarungAction.Inventory.DeleteRecipeIngredient(recipeItemId))
            },
        )
    }
}

@Composable
private fun MenuUpsertDialog(
    existing: MenuItem?,
    categories: List<MenuCategory>,
    onDismiss: () -> Unit,
    onSave: (String, String, BigDecimal, BigDecimal, Boolean, String?) -> Unit,
    onRequestDelete: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.warungColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var catId by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var catExpanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var price by remember { mutableStateOf(existing?.price?.setScale(0)?.toPlainString().orEmpty()) }
    var costEst by remember { mutableStateOf(existing?.costEstimate?.setScale(0)?.toPlainString() ?: "0") }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }
    var imageUrl by remember { mutableStateOf(existing?.imageUrl) }
    var isCopyingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val selectedCatName = categories.firstOrNull { it.id == catId }?.name ?: "Pilih Kategori"

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isCopyingPhoto = true
        photoError = null
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                copyMenuPhotoToInternalStorage(context, uri)
            }
            isCopyingPhoto = false
            if (savedPath != null) {
                imageUrl = savedPath
            } else {
                photoError = "Gagal mengambil foto. Coba pilih gambar lain."
            }
        }
    }

    SwiftSheet(
        title = if (existing == null) "Tambah Menu Baru" else "Ubah Menu",
        onDismiss = onDismiss,
        trailingLabel = "Simpan",
        trailingEnabled = catId.isNotBlank() && name.isNotBlank() && price.isNotBlank() && !isCopyingPhoto,
        trailingTag = "save_menu_button",
        onTrailingClick = {
            onSave(
                catId,
                name,
                price.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                costEst.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                isActive,
                imageUrl,
            )
        },
    ) {
        Text(
            text = "Foto Menu",
            style = MaterialTheme.typography.labelLarge,
            color = colors.ink,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            MenuThumbnail(
                categoryId = catId,
                categoryName = selectedCatName,
                menuName = name.ifBlank { "Menu" },
                imageUrl = imageUrl,
                contentDescription = "Pratinjau foto menu",
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                SwiftButton(
                    label = if (isCopyingPhoto) "Memuat foto..." else "Pilih Foto",
                    icon = Icons.Outlined.AddPhotoAlternate,
                    style = SwiftButtonStyle.TINTED,
                    enabled = !isCopyingPhoto,
                    fullWidth = true,
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier.testTag("pick_menu_photo_button"),
                )
                if (!imageUrl.isNullOrBlank()) {
                    SwiftButton(
                        label = "Hapus Foto",
                        icon = Icons.Outlined.HideImage,
                        style = SwiftButtonStyle.SECONDARY,
                        enabled = !isCopyingPhoto,
                        fullWidth = true,
                        onClick = {
                            imageUrl = null
                            photoError = null
                        },
                        modifier = Modifier.testTag("remove_menu_photo_button"),
                    )
                }
            }
        }
        if (photoError != null) {
            Text(
                text = photoError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.negative,
            )
        }
        SwiftDivider()

        SwiftSection {
            SwiftPickerRow(
                label = "Kategori",
                selectedValue = selectedCatName,
                onClick = { catExpanded = true },
            )
        }
        SwiftTextField(
            value = name,
            onValueChange = { name = it },
            label = "Nama Menu",
            placeholder = "Misal: Nasi Goreng",
            inputTag = "menu_name_input",
        )
        SwiftTextField(
            value = price,
            onValueChange = { price = it.filter { c -> c.isDigit() } },
            label = "Harga Jual (Rp)",
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            inputTag = "menu_price_input",
        )
        SwiftTextField(
            value = costEst,
            onValueChange = { costEst = it.filter { c -> c.isDigit() } },
            label = "Perkiraan Modal per Porsi (Rp)",
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Tampilkan di Kasir", color = colors.ink)
            SwiftToggle(
                checked = isActive,
                onCheckedChange = { isActive = it },
            )
        }
        if (onRequestDelete != null) {
            Spacer(Modifier.height(4.dp))
            SwiftDivider()
            SwiftButton(
                label = "Hapus Menu Ini",
                icon = Icons.Outlined.DeleteOutline,
                style = SwiftButtonStyle.DESTRUCTIVE,
                fullWidth = true,
                onClick = onRequestDelete,
                modifier = Modifier.testTag("sheet_delete_menu_button"),
            )
        }
    }

    if (catExpanded) {
        SwiftPickerSheet(
            title = "Pilih Kategori Menu",
            options = categories,
            selectedOption = categories.firstOrNull { it.id == catId },
            labelOf = { it.name },
            onSelect = { catId = it.id },
            onDismiss = { catExpanded = false },
        )
    }
}

@Composable
private fun RecipeEditorDialog(
    menu: MenuItem,
    menuRecipes: List<MenuRecipeItem>,
    ingredients: List<Ingredient>,
    onDismiss: () -> Unit,
    onAddIngredient: (String, BigDecimal) -> Unit,
    onDeleteIngredient: (String) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val recipes = remember(menuRecipes, menu.id) { menuRecipes.filter { it.menuId == menu.id } }
    val totalHpp = FinancialEngine.calculateRecipeCostPerPortion(recipes)

    var selectedIng by remember { mutableStateOf(ingredients.firstOrNull()) }
    var ingExpanded by remember { mutableStateOf(false) }
    var qtyInput by remember { mutableStateOf("0.1") }

    SwiftSheet(
        title = "Takaran Masak: ${menu.name}",
        leadingLabel = "Selesai",
        onDismiss = onDismiss,
    ) {
        Text(
            "Modal masak 1 porsi: ${Formatters.formatRupiah(totalHpp)} (Harga jual ${Formatters.formatRupiah(menu.price)})",
            style = MoneySmallStyle,
            fontWeight = FontWeight.SemiBold,
            color = colors.accent,
        )
        SwiftDivider()
        if (recipes.isEmpty()) {
            Text("Belum ada takaran bahan untuk menu ini.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
        } else {
            recipes.forEach { rec ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rec.ingredientName, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                        Text(
                            "${Formatters.formatStock(rec.qtyRequired, rec.baseUnit)} = ${Formatters.formatRupiah(rec.lineCost)}",
                            style = MoneySmallStyle,
                            color = colors.muted,
                        )
                    }
                    IconButton(onClick = { onDeleteIngredient(rec.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus bahan resep", tint = colors.inkSecondary)
                    }
                }
            }
        }
        SwiftDivider()
        Text("Tambah Takaran Bahan", style = MaterialTheme.typography.labelLarge, color = colors.ink)
        SwiftSection {
            SwiftPickerRow(
                label = "Bahan",
                selectedValue = selectedIng?.let { "${it.name} (${it.baseUnit})" } ?: "Pilih Bahan",
                onClick = { ingExpanded = true },
            )
        }
        SwiftTextField(
            value = qtyInput,
            onValueChange = { qtyInput = it },
            label = "Takaran per porsi (${selectedIng?.baseUnit ?: ""})",
            placeholder = "0.1",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        SwiftButton(
            label = "+ Tambah Takaran",
            style = SwiftButtonStyle.TINTED,
            fullWidth = true,
            onClick = {
                val ing = selectedIng ?: return@SwiftButton
                val qty = qtyInput.replace(',', '.').toBigDecimalOrNull() ?: return@SwiftButton
                if (qty > BigDecimal.ZERO) onAddIngredient(ing.id, qty)
            },
        )
    }

    if (ingExpanded) {
        SwiftPickerSheet(
            title = "Pilih Bahan",
            options = ingredients,
            selectedOption = selectedIng,
            labelOf = { "${it.name} (${it.baseUnit})" },
            onSelect = { selectedIng = it },
            onDismiss = { ingExpanded = false },
        )
    }
}
