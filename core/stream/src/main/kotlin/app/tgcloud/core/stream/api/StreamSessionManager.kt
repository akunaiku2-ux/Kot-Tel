package app.tgcloud.core.stream.api

import android.content.Intent
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import kotlinx.coroutines.flow.Flow

public data class PlayableFile(
    val fileId: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val partSizes: List<Long>,
    val encrypted: Boolean,
)

public data class PlaybackSource(
    val sessionId: String,
    val loopbackUrl: String,
    val mimeType: String,
    val sizeBytes: Long,
    val token: String,
    val expiresAtMillis: Long,
)

public data class StreamSession(
    val id: String,
    val fileId: String,
    val clients: Int,
    val bytesSent: Long,
)

public interface StreamSessionManager {
    public suspend fun open(file: PlayableFile): PlaybackSource

    public suspend fun close(sessionId: String)

    public fun observeSessions(): Flow<List<StreamSession>>

    public fun externalPlayerIntent(
        source: PlaybackSource,
        chooserTitle: String,
    ): Intent

    @UnstableApi
    public fun mediaDataSourceFactory(): DataSource.Factory
}

/** Temporary bridge pending :core:chunk + Telegram range API in contract-v0. */
public interface PartRangeSource {
    public suspend fun size(fileId: String): Long

    public suspend fun readAt(
        fileId: String,
        offset: Long,
        length: Int,
    ): ByteArray
}
