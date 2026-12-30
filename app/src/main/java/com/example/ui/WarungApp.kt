package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.StatusBadge
import com.example.ui.screens.CloudLoginScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.StaffPinScreen
import com.example.ui.state.WarungViewModel
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyCanvas
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralBorder
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyPearl
import com.example.ui.theme.FinexyRedText
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.TableHeaderStyle
import com.example.ui.theme.bentoGradientBorder
import com.example.ui.theme.bentoInteractive

enum class WarungDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    DASHBOARD("Beranda", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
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
            color = FinexyCanvas,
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
        name = "Pak Hendra (Owner)",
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
            .background(FinexyCanvas),
    ) {
        val useRail = maxWidth >= 760.dp

        Scaffold(
            containerColor = FinexyCanvas,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                FinexyFloatingTopBar(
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
                    FinexyFloatingBottomPillBar(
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
                        containerColor = if (state.snackbarIsError) FinexyRedText else FinexyCharcoal,
                        contentColor = FinexyWhite,
                        shape = RoundedCornerShape(18.dp),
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
                    FinexyFloatingRail(
                        destinations = visibleDestinations,
                        currentDest = currentDest,
                        onSelect = { currentDest = it },
                    )
                }

                AnimatedContent(
                    targetState = currentDest,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(210)) togetherWith fadeOut(animationSpec = tween(150))
                    },
                    label = "finexy_module_switch",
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
private fun FinexyFloatingTopBar(
    currentDest: WarungDestination,
    resolvedStaff: StaffProfile,
    isPreviewMode: Boolean,
    onOpenRoleSwitcher: () -> Unit,
    onRefresh: () -> Unit,
    onSwitchStaff: () -> Unit,
    onLogout: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FinexyWhite)
                .border(BorderStroke(1.dp, FinexyBorder), RoundedCornerShape(14.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(FinexyCoralMid),
                    ) {
                        Text(
                            text = "W",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FinexyWhite,
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text(
                            text = currentDest.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = FinexyCharcoal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = resolvedStaff.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = FinexyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPreviewMode) {
                        OutlinedButton(
                            onClick = onOpenRoleSwitcher,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = FinexyPearl,
                                contentColor = FinexyCharcoal,
                            ),
                            border = BorderStroke(1.dp, FinexyBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("topbar_role_switcher"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(FinexyCoralMid),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                resolvedStaff.role.label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Icon(
                                Icons.Outlined.ArrowDropDown,
                                contentDescription = "Ganti peran preview",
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
                            tint = FinexyCharcoal,
                        )
                    }

                    if (!isPreviewMode) {
                        IconButton(
                            onClick = onSwitchStaff,
                            modifier = Modifier.testTag("topbar_switch_staff"),
                        ) {
                            Icon(Icons.Outlined.SwapHoriz, contentDescription = "Ganti Shift PIN", tint = FinexyCharcoal)
                        }
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("topbar_logout"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Keluar akun cloud", tint = FinexyCharcoal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinexyFloatingBottomPillBar(
    destinations: List<WarungDestination>,
    currentDest: WarungDestination,
    onSelect: (WarungDestination) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .background(FinexyWhite)
            .border(BorderStroke(1.dp, FinexyBorder)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { dest ->
                val selected = currentDest == dest
                val contentColor = if (selected) FinexyCoralMid else FinexyMuted
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .bentoInteractive(onClick = { onSelect(dest) })
                        .testTag(dest.tag),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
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
private fun FinexyFloatingRail(
    destinations: List<WarungDestination>,
    currentDest: WarungDestination,
    onSelect: (WarungDestination) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(start = 12.dp, top = 6.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            color = FinexyWhite,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, FinexyBorder),
            modifier = Modifier
                .width(72.dp)
                .fillMaxHeight(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 14.dp, horizontal = 6.dp),
            ) {
                destinations.forEach { dest ->
                    val selected = currentDest == dest
                    val itemShape = RoundedCornerShape(10.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 52.dp)
                            .clip(itemShape)
                            .background(if (selected) FinexyCoralSoft else Color.Transparent, itemShape)
                            .bentoInteractive(shape = itemShape, onClick = { onSelect(dest) })
                            .testTag(dest.tag),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = if (selected) FinexyCoralMid else FinexyMuted,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) FinexyCoralMid else FinexyMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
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
        containerColor = FinexyWhite,
        shape = MaterialTheme.shapes.large,
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    "PROFIL & HAK AKSES",
                    style = TableHeaderStyle,
                    color = FinexyCoralMid,
                )
                Spacer(Modifier.height(2.dp))
                Text("Ganti Peran Cepat", style = MaterialTheme.typography.headlineSmall, color = FinexyCharcoal)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("role_switcher_dialog"),
            ) {
                Text(
                    "Pilih peran staf untuk mencoba hak akses menu tanpa PIN:",
                    style = MaterialTheme.typography.bodySmall,
                    color = FinexyMuted,
                )
                staffList.forEach { staff ->
                    val isSelected = staff.id == activeStaffId
                    val accessNote = when (staff.role) {
                        UserRole.OWNER -> "Akses Penuh: Beranda, Kasir, Stok, Kas & Laporan"
                        UserRole.CASHIER -> "Kasir & Riwayat Penjualan"
                        UserRole.INVENTORY -> "Stok Bahan, Mutasi & Belanja"
                    }
                    val shape = MaterialTheme.shapes.medium
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (isSelected) FinexyCoralSoft else FinexyPearl)
                            .bentoGradientBorder(active = isSelected, shape = shape, inactiveColor = FinexyBorder)
                            .bentoInteractive(shape = shape, highlightColor = FinexyCoralMid) { onSelectStaff(staff) }
                            .testTag("quick_role_card_${staff.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) FinexyCoralMid else FinexyWhite),
                                ) {
                                    Icon(
                                        Icons.Outlined.Badge,
                                        contentDescription = null,
                                        tint = if (isSelected) FinexyWhite else FinexyCharcoal,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(staff.name, style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                                    Text(
                                        accessNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FinexyMuted,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusBadge(
                                text = staff.role.label,
                                tone = when (staff.role) {
                                    UserRole.OWNER -> BadgeTone.EXECUTIVE
                                    UserRole.CASHIER -> BadgeTone.NEUTRAL
                                    UserRole.INVENTORY -> BadgeTone.WARNING
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = FinexyCharcoal) }
        },
    )
}
