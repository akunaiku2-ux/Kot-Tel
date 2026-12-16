package app.tgcloud.feature.onboarding

import org.junit.Assert.assertEquals
import org.junit.Test

internal class OnboardingViewModelTest {
    @Test
    fun credentialDraftsAreHeldInViewModelAndClearedOnContinue() {
        val viewModel = OnboardingViewModel()

        viewModel.updateApiId("123456")
        viewModel.updateApiHash("local-draft")

        assertEquals(OnboardingUiState(apiIdDraft = "123456", apiHashDraft = "local-draft"), viewModel.state.value)

        viewModel.clearCredentialDrafts()

        assertEquals(OnboardingUiState(), viewModel.state.value)
    }
}
