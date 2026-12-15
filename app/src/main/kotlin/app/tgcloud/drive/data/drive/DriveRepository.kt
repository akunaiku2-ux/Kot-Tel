package app.tgcloud.drive.data.drive

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@Immutable
internal data class DriveFileUi(
    val id: String,
    val name: String,
    val detail: String,
    val thumbnailUrl: String? = null,
)

internal interface DriveRepository {
    fun observeFiles(): Flow<List<DriveFileUi>>
}

/** Temporary empty adapter until the drive catalog contract is available on the main branch. */
internal class EmptyDriveRepository : DriveRepository {
    override fun observeFiles(): Flow<List<DriveFileUi>> = flowOf(emptyList())
}
