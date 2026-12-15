package app.tgcloud.core.fetch.api

import app.tgcloud.core.transfer.api.TransferController
import app.tgcloud.core.transfer.api.TransferFetchRequest

public data class LinkRequest(
    val url: String,
    val destFolderId: String,
    val displayName: String? = null,
    val wifiOnly: Boolean = true,
    val maxBytes: Long = 2L * 1024L * 1024L * 1024L,
)

public interface LinkFetchController {
    public suspend fun enqueue(request: LinkRequest): String
}

public class LinkFetchControllerImpl(
    private val transfers: TransferController,
) : LinkFetchController {
    override suspend fun enqueue(request: LinkRequest): String =
        transfers.enqueueFetch(
            TransferFetchRequest(
                request.url,
                request.destFolderId,
                request.displayName,
                request.wifiOnly,
                request.maxBytes,
            ),
        )
}
