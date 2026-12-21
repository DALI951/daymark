package com.daymark.app.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.daymark.app.BuildConfig
import com.daymark.app.MainActivity
import com.daymark.app.R
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager worker that checks GitHub Releases in the background,
 * pre-downloads any new DayMark APK even when the user switches apps, and posts
 * a notification when a new update is ready to install.
 */
class AppUpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val manager = AppUpdateManager(applicationContext)
        val result = manager.checkAndAutoDownload(currentVersion = BuildConfig.VERSION_NAME)
        if (result is UpdateCheckState.ReadyToInstall) {
            notifyNewUpdateIfNeeded(applicationContext, result.version, result.features)
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "daymark_update_check_worker"
        private const val PREFS_NAME = "daymark_update_notifications"
        private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version"
        const val UPDATE_CHANNEL_ID = "daymark_app_updates"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (nm.getNotificationChannel(UPDATE_CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        UPDATE_CHANNEL_ID,
                        "App Updates",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Notifies you when a new version of DayMark is ready to install."
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }

        fun notifyNewUpdateIfNeeded(context: Context, version: String, features: List<String>) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.getString(KEY_LAST_NOTIFIED_VERSION, null) == version) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }

            ensureChannel(context)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                8801,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val summary = features.firstOrNull()?.takeIf { it.isNotBlank() }
                ?: "New features and improvements are ready to install."
            val bodyText = "$summary — Tap to install DayMark v$version."

            val notif = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_daymark)
                .setContentTitle("✨ DayMark v$version is Ready!")
                .setContentText(bodyText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(8801, notif)
                prefs.edit().putString(KEY_LAST_NOTIFIED_VERSION, version).apply()
            }
        }

        fun schedulePeriodic(context: Context) {
            ensureChannel(context)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
