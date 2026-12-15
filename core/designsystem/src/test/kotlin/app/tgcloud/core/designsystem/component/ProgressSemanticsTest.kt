package app.tgcloud.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Test

internal class ProgressSemanticsTest {
    @Test
    fun determinateProgressIncludesRoundedAccessiblePercentage(): Unit {
        assertEquals("Uploading, 65%", progressSemanticsLabel("Uploading", 0.646f))
    }

    @Test
    fun progressIsClampedToValidRange(): Unit {
        assertEquals("Downloading, 0%", progressSemanticsLabel("Downloading", -0.2f))
        assertEquals("Downloading, 100%", progressSemanticsLabel("Downloading", 1.2f))
    }

    @Test
    fun unknownOrNonFiniteProgressKeepsAUsefulLabel(): Unit {
        assertEquals("Connecting", progressSemanticsLabel("Connecting", null))
        assertEquals("Connecting", progressSemanticsLabel("Connecting", Float.NaN))
        assertEquals("Connecting", progressSemanticsLabel("Connecting", Float.POSITIVE_INFINITY))
    }
}
