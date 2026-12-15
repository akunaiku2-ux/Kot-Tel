@file:Suppress("FunctionNaming")

package app.tgcloud.drive.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import app.tgcloud.drive.data.filedetail.LOCAL_PREVIEW_FILE_ID
import app.tgcloud.drive.data.player.LOCAL_PREVIEW_PLAYER_ID
import app.tgcloud.feature.accounts.AccountsScreen
import app.tgcloud.feature.accounts.AccountsViewModel
import app.tgcloud.feature.cache.CacheScreen
import app.tgcloud.feature.cache.CacheViewModel
import app.tgcloud.feature.channels.ChannelsScreen
import app.tgcloud.feature.channels.ChannelsViewModel
import app.tgcloud.feature.drive.DriveScreen
import app.tgcloud.feature.drive.DriveViewModel
import app.tgcloud.feature.filedetail.FileDetailActions
import app.tgcloud.feature.filedetail.FileDetailScreen
import app.tgcloud.feature.filedetail.FileDetailViewModel
import app.tgcloud.feature.onboarding.OnboardingScreen
import app.tgcloud.feature.onboarding.OnboardingViewModel
import app.tgcloud.feature.player.PlayerScreen
import app.tgcloud.feature.player.PlayerViewModel
import app.tgcloud.feature.settings.AppSettings
import app.tgcloud.feature.settings.SettingsScreen
import app.tgcloud.feature.settings.ThemeMode
import app.tgcloud.feature.transfers.TransferScreen
import app.tgcloud.feature.transfers.TransferViewModel

internal fun NavGraphBuilder.appDestinations(
    navController: NavHostController,
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOnboardingComplete: () -> Unit,
) {
    onboardingDestination(navController, onOnboardingComplete)
    driveDestination(navController)
    fileDetailDestination(navController)
    transfersDestination()
    channelsDestination()
    playerDestination(navController)
    cacheDestination(navController)
    auxiliaryDestinations(navController)
    accountsDestination()
    settingsDestination(navController, settings, onThemeModeChange, onDynamicColorChange)
}

private fun NavGraphBuilder.onboardingDestination(navController: NavHostController, onOnboardingComplete: () -> Unit) {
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
            onOpenSamplePlayer = { navController.navigate(PlayerRoute(LOCAL_PREVIEW_PLAYER_ID)) },
            onRetry = viewModel::retry,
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

private fun NavGraphBuilder.transfersDestination() {
    composable<TransfersRoute> {
        val viewModel: TransferViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(viewModel) { viewModel.load() }
        TransferScreen(state = state, onRetry = viewModel::retry)
    }
}

private fun NavGraphBuilder.channelsDestination() {
    composable<ChannelsRoute> {
        val viewModel: ChannelsViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        ChannelsScreen(state = state, onRetry = viewModel::retry)
    }
}

private fun NavGraphBuilder.playerDestination(navController: NavHostController) {
    composable<PlayerRoute> { backStackEntry ->
        val route = backStackEntry.toRoute<PlayerRoute>()
        val viewModel: PlayerViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        LaunchedEffect(route.sourceId) { viewModel.load(route.sourceId) }
        PlayerScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onRetry = viewModel::retry,
        )
    }
}

private fun NavGraphBuilder.cacheDestination(navController: NavHostController) {
    composable<CacheRoute> {
        val viewModel: CacheViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        CacheScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onRetry = viewModel::retry,
            onClearCache = {},
        )
    }
}

private fun NavGraphBuilder.accountsDestination() {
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
    navController: NavHostController,
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    composable<SettingsRoute> {
        SettingsScreen(
            settings = settings,
            onThemeModeChange = onThemeModeChange,
            onDynamicColorChange = onDynamicColorChange,
            onOpenCache = { navController.navigate(CacheRoute) },
            onOpenBackup = { navController.navigate(BackupRoute) },
            onOpenTorrent = { navController.navigate(TorrentRoute) },
            onOpenSync = { navController.navigate(SyncRoute) },
        )
    }
}
