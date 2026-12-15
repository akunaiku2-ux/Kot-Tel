package app.tgcloud.core.transfer.algorithm

import java.security.MessageDigest

public data class PartReceipt(
    val jobId: String,
    val partIndex: Int,
    val plainSize: Long,
    val sha256: String,
    val remoteId: String,
)

/** Stable content identity for idempotent upload retries. */
public object PartLedger {
    public fun key(
        jobId: String,
        partIndex: Int,
        sha256: String,
    ): String = "$jobId:$partIndex:${sha256.lowercase()}"

    public fun sha256(bytes: ByteArray): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(bytes)
            .joinToString(separator = "") { byte -> "%02x".format(byte) }

    public fun canReuse(
        previous: PartReceipt?,
        jobId: String,
        index: Int,
        size: Long,
        digest: String,
    ): Boolean =
        previous != null && previous.jobId == jobId && previous.partIndex == index &&
            previous.plainSize == size && previous.sha256.equals(digest, ignoreCase = true) &&
            previous.remoteId.isNotBlank()
}
