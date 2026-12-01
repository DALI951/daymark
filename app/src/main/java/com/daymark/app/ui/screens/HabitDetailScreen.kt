package com.daymark.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HabitDetailScreen(
    item: HabitWithDetails,
    today: LocalDate,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onToggleDate: (LocalDate) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habit = item.habit
    val habitColor = Color(habit.colorHex)
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (showDeleteConfirm) showDeleteConfirm = false else onBack()
    }

    val logsByEpoch = remember(item.logs) { item.logs.associateBy { it.epochDay } }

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
            Text(
                text = habit.title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit Habit", tint = colors.textPrimary)
            }
            IconButton(onClick = onArchive) {
                Icon(Icons.Rounded.Archive, contentDescription = "Archive Habit", tint = colors.textSecondary)
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete Habit", tint = colors.danger)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity header card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(habitColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            HabitIcons.resolve(habit.iconKey),
                            contentDescription = null,
                            tint = habitColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(habit.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        if (habit.description.isNotBlank()) {
                            Text(habit.description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${habit.habitTypeEnum().label} · ${habit.frequencyTypeEnum().label} · ${habit.trackingTypeEnum().label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = habitColor
                        )
                    }
                }
            }

            // 4 KPI Cards
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatKpiCard("Current Streak", "${item.stats.currentStreak}d", habitColor, Modifier.weight(1f))
                StatKpiCard("Best Streak", "${item.stats.bestStreak}d", colors.textPrimary, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatKpiCard("Total Done", "${item.stats.totalCompleted}", colors.textPrimary, Modifier.weight(1f))
                StatKpiCard("Completion", "${item.stats.completionRatePercent}%", habitColor, Modifier.weight(1f))
            }

            // Interactive Monthly Calendar
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous Month", tint = colors.textPrimary)
                        }
                        Text(
                            text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next Month", tint = colors.textPrimary)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Text(
                                text = d,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    val firstDay = currentMonth.atDay(1)
                    val leadingBlanks = firstDay.dayOfWeek.value - 1
                    val daysInMonth = currentMonth.lengthOfMonth()
                    val totalCells = leadingBlanks + daysInMonth
                    val rows = (totalCells + 6) / 7

                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val date = currentMonth.atDay(dayNum)
                                    val isFuture = date.isAfter(today)
                                    val isDone = logsByEpoch[date.toEpochDay()]?.isCompleted == true
                                    val isToday = date == today
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isDone -> habitColor
                                                    isFuture -> Color.Transparent
                                                    else -> colors.surfaceElevated
                                                }
                                            )
                                            .border(
                                                width = if (isToday) 1.5.dp else 0.dp,
                                                color = if (isToday) colors.textPrimary else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable(enabled = !isFuture) { onToggleDate(date) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 13.sp,
                                            fontWeight = if (isDone || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isDone -> contrastContentColor(habitColor)
                                                isFuture -> colors.textMuted
                                                else -> colors.textPrimary
                                            }
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap any past or present day to toggle check-in",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }

            // Weekly Consistency Bar Chart
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Weekday Consistency", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(14.dp))
                    val dayCounts = remember(item.logs) {
                        val counts = IntArray(7)
                        item.logs.filter { it.isCompleted }.forEach { log ->
                            val dow = LocalDate.ofEpochDay(log.epochDay).dayOfWeek.value - 1
                            counts[dow]++
                        }
                        counts
                    }
                    val maxVal = (dayCounts.maxOrNull() ?: 1).coerceAtLeast(1)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        val barW = size.width / 11f
                        val spacing = (size.width - barW * 7) / 6f
                        for (i in 0 until 7) {
                            val ratio = dayCounts[i].toFloat() / maxVal.toFloat()
                            val x = i * (barW + spacing)
                            // Background track
                            drawRoundRect(
                                color = habitColor.copy(alpha = 0.14f),
                                topLeft = Offset(x, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            val h = (size.height * ratio).coerceAtLeast(if (dayCounts[i] > 0) 8.dp.toPx() else 0f)
                            if (h > 0f) {
                                drawRoundRect(
                                    color = habitColor,
                                    topLeft = Offset(x, size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                            Text(d, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                }
            }

            // Recent Notes
            val notedLogs = remember(item.logs) { item.logs.filter { it.note.isNotBlank() }.take(10) }
            if (notedLogs.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Recent Notes", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        notedLogs.forEach { log ->
                            val d = LocalDate.ofEpochDay(log.epochDay)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = d.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = habitColor
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(log.note, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface,
            title = { Text("Delete Habit?", color = colors.textPrimary) },
            text = { Text("This will permanently remove \"${habit.title}\" and all its history.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("Delete", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatKpiCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        modifier = modifier.border(1.dp, colors.border, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = valueColor)
        }
    }
}
