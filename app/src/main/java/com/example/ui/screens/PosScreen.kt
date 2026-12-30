package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.outlined.ShoppingCart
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FinexyBentoCard
import com.example.ui.components.FinexyTableHeaderBar
import com.example.ui.components.FinexyTableHeaderText
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PermissionDeniedView
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StatusBadge
import com.example.ui.state.WarungUiState
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyBrushes
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralBorder
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyCoralStart
import com.example.ui.theme.FinexyGreenText
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyPearl
import com.example.ui.theme.FinexyRedText
import com.example.ui.theme.FinexySubtle
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.TableHeaderStyle
import com.example.ui.theme.bentoFrostedGlass
import com.example.ui.theme.bentoGradientBorder
import com.example.ui.theme.bentoInteractive
import com.example.ui.theme.bentoSheenEffect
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
            title = "Khusus Kasir & Owner",
            description = "Akun Stok & Dapur tidak memiliki akses kasir. Ganti ke PIN Kasir atau Owner untuk membuka POS.",
            onSwitchRole = onRequestSwitchRole,
        )
        return
    }

    if (state.isDataLoading && state.menus.isEmpty()) {
        LoadingStateView("Memuat katalog menu kasir...")
        return
    }
    if (state.dataError != null && state.menus.isEmpty()) {
        ErrorStateView(state.dataError, onRetry = onRetry)
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Floating Pill Segment Switcher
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PosSegmentPill(
                        label = "Kasir POS",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pos_tab_new"),
                    )
                    PosSegmentPill(
                        label = "Riwayat (${state.sales.size})",
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pos_tab_history"),
                    )
                }
            }
        }

        if (selectedTab == 0) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 820.dp
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(modifier = Modifier.weight(0.6f).fillMaxHeight()) {
                            PosMenuCatalog(
                                state = state,
                                onSelectCategory = onSelectCategory,
                                onAddToCart = onAddToCart,
                            )
                        }
                        FinexyBentoCard(
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.weight(0.4f).fillMaxHeight(),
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
                            bottomPadding = if (totalQty > 0) 94.dp else 16.dp,
                        )
                        if (totalQty > 0) {
                            val barShape = RoundedCornerShape(50)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .shadow(8.dp, barShape, ambientColor = FinexyCharcoal.copy(alpha = 0.25f))
                                    .clip(barShape)
                                    .background(FinexyBrushes.CharcoalWalletGradient, barShape)
                                    .bentoSheenEffect(enabled = true)
                                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), barShape)
                                    .bentoInteractive(shape = barShape, highlightColor = FinexyCoralStart) {
                                        showCheckoutSheet = true
                                    }
                                    .testTag("pos_open_cart_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(FinexyBrushes.CoralHeroGradient),
                                        ) {
                                            Icon(Icons.Outlined.ShoppingCart, contentDescription = null, tint = FinexyWhite, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                "$totalQty Item di Pesanan",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = FinexyWhite,
                                            )
                                            Text(
                                                "Ketuk untuk bayar",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FinexySubtle,
                                            )
                                        }
                                    }
                                    AnimatedRupiahText(
                                        amount = cartTotals.netTotal,
                                        color = FinexyWhite,
                                    )
                                }
                            }
                        }
                    }

                    if (showCheckoutSheet) {
                        ModalBottomSheet(
                            containerColor = FinexyWhite,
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
                                modifier = Modifier.height(620.dp),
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
private fun PosSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val bg by animateColorAsState(
        targetValue = if (selected) FinexyCharcoal else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pos_seg_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) FinexyWhite else FinexyMuted,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pos_seg_fg",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(bg, shape)
            .bentoInteractive(shape = shape, highlightColor = FinexyCoralMid, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PosMenuCatalog(
    state: WarungUiState,
    onSelectCategory: (String?) -> Unit,
    onAddToCart: (MenuItem) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp = 16.dp,
) {
    var searchQuery by remember { mutableStateOf("") }
    val activeMenus = state.menus.filter { it.isActive }
    val catFiltered = if (state.selectedMenuCategoryId == null) {
        activeMenus
    } else {
        activeMenus.filter { it.categoryId == state.selectedMenuCategoryId }
    }
    val filteredMenus = if (searchQuery.isBlank()) {
        catFiltered
    } else {
        catFiltered.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
    val cartQtyMap = state.cartItems.associate { it.menu.id to it.qty }
    val categoryNameMap = remember(state.menuCategories) { state.menuCategories.associate { it.id to it.name } }
    val catColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = FinexyCharcoal,
        selectedLabelColor = FinexyWhite,
        containerColor = FinexyWhite,
        labelColor = FinexyMuted,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama menu...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = FinexyMuted) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = state.selectedMenuCategoryId == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Semua (${activeMenus.size})") },
                        shape = RoundedCornerShape(50),
                        colors = catColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.selectedMenuCategoryId == null,
                            borderColor = FinexyBorder,
                            selectedBorderColor = FinexyCharcoal,
                        ),
                        modifier = Modifier.testTag("pos_cat_all"),
                    )
                }
                items(state.menuCategories.filter { it.isActive }, key = { it.id }) { cat ->
                    FilterChip(
                        selected = state.selectedMenuCategoryId == cat.id,
                        onClick = { onSelectCategory(cat.id) },
                        label = { Text(cat.name) },
                        shape = RoundedCornerShape(50),
                        colors = catColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.selectedMenuCategoryId == cat.id,
                            borderColor = FinexyBorder,
                            selectedBorderColor = FinexyCharcoal,
                        ),
                    )
                }
            }
        }

        if (filteredMenus.isEmpty()) {
            EmptyStateView(
                title = "Menu Tidak Ditemukan",
                description = "Ubah kata kunci pencarian atau pilih kategori menu lain.",
                icon = Icons.Outlined.RestaurantMenu,
                modifier = Modifier.padding(12.dp),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = bottomPadding, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredMenus, key = { it.id }) { menu ->
                    val inCartQty = cartQtyMap[menu.id] ?: 0
                    val isSelected = inCartQty > 0
                    val cardShape = MaterialTheme.shapes.large
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = if (isSelected) 4.dp else 1.dp,
                                shape = cardShape,
                                ambientColor = Color.Black.copy(alpha = 0.05f),
                            )
                            .clip(cardShape)
                            .background(if (isSelected) FinexyCoralSoft else FinexyWhite, cardShape)
                            .bentoGradientBorder(active = isSelected, shape = cardShape, inactiveColor = FinexyBorder)
                            .bentoInteractive(shape = cardShape, highlightColor = FinexyCoralMid) { onAddToCart(menu) }
                            .testTag("pos_menu_card_${menu.id}"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = if (isSelected) FinexyWhite else FinexyPearl,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = (categoryNameMap[menu.categoryId] ?: "Menu"),
                                        style = TableHeaderStyle,
                                        color = if (isSelected) FinexyCoralMid else FinexyMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                if (isSelected) {
                                    Spacer(Modifier.width(4.dp))
                                    StatusBadge(text = "${inCartQty}x", tone = BadgeTone.EXECUTIVE)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = menu.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = FinexyCharcoal,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = if (isSelected) FinexyCoralBorder else FinexyBorder)
                            Spacer(Modifier.height(8.dp))
                            RupiahAmountText(
                                amount = menu.price,
                                color = if (isSelected) FinexyCoralMid else FinexyCharcoal,
                            )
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
            if (totals.netTotal > BigDecimal.ZERO) {
                listOf(PaymentSplit(singleMethod, totals.netTotal))
            } else emptyList()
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
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("RINCIAN PESANAN", style = TableHeaderStyle, color = FinexyCoralMid)
                Text("Pembayaran Kasir", style = MaterialTheme.typography.titleLarge, color = FinexyCharcoal)
            }
            if (state.cartItems.isNotEmpty()) {
                TextButton(onClick = onClearCart) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(17.dp), tint = FinexyRedText)
                    Spacer(Modifier.width(4.dp))
                    Text("Kosongkan", color = FinexyRedText)
                }
            }
        }

        if (state.cartItems.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            EmptyStateView(
                title = "Belum Ada Pesanan",
                description = "Ketuk menu pada daftar untuk mulai membuat pesanan.",
                icon = Icons.Outlined.ShoppingCart,
            )
            return
        }

        Spacer(Modifier.height(10.dp))
        FinexyBentoCard(
            containerColor = FinexyPearl,
            contentPadding = PaddingValues(10.dp),
        ) {
            FinexyTableHeaderBar {
                FinexyTableHeaderText("Item Menu", modifier = Modifier.weight(1f))
                FinexyTableHeaderText("Qty", modifier = Modifier.width(84.dp), textAlign = TextAlign.Center)
            }
            state.cartItems.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.menu.name, style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                        Text(
                            "${Formatters.formatRupiah(item.menu.price)} × ${item.qty}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            color = FinexyMuted,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onUpdateQty(item.menu.id, -1) },
                            modifier = Modifier.testTag("cart_dec_${item.menu.id}"),
                        ) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Kurangi jumlah", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            "${item.qty}",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMono,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        IconButton(
                            onClick = { onUpdateQty(item.menu.id, 1) },
                            modifier = Modifier.testTag("cart_inc_${item.menu.id}"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Tambah jumlah", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (index < state.cartItems.lastIndex) {
                    HorizontalDivider(color = FinexyBorder)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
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
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f).testTag("pos_discount_input"),
            )
            OutlinedTextField(
                value = state.orderNote,
                onValueChange = onUpdateOrderNote,
                label = { Text("Catatan") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f).testTag("pos_note_input"),
            )
        }

        Spacer(Modifier.height(12.dp))
        FinexyBentoCard(
            containerColor = FinexyCoralSoft,
            borderColor = FinexyCoralBorder,
            contentPadding = PaddingValues(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = FinexyMuted)
                RupiahAmountText(totals.grossSales, color = FinexyCharcoal)
            }
            if (totals.totalDiscount > BigDecimal.ZERO) {
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Diskon", style = MaterialTheme.typography.bodyMedium, color = FinexyRedText)
                    RupiahAmountText(-totals.totalDiscount, color = FinexyRedText)
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = FinexyCoralBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Total Tagihan", style = MaterialTheme.typography.titleMedium, color = FinexyCharcoal)
                AnimatedRupiahText(totals.netTotal, color = FinexyCoralMid, large = true)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Bayar Campuran (Tunai + QRIS)", style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
            Switch(
                checked = splitMode,
                onCheckedChange = { splitMode = it },
                colors = SwitchDefaults.colors(checkedThumbColor = FinexyWhite, checkedTrackColor = FinexyCoralMid),
                modifier = Modifier.testTag("pos_split_switch"),
            )
        }

        if (!splitMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = singleMethod == method,
                        onClick = { singleMethod = method },
                        label = { Text(method.label) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FinexyCharcoal,
                            selectedLabelColor = FinexyWhite,
                            containerColor = FinexyPearl,
                            labelColor = FinexyCharcoal,
                        ),
                        modifier = Modifier.testTag("pos_pay_${method.apiValue}"),
                    )
                }
            }
            if (singleMethod == PaymentMethod.CASH) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = cashTenderedInput,
                    onValueChange = { cashTenderedInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Uang Diterima (Hitung Kembalian)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (tenderedAmount >= totals.netTotal && tenderedAmount > BigDecimal.ZERO) {
                    Text(
                        "Kembalian: ${Formatters.formatRupiah(cashChange)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMono,
                        color = FinexyGreenText,
                        modifier = Modifier.padding(top = 4.dp),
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
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().testTag("split_cash_input"),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = splitQrisInput,
                onValueChange = { splitQrisInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("Nominal QRIS (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().testTag("split_qris_input"),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = splitTransferInput,
                onValueChange = { splitTransferInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("Nominal Transfer (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().testTag("split_transfer_input"),
            )
            if (splitValidation is ValidationResult.Invalid) {
                Text(
                    splitValidation.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = FinexyRedText,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { onCompleteSale(paymentSplits) },
            enabled = !state.actionInFlight && splitValidation is ValidationResult.Valid,
            colors = ButtonDefaults.buttonColors(containerColor = FinexyCoralMid, contentColor = FinexyWhite),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("pos_confirm_sale_button"),
        ) {
            Text(
                if (state.actionInFlight) "Memproses Transaksi..." else "Selesaikan & Cetak Struk",
                fontWeight = FontWeight.SemiBold,
            )
        }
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
        Box(modifier = Modifier.padding(12.dp)) {
            EmptyStateView(
                title = "Belum Ada Transaksi",
                description = "Transaksi yang diselesaikan kasir akan tercatat otomatis di sini.",
                icon = Icons.Outlined.ReceiptLong,
            )
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(sales, key = { it.id }) { sale ->
            val isVoided = sale.status == "voided"
            FinexyBentoCard(
                borderColor = if (isVoided) FinexyRedText.copy(alpha = 0.35f) else FinexyBorder,
                contentPadding = PaddingValues(14.dp),
            ) {
                FinexyTableHeaderBar {
                    Text(
                        text = sale.invoiceNumber,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMono,
                        color = FinexyCharcoal,
                        modifier = Modifier.weight(1f),
                    )
                    StatusBadge(
                        text = if (isVoided) "Dibatalkan" else "Selesai",
                        tone = if (isVoided) BadgeTone.ERROR else BadgeTone.SUCCESS,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "${Formatters.formatDisplayDate(sale.businessDate)} • ${Formatters.formatDisplayTimestamp(sale.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMono,
                    color = FinexyMuted,
                )
                Spacer(Modifier.height(6.dp))
                sale.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${item.qty}x ${item.menuNameSnapshot}", style = MaterialTheme.typography.bodySmall, color = FinexyCharcoal)
                        Text(
                            Formatters.formatRupiah(item.lineTotal),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            color = FinexyCharcoal,
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = FinexyBorder)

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
                        color = FinexyMuted,
                        modifier = Modifier.weight(1f),
                    )
                    RupiahAmountText(
                        amount = sale.total,
                        color = if (isVoided) FinexyRedText else FinexyCharcoal,
                    )
                }

                if (!sale.voidReason.isNullOrBlank()) {
                    Text(
                        "Alasan Batal: ${sale.voidReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinexyRedText,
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
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, FinexyRedText.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FinexyRedText),
                        modifier = Modifier.align(Alignment.End).testTag("void_sale_${sale.id}"),
                    ) {
                        Icon(Icons.Outlined.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Batalkan Transaksi")
                    }
                }
            }
        }
    }

    val target = voidTarget
    if (target != null) {
        AlertDialog(
            containerColor = FinexyWhite,
            shape = MaterialTheme.shapes.large,
            onDismissRequest = { voidTarget = null },
            title = { Text("Batalkan ${target.invoiceNumber}", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column {
                    Text(
                        "Saldo kas/QRIS dan stok bahan akan dikembalikan seperti semula. Catatan pembatalan tetap tersimpan rapi di laporan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinexyMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = voidReason,
                        onValueChange = { voidReason = it },
                        label = { Text("Alasan Pembatalan (Wajib)") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth().testTag("void_reason_input"),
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
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyRedText),
                    modifier = Modifier.testTag("confirm_void_button"),
                ) {
                    Text("Konfirmasi Batal")
                }
            },
            dismissButton = {
                TextButton(onClick = { voidTarget = null }) { Text("Batal") }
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
        containerColor = FinexyWhite,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = FinexyGreenText, modifier = Modifier.size(34.dp)) },
        title = {
            Text(
                if (isDuplicateWarning) "Transaksi Sudah Tercatat" else "Transaksi Berhasil",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(invoiceNumber, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                Text("Total: ${Formatters.formatRupiah(total)}", style = MoneyMediumStyle, color = FinexyCoralMid)
                Spacer(Modifier.height(6.dp))
                items.forEach {
                    Text("${it.qty}x ${it.menu.name} — ${Formatters.formatRupiah(it.lineNet)}", style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = FinexyBorder)
                payments.forEach {
                    Text("${it.method.label}: ${Formatters.formatRupiah(it.amount)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal),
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
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Bagikan Struk")
            }
        },
    )
}
