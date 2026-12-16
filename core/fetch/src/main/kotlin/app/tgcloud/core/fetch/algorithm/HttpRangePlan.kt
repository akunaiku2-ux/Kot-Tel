package app.tgcloud.core.fetch.algorithm

public data class HttpRangePlan(val offset: Long, val length: Long)

/** Validates a requested remote range and returns a bounded exclusive length. */
public object HttpRangePlanner {
    public fun plan(offset: Long, requestedLength: Long?, totalLength: Long?, maxBytes: Long): HttpRangePlan? {
        if (offset < 0L || maxBytes <= 0L || exceedsTotalLength(offset, totalLength)) return null
        val remaining = totalLength?.minus(offset)
        val length = listOfNotNull(requestedLength, remaining, maxBytes).minOrNull() ?: maxBytes
        if (length < 0L) return null
        return HttpRangePlan(offset, length)
    }
}

private fun exceedsTotalLength(offset: Long, totalLength: Long?): Boolean =
    totalLength?.let { it < 0L || offset > it } ?: false

public fun safeFileName(input: String?, fallback: String): String {
    val candidate =
        input
            .orEmpty()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("""[\u0000-\u001f\u007f]"""), "")
            .replace(Regex("[<>:\"|?*]"), "_")
            .trim()
            .trim('.')
    return candidate.take(180).ifBlank { fallback }
}
