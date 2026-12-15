package app.tgcloud.feature.torrent

import androidx.compose.runtime.Immutable

@Immutable
public data class TorrentTaskSummary(
    public val id: String,
    public val name: String,
    public val statusDescription: String,
    public val progressDescription: String,
)

@Immutable
public data class TorrentSnapshot(
    public val tasks: List<TorrentTaskSummary>,
    public val isLocalPreview: Boolean,
)

public fun interface TorrentRepository {
    public suspend fun getSnapshot(): TorrentSnapshot
}

@Immutable
public sealed interface TorrentUiState {
    public data object Loading : TorrentUiState

    public data object Error : TorrentUiState

    public data class Empty(public val snapshot: TorrentSnapshot) : TorrentUiState

    public data class Content(public val snapshot: TorrentSnapshot) : TorrentUiState
}
