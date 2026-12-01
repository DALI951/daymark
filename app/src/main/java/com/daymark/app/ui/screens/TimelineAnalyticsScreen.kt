package com.daymark.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/**
 * Exact vertical Milestone Timeline matching Screenshot_20261201_213611 (zero extra tabs/clutter, no Crown).
 */
@Composable
fun TimelineAnalyticsScreen(
    uiState: DayMarkUiState,
    onOpenHabitDetail: (Long) -> Unit,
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

    val message = remember(event) {
        when (event.kind) {
            TimelineEventKind.STREAK_UNLOCKED -> "Unlocked ${event.streakDays} day streak"
            TimelineEventKind.ONGOING_STREAK -> "${event.streakDays} day ongoing streak"
            TimelineEventKind.STREAK_ENDED -> "${event.streakDays} day streak ended"
            else -> event.message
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
                else -> Icon(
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
