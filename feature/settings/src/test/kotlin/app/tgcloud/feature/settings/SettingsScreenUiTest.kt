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
    fun themeAndCacheControlsExposeActionsAndPrivacyNotice() {
        var selectedTheme: ThemeMode? = null
        var openedCache = false
        composeRule.setContent {
            TgCloudTheme {
                SettingsScreen(
                    settings = AppSettings(themeMode = ThemeMode.SYSTEM, dynamicColor = true),
                    onThemeModeChange = { selectedTheme = it },
                    onDynamicColorChange = {},
                    onOpenCache = { openedCache = true },
                )
            }
        }

        composeRule.onNodeWithText("Follow device setting").assertIsDisplayed()
        composeRule.onNodeWithText("Use dynamic color").assertIsDisplayed()
        composeRule.onNodeWithText("Third-party storage notice").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Dark").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(ThemeMode.DARK, selectedTheme) }
        composeRule.onNodeWithText("Open cache preview").performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue(openedCache) }
    }
}
