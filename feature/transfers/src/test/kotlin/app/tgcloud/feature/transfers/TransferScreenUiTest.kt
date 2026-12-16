package app.tgcloud.feature.transfers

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
internal class TransferScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val noOpRetry: () -> Unit = {}

    @Test
    fun loadingStateExposesAnAccessibleProgressLabel() {
        composeRule.setContent {
            TgCloudTheme {
                TransferScreen(state = TransferUiState.Loading, onRetry = noOpRetry)
            }
        }

        composeRule.onNodeWithContentDescription("Loading transfers").assertIsDisplayed()
    }

    @Test
    fun emptyStateExplainsWhenTransfersWillAppear() {
        composeRule.setContent {
            TgCloudTheme {
                TransferScreen(state = TransferUiState.Empty, onRetry = noOpRetry)
            }
        }

        composeRule.onNodeWithText("Queue is empty").assertIsDisplayed()
        composeRule.onNodeWithText("Uploads and downloads will appear here", substring = true).assertIsDisplayed()
    }

    @Test
    fun errorStateProvidesAWorkingRetryAction() {
        var retries = 0
        composeRule.setContent {
            TgCloudTheme {
                TransferScreen(state = TransferUiState.Error, onRetry = { retries += 1 })
            }
        }

        composeRule.onNodeWithText("Transfers are unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun localPreviewShowsQueueProgressAndCoolingCountdownWithDisabledControls() {
        val item = queueItem(status = TransferStatus.COOLING_DOWN).copy(cooldownSecondsRemaining = 40)
        val queue = TransferQueueSnapshot(items = listOf(item), isLocalPreview = true)
        composeRule.setContent {
            TgCloudTheme {
                TransferScreen(state = TransferUiState.Content(queue), onRetry = noOpRetry)
            }
        }

        composeRule.onNodeWithText("Local preview only").assertIsDisplayed()
        composeRule.onNodeWithText("Family archive.zip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Download · Cooling down").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            "Transfer progress for Family archive.zip: 620 MB of 1 GB, 62%",
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Retry in 00:40").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Pause").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Move up").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Cancel").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun transferControlsRemainDisabledUntilServicesExist() {
        val item = queueItem(status = TransferStatus.RUNNING)
        val queue = TransferQueueSnapshot(items = listOf(item), isLocalPreview = false)
        composeRule.setContent {
            TgCloudTheme {
                TransferScreen(state = TransferUiState.Content(queue), onRetry = noOpRetry)
            }
        }

        composeRule.onNodeWithText("Pause").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Move up").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Cancel").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun resumeControlRemainsDisabledUntilServicesExist() {
        val item = queueItem(status = TransferStatus.PAUSED)
        val queue = TransferQueueSnapshot(items = listOf(item), isLocalPreview = false)
        composeRule.setContent {
            TgCloudTheme {
                TransferScreen(state = TransferUiState.Content(queue), onRetry = noOpRetry)
            }
        }

        composeRule.onNodeWithText("Resume").performScrollTo().assertIsNotEnabled()
    }

    private fun queueItem(status: TransferStatus) = TransferQueueItem(
        id = "transfer-sample",
        fileName = "Family archive.zip",
        direction = TransferDirection.DOWNLOAD,
        status = status,
        progressFraction = 0.62f,
        progressDescription = "620 MB of 1 GB",
    )
}
