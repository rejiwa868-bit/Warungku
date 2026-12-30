package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.core.ValidationResult
import com.example.domain.CartItem
import com.example.domain.MenuItem
import com.example.domain.PaymentMethod
import com.example.domain.PaymentSplit
import com.example.domain.SaleRecord
import com.example.domain.UserRole
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MenuThumbnail
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosUnderlineTabs
import com.example.ui.components.RupiahAmountText
import com.example.ui.state.WarungUiState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneyMediumStyle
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
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    state: WarungUiState,
    onSelectCategory: (String?) -> Unit,
    onAddToCart: (MenuItem) -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onUpdateOrderDiscount: (BigDecimal) -> Unit,
    onUpdateOrderNote: (String) -> Unit,
    onClearCart: () -> Unit,
    onCompleteSale: (List<PaymentSplit>) -> Unit,
    onDismissReceipt: () -> Unit,
    onVoidSale: (String, String) -> Unit,
    onRetry: () -> Unit,
    onRequestSwitchRole: () -> Unit,
) {
    val activeRole = state.activeStaff?.role
    if (activeRole == UserRole.INVENTORY) {
        PermissionDeniedView(
            title = "Khusus Kasir & Pemilik",
            description = "Akun Staf Stok tidak memiliki akses kasir. Ganti ke akun Kasir atau Pemilik untuk membuka Kasir.",
            onSwitchRole = onRequestSwitchRole,
        )
        return
    }

    if (state.isDataLoading && state.menus.isEmpty()) {
        LoadingStateView("Menyiapkan daftar menu kasir...")
        return
    }
    if (state.dataError != null && state.menus.isEmpty()) {
        ErrorStateView(state.dataError, onRetry = onRetry)
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PosCanvas),
    ) {
        PosUnderlineTabs(
            tabs = listOf("Kasir", "Riwayat (${state.sales.size})"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            tabTag = { idx -> if (idx == 0) "pos_tab_new" else "pos_tab_history" },
        )

        if (selectedTab == 0) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 820.dp
                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight(),
                        ) {
                            PosMenuCatalog(
                                state = state,
                                onSelectCategory = onSelectCategory,
                                onAddToCart = onAddToCart,
                                onUpdateQty = onUpdateQty,
                            )
                        }
                        VerticalDivider(thickness = 1.dp, color = PosBorder)
                        Box(
                            modifier = Modifier
                                .weight(0.38f)
                                .fillMaxHeight()
                                .background(PosSurface),
                        ) {
                            PosCheckoutPanel(
                                state = state,
                                onUpdateQty = onUpdateQty,
                                onUpdateOrderDiscount = onUpdateOrderDiscount,
                                onUpdateOrderNote = onUpdateOrderNote,
                                onClearCart = onClearCart,
                                onCompleteSale = onCompleteSale,
                            )
                        }
                    }
                } else {
                    val cartTotals = FinancialEngine.calculateCartTotals(state.cartItems, state.orderDiscount)
                    val totalQty = state.cartItems.sumOf { it.qty }
                    Box(modifier = Modifier.fillMaxSize()) {
                        PosMenuCatalog(
                            state = state,
                            onSelectCategory = onSelectCategory,
                            onAddToCart = onAddToCart,
                            onUpdateQty = onUpdateQty,
                            bottomPadding = if (totalQty > 0) 88.dp else 16.dp,
                        )
                        if (totalQty > 0) {
                            Surface(
                                color = PosInk,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .heightIn(min = 56.dp)
                                    .clickable { showCheckoutSheet = true }
                                    .testTag("pos_open_cart_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = PosAccent,
                                            shape = RoundedCornerShape(6.dp),
                                        ) {
                                            Text(
                                                text = "$totalQty",
                                                style = MoneySmallStyle,
                                                fontWeight = FontWeight.Bold,
                                                color = PosSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = "Lihat Pesanan",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PosSurface,
                                        )
                                    }
                                    AnimatedRupiahText(
                                        amount = cartTotals.netTotal,
                                        color = PosSurface,
                                        style = MoneyMediumStyle,
                                    )
                                }
                            }
                        }
                    }

                    if (showCheckoutSheet) {
                        ModalBottomSheet(
                            containerColor = PosSurface,
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                            onDismissRequest = { showCheckoutSheet = false },
                        ) {
                            PosCheckoutPanel(
                                state = state,
                                onUpdateQty = onUpdateQty,
                                onUpdateOrderDiscount = onUpdateOrderDiscount,
                                onUpdateOrderNote = onUpdateOrderNote,
                                onClearCart = {
                                    onClearCart()
                                    showCheckoutSheet = false
                                },
                                onCompleteSale = { splits ->
                                    onCompleteSale(splits)
                                    showCheckoutSheet = false
                                },
                                modifier = Modifier.heightIn(max = 620.dp),
                            )
                        }
                    }
                }
            }
        } else {
            PosSalesHistoryList(
                sales = state.sales,
                isOwner = activeRole == UserRole.OWNER,
                actionInFlight = state.actionInFlight,
                onVoidSale = onVoidSale,
            )
        }
    }

    val receipt = state.lastCompletedSale
    if (receipt != null) {
        ReceiptSuccessDialog(
            businessName = state.businessSettings?.businessName ?: "WarungKu",
            invoiceNumber = receipt.invoiceNumber,
            total = BigDecimal.valueOf(receipt.total),
            items = state.lastCompletedReceiptItems,
            payments = state.lastCompletedPayments,
            isDuplicateWarning = receipt.duplicate,
            onDismiss = onDismissReceipt,
        )
    }
}

