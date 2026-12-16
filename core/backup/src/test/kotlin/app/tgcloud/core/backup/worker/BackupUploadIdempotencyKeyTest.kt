package app.tgcloud.core.backup.worker

import app.tgcloud.core.backup.algorithm.ChangeKind
import app.tgcloud.core.backup.algorithm.FileFingerprint
import app.tgcloud.core.backup.data.BackupEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

public class BackupUploadIdempotencyKeyTest {
    @Test
    public fun keyIsStableForTheSameBackupRequest() {
        val fingerprint = FileFingerprint(42L, 123L, "content-hash")

        val first = backupUploadIdempotencyKey("rule", "destination", "folder/file.bin", fingerprint, 0)
        val retry = backupUploadIdempotencyKey("rule", "destination", "folder/file.bin", fingerprint, 0)

        assertEquals(first, retry)
    }

    @Test
    public fun changingDestinationRequiresAnotherBackupUpload() {
        val fingerprint = FileFingerprint(42L, 123L, "content-hash")
        val committed = BackupEntryEntity(
            ruleId = "rule",
            relativePath = "folder/file.bin",
            uri = "content://file",
            sizeBytes = fingerprint.sizeBytes,
            modifiedAtMillis = fingerprint.modifiedAtMillis,
            sha256 = fingerprint.sha256,
            remoteFileId = "remote-id",
            lastSeenAtMillis = 100L,
            destinationFolderId = "old-destination",
        )

        assertEquals(ChangeKind.CHANGED, classifyBackupEntry(committed, fingerprint, "new-destination"))
    }

    @Test
    public fun keyChangesWhenContentDestinationOrRetryAttemptChanges() {
        val fingerprint = FileFingerprint(42L, 123L, "content-hash")
        val key = backupUploadIdempotencyKey("rule", "destination", "folder/file.bin", fingerprint, 0)

        assertNotEquals(key, backupUploadIdempotencyKey("rule", "other", "folder/file.bin", fingerprint, 0))
        assertNotEquals(
            key,
            backupUploadIdempotencyKey(
                "rule",
                "destination",
                "folder/file.bin",
                fingerprint.copy(sha256 = "new-hash"),
                0,
            ),
        )
        assertNotEquals(key, backupUploadIdempotencyKey("rule", "destination", "folder/file.bin", fingerprint, 1))
    }
}
