package app.tgcloud.drive.data.torrent

import app.tgcloud.feature.torrent.TorrentRepository
import app.tgcloud.feature.torrent.TorrentSnapshot

/** Provides an empty preview without parsing links or starting downloads. */
internal object LocalDemoTorrentRepository : TorrentRepository {
    override suspend fun getSnapshot(): TorrentSnapshot = TorrentSnapshot(
        tasks = emptyList(),
        isLocalPreview = true,
    )
}
