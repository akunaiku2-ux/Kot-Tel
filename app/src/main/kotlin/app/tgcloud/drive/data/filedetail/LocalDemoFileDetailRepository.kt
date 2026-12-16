package app.tgcloud.drive.data.filedetail

import app.tgcloud.feature.filedetail.FileDetail
import app.tgcloud.feature.filedetail.FileDetailRepository

internal const val LOCAL_PREVIEW_FILE_ID = "local-preview"

/** Provides one clearly labeled sample item; it never reads or writes Telegram data. */
internal object LocalDemoFileDetailRepository : FileDetailRepository {
    override suspend fun getFile(fileId: String): FileDetail? = if (fileId == LOCAL_PREVIEW_FILE_ID) {
        FileDetail(
            name = "Sample document.pdf",
            contentType = "PDF document",
            sizeDescription = "2.4 MB",
            modifiedDescription = "Not synced",
            locationDescription = "Local preview",
            versionDescription = "1",
            actionsAvailable = false,
            isLocalPreview = true,
        )
    } else {
        null
    }
}
