package app.tgcloud.core.stream.algorithm

public data class PartSlice(
    val partIndex: Int,
    val partOffset: Long,
    val length: Long,
    val fileOffset: Long,
)

public sealed interface MappingResult {
    public data class Mapped(
        val slices: List<PartSlice>,
    ) : MappingResult

    public data object InvalidManifest : MappingResult

    public data object Unsatisfiable : MappingResult
}

/** Maps inclusive file byte ranges to ordered, gap-free part slices. */
public object PartRangeMapper {
    public fun map(
        partSizes: List<Long>,
        start: Long,
        endInclusive: Long,
    ): MappingResult {
        if (partSizes.any { it < 0L }) return MappingResult.InvalidManifest
        var total = 0L
        val prefix = ArrayList<Long>(partSizes.size + 1)
        prefix += 0L
        for (size in partSizes) {
            total =
                try {
                    Math.addExact(total, size)
                } catch (_: ArithmeticException) {
                    return MappingResult.InvalidManifest
                }
            prefix += total
        }
        if (start < 0L || endInclusive < start || endInclusive >= total) return MappingResult.Unsatisfiable
        val slices = ArrayList<PartSlice>()
        var position = start
        while (position <= endInclusive) {
            val index = upperBound(prefix, position) - 1
            if (index !in partSizes.indices) return MappingResult.InvalidManifest
            val partStart = prefix[index]
            val partEnd = prefix[index + 1]
            if (partEnd <= position) return MappingResult.InvalidManifest
            val amount = minOf(endInclusive - position + 1L, partEnd - position)
            slices += PartSlice(index, position - partStart, amount, position)
            position += amount
        }
        return MappingResult.Mapped(slices)
    }

    private fun upperBound(
        values: List<Long>,
        target: Long,
    ): Int {
        var low = 0
        var high = values.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (values[mid] <= target) low = mid + 1 else high = mid
        }
        return low
    }
}
