package app.tgcloud.core.transfer.data

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import app.tgcloud.core.transfer.api.RequirementSnapshot
import app.tgcloud.core.transfer.api.SystemRequirements
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
public class AndroidSystemRequirements
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : SystemRequirements {
        override fun snapshot(): RequirementSnapshot {
            val notifications = Build.VERSION.SDK_INT < 33 || granted(Manifest.permission.POST_NOTIFICATIONS)
            val allFiles = Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()
            val legacy = Build.VERSION.SDK_INT >= 29 || granted(Manifest.permission.READ_EXTERNAL_STORAGE)
            val exactWork =
                Build.VERSION.SDK_INT < 31 ||
                    context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
            val power = context.getSystemService(PowerManager::class.java)
            val ignored =
                Build.VERSION.SDK_INT < 23 || power?.isIgnoringBatteryOptimizations(context.packageName) == true
            val missing =
                buildList {
                    if (!notifications) add("tgcloud_perm_notifications_consequence")
                    if (!allFiles) add("tgcloud_perm_all_files_consequence")
                    if (!ignored) add("tgcloud_perm_battery_consequence")
                    if (!exactWork) add("tgcloud_perm_exact_work_consequence")
                }
            return RequirementSnapshot(notifications, allFiles, legacy, ignored, true, exactWork, missing)
        }

        override fun allFilesAccessIntent(): Intent =
            if (Build.VERSION.SDK_INT >= 30) {
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.fromParts("package", context.packageName, null),
                )
            } else {
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                )
            }

        override fun batteryOptimizationIntent(): Intent =
            if (Build.VERSION.SDK_INT >= 23) {
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.fromParts("package", context.packageName, null),
                )
            } else {
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            }

        override fun notificationSettingsIntent(): Intent =
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

        private fun granted(permission: String): Boolean =
            context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }
