package app.tgcloud.feature.onboarding

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
public class OnboardingViewModel @Inject constructor() : ViewModel() {
    private val mutableState = MutableStateFlow(OnboardingUiState())

    public val state: StateFlow<OnboardingUiState> = mutableState.asStateFlow()

    public fun updateApiId(value: String) = mutableState.update { it.copy(apiIdDraft = value) }

    public fun updateApiHash(value: String) = mutableState.update { it.copy(apiHashDraft = value) }

    public fun clearCredentialDrafts() = mutableState.update { OnboardingUiState() }
}
