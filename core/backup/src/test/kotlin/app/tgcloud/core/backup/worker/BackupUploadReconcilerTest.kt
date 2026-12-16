package app.tgcloud.core.backup.worker

import android.content.Context
import androidx.room.Room
import app.tgcloud.core.backup.algorithm.FileFingerprint
import app.tgcloud.core.backup.api.BackupClock
import app.tgcloud.core.backup.api.FolderLayout
import app.tgcloud.core.backup.data.BackupDao
import app.tgcloud.core.backup.data.BackupDatabase
import app.tgcloud.core.backup.data.BackupEntryEntity
import app.tgcloud.core.backup.data.BackupPendingEntity
import app.tgcloud.core.backup.data.BackupRuleEntity
import app.tgcloud.core.transfer.api.DownloadRequest
import app.tgcloud.core.transfer.api.EngineState
import app.tgcloud.core.transfer.api.JobKind
import app.tgcloud.core.transfer.api.JobPriority
import app.tgcloud.core.transfer.api.JobState
import app.tgcloud.core.transfer.api.JobUi
import app.tgcloud.core.transfer.api.TransferController
import app.tgcloud.core.transfer.api.TransferFetchRequest
import app.tgcloud.core.transfer.api.UploadRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
public class BackupUploadReconcilerTest {
    @Test
    public fun newFileIsPendingButNotCommittedUntilTransferCompletes() = runBlocking {
        withDao { dao ->
            val transfers = FakeTransfers()
            val stats = BackupScanStats()

            reconciler(dao, transfers).reconcileFile(rule, scannedFile(), null, stats)

            assertTrue(stats.hasPendingTransfers)
            assertEquals(1, transfers.requests.size)
            assertEquals("job-1", dao.pending(RULE_ID, PATH)?.transferJobId)
            assertTrue(dao.entries(RULE_ID).isEmpty())
        }
    }

    @Test
    public fun activeTransferStaysPendingAndIsNotEnqueuedAgain() = runBlocking {
        withDao { dao ->
            val transfers = FakeTransfers().apply { setJob("job-active", JobState.RUNNING) }
            val pending = pendingEntry(transferJobId = "job-active")
            dao.putPending(pending)
            val stats = BackupScanStats()

            reconciler(dao, transfers).reconcileFile(rule, scannedFile(), null, stats)

            assertTrue(stats.hasPendingTransfers)
            assertEquals(emptyList<UploadRequest>(), transfers.requests)
            assertEquals(pending, dao.pending(RULE_ID, PATH))
            assertTrue(dao.entries(RULE_ID).isEmpty())
        }
    }

    @Test
    public fun completedVerifiedTransferPromotesFingerprintAndRemoteId() = runBlocking {
        withDao { dao ->
            val transfers = FakeTransfers().apply {
                setJob("job-complete", JobState.COMPLETED, remoteId = "remote-42")
            }
            dao.putPending(pendingEntry(transferJobId = "job-complete"))
            val stats = BackupScanStats()

            reconciler(dao, transfers).reconcileFile(rule, scannedFile(), null, stats)

            val committed = dao.entries(RULE_ID).single()
            assertEquals(FILE_HASH, committed.sha256)
            assertEquals("remote-42", committed.remoteFileId)
            assertEquals(DESTINATION, committed.destinationFolderId)
            assertNull(dao.pending(RULE_ID, PATH))
            assertEquals(1, stats.added)
            assertFalse(stats.hasPendingTransfers)
        }
    }

    @Test
    public fun lostPendingJobIdRecoversTheSameEnqueuedJobByStableKey() = runBlocking {
        withDao { dao ->
            val transfers = FakeTransfers().apply {
                setJob("job-created-before-crash", JobState.QUEUED)
                reserveKey(
                    backupUploadIdempotencyKey(RULE_ID, DESTINATION, PATH, fingerprint(), 0),
                    "job-created-before-crash",
                )
            }
            dao.putPending(pendingEntry(transferJobId = null))

            reconciler(dao, transfers).reconcileFile(rule, scannedFile(), null, BackupScanStats())

            assertEquals(1, transfers.requests.size)
            assertEquals("job-created-before-crash", dao.pending(RULE_ID, PATH)?.transferJobId)
            assertTrue(dao.entries(RULE_ID).isEmpty())
        }
    }