@Composable
private fun PosMenuCatalog(
    state: WarungUiState,
    onSelectCategory: (String?) -> Unit,
    onAddToCart: (MenuItem) -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    bottomPadding: Dp = 16.dp,
) {
    var searchQuery by remember { mutableStateOf("") }
    val activeMenus = remember(state.menus) { state.menus.filter { it.isActive } }
    val catFiltered = remember(activeMenus, state.selectedMenuCategoryId) {
        if (state.selectedMenuCategoryId == null) {
            activeMenus
        } else {
            activeMenus.filter { it.categoryId == state.selectedMenuCategoryId }
        }
    }
    val filteredMenus = remember(catFiltered, searchQuery) {
        if (searchQuery.isBlank()) catFiltered
        else catFiltered.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
    val cartQtyMap = remember(state.cartItems) { state.cartItems.associate { it.menu.id to it.qty } }
    val categoryNameMap = remember(state.menuCategories) { state.menuCategories.associate { it.id to it.name } }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = PosInk,
        selectedLabelColor = PosSurface,
        containerColor = PosSubtleBg,
        labelColor = PosInkSecondary,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PosSurface)
                .padding(top = 12.dp, bottom = 4.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama menu...", color = PosMuted) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = PosMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = state.selectedMenuCategoryId == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Semua (${activeMenus.size})") },
                        shape = RoundedCornerShape(8.dp),
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.selectedMenuCategoryId == null,
                            borderColor = PosBorder,
                            selectedBorderColor = PosInk,
                        ),
                        modifier = Modifier.testTag("pos_cat_all"),
                    )
                }
                items(state.menuCategories.filter { it.isActive }, key = { it.id }) { cat ->
                    FilterChip(
                        selected = state.selectedMenuCategoryId == cat.id,
                        onClick = { onSelectCategory(cat.id) },
                        label = { Text(cat.name) },
                        shape = RoundedCornerShape(8.dp),
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.selectedMenuCategoryId == cat.id,
                            borderColor = PosBorder,
                            selectedBorderColor = PosInk,
                        ),
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = PosBorder)
        }

        if (filteredMenus.isEmpty()) {
            EmptyStateView(
                title = "Menu Tidak Ditemukan",
                description = "Ubah kata kunci pencarian atau pilih kategori menu lain.",
                icon = Icons.Outlined.RestaurantMenu,
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredMenus, key = { it.id }) { menu ->
                    val inCartQty = cartQtyMap[menu.id] ?: 0
                    val isSelected = inCartQty > 0
                    val cardShape = RoundedCornerShape(10.dp)
                    val categoryName = categoryNameMap[menu.categoryId] ?: "Menu"

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(PosSurface, cardShape)
                            .border(
                                BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) PosInk else PosBorder,
                                ),
                                shape = cardShape,
                            )
                            .clickable { onAddToCart(menu) }
                            .testTag("pos_menu_card_${menu.id}"),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            MenuThumbnail(
                                categoryId = menu.categoryId,
                                categoryName = categoryName,
                                menuName = menu.name,
                                imageUrl = menu.imageUrl,
                                contentDescription = menu.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(4f / 3f),
                            )
                            if (isSelected) {
                                Surface(
                                    color = PosAccent,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp),
                                ) {
                                    Text(
                                        text = "${inCartQty}x",
                                        style = MoneySmallStyle,
                                        fontWeight = FontWeight.Bold,
                                        color = PosSurface,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                        ) {
                            Text(
                                text = menu.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = PosInk,
                                maxLines = 2,
                                minLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = Formatters.formatRupiah(menu.price),
                                    style = MoneySmallStyle,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) PosAccent else PosInkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .clickable { onUpdateQty(menu.id, -1) },
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(PosSubtleBg),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Remove,
                                                    contentDescription = "Kurangi ${menu.name}",
                                                    tint = PosInk,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .clickable { onUpdateQty(menu.id, 1) },
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(PosInk),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Add,
                                                    contentDescription = "Tambah ${menu.name}",
                                                    tint = PosSurface,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(48.dp)
                                            .clickable { onAddToCart(menu) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(PosSubtleBg),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Add,
                                                contentDescription = "Tambah ${menu.name} ke pesanan",
                                                tint = PosInk,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PosCheckoutPanel(
    state: WarungUiState,
    onUpdateQty: (String, Int) -> Unit,
    onUpdateOrderDiscount: (BigDecimal) -> Unit,
    onUpdateOrderNote: (String) -> Unit,
    onClearCart: () -> Unit,
    onCompleteSale: (List<PaymentSplit>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totals = FinancialEngine.calculateCartTotals(state.cartItems, state.orderDiscount)
    var discountInput by remember(state.orderDiscount) {
        mutableStateOf(if (state.orderDiscount > BigDecimal.ZERO) state.orderDiscount.toPlainString() else "")
    }
    var splitMode by remember { mutableStateOf(false) }
    var singleMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var cashTenderedInput by remember { mutableStateOf("") }

    var splitCashInput by remember { mutableStateOf("") }
    var splitQrisInput by remember { mutableStateOf("") }
    var splitTransferInput by remember { mutableStateOf("") }

    val paymentSplits = remember(
        splitMode,
        singleMethod,
        totals.netTotal,
        splitCashInput,
        splitQrisInput,
        splitTransferInput,
    ) {
        if (!splitMode) {
            if (totals.netTotal > BigDecimal.ZERO) listOf(PaymentSplit(singleMethod, totals.netTotal))
            else emptyList()
        } else {
            buildList {
                splitCashInput.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }?.let {
                    add(PaymentSplit(PaymentMethod.CASH, it))
                }
                splitQrisInput.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }?.let {
                    add(PaymentSplit(PaymentMethod.QRIS, it))
                }
                splitTransferInput.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }?.let {
                    add(PaymentSplit(PaymentMethod.TRANSFER, it))
                }
            }
        }
    }

    val splitValidation = FinancialEngine.validateSplitPayments(totals.netTotal, paymentSplits)
    val tenderedAmount = cashTenderedInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val cashChange = (tenderedAmount - totals.netTotal).max(BigDecimal.ZERO)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Pesanan Saat Ini",
                style = MaterialTheme.typography.headlineSmall,
                color = PosInk,
            )
            if (state.cartItems.isNotEmpty()) {
                TextButton(
                    onClick = onClearCart,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = PosNegative)
                    Spacer(Modifier.width(4.dp))
                    Text("Kosongkan", color = PosNegative, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (state.cartItems.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            EmptyStateView(
                title = "Belum Ada Pesanan",
                description = "Ketuk menu pada katalog untuk menambahkan pesanan.",
                icon = Icons.Outlined.ShoppingBag,
            )
            return
        }

        Spacer(Modifier.height(8.dp))
        PosHairlineDivider()

        state.cartItems.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.menu.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = PosInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${Formatters.formatRupiah(item.menu.price)} × ${item.qty}",
                        style = MoneySmallStyle,
                        color = PosMuted,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onUpdateQty(item.menu.id, -1) },
                        modifier = Modifier.testTag("cart_dec_${item.menu.id}"),
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Kurangi jumlah", tint = PosInk, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        "${item.qty}",
                        style = MoneySmallStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = PosInk,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                    IconButton(
                        onClick = { onUpdateQty(item.menu.id, 1) },
                        modifier = Modifier.testTag("cart_inc_${item.menu.id}"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Tambah jumlah", tint = PosInk, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (index < state.cartItems.lastIndex) PosHairlineDivider()
        }

        PosHairlineDivider()
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = discountInput,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    discountInput = clean
                    onUpdateOrderDiscount(clean.toBigDecimalOrNull() ?: BigDecimal.ZERO)
                },
                label = { Text("Diskon (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pos_discount_input"),
            )
            OutlinedTextField(
                value = state.orderNote,
                onValueChange = onUpdateOrderNote,
                label = { Text("Catatan") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pos_note_input"),
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = PosInkSecondary)
            RupiahAmountText(totals.grossSales, color = PosInk)
        }
        if (totals.totalDiscount > BigDecimal.ZERO) {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Diskon", style = MaterialTheme.typography.bodyMedium, color = PosNegative)
                RupiahAmountText(-totals.totalDiscount, color = PosNegative)
            }
        }
        Spacer(Modifier.height(8.dp))
        PosHairlineDivider()
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Total Tagihan", style = MaterialTheme.typography.titleLarge, color = PosInk)
            AnimatedRupiahText(totals.netTotal, color = PosInk, large = true)
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Bayar Campuran", style = MaterialTheme.typography.titleSmall, color = PosInk)
            Switch(
                checked = splitMode,
                onCheckedChange = { splitMode = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PosSurface,
                    checkedTrackColor = PosInk,
                ),
                modifier = Modifier.testTag("pos_split_switch"),
            )
        }

        if (!splitMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = singleMethod == method,
                        onClick = { singleMethod = method },
                        label = { Text(method.label, maxLines = 1) },
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PosInk,
                            selectedLabelColor = PosSurface,
                            containerColor = PosSubtleBg,
                            labelColor = PosInkSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = singleMethod == method,
                            borderColor = PosBorder,
                            selectedBorderColor = PosInk,
                        ),
                        modifier = Modifier.testTag("pos_pay_${method.apiValue}"),
                    )
                }
            }
            if (singleMethod == PaymentMethod.CASH) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cashTenderedInput,
                    onValueChange = { cashTenderedInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Uang Diterima (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (tenderedAmount >= totals.netTotal && tenderedAmount > BigDecimal.ZERO) {
                    Text(
                        "Kembalian: ${Formatters.formatRupiah(cashChange)}",
                        style = MoneyMediumStyle,
                        color = PosPositive,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = splitCashInput,
                onValueChange = { splitCashInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("Nominal Tunai (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("split_cash_input"),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = splitQrisInput,
                onValueChange = { splitQrisInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("Nominal QRIS (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("split_qris_input"),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = splitTransferInput,
                onValueChange = { splitTransferInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("Nominal Transfer (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("split_transfer_input"),
            )
            if (splitValidation is ValidationResult.Invalid) {
                Text(
                    splitValidation.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = PosNegative,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onCompleteSale(paymentSplits) },
            enabled = !state.actionInFlight && splitValidation is ValidationResult.Valid,
            colors = ButtonDefaults.buttonColors(
                containerColor = PosInk,
                contentColor = PosSurface,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("pos_confirm_sale_button"),
        ) {
            Text(
                if (state.actionInFlight) "Memproses Pembayaran..." else "Proses Pembayaran",
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PosSalesHistoryList(
    sales: List<SaleRecord>,
    isOwner: Boolean,
    actionInFlight: Boolean,
    onVoidSale: (String, String) -> Unit,
) {
    var voidTarget by remember { mutableStateOf<SaleRecord?>(null) }
    var voidReason by remember { mutableStateOf("") }

    if (sales.isEmpty()) {
        EmptyStateView(
            title = "Belum Ada Transaksi",
            description = "Transaksi yang diselesaikan kasir akan tercatat otomatis di sini.",
            icon = Icons.Outlined.ReceiptLong,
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
        items(sales, key = { it.id }) { sale ->
            val isVoided = sale.status == "voided"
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
                        text = sale.invoiceNumber,
                        style = MoneySmallStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = PosInk,
                    )
                    Text(
                        text = if (isVoided) "Dibatalkan" else "Selesai",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isVoided) PosNegative else PosPositive,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    Formatters.formatDisplayTimestamp(sale.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
                )
                Spacer(Modifier.height(8.dp))
                sale.items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${item.qty}× ${item.menuNameSnapshot}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PosInkSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            Formatters.formatRupiah(item.lineTotal),
                            style = MoneySmallStyle,
                            color = PosInk,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val payText = sale.payments.joinToString(" + ") {
                        "${it.paymentMethod.label} (${Formatters.formatRupiah(it.amount)})"
                    }
                    Text(
                        payText.ifBlank { "-" },
                        style = MaterialTheme.typography.bodySmall,
                        color = PosMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    RupiahAmountText(
                        amount = sale.total,
                        color = if (isVoided) PosNegative else PosInk,
                    )
                }

                if (!sale.voidReason.isNullOrBlank()) {
                    Text(
                        "Alasan Batal: ${sale.voidReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PosNegative,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                if (!isVoided && isOwner) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            voidTarget = sale
                            voidReason = ""
                        },
                        enabled = !actionInFlight,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, PosNegative.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PosNegative),
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 48.dp)
                            .testTag("void_sale_${sale.id}"),
                    ) {
                        Icon(Icons.Outlined.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Batalkan Transaksi")
                    }
                }
            }
            PosHairlineDivider(startIndent = 16.dp)
        }
    }

    val target = voidTarget
    if (target != null) {
        AlertDialog(
            containerColor = PosSurface,
            shape = MaterialTheme.shapes.large,
            onDismissRequest = { voidTarget = null },
            title = { Text("Batalkan ${target.invoiceNumber}", style = MaterialTheme.typography.headlineSmall, color = PosInk) },
            text = {
                Column {
                    Text(
                        "Saldo kas/QRIS dan stok bahan akan dikembalikan seperti semula. Catatan pembatalan tetap tersimpan rapi di laporan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PosMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = voidReason,
                        onValueChange = { voidReason = it },
                        label = { Text("Alasan Pembatalan (Wajib)") },
                        singleLine = false,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("void_reason_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVoidSale(target.id, voidReason)
                        voidTarget = null
                    },
                    enabled = voidReason.trim().length >= 3,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PosNegative, contentColor = PosSurface),
                    modifier = Modifier.testTag("confirm_void_button"),
                ) {
                    Text("Konfirmasi Batal")
                }
            },
            dismissButton = {
                TextButton(onClick = { voidTarget = null }) { Text("Batal", color = PosInk) }
            },
        )
    }
}

@Composable
private fun ReceiptSuccessDialog(
    businessName: String,
    invoiceNumber: String,
    total: BigDecimal,
    items: List<CartItem>,
    payments: List<PaymentSplit>,
    isDuplicateWarning: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val receiptText = remember(invoiceNumber, items, payments) {
        buildString {
            appendLine("=== $businessName ===")
            appendLine("No: $invoiceNumber")
            appendLine("------------------------")
            items.forEach {
                appendLine("${it.qty}x ${it.menu.name} = ${Formatters.formatRupiah(it.lineNet)}")
            }
            appendLine("------------------------")
            appendLine("TOTAL: ${Formatters.formatRupiah(total)}")
            payments.forEach {
                appendLine("Bayar ${it.method.label}: ${Formatters.formatRupiah(it.amount)}")
            }
            appendLine("Terima kasih!")
        }
    }

    AlertDialog(
        containerColor = PosSurface,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = PosPositive, modifier = Modifier.size(32.dp)) },
        title = {
            Text(
                if (isDuplicateWarning) "Transaksi Sudah Tercatat" else "Transaksi Berhasil",
                style = MaterialTheme.typography.headlineSmall,
                color = PosInk,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(invoiceNumber, style = MoneySmallStyle, fontWeight = FontWeight.Bold, color = PosInk)
                Text(Formatters.formatRupiah(total), style = MoneyMediumStyle, color = PosAccent)
                Spacer(Modifier.height(6.dp))
                items.forEach {
                    Text("${it.qty}× ${it.menu.name} — ${Formatters.formatRupiah(it.lineNet)}", style = MaterialTheme.typography.bodySmall, color = PosInkSecondary)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = PosBorder)
                payments.forEach {
                    Text("${it.method.label}: ${Formatters.formatRupiah(it.amount)}", style = MaterialTheme.typography.bodySmall, color = PosInkSecondary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                modifier = Modifier.testTag("receipt_new_tx_button"),
            ) {
                Text("Transaksi Baru")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, receiptText)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Bagikan Struk $invoiceNumber"))
            }) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = PosInk)
                Spacer(Modifier.width(4.dp))
                Text("Bagikan Struk", color = PosInk)
            }
        },
    )
}
