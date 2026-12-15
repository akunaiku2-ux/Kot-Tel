package app.tgcloud.core.backup.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.tgcloud.core.backup.api.BackupClock
import app.tgcloud.core.backup.api.BackupController
import app.tgcloud.core.backup.api.BackupRule
import app.tgcloud.core.backup.worker.BackupScanWorker
import app.tgcloud.core.transfer.api.DownloadRequest
import app.tgcloud.core.transfer.api.TransferController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
public class BackupControllerImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val dao: BackupDao,
        private val transfers: TransferController,
        private val clock: BackupClock,
    ) : BackupController {
        override fun observeRules(): Flow<List<BackupRule>> = dao.observeRules().map { rows -> rows.map { it.toApi() } }

        override suspend fun upsertRule(rule: BackupRule): String {
            require(rule.sourceUri.isNotBlank() && rule.destFolderId.isNotBlank())
            require(rule.periodicHours >= 0)
            require(rule.keepVersions >= 0)
            val treeUri = Uri.parse(rule.sourceUri)
            require(DocumentsContract.isTreeUri(treeUri)) { "Backup source must be a SAF tree URI" }
            context.contentResolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            dao.putRule(rule.toEntity())
            val unique = "backup:${rule.id}"
            if (rule.enabled && rule.periodicHours > 0) {
                val constraints =
                    Constraints
                        .Builder()
                        .setRequiredNetworkType(if (rule.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                        .setRequiresCharging(rule.chargingOnly)
                        .build()
                val request =
                    PeriodicWorkRequestBuilder<BackupScanWorker>(rule.periodicHours.toLong(), TimeUnit.HOURS)
                        .setConstraints(constraints)
                        .setInputData(BackupScanWorker.input(rule.id))
                        .build()
                WorkManager
                    .getInstance(context)
                    .enqueueUniquePeriodicWork(unique, ExistingPeriodicWorkPolicy.UPDATE, request)
            } else {
                WorkManager.getInstance(context).cancelUniqueWork(unique)
            }
            return rule.id
        }

        override suspend fun removeRule(ruleId: String): Boolean {
            WorkManager.getInstance(context).cancelUniqueWork("backup:$ruleId")
            return dao.deleteRule(ruleId) > 0
        }

        override suspend fun runNow(ruleId: String): String {
            val rule = dao.rule(ruleId) ?: throw IllegalArgumentException("Backup rule not found")
            val constraints =
                Constraints
                    .Builder()
                    .setRequiredNetworkType(if (rule.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .setRequiresCharging(rule.chargingOnly)
                    .build()
            val request =
                OneTimeWorkRequestBuilder<BackupScanWorker>()
                    .setConstraints(constraints)
                    .setInputData(BackupScanWorker.input(ruleId))
                    .build()
            WorkManager
                .getInstance(context)
                .enqueueUniqueWork("backup-now:$ruleId", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
            return request.id.toString()
        }

        override fun observeHistory(): Flow<List<app.tgcloud.core.backup.api.BackupRun>> =
            dao.observeRuns().map { runs -> runs.map { it.toApi() } }

        override suspend fun restore(
            runId: String,
            targetUri: String?,
        ): String {
            val run = dao.run(runId) ?: throw IllegalArgumentException("Backup run not found")
            val entry =
                dao.entries(run.ruleId).firstOrNull { it.remoteFileId != null }
                    ?: throw IllegalStateException("Backup entries do not yet contain remote file identifiers")
            return transfers
                .enqueueDownload(DownloadRequest(entry.remoteFileId.orEmpty(), entry.relativePath, targetUri))
        }
    }
