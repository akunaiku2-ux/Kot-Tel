@file:Suppress("FunctionNaming")

package app.tgcloud.feature.sync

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
import app.tgcloud.feature.sync.R

@Composable
public fun SyncScreen(state: SyncUiState, onBack: () -> Unit, onRetry: () -> Unit) {
    when (state) {
        SyncUiState.Loading -> LoadingContent()
        SyncUiState.Error -> ErrorContent(onRetry)
        is SyncUiState.Empty -> SyncContent(state.snapshot, onBack)
        is SyncUiState.Content -> SyncContent(state.snapshot, onBack)
    }
}

@Composable
private fun LoadingContent() {
    Box(modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large), contentAlignment = Alignment.Center) {
        TgCloudProgressIndicator(label = stringResource(R.string.sync_loading), progress = null)
    }
}

@Composable
private fun ErrorContent(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.Center,
    ) {
        TgCloudStatusBanner(
            title = stringResource(R.string.sync_error_title),
            message = stringResource(R.string.sync_error_message),
            tone = TgCloudMessageTone.Critical,
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().padding(top = TgCloudSpacing.medium),
        ) {
            Text(text = stringResource(R.string.sync_retry))
        }
    }
}

@Composable
private fun SyncContent(snapshot: SyncSnapshot, onBack: () -> Unit) {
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
            TgCloudSectionHeader(title = stringResource(R.string.sync_title))
            if (snapshot.isLocalPreview) {
                TgCloudStatusBanner(
                    title = stringResource(R.string.sync_preview_title),
                    message = stringResource(R.string.sync_preview_message),
                    tone = TgCloudMessageTone.Caution,
                )
            }
            TgCloudSectionHeader(title = stringResource(R.string.sync_status_section))
            if (snapshot.hasSummary()) {
                SyncSummaryCard(snapshot)
            } else {
                TgCloudEmptyState(
                    title = stringResource(R.string.sync_empty_title),
                    description = stringResource(R.string.sync_empty_description),
                )
            }
            Text(
                text = stringResource(R.string.sync_action_unavailable),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.sync_now))
            }
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.sync_back_to_settings))
            }
        }
    }
}

@Composable
private fun SyncSummaryCard(snapshot: SyncSnapshot) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TgCloudSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall),
        ) {
            snapshot.lastRunDescription?.let { description ->
                Text(text = stringResource(R.string.sync_last_run, description))
            }
            snapshot.pendingChangeCount?.let { count ->
                Text(text = stringResource(R.string.sync_pending_changes, count))
            }
            snapshot.conflictCount?.let { count ->
                Text(text = stringResource(R.string.sync_conflict_count, count))
            }
        }
    }
}

private fun SyncSnapshot.hasSummary(): Boolean =
    lastRunDescription != null || pendingChangeCount != null || conflictCount != null
