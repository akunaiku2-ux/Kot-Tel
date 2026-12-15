package app.tgcloud.feature.player

import androidx.compose.runtime.Immutable

@Immutable
public data class PlaybackSource(
    public val id: String,
    public val title: String,
    public val creator: String,
    public val collection: String,
    public val durationDescription: String,
    public val isLocalPreview: Boolean,
)

public fun interface PlayerRepository {
    public suspend fun getSource(sourceId: String): PlaybackSource?
}

public enum class PlayerStatus {
    BUFFERING,
    PLAYING,
    PAUSED,
    STOPPED,
    UNAVAILABLE,
    ERROR,
}

@Immutable
public sealed interface PlayerUiState {
    public data object Loading : PlayerUiState

    public data object Missing : PlayerUiState

    public data object Error : PlayerUiState

    public data class Content(
        public val source: PlaybackSource,
        public val status: PlayerStatus = PlayerStatus.UNAVAILABLE,
    ) : PlayerUiState
}
