package app.tgcloud.core.stream.algorithm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

public class RangeAlgorithmsTest {
    @Test public fun parsesClosedOpenAndSuffixRanges() {
        assertEquals(RangeResult.Valid(2L, 4L), RangeSpec.parse("bytes=2-4", 10L))
        assertEquals(RangeResult.Valid(8L, 9L), RangeSpec.parse("bytes=8-", 10L))
        assertEquals(RangeResult.Valid(7L, 9L), RangeSpec.parse("bytes=-3", 10L))
        assertEquals(RangeResult.Unsatisfiable, RangeSpec.parse("bytes=10-", 10L))
    }

    @Test public fun rangeParserClampsEndAndIgnoresMultiRanges() {
        assertEquals(RangeResult.Valid(8L, 9L), RangeSpec.parse("bytes=8-99", 10L))
        assertEquals(RangeResult.Ignore, RangeSpec.parse("bytes=0-1,4-5", 10L))
        assertEquals(RangeResult.Ignore, RangeSpec.parse("items=0-1", 10L))
    }

    @Test public fun emptyFileHasNoSatisfiableByteRange() {
        assertEquals(RangeResult.Ignore, RangeSpec.parse(null, 0L))
        assertEquals(RangeResult.Unsatisfiable, RangeSpec.parse("bytes=0-", 0L))
        assertEquals(RangeResult.Unsatisfiable, RangeSpec.parse("bytes=-1", 0L))
    }

    @Test public fun mapsAcrossEmptyAndNonEmptyPartsWithoutGaps() {
        val result = PartRangeMapper.map(listOf(4L, 0L, 5L, 3L), 2L, 10L) as MappingResult.Mapped
        assertEquals(listOf(0, 2, 3), result.slices.map { it.partIndex })
        assertEquals(9L, result.slices.sumOf { it.length })
        assertEquals(2L, result.slices.first().partOffset)
        assertEquals(0L, result.slices.last().partOffset)
    }

    @Test public fun randomizedRangesCoverEveryRequestedByteExactlyOnce() {
        val parts = listOf(11L, 7L, 0L, 19L, 23L)
        val total = parts.sum()
        for (start in 0 until total) {
            for (end in start until total) {
                val mapped = PartRangeMapper.map(parts, start, end) as MappingResult.Mapped
                assertEquals(end - start + 1L, mapped.slices.sumOf { it.length })
                var expected = start
                mapped.slices.forEach { slice ->
                    assertEquals(expected, slice.fileOffset)
                    expected += slice.length
                }
                assertEquals(end + 1L, expected)
            }
        }
    }

    @Test public fun chunkMapperExpandsToWholeAuthenticatedRecords() {
        val result = ChunkRangeMapper.map(3, 9, 10, 4, 16, 8) as ChunkMappingResult.Mapped
        assertEquals(listOf(0L, 1L, 2L), result.chunks.map { it.chunkIndex })
        assertEquals(listOf(8L, 28L, 48L), result.chunks.map { it.cipherOffset })
        assertEquals(listOf(3L, 0L, 0L), result.chunks.map { it.plainChunkOffset })
        assertEquals(7L, result.chunks.sumOf { it.requestedPlainLength })
    }

    @Test public fun chunkMapperHandlesLargestValidInclusiveOffset() {
        val lastByte = Long.MAX_VALUE - 1L
        val result =
            ChunkRangeMapper.map(lastByte, lastByte, Long.MAX_VALUE, Long.MAX_VALUE, 0L)
                as ChunkMappingResult.Mapped

        assertEquals(1, result.chunks.size)
        assertEquals(Long.MAX_VALUE, result.chunks.single().cipherLength)
        assertEquals(lastByte, result.chunks.single().plainChunkOffset)
        assertEquals(1L, result.chunks.single().requestedPlainLength)
    }

    @Test public fun chunkMapperRejectsCipherStrideOverflow() {
        assertEquals(
            ChunkMappingResult.InvalidLayout,
            ChunkRangeMapper.map(0L, 0L, 2L, Long.MAX_VALUE, 1L),
        )
    }

    @Test public fun prefetchIsBoundedAndSeekStartsSmall() {
        val fast = PrefetchPlanner.next(0, 20_000_000, 10_000_000, 0)!!
        assertTrue(fast.length <= 4L * 1024L * 1024L)
        val afterSeek = PrefetchPlanner.next(9_000_000, 20_000_000, 8_000_000, 1_000_000)!!
        assertEquals(256L * 1024L, afterSeek.length)
    }
}
