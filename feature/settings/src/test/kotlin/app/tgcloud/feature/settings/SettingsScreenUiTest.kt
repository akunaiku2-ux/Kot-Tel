package app.tgcloud.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
internal class SettingsScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun themeAndFeatureNavigationExposeActionsAndPrivacyNotice() {
        var selectedTheme: ThemeMode? = null
        var openedCache = false
        var openedBackup = false
        var openedTorrent = false
        var openedSync = false
        composeRule.setContent {
            TgCloudTheme {
                SettingsScreen(
                    settings = AppSettings(themeMode = ThemeMode.SYSTEM, dynamicColor = true),
                    onThemeModeChange = { selectedTheme = it },
                    onDynamicColorChange = {},
                    onOpenCache = { openedCache = true },
                    onOpenBackup = { openedBackup = true },
                    onOpenTorrent = { openedTorrent = true },
                    onOpenSync = { openedSync = true },
                )
            }
        }

        composeRule.onNodeWithText("Follow device setting").assertIsDisplayed()
        composeRule.onNodeWithText("Use dynamic color").assertIsDisplayed()
        composeRule.onNodeWithText("Dark").performScrollTo().performClick()
        composeRule.onNodeWithText("Open cache preview").performScrollTo().performClick()
        composeRule.onNodeWithText("Open backup preview").performScrollTo().performClick()
        composeRule.onNodeWithText("Open link downloads preview").performScrollTo().performClick()
        composeRule.onNodeWithText("Open sync preview").performScrollTo().performClick()
        composeRule.onNodeWithText("Third-party storage notice").performScrollTo().assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(ThemeMode.DARK, selectedTheme)
            assertTrue(openedCache)
            assertTrue(openedBackup)
            assertTrue(openedTorrent)
            assertTrue(openedSync)
        }
    }
}
