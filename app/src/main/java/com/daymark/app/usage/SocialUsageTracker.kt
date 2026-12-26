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

data class UsageEventRecord(
    val packageName: String,
    val className: String?,
    val eventType: Int,
    val timeStamp: Long
)

object SocialUsageTracker {

    // Stable Android UsageEvents.Event type constants (usable on JVM unit tests & all API levels >= 26)
    internal const val EVENT_ACTIVITY_RESUMED = 1          // UsageEvents.Event.ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
    internal const val EVENT_ACTIVITY_PAUSED = 2           // UsageEvents.Event.ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
    internal const val EVENT_SCREEN_NON_INTERACTIVE = 16   // UsageEvents.Event.SCREEN_NON_INTERACTIVE (API 28+)
    internal const val EVENT_KEYGUARD_SHOWN = 17           // UsageEvents.Event.KEYGUARD_SHOWN (API 28+)
    internal const val EVENT_ACTIVITY_STOPPED = 23         // UsageEvents.Event.ACTIVITY_STOPPED (API 29+)
    internal const val EVENT_DEVICE_SHUTDOWN = 26          // UsageEvents.Event.DEVICE_SHUTDOWN (API 29+)

    // Look back before midnight so sessions started the previous evening and crossing 00:00 are captured accurately
    private const val MIDNIGHT_LOOKBACK_MS = 12L * 60L * 60L * 1000L

    private val NON_DISPLACING_SYSTEM_PACKAGES = setOf(
        "android",
        "com.android.systemui"
    )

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

    /**
     * All selected apps combined must stay STRICTLY LESS THAN [maxAllowedMinutes].
     * When [maxAllowedMinutes] is 0, only 0m qualifies.
     */
    fun isUnderCombinedLimit(usedMinutes: Int, maxAllowedMinutes: Int?): Boolean {
        if (maxAllowedMinutes == null) return true
        if (maxAllowedMinutes <= 0) return usedMinutes <= 0
        return usedMinutes < maxAllowedMinutes
    }

