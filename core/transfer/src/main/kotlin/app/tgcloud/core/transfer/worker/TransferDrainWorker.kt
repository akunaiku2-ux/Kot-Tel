package app.tgcloud.core.transfer.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import app.tgcloud.core.transfer.R
import app.tgcloud.core.transfer.data.TransferControllerImpl
import app.tgcloud.core.transfer.service.TransferService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException

@HiltWorker
public class TransferDrainWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted parameters: WorkerParameters,
        private val controller: TransferControllerImpl,
    ) : CoroutineWorker(context, parameters) {
        override suspend fun doWork(): Result =
            try {
                setForeground(foregroundInfo())
                if (controller.drain()) Result.success() else Result.retry()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                Result.retry()
            }

        override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo()

        private fun foregroundInfo(): ForegroundInfo {
            applicationContext
                .getSystemService(NotificationManager::class.java)
                .createNotificationChannel(
                    NotificationChannel(
                        TransferService.CHANNEL_ID,
                        applicationContext.getString(R.string.transfer_notification_channel),
                        NotificationManager.IMPORTANCE_LOW,
                    ),
                )
            val notification =
                androidx.core.app.NotificationCompat
                    .Builder(applicationContext, TransferService.CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_sys_upload)
                    .setContentTitle(applicationContext.getString(R.string.transfer_notification_title))
                    .setContentText(applicationContext.getString(R.string.transfer_notification_running))
                    .setOngoing(true)
                    .build()
            return if (Build.VERSION.SDK_INT >= 29) {
                ForegroundInfo(
                    TransferService.NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                ForegroundInfo(TransferService.NOTIFICATION_ID, notification)
            }
        }
    }
