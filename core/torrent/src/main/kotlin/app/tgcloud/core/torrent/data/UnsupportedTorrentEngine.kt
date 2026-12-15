package app.tgcloud.core.torrent.data

import app.tgcloud.core.torrent.api.TorrentEngine
import app.tgcloud.core.torrent.api.TorrentState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject

/** Honest fallback until arm64/16 KB native binding is approved and verified. */
public class UnsupportedTorrentEngine
    @Inject
    constructor() : TorrentEngine {
        override val supported: Boolean = false

        override suspend fun add(
            uriOrPath: String,
            destination: String,
        ): String = throw UnsupportedOperationException("BitTorrent engine is not bundled")

        override suspend fun stop(
            id: String,
            deleteTemp: Boolean,
        ): Unit = Unit

        override fun observe(id: String): Flow<TorrentState> = emptyFlow()
    }
