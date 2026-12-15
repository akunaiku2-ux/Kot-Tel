package app.tgcloud.core.testing

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.common.throwIfCancellationRequested

/** In-memory source for tests only; input and returned arrays are copied. */
public class FakeByteSource(bytes: ByteArray) : RandomAccessByteSource {
    private val content: ByteArray = bytes.copyOf()

    override val sizeBytes: Long
        get() = content.size.toLong()

    override suspend fun readAt(
        offsetBytes: Long,
        requestedBytes: Int,
        cancellation: CancellationSignal,
    ): ByteArray {
        cancellation.throwIfCancellationRequested()
        require(offsetBytes >= 0L) { "Read offset must not be negative." }
        require(requestedBytes >= 0) { "Requested byte count must not be negative." }
        if (requestedBytes == 0 || offsetBytes >= content.size.toLong()) return ByteArray(0)

        val start = offsetBytes.toInt()
        val end = start + minOf(requestedBytes, content.size - start)
        return content.copyOfRange(start, end)
    }

    override fun close(): Unit = Unit
}
