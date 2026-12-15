package app.tgcloud.core.testing

import app.tgcloud.core.common.TimeSource
import java.time.Duration
import java.time.Instant

/** Deterministic test clock. Wall time can move independently to model user/device clock changes. */
public class FakeTimeSource(
    initialWallTime: Instant,
    initialMonotonicMillis: Long = 0L,
) : TimeSource {
    private var wallClock: Instant = initialWallTime
    private var elapsedMillis: Long = initialMonotonicMillis

    init {
        require(initialMonotonicMillis >= 0L) { "Initial monotonic time must not be negative." }
    }

    @Synchronized
    override fun wallTime(): Instant = wallClock

    @Synchronized
    override fun monotonicMillis(): Long = elapsedMillis

    @Synchronized
    public fun setWallTime(value: Instant): Unit {
        wallClock = value
    }

    @Synchronized
    public fun advanceBy(duration: Duration): Unit {
        require(!duration.isNegative) { "Fake time cannot advance by a negative duration." }
        wallClock = wallClock.plus(duration)
        elapsedMillis = Math.addExact(elapsedMillis, duration.toMillis())
    }

    @Synchronized
    public fun advanceMonotonicBy(milliseconds: Long): Unit {
        require(milliseconds >= 0L) { "Monotonic time cannot move backwards." }
        elapsedMillis = Math.addExact(elapsedMillis, milliseconds)
    }
}
