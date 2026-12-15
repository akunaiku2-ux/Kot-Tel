@file:Suppress("FunctionNaming")

package app.tgcloud.drive.navigation

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.tgcloud.feature.backup.BackupScreen
import app.tgcloud.feature.backup.BackupViewModel
import app.tgcloud.feature.sync.SyncScreen
import app.tgcloud.feature.sync.SyncViewModel
import app.tgcloud.feature.torrent.TorrentScreen
import app.tgcloud.feature.torrent.TorrentViewModel

internal fun NavGraphBuilder.auxiliaryDestinations(navController: NavHostController) {
    backupDestination(navController)
    torrentDestination(navController)
    syncDestination(navController)
}

private fun NavGraphBuilder.backupDestination(navController: NavHostController) {
    composable<BackupRoute> {
        val viewModel: BackupViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        BackupScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onRetry = viewModel::retry,
        )
    }
}

private fun NavGraphBuilder.torrentDestination(navController: NavHostController) {
    composable<TorrentRoute> {
        val viewModel: TorrentViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        TorrentScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onRetry = viewModel::retry,
        )
    }
}

private fun NavGraphBuilder.syncDestination(navController: NavHostController) {
    composable<SyncRoute> {
        val viewModel: SyncViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        SyncScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onRetry = viewModel::retry,
        )
    }
}
