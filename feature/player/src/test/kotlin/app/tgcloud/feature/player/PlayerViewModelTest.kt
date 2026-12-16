package app.tgcloud.feature.player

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
internal class PlayerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun localPreviewLoadsMetadataWithoutStartingPlayback() = runTest(mainDispatcherRule.dispatcher) {
        val sample = previewSource()
        val viewModel = PlayerViewModel(PlayerRepository { sample })
        viewModel.load(sample.id)
        advanceUntilIdle()

        assertEquals(PlayerUiState.Content(sample, PlayerStatus.UNAVAILABLE), viewModel.state.value)
    }

    @Test
    fun missingSourceAndRetryAfterErrorAreRepresented() = runTest(mainDispatcherRule.dispatcher) {
        val missingViewModel = PlayerViewModel(PlayerRepository { null })
        missingViewModel.load("missing")
        advanceUntilIdle()
        assertEquals(PlayerUiState.Missing, missingViewModel.state.value)

        var attempts = 0
        val repository = PlayerRepository {
            attempts += 1
            if (attempts == 1) throw IOException("test-only failure") else previewSource()
        }
        val viewModel = PlayerViewModel(repository)
        viewModel.load("sample-audio")
        advanceUntilIdle()
        assertEquals(PlayerUiState.Error, viewModel.state.value)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(PlayerUiState.Content(previewSource()), viewModel.state.value)
        assertEquals(2, attempts)
    }

    private fun previewSource() = PlaybackSource(
        id = "sample-audio",
        title = "Sample audio preview",
        creator = "Local demo",
        collection = "Not a real audio source",
        durationDescription = "Duration unavailable",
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
