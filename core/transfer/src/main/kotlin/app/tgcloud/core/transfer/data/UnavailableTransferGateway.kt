package app.tgcloud.core.transfer.data

import app.tgcloud.core.transfer.api.TransferGateway
import app.tgcloud.core.transfer.api.TransferOutcome
import app.tgcloud.core.transfer.api.TransferProgress
import javax.inject.Inject

/** Explicit placeholder until Agen A contract-v0 adapters are available. */
public class UnavailableTransferGateway
    @Inject
    constructor() : TransferGateway {
        override suspend fun upload(
            sourceUri: String,
            displayName: String,
            destFolderId: String,
            onProgress: suspend (TransferProgress) -> Unit,
        ): TransferOutcome = unavailable()

        override suspend fun download(
            fileId: String,
            destinationUri: String?,
            onProgress: suspend (TransferProgress) -> Unit,
        ): TransferOutcome = unavailable()

        override suspend fun fetch(
            url: String,
            destinationFolderId: String,
            maxBytes: Long,
            onProgress: suspend (TransferProgress) -> Unit,
        ): TransferOutcome = unavailable()

        override suspend fun verify(outcome: TransferOutcome): Boolean = false

        override suspend fun hasPart(
            jobId: String,
            partIndex: Int,
            sha256: String,
        ): Boolean = false

        private fun unavailable(): Nothing =
            throw IllegalStateException("Agen A contract-v0 transfer adapter is not available")
    }
