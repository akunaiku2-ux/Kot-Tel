package app.tgcloud.feature.channels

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
internal class ChannelsScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localOverviewNamesUnconfiguredPoolAndKeepsChannelActionDisabled() {
        composeRule.setContent {
            TgCloudTheme {
                ChannelsScreen(state = ChannelsUiState.Empty(localOverview()), onRetry = {})
            }
        }

        composeRule.onNodeWithText("Local preview only").assertIsDisplayed()
        composeRule.onNodeWithText("Not configured").assertIsDisplayed()
        composeRule.onNodeWithText("Conservative").assertIsDisplayed()
        composeRule.onNodeWithText("No channels configured").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Add channel unavailable").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun errorStateProvidesRetry() {
        var retries = 0
        composeRule.setContent {
            TgCloudTheme {
                ChannelsScreen(state = ChannelsUiState.Error, onRetry = { retries += 1 })
            }
        }

        composeRule.onNodeWithText("Channel status unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun loadingStateHasAnAccessibleLabel() {
        composeRule.setContent {
            TgCloudTheme {
                ChannelsScreen(state = ChannelsUiState.Loading, onRetry = {})
            }
        }

        composeRule.onNodeWithContentDescription("Loading local channel status").assertIsDisplayed()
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
}
