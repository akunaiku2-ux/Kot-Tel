package app.tgcloud.feature.accounts

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.tgcloud.core.designsystem.theme.TgCloudTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class AccountsScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localDemoExplainsBoundaryAndRequiresInputBeforeContinuing() {
        var submitCount = 0
        val state = mutableStateOf(AccountsUiState(isLoading = false))
        composeRule.setContent {
            TgCloudTheme {
                AccountsScreen(
                    state = state.value,
                    onPhoneChange = { value -> state.value = state.value.copy(phoneNumber = value) },
                    onCodeChange = {},
                    onPasswordChange = {},
                    onSubmit = { submitCount += 1 },
                    onReset = {},
                )
            }
        }

        composeRule.onNodeWithText("Local demo only").assertIsDisplayed()
        composeRule.onNodeWithText("No Telegram request is sent and no account is saved.", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Continue demo").assertIsNotEnabled()
        composeRule.onNodeWithText("Phone number").performTextInput("+10000000000")
        composeRule.onNodeWithText("Continue demo").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertTrue(submitCount == 1) }
    }
}