    @Test
    public fun failedTransferRetriesWithANewAttemptKey() = runBlocking {
        withDao { dao ->
            val transfers = FakeTransfers().apply { setJob("job-failed", JobState.FAILED) }
            dao.putPending(pendingEntry(transferJobId = "job-failed"))

            reconciler(dao, transfers).reconcileFile(rule, scannedFile(), null, BackupScanStats())

            val nextPending = dao.pending(RULE_ID, PATH)
            assertNotNull(nextPending)
            assertEquals(1, nextPending?.attempt)
            assertTrue(nextPending?.transferJobId != "job-failed")
            assertEquals(1, transfers.requests.size)
            assertNotEqualsKey(
                backupUploadIdempotencyKey(RULE_ID, DESTINATION, PATH, fingerprint(), 0),
                transfers.requests.single().idempotencyKey,
            )
            assertTrue(dao.entries(RULE_ID).isEmpty())
        }
    }

    @Test
    public fun destinationChangeDuringUploadCommitsOldTargetThenQueuesNewTarget() = runBlocking {
        withDao { dao ->
            val transfers = FakeTransfers().apply {
                setJob("job-old-target", JobState.COMPLETED, remoteId = "remote-old-target")
            }
            dao.putPending(
                pendingEntry("job-old-target").copy(destinationFolderId = "old-destination"),
            )
            val newRule = rule.copy(destFolderId = "new-destination")

            reconciler(dao, transfers).reconcileFile(newRule, scannedFile(), null, BackupScanStats())

            val committed = dao.entries(RULE_ID).single()
            val pending = dao.pending(RULE_ID, PATH)
            assertEquals("old-destination", committed.destinationFolderId)
            assertEquals("remote-old-target", committed.remoteFileId)
            assertEquals("new-destination", pending?.destinationFolderId)
            assertEquals("new-destination", transfers.requests.single().destFolderId)
        }
    }

    @Test
    public fun sourceChangeDuringActiveUploadCommitsOldSnapshotThenQueuesCurrentBytes() = runBlocking {
        withDao { dao ->
            val transfers = FakeTransfers().apply { setJob("job-old", JobState.RUNNING) }
            val oldPending = pendingEntry(transferJobId = "job-old")
            val current = scannedFile(hash = "new-hash", modifiedAt = 200L)
            dao.putPending(oldPending)
            val reconciler = reconciler(dao, transfers)

            reconciler.reconcileFile(rule, current, null, BackupScanStats())
            assertEquals(0, transfers.requests.size)

            transfers.setJob("job-old", JobState.COMPLETED, remoteId = "remote-old")
            val stats = BackupScanStats()
            reconciler.reconcileFile(rule, current, null, stats)

            val committed = dao.entries(RULE_ID).single()
            val pending = dao.pending(RULE_ID, PATH)
            assertEquals(FILE_HASH, committed.sha256)
            assertEquals("remote-old", committed.remoteFileId)
            assertEquals("new-hash", pending?.sha256)
            assertEquals(1, transfers.requests.size)
            assertEquals(
                backupUploadIdempotencyKey(
                    RULE_ID,
                    DESTINATION,
                    PATH,
                    FileFingerprint(12L, 200L, "new-hash"),
                    0,
                ),
                transfers.requests.single().idempotencyKey,
            )
            assertTrue(stats.hasPendingTransfers)
        }
    }

