package app.tgcloud.core.transfer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import app.tgcloud.core.transfer.R

/** User-visible foreground shell; durable work state lives in transfer.db. */
public class TransferService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        ensureChannel()
        val notification: Notification =
            NotificationCompat
                .Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_upload)
                .setContentTitle(getString(R.string.transfer_notification_title))
                .setContentText(getString(R.string.transfer_notification_running))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(
        startId: Int,
        fgsType: Int,
    ) {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager
                .createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        getString(R.string.transfer_notification_channel),
                        NotificationManager.IMPORTANCE_LOW,
                    ),
                )
        }
    }

    public companion object {
        public const val ACTION_STOP: String = "app.tgcloud.core.transfer.STOP"
        public const val CHANNEL_ID: String = "tgcloud_transfers"
        public const val NOTIFICATION_ID: Int = 7101
    }
}
