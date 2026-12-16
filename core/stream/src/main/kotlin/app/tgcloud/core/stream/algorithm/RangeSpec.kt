package app.tgcloud.core.stream.algorithm

public sealed interface RangeResult {
    public data class Valid(
        val start: Long,
        val endInclusive: Long,
    ) : RangeResult

    public data object Unsatisfiable : RangeResult

    public data object Ignore : RangeResult
}

/** RFC-style single byte range parser; multi-range is ignored, never mis-served as partial. */
public object RangeSpec {
    public fun parse(
        header: String?,
        size: Long,
    ): RangeResult {
        if (size < 0L) return RangeResult.Unsatisfiable
        if (header.isNullOrBlank()) return RangeResult.Ignore
        val value = header.trim()
        if (!value.startsWith("bytes=", ignoreCase = true)) return RangeResult.Ignore
        val spec = value.substringAfter('=').trim()
        if (spec.isEmpty() || ',' in spec) return RangeResult.Ignore
        val dash = spec.indexOf('-')
        if (dash < 0 || dash != spec.lastIndexOf('-')) return RangeResult.Ignore
        val left = spec.substring(0, dash).trim()
        val right = spec.substring(dash + 1).trim()
        if (left.isEmpty()) {
            val suffix = right.toLongOrNull() ?: return RangeResult.Ignore
            if (suffix <= 0L || size == 0L) return RangeResult.Unsatisfiable
            return RangeResult.Valid((size - suffix.coerceAtMost(size)).coerceAtLeast(0L), size - 1L)
        }
        val start = left.toLongOrNull() ?: return RangeResult.Ignore
        if (start < 0L || start >= size) return RangeResult.Unsatisfiable
        val end = if (right.isEmpty()) size - 1L else right.toLongOrNull() ?: return RangeResult.Ignore
        if (end < start) return RangeResult.Unsatisfiable
        return RangeResult.Valid(start, end.coerceAtMost(size - 1L))
    }
}
