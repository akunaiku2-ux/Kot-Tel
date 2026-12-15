package app.tgcloud.feature.player

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.tgcloud.core.designsystem.theme.TgCloudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class PlayerScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localPreviewExplainsPlaybackIsUnavailableAndLeavesControlsDisabled() {
        val source = PlaybackSource(
            id = "sample-audio",
            title = "Sample audio preview",
            creator = "Local demo",
            collection = "Not a real audio source",
            durationDescription = "Duration unavailable",
            isLocalPreview = true,
        )
        composeRule.setContent {
            TgCloudTheme {
                PlayerScreen(state = PlayerUiState.Content(source), onBack = {}, onRetry = {})
            }
        }

        composeRule.onNodeWithText("Sample audio preview").assertIsDisplayed()
        composeRule.onNodeWithText("Local preview only").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Playback unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Play").assertIsNotEnabled()
        composeRule.onNodeWithText("Previous").assertIsNotEnabled()
        composeRule.onNodeWithText("Next").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Playback position, unavailable in preview").assertIsDisplayed()
    }

    @Test
    fun missingSourceReturnsToDrive() {
        var returned = false
        composeRule.setContent {
            TgCloudTheme {
                PlayerScreen(state = PlayerUiState.Missing, onBack = { returned = true }, onRetry = {})
            }
        }

        composeRule.onNodeWithText("Playback source unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Back to Drive").performClick()
        composeRule.runOnIdle { assertEquals(true, returned) }
    }

    @Test
    fun errorStateCanBeRetried() {
        var retries = 0
        composeRule.setContent {
            TgCloudTheme {
                PlayerScreen(state = PlayerUiState.Error, onBack = {}, onRetry = { retries += 1 })
            }
        }

        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }
}
