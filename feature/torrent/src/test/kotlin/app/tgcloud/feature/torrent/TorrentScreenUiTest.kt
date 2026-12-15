package app.tgcloud.feature.torrent

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.tgcloud.core.designsystem.theme.TgCloudTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class TorrentScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localPreviewStatesNoLinkWasParsedAndDisablesAdding() {
        var returned = false
        composeRule.setContent {
            TgCloudTheme {
                TorrentScreen(
                    state = TorrentUiState.Empty(TorrentSnapshot(tasks = emptyList(), isLocalPreview = true)),
                    onBack = { returned = true },
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("Local preview only").assertIsDisplayed()
        composeRule.onNodeWithText("No link tasks").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("No link was parsed and no download was started.", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Add a link").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Back to settings").performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue(returned) }
    }

    @Test
    fun loadingStateHasAnAccessibleLabel() {
        composeRule.setContent {
            TgCloudTheme {
                TorrentScreen(state = TorrentUiState.Loading, onBack = {}, onRetry = {})
            }
        }

        composeRule.onNodeWithContentDescription("Loading local link task summary").assertIsDisplayed()
    }

    @Test
    fun errorStateCanBeRetried() {
        var retries = 0
        composeRule.setContent {
            TgCloudTheme {
                TorrentScreen(state = TorrentUiState.Error, onBack = {}, onRetry = { retries += 1 })
            }
        }

        composeRule.onNodeWithText("Link task summary unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun taskSummaryShowsStatusAndProgress() {
        val task = TorrentTaskSummary(
            id = "sample-task",
            name = "sample.torrent",
            statusDescription = "Queued",
            progressDescription = "No data transferred",
        )
        composeRule.setContent {
            TgCloudTheme {
                TorrentScreen(
                    state = TorrentUiState.Content(TorrentSnapshot(tasks = listOf(task), isLocalPreview = false)),
                    onBack = {},
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("sample.torrent").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Queued").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("No data transferred").performScrollTo().assertIsDisplayed()
    }
}
