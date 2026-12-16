@file:Suppress("FunctionNaming")

package app.tgcloud.feature.channels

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
import app.tgcloud.feature.channels.R

@Composable
public fun ChannelsScreen(state: ChannelsUiState, onRetry: () -> Unit) {
    when (state) {
        ChannelsUiState.Loading -> LoadingContent()
        ChannelsUiState.Error -> ErrorContent(onRetry)
        is ChannelsUiState.Empty -> OverviewContent(state.overview)
        is ChannelsUiState.Content -> OverviewContent(state.overview)
    }
}

@Composable
private fun LoadingContent() {
    Box(modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large), contentAlignment = Alignment.Center) {
        TgCloudProgressIndicator(label = stringResource(R.string.channels_loading), progress = null)
    }
}

@Composable
private fun ErrorContent(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.Center,
    ) {
        TgCloudStatusBanner(
            title = stringResource(R.string.channels_error_title),
            message = stringResource(R.string.channels_error_message),
            tone = TgCloudMessageTone.Critical,
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().padding(top = TgCloudSpacing.medium),
        ) {
            Text(text = stringResource(R.string.channels_retry))
        }
    }
}

@Composable
private fun OverviewContent(overview: ChannelsOverview) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(TgCloudSpacing.large),
        verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.large),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium),
        ) {
            TgCloudSectionHeader(title = stringResource(R.string.channels_title))
            if (overview.isLocalPreview) {
                TgCloudStatusBanner(
                    title = stringResource(R.string.channels_preview_title),
                    message = stringResource(R.string.channels_preview_message),
                    tone = TgCloudMessageTone.Caution,
                )
            }
            PoolHealthCard(overview.botPool)
            ChannelList(overview.channels)
        }
    }
}

@Composable
private fun PoolHealthCard(pool: BotPoolSummary) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TgCloudSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.small),
        ) {
            TgCloudSectionHeader(title = stringResource(R.string.channels_pool_section))
            Text(
                text = stringResource(pool.health.labelResource()),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.channels_bot_count, pool.readyBotCount, pool.totalBotCount),
                style = MaterialTheme.typography.bodyMedium,
            )
            TgCloudSectionHeader(title = stringResource(R.string.channels_profile_section))
            Text(
                text = stringResource(pool.speedProfile.labelResource()),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.channels_profile_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ChannelList(channels: List<StorageChannel>) {
    Column(verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.medium)) {
        TgCloudSectionHeader(title = stringResource(R.string.channels_list_section))
        if (channels.isEmpty()) {
            TgCloudEmptyState(
                title = stringResource(R.string.channels_empty_title),
                description = stringResource(R.string.channels_empty_description),
                action = {
                    Button(onClick = {}, enabled = false) {
                        Text(text = stringResource(R.string.channels_add_disabled))
                    }
                },
            )
        } else {
            channels.forEach { channel -> ChannelCard(channel) }
        }
    }
}

@Composable
private fun ChannelCard(channel: StorageChannel) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TgCloudSpacing.large),
            verticalArrangement = Arrangement.spacedBy(TgCloudSpacing.xSmall),
        ) {
            Text(text = channel.name, style = MaterialTheme.typography.titleMedium)
            Text(text = channel.description, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(channel.status.labelResource()),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

private fun TransferSpeedProfile.labelResource(): Int = when (this) {
    TransferSpeedProfile.CONSERVATIVE -> R.string.channels_profile_conservative
}

private fun BotPoolHealth.labelResource(): Int = when (this) {
    BotPoolHealth.NOT_CONFIGURED -> R.string.channels_pool_not_configured
    BotPoolHealth.HEALTHY -> R.string.channels_pool_healthy
    BotPoolHealth.DEGRADED -> R.string.channels_pool_degraded
    BotPoolHealth.OFFLINE -> R.string.channels_pool_offline
}

private fun ChannelStatus.labelResource(): Int = when (this) {
    ChannelStatus.READY -> R.string.channels_status_ready
    ChannelStatus.OFFLINE -> R.string.channels_status_offline
    ChannelStatus.NEEDS_ATTENTION -> R.string.channels_status_attention
}
