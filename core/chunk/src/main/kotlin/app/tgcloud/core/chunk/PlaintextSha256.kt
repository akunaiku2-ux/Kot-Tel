package app.tgcloud.core.chunk

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.common.requireWithin
import app.tgcloud.core.common.throwIfCancellationRequested
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.Sha256Digest
import java.security.MessageDigest

private const val HASH_READ_BYTES: Int = 64 * 1024
private const val HEX_DIGITS: String = "0123456789abcdef"

/**
 * Hashes a bounded plaintext range with SHA-256 using bounded reads. The caller owns the source and must keep its
 * content stable during hashing; this function neither closes the source nor authenticates or encrypts the content.
 * Short reads are allowed, but premature EOF and responses larger than requested are rejected.
 */
public suspend fun sha256PlaintextRange(
    source: RandomAccessByteSource,
    range: ByteRange,
    cancellation: CancellationSignal,
): Sha256Digest {
    range.requireWithin(source.sizeBytes)
    cancellation.throwIfCancellationRequested()
    val digest = MessageDigest.getInstance("SHA-256")
    var offset = range.offsetBytes
    var remaining = range.lengthBytes
    while (remaining > 0L) {
        cancellation.throwIfCancellationRequested()
        val requested = minOf(remaining, HASH_READ_BYTES.toLong()).toInt()
        val bytes = source.readAt(offset, requested, cancellation)
        check(bytes.isNotEmpty()) { "Byte source reached EOF before its declared size." }
        check(bytes.size <= requested) { "Byte source returned more bytes than requested." }
        digest.update(bytes)
        offset += bytes.size.toLong()
        remaining -= bytes.size.toLong()
    }
    cancellation.throwIfCancellationRequested()
    val result = digest.digest()
    val hex = CharArray(result.size * 2)
    result.forEachIndexed { index, value ->
        val byte = value.toInt() and 0xff
        hex[index * 2] = HEX_DIGITS[byte ushr 4]
        hex[index * 2 + 1] = HEX_DIGITS[byte and 0x0f]
    }
    return Sha256Digest(String(hex))
}
