package app.tgcloud.feature.drive

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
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
internal class DriveViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun repositoryFilesLoadAndQueryFiltersByName() = runTest(mainDispatcherRule.dispatcher) {
        val files = listOf(
            DriveFileUi(id = "file-1", name = "Notes.txt", detail = "Text file"),
            DriveFileUi(id = "file-2", name = "Photo.jpg", detail = "Image"),
        )
        val viewModel = DriveViewModel(DriveRepository { flowOf(files) })
        advanceUntilIdle()

        assertEquals(files, viewModel.state.value.files)
        assertEquals(false, viewModel.state.value.isLoading)
        viewModel.updateQuery("notes")
        assertEquals(listOf(files.first()), viewModel.state.value.files)
    }

    @Test
    fun retryRecoversAfterDriveRepositoryFailure() = runTest(mainDispatcherRule.dispatcher) {
        var attempts = 0
        val file = DriveFileUi(id = "file-1", name = "Notes.txt", detail = "Text file")
        val repository = DriveRepository {
            attempts += 1
            if (attempts == 1) flow { throw IOException("test-only failure") } else flowOf(listOf(file))
        }
        val viewModel = DriveViewModel(repository)
        advanceUntilIdle()
        assertEquals(true, viewModel.state.value.hasError)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(listOf(file), viewModel.state.value.files)
        assertEquals(false, viewModel.state.value.hasError)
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
