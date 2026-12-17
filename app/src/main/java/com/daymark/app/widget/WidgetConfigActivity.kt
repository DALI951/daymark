package com.daymark.app.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.db.DayMarkDatabase
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.ui.theme.DayMarkTheme
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object WidgetHabitStore {
    private const val PREFS = "daymark_widget_prefs"

    fun setHabitId(context: Context, appWidgetId: Int, habitId: Long) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong("widget_habit_$appWidgetId", habitId)
            .apply()
    }

    fun getHabitId(context: Context, appWidgetId: Int): Long? {
        val v = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong("widget_habit_$appWidgetId", -1L)
        return if (v > 0L) v else null
    }
}

class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            DayMarkTheme {
                val colors = LocalDayMarkColors.current
                val scope = rememberCoroutineScope()
                var habits by remember { mutableStateOf<List<HabitEntity>>(emptyList()) }
                var loaded by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    habits = withContext(Dispatchers.IO) {
                        DayMarkDatabase.getInstance(applicationContext).dao().getActiveHabitsSync()
                    }
                    loaded = true
                }

                fun selectHabitAndFinish(habitId: Long) {
                    WidgetHabitStore.setHabitId(applicationContext, appWidgetId, habitId)
                    scope.launch {
                        DayMarkWidgetUpdater.updateAll(applicationContext)
                        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, result)
                        finish()
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text("Choose Habit for Widget", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Pick which habit this Home Screen widget tracks.", fontSize = 13.sp, color = colors.textSecondary)
                    Spacer(Modifier.height(16.dp))

                    if (loaded && habits.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surface)
                                .clickable { selectHabitAndFinish(-1L) }
                                .padding(20.dp)
                        ) {
                            Text("No habits yet — tap here to add widget and auto-sync your first habit.", color = colors.textSecondary, fontSize = 14.sp)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(habits, key = { it.id }) { habit ->
                                val accent = Color(habit.colorHex)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                                        .clickable { selectHabitAndFinish(habit.id) }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(HabitIcons.resolve(habit.iconKey), null, tint = accent, modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(habit.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(habit.frequencyTypeEnum().label, fontSize = 12.sp, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
