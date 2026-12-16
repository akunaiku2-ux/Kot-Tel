package app.tgcloud.feature.channels

import androidx.compose.runtime.Immutable

public enum class ChannelStatus {
    READY,
    OFFLINE,
    NEEDS_ATTENTION,
}

public enum class BotPoolHealth {
    NOT_CONFIGURED,
    HEALTHY,
    DEGRADED,
    OFFLINE,
}

public enum class TransferSpeedProfile {
    CONSERVATIVE,
}

@Immutable
public data class StorageChannel(
    public val id: String,
    public val name: String,
    public val description: String,
    public val status: ChannelStatus,
)

@Immutable
public data class BotPoolSummary(
    public val health: BotPoolHealth,
    public val readyBotCount: Int,
    public val totalBotCount: Int,
    public val speedProfile: TransferSpeedProfile,
)

@Immutable
public data class ChannelsOverview(
    public val channels: List<StorageChannel>,
    public val botPool: BotPoolSummary,
    public val isLocalPreview: Boolean,
)

public fun interface ChannelsRepository {
    public suspend fun getOverview(): ChannelsOverview
}

@Immutable
public sealed interface ChannelsUiState {
    public data object Loading : ChannelsUiState

    public data object Error : ChannelsUiState

    public data class Empty(public val overview: ChannelsOverview) : ChannelsUiState

    public data class Content(public val overview: ChannelsOverview) : ChannelsUiState
}
