package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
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
import androidx.compose.ui.graphics.TransformOrigin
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
import com.example.ui.state.LocalWarungStore
import com.example.ui.state.WarungAction
import com.example.ui.state.WarungStore
import com.example.ui.state.WarungViewModel
import com.example.ui.swiftui.SwiftNavigationHeader
import com.example.ui.swiftui.SwiftTabItem
import com.example.ui.swiftui.SwiftTabView
import com.example.ui.swiftui.SwiftToastOverlay
import com.example.ui.swiftui.ZStack
import com.example.ui.theme.warungColors
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
sealed interface WarungRoute {
    @Serializable
    data object Dashboard : WarungRoute

    @Serializable
    data object Pos : WarungRoute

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
    val state by store.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.warungColors

    if (state.session.isBootstrapping) {
        Surface(
            color = colors.canvas,
            modifier = Modifier.fillMaxSize(),
        ) {
            LoadingStateView("Menyiapkan Warung Tiga Siti...")
        }
        return
    }

    val businessName = state.session.businessSettings?.businessName?.ifBlank { "Warung Tiga Siti" } ?: "Warung Tiga Siti"
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = WarungDestination.fromDestination(navBackStackEntry?.destination)
    val navigateToTab = remember(navController) {
        { dest: WarungDestination -> navController.navigateToTab(dest) }
    }
    val tabItems = remember { WarungDestination.entries.map { it.toSwiftTabItem() } }

    LaunchedEffect(state.feedback.snackbarMessage) {
        val msg = state.feedback.snackbarMessage
        if (!msg.isNullOrBlank()) {
            delay(2600)
            store.send(WarungAction.System.ClearSnackbar)
        }
    }

    val slideSpring = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    CompositionLocalProvider(
        LocalWarungStore provides store,
        LocalWarungNavigator provides navigateToTab,
    ) {
        SwiftTabView(
            tabs = tabItems,
            selectedId = currentDest.name,
            onSelect = { tab ->
                WarungDestination.entries.firstOrNull { it.name == tab.id }?.let(navigateToTab)
            },
        ) {
            ZStack(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                // NavigationStack shell: large iOS header + sliding stack content
                Column(modifier = Modifier.fillMaxSize()) {
                    SwiftNavigationHeader(
                        title = currentDest.label,
                        subtitle = businessName,
                        trailing = {
                            IconButton(
                                onClick = { store.send(WarungAction.System.RefreshAll) },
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
                                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                                    slideInHorizontally(animationSpec = slideSpring) { it / 12 }
                            },
                            exitTransition = {
                                fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                                    slideOutHorizontally(animationSpec = slideSpring) { -it / 16 }
                            },
                            popEnterTransition = {
                                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                                    slideInHorizontally(animationSpec = slideSpring) { -it / 12 }
                            },
                            popExitTransition = {
                                scaleOut(
                                    targetScale = 0.94f,
                                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                                ) + fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                            },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable<WarungRoute.Dashboard> { DashboardScreen() }
                            composable<WarungRoute.Pos> { PosScreen() }
                            composable<WarungRoute.Inventory> { InventoryScreen() }
                            composable<WarungRoute.Finance> { FinanceScreen() }
                            composable<WarungRoute.Reports> { ReportsScreen() }
                        }
                    }
                }

                // Floating iOS capsule toast overlay
                SwiftToastOverlay(
                    message = state.feedback.snackbarMessage,
                    isError = state.feedback.snackbarIsError,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp),
                )
            }
        }
    }
}