    private suspend fun withDao(block: suspend (BackupDao) -> Unit) {
        val context: Context = RuntimeEnvironment.getApplication()
        val database =
            Room
                .inMemoryDatabaseBuilder(context, BackupDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        try {
            block(database.backupDao())
        } finally {
            database.close()
        }
    }

    private fun reconciler(dao: BackupDao, transfers: FakeTransfers): BackupUploadReconciler =
        BackupUploadReconciler(dao, transfers, FixedClock)

    private class FakeTransfers : TransferController {
        val requests: MutableList<UploadRequest> = mutableListOf()
        private val jobs: MutableMap<String, JobUi> = mutableMapOf()
        private val idsByKey: MutableMap<String, String> = mutableMapOf()
        private var sequence: Int = 0

        fun setJob(id: String, state: JobState, remoteId: String? = null) {
            jobs[id] = job(id, state, remoteId)
        }

        fun reserveKey(key: String, jobId: String) {
            idsByKey[key] = jobId
        }

        override suspend fun enqueueUpload(request: UploadRequest): String {
            requests += request
            val jobId =
                request.idempotencyKey?.let { key ->
                    idsByKey.getOrPut(key) { nextId() }
                } ?: nextId()
            if (jobs[jobId] == null) setJob(jobId, JobState.QUEUED)
            return jobId
        }

        override suspend fun enqueueDownload(request: DownloadRequest): String = error("Unexpected download")

        override suspend fun enqueueFetch(request: TransferFetchRequest): String = error("Unexpected fetch")

        override suspend fun pause(jobId: String): Boolean = false

        override suspend fun resume(jobId: String): Boolean = false

        override suspend fun cancel(jobId: String): Boolean {
            val current = jobs[jobId] ?: return false
            jobs[jobId] = current.copy(state = JobState.CANCELLED)
            return true
        }

        override suspend fun setPriority(jobId: String, priority: JobPriority): Boolean = false

        override fun observeJobs(): Flow<List<JobUi>> = flowOf(jobs.values.toList())

        override fun observeJob(jobId: String): Flow<JobUi?> = flowOf(jobs[jobId])

        override fun engineState(): Flow<EngineState> = flowOf(EngineState(0, 0, null, false))

        private fun nextId(): String {
            sequence += 1
            return "job-$sequence"
        }
    }

    private object FixedClock : BackupClock {
        override fun nowMillis(): Long = 1_000L
    }

    private companion object {
        const val RULE_ID = "rule-1"
        const val PATH = "folder/file.bin"
        const val DESTINATION = "destination-1"
        const val FILE_HASH = "file-hash"

        val rule = BackupRuleEntity(
            id = RULE_ID,
            sourceUri = "content://tree/source",
            destFolderId = DESTINATION,
            includeGlobs = "",
            excludeGlobs = "",
            wifiOnly = false,
            chargingOnly = false,
            periodicHours = 0,
            keepVersions = 3,
            folderLayout = FolderLayout.SOURCE_TREE,
            enabled = true,
        )

        fun fingerprint(): FileFingerprint = FileFingerprint(12L, 100L, FILE_HASH)

        fun scannedFile(hash: String = FILE_HASH, modifiedAt: Long = 100L): ScannedBackupFile =
            ScannedBackupFile(PATH, "content://file", "application/octet-stream", 12L, modifiedAt, hash)

        fun pendingEntry(transferJobId: String?): BackupPendingEntity =
            BackupPendingEntity(
                RULE_ID,
                PATH,
                DESTINATION,
                "content://file",
                "file.bin",
                "application/octet-stream",
                12L,
                100L,
                FILE_HASH,
                transferJobId,
                0,
            )

        fun job(id: String, state: JobState, remoteId: String? = null): JobUi =
            JobUi(
                id,
                JobKind.UPLOAD,
                state,
                JobPriority.NORMAL,
                "file.bin",
                0L,
                12L,
                0,
                0,
                null,
                null,
                1_000L,
                1_000L,
                remoteId,
            )

        fun assertNotEqualsKey(expected: String, actual: String?) {
            assertTrue(actual != null && actual != expected)
        }
    }
}
