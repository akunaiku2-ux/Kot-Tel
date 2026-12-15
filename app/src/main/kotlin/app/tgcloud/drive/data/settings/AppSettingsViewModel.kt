package app.tgcloud.drive.data.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Immutable
internal data class AppSettingsUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val settings: AppSettings = AppSettings(),
)

@HiltViewModel
internal class AppSettingsViewModel @Inject constructor(
    private val repository: AppSettingsRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AppSettingsUiState())

    val state: StateFlow<AppSettingsUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.settings
                .catch { mutableState.value = mutableState.value.copy(isLoading = false, hasError = true) }
                .collect { settings -> mutableState.value = AppSettingsUiState(isLoading = false, settings = settings) }
        }
    }

    fun selectThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { repository.markOnboardingComplete() }
    }
}
