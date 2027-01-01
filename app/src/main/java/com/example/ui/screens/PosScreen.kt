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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.outlined.Edit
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
import com.example.domain.MenuCategory
import com.example.domain.MenuItem
import com.example.domain.PaymentMethod
import com.example.domain.PaymentSplit
import com.example.domain.SaleRecord
import com.example.ui.components.AnimatedRupiahText
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MenuThumbnail
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.PosUnderlineTabs
import com.example.ui.components.RupiahAmountText
import com.example.ui.components.StatusBadge
import com.example.ui.components.WarungCard
import com.example.ui.components.WarungSubtleCard
import com.example.ui.state.PosCartSlice
import com.example.ui.state.WarungAction
import com.example.ui.state.bindingOf
import com.example.ui.state.rememberWarungState
import com.example.ui.state.rememberWarungStore
import com.example.ui.swiftui.SwiftAlert
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftSearchField
import com.example.ui.swiftui.SwiftSheet
import com.example.ui.theme.CodeMonoSmallStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.ui.theme.warungStrokes
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen() {
    val store = rememberWarungStore()
    val state = rememberWarungState()
    val colors = MaterialTheme.warungColors

    val session = state.session
    val catalog = state.catalog
    val ops = state.operations
    val pos = state.pos
    val feedback = state.feedback

    if (feedback.isDataLoading && catalog.menus.isEmpty()) {
        LoadingStateView("Menyiapkan daftar menu kasir...")
        return
    }
    if (feedback.dataError != null && catalog.menus.isEmpty()) {
        ErrorStateView(feedback.dataError, onRetry = { store.send(WarungAction.System.RefreshAll) })
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        PosUnderlineTabs(
            tabs = listOf("Kasir", "Catatan Jualan (${ops.sales.size})"),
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
                                menus = catalog.menus,
                                menuCategories = catalog.menuCategories,
                                pos = pos,
                                onAction = store::send,
                            )
                        }
                        VerticalDivider(thickness = MaterialTheme.warungStrokes.hairline, color = colors.border)
                        Box(
                            modifier = Modifier
                                .weight(0.38f)
                                .fillMaxHeight()
                                .background(colors.surface),
                        ) {
                            PosCheckoutPanel(
                                pos = pos,
                                actionInFlight = feedback.actionInFlight,
                                onAction = store::send,
                                modifier = Modifier.imePadding(),
                            )
                        }
                    }
                } else {
                    val cartTotals = FinancialEngine.calculateCartTotals(pos.cartItems, pos.orderDiscount)
                    val totalQty = pos.cartItems.sumOf { it.qty }
                    Box(modifier = Modifier.fillMaxSize()) {
                        PosMenuCatalog(
                            menus = catalog.menus,
                            menuCategories = catalog.menuCategories,
                            pos = pos,
                            onAction = store::send,
                            bottomPadding = if (totalQty > 0) 88.dp else 16.dp,
                        )
                        if (totalQty > 0) {
                            val barBg = MaterialTheme.colorScheme.primary
                            val barFg = MaterialTheme.colorScheme.onPrimary
                            Surface(
                                color = barBg,
                                shape = RoundedCornerShape(14.dp),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .heightIn(min = 54.dp)
                                    .clickable { showCheckoutSheet = true }
                                    .testTag("pos_open_cart_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = colors.accent,
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text(
                                                text = "$totalQty item",
                                                style = MoneySmallStyle,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Lihat Pesanan",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = barFg,
                                        )
                                    }
                                    AnimatedRupiahText(
                                        amount = cartTotals.netTotal,
                                        color = barFg,
                                        style = MoneyMediumStyle,
                                    )
                                }
                            }
                        }
                    }

                    if (showCheckoutSheet) {
                        SwiftSheet(
                            title = "Pembayaran",
                            onDismiss = { showCheckoutSheet = false },
                            leadingLabel = "Tutup",
                        ) {
                            PosCheckoutPanel(
                                pos = pos,
                                actionInFlight = feedback.actionInFlight,
                                onAction = { action ->
                                    store.send(action)
                                    if (action is WarungAction.Pos.ClearCart || action is WarungAction.Pos.CompleteSale) {
                                        showCheckoutSheet = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        } else {
            PosSalesHistoryList(
                sales = ops.sales,
                menus = catalog.menus,
                actionInFlight = feedback.actionInFlight,
                onVoidSale = { id, reason -> store.send(WarungAction.Pos.VoidSale(id, reason)) },
                onUpdateSale = { saleId, items, orderDiscount, payments, note ->
                    store.send(WarungAction.Pos.UpdateSale(saleId, items, orderDiscount, payments, note))
                },
            )
        }
    }

    val receipt = pos.lastCompletedSale
    if (receipt != null) {
        ReceiptSuccessDialog(
            businessName = session.businessSettings?.businessName ?: "Warung Tiga Siti",
            invoiceNumber = receipt.invoiceNumber,
            total = BigDecimal.valueOf(receipt.total),
            items = pos.lastCompletedReceiptItems,
            payments = pos.lastCompletedPayments,
            isDuplicateWarning = receipt.duplicate,
            onDismiss = { store.send(WarungAction.Pos.DismissReceipt) },
        )
    }
}

@Composable
private fun PosMenuCatalog(
    menus: List<MenuItem>,
    menuCategories: List<MenuCategory>,
    pos: PosCartSlice,
    onAction: (WarungAction.Pos) -> Unit,
    bottomPadding: Dp = 16.dp,
) {
    val colors = MaterialTheme.warungColors
    var searchQuery by remember { mutableStateOf("") }
    val activeMenus = remember(menus) { menus.filter { it.isActive } }
    val catFiltered = remember(activeMenus, pos.selectedMenuCategoryId) {
        if (pos.selectedMenuCategoryId == null) {
            activeMenus
        } else {
            activeMenus.filter { it.categoryId == pos.selectedMenuCategoryId }
        }
    }
    val filteredMenus = remember(catFiltered, searchQuery) {
        if (searchQuery.isBlank()) catFiltered
        else catFiltered.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
    val cartQtyMap = remember(pos.cartItems) { pos.cartItems.associate { it.menu.id to it.qty } }
    val categoryNameMap = remember(menuCategories) { menuCategories.associate { it.id to it.name } }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = colors.accent,
        selectedLabelColor = colors.onAccent,
        containerColor = colors.subtleBg,
        labelColor = colors.inkSecondary,
    )

    val layout = MaterialTheme.warungLayout
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(top = 8.dp, bottom = 2.dp),
        ) {
            SwiftSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Cari menu cepat...",
                modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = layout.screenHorizontalPadding, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    FilterChip(
                        selected = pos.selectedMenuCategoryId == null,
                        onClick = { onAction(WarungAction.Pos.SelectCategory(null)) },
                        label = { Text("Semua (${activeMenus.size})") },
                        shape = RoundedCornerShape(8.dp),
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = pos.selectedMenuCategoryId == null,
                            borderColor = colors.border,
                            selectedBorderColor = colors.accent,
                            borderWidth = MaterialTheme.warungStrokes.border,
                            selectedBorderWidth = MaterialTheme.warungStrokes.focusedBorder,
                        ),
                        modifier = Modifier.testTag("pos_cat_all"),
                    )
                }
                items(menuCategories.filter { it.isActive }, key = { it.id }) { cat ->
                    FilterChip(
                        selected = pos.selectedMenuCategoryId == cat.id,
                        onClick = { onAction(WarungAction.Pos.SelectCategory(cat.id)) },
                        label = { Text(cat.name) },
                        shape = RoundedCornerShape(8.dp),
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = pos.selectedMenuCategoryId == cat.id,
                            borderColor = colors.border,
                            selectedBorderColor = colors.accent,
                            borderWidth = MaterialTheme.warungStrokes.border,
                            selectedBorderWidth = MaterialTheme.warungStrokes.focusedBorder,
                        ),
                    )
                }
            }
            HorizontalDivider(thickness = MaterialTheme.warungStrokes.hairline, color = colors.border)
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
                columns = GridCells.Adaptive(minSize = if (layout.widthTier == com.example.ui.theme.PhoneWidthTier.COMPACT) 106.dp else 116.dp),
                contentPadding = PaddingValues(start = layout.screenHorizontalPadding, end = layout.screenHorizontalPadding, top = layout.itemSpacing, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(layout.itemSpacing),
                horizontalArrangement = Arrangement.spacedBy(layout.itemSpacing),
            ) {
                items(filteredMenus, key = { it.id }) { menu ->
                    val inCartQty = cartQtyMap[menu.id] ?: 0
                    val isSelected = inCartQty > 0
                    val cardShape = RoundedCornerShape(12.dp)
                    val categoryName = categoryNameMap[menu.categoryId] ?: "Menu"

                    Surface(
                        onClick = { onAction(WarungAction.Pos.AddToCart(menu)) },
                        shape = cardShape,
                        color = if (isSelected) colors.accentSoft.copy(alpha = 0.6f) else colors.surface,
                        border = BorderStroke(
                            width = if (isSelected) MaterialTheme.warungStrokes.focusedBorder else MaterialTheme.warungStrokes.border,
                            color = if (isSelected) colors.accent else colors.border,
                        ),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pos_menu_card_${menu.id}"),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                MenuThumbnail(
                                    categoryId = menu.categoryId,
                                    categoryName = categoryName,
                                    menuName = menu.name,
                                    imageUrl = menu.imageUrl,
                                    contentDescription = menu.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 10f),
                                )
                                if (isSelected) {
                                    Surface(
                                        color = colors.accent,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp),
                                    ) {
                                        Text(
                                            text = "${inCartQty}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                            ) {
                                Text(
                                    text = menu.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.ink,
                                    maxLines = 2,
                                    minLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = Formatters.formatRupiah(menu.price),
                                    style = MoneySmallStyle,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) colors.accent else colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (isSelected) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(48.dp)
                                            .clickable { onAction(WarungAction.Pos.UpdateCartQty(menu.id, -1)) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.surface)
                                                .border(
                                                    width = MaterialTheme.warungStrokes.strongBorder,
                                                    color = colors.borderStrong,
                                                    shape = RoundedCornerShape(8.dp),
                                                ),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Remove,
                                                contentDescription = "Kurangi ${menu.name}",
                                                tint = colors.ink,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$inCartQty",
                                        style = MoneySmallStyle,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink,
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(48.dp)
                                            .clickable { onAction(WarungAction.Pos.UpdateCartQty(menu.id, 1)) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.accent),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Add,
                                                contentDescription = "Tambah ${menu.name}",
                                                tint = colors.onAccent,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(48.dp)
                                            .clickable { onAction(WarungAction.Pos.AddToCart(menu)) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.subtleBg),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Add,
                                                contentDescription = "Tambah ${menu.name} ke pesanan",
                                                tint = colors.ink,
                                                modifier = Modifier.size(16.dp),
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
    pos: PosCartSlice,
    actionInFlight: Boolean,
    onAction: (WarungAction.Pos) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val totals = FinancialEngine.calculateCartTotals(pos.cartItems, pos.orderDiscount)
    var discountInput by remember(pos.orderDiscount) {
        mutableStateOf(if (pos.orderDiscount > BigDecimal.ZERO) pos.orderDiscount.toPlainString() else "")
    }
    val noteBinding = bindingOf(pos.orderNote) { onAction(WarungAction.Pos.UpdateOrderNote(it)) }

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
                text = "Pesanan Pembeli",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink,
            )
            if (pos.cartItems.isNotEmpty()) {
                TextButton(
                    onClick = { onAction(WarungAction.Pos.ClearCart) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.negative)
                    Spacer(Modifier.width(4.dp))
                    Text("Kosongkan", color = colors.negative, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (pos.cartItems.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            EmptyStateView(
                title = "Belum Ada Pesanan",
                description = "Ketuk menu pada katalog untuk menambahkan pesanan.",
                icon = Icons.Outlined.ShoppingBag,
            )
            return
        }

        Spacer(Modifier.height(6.dp))
        WarungSubtleCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            pos.cartItems.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.menu.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${Formatters.formatRupiah(item.menu.price)} × ${item.qty}",
                            style = MoneySmallStyle,
                            color = colors.muted,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onAction(WarungAction.Pos.UpdateCartQty(item.menu.id, -1)) },
                            modifier = Modifier.testTag("cart_dec_${item.menu.id}"),
                        ) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Kurangi jumlah", tint = colors.ink, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            "${item.qty}",
                            style = MoneySmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        IconButton(
                            onClick = { onAction(WarungAction.Pos.UpdateCartQty(item.menu.id, 1)) },
                            modifier = Modifier.testTag("cart_inc_${item.menu.id}"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Tambah jumlah", tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (index < pos.cartItems.lastIndex) PosHairlineDivider()
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = discountInput,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    discountInput = clean
                    onAction(WarungAction.Pos.UpdateOrderDiscount(clean.toBigDecimalOrNull() ?: BigDecimal.ZERO))
                },
                label = { Text("Potongan (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pos_discount_input"),
            )
            OutlinedTextField(
                value = noteBinding.value,
                onValueChange = noteBinding.onChange,
                label = { Text("Catatan") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pos_note_input"),
            )
        }

        Spacer(Modifier.height(10.dp))
        WarungSubtleCard(contentPadding = PaddingValues(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Jumlah Harga", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                RupiahAmountText(totals.grossSales, color = colors.ink)
            }
            if (totals.totalDiscount > BigDecimal.ZERO) {
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Potongan", style = MaterialTheme.typography.bodyMedium, color = colors.negative)
                    RupiahAmountText(-totals.totalDiscount, color = colors.negative)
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
                Text("Total Bayar", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                AnimatedRupiahText(totals.netTotal, color = colors.accent, large = true)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Bayar 2 Cara", style = MaterialTheme.typography.titleSmall, color = colors.ink)
            Switch(
                checked = splitMode,
                onCheckedChange = { splitMode = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onAccent,
                    checkedTrackColor = colors.accent,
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
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = colors.subtleBg,
                            labelColor = colors.inkSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = singleMethod == method,
                            borderColor = colors.border,
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                            borderWidth = MaterialTheme.warungStrokes.border,
                            selectedBorderWidth = MaterialTheme.warungStrokes.focusedBorder,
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
                        "Uang Kembali: ${Formatters.formatRupiah(cashChange)}",
                        style = MoneyMediumStyle,
                        color = colors.positive,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = splitCashInput,
                onValueChange = { splitCashInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("Jumlah Uang Cash (Rp)") },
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
                label = { Text("Jumlah Qris (Rp)") },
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
                label = { Text("Jumlah Transfer (Rp)") },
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
                    color = colors.negative,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { onAction(WarungAction.Pos.CompleteSale(paymentSplits)) },
            enabled = !actionInFlight && splitValidation is ValidationResult.Valid,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent,
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("pos_confirm_sale_button"),
        ) {
            Text(
                if (actionInFlight) "Menyimpan..." else "Simpan Pembayaran",
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PosSalesHistoryList(
    sales: List<SaleRecord>,
    menus: List<MenuItem>,
    actionInFlight: Boolean,
    onVoidSale: (String, String) -> Unit,
    onUpdateSale: (String, List<CartItem>, BigDecimal, List<PaymentSplit>, String) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var voidTarget by remember { mutableStateOf<SaleRecord?>(null) }
    var voidReason by remember { mutableStateOf("") }
    var editTarget by remember { mutableStateOf<SaleRecord?>(null) }

    if (sales.isEmpty()) {
        EmptyStateView(
            title = "Belum Ada Catatan Jualan",
            description = "Jualan yang selesai di kasir akan langsung tercatat di sini.",
            icon = Icons.Outlined.ReceiptLong,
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
        items(sales, key = { it.id }) { sale ->
            val isVoided = sale.status == "voided"
            WarungCard(
                contentPadding = PaddingValues(layout.cardPadding),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = sale.invoiceNumber,
                        style = CodeMonoSmallStyle,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink,
                    )
                    StatusBadge(
                        text = if (isVoided) "Dibatalkan" else "Selesai",
                        tone = if (isVoided) BadgeTone.ERROR else BadgeTone.SUCCESS,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    Formatters.formatDisplayTimestamp(sale.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
                Spacer(Modifier.height(8.dp))
                PosHairlineDivider()
                Spacer(Modifier.height(6.dp))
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
                            color = colors.inkSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            Formatters.formatRupiah(item.lineTotal),
                            style = MoneySmallStyle,
                            color = colors.ink,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                PosHairlineDivider()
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
                        color = colors.muted,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    RupiahAmountText(
                        amount = sale.total,
                        color = if (isVoided) colors.negative else colors.ink,
                    )
                }

                if (!sale.voidReason.isNullOrBlank()) {
                    Text(
                        "Alasan Batal: ${sale.voidReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.negative,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                if (!isVoided) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { editTarget = sale },
                            enabled = !actionInFlight,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(MaterialTheme.warungStrokes.strongBorder, colors.accent.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accent),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("edit_sale_${sale.id}"),
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ubah Pesanan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                voidTarget = sale
                                voidReason = ""
                            },
                            enabled = !actionInFlight,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(MaterialTheme.warungStrokes.strongBorder, colors.negative.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.negative),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("void_sale_${sale.id}"),
                        ) {
                            Icon(Icons.Outlined.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Batalkan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    val editing = editTarget
    if (editing != null) {
        EditSaleSheet(
            sale = editing,
            menus = menus,
            actionInFlight = actionInFlight,
            onDismiss = { editTarget = null },
            onSave = { items, orderDiscount, payments, note ->
                onUpdateSale(editing.id, items, orderDiscount, payments, note)
                editTarget = null
            },
        )
    }

    val target = voidTarget
    if (target != null) {
        SwiftAlert(
            title = "Batalkan ${target.invoiceNumber}",
            message = "Uang Cash/Qris/Transfer dan sisa bahan akan dikembalikan seperti semula. Catatan batal tetap tersimpan di buku.",
            confirmLabel = "Ya, Batalkan",
            cancelLabel = "Kembali",
            isDestructive = true,
            confirmEnabled = voidReason.trim().length >= 3,
            confirmTag = "confirm_void_button",
            onDismiss = { voidTarget = null },
            onConfirm = {
                onVoidSale(target.id, voidReason)
                voidTarget = null
            },
            bodyContent = {
                OutlinedTextField(
                    value = voidReason,
                    onValueChange = { voidReason = it },
                    label = { Text("Alasan Batal (Wajib)") },
                    singleLine = false,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("void_reason_input"),
                )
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
    val colors = MaterialTheme.warungColors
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

    SwiftSheet(
        title = if (isDuplicateWarning) "Jualan Sudah Tercatat" else "Pembayaran Disimpan",
        leadingLabel = "Tutup",
        onDismiss = onDismiss,
        footer = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SwiftButton(
                    label = "Bagikan Struk",
                    icon = Icons.Outlined.Share,
                    style = SwiftButtonStyle.SECONDARY,
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, receiptText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Struk $invoiceNumber"))
                    },
                    modifier = Modifier.weight(1f),
                )
                SwiftButton(
                    label = "Berikutnya",
                    style = SwiftButtonStyle.PRIMARY,
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("receipt_new_tx_button"),
                )
            }
        },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.positive, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(6.dp))
            Text(invoiceNumber, style = CodeMonoSmallStyle, fontWeight = FontWeight.Bold, color = colors.muted)
            Text(Formatters.formatRupiah(total), style = MaterialTheme.typography.headlineMedium, color = colors.accent)
        }
        SwiftDivider()
        items.forEach {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("${it.qty}× ${it.menu.name}", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                Text(Formatters.formatRupiah(it.lineNet), style = MoneySmallStyle, color = colors.inkSecondary)
            }
        }
        SwiftDivider()
        payments.forEach {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(it.method.label, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                Text(Formatters.formatRupiah(it.amount), style = MoneySmallStyle, fontWeight = FontWeight.SemiBold, color = colors.ink)
            }
        }
    }
}
