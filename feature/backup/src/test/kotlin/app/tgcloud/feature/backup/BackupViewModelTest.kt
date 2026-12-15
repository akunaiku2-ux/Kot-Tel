package app.tgcloud.feature.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
internal class BackupViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun localEmptySnapshotDoesNotClaimABackupExists() = runTest(mainDispatcherRule.dispatcher) {
        val snapshot = BackupSnapshot(lastBackupDescription = null, isLocalPreview = true)
        val viewModel = BackupViewModel(BackupRepository { snapshot })
        advanceUntilIdle()

        assertEquals(BackupUiState.Empty(snapshot), viewModel.state.value)
    }

    @Test
    fun retryRecoversAfterRepositoryFailure() = runTest(mainDispatcherRule.dispatcher) {
        var attempts = 0
        val snapshot = BackupSnapshot(lastBackupDescription = null, isLocalPreview = true)
        val repository = BackupRepository {
            attempts += 1
            if (attempts == 1) throw IOException("test-only failure") else snapshot
        }
        val viewModel = BackupViewModel(repository)
        advanceUntilIdle()
        assertEquals(BackupUiState.Error, viewModel.state.value)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(BackupUiState.Empty(snapshot), viewModel.state.value)
        assertEquals(2, attempts)
    }

    internal class MainDispatcherRule : TestWatcher() {
        val dispatcher = StandardTestDispatcher()

        override fun starting(description: Description) {
            Dispatchers.setMain(dispatcher)
        }

        override fun finished(description: Description) {
            Dispatchers.resetMain()
        }
    }
}
