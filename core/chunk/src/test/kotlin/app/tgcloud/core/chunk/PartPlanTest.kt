package app.tgcloud.core.chunk

import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.PartIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plaintext planning is independent of transport and encoded-size policy. */
public class PartPlanTest {
    @Test
    public fun plansEmptyExactAndPartialFiles() {
        assertEquals(emptyList<PartPlan>(), planPlaintextParts(0L, 4L).toList())
        assertEquals(listOf(PartPlan(PartIndex(0), ByteRange(0L, 4L))), planPlaintextParts(4L, 4L).toList())
        assertEquals(
            listOf(
                PartPlan(PartIndex(0), ByteRange(0L, 4L)),
                PartPlan(PartIndex(1), ByteRange(4L, 4L)),
                PartPlan(PartIndex(2), ByteRange(8L, 1L)),
            ),
            planPlaintextParts(9L, 4L).toList(),
        )
    }

    @Test
    public fun exhaustivelyCoversSmallFiles() {
        for (size in 0L..30L) {
            for (limit in 1L..10L) {
                val parts = planPlaintextParts(size, limit).toList()
                val covered = parts.flatMap {
                    (it.plaintextRange.offsetBytes until it.plaintextRange.endExclusiveBytes).toList()
                }
                assertEquals((0L until size).toList(), covered)
                assertEquals(parts.indices.toList(), parts.map { it.index.value })
                assertTrue(parts.all { it.plaintextRange.lengthBytes in 1L..limit })
            }
        }
    }

    @Test
    public fun validatesOverflowAndSupportsLazyLargePlans() {
        assertThrows(IllegalArgumentException::class.java) { planPlaintextParts(-1L, 1L) }
        assertThrows(IllegalArgumentException::class.java) { planPlaintextParts(0L, 0L) }
        assertThrows(IllegalArgumentException::class.java) { planPlaintextParts(Int.MAX_VALUE.toLong() + 2L, 1L) }
        assertEquals(
            listOf(PartPlan(PartIndex(0), ByteRange(0L, 1L))),
            planPlaintextParts(Int.MAX_VALUE.toLong() + 1L, 1L).take(1).toList(),
        )
        val size = Long.MAX_VALUE
        val limit = size / 2L + 1L
        assertEquals(
            listOf(
                PartPlan(PartIndex(0), ByteRange(0L, limit)),
                PartPlan(PartIndex(1), ByteRange(limit, size - limit)),
            ),
            planPlaintextParts(size, limit).toList(),
        )
    }
}
