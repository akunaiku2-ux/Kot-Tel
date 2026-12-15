@file:Suppress("FunctionNaming")

package app.tgcloud.drive.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.tgcloud.drive.R
import app.tgcloud.feature.settings.AppSettings
import app.tgcloud.feature.settings.ThemeMode

@Composable
internal fun AppNavigationHost(
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOnboardingComplete: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showNavigation = currentDestination?.hasRoute<OnboardingRoute>() == false
    val startDestination = remember {
        if (settings.onboardingCompleted) DriveRoute else OnboardingRoute
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = showNavigation && maxWidth >= railWidth
        Scaffold(
            bottomBar = {
                if (showNavigation && !useRail) {
                    AppBottomNavigation(navController, currentDestination)
                }
            },
        ) { contentPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
                if (useRail) AppNavigationRail(navController, currentDestination)
                AppNavigationGraph(
                    navController = navController,
                    startDestination = startDestination,
                    settings = settings,
                    onThemeModeChange = onThemeModeChange,
                    onDynamicColorChange = onDynamicColorChange,
                    onOnboardingComplete = onOnboardingComplete,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun AppNavigationGraph(
    navController: NavHostController,
    startDestination: Any,
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOnboardingComplete: () -> Unit,
    modifier: Modifier,
) {
    NavHost(navController = navController, startDestination = startDestination, modifier = modifier) {
        appDestinations(navController, settings, onThemeModeChange, onDynamicColorChange, onOnboardingComplete)
    }
}

@Composable
private fun AppBottomNavigation(navController: NavHostController, currentDestination: NavDestination?) {
    NavigationBar {
        topLevelDestinations(currentDestination).forEach { destination ->
            NavigationBarItem(
                selected = destination.selected,
                onClick = { navController.navigateToTopLevel(destination.route) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(destination.label) },
            )
        }
    }
}

@Composable
private fun AppNavigationRail(navController: NavHostController, currentDestination: NavDestination?) {
    NavigationRail {
        topLevelDestinations(currentDestination).forEach { destination ->
            NavigationRailItem(
                selected = destination.selected,
                onClick = { navController.navigateToTopLevel(destination.route) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(destination.label) },
                alwaysShowLabel = true,
            )
        }
    }
}

@Composable
private fun topLevelDestinations(currentDestination: NavDestination?): List<TopLevelDestination> = listOf(
    TopLevelDestination(
        route = DriveRoute,
        label = stringResource(R.string.nav_drive),
        icon = Icons.Filled.Home,
        selected = currentDestination?.hasRoute<DriveRoute>() == true ||
            currentDestination?.hasRoute<FileDetailRoute>() == true ||
            currentDestination?.hasRoute<PlayerRoute>() == true,
    ),
    TopLevelDestination(
        route = TransfersRoute,
        label = stringResource(R.string.nav_transfers),
        icon = Icons.AutoMirrored.Filled.List,
        selected = currentDestination?.hasRoute<TransfersRoute>() == true,
    ),
    TopLevelDestination(
        route = ChannelsRoute,
        label = stringResource(R.string.nav_channels),
        icon = Icons.Filled.Info,
        selected = currentDestination?.hasRoute<ChannelsRoute>() == true,
    ),
    TopLevelDestination(
        route = AccountsRoute,
        label = stringResource(R.string.nav_accounts),
        icon = Icons.Filled.AccountCircle,
        selected = currentDestination?.hasRoute<AccountsRoute>() == true,
    ),
    TopLevelDestination(
        route = SettingsRoute,
        label = stringResource(R.string.nav_settings),
        icon = Icons.Filled.Settings,
        selected = currentDestination?.hasRoute<SettingsRoute>() == true ||
            currentDestination?.hasRoute<CacheRoute>() == true ||
            currentDestination?.hasRoute<BackupRoute>() == true ||
            currentDestination?.hasRoute<TorrentRoute>() == true ||
            currentDestination?.hasRoute<SyncRoute>() == true,
    ),
)

internal fun NavHostController.navigateToTopLevel(route: Any) {
    navigate(route) {
        popUpTo<DriveRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private data class TopLevelDestination(val route: Any, val label: String, val icon: ImageVector, val selected: Boolean)

private val railWidth = 840.dp
