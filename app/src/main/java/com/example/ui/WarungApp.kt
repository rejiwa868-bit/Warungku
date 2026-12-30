package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.StaffProfile
import com.example.domain.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PosHairlineDivider
import com.example.ui.components.StatusBadge
import com.example.ui.screens.CloudLoginScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.StaffPinScreen
import com.example.ui.state.WarungViewModel
import com.example.ui.theme.PosAccent
import com.example.ui.theme.PosBorder
import com.example.ui.theme.PosBorderStrong
import com.example.ui.theme.PosCanvas
import com.example.ui.theme.PosInk
import com.example.ui.theme.PosMuted
import com.example.ui.theme.PosNegative
import com.example.ui.theme.PosSubtleBg
import com.example.ui.theme.PosSurface

enum class WarungDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    DASHBOARD("Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
    POS("Kasir", Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale, "nav_pos"),
    INVENTORY("Stok", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_inventory"),
    FINANCE("Kas", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
    REPORTS("Laporan", Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
}

@Composable
fun WarungApp(viewModel: WarungViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isBootstrapping) {
        Surface(
            color = PosCanvas,
            modifier = Modifier.fillMaxSize(),
        ) {
            LoadingStateView("Menyiapkan aplikasi WarungKu...")
        }
        return
    }

    if (!state.isPreviewMode && !state.hasCloudSession) {
        CloudLoginScreen(
            isSupabaseConfigured = state.isSupabaseConfigured,
            isBusy = state.isAuthBusy,
            errorMessage = state.authError,
            onLogin = viewModel::signInCloud,
            onBackToPreview = viewModel::enableLocalPreviewMode,
        )
        return
    }

    val activeStaff = state.activeStaff
    if (!state.isPreviewMode && activeStaff == null) {
        StaffPinScreen(
            cloudEmail = state.cloudEmail,
            staffList = state.staffProfiles,
            isBusy = state.isAuthBusy,
            pinError = state.pinError,
            onRefreshStaff = viewModel::loadStaffProfiles,
            onVerifyPin = viewModel::verifyStaffPin,
            onLogoutCloud = viewModel::signOutCloud,
        )
        return
    }

    val resolvedStaff = activeStaff ?: StaffProfile(
        id = "u-owner",
        name = "Pak Hendra (Pemilik)",
        email = "owner@warungku.id",
        phone = "",
        role = UserRole.OWNER,
        isActive = true,
    )

    val visibleDestinations = remember(resolvedStaff.role) {
        when (resolvedStaff.role) {
            UserRole.OWNER -> WarungDestination.entries
            UserRole.CASHIER -> listOf(WarungDestination.POS)
            UserRole.INVENTORY -> listOf(WarungDestination.INVENTORY)
        }
    }

    var currentDest by rememberSaveable(resolvedStaff.role) {
        mutableStateOf(
            when (resolvedStaff.role) {
                UserRole.OWNER -> WarungDestination.DASHBOARD
                UserRole.CASHIER -> WarungDestination.POS
                UserRole.INVENTORY -> WarungDestination.INVENTORY
            },
        )
    }

    var showRoleSwitcher by remember { mutableStateOf(false) }
    val switchRoleAction: () -> Unit = if (state.isPreviewMode) {
        { showRoleSwitcher = true }
    } else {
        viewModel::requestStaffSwitch
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearSnackbar()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PosCanvas),
    ) {
        val useRail = maxWidth >= 760.dp

        Scaffold(
            containerColor = PosCanvas,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                PosTopBar(
                    currentDest = currentDest,
                    resolvedStaff = resolvedStaff,
                    isPreviewMode = state.isPreviewMode,
                    onOpenRoleSwitcher = { showRoleSwitcher = true },
                    onRefresh = viewModel::refreshAllData,
                    onSwitchStaff = viewModel::requestStaffSwitch,
                    onLogout = viewModel::signOutCloud,
                )
            },
            bottomBar = {
                if (!useRail && visibleDestinations.size > 1) {
                    PosBottomBar(
                        destinations = visibleDestinations,
                        currentDest = currentDest,
                        onSelect = { currentDest = it },
                    )
                }
            },
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (state.snackbarIsError) PosNegative else PosInk,
                        contentColor = PosSurface,
                        shape = RoundedCornerShape(10.dp),
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && visibleDestinations.size > 1) {
                    PosNavigationRail(
                        destinations = visibleDestinations,
                        currentDest = currentDest,
                        onSelect = { currentDest = it },
                    )
                }

                AnimatedContent(
                    targetState = currentDest,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
                    },
                    label = "pos_module_switch",
                    modifier = Modifier.fillMaxSize(),
                ) { dest ->
                    when (dest) {
                        WarungDestination.DASHBOARD -> DashboardScreen(
                            state = state,
                            onNavigateToPos = { currentDest = WarungDestination.POS },
                            onNavigateToInventory = { currentDest = WarungDestination.INVENTORY },
                            onNavigateToFinance = { currentDest = WarungDestination.FINANCE },
                            onRetry = viewModel::refreshAllData,
                            onRequestSwitchRole = switchRoleAction,
                        )

                        WarungDestination.POS -> PosScreen(
                            state = state,
                            onSelectCategory = viewModel::selectMenuCategory,
                            onAddToCart = viewModel::addToCart,
                            onUpdateQty = viewModel::updateCartItemQty,
                            onUpdateOrderDiscount = viewModel::updateOrderDiscount,
                            onUpdateOrderNote = viewModel::updateOrderNote,
                            onClearCart = viewModel::clearCart,
                            onCompleteSale = viewModel::completeSale,
                            onDismissReceipt = viewModel::dismissReceipt,
                            onVoidSale = viewModel::voidSale,
                            onRetry = viewModel::refreshAllData,
                            onRequestSwitchRole = switchRoleAction,
                        )

                        WarungDestination.INVENTORY -> InventoryScreen(
                            state = state,
                            onAdjustStock = viewModel::adjustStock,
                            onSaveIngredient = viewModel::saveIngredient,
                            onPostPurchase = viewModel::postPurchase,
                            onSettlePurchasePayable = viewModel::settlePurchasePayable,
                            onSaveMenu = viewModel::saveMenu,
                            onCreateMenuCategory = viewModel::createMenuCategory,
                            onAddRecipeIngredient = viewModel::addRecipeIngredient,
                            onDeleteRecipeIngredient = viewModel::deleteRecipeIngredient,
                            onUpdateAutoDeductSetting = viewModel::updateBusinessSettings,
                            onRetry = viewModel::refreshAllData,
                            onRequestSwitchRole = switchRoleAction,
                        )

                        WarungDestination.FINANCE -> FinanceScreen(
                            state = state,
                            onPostExpense = viewModel::postExpense,
                            onTransferCash = viewModel::transferCash,
                            onSettleQris = viewModel::settleQris,
                            onCloseCashDay = viewModel::closeCashDay,
                            onRetry = viewModel::refreshAllData,
                            onRequestSwitchRole = switchRoleAction,
                        )

                        WarungDestination.REPORTS -> ReportsScreen(
                            state = state,
                            onSelectPeriod = viewModel::selectReportPeriod,
                            onUpdateBusinessSettings = viewModel::updateBusinessSettings,
                            onExportFeedback = { msg -> viewModel.notifyUser(msg, msg.startsWith("Gagal")) },
                            onRetry = viewModel::refreshAllData,
                            onRequestSwitchRole = switchRoleAction,
                            onResetPreviewData = viewModel::resetPreviewData,
                            onEnableCloudMode = viewModel::enableCloudMode,
                        )
                    }
                }
            }
        }
    }

    if (showRoleSwitcher && state.isPreviewMode) {
        RoleSwitcherDialog(
            staffList = state.staffProfiles,
            activeStaffId = resolvedStaff.id,
            onSelectStaff = { staff ->
                viewModel.switchRoleQuick(staff)
                showRoleSwitcher = false
            },
            onDismiss = { showRoleSwitcher = false },
        )
    }
}

