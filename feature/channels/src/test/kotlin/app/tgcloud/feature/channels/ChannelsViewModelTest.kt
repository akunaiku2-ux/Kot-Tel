package app.tgcloud.feature.channels

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChannelsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun emptyLocalOverviewStillReportsPoolHealthAndProfile() = runTest(mainDispatcherRule.dispatcher) {
        val overview = localOverview()
        val viewModel = ChannelsViewModel(ChannelsRepository { overview })
        advanceUntilIdle()

        assertEquals(ChannelsUiState.Empty(overview), viewModel.state.value)
    }

    @Test
    fun retryRecoversAfterChannelRepositoryFailure() = runTest(mainDispatcherRule.dispatcher) {
        var attempts = 0
        val repository = ChannelsRepository {
            attempts += 1
            if (attempts == 1) throw IOException("test-only failure") else localOverview()
        }
        val viewModel = ChannelsViewModel(repository)
        advanceUntilIdle()
        assertEquals(ChannelsUiState.Error, viewModel.state.value)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(ChannelsUiState.Empty(localOverview()), viewModel.state.value)
        assertTrue(attempts == 2)
    }

    private fun localOverview() = ChannelsOverview(
        channels = emptyList(),
        botPool = BotPoolSummary(
            health = BotPoolHealth.NOT_CONFIGURED,
            readyBotCount = 0,
            totalBotCount = 0,
            speedProfile = TransferSpeedProfile.CONSERVATIVE,
        ),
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
