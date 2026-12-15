package app.tgcloud.drive.data.sync

import app.tgcloud.feature.sync.SyncRepository
import app.tgcloud.feature.sync.SyncSnapshot

/** Provides no index measurements and never reads or changes local or remote data. */
internal object LocalDemoSyncRepository : SyncRepository {
    override suspend fun getSnapshot(): SyncSnapshot = SyncSnapshot(
        lastRunDescription = null,
        pendingChangeCount = null,
        conflictCount = null,
        isLocalPreview = true,
    )
}