@Composable
private fun PosTopBar(
    currentDest: WarungDestination,
    resolvedStaff: StaffProfile,
    isPreviewMode: Boolean,
    onOpenRoleSwitcher: () -> Unit,
    onRefresh: () -> Unit,
    onSwitchStaff: () -> Unit,
    onLogout: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PosSurface)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentDest.label,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PosInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = resolvedStaff.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isPreviewMode) {
                    OutlinedButton(
                        onClick = onOpenRoleSwitcher,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PosSurface,
                            contentColor = PosInk,
                        ),
                        border = BorderStroke(1.dp, PosBorderStrong),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("topbar_role_switcher"),
                    ) {
                        Text(
                            resolvedStaff.role.label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Icon(
                            Icons.Outlined.ArrowDropDown,
                            contentDescription = "Ganti peran",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("topbar_refresh"),
                ) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = "Muat ulang data",
                        tint = PosInk,
                        modifier = Modifier.size(20.dp),
                    )
                }

                if (!isPreviewMode) {
                    IconButton(
                        onClick = onSwitchStaff,
                        modifier = Modifier.testTag("topbar_switch_staff"),
                    ) {
                        Icon(
                            Icons.Outlined.SwapHoriz,
                            contentDescription = "Ganti Shift PIN",
                            tint = PosInk,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onLogout,
                        modifier = Modifier.testTag("topbar_logout"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = "Keluar akun cloud",
                            tint = PosInk,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = PosBorder)
    }
}

@Composable
private fun PosBottomBar(
    destinations: List<WarungDestination>,
    currentDest: WarungDestination,
    onSelect: (WarungDestination) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PosSurface)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = PosBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { dest ->
                val selected = currentDest == dest
                val tint = if (selected) PosInk else PosMuted
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 58.dp)
                        .clickable { onSelect(dest) }
                        .testTag(dest.tag),
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .width(28.dp)
                                .height(2.dp)
                                .background(PosInk),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosNavigationRail(
    destinations: List<WarungDestination>,
    currentDest: WarungDestination,
    onSelect: (WarungDestination) -> Unit,
) {
    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(72.dp)
                .fillMaxHeight()
                .background(PosSurface)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            destinations.forEach { dest ->
                val selected = currentDest == dest
                val tint = if (selected) PosInk else PosMuted
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 56.dp)
                        .background(if (selected) PosSubtleBg else Color.Transparent)
                        .clickable { onSelect(dest) }
                        .testTag(dest.tag),
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(2.dp)
                                .height(28.dp)
                                .background(PosAccent),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        VerticalDivider(thickness = 1.dp, color = PosBorder)
    }
}

