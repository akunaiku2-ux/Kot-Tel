package app.tgcloud.feature.backup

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
internal class BackupScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localPreviewExplainsNoDataWasReadOrWrittenAndDisablesBackup() {
        var returned = false
        composeRule.setContent {
            TgCloudTheme {
                BackupScreen(
                    state = BackupUiState.Empty(BackupSnapshot(lastBackupDescription = null, isLocalPreview = true)),
                    onBack = { returned = true },
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("Local preview only").assertIsDisplayed()
        composeRule.onNodeWithText("No backup history").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("No files were read or written.", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Create backup").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Back to settings").performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue(returned) }
    }

    @Test
    fun loadingStateHasAnAccessibleLabel() {
        composeRule.setContent {
            TgCloudTheme {
                BackupScreen(state = BackupUiState.Loading, onBack = {}, onRetry = {})
            }
        }

        composeRule.onNodeWithContentDescription("Loading local backup summary").assertIsDisplayed()
    }

    @Test
    fun errorStateCanBeRetried() {
        var retries = 0
        composeRule.setContent {
            TgCloudTheme {
                BackupScreen(state = BackupUiState.Error, onBack = {}, onRetry = { retries += 1 })
            }
        }

        composeRule.onNodeWithText("Backup summary unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun availableSummaryShowsLastBackupDescription() {
        composeRule.setContent {
            TgCloudTheme {
                BackupScreen(
                    state = BackupUiState.Content(
                        BackupSnapshot(lastBackupDescription = "Yesterday at 10:00", isLocalPreview = false),
                    ),
                    onBack = {},
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("Last backup").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Yesterday at 10:00").performScrollTo().assertIsDisplayed()
    }
}
