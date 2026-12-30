package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.domain.MenuCategory
import com.example.domain.MenuItem
import com.example.ui.components.BadgeTone
import com.example.ui.components.FinexyBentoCard
import com.example.ui.components.FinexyCoralHeroCard
import com.example.ui.components.FinexySectionHeader
import com.example.ui.components.FinexyTableHeaderBar
import com.example.ui.components.FinexyTableHeaderText
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.StatusBadge
import com.example.ui.state.WarungUiState
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralBorder
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyGreenDot
import com.example.ui.theme.FinexyGreenText
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyPearl
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.TableHeaderStyle
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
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

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            FinexyCoralHeroCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("RESEP & POTONG STOK OTOMATIS", style = TableHeaderStyle, color = Color.White.copy(alpha = 0.85f))
                        Spacer(Modifier.height(3.dp))
                        Text("Potong Stok Otomatis Saat Penjualan", style = MaterialTheme.typography.titleMedium, color = FinexyWhite)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Penjualan menu yang memiliki resep akan otomatis mengurangi stok bahan baku.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = settings?.autoDeductRecipeStock ?: false,
                        onCheckedChange = { checked ->
                            if (settings != null) {
                                onUpdateAutoDeductSetting(settings.businessName, settings.businessAddress, checked)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = FinexyCoralMid,
                            checkedTrackColor = FinexyWhite,
                            uncheckedThumbColor = FinexyWhite,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.35f),
                        ),
                    )
                }
            }
        }

        item {
            FinexySectionHeader(
                title = "Daftar Menu (${state.menus.size})",
                subtitle = "Harga jual, modal resep & untung",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { showCategoryDialog = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, FinexyBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = FinexyWhite, contentColor = FinexyCharcoal),
                        ) { Text("+ Kategori") }
                        Button(
                            onClick = {
                                editingMenu = null
                                showMenuDialog = true
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                            modifier = Modifier.testTag("add_menu_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Menu")
                        }
                    }
                },
            )
        }

        item {
            FinexyBentoCard(contentPadding = PaddingValues(10.dp)) {
                FinexyTableHeaderBar {
                    FinexyTableHeaderText("Menu, Modal & Keuntungan", modifier = Modifier.weight(1f))
                    FinexyTableHeaderText("Status", textAlign = TextAlign.End)
                }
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
            val animatedMarginPct by animateFloatAsState(
                targetValue = marginPct,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "menu_margin_pct",
            )

            FinexyBentoCard(
                activeBorder = recipes.isNotEmpty(),
                borderColor = if (recipes.isNotEmpty()) FinexyCoralBorder else FinexyBorder,
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(menu.name, style = MaterialTheme.typography.titleMedium, color = FinexyCharcoal)
                        Text(
                            "Jual: ${Formatters.formatRupiah(menu.price)} • Modal: ${Formatters.formatRupiah(effectiveCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            color = FinexyMuted,
                        )
                        Text(
                            "Untung: ${Formatters.formatRupiah(margin)} (${(marginPct * 100).toInt()}% • ${if (recipes.isNotEmpty()) "${recipes.size} bahan resep" else "Perkiraan awal"})",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            color = FinexyGreenText,
                        )
                    }
                    StatusBadge(
                        text = if (menu.isActive) "Aktif" else "Arsip",
                        tone = if (menu.isActive) BadgeTone.EXECUTIVE else BadgeTone.NEUTRAL,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                ) {
                    drawRoundRect(
                        color = FinexyPearl,
                        size = size,
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                    drawRoundRect(
                        color = FinexyGreenDot,
                        size = Size(size.width * animatedMarginPct, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { recipeMenu = menu },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, FinexyCoralBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = FinexyCoralSoft,
                            contentColor = FinexyCoralMid,
                        ),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Resep (${recipes.size})")
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = {
                        editingMenu = menu
                        showMenuDialog = true
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Ubah menu ${menu.name}", tint = FinexyCharcoal)
                    }
                }
            }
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
            containerColor = FinexyWhite,
            shape = MaterialTheme.shapes.large,
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Tambah Kategori Menu", style = MaterialTheme.typography.headlineSmall) },
            text = {
                OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("Nama Kategori") }, singleLine = true)
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateMenuCategory(catName)
                        showCategoryDialog = false
                    },
                    enabled = catName.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal),
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showCategoryDialog = false }) { Text("Batal") } },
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
        containerColor = FinexyWhite,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Menu Baru" else "Ubah Menu", style = MaterialTheme.typography.headlineSmall) },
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
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categories.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = { catId = c.id; catExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Menu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { c -> c.isDigit() } },
                    label = { Text("Harga Jual (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = costEst,
                    onValueChange = { costEst = it.filter { c -> c.isDigit() } },
                    label = { Text("Perkiraan Modal per Porsi (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Tampilkan di Kasir (Aktif)")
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
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal),
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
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
        containerColor = FinexyWhite,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = { Text("Takaran Resep: ${menu.name}", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Total Modal Resep: ${Formatters.formatRupiah(totalHpp)} / porsi (Jual: ${Formatters.formatRupiah(menu.price)})",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMono,
                    color = FinexyCoralMid,
                )
                HorizontalDivider(color = FinexyBorder)
                if (recipes.isEmpty()) {
                    Text("Belum ada komposisi bahan untuk menu ini.", style = MaterialTheme.typography.bodySmall)
                } else {
                    recipes.forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.ingredientName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${Formatters.formatStock(rec.qtyRequired, rec.baseUnit)} = ${Formatters.formatRupiah(rec.lineCost)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMono,
                                    color = FinexyMuted,
                                )
                            }
                            IconButton(onClick = { onDeleteIngredient(rec.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus bahan resep")
                            }
                        }
                    }
                }
                HorizontalDivider(color = FinexyBorder)
                Text("Tambah Takaran Bahan", style = MaterialTheme.typography.labelLarge)
                ExposedDropdownMenuBox(expanded = ingExpanded, onExpandedChange = { ingExpanded = it }) {
                    OutlinedTextField(
                        value = selectedIng?.let { "${it.name} (${it.baseUnit})" } ?: "Pilih Bahan",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ingExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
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
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val ing = selectedIng ?: return@Button
                        val qty = qtyInput.replace(',', '.').toBigDecimalOrNull() ?: return@Button
                        if (qty > BigDecimal.ZERO) onAddIngredient(ing.id, qty)
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyCoralMid),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("+ Tambah Komposisi") }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal),
            ) { Text("Selesai") }
        },
    )
}
