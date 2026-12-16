@file:Suppress("FunctionNaming")

package app.tgcloud.feature.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.tgcloud.core.designsystem.component.TgCloudEmptyState
import app.tgcloud.core.designsystem.component.TgCloudMessageTone
import app.tgcloud.core.designsystem.component.TgCloudProgressIndicator
import app.tgcloud.core.designsystem.component.TgCloudSectionHeader
import app.tgcloud.core.designsystem.component.TgCloudStatusBanner
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.feature.backup.R

@Composable
public fun BackupScreen(state: BackupUiState, onBack: () -> Unit, onRetry: () -> Unit) {
    when (state) {
        BackupUiState.Loading -> LoadingContent()
        BackupUiState.Error -> ErrorContent(onRetry)
        is BackupUiState.Empty -> BackupContent(state.snapshot, onBack)
        is BackupUiState.Content -> BackupContent(state.snapshot, onBack)
    }
}

@Composable
private fun LoadingContent() {
    Box(modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large), contentAlignment = Alignment.Center) {
        TgCloudProgressIndicator(label = stringResource(R.string.backup_loading), progress = null)
    }
}

@Composable
private fun ErrorContent(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.Center,
    ) {
        TgCloudStatusBanner(
            title = stringResource(R.string.backup_error_title),
            message = stringResource(R.string.backup_error_message),
            tone = TgCloudMessageTone.Critical,
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().padding(top = TgCloudSpacing.medium),
        ) {
            Text(text = stringResource(R.string.backup_retry))
        }
    }
}

@Composable
private fun BackupContent(snapshot: BackupSnapshot, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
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
            TgCloudSectionHeader(title = stringResource(R.string.backup_title))
            if (snapshot.isLocalPreview) {
                TgCloudStatusBanner(
                    title = stringResource(R.string.backup_preview_title),
                    message = stringResource(R.string.backup_preview_message),
                    tone = TgCloudMessageTone.Caution,
                )
            }
            TgCloudSectionHeader(title = stringResource(R.string.backup_history_section))
            if (snapshot.lastBackupDescription == null) {
                TgCloudEmptyState(
                    title = stringResource(R.string.backup_empty_title),
                    description = stringResource(R.string.backup_empty_description),
                )
            } else {
                LastBackupCard(snapshot.lastBackupDescription)
            }
            Text(
                text = stringResource(R.string.backup_create_unavailable),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.backup_create))
            }
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.backup_back_to_settings))
            }
        }
    }
}

@Composable
private fun LastBackupCard(description: String) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TgCloudSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall),
        ) {
            Text(text = stringResource(R.string.backup_last_run), style = MaterialTheme.typography.titleMedium)
            Text(text = description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
