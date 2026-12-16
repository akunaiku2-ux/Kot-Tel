package app.tgcloud.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.tgcloud.core.designsystem.theme.TgCloudTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class OnboardingScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun screenExplainsCredentialBoundaryAndLabelsCredentialFields() {
        composeRule.setContent {
            TgCloudTheme {
                OnboardingScreen(
                    state = OnboardingUiState(),
                    onApiIdChange = {},
                    onApiHashChange = {},
                    onContinue = {},
                )
            }
        }

        composeRule.onNodeWithText("Prototype security notice").assertIsDisplayed()
        composeRule.onNodeWithText("API ID").assertIsDisplayed()
        composeRule.onNodeWithText("API hash").assertIsDisplayed()
        composeRule.onNodeWithText("API ID and hash drafts stay only in memory", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun continueActionIsAccessibleAndInvokesCallback() {
        var continued = false
        composeRule.setContent {
            TgCloudTheme {
                OnboardingScreen(
                    state = OnboardingUiState(),
                    onApiIdChange = {},
                    onApiHashChange = {},
                    onContinue = { continued = true },
                )
            }
        }

        composeRule.onNodeWithText("Continue to app demo").performScrollTo().assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertTrue(continued) }
    }
}
