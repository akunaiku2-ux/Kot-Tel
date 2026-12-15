@file:Suppress("FunctionNaming")

package app.tgcloud.drive.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.tgcloud.drive.R
import app.tgcloud.drive.data.filedetail.LOCAL_PREVIEW_FILE_ID
import app.tgcloud.drive.data.settings.AppSettings
import app.tgcloud.drive.data.settings.ThemeMode
import app.tgcloud.drive.features.accounts.AccountsScreen
import app.tgcloud.drive.features.accounts.AccountsViewModel
import app.tgcloud.drive.features.drive.DriveScreen
import app.tgcloud.drive.features.drive.DriveViewModel
import app.tgcloud.drive.features.onboarding.OnboardingScreen
import app.tgcloud.drive.features.onboarding.OnboardingViewModel
import app.tgcloud.drive.features.settings.SettingsScreen
import app.tgcloud.feature.filedetail.FileDetailActions
import app.tgcloud.feature.filedetail.FileDetailScreen
import app.tgcloud.feature.filedetail.FileDetailViewModel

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

private fun NavGraphBuilder.appDestinations(
    navController: NavHostController,
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOnboardingComplete: () -> Unit,
) {
    onboardingDestination(navController, onOnboardingComplete)
    driveDestination(navController)
    fileDetailDestination(navController)
    accountsDestination(navController)
    settingsDestination(settings, onThemeModeChange, onDynamicColorChange)
}

private fun NavGraphBuilder.onboardingDestination(
    navController: NavHostController,
    onOnboardingComplete: () -> Unit,
) {
    composable<OnboardingRoute> {
        val viewModel: OnboardingViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        OnboardingScreen(
            state = state,
            onApiIdChange = viewModel::updateApiId,
            onApiHashChange = viewModel::updateApiHash,
            onContinue = {
                viewModel.clearCredentialDrafts()
                onOnboardingComplete()
                navController.navigate(DriveRoute) {
                    popUpTo<OnboardingRoute> { inclusive = true }
                    launchSingleTop = true
                }
            },
        )
    }
}

private fun NavGraphBuilder.driveDestination(navController: NavHostController) {
    composable<DriveRoute> {
        val viewModel: DriveViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        DriveScreen(
            state = state,
            onQueryChange = viewModel::updateQuery,
            onOpenAccounts = { navController.navigateToTopLevel(AccountsRoute) },
            onOpenFile = { fileId -> navController.navigate(FileDetailRoute(fileId)) },
            onOpenExampleFile = { navController.navigate(FileDetailRoute(LOCAL_PREVIEW_FILE_ID)) },
        )
    }
}

private fun NavGraphBuilder.fileDetailDestination(navController: NavHostController) {
    composable<FileDetailRoute> { backStackEntry ->
        val route = backStackEntry.toRoute<FileDetailRoute>()
        val viewModel: FileDetailViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(route.fileId) { viewModel.load(route.fileId) }
        FileDetailScreen(
            state = state,
            actions = FileDetailActions(
                onBack = { navController.popBackStack() },
                onRetry = viewModel::retry,
                onDownload = {},
                onShare = {},
                onPlay = {},
                onDelete = {},
            ),
        )
    }
}

private fun NavGraphBuilder.accountsDestination(navController: NavHostController) {
    composable<AccountsRoute> {
        val viewModel: AccountsViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        AccountsScreen(
            state = state,
            onPhoneChange = viewModel::updatePhoneNumber,
            onCodeChange = viewModel::updateCode,
            onPasswordChange = viewModel::updatePassword,
            onSubmit = viewModel::submitCurrentStep,
            onReset = viewModel::resetDemo,
        )
    }
}

private fun NavGraphBuilder.settingsDestination(
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    composable<SettingsRoute> {
        SettingsScreen(
            settings = settings,
            onThemeModeChange = onThemeModeChange,
            onDynamicColorChange = onDynamicColorChange,
        )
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
            currentDestination?.hasRoute<FileDetailRoute>() == true,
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
        selected = currentDestination?.hasRoute<SettingsRoute>() == true,
    ),
)

private fun NavHostController.navigateToTopLevel(route: Any) {
    navigate(route) {
        popUpTo<DriveRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private data class TopLevelDestination(val route: Any, val label: String, val icon: ImageVector, val selected: Boolean)

private val railWidth = 840.dp