    fun isLimitExceeded(usedMinutes: Int, maxAllowedMinutes: Int?): Boolean =
        !isUnderCombinedLimit(usedMinutes, maxAllowedMinutes)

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
     * Reads exact combined foreground screen time since local midnight today for all selected packages.
     */
    fun readTodayUsage(
        context: Context,
        trackedPackages: List<String> = DEFAULT_SOCIAL_PACKAGES,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DailyAppUsageSnapshot = readUsageForDate(
        context = context,
        date = LocalDate.now(zoneId),
        trackedPackages = trackedPackages,
        zoneId = zoneId
    )

    /**
     * Reads exact combined foreground screen time for the full day of yesterday (00:00–23:59:59)
     * so midnight results are calculated accurately on the next day.
     */
    fun readYesterdayUsage(
        context: Context,
        trackedPackages: List<String> = DEFAULT_SOCIAL_PACKAGES,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DailyAppUsageSnapshot = readUsageForDate(
        context = context,
        date = LocalDate.now(zoneId).minusDays(1),
        trackedPackages = trackedPackages,
        zoneId = zoneId
    )

    /**
     * Reads exact combined foreground screen time for a specific UTC/challenge epoch day
     * (matching the server's epochDay in the challenge timezone).
     */
    fun readUsageForEpochDay(
        context: Context,
        epochDay: Long,
        trackedPackages: List<String> = DEFAULT_SOCIAL_PACKAGES,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DailyAppUsageSnapshot = readUsageForDate(
        context = context,
        date = LocalDate.ofEpochDay(epochDay),
        trackedPackages = trackedPackages,
        zoneId = zoneId
    )

    fun readUsageForDate(
        context: Context,
        date: LocalDate,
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

        val startOfDayMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endOfDayBoundaryMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val nowMs = System.currentTimeMillis()
        val windowEndMs = minOf(nowMs, endOfDayBoundaryMs)
        if (windowEndMs <= startOfDayMs) {
            return DailyAppUsageSnapshot(true, 0, 0L, emptyMap(), "{}")
        }

        val queryStartMs = (startOfDayMs - MIDNIGHT_LOOKBACK_MS).coerceAtLeast(0L)
        val collected = mutableListOf<UsageEventRecord>()
        val events = runCatching { usm.queryEvents(queryStartMs, windowEndMs) }.getOrNull()
        if (events != null) {
            val ev = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                val type = ev.eventType
                if (type == EVENT_ACTIVITY_RESUMED ||
                    type == EVENT_ACTIVITY_PAUSED ||
                    type == EVENT_ACTIVITY_STOPPED ||
                    type == EVENT_SCREEN_NON_INTERACTIVE ||
                    type == EVENT_KEYGUARD_SHOWN ||
                    type == EVENT_DEVICE_SHUTDOWN
                ) {
                    collected.add(
                        UsageEventRecord(
                            packageName = ev.packageName.orEmpty(),
                            className = ev.className,
                            eventType = type,
                            timeStamp = ev.timeStamp
                        )
                    )
                }
            }
        }

        val millisByPkg = computePackageForegroundMillis(
            events = collected,
            trackedPackages = packages,
            windowStartMs = startOfDayMs,
            windowEndMs = windowEndMs
        )

        val millisByFriendly = linkedMapOf<String, Long>()
        for (pkg in packages) {
            val label = friendlyAppName(pkg)
            millisByFriendly[label] = (millisByFriendly[label] ?: 0L) + (millisByPkg[pkg] ?: 0L)
        }

        val totalMs = millisByFriendly.values.sum().coerceAtLeast(0L)
        val totalSeconds = totalMs / 1000L
        // Exact floor minutes across all selected apps combined so 59m59s < 60m and 60m00s >= 60m
        val totalMinutes = (totalSeconds / 60L).toInt().coerceAtLeast(0)
        val perAppMinutes = millisByFriendly.mapValues { (_, ms) ->
            ((ms / 1000L) / 60L).toInt().coerceAtLeast(0)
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

    /**
     * Pure, Digital-Wellbeing-style foreground screen time calculator over UsageEvents:
     * - Tracks per-(packageName, className) activity sessions so a delayed ACTIVITY_STOPPED from
     *   a previous activity inside the same app never terminates the newly resumed activity.
     * - Closes open sessions on SCREEN_NON_INTERACTIVE, KEYGUARD_SHOWN, DEVICE_SHUTDOWN, and when
     *   another non-system app resumes (preventing phantom hours when an ACTIVITY_PAUSED is dropped).
     * - Supports pre-midnight lookback events by clamping all closed intervals to [windowStartMs, windowEndMs].
     * - Merges overlapping intervals per package so multi-activity transitions never double-count.
     */
    fun computePackageForegroundMillis(
        events: List<UsageEventRecord>,
        trackedPackages: Set<String>,
        windowStartMs: Long,
        windowEndMs: Long
    ): Map<String, Long> {
        if (windowEndMs <= windowStartMs || trackedPackages.isEmpty() || events.isEmpty()) {
            return emptyMap()
        }

        data class ActivityKey(val packageName: String, val className: String)

        val openActivities = linkedMapOf<ActivityKey, Long>()
        val intervalsByPkg = mutableMapOf<String, MutableList<Pair<Long, Long>>>()

        fun recordInterval(pkg: String, startMs: Long, endMs: Long) {
            val s = maxOf(startMs, windowStartMs)
            val e = minOf(endMs, windowEndMs)
            if (e > s) {
                intervalsByPkg.getOrPut(pkg) { mutableListOf() }.add(s to e)
            }
        }

        fun closeAllOpen(endMs: Long) {
            if (openActivities.isEmpty()) return
            for ((key, startMs) in openActivities) {
                recordInterval(key.packageName, startMs, endMs)
            }
            openActivities.clear()
        }

        fun closePackage(pkg: String, endMs: Long) {
            val iter = openActivities.entries.iterator()
            while (iter.hasNext()) {
                val (key, startMs) = iter.next()
                if (key.packageName == pkg) {
                    recordInterval(pkg, startMs, endMs)
                    iter.remove()
                }
            }
        }

        fun closeOtherPackages(activePkg: String, endMs: Long) {
            val iter = openActivities.entries.iterator()
            while (iter.hasNext()) {
                val (key, startMs) = iter.next()
                if (key.packageName != activePkg) {
                    recordInterval(key.packageName, startMs, endMs)
                    iter.remove()
                }
            }
        }

        val ordered = if (events.zipWithNext().all { (a, b) -> a.timeStamp <= b.timeStamp }) {
            events
        } else {
            events.sortedBy { it.timeStamp }
        }

        for (ev in ordered) {
            val ts = ev.timeStamp
            if (ts > windowEndMs) break

            when (ev.eventType) {
                EVENT_SCREEN_NON_INTERACTIVE,
                EVENT_KEYGUARD_SHOWN,
                EVENT_DEVICE_SHUTDOWN -> {
                    closeAllOpen(ts)
                }

                EVENT_ACTIVITY_RESUMED -> {
                    val pkg = ev.packageName
                    if (pkg.isNotEmpty() && pkg !in NON_DISPLACING_SYSTEM_PACKAGES) {
                        closeOtherPackages(pkg, ts)
                    }
                    if (pkg in trackedPackages) {
                        val key = ActivityKey(pkg, ev.className.orEmpty())
                        if (key !in openActivities) {
                            openActivities[key] = ts
                        }
                    }
                }

                EVENT_ACTIVITY_PAUSED -> {
                    val pkg = ev.packageName
                    if (pkg in trackedPackages) {
                        val cls = ev.className.orEmpty()
                        if (cls.isNotEmpty()) {
                            val started = openActivities.remove(ActivityKey(pkg, cls))
                                ?: openActivities.remove(ActivityKey(pkg, ""))
                            if (started != null) {
                                recordInterval(pkg, started, ts)
                            }
                        } else {
                            closePackage(pkg, ts)
                        }
                    }
                }

                EVENT_ACTIVITY_STOPPED -> {
                    val pkg = ev.packageName
                    if (pkg in trackedPackages) {
                        // Only close the exact activity that stopped so a delayed STOP from
                        // a previous activity never terminates a newly resumed activity.
                        val key = ActivityKey(pkg, ev.className.orEmpty())
                        val started = openActivities.remove(key)
                        if (started != null) {
                            recordInterval(pkg, started, ts)
                        }
                    }
                }
            }
        }

        // Any session genuinely still open at windowEndMs (e.g. active right now or crossing midnight)
        closeAllOpen(windowEndMs)

        val millisByPkg = mutableMapOf<String, Long>()
        for ((pkg, rawIntervals) in intervalsByPkg) {
            if (rawIntervals.isEmpty()) continue
            rawIntervals.sortBy { it.first }
            var curStart = rawIntervals[0].first
            var curEnd = rawIntervals[0].second
            var total = 0L
            for (i in 1 until rawIntervals.size) {
                val (s, e) = rawIntervals[i]
                if (s <= curEnd) {
                    if (e > curEnd) curEnd = e
                } else {
                    total += (curEnd - curStart)
                    curStart = s
                    curEnd = e
                }
            }
            total += (curEnd - curStart)
            if (total > 0L) {
                millisByPkg[pkg] = total
            }
        }
        return millisByPkg
    }
}
