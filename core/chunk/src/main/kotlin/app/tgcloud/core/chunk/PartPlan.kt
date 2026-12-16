package app.tgcloud.core.chunk

import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.PartIndex

/** A non-empty part's index and half-open plaintext range within a file. */
public data class PartPlan(public val index: PartIndex, public val plaintextRange: ByteRange) {
    init {
        require(plaintextRange.lengthBytes > 0L) { "Planned parts must contain at least one byte." }
    }
}

/**
 * Lazily plans contiguous plaintext parts, with the last part no larger than [maxPartSizeBytes].
 * Empty files produce no parts. This does not account for encrypted framing or Telegram size limits;
 * callers must choose a plaintext bound compatible with the selected codec and transport.
 */
public fun planPlaintextParts(fileSizeBytes: Long, maxPartSizeBytes: Long): Sequence<PartPlan> {
    require(fileSizeBytes >= 0L) { "File size must not be negative." }
    require(maxPartSizeBytes > 0L) { "Maximum part size must be positive." }
    val partCount = fileSizeBytes / maxPartSizeBytes + if (fileSizeBytes % maxPartSizeBytes == 0L) 0L else 1L
    require(partCount <= Int.MAX_VALUE.toLong() + 1L) { "Part count exceeds the supported index range." }

    return sequence {
        var offset = 0L
        var index = 0L
        while (offset < fileSizeBytes) {
            val size = minOf(maxPartSizeBytes, fileSizeBytes - offset)
            yield(PartPlan(PartIndex(index.toInt()), ByteRange(offset, size)))
            offset += size
            index++
        }
    }
}
