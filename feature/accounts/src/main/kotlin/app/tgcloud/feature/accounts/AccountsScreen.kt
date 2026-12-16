@file:Suppress("FunctionNaming")

package app.tgcloud.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.tgcloud.core.designsystem.component.TgCloudMessageTone
import app.tgcloud.core.designsystem.component.TgCloudProgressIndicator
import app.tgcloud.core.designsystem.component.TgCloudSectionHeader
import app.tgcloud.core.designsystem.component.TgCloudStatusBanner
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.feature.accounts.R

@Composable
public fun AccountsScreen(
    state: AccountsUiState,
    onPhoneChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onReset: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.large),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
        ) {
            TgCloudSectionHeader(title = stringResource(R.string.accounts_title))
            Text(
                text = stringResource(R.string.accounts_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
            TgCloudStatusBanner(
                title = stringResource(R.string.accounts_demo_notice_title),
                message = stringResource(R.string.accounts_demo_notice),
                tone = TgCloudMessageTone.Caution,
            )
            if (state.hasError) {
                TgCloudStatusBanner(
                    title = stringResource(R.string.accounts_error_title),
                    message = stringResource(R.string.accounts_error_message),
                    tone = TgCloudMessageTone.Critical,
                )
            }
            if (state.isLoading) {
                TgCloudProgressIndicator(
                    label = stringResource(R.string.accounts_loading),
                    progress = null,
                )
            } else {
                AuthStatus(state.authState)
                when (state.authState) {
                    AccountAuthState.Ready -> DemoReadyContent(onReset)
                    AccountAuthState.Closed -> ResetAction(onReset)
                    is AccountAuthState.Failed -> ResetAction(onReset)
                    else -> AuthForm(state, onPhoneChange, onCodeChange, onPasswordChange, onSubmit)
                }
            }
        }
    }
}

@Composable
private fun AuthStatus(authState: AccountAuthState) {
    val (titleId, messageId, tone) = when (authState) {
        AccountAuthState.LoggedOut -> Triple(
            R.string.accounts_auth_logged_out_title,
            R.string.accounts_auth_logged_out_message,
            TgCloudMessageTone.Informational,
        )

        AccountAuthState.WaitingForPhoneNumber -> Triple(
            R.string.accounts_auth_waiting_phone_title,
            R.string.accounts_auth_logged_out_message,
            TgCloudMessageTone.Informational,
        )

        AccountAuthState.WaitingForCode -> Triple(
            R.string.accounts_auth_waiting_code_title,
            R.string.accounts_auth_step_message,
            TgCloudMessageTone.Caution,
        )

        AccountAuthState.WaitingForPassword -> Triple(
            R.string.accounts_auth_waiting_password_title,
            R.string.accounts_auth_step_message,
            TgCloudMessageTone.Caution,
        )

        AccountAuthState.Ready -> Triple(
            R.string.accounts_auth_ready_title,
            R.string.accounts_ready_message,
            TgCloudMessageTone.Positive,
        )

        is AccountAuthState.Failed -> Triple(
            R.string.accounts_auth_failed_title,
            R.string.accounts_auth_failed_message,
            TgCloudMessageTone.Critical,
        )

        AccountAuthState.Closed -> Triple(
            R.string.accounts_auth_closed_title,
            R.string.accounts_auth_closed_message,
            TgCloudMessageTone.Caution,
        )
    }
    TgCloudStatusBanner(
        title = stringResource(titleId),
        message = stringResource(messageId),
        tone = tone,
    )
}

@Composable
private fun AuthForm(
    state: AccountsUiState,
    onPhoneChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val authState = state.authState
    Column(verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.small)) {
        when (authState) {
            AccountAuthState.LoggedOut,
            AccountAuthState.WaitingForPhoneNumber,
            -> PhoneNumberField(state.phoneNumber, onPhoneChange)

            AccountAuthState.WaitingForCode -> VerificationCodeField(state.code, onCodeChange)

            AccountAuthState.WaitingForPassword -> PasswordField(state.password, onPasswordChange)

            AccountAuthState.Ready,
            is AccountAuthState.Failed,
            AccountAuthState.Closed,
            -> Unit
        }
        Button(
            onClick = onSubmit,
            enabled = authState.canSubmit(state),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(authState.actionLabel()))
        }
    }
}

@Composable
private fun PhoneNumberField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.accounts_phone_number)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun VerificationCodeField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.accounts_verification_code)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PasswordField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.accounts_password)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DemoReadyContent(onReset: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.small)) {
        Text(
            text = stringResource(R.string.accounts_ready_disclaimer),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        ResetAction(onReset)
    }
}

@Composable
private fun ResetAction(onReset: () -> Unit) {
    TextButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
        Text(text = stringResource(R.string.accounts_reset_demo))
    }
}

private fun AccountAuthState.canSubmit(state: AccountsUiState): Boolean = when (this) {
    AccountAuthState.LoggedOut,
    AccountAuthState.WaitingForPhoneNumber,
    -> state.phoneNumber.isNotBlank()

    AccountAuthState.WaitingForCode -> state.code.isNotBlank()

    AccountAuthState.WaitingForPassword -> state.password.isNotBlank()

    AccountAuthState.Ready,
    is AccountAuthState.Failed,
    AccountAuthState.Closed,
    -> false
}

private fun AccountAuthState.actionLabel(): Int = when (this) {
    AccountAuthState.LoggedOut,
    AccountAuthState.WaitingForPhoneNumber,
    -> R.string.accounts_action_continue

    AccountAuthState.WaitingForCode -> R.string.accounts_action_send_code

    AccountAuthState.WaitingForPassword -> R.string.accounts_action_verify

    AccountAuthState.Ready,
    is AccountAuthState.Failed,
    AccountAuthState.Closed,
    -> R.string.accounts_action_continue
}
