@file:Suppress("FunctionNaming")

package app.tgcloud.drive.features.onboarding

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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.tgcloud.core.designsystem.component.TgCloudMessageTone
import app.tgcloud.core.designsystem.component.TgCloudSectionHeader
import app.tgcloud.core.designsystem.component.TgCloudStatusBanner
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.drive.R

@Composable
internal fun OnboardingScreen(
    state: OnboardingUiState,
    onApiIdChange: (String) -> Unit,
    onApiHashChange: (String) -> Unit,
    onContinue: () -> Unit,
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
            TgCloudSectionHeader(title = stringResource(R.string.onboarding_title))
            Text(
                text = stringResource(R.string.onboarding_description),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TgCloudStatusBanner(
                title = stringResource(R.string.onboarding_security_title),
                message = stringResource(R.string.onboarding_security_message),
                tone = TgCloudMessageTone.Caution,
            )
            CredentialFields(state, onApiIdChange, onApiHashChange)
            PermissionExplanation()
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.onboarding_continue))
            }
        }
    }
}

@Composable
private fun CredentialFields(
    state: OnboardingUiState,
    onApiIdChange: (String) -> Unit,
    onApiHashChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.small)) {
        TgCloudSectionHeader(title = stringResource(R.string.onboarding_credentials_title))
        OutlinedTextField(
            value = state.apiIdDraft,
            onValueChange = onApiIdChange,
            label = { Text(stringResource(R.string.onboarding_api_id)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.apiHashDraft,
            onValueChange = onApiHashChange,
            label = { Text(stringResource(R.string.onboarding_api_hash)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.onboarding_credentials_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        OpenTelegramAppsButton()
    }
}

@Composable
private fun OpenTelegramAppsButton() {
    val uriHandler = LocalUriHandler.current
    TextButton(
        onClick = { uriHandler.openUri(TELEGRAM_APPS_URL) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(R.string.onboarding_open_telegram))
    }
}

@Composable
private fun PermissionExplanation() {
    Column(verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall)) {
        TgCloudSectionHeader(title = stringResource(R.string.onboarding_permissions_title))
        Text(
            text = stringResource(R.string.onboarding_permissions_description),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private const val TELEGRAM_APPS_URL = "https://my.telegram.org/apps"
