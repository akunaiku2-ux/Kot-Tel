package app.tgcloud.feature.filedetail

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
internal class FileDetailScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val noOpActions = FileDetailActions(
        onBack = {},
        onRetry = {},
        onDownload = {},
        onShare = {},
        onPlay = {},
        onDelete = {},
    )

    @Test
    fun loadingStateExposesAnAccessibleProgressLabel() {
        composeRule.setContent {
            TgCloudTheme {
                FileDetailScreen(state = FileDetailUiState.Loading, actions = noOpActions)
            }
        }

        composeRule.onNodeWithContentDescription("Loading file details").assertIsDisplayed()
    }

    @Test
    fun missingFileStateExplainsHowToReturnToDrive() {
        var returnedToDrive = false
        composeRule.setContent {
            TgCloudTheme {
                FileDetailScreen(
                    state = FileDetailUiState.Missing,
                    actions = noOpActions.copy(onBack = { returnedToDrive = true }),
                )
            }
        }

        composeRule.onNodeWithText("File unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Return to Drive to browse another file.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Back to Drive").performClick()
        composeRule.runOnIdle { assertTrue(returnedToDrive) }
    }

    @Test
    fun errorStateProvidesAWorkingRetryAction() {
        var retryCount = 0
        composeRule.setContent {
            TgCloudTheme {
                FileDetailScreen(
                    state = FileDetailUiState.Error,
                    actions = noOpActions.copy(onRetry = { retryCount += 1 }),
                )
            }
        }

        composeRule.onNodeWithText("Details could not be loaded").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retryCount) }
    }

    @Test
    fun localPreviewShowsMetadataAndKeepsUnavailableActionsDisabled() {
        val sample = FileDetail(
            name = "Sample document.pdf",
            contentType = "PDF document",
            sizeDescription = "2.4 MB",
            modifiedDescription = "Not synced",
            locationDescription = "Local preview",
            versionDescription = "1",
            isPlayable = true,
            actionsAvailable = false,
            isLocalPreview = true,
        )
        composeRule.setContent {
            TgCloudTheme {
                FileDetailScreen(state = FileDetailUiState.Content(sample), actions = noOpActions)
            }
        }

        composeRule.onNodeWithText("Sample document.pdf").assertIsDisplayed()
        composeRule.onNodeWithText("PDF document").assertIsDisplayed()
        composeRule.onNodeWithText("2.4 MB").assertIsDisplayed()
        composeRule.onNodeWithText("Local preview only").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Version").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Download").assertIsNotEnabled()
        composeRule.onNodeWithText("Share").assertIsNotEnabled()
        composeRule.onNodeWithText("Play").assertIsNotEnabled()
        composeRule.onNodeWithText("Delete").assertIsNotEnabled()
    }
}
