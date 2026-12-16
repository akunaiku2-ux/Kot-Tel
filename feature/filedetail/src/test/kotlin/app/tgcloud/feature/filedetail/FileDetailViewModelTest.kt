package app.tgcloud.feature.filedetail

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
internal class FileDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun fakeRepositoryEmitsLoadingThenFileContent() = runTest(mainDispatcherRule.dispatcher) {
        val sample = sampleFile()
        val viewModel = FileDetailViewModel(FileDetailRepository { sample })

        viewModel.load("file-123")
        assertEquals(FileDetailUiState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(FileDetailUiState.Content(sample), viewModel.state.value)
    }

    @Test
    fun missingFakeRecordProducesMissingState() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = FileDetailViewModel(FileDetailRepository { null })

        viewModel.load("missing")
        advanceUntilIdle()

        assertEquals(FileDetailUiState.Missing, viewModel.state.value)
    }

    @Test
    fun retryRecoversAfterFakeRepositoryFailure() = runTest(mainDispatcherRule.dispatcher) {
        var attempts = 0
        val repository = FileDetailRepository {
            attempts += 1
            if (attempts == 1) throw IOException("test-only failure")
            sampleFile()
        }
        val viewModel = FileDetailViewModel(repository)

        viewModel.load("file-123")
        advanceUntilIdle()
        assertEquals(FileDetailUiState.Error, viewModel.state.value)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(FileDetailUiState.Content(sampleFile()), viewModel.state.value)
        assertEquals(2, attempts)
    }

    private fun sampleFile() = FileDetail(
        name = "Sample document.pdf",
        contentType = "PDF document",
        sizeDescription = "2.4 MB",
        modifiedDescription = "Not synced",
        locationDescription = "Local preview",
        versionDescription = "1",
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
