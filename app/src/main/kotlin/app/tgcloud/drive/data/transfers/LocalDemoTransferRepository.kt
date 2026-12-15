package app.tgcloud.drive.data.transfers

import app.tgcloud.feature.transfers.TransferDirection
import app.tgcloud.feature.transfers.TransferQueueItem
import app.tgcloud.feature.transfers.TransferQueueSnapshot
import app.tgcloud.feature.transfers.TransferRepository
import app.tgcloud.feature.transfers.TransferStatus

/** Supplies inert sample rows; no transfer is created, changed, or sent to Telegram. */
internal object LocalDemoTransferRepository : TransferRepository {
    override suspend fun getQueue(): TransferQueueSnapshot = TransferQueueSnapshot(
        items = listOf(
            TransferQueueItem(
                id = "preview-download",
                fileName = "Family archive.zip",
                direction = TransferDirection.DOWNLOAD,
                status = TransferStatus.RUNNING,
                progressFraction = 0.62f,
                progressDescription = "620 MB of 1 GB",
            ),
            TransferQueueItem(
                id = "preview-upload",
                fileName = "Camera clip.mp4",
                direction = TransferDirection.UPLOAD,
                status = TransferStatus.COOLING_DOWN,
                progressFraction = 0.24f,
                progressDescription = "240 MB of 1 GB",
                cooldownSecondsRemaining = 40,
            ),
        ),
        isLocalPreview = true,
    )
}
