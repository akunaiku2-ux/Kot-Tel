@file:Suppress("FunctionNaming")

package app.tgcloud.feature.filedetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
public fun FileDetailScreen(state: FileDetailUiState, actions: FileDetailActions) {
    Column(modifier = Modifier.fillMaxSize()) {
        TgCloudSectionHeader(
            title = stringResource(R.string.file_detail_title),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .padding(start = TgCloudSpacing.large, top = TgCloudSpacing.large, end = TgCloudSpacing.large),
            action = {
                TextButton(onClick = actions.onBack) {
                    Text(text = stringResource(R.string.file_detail_back))
                }
            },
        )
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                FileDetailUiState.Loading -> TgCloudProgressIndicator(
                    label = stringResource(R.string.file_detail_loading),
                    progress = null,
                    modifier = Modifier.padding(TgCloudSpacing.large),
                )

                FileDetailUiState.Missing -> TgCloudEmptyState(
                    title = stringResource(R.string.file_detail_missing_title),
                    description = stringResource(R.string.file_detail_missing_description),
                )

                FileDetailUiState.Error -> FileDetailError(actions)

                is FileDetailUiState.Content -> FileDetailContent(state.file, actions)
            }
        }
    }
}

@Composable
private fun FileDetailError(actions: FileDetailActions) {
    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TgCloudStatusBanner(
            title = stringResource(R.string.file_detail_error_title),
            message = stringResource(R.string.file_detail_error_description),
            tone = TgCloudMessageTone.Critical,
        )
        Button(onClick = actions.onRetry) {
            Text(text = stringResource(R.string.file_detail_retry))
        }
    }
}

@Composable
private fun FileDetailContent(file: FileDetail, actions: FileDetailActions) {
    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.large),
    ) {
        Text(text = file.name, style = MaterialTheme.typography.headlineSmall)
        if (file.isLocalPreview) {
            TgCloudStatusBanner(
                title = stringResource(R.string.file_detail_preview_title),
                message = stringResource(R.string.file_detail_preview_message),
                tone = TgCloudMessageTone.Informational,
            )
        }
        FileMetadata(file)
        FileDetailActionsRow(file, actions)
    }
}

@Composable
private fun FileMetadata(file: FileDetail) {
    Card(shape = TgCloudShapes.card) {
        Column(
            modifier = Modifier.padding(TgCloudSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
        ) {
            FileMetadataRow(stringResource(R.string.file_detail_type_label), file.contentType)
            FileMetadataRow(stringResource(R.string.file_detail_size_label), file.sizeDescription)
            FileMetadataRow(stringResource(R.string.file_detail_modified_label), file.modifiedDescription)
            FileMetadataRow(stringResource(R.string.file_detail_location_label), file.locationDescription)
            FileMetadataRow(stringResource(R.string.file_detail_version_label), file.versionDescription)
        }
    }
}

@Composable
private fun FileMetadataRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall)) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun FileDetailActionsRow(file: FileDetail, actions: FileDetailActions) {
    Column(verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.small)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TgCloudSpacing.small), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = actions.onDownload,
                enabled = file.actionsAvailable,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(R.string.file_detail_download))
            }
            OutlinedButton(
                onClick = actions.onPlay,
                enabled = file.actionsAvailable && file.isPlayable,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(R.string.file_detail_play))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TgCloudSpacing.small), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = actions.onShare,
                enabled = file.actionsAvailable,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(R.string.file_detail_share))
            }
            TextButton(
                onClick = actions.onDelete,
                enabled = file.actionsAvailable,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(R.string.file_detail_delete))
            }
        }
    }
}
