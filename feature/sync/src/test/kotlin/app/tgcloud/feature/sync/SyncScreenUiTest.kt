package app.tgcloud.feature.sync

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
internal class SyncScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localPreviewStatesNoIndexWasReadAndDisablesSync() {
        var returned = false
        composeRule.setContent {
            TgCloudTheme {
                SyncScreen(
                    state = SyncUiState.Empty(
                        SyncSnapshot(
                            lastRunDescription = null,
                            pendingChangeCount = null,
                            conflictCount = null,
                            isLocalPreview = true,
                        ),
                    ),
                    onBack = { returned = true },
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("Local preview only").assertIsDisplayed()
        composeRule.onNodeWithText("No synchronization history").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("No local or remote index data was read or changed.", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sync now").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Back to settings").performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue(returned) }
    }

    @Test
    fun loadingStateHasAnAccessibleLabel() {
        composeRule.setContent {
            TgCloudTheme {
                SyncScreen(state = SyncUiState.Loading, onBack = {}, onRetry = {})
            }
        }

        composeRule.onNodeWithContentDescription("Loading local sync summary").assertIsDisplayed()
    }

    @Test
    fun errorStateCanBeRetried() {
        var retries = 0
        composeRule.setContent {
            TgCloudTheme {
                SyncScreen(state = SyncUiState.Error, onBack = {}, onRetry = { retries += 1 })
            }
        }

        composeRule.onNodeWithText("Sync summary unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun availableSummaryShowsLocalizedMetrics() {
        val snapshot = SyncSnapshot(
            lastRunDescription = "Today at 09:00",
            pendingChangeCount = 3,
            conflictCount = 1,
            isLocalPreview = false,
        )
        composeRule.setContent {
            TgCloudTheme {
                SyncScreen(state = SyncUiState.Content(snapshot), onBack = {}, onRetry = {})
            }
        }

        composeRule.onNodeWithText("Last sync: Today at 09:00").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Pending changes: 3").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Conflicts: 1").performScrollTo().assertIsDisplayed()
    }
}