@Composable
fun RoleSwitcherDialog(
    staffList: List<StaffProfile>,
    activeStaffId: String,
    onSelectStaff: (StaffProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        containerColor = PosSurface,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Ganti Peran Staf", style = MaterialTheme.typography.headlineSmall, color = PosInk)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Pilih akun untuk mencoba hak akses tiap peran tanpa PIN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
                )
            }
        },
        text = {
            Column(modifier = Modifier.testTag("role_switcher_dialog")) {
                staffList.forEachIndexed { idx, staff ->
                    val isSelected = staff.id == activeStaffId
                    val accessNote = when (staff.role) {
                        UserRole.OWNER -> "Akses penuh semua menu"
                        UserRole.CASHIER -> "Kasir & riwayat penjualan"
                        UserRole.INVENTORY -> "Stok bahan, mutasi & belanja"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .background(if (isSelected) PosSubtleBg else PosSurface)
                            .clickable { onSelectStaff(staff) }
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                            .testTag("quick_role_card_${staff.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                staff.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = PosInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                accessNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = PosMuted,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(
                            text = if (isSelected) "Aktif" else staff.role.label,
                            tone = when {
                                isSelected -> BadgeTone.EXECUTIVE
                                staff.role == UserRole.OWNER -> BadgeTone.SUCCESS
                                staff.role == UserRole.INVENTORY -> BadgeTone.WARNING
                                else -> BadgeTone.NEUTRAL
                            },
                        )
                    }
                    if (idx < staffList.lastIndex) {
                        PosHairlineDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = PosInk, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}
