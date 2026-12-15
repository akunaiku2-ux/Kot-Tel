package app.tgcloud.drive.features.onboarding

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Immutable
internal data class OnboardingUiState(
    val apiIdDraft: String = "",
    val apiHashDraft: String = "",
)

@HiltViewModel
internal class OnboardingViewModel @Inject constructor() : ViewModel() {
    private val mutableState = MutableStateFlow(OnboardingUiState())

    val state: StateFlow<OnboardingUiState> = mutableState.asStateFlow()

    fun updateApiId(value: String) = mutableState.update { it.copy(apiIdDraft = value) }

    fun updateApiHash(value: String) = mutableState.update { it.copy(apiHashDraft = value) }

    fun clearCredentialDrafts() = mutableState.update { OnboardingUiState() }
}
