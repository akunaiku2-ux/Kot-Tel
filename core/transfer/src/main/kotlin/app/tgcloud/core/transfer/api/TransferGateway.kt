package app.tgcloud.core.transfer.api

import kotlinx.coroutines.flow.Flow

public data class TransferProgress(
    val completedBytes: Long,
    val totalBytes: Long,
    val completedParts: Int,
    val totalParts: Int,
)

public data class TransferOutcome(
    val remoteId: String,
    val bytes: Long,
    val sha256: String,
)

/** Temporary boundary until Agen A publishes contract-v0. */
public sealed class TransferFailure(
    message: String,
) : Exception(message) {
    public data class Cooldown(
        val resumeAtMillis: Long,
        val scope: String,
    ) : TransferFailure("Remote transfer cooling")

    public data object NetworkUnavailable : TransferFailure("Network unavailable")

    public data class Retryable(
        val reason: String,
    ) : TransferFailure(reason)
}

public interface TransferGateway {
    public suspend fun upload(
        sourceUri: String,
        displayName: String,
        destFolderId: String,
        onProgress: suspend (TransferProgress) -> Unit,
    ): TransferOutcome

    public suspend fun download(
        fileId: String,
        destinationUri: String?,
        onProgress: suspend (TransferProgress) -> Unit,
    ): TransferOutcome

    public suspend fun fetch(
        url: String,
        destinationFolderId: String,
        maxBytes: Long,
        onProgress: suspend (TransferProgress) -> Unit,
    ): TransferOutcome

    public suspend fun verify(outcome: TransferOutcome): Boolean

    public suspend fun hasPart(
        jobId: String,
        partIndex: Int,
        sha256: String,
    ): Boolean
}

public interface NetworkPolicy {
    public fun isConnected(): Boolean

    public fun isWifi(): Boolean

    public fun observe(): Flow<Boolean>
}
