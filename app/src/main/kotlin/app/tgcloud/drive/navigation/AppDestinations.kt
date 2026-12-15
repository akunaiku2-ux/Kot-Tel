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
    accountsDestination()
    settingsDestination(settings, onThemeModeChange, onDynamicColorChange)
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
