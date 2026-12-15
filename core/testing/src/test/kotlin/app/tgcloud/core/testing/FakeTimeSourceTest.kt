package app.tgcloud.core.testing

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

/** Contract test for independent wall and monotonic time. */
public class FakeTimeSourceTest {
    @Test
    public fun wallClockCanMoveBackWithoutMovingMonotonicTime(): Unit {
        val clock = FakeTimeSource(Instant.parse("2026-12-15T12:00:00Z"))
        clock.advanceBy(Duration.ofSeconds(3))
        assertEquals(3_000L, clock.monotonicMillis())
        clock.setWallTime(Instant.parse("2026-12-15T11:00:00Z"))
        assertEquals(3_000L, clock.monotonicMillis())
        assertEquals(Instant.parse("2026-12-15T11:00:00Z"), clock.wallTime())
    }
}
