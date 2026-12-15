package app.tgcloud.feature.cache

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
internal class CacheScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localEmptySnapshotExplainsNoDataWasChangedAndDisablesClear() {
        var returned = false
        composeRule.setContent {
            TgCloudTheme {
                CacheScreen(
                    state = CacheUiState.Empty(
                        CacheSnapshot(categories = emptyList(), isLocalPreview = true, canClear = false),
                    ),
                    onBack = { returned = true },
                    onRetry = {},
                    onClearCache = {},
                )
            }
        }

        composeRule.onNodeWithText("Local preview only").assertIsDisplayed()
        composeRule.onNodeWithText(
            "No files were inspected, cleared, or changed.",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Cache data is not connected").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Clear cache").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Back to settings").performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue(returned) }
    }

    @Test
    fun loadingStateHasAnAccessibleLabel() {
        composeRule.setContent {
            TgCloudTheme {
                CacheScreen(state = CacheUiState.Loading, onBack = {}, onRetry = {}, onClearCache = {})
            }
        }

        composeRule.onNodeWithContentDescription("Loading local cache summary").assertIsDisplayed()
    }

    @Test
    fun errorStateCanBeRetried() {
        var retries = 0
        composeRule.setContent {
            TgCloudTheme {
                CacheScreen(state = CacheUiState.Error, onBack = {}, onRetry = { retries += 1 }, onClearCache = {})
            }
        }

        composeRule.onNodeWithText("Cache summary unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }
}
