package app.tgcloud.core.fetch.algorithm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

public class ContentDispositionFileNameTest {
    @Test
    public fun prefersUtf8ExtendedFilenameAndDecodesPercentBytes() {
        assertEquals(
            "café.mp4",
            ContentDispositionFileName.parse("attachment; filename=legacy.mp4; filename*=UTF-8''caf%C3%A9.mp4"),
        )
    }

    @Test
    public fun preservesSemicolonsAndUnescapesQuotedFilename() {
        assertEquals(
            "clip; \"final\".mp4",
            ContentDispositionFileName.parse("attachment; filename=\"clip; \\\"final\\\".mp4\""),
        )
    }

    @Test
    public fun fallsBackWhenExtendedFilenameIsMalformed() {
        assertEquals(
            "fallback.mp4",
            ContentDispositionFileName.parse("attachment; filename=fallback.mp4; filename*=UTF-8''bad%Q0"),
        )
    }

    @Test
    public fun fallsBackWhenExtendedFilenameHasMalformedUtf8() {
        assertEquals(
            "fallback.mp4",
            ContentDispositionFileName.parse("attachment; filename=fallback.mp4; filename*=UTF-8''broken%C3"),
        )
    }

    @Test
    public fun returnsNullWhenHeaderHasNoFilenameParameter() {
        assertNull(ContentDispositionFileName.parse("attachment; creation-date=Wed, 12 Feb 2025 16:29:51 GMT"))
    }
}
