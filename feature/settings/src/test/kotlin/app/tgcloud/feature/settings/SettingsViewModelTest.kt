package app.tgcloud.feature.settings

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
internal class SettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun settingsLoadAndActionsReachRepository() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeSettingsRepository(flowOf(AppSettings()))
        val viewModel = SettingsViewModel(repository)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isLoading)

        viewModel.selectThemeMode(ThemeMode.DARK)
        viewModel.setDynamicColor(false)
        viewModel.completeOnboarding()
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, repository.themeMode)
        assertEquals(false, repository.dynamicColor)
        assertTrue(repository.onboardingCompleted)
    }

    @Test
    fun retryRecoversFromSettingsFlowFailure() = runTest(mainDispatcherRule.dispatcher) {
        var attempts = 0
        val repository = FakeSettingsRepository {
            attempts += 1
            if (attempts == 1) {
                flow { throw IOException("test-only failure") }
            } else {
                flowOf(AppSettings(themeMode = ThemeMode.LIGHT))
            }
        }
        val viewModel = SettingsViewModel(repository)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.hasError)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(ThemeMode.LIGHT, viewModel.state.value.settings.themeMode)
        assertFalse(viewModel.state.value.hasError)
        assertEquals(2, attempts)
    }

    private class FakeSettingsRepository(private val settingsFlow: () -> Flow<AppSettings>) : AppSettingsRepository {
        constructor(flow: Flow<AppSettings>) : this({ flow })

        override val settings: Flow<AppSettings>
            get() = settingsFlow()
        var themeMode: ThemeMode = ThemeMode.SYSTEM
        var dynamicColor: Boolean = true
        var onboardingCompleted: Boolean = false

        override suspend fun setThemeMode(mode: ThemeMode) {
            themeMode = mode
        }

        override suspend fun setDynamicColor(enabled: Boolean) {
            dynamicColor = enabled
        }

        override suspend fun markOnboardingComplete() {
            onboardingCompleted = true
        }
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
