package app.tgcloud.core.chunk

import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.PartIndex
import app.tgcloud.core.model.PartKey
import app.tgcloud.core.model.Sha256Digest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Tests plaintext mapping only; these do not test encryption or Telegram range reads. */
public class PlaintextRangeMappingTest {
    @Test
    public fun mapsAcrossPartBoundariesAndSupportsEmptyEof(): Unit {
        val manifest = manifest(listOf(3L, 4L, 2L))
        assertEquals(
            listOf(
                PartPlaintextRange(PartIndex(0), ByteRange(2L, 1L)),
                PartPlaintextRange(PartIndex(1), ByteRange(0L, 4L)),
                PartPlaintextRange(PartIndex(2), ByteRange(0L, 1L)),
            ),
            manifest.mapPlaintextRange(ByteRange(2L, 6L)),
        )
        assertEquals(
            listOf(PartPlaintextRange(PartIndex(1), ByteRange(0L, 4L))),
            manifest.mapPlaintextRange(ByteRange(3L, 4L)),
        )
        assertEquals(emptyList<PartPlaintextRange>(), manifest.mapPlaintextRange(ByteRange(9L, 0L)))
        assertThrows(IllegalArgumentException::class.java) { manifest.mapPlaintextRange(ByteRange(9L, 1L)) }
        assertThrows(IllegalArgumentException::class.java) { manifest.mapPlaintextRange(ByteRange(10L, 0L)) }
    }

    @Test
    public fun exhaustiveSmallRangesReconstructRequestedOffsets(): Unit {
        val sizes = listOf(3L, 4L, 2L)
        val manifest = manifest(sizes)
        for (start in 0L..9L) {
            for (end in start..9L) {
                val mapped = manifest.mapPlaintextRange(ByteRange(start, end - start))
                val offsets = mapped.flatMap { mappedPart ->
                    val partOffset = sizes.take(mappedPart.partIndex.value).sum()
                    (mappedPart.range.offsetBytes until mappedPart.range.endExclusiveBytes).map { it + partOffset }
                }
                assertEquals((start until end).toList(), offsets)
            }
        }
    }

    @Test
    public fun handlesLongBoundaryAndEmptyFiles(): Unit {
        val large = manifest(listOf(Long.MAX_VALUE - 1, 1L))
        assertEquals(
            listOf(PartPlaintextRange(PartIndex(1), ByteRange(0L, 1L))),
            large.mapPlaintextRange(ByteRange(Long.MAX_VALUE - 1, 1L)),
        )
        assertEquals(emptyList<PartPlaintextRange>(), manifest(emptyList()).mapPlaintextRange(ByteRange(0L, 0L)))
    }

    @Test
    public fun rejectsManifestPartsMutatedAfterConstruction(): Unit {
        val layouts = manifest(listOf(1L)).parts.toMutableList()
        val manifest = manifest(listOf(1L)).copy(parts = layouts)
        layouts.clear()
        assertThrows(IllegalArgumentException::class.java) { manifest.mapPlaintextRange(ByteRange(0L, 1L)) }
    }

    private fun manifest(sizes: List<Long>): ChunkManifest {
        val fileId = FileId("file")
        val digest = Sha256Digest("0".repeat(64))
        var offset = 0L
        val parts = sizes.mapIndexed { index, size ->
            val identity = PartIdentity(PartKey(fileId, PartIndex(index)), size, digest, size, digest, "draft")
            ChunkLayout(identity, offset).also { offset += size }
        }
        return ChunkManifest(1, fileId, offset, "draft", parts)
    }
}
