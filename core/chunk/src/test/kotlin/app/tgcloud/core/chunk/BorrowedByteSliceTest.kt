package app.tgcloud.core.chunk

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.NeverCancelled
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.model.ByteRange
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.concurrent.CancellationException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/** Standalone tests for part-local addressing and borrowed source ownership. */
public class BorrowedByteSliceTest {
    @Test
    public fun restrictsReadsAndDoesNotCloseTheParent() {
        val source = TestSource(byteArrayOf(0, 1, 2, 3, 4, 5, 6), maxRead = 2)
        val slice = BorrowedByteSlice(source, ByteRange(2L, 4L))
        assertEquals(4L, slice.sizeBytes)
        assertArrayEquals(byteArrayOf(2, 3), runImmediate { slice.readAt(0L, 9, NeverCancelled) })
        assertArrayEquals(byteArrayOf(4, 5), runImmediate { slice.readAt(2L, 9, NeverCancelled) })
        assertArrayEquals(byteArrayOf(), runImmediate { slice.readAt(4L, 9, NeverCancelled) })
        assertArrayEquals(byteArrayOf(), runImmediate { slice.readAt(Long.MAX_VALUE, 9, NeverCancelled) })
        assertEquals(2, source.reads)
        slice.close()
        slice.close()
        assertFalse(source.closed)
        assertThrows(IllegalStateException::class.java) { runImmediate { slice.readAt(0L, 1, NeverCancelled) } }
        assertArrayEquals(byteArrayOf(0), runImmediate { source.readAt(0L, 1, NeverCancelled) })
    }

    @Test
    public fun rejectsInvalidRangesAndBadSourceBehavior() {
        val source = TestSource(byteArrayOf(1, 2, 3))
        assertThrows(IllegalArgumentException::class.java) { BorrowedByteSlice(source, ByteRange(2L, 2L)) }
        val slice = BorrowedByteSlice(source, ByteRange(0L, 3L))
        assertThrows(IllegalArgumentException::class.java) { runImmediate { slice.readAt(-1L, 1, NeverCancelled) } }
        assertThrows(IllegalArgumentException::class.java) { runImmediate { slice.readAt(0L, -1, NeverCancelled) } }
        val eof = BorrowedByteSlice(TestSource(byteArrayOf(1), earlyEof = true), ByteRange(0L, 1L))
        assertThrows(IllegalStateException::class.java) { runImmediate { eof.readAt(0L, 1, NeverCancelled) } }
        val oversized = BorrowedByteSlice(TestSource(byteArrayOf(1), oversized = true), ByteRange(0L, 1L))
        assertThrows(IllegalStateException::class.java) { runImmediate { oversized.readAt(0L, 1, NeverCancelled) } }
    }

    @Test
    public fun cancellationIsCheckedBeforeAndAfterTheBorrowedRead() {
        val source = TestSource(byteArrayOf(1, 2))
        val slice = BorrowedByteSlice(source, ByteRange(0L, 2L))
        assertThrows(CancellationException::class.java) {
            runImmediate { slice.readAt(0L, 1, CancellationSignal { true }) }
        }
        assertEquals(0, source.reads)
        assertThrows(CancellationException::class.java) {
            runImmediate { slice.readAt(0L, 1, CancellationSignal { source.reads > 0 }) }
        }
        assertEquals(1, source.reads)
    }

    @Test
    public fun worksAtLongBoundaryWithoutOverflow() {
        val source = object : RandomAccessByteSource {
            override val sizeBytes: Long = Long.MAX_VALUE
            override suspend fun readAt(
                offsetBytes: Long,
                requestedBytes: Int,
                cancellation: CancellationSignal,
            ): ByteArray {
                assertEquals(Long.MAX_VALUE - 1L, offsetBytes)
                assertEquals(1, requestedBytes)
                return byteArrayOf(42)
            }

            override fun close() = Unit
        }
        val slice = BorrowedByteSlice(source, ByteRange(Long.MAX_VALUE - 2L, 2L))
        assertArrayEquals(byteArrayOf(42), runImmediate { slice.readAt(1L, Int.MAX_VALUE, NeverCancelled) })
        assertArrayEquals(byteArrayOf(), runImmediate { slice.readAt(2L, 1, NeverCancelled) })
    }

    @Test
    public fun plannedSlicesCanBeHashedWithoutCopyingTheWholeSource() {
        val bytes = "abcdefgh".toByteArray()
        val source = TestSource(bytes, maxRead = 2)
        val parts = planPlaintextParts(bytes.size.toLong(), 3L).toList()
        val actual = parts.map { part ->
            val slice = BorrowedByteSlice(source, part.plaintextRange)
            try {
                runImmediate { sha256PlaintextRange(slice, ByteRange(0L, slice.sizeBytes), NeverCancelled) }.hex
            } finally {
                slice.close()
            }
        }
        val expected = listOf("abc", "def", "gh").map { text ->
            MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }
        assertEquals(expected, actual)
        assertTrue(source.reads > parts.size)
        assertFalse(source.closed)
    }

    private class TestSource(
        private val content: ByteArray,
        private val maxRead: Int = Int.MAX_VALUE,
        private val earlyEof: Boolean = false,
        private val oversized: Boolean = false,
    ) : RandomAccessByteSource {
        var reads: Int = 0
        var closed: Boolean = false
        override val sizeBytes: Long = content.size.toLong()

        override suspend fun readAt(
            offsetBytes: Long,
            requestedBytes: Int,
            cancellation: CancellationSignal,
        ): ByteArray {
            reads++
            if (earlyEof) return byteArrayOf()
            if (oversized) return ByteArray(requestedBytes + 1)
            val length = minOf(maxRead, requestedBytes, content.size - offsetBytes.toInt())
            return content.copyOfRange(offsetBytes.toInt(), offsetBytes.toInt() + length)
        }

        override fun close() {
            closed = true
        }
    }

    private fun <T> runImmediate(block: suspend () -> T): T {
        var outcome: Result<T>? = null
        block.startCoroutine(object : Continuation<T> {
            override val context = EmptyCoroutineContext

            override fun resumeWith(result: Result<T>) {
                outcome = result
            }
        })
        return checkNotNull(outcome) { "Test source unexpectedly suspended." }.getOrThrow()
    }
}
