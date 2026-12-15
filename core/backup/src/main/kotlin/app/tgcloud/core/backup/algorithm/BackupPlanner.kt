package app.tgcloud.core.backup.algorithm

public data class FileFingerprint(
    val sizeBytes: Long,
    val modifiedAtMillis: Long,
    val sha256: String,
)

public enum class ChangeKind { ADDED, CHANGED, UNCHANGED }

public fun interface GlobMatcher {
    public fun matches(
        path: String,
        pattern: String,
    ): Boolean
}

/** Path glob matcher: *, ** and ?; path separators are normalized before matching. */
public object SimpleGlobMatcher : GlobMatcher {
    override fun matches(
        path: String,
        pattern: String,
    ): Boolean {
        val normalizedPath = path.replace('\\', '/').trimStart('/')
        val normalizedPattern = pattern.replace('\\', '/').trimStart('/')
        if (normalizedPattern.isEmpty()) return false
        val regex =
            buildString {
                append('^')
                var index = 0
                while (index < normalizedPattern.length) {
                    when (val char = normalizedPattern[index]) {
                        '*' -> {
                            val double = index + 1 < normalizedPattern.length && normalizedPattern[index + 1] == '*'
                            if (double) {
                                val followedBySlash =
                                    index + 2 < normalizedPattern.length && normalizedPattern[index + 2] == '/'
                                if (followedBySlash) {
                                    append("(?:.*/)?")
                                    index += 2
                                } else {
                                    append(".*")
                                    index++
                                }
                            } else {
                                append("[^/]*")
                            }
                        }

                        '?' -> {
                            append("[^/]")
                        }

                        '.', '(', ')', '[', ']', '{', '}', '+', '^', '$', '|', '\\' -> {
                            append('\\').append(char)
                        }

                        else -> {
                            append(char)
                        }
                    }
                    index++
                }
                append('$')
            }
        return Regex(regex).matches(normalizedPath)
    }
}

public object BackupPlanner {
    public fun classify(
        previous: FileFingerprint?,
        current: FileFingerprint,
    ): ChangeKind =
        when {
            previous == null -> ChangeKind.ADDED
            previous == current -> ChangeKind.UNCHANGED
            else -> ChangeKind.CHANGED
        }

    public fun isIncluded(
        path: String,
        includes: List<String>,
        excludes: List<String>,
    ): Boolean {
        val included = includes.isEmpty() || includes.any { SimpleGlobMatcher.matches(path, it) }
        return included && excludes.none { SimpleGlobMatcher.matches(path, it) }
    }

    /** Paths retained in the local backup index after a complete source scan. */
    public fun missingPaths(
        previousPaths: Collection<String>,
        presentPaths: Collection<String>,
    ): List<String> {
        val present = presentPaths.toHashSet()
        return previousPaths.filterNot(present::contains).distinct().sorted()
    }
}

public data class VersionRecord(
    val id: String,
    val createdAtMillis: Long,
)

public object RetentionPlanner {
    public fun expired(
        records: List<VersionRecord>,
        keep: Int,
    ): List<String> {
        val sortedOldestFirst = records.sortedWith(compareBy<VersionRecord> { it.createdAtMillis }.thenBy { it.id })
        val expiredCount = (records.size - keep.coerceAtLeast(0)).coerceAtLeast(0)
        return sortedOldestFirst.take(expiredCount).map { it.id }
    }
}
