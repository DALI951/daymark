package com.daymark.app.system

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.daymark.app.MainActivity
import com.daymark.app.data.db.DayMarkDatabase
import com.daymark.app.domain.HabitStreakEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Android Quick Settings Tile:
 * - Displays today's live due habit count directly in the notification shade
 * - Single tap launches DayMark's Routine Runner / Quick Check-In immediately
 */
class DayMarkQuickTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val (dueCount, totalCount) = runCatching {
                val dao = DayMarkDatabase.getInstance(applicationContext).dao()
                val habits = dao.getActiveHabitsSync()
                val logs = dao.getAllLogsSync()
                val today = LocalDate.now()
                val scheduled = habits.filter { HabitStreakEngine.isVisibleForDay(it, logs, today) }
                val due = habits.filter { HabitStreakEngine.isDueOn(it, logs, today) }
                due.size to scheduled.size
            }.getOrDefault(0 to 0)

            val tile = qsTile ?: return@launch
            tile.label = "DayMark"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = when {
                    totalCount == 0 -> "Open habits"
                    dueCount == 0 -> "Perfect Day!"
                    else -> "$dueCount due today"
                }
            }
            tile.state = if (totalCount > 0 && dueCount == 0) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_SHORTCUT
            putExtra(EXTRA_SHORTCUT_ROUTE, "routine")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                701,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launchIntent)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SHORTCUT = "com.daymark.app.ACTION_SHORTCUT"
        const val EXTRA_SHORTCUT_ROUTE = "shortcut_route"
    }
}
