@file:Suppress("FunctionNaming")

package app.tgcloud.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.tgcloud.core.designsystem.component.TgCloudEmptyState
import app.tgcloud.core.designsystem.component.TgCloudMessageTone
import app.tgcloud.core.designsystem.component.TgCloudProgressIndicator
import app.tgcloud.core.designsystem.component.TgCloudSectionHeader
import app.tgcloud.core.designsystem.component.TgCloudStatusBanner
import app.tgcloud.core.designsystem.theme.TgCloudSpacing
import app.tgcloud.feature.player.R

@Composable
public fun PlayerScreen(state: PlayerUiState, onBack: () -> Unit, onRetry: () -> Unit) {
    when (state) {
        PlayerUiState.Loading -> LoadingContent()
        PlayerUiState.Missing -> MissingContent(onBack)
        PlayerUiState.Error -> ErrorContent(onRetry)
        is PlayerUiState.Content -> PlaybackContent(state)
    }
}

@Composable
private fun LoadingContent() {
    Box(modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large), contentAlignment = Alignment.Center) {
        TgCloudProgressIndicator(label = stringResource(R.string.player_loading), progress = null)
    }
}

@Composable
private fun MissingContent(onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        TgCloudEmptyState(
            title = stringResource(R.string.player_missing_title),
            description = stringResource(R.string.player_missing_description),
            action = {
                Button(onClick = onBack) {
                    Text(text = stringResource(R.string.player_back_to_drive))
                }
            },
        )
    }
}

@Composable
private fun ErrorContent(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.Center,
    ) {
        TgCloudStatusBanner(
            title = stringResource(R.string.player_error_title),
            message = stringResource(R.string.player_error_message),
            tone = TgCloudMessageTone.Critical,
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().padding(top = TgCloudSpacing.medium),
        ) {
            Text(text = stringResource(R.string.player_retry))
        }
    }
}

@Composable
private fun PlaybackContent(state: PlayerUiState.Content) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.large),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
        ) {
            TgCloudSectionHeader(title = stringResource(R.string.player_title))
            ArtworkPreview(modifier = Modifier.align(Alignment.CenterHorizontally))
            PlaybackMetadata(state.source)
            PlaybackStatus(state.status)
            PlaybackPosition()
            PlaybackControls()
            if (state.source.isLocalPreview) {
                TgCloudStatusBanner(
                    title = stringResource(R.string.player_preview_title),
                    message = stringResource(R.string.player_preview_message),
                    tone = TgCloudMessageTone.Caution,
                )
            }
        }
    }
}

@Composable
private fun ArtworkPreview(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(280.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.extraLarge),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "♪",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.displayLarge,
        )
    }
}

@Composable
private fun PlaybackMetadata(source: PlaybackSource) {
    val creator = if (source.creator.isBlank()) {
        stringResource(R.string.player_creator_unknown)
    } else {
        source.creator
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = source.title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = creator,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = source.collection,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = source.durationDescription,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun PlaybackStatus(status: PlayerStatus) {
    val label = stringResource(status.labelResource())
    if (status == PlayerStatus.BUFFERING) {
        TgCloudProgressIndicator(label = label, progress = null)
    } else {
        Text(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PlaybackPosition() {
    val description = stringResource(R.string.player_position_accessibility)
    Slider(
        value = 0f,
        onValueChange = {},
        enabled = false,
        modifier = Modifier.semantics { contentDescription = description },
    )
}

@Composable
private fun PlaybackControls() {
    Row(horizontalArrangement = Arrangement.spacedBy(TgCloudSpacing.small)) {
        PlaybackControl(R.string.player_previous, Modifier.weight(1f))
        PlaybackControl(R.string.player_play, Modifier.weight(1f))
        PlaybackControl(R.string.player_next, Modifier.weight(1f))
    }
}

@Composable
private fun PlaybackControl(labelResource: Int, modifier: Modifier) {
    Button(onClick = {}, enabled = false, modifier = modifier) {
        Text(text = stringResource(labelResource))
    }
}

private fun PlayerStatus.labelResource(): Int = when (this) {
    PlayerStatus.BUFFERING -> R.string.player_status_buffering
    PlayerStatus.PLAYING -> R.string.player_status_playing
    PlayerStatus.PAUSED -> R.string.player_status_paused
    PlayerStatus.STOPPED -> R.string.player_status_stopped
    PlayerStatus.UNAVAILABLE -> R.string.player_status_unavailable
    PlayerStatus.ERROR -> R.string.player_status_error
}
