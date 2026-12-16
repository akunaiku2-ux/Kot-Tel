package app.tgcloud.core.chunk

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.common.requireWithin
import app.tgcloud.core.common.throwIfCancellationRequested
import app.tgcloud.core.model.ByteRange

/**
 * A bounded view of a caller-owned source. Closing the view does not close the underlying source.
 * The caller must keep that source open and its contents stable for the view's lifetime. Closing the view
 * prevents new reads but does not cancel an already-running read; use [CancellationSignal] for cancellation.
 * This view does not authenticate or encrypt its bytes.
 */
public class BorrowedByteSlice(private val source: RandomAccessByteSource, private val range: ByteRange) :
    RandomAccessByteSource {
    @Volatile
    private var closed: Boolean = false

    init {
        range.requireWithin(source.sizeBytes)
    }

    override val sizeBytes: Long = range.lengthBytes

    override suspend fun readAt(offsetBytes: Long, requestedBytes: Int, cancellation: CancellationSignal): ByteArray {
        cancellation.throwIfCancellationRequested()
        require(offsetBytes >= 0L) { "Read offset must not be negative." }
        require(requestedBytes >= 0) { "Requested byte count must not be negative." }
        check(!closed) { "Byte slice is closed." }
        if (requestedBytes == 0 || offsetBytes >= sizeBytes) return ByteArray(0)

        val boundedCount = minOf(requestedBytes.toLong(), sizeBytes - offsetBytes).toInt()
        val bytes = source.readAt(range.offsetBytes + offsetBytes, boundedCount, cancellation)
        cancellation.throwIfCancellationRequested()
        check(bytes.size <= boundedCount) { "Underlying source returned more bytes than requested." }
        check(bytes.isNotEmpty()) { "Underlying source reached EOF before the end of the slice." }
        return bytes
    }

    override fun close() {
        closed = true
    }
}
