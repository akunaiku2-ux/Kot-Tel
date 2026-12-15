package app.tgcloud.core.torrent.data

import app.tgcloud.core.torrent.api.TorrentController
import app.tgcloud.core.torrent.api.TorrentEngine
import app.tgcloud.core.torrent.api.TorrentFile
import app.tgcloud.core.torrent.api.TorrentState
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

public class TorrentControllerImpl
    @Inject
    constructor(
        private val engine: TorrentEngine,
    ) : TorrentController {
        override suspend fun addMagnet(
            uri: String,
            destFolderId: String,
        ): String {
            require(uri.startsWith("magnet:?", ignoreCase = true))
            return engine.add(uri, destFolderId)
        }

        override suspend fun addTorrent(
            bytes: ByteArray,
            destFolderId: String,
        ): String {
            require(bytes.isNotEmpty())
            if (!engine.supported) throw UnsupportedOperationException("BitTorrent engine is not bundled")
            return engine.add("memory:${bytes.size}", destFolderId)
        }

        override suspend fun listFiles(torrentId: String): List<TorrentFile> = emptyList()

        override suspend fun selectFiles(
            torrentId: String,
            fileIndexes: Set<Int>,
        ): Boolean = false

        override fun observeTorrent(torrentId: String): Flow<TorrentState> = engine.observe(torrentId)

        override suspend fun pause(torrentId: String): Boolean = false

        override suspend fun remove(
            torrentId: String,
            deleteTemp: Boolean,
        ): Boolean {
            engine.stop(torrentId, deleteTemp)
            return true
        }
    }
