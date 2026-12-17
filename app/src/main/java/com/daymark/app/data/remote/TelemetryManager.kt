package com.daymark.app.data.remote

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.daymark.app.BuildConfig
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.HabitType
import com.daymark.app.data.model.TrackingType
import com.daymark.app.data.prefs.UserSettings
import com.daymark.app.widget.ListHabitWidgetReceiver
import com.daymark.app.widget.MonthHabitWidgetReceiver
import com.daymark.app.widget.StreakHabitWidgetReceiver
import com.daymark.app.widget.ToggleHabitWidgetReceiver
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

object TelemetryManager {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private const val CRASH_FILE = "daymark_pending_crash.json"

    fun installCrashHandler(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val payload = CrashReportRequest(
                    appVersion = BuildConfig.VERSION_NAME,
                    osVersion = Build.VERSION.RELEASE ?: "${Build.VERSION.SDK_INT}",
                    deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                    exceptionType = throwable.javaClass.simpleName.ifBlank { "Throwable" },
                    message = throwable.message.orEmpty().take(480),
                    stackTrace = sw.toString().take(7500)
                )
                File(appContext.filesDir, CRASH_FILE).writeText(json.encodeToString(payload))
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    suspend fun flushPendingCrash(context: Context, apiClient: DayMarkApiClient) {
        val file = File(context.applicationContext.filesDir, CRASH_FILE)
        if (!file.exists()) return
        runCatching {
            val req = json.decodeFromString<CrashReportRequest>(file.readText())
            apiClient.sendCrashReport(req)
            file.delete()
        }
    }

    fun countActiveWidgets(context: Context): Int {
        return runCatching {
            val mgr = AppWidgetManager.getInstance(context)
            listOf(
                ToggleHabitWidgetReceiver::class.java,
                MonthHabitWidgetReceiver::class.java,
                StreakHabitWidgetReceiver::class.java,
                ListHabitWidgetReceiver::class.java
            ).sumOf { cls ->
                mgr.getAppWidgetIds(ComponentName(context, cls)).size
            }
        }.getOrDefault(0)
    }

    fun buildPing(
        context: Context,
        settings: UserSettings,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>
    ): TelemetryPingRequest {
        val notifGranted = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(false)

        return TelemetryPingRequest(
            appVersion = BuildConfig.VERSION_NAME,
            osVersion = Build.VERSION.RELEASE ?: "${Build.VERSION.SDK_INT}",
            deviceBrand = Build.MANUFACTURER.orEmpty().trim(),
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            layoutMode = settings.dashboardLayout.name,
            habitCount = habits.size,
            buildCount = habits.count { it.habitTypeEnum() == HabitType.BUILD },
            quitCount = habits.count { it.habitTypeEnum() == HabitType.QUIT },
            tickCount = habits.count { it.trackingTypeEnum() == TrackingType.TICK },
            countTypeCount = habits.count { it.trackingTypeEnum() == TrackingType.COUNT },
            timerCount = habits.count { it.trackingTypeEnum() == TrackingType.TIMER },
            checklistCount = habits.count { it.trackingTypeEnum() == TrackingType.CHECKLIST },
            everydayCount = habits.count { it.frequencyTypeEnum() == FrequencyType.EVERYDAY },
            weeklyCount = habits.count { it.frequencyTypeEnum() == FrequencyType.SPECIFIC_DAYS_OF_WEEK },
            monthlyCount = habits.count { it.frequencyTypeEnum() == FrequencyType.SPECIFIC_DAYS_OF_MONTH },
            xdaysCount = habits.count { it.frequencyTypeEnum() == FrequencyType.SOME_DAYS_PER_PERIOD },
            remindersEnabledCount = habits.count { it.reminderEnabled },
            appLockEnabled = settings.appLockEnabled,
            widgetsCount = countActiveWidgets(context),
            freezesUsedTotal = logs.count { it.isFrozen },
            focusSessionsTotal = logs.count { it.timerSecondsSpent > 0 },
            notifPermissionGranted = notifGranted
        )
    }

    fun buildFeedbackMetadata(
        context: Context,
        settings: UserSettings,
        habitCount: Int
    ): Map<String, String> = mapOf(
        "appVersion" to BuildConfig.VERSION_NAME,
        "android" to (Build.VERSION.RELEASE ?: "${Build.VERSION.SDK_INT}"),
        "device" to "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        "layout" to settings.dashboardLayout.name,
        "habits" to habitCount.toString(),
        "widgets" to countActiveWidgets(context).toString(),
        "appLock" to if (settings.appLockEnabled) "on" else "off"
    )
}
