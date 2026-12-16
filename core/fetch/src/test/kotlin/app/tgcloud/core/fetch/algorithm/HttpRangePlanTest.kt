package app.tgcloud.core.fetch.algorithm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

public class HttpRangePlanTest {
    @Test public fun capsRemoteRangesAndSanitizesNames() {
        assertEquals(HttpRangePlan(5, 10), HttpRangePlanner.plan(5, 50, 15, 10))
        assertNull(HttpRangePlanner.plan(-1, null, null, 50))
        assertEquals("bad_name_.mp4", safeFileName("../bad:name?.mp4", "fallback"))
    }
}
