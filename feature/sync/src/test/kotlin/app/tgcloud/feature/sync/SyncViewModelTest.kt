package app.tgcloud.feature.sync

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
internal class SyncViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun localPreviewDoesNotClaimSyncHistoryOrIndexCounts() = runTest(mainDispatcherRule.dispatcher) {
        val snapshot = localEmptySnapshot()
        val viewModel = SyncViewModel(SyncRepository { snapshot })
        advanceUntilIdle()

        assertEquals(SyncUiState.Empty(snapshot), viewModel.state.value)
    }

    @Test
    fun retryRecoversAfterRepositoryFailure() = runTest(mainDispatcherRule.dispatcher) {
        var attempts = 0
        val snapshot = localEmptySnapshot()
        val repository = SyncRepository {
            attempts += 1
            if (attempts == 1) throw IOException("test-only failure") else snapshot
        }
        val viewModel = SyncViewModel(repository)
        advanceUntilIdle()
        assertEquals(SyncUiState.Error, viewModel.state.value)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(SyncUiState.Empty(snapshot), viewModel.state.value)
        assertEquals(2, attempts)
    }

    private fun localEmptySnapshot() = SyncSnapshot(
        lastRunDescription = null,
        pendingChangeCount = null,
        conflictCount = null,
        isLocalPreview = true,
    )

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
