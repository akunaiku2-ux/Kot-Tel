package app.tgcloud.core.backup.worker

import org.junit.Assert.assertThrows
import org.junit.Test

public class BackupTreeVisitGuardTest {
    @Test
    public fun uniqueDirectoryIdentifiersAreAccepted() {
        val guard = BackupTreeVisitGuard()

        guard.requireNewDirectory("root")
        guard.requireNewDirectory("child")
    }

    @Test
    public fun repeatedDirectoryIdentifierFailsTheScan() {
        val guard = BackupTreeVisitGuard()
        guard.requireNewDirectory("directory")

        assertThrows(IllegalStateException::class.java) {
            guard.requireNewDirectory("directory")
        }
    }

    @Test
    public fun ambiguousRelativePathFailsTheScan() {
        val guard = BackupTreeVisitGuard()
        guard.requireNewRelativePath("photos/same.jpg")

        assertThrows(IllegalStateException::class.java) {
            guard.requireNewRelativePath("photos/same.jpg")
        }
    }
}
