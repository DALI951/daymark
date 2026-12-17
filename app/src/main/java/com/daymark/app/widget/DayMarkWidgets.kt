package com.daymark.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.daymark.app.MainActivity
import com.daymark.app.data.db.DayMarkDatabase
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.reminders.HabitReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HabitIdParamKey = ActionParameters.Key<Long>("habit_id")

class ToggleHabitWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val habitId = parameters[HabitIdParamKey] ?: return
        val db = DayMarkDatabase.getInstance(context)
        val dao = db.dao()
        val habit = dao.getHabitById(habitId) ?: return
        val todayEpoch = LocalDate.now().toEpochDay()
        val existing = dao.getLog(habitId, todayEpoch)
        val nowDone = !(existing?.isCompleted == true)
        dao.upsertLog(
            HabitLogEntity(
                habitId = habitId,
                epochDay = todayEpoch,
                completedCount = if (nowDone) habit.targetCount.coerceAtLeast(1) else 0,
                isCompleted = nowDone,
                note = existing?.note.orEmpty(),
                isFrozen = false,
                timerSecondsSpent = existing?.timerSecondsSpent ?: 0
            )
        )
        if (nowDone) {
            HabitReminderScheduler.onHabitCompletedOrFrozenToday(context, habit)
        } else if (habit.reminderEnabled && !habit.isArchived) {
            HabitReminderScheduler.schedule(context, habit)
        }
        DayMarkWidgetUpdater.updateAll(context)
    }
}

object DayMarkWidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching { ToggleHabitWidget().updateAll(context) }
        runCatching { MonthHabitWidget().updateAll(context) }
        runCatching { StreakHabitWidget().updateAll(context) }
        runCatching { ListHabitWidget().updateAll(context) }
    }
}

private suspend fun loadWidgetSnapshot(context: Context): Pair<List<HabitEntity>, List<HabitLogEntity>> =
    withContext(Dispatchers.IO) {
        val dao = DayMarkDatabase.getInstance(context).dao()
        dao.getActiveHabitsSync() to dao.getAllLogsSync()
    }

private fun resolveWidgetHabit(context: Context, glanceId: GlanceId, habits: List<HabitEntity>): HabitEntity? {
    val widgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) }.getOrNull()
    val pickedId = widgetId?.let { WidgetHabitStore.getHabitId(context, it) }
    return pickedId?.let { id -> habits.firstOrNull { it.id == id } } ?: habits.firstOrNull()
}

// 1. Toggle Widget (2x2)
class ToggleHabitWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (habits, logs) = loadWidgetSnapshot(context)
        val habit = resolveWidgetHabit(context, id, habits)
        val today = LocalDate.now()
        val stats = habit?.let { HabitStreakEngine.computeStats(it, logs, today) }

        provideContent {
            ToggleWidgetContent(habit = habit, streak = stats?.currentStreak ?: 0, doneToday = stats?.completedToday ?: false)
        }
    }
}

@Composable
private fun ToggleWidgetContent(habit: HabitEntity?, streak: Int, doneToday: Boolean) {
    val bg = Color(0xFF111111)
    val accent = habit?.let { Color(it.colorHex) } ?: Color(0xFFFFD600)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(bg)
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = habit?.title ?: "Add a Habit",
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold),
            maxLines = 2
        )
        Spacer(GlanceModifier.defaultWeight())
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "$streak",
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = if (streak == 1) "DAY" else "DAYS",
                    style = TextStyle(color = ColorProvider(Color(0xFF8E8E93)), fontSize = 10.sp)
                )
            }
            if (habit != null) {
                Box(
                    modifier = GlanceModifier
                        .size(38.dp)
                        .cornerRadius(19.dp)
                        .background(if (doneToday) accent else Color(0xFF252525))
                        .clickable(
                            actionRunCallback<ToggleHabitWidgetAction>(
                                actionParametersOf(HabitIdParamKey to habit.id)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (doneToday) "✓" else "+",
                        style = TextStyle(
                            color = ColorProvider(if (doneToday) Color(0xFF111111) else accent),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

class ToggleHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ToggleHabitWidget()
}

// 2. Month Calendar Widget (3x3)
class MonthHabitWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (habits, logs) = loadWidgetSnapshot(context)
        val habit = resolveWidgetHabit(context, id, habits)
        val today = LocalDate.now()
        val ym = YearMonth.from(today)
        val stats = habit?.let { HabitStreakEngine.computeStats(it, logs, today) }
        val doneDays = habit?.let { h ->
            logs.filter { it.habitId == h.id && it.isCompleted }.map { it.epochDay }.toSet()
        }.orEmpty()
        val frozenDays = habit?.let { h ->
            logs.filter { it.habitId == h.id && it.isFrozen && !it.isCompleted }.map { it.epochDay }.toSet()
        }.orEmpty()

        provideContent {
            val accent = habit?.let { Color(it.colorHex) } ?: Color(0xFFFFD600)
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(20.dp)
                    .background(Color(0xFF111111))
                    .padding(12.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = ym.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)),
                            style = TextStyle(color = ColorProvider(Color(0xFF9E9E9E)), fontSize = 11.sp)
                        )
                        Text(
                            text = habit?.title ?: "DayMark",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${stats?.currentStreak ?: 0}d",
                        style = TextStyle(color = ColorProvider(accent), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(GlanceModifier.height(8.dp))
                val days = ym.lengthOfMonth()
                val rows = (days + 6) / 7
                for (r in 0 until rows) {
                    Row(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        for (c in 0 until 7) {
                            val dNum = r * 7 + c + 1
                            if (dNum <= days) {
                                val date = ym.atDay(dNum)
                                val done = date.toEpochDay() in doneDays
                                val frozen = date.toEpochDay() in frozenDays
                                val scheduled = habit == null || HabitStreakEngine.isScheduledOn(habit, date)
                                val cellColor = when {
                                    done -> accent
                                    frozen -> Color(0xFF4FC3F7)
                                    date.isAfter(today) -> Color(0xFF1C1C1C)
                                    scheduled -> accent.copy(alpha = 0.2f)
                                    else -> accent.copy(alpha = 0.06f)
                                }
                                Box(
                                    modifier = GlanceModifier
                                        .size(16.dp)
                                        .cornerRadius(4.dp)
                                        .background(cellColor)
                                ) {}
                                if (c < 6) Spacer(GlanceModifier.defaultWeight())
                            } else {
                                Spacer(GlanceModifier.size(16.dp))
                                if (c < 6) Spacer(GlanceModifier.defaultWeight())
                            }
                        }
                    }
                }
            }
        }
    }
}

class MonthHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthHabitWidget()
}

