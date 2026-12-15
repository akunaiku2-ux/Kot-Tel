package app.tgcloud.core.backup.algorithm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

public class BackupPlannerTest {
    @Test public fun globPatternsAndExclusionsAreDeterministic() {
        assertTrue(SimpleGlobMatcher.matches("camera/2026/a.jpg", "camera/**/*.jpg"))
        assertTrue(SimpleGlobMatcher.matches("camera/a.jpg", "camera/**/*.jpg"))
        assertTrue(SimpleGlobMatcher.matches("a/b.txt", "**/*.txt"))
        assertFalse(SimpleGlobMatcher.matches("camera/a.png", "camera/*.jpg"))
        assertFalse(BackupPlanner.isIncluded("private/a.jpg", listOf("**/*.jpg"), listOf("private/**")))
    }

    @Test public fun sourceReconciliationPreservesPresentExcludedPathsAndHandlesEmptySources() {
        assertEquals(listOf("gone"), BackupPlanner.missingPaths(listOf("gone", "excluded"), listOf("excluded")))
        assertEquals(listOf("excluded", "gone"), BackupPlanner.missingPaths(listOf("excluded", "gone"), emptyList()))
    }

    @Test public fun incrementalAndRetentionPlanning() {
        val old = FileFingerprint(2, 3, "a")
        assertEquals(ChangeKind.UNCHANGED, BackupPlanner.classify(old, old))
        assertEquals(ChangeKind.CHANGED, BackupPlanner.classify(old, old.copy(sha256 = "b")))
        assertEquals(
            listOf("old", "mid"),
            RetentionPlanner
                .expired(listOf(VersionRecord("old", 1), VersionRecord("mid", 2), VersionRecord("new", 3)), 1),
        )
    }
}
