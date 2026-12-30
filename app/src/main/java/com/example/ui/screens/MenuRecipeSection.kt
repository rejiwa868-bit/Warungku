package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.domain.MenuCategory
import com.example.domain.MenuItem
import com.example.ui.components.MenuThumbnail
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosSection
import com.example.ui.components.PosSectionHeader
import com.example.ui.state.WarungUiState
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.PosAccent
import com.example.ui.theme.PosBorder
import com.example.ui.theme.PosBorderStrong
import com.example.ui.theme.PosCanvas
import com.example.ui.theme.PosInk
import com.example.ui.theme.PosInkSecondary
import com.example.ui.theme.PosMuted
import com.example.ui.theme.PosPositive
import com.example.ui.theme.PosSubtleBg
import com.example.ui.theme.PosSurface
import java.math.BigDecimal

@Composable
fun MenuRecipeSection(
    state: WarungUiState,
    isOwner: Boolean,
    onSaveMenu: (String?, String, String, BigDecimal, BigDecimal, Boolean) -> Unit,
    onCreateMenuCategory: (String) -> Unit,
    onAddRecipeIngredient: (String, String, BigDecimal) -> Unit,
    onDeleteRecipeIngredient: (String) -> Unit,
    onUpdateAutoDeductSetting: (String, String, Boolean) -> Unit,
    onRequestSwitchRole: () -> Unit,
) {
    if (!isOwner) {
        PermissionDeniedView(
            title = "Pengaturan Menu Khusus Pemilik",
            description = "Hanya Pemilik yang dapat mengubah harga, mengarsipkan menu, atau mengatur takaran resep.",
            onSwitchRole = onRequestSwitchRole,
        )
        return
    }

    var showMenuDialog by remember { mutableStateOf(false) }
    var editingMenu by remember { mutableStateOf<MenuItem?>(null) }
    var recipeMenu by remember { mutableStateOf<MenuItem?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    val settings = state.businessSettings
    val categoryNameMap = remember(state.menuCategories) {
        state.menuCategories.associate { it.id to it.name }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(PosCanvas),
    ) {
        item {
            PosSection(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Potong Stok Otomatis",
                            style = MaterialTheme.typography.titleMedium,
                            color = PosInk,
                        )
                        Text(
                            "Kurangi stok bahan sesuai resep saat transaksi kasir selesai.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PosMuted,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = settings?.autoDeductRecipeStock ?: false,
                        onCheckedChange = { checked ->
                            if (settings != null) {
                                onUpdateAutoDeductSetting(settings.businessName, settings.businessAddress, checked)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PosSurface,
                            checkedTrackColor = PosInk,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PosSurface),
            ) {
                HorizontalDivider(thickness = 1.dp, color = PosBorder)
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    PosSectionHeader(
                        title = "Daftar Menu (${state.menus.size})",
                        subtitle = "Harga jual, modal resep & margin",
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = { showCategoryDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PosBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PosInk),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) { Text("+ Kategori") }
                        Button(
                            onClick = {
                                editingMenu = null
                                showMenuDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("add_menu_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tambah Menu")
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = PosBorder)
            }
        }

        items(state.menus, key = { it.id }) { menu ->
            val recipes = state.menuRecipes.filter { it.menuId == menu.id }
            val recipeHpp = FinancialEngine.calculateRecipeCostPerPortion(recipes)
            val effectiveCost = if (recipes.isNotEmpty()) recipeHpp else menu.costEstimate
            val margin = menu.price - effectiveCost
            val marginPct = if (menu.price > BigDecimal.ZERO) {
                (margin.toFloat() / menu.price.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val categoryName = categoryNameMap[menu.categoryId] ?: "Menu"

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PosSurface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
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
                            .size(52.dp)
                            .clip(RoundedCornerShape(8.dp)),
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
                                color = PosInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (menu.isActive) "Aktif" else "Arsip",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (menu.isActive) PosPositive else PosMuted,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Jual ${Formatters.formatRupiah(menu.price)} • Modal ${Formatters.formatRupiah(effectiveCost)}",
                            style = MoneySmallStyle,
                            color = PosInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Margin ${Formatters.formatRupiah(margin)} (${(marginPct * 100).toInt()}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = PosPositive,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                ) {
                    drawRect(color = PosSubtleBg, size = size)
                    drawRoundRect(
                        color = PosPositive,
                        size = Size(size.width * marginPct, size.height),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = { recipeMenu = menu },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, PosBorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PosInk),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resep (${recipes.size})")
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = {
                        editingMenu = menu
                        showMenuDialog = true
                    }) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Ubah menu ${menu.name}",
                            tint = PosInkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            PosHairlineDivider(startIndent = 16.dp)
        }
    }

    if (showMenuDialog) {
        MenuUpsertDialog(
            existing = editingMenu,
            categories = state.menuCategories,
            onDismiss = { showMenuDialog = false },
            onSave = { catId, name, price, costEst, active ->
                onSaveMenu(editingMenu?.id, catId, name, price, costEst, active)
                showMenuDialog = false
            },
        )
    }

    if (showCategoryDialog) {
        var catName by remember { mutableStateOf("") }
        AlertDialog(
            containerColor = PosSurface,
            shape = MaterialTheme.shapes.large,
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Tambah Kategori Menu", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
            text = {
                OutlinedTextField(
                    value = catName,
                    onValueChange = { catName = it },
                    label = { Text("Nama Kategori") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateMenuCategory(catName)
                        showCategoryDialog = false
                    },
                    enabled = catName.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showCategoryDialog = false }) { Text("Batal", color = PosInk) } },
        )
    }

    val targetRecipeMenu = recipeMenu
    if (targetRecipeMenu != null) {
        RecipeEditorDialog(
            menu = targetRecipeMenu,
            state = state,
            onDismiss = { recipeMenu = null },
            onAddIngredient = { ingId, qty -> onAddRecipeIngredient(targetRecipeMenu.id, ingId, qty) },
            onDeleteIngredient = onDeleteRecipeIngredient,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuUpsertDialog(
    existing: MenuItem?,
    categories: List<MenuCategory>,
    onDismiss: () -> Unit,
    onSave: (String, String, BigDecimal, BigDecimal, Boolean) -> Unit,
) {
    var catId by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var catExpanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var price by remember { mutableStateOf(existing?.price?.setScale(0)?.toPlainString().orEmpty()) }
    var costEst by remember { mutableStateOf(existing?.costEstimate?.setScale(0)?.toPlainString() ?: "0") }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }

    AlertDialog(
        containerColor = PosSurface,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Menu Baru" else "Ubah Menu", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    val catName = categories.firstOrNull { it.id == catId }?.name ?: "Pilih Kategori"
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
                        categories.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = { catId = c.id; catExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Menu") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { c -> c.isDigit() } },
                    label = { Text("Harga Jual (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = costEst,
                    onValueChange = { costEst = it.filter { c -> c.isDigit() } },
                    label = { Text("Perkiraan Modal per Porsi (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Tampilkan di Kasir", color = PosInk)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        catId,
                        name,
                        price.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                        costEst.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                        isActive,
                    )
                },
                enabled = catId.isNotBlank() && name.isNotBlank() && price.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = PosInk) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipeEditorDialog(
    menu: MenuItem,
    state: WarungUiState,
    onDismiss: () -> Unit,
    onAddIngredient: (String, BigDecimal) -> Unit,
    onDeleteIngredient: (String) -> Unit,
) {
    val recipes = state.menuRecipes.filter { it.menuId == menu.id }
    val totalHpp = FinancialEngine.calculateRecipeCostPerPortion(recipes)

    var selectedIng by remember { mutableStateOf(state.ingredients.firstOrNull()) }
    var ingExpanded by remember { mutableStateOf(false) }
    var qtyInput by remember { mutableStateOf("0.1") }

    AlertDialog(
        containerColor = PosSurface,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Resep: ${menu.name}", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Modal per porsi: ${Formatters.formatRupiah(totalHpp)} (Jual ${Formatters.formatRupiah(menu.price)})",
                    style = MoneySmallStyle,
                    fontWeight = FontWeight.SemiBold,
                    color = PosAccent,
                )
                HorizontalDivider(color = PosBorder)
                if (recipes.isEmpty()) {
                    Text("Belum ada komposisi bahan untuk menu ini.", style = MaterialTheme.typography.bodySmall, color = PosMuted)
                } else {
                    recipes.forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.ingredientName, style = MaterialTheme.typography.bodyMedium, color = PosInk)
                                Text(
                                    "${Formatters.formatStock(rec.qtyRequired, rec.baseUnit)} = ${Formatters.formatRupiah(rec.lineCost)}",
                                    style = MoneySmallStyle,
                                    color = PosMuted,
                                )
                            }
                            IconButton(onClick = { onDeleteIngredient(rec.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus bahan resep", tint = PosInkSecondary)
                            }
                        }
                    }
                }
                HorizontalDivider(color = PosBorder)
                Text("Tambah Takaran Bahan", style = MaterialTheme.typography.labelLarge, color = PosInk)
                ExposedDropdownMenuBox(expanded = ingExpanded, onExpandedChange = { ingExpanded = it }) {
                    OutlinedTextField(
                        value = selectedIng?.let { "${it.name} (${it.baseUnit})" } ?: "Pilih Bahan",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ingExpanded) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = ingExpanded, onDismissRequest = { ingExpanded = false }) {
                        state.ingredients.forEach { ing ->
                            DropdownMenuItem(text = { Text("${ing.name} (${ing.baseUnit})") }, onClick = { selectedIng = ing; ingExpanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it },
                    label = { Text("Takaran per porsi (${selectedIng?.baseUnit ?: ""})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val ing = selectedIng ?: return@Button
                        val qty = qtyInput.replace(',', '.').toBigDecimalOrNull() ?: return@Button
                        if (qty > BigDecimal.ZERO) onAddIngredient(ing.id, qty)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PosAccent, contentColor = PosSurface),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("+ Tambah Komposisi") }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
            ) { Text("Selesai") }
        },
    )
}
