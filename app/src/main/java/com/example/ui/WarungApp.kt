package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.LoadingStateView
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.catering.CateringScreen
import com.example.ui.state.LocalWarungStore
import com.example.ui.state.WarungAction
import com.example.ui.state.WarungStore
import com.example.ui.state.WarungViewModel
import com.example.ui.components.WarungLogoBadge
import com.example.ui.swiftui.SwiftNavigationHeader
import com.example.ui.swiftui.SwiftTabItem
import com.example.ui.swiftui.SwiftTabView
import com.example.ui.swiftui.SwiftToastOverlay
import com.example.ui.swiftui.ZStack
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.warungColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
sealed interface WarungRoute {
    @Serializable
    data object Dashboard : WarungRoute

    @Serializable
    data object Pos : WarungRoute

    @Serializable
    data object Catering : WarungRoute

    @Serializable
    data object Inventory : WarungRoute

    @Serializable
    data object Finance : WarungRoute

    @Serializable
    data object Reports : WarungRoute
}

enum class WarungDestination(
    val route: WarungRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    DASHBOARD(WarungRoute.Dashboard, "Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
    POS(WarungRoute.Pos, "Kasir", Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale, "nav_pos"),
    CATERING(WarungRoute.Catering, "Catering", Icons.Filled.EventNote, Icons.Outlined.EventNote, "nav_catering"),
    INVENTORY(WarungRoute.Inventory, "Bahan", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_inventory"),
    FINANCE(WarungRoute.Finance, "Uang", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
    REPORTS(WarungRoute.Reports, "Catatan", Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports");

    fun toSwiftTabItem(): SwiftTabItem = SwiftTabItem(
        id = name,
        label = label,
        selectedIcon = selectedIcon,
        unselectedIcon = unselectedIcon,
        testTag = tag,
    )

    companion object {
        fun fromDestination(destination: NavDestination?): WarungDestination {
            if (destination == null) return DASHBOARD
            return entries.firstOrNull { destination.hasRoute(it.route::class) } ?: DASHBOARD
        }
    }
}

val LocalWarungNavigator = staticCompositionLocalOf<(WarungDestination) -> Unit> {
    {}
}

private fun NavHostController.navigateToTab(destination: WarungDestination) {
    if (currentDestination?.hasRoute(destination.route::class) == true) return
    navigate(destination.route) {
        popUpTo<WarungRoute.Dashboard> {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun WarungApp(store: WarungStore = viewModel<WarungViewModel>()) {
    val isBootstrapping by remember(store) {
        store.state.map { it.session.isBootstrapping }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = store.state.value.session.isBootstrapping)
    val colors = MaterialTheme.warungColors

    if (isBootstrapping) {
        Surface(
            color = colors.canvas,
            modifier = Modifier.fillMaxSize(),
        ) {
            LoadingStateView("Menyiapkan Warung Tiga Siti...")
        }
        return
    }

    val businessName by remember(store) {
        store.state.map {
            it.session.businessSettings?.businessName?.ifBlank { "Warung Tiga Siti" } ?: "Warung Tiga Siti"
        }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = store.state.value.session.businessSettings?.businessName?.ifBlank { "Warung Tiga Siti" }
            ?: "Warung Tiga Siti",
    )
    val snackbarPair by remember(store) {
        store.state.map { it.feedback.snackbarMessage to it.feedback.snackbarIsError }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = store.state.value.feedback.snackbarMessage to store.state.value.feedback.snackbarIsError,
    )
    val (snackbarMessage, snackbarIsError) = snackbarPair

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestinationNode = navBackStackEntry?.destination
    val currentDest = remember(currentDestinationNode) {
        WarungDestination.fromDestination(currentDestinationNode)
    }
    val navigateToTab = remember(navController) {
        { dest: WarungDestination -> navController.navigateToTab(dest) }
    }
    val activeCateringCount by remember(store) {
        store.state.map { st -> st.catering.orders.count { it.orderStatus.isActiveOrder } }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = 0)
    val lowStockCount by remember(store) {
        store.state.map { st -> st.catalog.ingredients.count { it.isLowStock } }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = 0)
    val tabItems = remember(activeCateringCount, lowStockCount) {
        WarungDestination.entries.map { dest ->
            val badge = when (dest) {
                WarungDestination.CATERING -> activeCateringCount
                WarungDestination.INVENTORY -> lowStockCount
                else -> 0
            }
            dest.toSwiftTabItem().copy(badgeCount = badge)
        }
    }
    val onSelectTab: (SwiftTabItem) -> Unit = remember(navigateToTab) {
        { tab ->
            WarungDestination.entries.firstOrNull { it.name == tab.id }?.let(navigateToTab)
            Unit
        }
    }
    val onRefreshClick: () -> Unit = remember(store) {
        { store.send(WarungAction.System.RefreshAll) }
    }

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            delay(2200)
            store.send(WarungAction.System.ClearSnackbar)
        }
    }

    val enterFadeSpec = remember { tween<Float>(durationMillis = 135, easing = FastOutSlowInEasing) }
    val exitFadeSpec = remember { tween<Float>(durationMillis = 90, easing = LinearEasing) }
    val slideSpec = remember { tween<IntOffset>(durationMillis = 155, easing = FastOutSlowInEasing) }

    CompositionLocalProvider(
        LocalWarungStore provides store,
        LocalWarungNavigator provides navigateToTab,
    ) {
        SwiftTabView(
            tabs = tabItems,
            selectedId = currentDest.name,
            onSelect = onSelectTab,
        ) {
            ZStack(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    SwiftNavigationHeader(
                        title = currentDest.label,
                        subtitle = businessName,
                        leading = {
                            WarungLogoBadge(
                                size = 38.dp,
                                modifier = Modifier.testTag("topbar_business_logo"),
                            )
                        },
                        trailing = {
                            val themeController = LocalThemeController.current
                            IconButton(
                                onClick = {
                                    val next = if (themeController.isDarkResolved) AppThemeMode.LIGHT else AppThemeMode.DARK
                                    themeController.onModeChange(next)
                                },
                                modifier = Modifier.testTag("topbar_theme_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (themeController.isDarkResolved) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = if (themeController.isDarkResolved) "Beralih ke mode terang" else "Beralih ke mode gelap",
                                    tint = colors.accent,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            IconButton(
                                onClick = onRefreshClick,
                                modifier = Modifier.testTag("topbar_refresh"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Muat ulang data",
                                    tint = colors.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        },
                    )

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = WarungRoute.Dashboard,
                            enterTransition = {
                                val fromIdx = WarungDestination.fromDestination(initialState.destination).ordinal
                                val toIdx = WarungDestination.fromDestination(targetState.destination).ordinal
                                val dir = if (toIdx >= fromIdx) 1 else -1
                                fadeIn(animationSpec = enterFadeSpec) +
                                    slideInHorizontally(animationSpec = slideSpec) { width -> dir * (width / 28) }
                            },
                            exitTransition = {
                                val fromIdx = WarungDestination.fromDestination(initialState.destination).ordinal
                                val toIdx = WarungDestination.fromDestination(targetState.destination).ordinal
                                val dir = if (toIdx >= fromIdx) -1 else 1
                                fadeOut(animationSpec = exitFadeSpec) +
                                    slideOutHorizontally(animationSpec = slideSpec) { width -> dir * (width / 36) }
                            },
                            popEnterTransition = {
                                fadeIn(animationSpec = enterFadeSpec)
                            },
                            popExitTransition = {
                                fadeOut(animationSpec = exitFadeSpec)
                            },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable<WarungRoute.Dashboard> { DashboardScreen() }
                            composable<WarungRoute.Pos> { PosScreen() }
                            composable<WarungRoute.Catering> { CateringScreen() }
                            composable<WarungRoute.Inventory> { InventoryScreen() }
                            composable<WarungRoute.Finance> { FinanceScreen() }
                            composable<WarungRoute.Reports> { ReportsScreen() }
                        }
                    }
                }

                // Floating iOS capsule toast overlay
                SwiftToastOverlay(
                    message = snackbarMessage,
                    isError = snackbarIsError,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp),
                )
            }
        }
    }
}
