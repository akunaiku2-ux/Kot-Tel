package app.tgcloud.core.cache.algorithm

public data class CacheEntry(
    val key: String,
    val sizeBytes: Long,
    val lastAccessMillis: Long,
    val activeReaders: Int = 0,
)

public data class EvictionPlan(
    val removedKeys: List<String>,
    val remainingBytes: Long,
)

/** Pure LRU bookkeeping. Active readers are never eligible for eviction. */
public class LruIndex(
    initial: Collection<CacheEntry> = emptyList(),
) {
    private val entries: LinkedHashMap<String, CacheEntry> = LinkedHashMap()

    init {
        initial
            .filter { it.key.isNotBlank() && it.sizeBytes >= 0L && it.activeReaders >= 0 }
            .sortedBy { it.lastAccessMillis }
            .forEach { entries[it.key] = it }
    }

    public fun snapshot(): List<CacheEntry> = entries.values.toList()

    public fun totalBytes(): Long =
        entries.values.fold(0L) { total, entry ->
            if (Long.MAX_VALUE - total < entry.sizeBytes) Long.MAX_VALUE else total + entry.sizeBytes
        }

    public fun access(
        key: String,
        nowMillis: Long,
    ): CacheEntry? {
        val entry = entries.remove(key) ?: return null
        val touched = entry.copy(lastAccessMillis = nowMillis)
        entries[key] = touched
        return touched
    }

    public fun put(entry: CacheEntry): Boolean {
        if (entry.key.isBlank() || entry.sizeBytes < 0L || entry.activeReaders < 0) return false
        val previous = entries[entry.key]
        if (previous?.activeReaders?.let { it > 0 && it != entry.activeReaders } == true) return false
        entries.remove(entry.key)
        entries[entry.key] = entry
        return true
    }

    public fun acquire(key: String): Boolean {
        val entry = entries[key] ?: return false
        entries[key] = entry.copy(activeReaders = entry.activeReaders + 1)
        return true
    }

    public fun release(key: String): Boolean {
        val entry = entries[key] ?: return false
        if (entry.activeReaders == 0) return false
        entries[key] = entry.copy(activeReaders = entry.activeReaders - 1)
        return true
    }

    public fun planEviction(maxBytes: Long): EvictionPlan {
        val safeLimit = maxBytes.coerceAtLeast(0L)
        var total = totalBytes()
        val removed = ArrayList<String>()
        if (total <= safeLimit) return EvictionPlan(removed, total)
        for ((key, entry) in entries.toMap()) {
            if (total <= safeLimit) break
            if (entry.activeReaders > 0) continue
            entries.remove(key)
            removed += key
            total = if (entry.sizeBytes > total) 0L else total - entry.sizeBytes
        }
        return EvictionPlan(removed, total)
    }
}
