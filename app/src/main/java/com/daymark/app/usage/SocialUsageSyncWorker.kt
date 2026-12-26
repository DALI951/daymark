package com.daymark.app.usage

import android.Manifest
import android.content.Context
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
import com.daymark.app.DayMarkApplication
import com.daymark.app.R
import com.daymark.app.data.remote.ChallengeProgressRequest
import com.daymark.app.reminders.DayMarkFirebaseMessagingService
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager worker for verified APP_USAGE challenges (e.g. Social Media Detox).
 *
 * - Automatically syncs today's live combined screen time for all selected apps.
 * - After midnight (00:00), automatically syncs yesterday's exact 00:00–23:59:59 combined total
 *   so the backend finalizes yesterday's winners strictly under the preset limit and awards points,
 *   then notifies the user of their midnight result.
 */
class SocialUsageSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DayMarkApplication ?: return Result.success()
        if (app.sessionStore.currentSession() == null) return Result.success()
        if (!SocialUsageTracker.hasUsageAccessPermission(applicationContext)) return Result.success()

        val prefs = applicationContext.getSharedPreferences("daymark_usage_sync", Context.MODE_PRIVATE)

        return runCatching {
            val challenges = app.apiClient.getChallenges()
            val usageChallenges = challenges.active.filter {
                it.trackingType.equals("APP_USAGE", ignoreCase = true) ||
                    it.verificationSource.equals("APP_USAGE", ignoreCase = true)
            }
            for (summary in usageChallenges) {
                val detail = runCatching { app.apiClient.getChallengeDetail(summary.id) }.getOrNull() ?: continue
                val meta = detail.challenge
                val zone = runCatching { ZoneId.of(meta.timezone) }.getOrDefault(ZoneId.systemDefault())
                val packages = meta.trackedPackages.ifEmpty { SocialUsageTracker.DEFAULT_SOCIAL_PACKAGES }

                // 1. After midnight: sync yesterday's exact full-day combined usage to finalize winners
                val yesterdayEpoch = meta.serverTodayEpochDay - 1L
                val finalKey = "finalized_${meta.id}_$yesterdayEpoch"
                if (yesterdayEpoch >= meta.startEpochDay && !prefs.getBoolean(finalKey, false)) {
                    val ySnap = SocialUsageTracker.readUsageForEpochDay(
                        context = applicationContext,
                        epochDay = yesterdayEpoch,
                        trackedPackages = packages,
                        zoneId = zone
                    )
                    val finalizedDetail = runCatching {
                        app.apiClient.postChallengeProgress(
                            challengeId = meta.id,
                            req = ChallengeProgressRequest(
                                epochDay = yesterdayEpoch,
                                completedCount = ySnap.totalMinutes,
                                metricValue = ySnap.totalMinutes,
                                isCompleted = false,
                                verifiedSource = "ANDROID_USAGE_STATS",
                                usageBreakdownJson = ySnap.breakdownJson,
                                isAutoSync = true
                            )
                        )
                    }.getOrNull()

                    if (finalizedDetail != null) {
                        prefs.edit().putBoolean(finalKey, true).apply()
                        val myId = app.sessionStore.currentSession()?.user?.id ?: 0L
                        val myRes = finalizedDetail.latestFinalizedResults.firstOrNull { it.userId == myId }
                        val maxCap = meta.maxAllowedValue ?: 60
                        val usedStr = SocialUsageTracker.formatDurationMinutes(ySnap.totalMinutes)
                        val capStr = SocialUsageTracker.formatDurationMinutes(maxCap)
                        if (myRes != null && myRes.isWinner) {
                            postUsageNotification(
                                challengeId = meta.id,
                                title = "🏆 ${meta.title}: Yesterday Counted!",
                                body = "Combined usage: $usedStr (under $capStr limit) · Ranked #${myRes.rank ?: 1} (+${myRes.pointsAwarded} pts)!"
                            )
                        } else {
                            postUsageNotification(
                                challengeId = meta.id,
                                title = "${meta.title}: Yesterday Counted",
                                body = "Combined usage was $usedStr (needed strictly under $capStr) · 0 pts. Fresh start today!"
                            )
                        }
                    }
                }

                // 2. Sync today's live combined screen time (provisional until midnight)
                val todaySnap = SocialUsageTracker.readUsageForEpochDay(
                    context = applicationContext,
                    epochDay = meta.serverTodayEpochDay,
                    trackedPackages = packages,
                    zoneId = zone
                )
                runCatching {
                    app.apiClient.postChallengeProgress(
                        challengeId = meta.id,
                        req = ChallengeProgressRequest(
                            epochDay = meta.serverTodayEpochDay,
                            completedCount = todaySnap.totalMinutes,
                            metricValue = todaySnap.totalMinutes,
                            isCompleted = false,
                            verifiedSource = "ANDROID_USAGE_STATS",
                            usageBreakdownJson = todaySnap.breakdownJson,
                            isAutoSync = true
                        )
                    )
                }
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    private fun postUsageNotification(challengeId: Long, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        DayMarkFirebaseMessagingService.ensureSocialChannel(applicationContext)
        val notif = NotificationCompat.Builder(applicationContext, DayMarkFirebaseMessagingService.SOCIAL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_daymark)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(91_000 + (challengeId % 500).toInt(), notif)
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "daymark_social_usage_sync"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<SocialUsageSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        }
    }
}
