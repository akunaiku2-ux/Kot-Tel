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
import app.tgcloud.core.backup.data.BackupEntryEntity
import app.tgcloud.core.backup.data.BackupPendingEntity
import app.tgcloud.core.backup.data.BackupRuleEntity
import app.tgcloud.core.backup.data.BackupRunEntity
import app.tgcloud.core.transfer.api.JobState
import app.tgcloud.core.transfer.api.TransferController
import app.tgcloud.core.transfer.api.UploadRequest
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.MessageDigest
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
            if (stats.hasPendingTransfers) Result.retry() else Result.success()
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
        removeMissingEntries(
            ruleId,
            previousEntries.keys,
            scanResult.presentPaths,
            scanResult.files.mapTo(hashSetOf()) { it.relativePath },
            stats,
        )
    }

    private suspend fun scanFile(
        ruleId: String,
        rule: BackupRuleEntity,
        file: ScannedBackupFile,
        previous: BackupEntryEntity?,
        stats: BackupScanStats,
    ) {
        val current = FileFingerprint(file.sizeBytes, file.modifiedAtMillis, file.sha256)
        var committed = previous
        var pending = dao.pending(ruleId, file.relativePath)
        if (pending != null) {
            val job = pending.transferJobId?.let { transfers.observeJob(it).first() }
            when {
                pending.transferJobId == null || job == null -> {
                    if (pending.toFingerprint() != current) {
                        dao.deletePending(ruleId, file.relativePath)
                        pending = null
                    } else {
                        enqueuePending(rule, pending)
                        stats.hasPendingTransfers = true
                        return
                    }
                }

                job.state == JobState.COMPLETED && job.remoteId != null -> {
                    val promotedFingerprint = pending.toFingerprint()
                    val matchesCurrent = promotedFingerprint == current
                    val promoted = pending.toEntry(job.remoteId, clock.nowMillis())
                    committed = promoted
                    dao.putEntry(promoted)
                    dao.deletePending(ruleId, file.relativePath)
                    when (classifyBackupEntry(previous, pending.toFingerprint(), pending.destinationFolderId)) {
                        ChangeKind.ADDED -> stats.added++
                        ChangeKind.CHANGED -> stats.changed++
                        ChangeKind.UNCHANGED -> Unit
                    }
                    stats.totalBytes = Math.addExact(stats.totalBytes, pending.sizeBytes)
                    pending = null
                    if (matchesCurrent) return
                }

                job.state == JobState.FAILED || job.state == JobState.CANCELLED ||
                    job.state == JobState.COMPLETED -> {
                    if (pending.toFingerprint() == current) {
                        pending = pending.copy(attempt = Math.addExact(pending.attempt, 1), transferJobId = null)
                        enqueuePending(rule, pending)
                        stats.hasPendingTransfers = true
                        return
                    }
                    dao.deletePending(ruleId, file.relativePath)
                    pending = null
                }

                else -> {
                    stats.hasPendingTransfers = true
                    return
                }
            }
        }
        when (classifyBackupEntry(committed, current, rule.destFolderId)) {
            ChangeKind.UNCHANGED -> {
                stats.unchanged++
                committed?.let { dao.putEntry(it.copy(uri = file.uri, lastSeenAtMillis = clock.nowMillis())) }
            }

            ChangeKind.ADDED, ChangeKind.CHANGED -> {
                val next = file.toPending(ruleId, rule.destFolderId)
                dao.putPending(next)
                enqueuePending(rule, next)
                stats.hasPendingTransfers = true
            }
        }
    }

    private suspend fun enqueuePending(rule: BackupRuleEntity, pending: BackupPendingEntity) {
        val jobId =
            transfers.enqueueUpload(
                UploadRequest(
                    sourceUri = pending.uri,
                    displayName = pending.displayName,
                    mimeType = pending.mimeType,
                    destFolderId = pending.destinationFolderId,
                    wifiOnly = rule.wifiOnly,
                    idempotencyKey =
                        backupUploadIdempotencyKey(
                            rule.id,
                            pending.destinationFolderId,
                            pending.relativePath,
                            pending.toFingerprint(),
                            pending.attempt,
                        ),
                ),
            )
        dao.putPending(pending.copy(transferJobId = jobId))
    }

    private suspend fun removeMissingEntries(
        ruleId: String,
        previousPaths: Collection<String>,
        presentPaths: Collection<String>,
        selectedPaths: Set<String>,
        stats: BackupScanStats,
    ) {
        dao.pendingEntries(ruleId).filterNot { it.relativePath in selectedPaths }.forEach { pending ->
            coroutineContext.ensureActive()
            pending.transferJobId?.let { transfers.cancel(it) }
            dao.deletePending(ruleId, pending.relativePath)
        }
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

private fun ScannedBackupFile.toPending(ruleId: String, destinationFolderId: String): BackupPendingEntity =
    BackupPendingEntity(
        ruleId,
        relativePath,
        destinationFolderId,
        uri,
        relativePath.substringAfterLast('/'),
        mimeType,
        sizeBytes,
        modifiedAtMillis,
        sha256,
        null,
        0,
    )

private fun BackupPendingEntity.toFingerprint(): FileFingerprint =
    FileFingerprint(sizeBytes, modifiedAtMillis, sha256)

private fun BackupPendingEntity.toEntry(remoteId: String, seenAt: Long): BackupEntryEntity =
    BackupEntryEntity(
        ruleId,
        relativePath,
        uri,
        sizeBytes,
        modifiedAtMillis,
        sha256,
        remoteId,
        seenAt,
        destinationFolderId,
    )

private fun BackupEntryEntity.toFingerprint(): FileFingerprint = FileFingerprint(sizeBytes, modifiedAtMillis, sha256)

internal fun classifyBackupEntry(
    previous: BackupEntryEntity?,
    current: FileFingerprint,
    destinationFolderId: String,
): ChangeKind = when {
    previous == null -> ChangeKind.ADDED
    previous.destinationFolderId != destinationFolderId -> ChangeKind.CHANGED
    else -> BackupPlanner.classify(previous.toFingerprint(), current)
}

internal fun backupUploadIdempotencyKey(
    ruleId: String,
    destinationFolderId: String,
    relativePath: String,
    fingerprint: FileFingerprint,
    attempt: Int,
): String {
    require(attempt >= 0)
    val identity =
        listOf(
            ruleId,
            destinationFolderId,
            relativePath,
            fingerprint.sizeBytes,
            fingerprint.modifiedAtMillis,
            fingerprint.sha256,
            attempt,
        ).joinToString("\u0000")
    val digest = MessageDigest.getInstance("SHA-256").digest(identity.toByteArray())
    return "backup:${digest.joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }}"
}

private fun String.decode(): List<String> = if (isEmpty()) emptyList() else split("\u001f")

private data class BackupScanStats(
    var added: Int = 0,
    var changed: Int = 0,
    var unchanged: Int = 0,
    var deleted: Int = 0,
    var totalBytes: Long = 0L,
    var hasPendingTransfers: Boolean = false,
)
