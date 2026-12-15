@file:Suppress("FunctionNaming")

package app.tgcloud.drive.features.drive

import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.tgcloud.core.designsystem.component.TgCloudEmptyState
import app.tgcloud.core.designsystem.component.TgCloudMessageTone
import app.tgcloud.core.designsystem.component.TgCloudProgressIndicator
import app.tgcloud.core.designsystem.component.TgCloudSectionHeader
import app.tgcloud.core.designsystem.component.TgCloudStatusBanner
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.drive.R
import app.tgcloud.drive.data.drive.DriveFileUi
import coil3.compose.AsyncImage

@Composable
internal fun DriveScreen(
    state: DriveUiState,
    onQueryChange: (String) -> Unit,
    onOpenAccounts: () -> Unit,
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

                state.hasError -> DriveErrorState()
                state.files.isEmpty() -> EmptyDriveState(state.query, onOpenAccounts)
                else -> DriveFileList(state.files)
            }
        }
    }
}

@Composable
private fun EmptyDriveState(query: String, onOpenAccounts: () -> Unit) {
    if (query.isBlank()) {
        TgCloudEmptyState(
            title = stringResource(R.string.drive_empty_title),
            description = stringResource(R.string.drive_empty_description),
            action = {
                Button(onClick = onOpenAccounts) {
                    Text(text = stringResource(R.string.drive_open_accounts))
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
private fun DriveErrorState() {
    TgCloudStatusBanner(
        title = stringResource(R.string.drive_error_title),
        message = stringResource(R.string.drive_error_description),
        tone = TgCloudMessageTone.Critical,
        modifier = Modifier.padding(TgCloudSpacing.large),
    )
}

@Composable
private fun DriveFileList(files: List<DriveFileUi>) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = TgCloudSpacing.large),
    ) {
        items(items = files, key = DriveFileUi::id) { file -> DriveFileRow(file) }
    }
}

@Composable
private fun DriveFileRow(file: DriveFileUi) {
    ListItem(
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
