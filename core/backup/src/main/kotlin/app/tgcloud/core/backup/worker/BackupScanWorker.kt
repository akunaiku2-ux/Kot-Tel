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
import app.tgcloud.core.backup.data.BackupRunEntity
import app.tgcloud.core.transfer.api.TransferController
import app.tgcloud.core.transfer.api.UploadRequest
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.UUID

@HiltWorker
public class BackupScanWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted parameters: WorkerParameters,
        private val dao: BackupDao,
        private val transfers: TransferController,
        private val clock: BackupClock,
    ) : CoroutineWorker(context, parameters) {
        override suspend fun doWork(): Result {
            val ruleId = inputData.getString(KEY_RULE) ?: return Result.failure()
            val rule = dao.rule(ruleId) ?: return Result.success()
            val started = clock.nowMillis()
            val id = UUID.randomUUID().toString()
            var queued = 0
            var unchanged = 0
            var totalBytes = 0L
            return try {
                val scanResult =
                    withContext(Dispatchers.IO) {
                        BackupTreeScanner(applicationContext).scan(
                            rule.sourceUri,
                            rule.includeGlobs.decode(),
                            rule.excludeGlobs.decode(),
                        )
                    }
                val scanned = scanResult.files
                val priorEntries = dao.entries(ruleId).associateBy { it.relativePath }
                var changed = 0
                var added = 0
                var deleted = 0
                for (file in scanned) {
                    coroutineContext.ensureActive()
                    val previous = priorEntries[file.relativePath]
                    val current = FileFingerprint(file.sizeBytes, file.modifiedAtMillis, file.sha256)
                    when (
                        BackupPlanner
                            .classify(
                                previous?.let { FileFingerprint(it.sizeBytes, it.modifiedAtMillis, it.sha256) },
                                current,
                            )
                    ) {
                        ChangeKind.UNCHANGED -> {
                            unchanged++
                        }

                        ChangeKind.ADDED, ChangeKind.CHANGED -> {
                            transfers
                                .enqueueUpload(
                                    UploadRequest(
                                        file.uri,
                                        file.relativePath.substringAfterLast('/'),
                                        file.mimeType,
                                        rule.destFolderId,
                                        wifiOnly = rule.wifiOnly,
                                    ),
                                )
                            queued++
                            if (previous == null) added++ else changed++
                            totalBytes = Math.addExact(totalBytes, file.sizeBytes)
                        }
                    }
                    dao
                        .putEntry(
                            app.tgcloud.core.backup.data
                                .BackupEntryEntity(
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
                BackupPlanner.missingPaths(priorEntries.keys, scanResult.presentPaths).forEach { missingPath ->
                    coroutineContext.ensureActive()
                    deleted += dao.deleteEntry(ruleId, missingPath)
                }
                dao
                    .putRun(
                        BackupRunEntity(
                            id,
                            ruleId,
                            started,
                            clock.nowMillis(),
                            added,
                            changed,
                            unchanged,
                            deleted,
                            totalBytes,
                            null,
                        ),
                    )
                Result.success()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                dao
                    .putRun(
                        BackupRunEntity(
                            id,
                            ruleId,
                            started,
                            clock.nowMillis(),
                            queued,
                            0,
                            unchanged,
                            0,
                            totalBytes,
                            "backup_scan_failed",
                        ),
                    )
                Result.retry()
            }
        }

        public companion object {
            private const val KEY_RULE = "rule_id"

            public fun input(ruleId: String): Data = Data.Builder().putString(KEY_RULE, ruleId).build()
        }
    }

private fun String.decode(): List<String> = if (isEmpty()) emptyList() else split("\u001f")
