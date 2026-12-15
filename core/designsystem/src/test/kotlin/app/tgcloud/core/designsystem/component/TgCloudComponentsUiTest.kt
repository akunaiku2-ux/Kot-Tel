package app.tgcloud.core.designsystem.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import app.tgcloud.core.designsystem.theme.TgCloudTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class TgCloudComponentsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun determinateProgressExposesLabelAndPercentage() {
        composeRule.setContent {
            TgCloudTheme {
                TgCloudProgressIndicator(label = "Uploading", progress = 0.42f)
            }
        }

        composeRule.onNodeWithContentDescription("Uploading, 42%").assertIsDisplayed()
    }

    @Test
    fun indeterminateProgressExposesUsefulLabel() {
        composeRule.setContent {
            TgCloudTheme {
                TgCloudProgressIndicator(label = "Connecting", progress = null)
            }
        }

        composeRule.onNodeWithContentDescription("Connecting").assertIsDisplayed()
    }

    @Test
    fun emptyStateExposesHeadingAndDescription() {
        composeRule.setContent {
            TgCloudTheme {
                TgCloudEmptyState(
                    title = "No files yet",
                    description = "Choose a folder to start.",
                )
            }
        }

        composeRule.onNodeWithText("No files yet").assertIsDisplayed()
        composeRule.onNodeWithText("Choose a folder to start.").assertIsDisplayed()
    }

    @Test
    fun statusBannerExposesItsMessage() {
        composeRule.setContent {
            TgCloudTheme {
                TgCloudStatusBanner(
                    title = "Backup paused",
                    message = "Connect to Wi-Fi to continue.",
                    tone = TgCloudMessageTone.Caution,
                )
            }
        }

        composeRule.onNodeWithText("Backup paused").assertIsDisplayed()
        composeRule.onNodeWithText("Connect to Wi-Fi to continue.").assertIsDisplayed()
    }
}
