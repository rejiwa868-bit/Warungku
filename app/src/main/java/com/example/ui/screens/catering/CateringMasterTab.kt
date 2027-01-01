package com.example.ui.screens.catering

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CateringEngine
import com.example.core.Formatters
import com.example.domain.CateringPackage
import com.example.domain.CateringPackageItem
import com.example.domain.CateringPackageType
import com.example.domain.Customer
import com.example.domain.CustomerType
import com.example.domain.RecipeItemDetail
import com.example.ui.state.CatalogSlice
import com.example.ui.state.CateringSlice
import com.example.ui.state.WarungAction
import com.example.ui.swiftui.SwiftAlert
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftChip
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftSegmentedPicker
import com.example.ui.swiftui.SwiftStepper
import com.example.ui.swiftui.SwiftTextField
import com.example.ui.theme.warungColors
import java.math.BigDecimal
import java.util.UUID

@Composable
fun CateringMasterTab(
    catering: CateringSlice,
    catalog: CatalogSlice,
    onDispatch: (WarungAction) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var masterSubTab by rememberSaveable { mutableIntStateOf(0) } // 0=Pelanggan, 1=Paket, 2=Resep BOM
    var showAddCustomer by remember { mutableStateOf(false) }
    var showAddPackage by remember { mutableStateOf(false) }
    var editingPackage by remember { mutableStateOf<CateringPackage?>(null) }
    var showBulkMinOrder by remember { mutableStateOf(false) }
    var showAddRecipe by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SwiftSegmentedPicker(
            options = listOf("Pelanggan", "Paket Catering", "Resep BOM"),
            selectedIndex = masterSubTab,
            onSelect = { masterSubTab = it },
            optionTag = { idx -> "catering_master_$idx" },
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("catering_master_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (masterSubTab) {
                0 -> { // Pelanggan
                    item {
                        SwiftButton(
                            label = "Tambah Pelanggan",
                            icon = Icons.Outlined.Add,
                            fullWidth = true,
                            onClick = { showAddCustomer = true },
                            modifier = Modifier.testTag("add_customer_btn"),
                        )
                    }
                    val activeCustomers = catering.customers.filter { it.isActive }
                    if (activeCustomers.isEmpty()) {
                        item {
                            SwiftSection(contentPadding = PaddingValues(18.dp)) {
                                Text("Belum ada data pelanggan catering.", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                            }
                        }
                    } else {
                        items(activeCustomers, key = { it.id }) { cust ->
                            val orderCount = catering.orders.count { it.customerId == cust.id }
                            SwiftSection(contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(cust.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            CateringBadge(cust.customerType.label, colors.accentSoft, colors.accentDark)
                                        }
                                        Text("${cust.customerCode} • ${cust.phone}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                        if (cust.address.isNotBlank()) {
                                            Text(cust.address, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                        }
                                        Text("Riwayat order: $orderCount pesanan", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                    }
                                    IconButton(
                                        onClick = { onDispatch(WarungAction.Catering.ArchiveCustomer(cust.id, cust.name)) },
                                    ) {
                                        Icon(Icons.Outlined.Archive, contentDescription = "Arsipkan pelanggan", tint = colors.muted)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> { // Paket Catering
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SwiftButton(
                                label = "Tambah Paket",
                                icon = Icons.Outlined.Add,
                                fullWidth = true,
                                onClick = {
                                    editingPackage = null
                                    showAddPackage = true
                                },
                                modifier = Modifier.weight(1f).testTag("add_package_btn"),
                            )
                            SwiftButton(
                                label = "Min. Order",
                                icon = Icons.Outlined.Tune,
                                style = SwiftButtonStyle.SECONDARY,
                                fullWidth = true,
                                enabled = catering.packages.isNotEmpty(),
                                onClick = { showBulkMinOrder = true },
                                modifier = Modifier.weight(1f).testTag("bulk_min_order_btn"),
                            )
                        }
                    }
                    if (catering.packages.isEmpty()) {
                        item {
                            SwiftSection(contentPadding = PaddingValues(18.dp)) {
                                Text("Belum ada paket catering. Buat paket seperti Nasi Box, Snack Box, atau Prasmanan.", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                            }
                        }
                    } else {
                        items(catering.packages, key = { it.id }) { pkg ->
                            val estHpp = CateringEngine.calculatePackageEstimatedHpp(
                                pkg, catalog.menus, catalog.menuRecipes, catering.recipes, catalog.ingredients,
                            )
                            val margin = pkg.sellingPricePerPortion - estHpp
                            val isBungkus = pkg.packageName.contains("(Bungkus)", ignoreCase = true)
                            val isKotak = pkg.packageName.contains("(Kotak)", ignoreCase = true)
                            val badgeLabel = when {
                                !pkg.isActive -> "Nonaktif"
                                isBungkus -> "Bungkus"
                                isKotak -> "Kotak"
                                else -> pkg.packageType.label
                            }
                            val badgeBg = when {
                                !pkg.isActive -> colors.subtleBg
                                isBungkus -> colors.subtleBg
                                else -> colors.accentSoft
                            }
                            val badgeFg = when {
                                !pkg.isActive -> colors.muted
                                isBungkus -> colors.inkSecondary
                                else -> colors.accentDark
                            }
                            SwiftSection(contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        pkg.packageName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    CateringBadge(
                                        label = badgeLabel,
                                        background = badgeBg,
                                        foreground = badgeFg,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Jual: ${Formatters.formatRupiah(pkg.sellingPricePerPortion)}/porsi • Min. ${pkg.minimumOrder} porsi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.ink,
                                )
                                if (pkg.description.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        pkg.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary,
                                    )
                                }
                                if (pkg.items.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Est. HPP: ${Formatters.formatRupiah(estHpp)} • Est. Margin: ${Formatters.formatRupiah(margin)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (margin >= BigDecimal.ZERO) colors.positiveDark else colors.negative,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "Isi: " + pkg.items.joinToString(", ") { "${it.menuNameSnapshot} (${it.quantityPerPortion.stripTrailingZeros().toPlainString()}x)" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SwiftButton(
                                        label = "Edit",
                                        icon = Icons.Outlined.Edit,
                                        style = SwiftButtonStyle.TINTED,
                                        onClick = {
                                            editingPackage = pkg
                                            showAddPackage = true
                                        },
                                        modifier = Modifier.testTag("edit_pkg_${pkg.id}"),
                                    )
                                    SwiftButton(
                                        label = if (pkg.isActive) "Nonaktifkan" else "Aktifkan",
                                        style = SwiftButtonStyle.SECONDARY,
                                        onClick = { onDispatch(WarungAction.Catering.TogglePackageActive(pkg.id, !pkg.isActive)) },
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> { // Resep BOM berversi
                    item {
                        SwiftButton(
                            label = "Buat / Perbarui Resep BOM",
                            icon = Icons.Outlined.Add,
                            fullWidth = true,
                            onClick = { showAddRecipe = true },
                            modifier = Modifier.testTag("add_recipe_btn"),
                        )
                    }
                    if (catering.recipes.isEmpty()) {
                        item {
                            SwiftSection(contentPadding = PaddingValues(18.dp)) {
                                Text("Belum ada resep BOM berversi. Perhitungan kebutuhan bahan sementara memakai resep sederhana warung.", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                            }
                        }
                    } else {
                        val menuNameById = catalog.menus.associate { it.id to it.name }
                        items(catering.recipes, key = { it.id }) { rec ->
                            SwiftSection(contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${rec.recipeName} (v${rec.version})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    CateringBadge(
                                        label = if (rec.isActive) "Aktif" else "Arsip",
                                        background = if (rec.isActive) colors.positiveBg else colors.subtleBg,
                                        foreground = if (rec.isActive) colors.positiveDark else colors.muted,
                                    )
                                }
                                Text(
                                    "Menu: ${menuNameById[rec.menuId] ?: "-"} • Output: ${rec.outputQuantity.stripTrailingZeros().toPlainString()} ${rec.outputUnit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted,
                                )
                                rec.items.forEachIndexed { idx, ri ->
                                    if (idx == 0) Spacer(Modifier.height(4.dp))
                                    Text(
                                        "• ${ri.ingredientName}: ${Formatters.formatStock(ri.quantityRequired, ri.baseUnit)} (waste ${ri.wasteTolerancePercent.stripTrailingZeros().toPlainString()}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomer) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(CustomerType.PERSONAL) }
        SwiftAlert(
            title = "Tambah Pelanggan",
            confirmLabel = "Simpan",
            cancelLabel = "Batal",
            confirmEnabled = name.trim().length >= 2 && phone.trim().length >= 6,
            confirmTag = "save_customer_confirm_btn",
            onDismiss = { showAddCustomer = false },
            onConfirm = {
                onDispatch(WarungAction.Catering.SaveCustomer(null, name, phone, email, address, type))
                showAddCustomer = false
            },
            bodyContent = {
                SwiftTextField(value = name, onValueChange = { name = it }, label = "Nama Pelanggan / Instansi *", placeholder = "Nama lengkap", inputTag = "customer_name_input")
                SwiftTextField(value = phone, onValueChange = { phone = it }, label = "No. Telepon / WA *", placeholder = "0812...", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), inputTag = "customer_phone_input")
                SwiftTextField(value = email, onValueChange = { email = it }, label = "Email (opsional)", placeholder = "email@contoh.com")
                SwiftTextField(value = address, onValueChange = { address = it }, label = "Alamat", placeholder = "Alamat lengkap...", singleLine = false, minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    CustomerType.entries.forEach { t ->
                        SwiftChip(label = t.label, selected = type == t, onClick = { type = t })
                    }
                }
            },
        )
    }

    if (showAddPackage) {
        val target = editingPackage
        key(target?.id ?: "new_pkg") {
            var pkgName by remember { mutableStateOf(target?.packageName ?: "") }
            var pkgDescription by remember { mutableStateOf(target?.description ?: "") }
            var pkgType by remember { mutableStateOf(target?.packageType ?: CateringPackageType.NASI_BOX_REGULER) }
            var priceText by remember {
                mutableStateOf(
                    target?.sellingPricePerPortion?.stripTrailingZeros()?.toPlainString() ?: "15000",
                )
            }
            var minOrderText by remember { mutableStateOf((target?.minimumOrder ?: 10).toString()) }
            val selectedMenus = remember {
                mutableStateListOf<String>().apply {
                    target?.items?.forEach { add(it.menuId) }
                }
            }
            SwiftAlert(
                title = if (target == null) "Tambah Paket Catering" else "Edit Paket Catering",
                confirmLabel = "Simpan",
                cancelLabel = "Batal",
                confirmEnabled = pkgName.trim().length >= 2 && (priceText.toBigDecimalOrNull() ?: BigDecimal.ZERO) >= BigDecimal.ZERO && (minOrderText.toIntOrNull() ?: 0) >= 1,
                confirmTag = "save_package_confirm_btn",
                onDismiss = {
                    showAddPackage = false
                    editingPackage = null
                },
                onConfirm = {
                    val items = selectedMenus.map { mId ->
                        val menu = catalog.menus.firstOrNull { it.id == mId }
                        CateringPackageItem(
                            id = "tmp-${UUID.randomUUID().toString().take(6)}",
                            packageId = target?.id.orEmpty(),
                            menuId = mId,
                            menuNameSnapshot = menu?.name ?: "Menu",
                            quantityPerPortion = BigDecimal.ONE,
                        )
                    }
                    onDispatch(
                        WarungAction.Catering.SavePackage(
                            existingId = target?.id,
                            packageName = pkgName,
                            description = pkgDescription,
                            packageType = pkgType,
                            sellingPricePerPortion = priceText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                            minimumOrder = (minOrderText.toIntOrNull() ?: 10).coerceAtLeast(1),
                            items = items,
                        )
                    )
                    showAddPackage = false
                    editingPackage = null
                },
                bodyContent = {
                    SwiftTextField(value = pkgName, onValueChange = { pkgName = it }, label = "Nama Paket *", placeholder = "Misal: Nasi + Sayur + Ayam (Kotak)", inputTag = "pkg_name_input")
                    SwiftTextField(
                        value = pkgDescription,
                        onValueChange = { pkgDescription = it },
                        label = "Deskripsi / Varian & Rentang Harga",
                        placeholder = "Misal: Pilihan Patin, Peda, Nila • Rp23.000 - Rp28.000",
                        singleLine = false,
                        minLines = 2,
                        inputTag = "pkg_desc_input",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        CateringPackageType.entries.forEach { t ->
                            SwiftChip(label = t.label, selected = pkgType == t, onClick = { pkgType = t })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SwiftTextField(value = priceText, onValueChange = { priceText = it.filter { ch -> ch.isDigit() } }, label = "Harga Dasar/Porsi", placeholder = "15000", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1.2f), inputTag = "pkg_price_input")
                        SwiftTextField(value = minOrderText, onValueChange = { minOrderText = it.filter { ch -> ch.isDigit() } }, label = "Min. Order", placeholder = "10", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), inputTag = "pkg_min_order_input")
                    }
                    Text("Pilih Isi Menu (opsional untuk estimasi HPP):", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        catalog.menus.filter { it.isActive }.forEach { menu ->
                            val picked = menu.id in selectedMenus
                            SwiftChip(
                                label = menu.name,
                                selected = picked,
                                onClick = { if (picked) selectedMenus.remove(menu.id) else selectedMenus.add(menu.id) },
                            )
                        }
                    }
                },
            )
        }
    }

    if (showBulkMinOrder) {
        val currentMin = catering.packages.firstOrNull()?.minimumOrder ?: 10
        var minOrderValue by remember { mutableIntStateOf(currentMin.coerceAtLeast(1)) }
        var minOrderInput by remember { mutableStateOf(currentMin.coerceAtLeast(1).toString()) }
        SwiftAlert(
            title = "Atur Minimum Order Semua Paket",
            confirmLabel = "Terapkan",
            cancelLabel = "Batal",
            confirmEnabled = minOrderValue >= 1,
            confirmTag = "bulk_min_order_confirm_btn",
            onDismiss = { showBulkMinOrder = false },
            onConfirm = {
                onDispatch(WarungAction.Catering.UpdateAllPackagesMinimumOrder(minOrderValue.coerceAtLeast(1)))
                showBulkMinOrder = false
            },
            bodyContent = {
                Text(
                    "Mengubah minimum order sekaligus untuk ${catering.packages.size} paket catering. Anda tetap dapat mengubah minimum order per paket lewat tombol Edit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
                SwiftTextField(
                    value = minOrderInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }
                        minOrderInput = digits
                        digits.toIntOrNull()?.let { if (it >= 1) minOrderValue = it.coerceAtMost(9999) }
                    },
                    label = "Minimum Order (porsi)",
                    placeholder = "10",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    inputTag = "bulk_min_order_input",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Penyesuaian cepat", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    SwiftStepper(
                        value = minOrderValue,
                        minValue = 1,
                        maxValue = 9999,
                        step = 1,
                        valueFormatter = { "$it porsi" },
                        onValueChange = {
                            minOrderValue = it
                            minOrderInput = it.toString()
                        },
                    )
                }
            },
        )
    }

    if (showAddRecipe) {
        var menuId by remember { mutableStateOf(catalog.menus.firstOrNull()?.id ?: "") }
        var recipeName by remember { mutableStateOf("") }
        var outputQty by remember { mutableStateOf("1") }
        var ingId by remember { mutableStateOf(catalog.ingredients.firstOrNull()?.id ?: "") }
        var qtyReq by remember { mutableStateOf("0.1") }
        var wastePct by remember { mutableStateOf("5") }
        val draftItems = remember { mutableStateListOf<RecipeItemDetail>() }

        SwiftAlert(
            title = "Buat Resep BOM Berversi",
            confirmLabel = "Simpan vBaru",
            cancelLabel = "Batal",
            confirmEnabled = menuId.isNotBlank() && draftItems.isNotEmpty(),
            onDismiss = { showAddRecipe = false },
            onConfirm = {
                onDispatch(
                    WarungAction.Catering.SaveRecipe(
                        menuId = menuId,
                        recipeName = recipeName.ifBlank { catalog.menus.firstOrNull { it.id == menuId }?.name ?: "Resep" },
                        outputQuantity = (outputQty.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ONE).max(BigDecimal("0.01")),
                        items = draftItems.toList(),
                    )
                )
                showAddRecipe = false
            },
            bodyContent = {
                Text("Menu:", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    catalog.menus.filter { it.isActive }.forEach { m ->
                        SwiftChip(label = m.name, selected = menuId == m.id, onClick = { menuId = m.id })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwiftTextField(value = recipeName, onValueChange = { recipeName = it }, label = "Nama Resep", placeholder = "Opsional", modifier = Modifier.weight(1.4f))
                    SwiftTextField(value = outputQty, onValueChange = { outputQty = it }, label = "Output", placeholder = "1", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.8f))
                }
                SwiftDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    catalog.ingredients.forEach { ing ->
                        SwiftChip(label = "${ing.name} (${ing.baseUnit})", selected = ingId == ing.id, onClick = { ingId = ing.id })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SwiftTextField(value = qtyReq, onValueChange = { qtyReq = it }, label = "Takaran", placeholder = "0.1", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    SwiftTextField(value = wastePct, onValueChange = { wastePct = it }, label = "Waste %", placeholder = "5", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    SwiftButton(
                        label = "+",
                        style = SwiftButtonStyle.TINTED,
                        onClick = {
                            val ing = catalog.ingredients.firstOrNull { it.id == ingId } ?: return@SwiftButton
                            val q = qtyReq.replace(',', '.').toBigDecimalOrNull() ?: return@SwiftButton
                            if (q <= BigDecimal.ZERO) return@SwiftButton
                            val w = wastePct.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
                            draftItems.add(
                                RecipeItemDetail(
                                    id = "tmp-${UUID.randomUUID().toString().take(6)}",
                                    recipeId = "",
                                    ingredientId = ing.id,
                                    ingredientName = ing.name,
                                    baseUnit = ing.baseUnit,
                                    quantityRequired = q,
                                    wasteTolerancePercent = w,
                                )
                            )
                        },
                    )
                }
                draftItems.forEach { di ->
                    Text("• ${di.ingredientName}: ${di.quantityRequired} ${di.baseUnit} (+${di.wasteTolerancePercent}%)", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                }
            },
        )
    }
}
