package app.tgcloud.core.stream.algorithm

public data class CipherChunkSlice(
    val chunkIndex: Long,
    val cipherOffset: Long,
    val cipherLength: Long,
    val plainChunkOffset: Long,
    val requestedPlainLength: Long,
)

public sealed interface ChunkMappingResult {
    public data class Mapped(
        val chunks: List<CipherChunkSlice>,
    ) : ChunkMappingResult

    public data object InvalidLayout : ChunkMappingResult

    public data object Unsatisfiable : ChunkMappingResult
}

/**
 * Expands a plaintext range to authenticated records. Parameters are supplied by the future
 * ChunkCodec contract; this does not assume Telegram's encrypted layout or any wire format.
 */
public object ChunkRangeMapper {
    public fun map(
        start: Long,
        endInclusive: Long,
        totalPlainBytes: Long,
        plainChunkBytes: Long,
        perRecordOverhead: Long,
        headerBytes: Long = 0L,
    ): ChunkMappingResult {
        if (totalPlainBytes < 0L || plainChunkBytes <= 0L || perRecordOverhead < 0L || headerBytes < 0L) {
            return ChunkMappingResult.InvalidLayout
        }
        if (start < 0L || endInclusive < start ||
            endInclusive >= totalPlainBytes
        ) {
            return ChunkMappingResult.Unsatisfiable
        }
        val first = start / plainChunkBytes
        val last = endInclusive / plainChunkBytes
        val stride =
            try {
                Math.addExact(plainChunkBytes, perRecordOverhead)
            } catch (_: ArithmeticException) {
                return ChunkMappingResult.InvalidLayout
            }
        val chunks = ArrayList<CipherChunkSlice>()
        var index = first
        while (index <= last) {
            val plainBase =
                try {
                    Math.multiplyExact(index, plainChunkBytes)
                } catch (_: ArithmeticException) {
                    return ChunkMappingResult.InvalidLayout
                }
            val chunkPlainSize = minOf(plainChunkBytes, totalPlainBytes - plainBase)
            val cipherOffset =
                try {
                    Math.addExact(headerBytes, Math.multiplyExact(index, stride))
                } catch (_: ArithmeticException) {
                    return ChunkMappingResult.InvalidLayout
                }
            val intersectionStart = maxOf(start, plainBase)
            val intersectionEnd = minOf(endInclusive + 1L, plainBase + chunkPlainSize)
            chunks +=
                CipherChunkSlice(
                    chunkIndex = index,
                    cipherOffset = cipherOffset,
                    cipherLength = chunkPlainSize + perRecordOverhead,
                    plainChunkOffset = intersectionStart - plainBase,
                    requestedPlainLength = intersectionEnd - intersectionStart,
                )
            index++
        }
        return ChunkMappingResult.Mapped(chunks)
    }
}
