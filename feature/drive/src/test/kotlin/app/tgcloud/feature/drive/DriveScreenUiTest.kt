package app.tgcloud.feature.drive

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
internal class DriveScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyDriveOffersAccountsAndClearlyLocalPreviews() {
        var openedAccounts = false
        var openedDetails = false
        var openedPlayer = false
        composeRule.setContent {
            TgCloudTheme {
                DriveScreen(
                    state = DriveUiState(isLoading = false),
                    onQueryChange = {},
                    onOpenAccounts = { openedAccounts = true },
                    onOpenFile = {},
                    onOpenExampleFile = { openedDetails = true },
                    onOpenSamplePlayer = { openedPlayer = true },
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("No files yet").assertIsDisplayed()
        composeRule.onNodeWithText("Open accounts").performClick()
        composeRule.onNodeWithText("Open sample file details").performClick()
        composeRule.onNodeWithText("Open sample player").performClick()
        composeRule.runOnIdle {
            assertTrue(openedAccounts)
            assertTrue(openedDetails)
            assertTrue(openedPlayer)
        }
    }

    @Test
    fun fileSelectionEmitsStableId() {
        var selectedId = ""
        composeRule.setContent {
            TgCloudTheme {
                DriveScreen(
                    state = DriveUiState(
                        isLoading = false,
                        files = listOf(DriveFileUi(id = "file-123", name = "Notes.txt", detail = "Text file")),
                    ),
                    onQueryChange = {},
                    onOpenAccounts = {},
                    onOpenFile = { selectedId = it },
                    onOpenExampleFile = {},
                    onOpenSamplePlayer = {},
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("Notes.txt").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals("file-123", selectedId) }
    }

    @Test
    fun errorStateCanBeRetried() {
        var retries = 0
        composeRule.setContent {
            TgCloudTheme {
                DriveScreen(
                    state = DriveUiState(isLoading = false, hasError = true),
                    onQueryChange = {},
                    onOpenAccounts = {},
                    onOpenFile = {},
                    onOpenExampleFile = {},
                    onOpenSamplePlayer = {},
                    onRetry = { retries += 1 },
                )
            }
        }

        composeRule.onNodeWithText("Drive is unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }
}
