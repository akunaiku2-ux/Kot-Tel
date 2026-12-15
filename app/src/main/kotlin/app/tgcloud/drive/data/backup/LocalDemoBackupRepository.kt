package app.tgcloud.drive.data.backup

import app.tgcloud.feature.backup.BackupRepository
import app.tgcloud.feature.backup.BackupSnapshot

/** Provides an empty preview without reading or writing user files. */
internal object LocalDemoBackupRepository : BackupRepository {
    override suspend fun getSnapshot(): BackupSnapshot = BackupSnapshot(
        lastBackupDescription = null,
        isLocalPreview = true,
    )
}
