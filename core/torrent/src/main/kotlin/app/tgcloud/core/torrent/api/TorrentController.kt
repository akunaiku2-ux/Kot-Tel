package app.tgcloud.core.torrent.api

import kotlinx.coroutines.flow.Flow

public data class TorrentFile(
    val index: Int,
    val path: String,
    val sizeBytes: Long,
    val doneBytes: Long,
)

public data class TorrentState(
    val id: String,
    val name: String,
    val progressBytes: Long,
    val totalBytes: Long,
    val downloadBytesPerSec: Long,
    val uploadBytesPerSec: Long,
    val state: String,
    val tempBytes: Long,
)

public interface TorrentController {
    public suspend fun addMagnet(
        uri: String,
        destFolderId: String,
    ): String

    public suspend fun addTorrent(
        bytes: ByteArray,
        destFolderId: String,
    ): String

    public suspend fun listFiles(torrentId: String): List<TorrentFile>

    public suspend fun selectFiles(
        torrentId: String,
        fileIndexes: Set<Int>,
    ): Boolean

    public fun observeTorrent(torrentId: String): Flow<TorrentState>

    public suspend fun pause(torrentId: String): Boolean

    public suspend fun remove(
        torrentId: String,
        deleteTemp: Boolean,
    ): Boolean
}

public interface TorrentEngine {
    public val supported: Boolean

    public suspend fun add(
        uriOrPath: String,
        destination: String,
    ): String

    public suspend fun stop(
        id: String,
        deleteTemp: Boolean,
    )

    public fun observe(id: String): Flow<TorrentState>
}
