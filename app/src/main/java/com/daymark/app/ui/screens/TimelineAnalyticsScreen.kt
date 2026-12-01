package com.daymark.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.domain.TimelineEvent
import com.daymark.app.domain.TimelineEventKind
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.components.StreakMedalBadge
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pixel-faithful vertical Milestone Timeline matching Screenshot_20261201_213611:
 * Pure black canvas, continuous left rail, solid habit-colored circular icon nodes,
 * centered month/year headers, and single-line tinted horizontal event cards with right-aligned dates.
 */
@Composable
fun TimelineAnalyticsScreen(
    uiState: DayMarkUiState,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenShareProgress: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalDayMarkColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        DayMarkTopBar(
            dateText = HabitStreakEngine.formatOrdinalDayMonth(uiState.today),
            onOpenAnalytics = onOpenAnalytics,
            onOpenShareProgress = onOpenShareProgress,
            onOpenSettings = onOpenSettings
        )

        TimelineFeedContent(
            events = uiState.timelineEvents,
            onOpenHabitDetail = onOpenHabitDetail
        )
    }
}

@Composable
private fun TimelineFeedContent(
    events: List<TimelineEvent>,
    onOpenHabitDetail: (Long) -> Unit
) {
    val colors = LocalDayMarkColors.current
    if (events.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                Text("No timeline milestones yet", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Start tracking habits to see your streak milestones here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val grouped = remember(events) {
        events.groupBy { HabitStreakEngine.formatMonthHeader(it.date) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Continuous vertical rail centered precisely behind the 42.dp circles (14dp start + 21dp radius - 2dp half width = 33dp)
        Box(
            modifier = Modifier
                .padding(start = 33.dp)
                .width(4.dp)
                .fillMaxHeight()
                .background(if (colors.isDark) Color(0xFF1A1A1A) else Color(0xFFE0E0E0))
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 100.dp)
        ) {
            grouped.forEach { (monthHeader, monthEvents) ->
                item(key = "month_$monthHeader") {
                    Text(
                        text = monthHeader,
                        fontSize = 17.sp,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 10.dp)
                    )
                }

                items(monthEvents, key = { it.id }) { event ->
                    TimelineEventRow(
                        event = event,
                        onClick = { onOpenHabitDetail(event.habitId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineEventRow(
    event: TimelineEvent,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habitColor = Color(event.habitColorHex)
    val pillBg = when (event.kind) {
        TimelineEventKind.TASK_STARTED -> if (colors.isDark) Color(0xFF111111) else colors.surface
        else -> habitColor.copy(alpha = if (colors.isDark) 0.14f else 0.16f)
    }
    val textColor = when (event.kind) {
        TimelineEventKind.TASK_STARTED -> colors.textPrimary
        else -> habitColor
    }

    // Reference uses "Unlocked 1 day streak" / "1 day ongoing streak" cleanly on a single line
    val message = remember(event) {
        when (event.kind) {
            TimelineEventKind.STREAK_UNLOCKED -> "Unlocked ${event.streakDays} day streak"
            TimelineEventKind.ONGOING_STREAK -> "${event.streakDays} day ongoing streak"
            TimelineEventKind.STREAK_ENDED -> "${event.streakDays} day streak ended"
            TimelineEventKind.TASK_STARTED -> "Task Started"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular habit node sitting directly on the vertical rail
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(habitColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = HabitIcons.resolve(event.habitIconKey),
                contentDescription = event.habitTitle,
                tint = contrastContentColor(habitColor),
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        // Single-line tinted horizontal pill card matching Screenshot_20261201_213611
        Row(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(pillBg)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (event.kind) {
                TimelineEventKind.STREAK_UNLOCKED -> StreakMedalBadge(size = 26.dp)
                TimelineEventKind.ONGOING_STREAK, TimelineEventKind.STREAK_ENDED -> Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = habitColor,
                    modifier = Modifier.size(24.dp)
                )
                TimelineEventKind.TASK_STARTED -> Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = habitColor,
                    modifier = Modifier.size(23.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Text(
                text = message,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(Modifier.width(8.dp))

            Text(
                text = HabitStreakEngine.formatShortDate(event.date),
                fontSize = 13.sp,
                color = colors.textMuted
            )
        }
    }
}

/**
 * Full-screen Analytics & Insights screen accessible from the top bar chart icon.
 */
@Composable
fun AnalyticsScreen(
    uiState: DayMarkUiState,
    onBack: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val colors = LocalDayMarkColors.current
    BackHandler { onBack() }

    val habits = uiState.habits
    val totalCheckIns = remember(uiState.allLogs) { uiState.allLogs.count { it.isCompleted } }
    val activeStreaks = remember(habits) { habits.count { it.stats.currentStreak > 0 } }
    val bestStreak = remember(habits) { habits.maxOfOrNull { it.stats.bestStreak } ?: 0 }
    val avgRate = remember(habits) {
        if (habits.isEmpty()) 0 else habits.map { it.stats.completionRatePercent }.average().toInt()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Text("Analytics", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AnalyticsKpiTile("Completion Rate", "$avgRate%", colors.accent, Modifier.weight(1f))
                    AnalyticsKpiTile("Total Check-ins", "$totalCheckIns", colors.textPrimary, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AnalyticsKpiTile("Active Streaks", "$activeStreaks", colors.textPrimary, Modifier.weight(1f))
                    AnalyticsKpiTile("Best Streak", "${bestStreak}d", colors.accent, Modifier.weight(1f))
                }
            }

            item {
                val last7 = remember(uiState.today, uiState.allLogs) {
                    val completedByDay = uiState.allLogs.filter { it.isCompleted }.groupingBy { it.epochDay }.eachCount()
                    (6 downTo 0).map { offset ->
                        val d = uiState.today.minusDays(offset.toLong())
                        d to (completedByDay[d.toEpochDay()] ?: 0)
                    }
                }
                val maxBar = (last7.maxOfOrNull { it.second } ?: 1).coerceAtLeast(habits.size.coerceAtLeast(1))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Last 7 Days Activity", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(14.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                        ) {
                            val barW = size.width / 11f
                            val gap = (size.width - barW * 7) / 6f
                            last7.forEachIndexed { idx, (_, count) ->
                                val x = idx * (barW + gap)
                                drawRoundRect(
                                    color = colors.surfaceElevated,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barW, size.height),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                                val ratio = (count.toFloat() / maxBar.toFloat()).coerceIn(0f, 1f)
                                val h = (size.height * ratio).coerceAtLeast(if (count > 0) 8.dp.toPx() else 0f)
                                if (h > 0f) {
                                    drawRoundRect(
                                        color = colors.accent,
                                        topLeft = Offset(x, size.height - h),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            val fmt = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
                            last7.forEach { (date, count) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(date.format(fmt), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    Text("$count", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                }
                            }
                        }
                    }
                }
            }

            item {
                val countsByEpoch = remember(uiState.allLogs) {
                    uiState.allLogs.filter { it.isCompleted }.groupingBy { it.epochDay }.eachCount()
                }
                val maxDaily = (habits.size).coerceAtLeast(1)
                val weeks = 14
                val totalDays = weeks * 7
                val startDate = remember(uiState.today) {
                    val endOffset = 7 - uiState.today.dayOfWeek.value
                    uiState.today.plusDays(endOffset.toLong()).minusDays((totalDays - 1).toLong())
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Consistency Heatmap", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(12.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                        ) {
                            val gap = 4.dp.toPx()
                            val cellSize = minOf((size.width - gap * (weeks - 1)) / weeks, (size.height - gap * 6) / 7f)
                            val offsetX = (size.width - (cellSize * weeks + gap * (weeks - 1))) / 2f
                            val cr = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            for (c in 0 until weeks) {
                                for (r in 0 until 7) {
                                    val d = startDate.plusDays((c * 7 + r).toLong())
                                    val cnt = countsByEpoch[d.toEpochDay()] ?: 0
                                    val intensity = (cnt.toFloat() / maxDaily.toFloat()).coerceIn(0f, 1f)
                                    val cellColor = when {
                                        d.isAfter(uiState.today) -> colors.background
                                        cnt == 0 -> colors.surfaceElevated
                                        else -> colors.accent.copy(alpha = 0.28f + intensity * 0.72f)
                                    }
                                    drawRoundRect(
                                        color = cellColor,
                                        topLeft = Offset(offsetX + c * (cellSize + gap), r * (cellSize + gap)),
                                        size = Size(cellSize, cellSize),
                                        cornerRadius = cr
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (habits.isNotEmpty()) {
                item {
                    Text(
                        "Habit Performance",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(habits.sortedByDescending { it.stats.completionRatePercent }, key = { "perf_${it.habit.id}" }) { item ->
                    val hc = Color(item.habit.colorHex)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenHabitDetail(item.habit.id) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        HabitIcons.resolve(item.habit.iconKey),
                                        contentDescription = null,
                                        tint = hc,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(item.habit.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                }
                                Text(
                                    "${item.stats.completionRatePercent}% · ${item.stats.currentStreak}d",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = hc
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { item.stats.completionRatePercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = hc,
                                trackColor = colors.surfaceElevated
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = valueColor)
        }
    }
}
