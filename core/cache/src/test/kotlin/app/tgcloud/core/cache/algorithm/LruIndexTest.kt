package app.tgcloud.core.cache.algorithm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

public class LruIndexTest {
    @Test public fun evictsLeastRecentButKeepsActiveReader() {
        val index = LruIndex(listOf(CacheEntry("old", 8, 1), CacheEntry("active", 8, 2, 1), CacheEntry("new", 8, 3)))
        val plan = index.planEviction(8)
        assertEquals(listOf("old", "new"), plan.removedKeys)
        assertEquals(8L, plan.remainingBytes)
        assertTrue(index.snapshot().any { it.key == "active" })
    }
}
