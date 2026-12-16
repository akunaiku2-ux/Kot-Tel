package app.tgcloud.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
public class SettingsViewModel @Inject constructor(private val repository: AppSettingsRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsUiState())
    private var observeJob: Job? = null

    public val state: StateFlow<SettingsUiState> = mutableState.asStateFlow()

    init {
        observeSettings()
    }

    public fun selectThemeMode(mode: ThemeMode) {
        updateSettings { repository.setThemeMode(mode) }
    }

    public fun setDynamicColor(enabled: Boolean) {
        updateSettings { repository.setDynamicColor(enabled) }
    }

    public fun completeOnboarding() {
        updateSettings { repository.markOnboardingComplete() }
    }

    public fun retry() {
        observeSettings()
    }

    private fun observeSettings() {
        observeJob?.cancel()
        mutableState.update { it.copy(isLoading = true, hasError = false) }
        observeJob = viewModelScope.launch {
            try {
                repository.settings.collect { settings ->
                    mutableState.value = SettingsUiState(isLoading = false, settings = settings)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.update { it.copy(isLoading = false, hasError = true) }
            }
        }
    }

    private fun updateSettings(update: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                update()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.update { it.copy(hasError = true) }
            }
        }
    }
}
