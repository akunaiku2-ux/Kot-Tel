package app.tgcloud.core.chunk

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.NeverCancelled
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.Sha256Digest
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

/** SHA-256 vectors and hostile source behavior; this is not an encryption test. */
public class PlaintextSha256Test {
    @Test
    public fun hashesKnownVectorsAndDoesNotCloseTheSource() {
        val source = TestSource("xabcx".toByteArray())
        assertEquals(
            Sha256Digest("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"),
            runImmediate { sha256PlaintextRange(source, ByteRange(1L, 3L), NeverCancelled) },
        )
        assertEquals(
            Sha256Digest("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"),
            runImmediate { sha256PlaintextRange(source, ByteRange(5L, 0L), NeverCancelled) },
        )
        assertFalse(source.closed)
    }

    @Test
    public fun supportsShortReadsAndUsesBoundedRequests() {
        val bytes = ByteArray(150_000) { (it % 251).toByte() }
        val source = TestSource(bytes, maxRead = 997)
        val expected = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        assertEquals(
            Sha256Digest(expected),
            runImmediate { sha256PlaintextRange(source, ByteRange(0L, bytes.size.toLong()), NeverCancelled) },
        )
        assertTrue(source.reads > 1)
        assertTrue(source.largestRequest <= 65_536)
    }

    @Test
    public fun rejectsOutOfBoundsPrematureEofAndOversizedResponses() {
        val source = TestSource(byteArrayOf(1, 2, 3))
        assertThrows(IllegalArgumentException::class.java) {
            runImmediate { sha256PlaintextRange(source, ByteRange(2L, 2L), NeverCancelled) }
        }
        val eof = TestSource(byteArrayOf(1, 2, 3), earlyEof = true)
        assertThrows(IllegalStateException::class.java) {
            runImmediate { sha256PlaintextRange(eof, ByteRange(0L, 3L), NeverCancelled) }
        }
        val oversized = TestSource(byteArrayOf(1, 2, 3), oversized = true)
        assertThrows(IllegalStateException::class.java) {
            runImmediate { sha256PlaintextRange(oversized, ByteRange(0L, 3L), NeverCancelled) }
        }
    }

    @Test
    public fun honorsCancellationBeforeAndBetweenReads() {
        val source = TestSource(byteArrayOf(1, 2, 3), maxRead = 1)
        assertThrows(CancellationException::class.java) {
            runImmediate { sha256PlaintextRange(source, ByteRange(0L, 3L), CancellationSignal { true }) }
        }
        assertEquals(0, source.reads)
        assertThrows(CancellationException::class.java) {
            runImmediate { sha256PlaintextRange(source, ByteRange(0L, 3L), CancellationSignal { source.reads >= 1 }) }
        }
        assertEquals(1, source.reads)
    }

    private class TestSource(
        private val bytes: ByteArray,
        private val maxRead: Int = Int.MAX_VALUE,
        private val earlyEof: Boolean = false,
        private val oversized: Boolean = false,
    ) : RandomAccessByteSource {
        var reads: Int = 0
        var largestRequest: Int = 0
        var closed: Boolean = false
        override val sizeBytes: Long = bytes.size.toLong()

        override suspend fun readAt(
            offsetBytes: Long,
            requestedBytes: Int,
            cancellation: CancellationSignal,
        ): ByteArray {
            reads++
            largestRequest = maxOf(largestRequest, requestedBytes)
            if (earlyEof) return byteArrayOf()
            if (oversized) return ByteArray(requestedBytes + 1)
            val count = minOf(maxRead, requestedBytes, bytes.size - offsetBytes.toInt())
            return bytes.copyOfRange(offsetBytes.toInt(), offsetBytes.toInt() + count)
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
