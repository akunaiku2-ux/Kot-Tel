package app.tgcloud.core.stream.algorithm

public data class PrefetchWindow(
    val start: Long,
    val length: Long,
)

/** Bounded prefetch: at most 2 seconds ahead, 256 KiB–4 MiB per request; larger seeks restart small. */
public object PrefetchPlanner {
    public fun next(
        position: Long,
        fileSize: Long,
        bytesPerSecond: Long,
        seekDistance: Long,
    ): PrefetchWindow? {
        if (position < 0L || fileSize <= position) return null
        val boundedRate = bytesPerSecond.coerceAtLeast(0L)
        val lookahead = if (boundedRate > MAX_BYTES / LOOKAHEAD_SECONDS) MAX_BYTES else boundedRate * LOOKAHEAD_SECONDS
        val base = if (seekDistance > MIN_BYTES) MIN_BYTES else lookahead.coerceIn(MIN_BYTES, MAX_BYTES)
        val remaining = fileSize - position
        return PrefetchWindow(position, minOf(base, remaining))
    }

    private const val LOOKAHEAD_SECONDS = 2L
    private const val MIN_BYTES = 256L * 1024L
    private const val MAX_BYTES = 4L * 1024L * 1024L
}
