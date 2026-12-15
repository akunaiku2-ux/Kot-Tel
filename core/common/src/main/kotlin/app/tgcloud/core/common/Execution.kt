package app.tgcloud.core.common

import app.tgcloud.core.model.ByteRange
import java.time.Instant
import java.util.concurrent.CancellationException

/** Supplies wall-clock deadlines and monotonic elapsed time without binding callers to Android APIs. */
public interface TimeSource {
    public fun wallTime(): Instant

    /** Monotonic milliseconds; use only for in-process elapsed-time calculations, never persisted deadlines. */
    public fun monotonicMillis(): Long
}

/** Production wall-clock and monotonic-time source. */
public object SystemTimeSource : TimeSource {
    override fun wallTime(): Instant = Instant.now()

    override fun monotonicMillis(): Long = System.nanoTime() / 1_000_000L
}

/** Cooperative cancellation probe for bounded I/O and transform operations. */
public fun interface CancellationSignal {
    public fun isCancellationRequested(): Boolean
}

/** Cancellation signal used by deterministic tests and non-cancellable short work. */
public object NeverCancelled : CancellationSignal {
    override fun isCancellationRequested(): Boolean = false
}

public fun CancellationSignal.throwIfCancellationRequested(): Unit {
    if (isCancellationRequested()) {
        throw CancellationException("Operation cancelled.")
    }
}

/**
 * A bounded random-access byte source. Implementations return at most [requestedBytes], return an empty
 * array at EOF, and must check [cancellation] between bounded reads. The caller owns and closes the source.
 */
public interface RandomAccessByteSource : AutoCloseable {
    public val sizeBytes: Long

    public suspend fun readAt(
        offsetBytes: Long,
        requestedBytes: Int,
        cancellation: CancellationSignal,
    ): ByteArray

    override fun close(): Unit
}

/** Validates that a range lies within a source without overflowing Long arithmetic. */
public fun ByteRange.requireWithin(sizeBytes: Long): Unit {
    require(sizeBytes >= 0L) { "Source size must not be negative." }
    require(endExclusiveBytes <= sizeBytes) { "ByteRange extends past the source size." }
}
