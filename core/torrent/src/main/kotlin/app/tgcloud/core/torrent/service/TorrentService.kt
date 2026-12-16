package app.tgcloud.core.torrent.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import app.tgcloud.core.torrent.R

/** Foreground owner for active torrent sessions; no network engine is bundled until verified. */
public class TorrentService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, getString(R.string.torrent_channel), NotificationManager.IMPORTANCE_LOW),
            )
        }
        val notification =
            NotificationCompat
                .Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(getString(R.string.torrent_title))
                .setOngoing(true)
                .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(ID, notification)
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

    public companion object {
        private const val CHANNEL = "tgcloud_torrent"
        private const val ID = 7102
    }
}
