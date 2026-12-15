@file:Suppress("FunctionNaming")

package app.tgcloud.feature.drive

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.tgcloud.core.designsystem.component.TgCloudEmptyState
import app.tgcloud.core.designsystem.component.TgCloudMessageTone
import app.tgcloud.core.designsystem.component.TgCloudProgressIndicator
import app.tgcloud.core.designsystem.component.TgCloudSectionHeader
import app.tgcloud.core.designsystem.component.TgCloudStatusBanner
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.feature.drive.R

import coil3.compose.AsyncImage

@Composable
public fun DriveScreen(
    state: DriveUiState,
    onQueryChange: (String) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenExampleFile: () -> Unit,
    onOpenSamplePlayer: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .padding(TgCloudSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
        ) {
            TgCloudSectionHeader(title = stringResource(R.string.drive_title))
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.drive_search)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.drive_search),
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            when {
                state.isLoading -> TgCloudProgressIndicator(
                    label = stringResource(R.string.drive_loading),
                    progress = null,
                    modifier = Modifier.padding(TgCloudSpacing.large),
                )

                state.hasError -> DriveErrorState(onRetry)

                state.files.isEmpty() -> EmptyDriveState(
                    query = state.query,
                    onOpenAccounts = onOpenAccounts,
                    onOpenExampleFile = onOpenExampleFile,
                    onOpenSamplePlayer = onOpenSamplePlayer,
                )

                else -> DriveFileList(state.files, onOpenFile)
            }
        }
    }
}

@Composable
private fun EmptyDriveState(
    query: String,
    onOpenAccounts: () -> Unit,
    onOpenExampleFile: () -> Unit,
    onOpenSamplePlayer: () -> Unit,
) {
    if (query.isBlank()) {
        TgCloudEmptyState(
            title = stringResource(R.string.drive_empty_title),
            description = stringResource(R.string.drive_empty_description),
            action = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall),
                ) {
                    Button(onClick = onOpenAccounts) {
                        Text(text = stringResource(R.string.drive_open_accounts))
                    }
                    TextButton(onClick = onOpenExampleFile) {
                        Text(text = stringResource(R.string.drive_preview_details))
                    }
                    TextButton(onClick = onOpenSamplePlayer) {
                        Text(text = stringResource(R.string.drive_open_sample_player))
                    }
                }
            },
        )
    } else {
        TgCloudEmptyState(
            title = stringResource(R.string.drive_no_matches_title),
            description = stringResource(R.string.drive_no_matches_description),
        )
    }
}

@Composable
private fun DriveErrorState(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
    ) {
        TgCloudStatusBanner(
            title = stringResource(R.string.drive_error_title),
            message = stringResource(R.string.drive_error_description),
            tone = TgCloudMessageTone.Critical,
        )
        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.drive_retry))
        }
    }
}

@Composable
private fun DriveFileList(files: List<DriveFileUi>, onOpenFile: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = TgCloudSpacing.large),
    ) {
        items(items = files, key = DriveFileUi::id) { file ->
            DriveFileRow(file) { onOpenFile(file.id) }
        }
    }
}

@Composable
private fun DriveFileRow(file: DriveFileUi, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        headlineContent = { Text(file.name) },
        supportingContent = { Text(file.detail) },
        leadingContent = { FileThumbnail(file) },
    )
}

@Composable
private fun FileThumbnail(file: DriveFileUi) {
    if (file.thumbnailUrl == null) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.List,
            contentDescription = null,
            modifier = Modifier
                .size(48.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(TgCloudSpacing.small),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        AsyncImage(
            model = file.thumbnailUrl,
            contentDescription = stringResource(R.string.drive_file_preview, file.name),
            modifier = Modifier.size(48.dp).clip(MaterialTheme.shapes.small),
            contentScale = ContentScale.Crop,
        )
    }
}
