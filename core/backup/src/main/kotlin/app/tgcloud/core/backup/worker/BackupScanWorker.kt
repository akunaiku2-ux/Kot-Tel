package app.tgcloud.core.backup.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import app.tgcloud.core.backup.algorithm.BackupPlanner
import app.tgcloud.core.backup.algorithm.ChangeKind
import app.tgcloud.core.backup.algorithm.FileFingerprint
import app.tgcloud.core.backup.api.BackupClock
import app.tgcloud.core.backup.data.BackupDao
import app.tgcloud.core.backup.data.BackupRuleEntity
import app.tgcloud.core.backup.data.BackupEntryEntity
import app.tgcloud.core.backup.data.BackupRunEntity
import app.tgcloud.core.transfer.api.TransferController
import app.tgcloud.core.transfer.api.UploadRequest
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.coroutines.coroutineContext

@HiltWorker
public class BackupScanWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted parameters: WorkerParameters,
    private val dao: BackupDao,
    private val transfers: TransferController,
    private val clock: BackupClock,
) : CoroutineWorker(context, parameters) {
    // Preserve a stable user-facing error key and let WorkManager retry any scan/storage exception.
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    override suspend fun doWork(): Result {
        val ruleId = inputData.getString(KEY_RULE) ?: return Result.failure()
        val rule = dao.rule(ruleId) ?: return Result.success()
        val started = clock.nowMillis()
        val id = UUID.randomUUID().toString()
        val stats = BackupScanStats()
        return try {
            scanAndReconcile(ruleId, rule, stats)
            storeRun(id, ruleId, started, stats, null)
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            storeRun(id, ruleId, started, stats, "backup_scan_failed")
            Result.retry()
        }
    }

    private suspend fun scanAndReconcile(ruleId: String, rule: BackupRuleEntity, stats: BackupScanStats) {
        val scanResult =
            withContext(Dispatchers.IO) {
                BackupTreeScanner(applicationContext).scan(
                    rule.sourceUri,
                    rule.includeGlobs.decode(),
                    rule.excludeGlobs.decode(),
                )
            }
        val previousEntries = dao.entries(ruleId).associateBy { it.relativePath }
        scanResult.files.forEach { file ->
            coroutineContext.ensureActive()
            scanFile(ruleId, rule, file, previousEntries[file.relativePath], stats)
        }
        removeMissingEntries(ruleId, previousEntries.keys, scanResult.presentPaths, stats)
    }

    private suspend fun scanFile(
        ruleId: String,
        rule: BackupRuleEntity,
        file: ScannedBackupFile,
        previous: BackupEntryEntity?,
        stats: BackupScanStats,
    ) {
        val current = FileFingerprint(file.sizeBytes, file.modifiedAtMillis, file.sha256)
        when (BackupPlanner.classify(previous?.toFingerprint(), current)) {
            ChangeKind.UNCHANGED -> stats.unchanged++

            ChangeKind.ADDED, ChangeKind.CHANGED -> {
                transfers.enqueueUpload(
                    UploadRequest(
                        file.uri,
                        file.relativePath.substringAfterLast('/'),
                        file.mimeType,
                        rule.destFolderId,
                        wifiOnly = rule.wifiOnly,
                    ),
                )
                if (previous == null) stats.added++ else stats.changed++
                stats.totalBytes = Math.addExact(stats.totalBytes, file.sizeBytes)
            }
        }
        dao.putEntry(
            BackupEntryEntity(
                ruleId,
                file.relativePath,
                file.uri,
                file.sizeBytes,
                file.modifiedAtMillis,
                file.sha256,
                previous?.remoteFileId,
                clock.nowMillis(),
            ),
        )
    }

    private suspend fun removeMissingEntries(
        ruleId: String,
        previousPaths: Collection<String>,
        presentPaths: Collection<String>,
        stats: BackupScanStats,
    ) {
        BackupPlanner.missingPaths(previousPaths, presentPaths).forEach { path ->
            coroutineContext.ensureActive()
            stats.deleted += dao.deleteEntry(ruleId, path)
        }
    }

    private suspend fun storeRun(
        id: String,
        ruleId: String,
        started: Long,
        stats: BackupScanStats,
        errorKey: String?,
    ) {
        dao.putRun(
            BackupRunEntity(
                id,
                ruleId,
                started,
                clock.nowMillis(),
                stats.added,
                stats.changed,
                stats.unchanged,
                stats.deleted,
                stats.totalBytes,
                errorKey,
            ),
        )
    }

    public companion object {
        private const val KEY_RULE = "rule_id"

        public fun input(ruleId: String): Data = Data.Builder().putString(KEY_RULE, ruleId).build()
    }
}

private fun BackupEntryEntity.toFingerprint(): FileFingerprint = FileFingerprint(sizeBytes, modifiedAtMillis, sha256)

private fun String.decode(): List<String> = if (isEmpty()) emptyList() else split("\u001f")

private data class BackupScanStats(
    var added: Int = 0,
    var changed: Int = 0,
    var unchanged: Int = 0,
    var deleted: Int = 0,
    var totalBytes: Long = 0L,
)
