package app.tgcloud.drive.data.player

import app.tgcloud.feature.player.PlaybackSource
import app.tgcloud.feature.player.PlayerRepository

internal const val LOCAL_PREVIEW_PLAYER_ID = "sample-audio-preview"

/** Supplies metadata only; this adapter has no audio bytes or playback service. */
internal object LocalDemoPlayerRepository : PlayerRepository {
    override suspend fun getSource(sourceId: String): PlaybackSource? =
        if (sourceId == LOCAL_PREVIEW_PLAYER_ID) {
            PlaybackSource(
                id = LOCAL_PREVIEW_PLAYER_ID,
                title = "Sample audio preview",
                creator = "Local demo",
                collection = "Not a real audio source",
                durationDescription = "Duration unavailable",
                isLocalPreview = true,
            )
        } else {
            null
        }
}
