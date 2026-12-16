package app.tgcloud.feature.transfers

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
internal class TransferViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun repositoryQueueMovesFromLoadingToContent() = runTest(mainDispatcherRule.dispatcher) {
        val queue = sampleQueue()
        val viewModel = TransferViewModel(TransferRepository { queue })

        viewModel.load()
        assertEquals(TransferUiState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(TransferUiState.Content(queue), viewModel.state.value)
    }

    @Test
    fun emptyRepositoryQueueProducesEmptyState() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = TransferViewModel(TransferRepository { TransferQueueSnapshot(emptyList(), false) })

        viewModel.load()
        advanceUntilIdle()

        assertEquals(TransferUiState.Empty, viewModel.state.value)
    }

    @Test
    fun retryRecoversAfterRepositoryFailure() = runTest(mainDispatcherRule.dispatcher) {
        var attempts = 0
        val repository = TransferRepository {
            attempts += 1
            if (attempts == 1) throw IOException("test-only failure")
            sampleQueue()
        }
        val viewModel = TransferViewModel(repository)

        viewModel.load()
        advanceUntilIdle()
        assertEquals(TransferUiState.Error, viewModel.state.value)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(TransferUiState.Content(sampleQueue()), viewModel.state.value)
        assertEquals(2, attempts)
    }

    private fun sampleQueue() = TransferQueueSnapshot(
        items = listOf(
            TransferQueueItem(
                id = "transfer-1",
                fileName = "Family archive.zip",
                direction = TransferDirection.DOWNLOAD,
                status = TransferStatus.RUNNING,
                progressFraction = 0.62f,
                progressDescription = "620 MB of 1 GB",
            ),
        ),
        isLocalPreview = false,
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
