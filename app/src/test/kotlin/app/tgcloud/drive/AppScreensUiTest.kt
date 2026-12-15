package app.tgcloud.drive

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.tgcloud.core.designsystem.theme.TgCloudTheme
import app.tgcloud.drive.data.drive.DriveFileUi
import app.tgcloud.drive.data.settings.AppSettings
import app.tgcloud.drive.data.settings.ThemeMode
import app.tgcloud.drive.features.accounts.AccountsScreen
import app.tgcloud.drive.features.accounts.AccountsUiState
import app.tgcloud.drive.features.drive.DriveScreen
import app.tgcloud.drive.features.drive.DriveUiState
import app.tgcloud.drive.features.onboarding.OnboardingScreen
import app.tgcloud.drive.features.onboarding.OnboardingUiState
import app.tgcloud.drive.features.settings.SettingsScreen
import app.tgcloud.drive.integration.telegram.TelegramAuthState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class AppScreensUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingExplainsCredentialBoundaryAndContinuesToDemo() {
        var continued = false
        composeRule.setContent {
            TgCloudTheme {
                OnboardingScreen(
                    state = OnboardingUiState(),
                    onApiIdChange = {},
                    onApiHashChange = {},
                    onContinue = { continued = true },
                )
            }
        }

        composeRule.onNodeWithText("Prototype security notice").assertIsDisplayed()
        composeRule.onNodeWithText("API ID").assertIsDisplayed()
        composeRule.onNodeWithText("Continue to app demo").performScrollTo().assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertTrue(continued) }
    }

    @Test
    fun driveEmptyStateProvidesAnAccountsAction() {
        var openedAccounts = false
        composeRule.setContent {
            TgCloudTheme {
                DriveScreen(
                    state = DriveUiState(isLoading = false),
                    onQueryChange = {},
                    onOpenAccounts = { openedAccounts = true },
                    onOpenFile = {},
                    onOpenExampleFile = {},
                )
            }
        }

        composeRule.onNodeWithText("No files yet").assertIsDisplayed()
        composeRule.onNodeWithText("Open accounts").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertTrue(openedAccounts) }
    }

    @Test
    fun emptyDriveCanOpenTheClearlyLabeledLocalFilePreview() {
        var openedExample = false
        composeRule.setContent {
            TgCloudTheme {
                DriveScreen(
                    state = DriveUiState(isLoading = false),
                    onQueryChange = {},
                    onOpenAccounts = {},
                    onOpenFile = {},
                    onOpenExampleFile = { openedExample = true },
                )
            }
        }

        composeRule.onNodeWithText("Open sample file details").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertTrue(openedExample) }
    }

    @Test
    fun selectingADriveFileEmitsItsStableId() {
        var openedFileId = ""
        composeRule.setContent {
            TgCloudTheme {
                DriveScreen(
                    state = DriveUiState(
                        isLoading = false,
                        files = listOf(DriveFileUi(id = "file-123", name = "Notes.txt", detail = "Text file")),
                    ),
                    onQueryChange = {},
                    onOpenAccounts = {},
                    onOpenFile = { openedFileId = it },
                    onOpenExampleFile = {},
                )
            }
        }

        composeRule.onNodeWithText("Notes.txt").performClick()
        composeRule.runOnIdle { assertEquals("file-123", openedFileId) }
    }

    @Test
    fun accountsScreenClearlyLabelsTheLocalAuthFake() {
        composeRule.setContent {
            TgCloudTheme {
                AccountsScreen(
                    state = AccountsUiState(isLoading = false, authState = TelegramAuthState.LoggedOut),
                    onPhoneChange = {},
                    onCodeChange = {},
                    onPasswordChange = {},
                    onSubmit = {},
                    onReset = {},
                )
            }
        }

        composeRule.onNodeWithText("Local demo only").assertIsDisplayed()
        composeRule.onNodeWithText("Phone number").assertIsDisplayed()
        composeRule.onNodeWithText("No Telegram request is sent and no account is saved.", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun settingsExposeThemeControlsAndThirdPartyStorageNotice() {
        composeRule.setContent {
            TgCloudTheme {
                SettingsScreen(
                    settings = AppSettings(themeMode = ThemeMode.SYSTEM, dynamicColor = true),
                    onThemeModeChange = {},
                    onDynamicColorChange = {},
                )
            }
        }

        composeRule.onNodeWithText("Follow device setting").assertIsDisplayed()
        composeRule.onNodeWithText("Use dynamic color").assertIsDisplayed()
        composeRule.onNodeWithText("Third-party storage notice").assertIsDisplayed()
    }
}