// 3. Streak Heatmap Widget (4x2)
class StreakHabitWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (habits, logs) = loadWidgetSnapshot(context)
        val habit = resolveWidgetHabit(context, id, habits)
        val today = LocalDate.now()
        val stats = habit?.let { HabitStreakEngine.computeStats(it, logs, today) }
        val doneDays = habit?.let { h ->
            logs.filter { it.habitId == h.id && it.isCompleted }.map { it.epochDay }.toSet()
        }.orEmpty()
        val frozenDays = habit?.let { h ->
            logs.filter { it.habitId == h.id && it.isFrozen && !it.isCompleted }.map { it.epochDay }.toSet()
        }.orEmpty()

        provideContent {
            val accent = habit?.let { Color(it.colorHex) } ?: Color(0xFFEF5350)
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(20.dp)
                    .background(Color(0xFF111111))
                    .padding(12.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = habit?.title ?: "DayMark Streak",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = "Last 12 weeks",
                            style = TextStyle(color = ColorProvider(Color(0xFF8E8E93)), fontSize = 10.sp)
                        )
                    }
                    Text(
                        text = "${stats?.currentStreak ?: 0} DAYS",
                        style = TextStyle(color = ColorProvider(accent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(GlanceModifier.height(8.dp))
                val weeks = 12
                val start = today.minusDays((weeks * 7 - 1).toLong())
                for (r in 0 until 7) {
                    Row(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 1.dp)) {
                        for (c in 0 until weeks) {
                            val d = start.plusDays((c * 7 + r).toLong())
                            val done = d.toEpochDay() in doneDays
                            val frozen = d.toEpochDay() in frozenDays
                            val scheduled = habit == null || HabitStreakEngine.isScheduledOn(habit, d)
                            val col = when {
                                done -> accent
                                frozen -> Color(0xFF4FC3F7)
                                d.isAfter(today) -> Color(0xFF1A1A1A)
                                scheduled -> accent.copy(alpha = 0.18f)
                                else -> accent.copy(alpha = 0.05f)
                            }
                            Box(
                                modifier = GlanceModifier
                                    .size(9.dp)
                                    .cornerRadius(2.dp)
                                    .background(col)
                            ) {}
                            if (c < weeks - 1) Spacer(GlanceModifier.defaultWeight())
                        }
                    }
                }
            }
        }
    }
}

class StreakHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakHabitWidget()
}

// 4. Today List Widget (4x3)
class ListHabitWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (allHabits, logs) = loadWidgetSnapshot(context)
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val habits = allHabits.filter { HabitStreakEngine.isVisibleForDay(it, logs, today) }
        val doneHabitIds = logs.filter { it.epochDay == todayEpoch && it.isCompleted }.map { it.habitId }.toSet()

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(20.dp)
                    .background(Color(0xFF111111))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity<MainActivity>()),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "Today",
                        style = TextStyle(color = ColorProvider(Color(0xFF9E9E9E)), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = "DayMark",
                        style = TextStyle(color = ColorProvider(Color(0xFFFFD600)), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(GlanceModifier.height(8.dp))
                if (habits.isEmpty()) {
                    Text(
                        text = if (allHabits.isEmpty()) {
                            "No habits yet — tap to open DayMark"
                        } else {
                            "Rest day — nothing scheduled today ✓"
                        },
                        style = TextStyle(color = ColorProvider(Color(0xFF8E8E93)), fontSize = 13.sp),
                        modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>())
                    )
                } else {
                    habits.take(5).forEach { habit ->
                        val done = habit.id in doneHabitIds
                        val hc = Color(habit.colorHex)
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.Vertical.CenterVertically
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .width(3.dp)
                                    .height(22.dp)
                                    .cornerRadius(2.dp)
                                    .background(hc)
                            ) {}
                            Spacer(GlanceModifier.width(10.dp))
                            Text(
                                text = habit.title,
                                style = TextStyle(
                                    color = ColorProvider(if (done) Color(0xFF7A7A7A) else Color.White),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .clickable(actionStartActivity<MainActivity>())
                            )
                            Box(
                                modifier = GlanceModifier
                                    .size(26.dp)
                                    .cornerRadius(13.dp)
                                    .background(if (done) hc else Color(0xFF232323))
                                    .clickable(
                                        actionRunCallback<ToggleHabitWidgetAction>(
                                            actionParametersOf(HabitIdParamKey to habit.id)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✓",
                                    style = TextStyle(
                                        color = ColorProvider(if (done) Color(0xFF111111) else hc),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class ListHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ListHabitWidget()
}
