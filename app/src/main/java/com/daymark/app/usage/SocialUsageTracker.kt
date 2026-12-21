package com.daymark.app.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId

data class DailyAppUsageSnapshot(
    val hasPermission: Boolean,
    val totalMinutes: Int,
    val totalSeconds: Long,
    val perAppMinutes: Map<String, Int>,
    val breakdownJson: String
)

object SocialUsageTracker {

    val DEFAULT_SOCIAL_PACKAGES: List<String> = listOf(
        "com.instagram.android",
        "com.instagram.lite",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.zhiliaoapp.musically.go"
    )

    private val PACKAGE_FRIENDLY_LABELS: Map<String, String> = mapOf(
        "com.instagram.android" to "Instagram",
        "com.instagram.lite" to "Instagram",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok",
        "com.zhiliaoapp.musically.go" to "TikTok",
        "com.google.android.youtube" to "YouTube",
        "com.snapchat.android" to "Snapchat",
        "com.twitter.android" to "X",
        "com.facebook.katana" to "Facebook",
        "com.reddit.frontpage" to "Reddit"
    )

    fun friendlyAppName(packageName: String): String {
        PACKAGE_FRIENDLY_LABELS[packageName]?.let { return it }
        val tail = packageName.substringAfterLast('.')
        return tail.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    fun formatDurationMinutes(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hrs = safe / 60
        val mins = safe % 60
        return when {
            hrs <= 0 -> "${mins}m"
            mins == 0 -> "${hrs}h"
            else -> "${hrs}h ${mins}m"
        }
    }

    fun isLimitExceeded(usedMinutes: Int, maxAllowedMinutes: Int?): Boolean {
        if (maxAllowedMinutes == null) return false
        return usedMinutes > maxAllowedMinutes
    }

    fun hasUsageAccessPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val direct = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(direct)
            true
        }.getOrDefault(false)
        if (!launched) {
            val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    /**
     * Reads exact foreground screen time since local midnight today for the given packages
     * using Android UsageEvents (with UsageStats fallback for OEM quirks).
     */
    fun readTodayUsage(
        context: Context,
        trackedPackages: List<String> = DEFAULT_SOCIAL_PACKAGES,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DailyAppUsageSnapshot {
        if (!hasUsageAccessPermission(context)) {
            return DailyAppUsageSnapshot(
                hasPermission = false,
                totalMinutes = 0,
                totalSeconds = 0L,
                perAppMinutes = emptyMap(),
                breakdownJson = "{}"
            )
        }

        val packages = trackedPackages.ifEmpty { DEFAULT_SOCIAL_PACKAGES }.toSet()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return DailyAppUsageSnapshot(true, 0, 0L, emptyMap(), "{}")

        val startOfDayMs = LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val nowMs = System.currentTimeMillis()
        if (nowMs <= startOfDayMs) {
            return DailyAppUsageSnapshot(true, 0, 0L, emptyMap(), "{}")
        }

        val millisByPkg = mutableMapOf<String, Long>()
        val openSinceByPkg = mutableMapOf<String, Long>()

        val events = runCatching { usm.queryEvents(startOfDayMs, nowMs) }.getOrNull()
        if (events != null) {
            val ev = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                val pkg = ev.packageName ?: continue
                if (pkg !in packages) continue

                when (ev.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        if (pkg !in openSinceByPkg) {
                            openSinceByPkg[pkg] = ev.timeStamp.coerceAtLeast(startOfDayMs)
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED,
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        val started = openSinceByPkg.remove(pkg)
                        if (started != null && ev.timeStamp > started) {
                            millisByPkg[pkg] = (millisByPkg[pkg] ?: 0L) + (ev.timeStamp - started)
                        }
                    }
                }
            }
            // Account for any tracked app still in foreground right now
            for ((pkg, started) in openSinceByPkg) {
                if (nowMs > started) {
                    millisByPkg[pkg] = (millisByPkg[pkg] ?: 0L) + (nowMs - started)
                }
            }
        }

        // OEM fallback if queryEvents yielded 0ms across all tracked packages
        if (millisByPkg.values.sum() == 0L) {
            val stats = runCatching {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDayMs, nowMs)
            }.getOrDefault(emptyList())
            for (s in stats) {
                if (s.packageName in packages && s.lastTimeUsed >= startOfDayMs && s.totalTimeInForeground > 0L) {
                    millisByPkg[s.packageName] = maxOf(millisByPkg[s.packageName] ?: 0L, s.totalTimeInForeground)
                }
            }
        }

        val millisByFriendly = linkedMapOf<String, Long>()
        for (pkg in packages) {
            val label = friendlyAppName(pkg)
            millisByFriendly[label] = (millisByFriendly[label] ?: 0L) + (millisByPkg[pkg] ?: 0L)
        }

        val totalMs = millisByFriendly.values.sum().coerceAtLeast(0L)
        val totalSeconds = totalMs / 1000L
        val totalMinutes = ((totalSeconds + 30L) / 60L).toInt().coerceAtLeast(0)
        val perAppMinutes = millisByFriendly.mapValues { (_, ms) ->
            (((ms / 1000L) + 30L) / 60L).toInt().coerceAtLeast(0)
        }
        val breakdownJson = runCatching { Json.encodeToString(perAppMinutes) }.getOrDefault("{}")

        return DailyAppUsageSnapshot(
            hasPermission = true,
            totalMinutes = totalMinutes,
            totalSeconds = totalSeconds,
            perAppMinutes = perAppMinutes,
            breakdownJson = breakdownJson
        )
    }
}
