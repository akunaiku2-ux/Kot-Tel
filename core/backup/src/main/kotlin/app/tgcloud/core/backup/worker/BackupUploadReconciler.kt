package app.tgcloud.core.backup.worker

import app.tgcloud.core.backup.algorithm.BackupPlanner
import app.tgcloud.core.backup.algorithm.ChangeKind
import app.tgcloud.core.backup.algorithm.FileFingerprint
import app.tgcloud.core.backup.api.BackupClock
import app.tgcloud.core.backup.data.BackupDao
import app.tgcloud.core.backup.data.BackupEntryEntity
import app.tgcloud.core.backup.data.BackupPendingEntity
import app.tgcloud.core.backup.data.BackupRuleEntity
import app.tgcloud.core.transfer.api.JobState
import app.tgcloud.core.transfer.api.TransferController
import app.tgcloud.core.transfer.api.UploadRequest
import kotlinx.coroutines.flow.first
import java.security.MessageDigest

internal class BackupUploadReconciler(
    private val dao: BackupDao,
    private val transfers: TransferController,
    private val clock: BackupClock,
) {
    suspend fun reconcileFile(
        rule: BackupRuleEntity,
        file: ScannedBackupFile,
        previous: BackupEntryEntity?,
        stats: BackupScanStats,
    ) {
        val current = FileFingerprint(file.sizeBytes, file.modifiedAtMillis, file.sha256)
        var committed = previous
        val pending = dao.pending(rule.id, file.relativePath)
        if (pending != null) {
            val snapshot = pending
            val job = snapshot.transferJobId?.let { transfers.observeJob(it).first() }
            if (snapshot.transferJobId == null || job == null) {
                if (snapshot.toFingerprint() != current) {
                    dao.deletePending(rule.id, file.relativePath)
                } else {
                    enqueuePending(rule, snapshot)
                    stats.hasPendingTransfers = true
                    return
                }
            } else {
                when (job.state) {
                    JobState.COMPLETED -> {
                        val remoteId = job.remoteId
                        if (remoteId == null) {
                            if (retryOrDiscard(rule, snapshot, current, stats)) return
                        } else {
                            val matchesCurrent =
                            snapshot.toFingerprint() == current && snapshot.destinationFolderId == rule.destFolderId
                            val promoted = snapshot.toEntry(remoteId, clock.nowMillis())
                            committed = promoted
                            dao.putEntry(promoted)
                            dao.deletePending(rule.id, file.relativePath)
                            when (
                                classifyBackupEntry(previous, snapshot.toFingerprint(), snapshot.destinationFolderId),
                            ) {
                                ChangeKind.ADDED -> stats.added++
                                ChangeKind.CHANGED -> stats.changed++
                                ChangeKind.UNCHANGED -> Unit
                            }
                            stats.totalBytes = Math.addExact(stats.totalBytes, snapshot.sizeBytes)
                            if (matchesCurrent) return
                        }
                    }

                    JobState.FAILED, JobState.CANCELLED -> {
                        if (retryOrDiscard(rule, snapshot, current, stats)) return
                    }

                    else -> {
                        stats.hasPendingTransfers = true
                        return
                    }
                }
            }
        }
        when (classifyBackupEntry(committed, current, rule.destFolderId)) {
            ChangeKind.UNCHANGED -> {
                stats.unchanged++
                committed?.let { dao.putEntry(it.copy(uri = file.uri, lastSeenAtMillis = clock.nowMillis())) }
            }

            ChangeKind.ADDED, ChangeKind.CHANGED -> {
                val next = file.toPending(rule.id, rule.destFolderId)
                dao.putPending(next)
                enqueuePending(rule, next)
                stats.hasPendingTransfers = true
            }
        }
    }

    private suspend fun retryOrDiscard(
        rule: BackupRuleEntity,
        pending: BackupPendingEntity,
        current: FileFingerprint,
        stats: BackupScanStats,
    ): Boolean {
        if (pending.toFingerprint() == current) {
            val retry = pending.copy(attempt = Math.addExact(pending.attempt, 1), transferJobId = null)
            enqueuePending(rule, retry)
            stats.hasPendingTransfers = true
            return true
        }
        dao.deletePending(rule.id, pending.relativePath)
        return false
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

private fun BackupPendingEntity.toFingerprint(): FileFingerprint = FileFingerprint(sizeBytes, modifiedAtMillis, sha256)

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
