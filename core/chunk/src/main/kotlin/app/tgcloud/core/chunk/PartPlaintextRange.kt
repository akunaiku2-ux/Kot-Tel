package app.tgcloud.core.chunk

import app.tgcloud.core.common.requireWithin
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.PartIndex

/** A non-empty plaintext range relative to one part, not an encoded or Telegram byte range. */
public data class PartPlaintextRange(public val partIndex: PartIndex, public val range: ByteRange) {
    init {
        require(range.lengthBytes > 0L) { "A mapped part range must not be empty." }
    }
}

/**
 * Splits a half-open file plaintext range into ordered, non-empty part-local plaintext ranges.
 * An empty range within the file, including at EOF, maps to an empty list. This does not map
 * encrypted frame boundaries or authorize returning unauthenticated plaintext.
 */
public fun ChunkManifest.mapPlaintextRange(range: ByteRange): List<PartPlaintextRange> {
    // Snapshot and revalidate: callers may have supplied a mutable list to the manifest.
    val snapshot = copy(parts = parts.toList())
    range.requireWithin(snapshot.plaintextSizeBytes)
    if (range.lengthBytes == 0L) return emptyList()

    val result = mutableListOf<PartPlaintextRange>()
    for (part in snapshot.parts) {
        val partStart = part.plaintextOffsetBytes
        val partEnd = partStart + part.identity.plaintextSizeBytes
        if (partStart >= range.endExclusiveBytes) break
        if (partEnd > range.offsetBytes) {
            val start = maxOf(range.offsetBytes, partStart)
            val end = minOf(range.endExclusiveBytes, partEnd)
            result.add(PartPlaintextRange(part.identity.key.partIndex, ByteRange(start - partStart, end - start)))
        }
    }
    return result
}
