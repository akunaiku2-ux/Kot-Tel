@file:Suppress("FunctionNaming")

package app.tgcloud.feature.transfers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import app.tgcloud.core.designsystem.theme.TgCloudShapes
import app.tgcloud.core.designsystem.theme.TgCloudSpacing

@Composable
public fun TransferScreen(state: TransferUiState, onRetry: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        TgCloudSectionHeader(
            title = stringResource(R.string.transfers_title),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .padding(start = TgCloudSpacing.large, top = TgCloudSpacing.large, end = TgCloudSpacing.large),
        )
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                TransferUiState.Loading -> TgCloudProgressIndicator(
                    label = stringResource(R.string.transfers_loading),
                    progress = null,
                    modifier = Modifier.padding(TgCloudSpacing.large),
                )

                TransferUiState.Empty -> TgCloudEmptyState(
                    title = stringResource(R.string.transfers_empty_title),
                    description = stringResource(R.string.transfers_empty_description),
                )

                TransferUiState.Error -> TransferError(onRetry)

                is TransferUiState.Content -> TransferContent(state.queue)
            }
        }
    }
}

@Composable
private fun TransferError(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TgCloudStatusBanner(
            title = stringResource(R.string.transfers_error_title),
            message = stringResource(R.string.transfers_error_description),
            tone = TgCloudMessageTone.Critical,
        )
        Button(onClick = onRetry) {
            Text(text = stringResource(R.string.transfers_retry))
        }
    }
}

@Composable
private fun TransferContent(queue: TransferQueueSnapshot) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 360.dp),
        modifier = Modifier.widthIn(max = 1_080.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = TgCloudSpacing.large, vertical = TgCloudSpacing.large),
        horizontalArrangement = Arrangement.spacedBy(TgCloudSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.large),
    ) {
        if (queue.isLocalPreview) {
            item(key = "local-preview", span = { GridItemSpan(maxLineSpan) }) {
                TgCloudStatusBanner(
                    title = stringResource(R.string.transfers_preview_title),
                    message = stringResource(R.string.transfers_preview_message),
                    tone = TgCloudMessageTone.Informational,
                )
            }
        }
        item(key = "queue-heading", span = { GridItemSpan(maxLineSpan) }) {
            TgCloudSectionHeader(
                title = stringResource(R.string.transfers_queue_title),
                action = {
                    Text(
                        text = stringResource(R.string.transfers_queue_count, queue.items.size),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
            )
        }
        items(items = queue.items, key = TransferQueueItem::id) { item ->
            TransferQueueItemCard(item)
        }
    }
}

@Composable
private fun TransferQueueItemCard(item: TransferQueueItem) {
    Card(modifier = Modifier.fillMaxWidth(), shape = TgCloudShapes.card) {
        Column(
            modifier = Modifier.padding(TgCloudSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
        ) {
            Text(text = item.fileName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(
                    R.string.transfers_item_summary,
                    stringResource(transferDirectionResource(item.direction)),
                    stringResource(transferStatusResource(item.status)),
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(text = item.progressDescription, style = MaterialTheme.typography.bodyMedium)
            TgCloudProgressIndicator(
                label = stringResource(
                    R.string.transfers_progress_accessibility,
                    item.fileName,
                    item.progressDescription,
                ),
                progress = item.progressFraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f),
            )
            TransferCooldown(item)
            TransferQueueItemActions(item)
        }
    }
}

@Composable
private fun TransferCooldown(item: TransferQueueItem) {
    val remainingSeconds = item.cooldownSecondsRemaining?.coerceAtLeast(0)
    if (item.status == TransferStatus.COOLING_DOWN && remainingSeconds != null) {
        Text(
            text = stringResource(
                R.string.transfers_cooldown_countdown,
                remainingSeconds / SECONDS_PER_MINUTE,
                remainingSeconds % SECONDS_PER_MINUTE,
            ),
            color = MaterialTheme.colorScheme.tertiary,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** Transfer controls remain inert until the transfer contracts and services are available. */
@Composable
private fun TransferQueueItemActions(item: TransferQueueItem) {
    val pauseLabel = if (item.status == TransferStatus.PAUSED) {
        R.string.transfers_resume
    } else {
        R.string.transfers_pause
    }
    Row(horizontalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = {},
            enabled = false,
            modifier = Modifier.weight(1f),
        ) {
            Text(text = stringResource(pauseLabel))
        }
        TextButton(
            onClick = {},
            enabled = false,
            modifier = Modifier.weight(1f),
        ) {
            Text(text = stringResource(R.string.transfers_prioritize))
        }
        TextButton(
            onClick = {},
            enabled = false,
            modifier = Modifier.weight(1f),
        ) {
            Text(text = stringResource(R.string.transfers_cancel))
        }
    }
}

private fun transferDirectionResource(direction: TransferDirection): Int = when (direction) {
    TransferDirection.DOWNLOAD -> R.string.transfers_direction_download
    TransferDirection.UPLOAD -> R.string.transfers_direction_upload
}

private fun transferStatusResource(status: TransferStatus): Int = when (status) {
    TransferStatus.QUEUED -> R.string.transfers_status_queued
    TransferStatus.RUNNING -> R.string.transfers_status_running
    TransferStatus.COOLING_DOWN -> R.string.transfers_status_cooling_down
    TransferStatus.PAUSED -> R.string.transfers_status_paused
    TransferStatus.COMPLETED -> R.string.transfers_status_completed
    TransferStatus.FAILED -> R.string.transfers_status_failed
}

private const val SECONDS_PER_MINUTE = 60
