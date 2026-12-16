package app.tgcloud.drive.data.drive

import app.tgcloud.feature.drive.DriveFileUi
import app.tgcloud.feature.drive.DriveRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Empty local adapter until a production drive-index integration is available. */
internal class EmptyDriveRepository : DriveRepository {
    override fun observeFiles(): Flow<List<DriveFileUi>> = flowOf(emptyList())
}
