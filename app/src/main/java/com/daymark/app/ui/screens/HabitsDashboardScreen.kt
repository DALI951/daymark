package com.daymark.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.DashboardLayout
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.TrackingType
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.components.AddNoteDialog
import com.daymark.app.ui.components.ChecklistCheckInDialog
import com.daymark.app.ui.components.CountQuickLogDialog
import com.daymark.app.ui.components.HabitHeatmapGrid
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HabitsDashboardScreen(
    uiState: DayMarkUiState,
    onSelectDate: (LocalDate) -> Unit,
    onToggleHabit: (HabitEntity, LocalDate) -> Unit,
    onSetHabitCount: (HabitEntity, LocalDate, Int) -> Unit,
    onToggleChecklistItem: (HabitEntity, LocalDate, Int) -> Unit,
    onSaveNote: (Long, LocalDate, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenShareProgress: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddHabit: () -> Unit,
    onImportBackup: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    var noteHabit by remember { mutableStateOf<HabitWithDetails?>(null) }
    var checklistHabit by remember { mutableStateOf<HabitWithDetails?>(null) }
    var countHabit by remember { mutableStateOf<HabitWithDetails?>(null) }

    fun handleHabitAction(item: HabitWithDetails) {
        when (item.habit.trackingTypeEnum()) {
            TrackingType.CHECKLIST -> {
                if (item.habit.checklistItems().isNotEmpty()) checklistHabit = item
                else onToggleHabit(item.habit, uiState.selectedDate)
            }
            TrackingType.COUNT -> countHabit = item
            TrackingType.TICK -> onToggleHabit(item.habit, uiState.selectedDate)
        }
    }

    val selectedDate = uiState.selectedDate
    val today = uiState.today

    val filtered = remember(uiState.habits, uiState.selectedCategoryId, uiState.settings.dashboardLayout, selectedDate) {
        val byCategory = uiState.selectedCategoryId?.let { cid ->
            uiState.habits.filter { it.habit.categoryId == cid }
        } ?: uiState.habits

        if (uiState.settings.dashboardLayout == DashboardLayout.AGENDA) {
            byCategory.filter { HabitStreakEngine.isScheduledOn(it.habit, selectedDate) }
        } else {
            byCategory
        }
    }

    val scheduledForSelected = remember(uiState.habits, selectedDate) {
        uiState.habits.filter { HabitStreakEngine.isScheduledOn(it.habit, selectedDate) }
    }
    val completedForSelected = remember(scheduledForSelected) {
        scheduledForSelected.count { it.todayLog?.isCompleted == true }
    }

    val headerPrefix = if (selectedDate == today) {
        "Today"
    } else {
        selectedDate.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Exact reference top bar: "Today, 1st Dec" + 3 borderless circular buttons (Analytics, Share, Settings)
        DayMarkTopBar(
            prefixText = headerPrefix,
            dateText = HabitStreakEngine.formatOrdinalDayMonth(selectedDate),
            onTitleClick = { if (selectedDate != today) onSelectDate(today) },
            onOpenAnalytics = onOpenAnalytics,
            onOpenShareProgress = onOpenShareProgress,
            onOpenSettings = onOpenSettings
        )

        // Top 7-day strip with circular per-day progress rings + Daily Progress bar
        WeekDayProgressStrip(
            selectedDate = selectedDate,
            today = today,
            weekStartDayIso = uiState.settings.weekStartDay,
            habits = uiState.habits.map { it.habit },
            allLogs = uiState.allLogs,
            onSelectDate = onSelectDate
        )

        DailyProgressBarRow(
            selectedDate = selectedDate,
            today = today,
            completed = completedForSelected,
            total = scheduledForSelected.size,
            onJumpToday = { onSelectDate(today) }
        )

        if (uiState.categories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
            ) {
                item {
                    CategoryChip(
                        label = "All",
                        selected = uiState.selectedCategoryId == null,
                        dotColor = colors.accent,
                        onClick = { onSelectCategory(null) }
                    )
                }
                items(uiState.categories, key = { it.id }) { cat ->
                    CategoryChip(
                        label = cat.name,
                        selected = uiState.selectedCategoryId == cat.id,
                        dotColor = Color(cat.colorHex),
                        onClick = { onSelectCategory(cat.id) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyHabitsState(
                isAgenda = uiState.settings.dashboardLayout == DashboardLayout.AGENDA && uiState.habits.isNotEmpty(),
                onAddHabit = onOpenAddHabit,
                onImportBackup = onImportBackup
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (uiState.settings.dashboardLayout) {
                    DashboardLayout.AGENDA -> {
                        val todo = filtered.filter { it.todayLog?.isCompleted != true }
                        val done = filtered.filter { it.todayLog?.isCompleted == true }
                        if (todo.isNotEmpty()) {
                            item(key = "hdr_todo") {
                                Text(
                                    text = "TO DO (${todo.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                                )
                            }
                            item(key = "todo_group") {
                                HabitListGroupCard(
                                    items = todo,
                                    showAddNote = uiState.settings.showAddNoteButton,
                                    onCardClick = onOpenHabitDetail,
                                    onCheckClick = { item -> handleHabitAction(item) },
                                    onNoteClick = { noteHabit = it }
                                )
                            }
                        }
                        if (done.isNotEmpty()) {
                            item(key = "hdr_done") {
                                Text(
                                    text = "COMPLETED (${done.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                                )
                            }
                            item(key = "done_group") {
                                HabitListGroupCard(
                                    items = done,
                                    showAddNote = uiState.settings.showAddNoteButton,
                                    onCardClick = onOpenHabitDetail,
                                    onCheckClick = { item -> handleHabitAction(item) },
                                    onNoteClick = { noteHabit = it }
                                )
                            }
                        }
                    }

                    DashboardLayout.LIST -> {
                        // Grouped list container matching the sleek List Widget aesthetic in Screenshot_20261201_213651
                        item(key = "list_group") {
                            HabitListGroupCard(
                                items = filtered,
                                showAddNote = uiState.settings.showAddNoteButton,
                                onCardClick = onOpenHabitDetail,
                                onCheckClick = { item -> handleHabitAction(item) },
                                onNoteClick = { noteHabit = it }
                            )
                        }
                    }

                    DashboardLayout.GRID -> {
                        items(filtered, key = { it.habit.id }) { item ->
                            HabitGridStreakCard(
                                item = item,
                                today = today,
                                selectedDate = selectedDate,
                                showAddNote = uiState.settings.showAddNoteButton,
                                onCardClick = { onOpenHabitDetail(item.habit.id) },
                                onCheckClick = { handleHabitAction(item) },
                                onNoteClick = { noteHabit = item }
                            )
                        }
                    }
                }
            }
        }
    }

    noteHabit?.let { target ->
        AddNoteDialog(
            habitTitle = target.habit.title,
            initialNote = target.todayLog?.note.orEmpty(),
            onDismiss = { noteHabit = null },
            onSave = { note ->
                onSaveNote(target.habit.id, selectedDate, note)
                noteHabit = null
            }
        )
    }

    checklistHabit?.let { target ->
        val fresh = uiState.habits.firstOrNull { it.habit.id == target.habit.id } ?: target
        ChecklistCheckInDialog(
            habit = fresh.habit,
            log = fresh.todayLog,
            onToggleItem = { idx -> onToggleChecklistItem(fresh.habit, selectedDate, idx) },
            onDismiss = { checklistHabit = null }
        )
    }

    countHabit?.let { target ->
        val fresh = uiState.habits.firstOrNull { it.habit.id == target.habit.id } ?: target
        CountQuickLogDialog(
            habit = fresh.habit,
            currentCount = fresh.todayLog?.completedCount ?: 0,
            onDismiss = { countHabit = null },
            onSaveCount = { newCount -> onSetHabitCount(fresh.habit, selectedDate, newCount) }
        )
    }
}

@Composable
private fun WeekDayProgressStrip(
    selectedDate: LocalDate,
    today: LocalDate,
    weekStartDayIso: Int,
    habits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onSelectDate: (LocalDate) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val startDow = DayOfWeek.of(weekStartDayIso.coerceIn(1, 7))
    val weekStart = remember(selectedDate, startDow) {
        val diff = (selectedDate.dayOfWeek.value - startDow.value + 7) % 7
        selectedDate.minusDays(diff.toLong())
    }
    val weekDays = remember(weekStart) { (0L..6L).map { weekStart.plusDays(it) } }

    val completedByDay = remember(allLogs) {
        allLogs.filter { it.isCompleted }.groupBy { it.epochDay }.mapValues { (_, v) -> v.map { it.habitId }.toSet() }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = "Previous Week",
            tint = colors.textMuted,
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .clickable { onSelectDate(selectedDate.minusDays(7)) }
                .padding(2.dp)
        )

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            weekDays.forEach { day ->
                val isSelected = day == selectedDate
                val isToday = day == today
                val isFuture = day.isAfter(today)
                val scheduled = habits.filter { HabitStreakEngine.isScheduledOn(it, day) }
                val doneSet = completedByDay[day.toEpochDay()].orEmpty()
                val doneCount = scheduled.count { it.id in doneSet }
                val ratio = if (scheduled.isEmpty()) 0f else (doneCount.toFloat() / scheduled.size.toFloat()).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) colors.surface else Color.Transparent)
                        .clickable(enabled = !isFuture) { onSelectDate(day) }
                        .padding(horizontal = 7.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day.dayOfWeek.name.first().toString(),
                        fontSize = 11.sp,
                        color = when {
                            isSelected -> colors.accent
                            isFuture -> colors.textMuted.copy(alpha = 0.5f)
                            else -> colors.textSecondary
                        },
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier.size(34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 2.6.dp.toPx()
                            val inset = strokeW / 2f
                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                            val topLeft = Offset(inset, inset)
                            drawArc(
                                color = if (isFuture) Color(0xFF1A1A1A) else Color(0xFF262626),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW)
                            )
                            if (ratio > 0f && !isFuture) {
                                drawArc(
                                    color = colors.accent,
                                    startAngle = -90f,
                                    sweepAngle = 360f * ratio,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                            if (isSelected) {
                                drawCircle(
                                    color = colors.accent.copy(alpha = 0.16f),
                                    radius = (size.minDimension - strokeW * 2.5f) / 2f
                                )
                            }
                        }
                        Text(
                            text = day.dayOfMonth.toString(),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isSelected -> colors.accent
                                isFuture -> colors.textMuted.copy(alpha = 0.55f)
                                else -> colors.textPrimary
                            }
                        )
                    }
                }
            }
        }

        val canGoNextWeek = weekStart.plusDays(7) <= today
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Next Week",
            tint = if (canGoNextWeek) colors.textMuted else colors.textMuted.copy(alpha = 0.25f),
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .clickable(enabled = canGoNextWeek) {
                    val next = selectedDate.plusDays(7)
                    onSelectDate(if (next.isAfter(today)) today else next)
                }
                .padding(2.dp)
        )
    }
}

@Composable
private fun DailyProgressBarRow(
    selectedDate: LocalDate,
    today: LocalDate,
    completed: Int,
    total: Int,
    onJumpToday: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val targetFraction = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(targetValue = targetFraction, label = "daily_progress")
    val pct = (targetFraction * 100).toInt()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (selectedDate == today) "Today's Progress" else "${HabitStreakEngine.formatShortDate(selectedDate)} Progress",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    if (selectedDate != today) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Back to Today",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.accent.copy(alpha = 0.14f))
                                .clickable(onClick = onJumpToday)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = if (total == 0) "0%" else "$completed/$total · $pct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(7.dp))
            LinearProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = colors.accent,
                trackColor = colors.surfaceElevated
            )
        }
    }
}

/**
 * Exact reference top header matching Screenshot_20261201_213611:
 * Bold white "Today," + muted gray "1st Dec", and clean borderless circular dark icon buttons on right.
 */
@Composable
fun DayMarkTopBar(
    dateText: String,
    prefixText: String = "Today",
    onTitleClick: (() -> Unit)? = null,
    onOpenAnalytics: (() -> Unit)? = null,
    onOpenShareProgress: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Bold)) {
                    append("$prefixText, ")
                }
                withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.SemiBold)) {
                    append(dateText)
                }
            },
            fontSize = 25.sp,
            modifier = if (onTitleClick != null) Modifier.clickable(onClick = onTitleClick) else Modifier
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onOpenAnalytics != null) {
                TopCircleIconButton(
                    icon = Icons.Rounded.BarChart,
                    contentDescription = "Analytics",
                    tint = Color(0xFFF0B429),
                    bgColor = if (colors.isDark) Color(0xFF1E1706) else colors.accent.copy(alpha = 0.16f),
                    onClick = onOpenAnalytics
                )
            }
            TopCircleIconButton(
                icon = Icons.Rounded.Share,
                contentDescription = "Share Progress",
                tint = colors.textPrimary,
                bgColor = colors.surface,
                onClick = onOpenShareProgress
            )
            TopCircleIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = colors.textPrimary,
                bgColor = colors.surface,
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
fun TopCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    bgColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    dotColor: Color,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) colors.accent else colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!selected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onAccent else colors.textPrimary
        )
    }
}

/**
 * Borderless Streak Grid card closely matching Streak Widget / Habit Grid in Screenshot_20261201_213648.
 */
@Composable
private fun HabitGridStreakCard(
    item: HabitWithDetails,
    today: LocalDate,
    selectedDate: LocalDate,
    showAddNote: Boolean,
    onCardClick: () -> Unit,
    onCheckClick: () -> Unit,
    onNoteClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habit = item.habit
    val habitColor = Color(habit.colorHex)
    val doneOnSelected = item.todayLog?.isCompleted == true

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(habitColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = HabitIcons.resolve(habit.iconKey),
                        contentDescription = null,
                        tint = contrastContentColor(habitColor),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${item.stats.currentStreak}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary
                        )
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (item.stats.currentStreak > 0) habitColor else colors.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        val dayWord = if (item.stats.currentStreak == 1) "DAY" else "DAYS"
                        Text(
                            text = dayWord,
                            fontSize = 10.sp,
                            color = colors.textMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (habit.trackingTypeEnum() == TrackingType.COUNT) {
                            val count = item.todayLog?.completedCount ?: 0
                            Text(
                                text = " · $count/${habit.targetCount} ${habit.countUnit}".trimEnd(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = habitColor
                            )
                        } else if (habit.trackingTypeEnum() == TrackingType.CHECKLIST) {
                            val doneSub = item.todayLog?.completedChecklistIndices()?.size ?: 0
                            val totalSub = habit.checklistItems().size
                            Text(
                                text = " · $doneSub/$totalSub",
                                style = MaterialTheme.typography.bodyMedium,
                                color = habitColor
                            )
                        }
                    }
                }

                if (showAddNote) {
                    val hasNote = !item.todayLog?.note.isNullOrBlank()
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hasNote) habitColor.copy(alpha = 0.20f) else colors.surfaceElevated)
                            .clickable(onClick = onNoteClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Add Note",
                            tint = if (hasNote) habitColor else colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }

                HabitCheckButton(
                    habit = habit,
                    done = doneOnSelected,
                    currentCount = item.todayLog?.completedCount ?: 0,
                    onClick = onCheckClick
                )
            }

            Spacer(Modifier.height(14.dp))

            HabitHeatmapGrid(
                habit = habit,
                logs = item.logs,
                today = today,
                selectedDate = selectedDate,
                weeks = 18,
                showWeekdayAxis = true
            )
        }
    }
}

/**
 * Clean grouped List View card matching List Widget in Screenshot_20261201_213651:
 * Vertical colored accent bar, strikethrough completed text, hairline dividers, hollow/filled check circles.
 */
@Composable
private fun HabitListGroupCard(
    items: List<HabitWithDetails>,
    showAddNote: Boolean,
    onCardClick: (Long) -> Unit,
    onCheckClick: (HabitWithDetails) -> Unit,
    onNoteClick: (HabitWithDetails) -> Unit
) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { idx, item ->
                val habit = item.habit
                val habitColor = Color(habit.colorHex)
                val done = item.todayLog?.isCompleted == true

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCardClick(habit.id) }
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(habitColor)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (done) colors.textSecondary else colors.textPrimary,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = buildString {
                            append("${item.stats.currentStreak}d streak")
                            if (habit.trackingTypeEnum() == TrackingType.COUNT) {
                                val c = item.todayLog?.completedCount ?: 0
                                append(" · $c/${habit.targetCount} ${habit.countUnit}".trimEnd())
                            } else if (habit.trackingTypeEnum() == TrackingType.CHECKLIST) {
                                val c = item.todayLog?.completedChecklistIndices()?.size ?: 0
                                append(" · $c/${habit.checklistItems().size}")
                            }
                        }
                        Text(sub, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }

                    if (showAddNote) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Add Note",
                            tint = if (!item.todayLog?.note.isNullOrBlank()) habitColor else colors.textMuted,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onNoteClick(item) }
                                .padding(3.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }

                    HabitCheckButton(
                        habit = habit,
                        done = done,
                        currentCount = item.todayLog?.completedCount ?: 0,
                        onClick = { onCheckClick(item) }
                    )
                }

                if (idx < items.lastIndex) {
                    HorizontalDivider(
                        color = colors.border.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitCheckButton(
    habit: HabitEntity,
    done: Boolean,
    currentCount: Int,
    onClick: () -> Unit
) {
    val habitColor = Color(habit.colorHex)
    val tracking = habit.trackingTypeEnum()

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(
                when {
                    done -> habitColor
                    tracking == TrackingType.COUNT && currentCount > 0 -> habitColor.copy(alpha = 0.22f)
                    else -> Color.Transparent
                }
            )
            .border(
                width = 1.6.dp,
                color = if (done) habitColor else habitColor.copy(alpha = 0.7f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when {
            done -> Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Completed",
                tint = contrastContentColor(habitColor),
                modifier = Modifier.size(20.dp)
            )
            tracking == TrackingType.COUNT -> Text(
                text = "+1",
                style = MaterialTheme.typography.labelMedium,
                color = habitColor,
                fontWeight = FontWeight.Bold
            )
            tracking == TrackingType.CHECKLIST -> Icon(
                imageVector = Icons.Rounded.Checklist,
                contentDescription = "Checklist",
                tint = habitColor,
                modifier = Modifier.size(18.dp)
            )
            else -> Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Mark Done",
                tint = habitColor.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EmptyHabitsState(
    isAgenda: Boolean,
    onAddHabit: () -> Unit,
    onImportBackup: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (isAgenda) "No habits scheduled for this day" else "No habits yet",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap + below to create your first habit, or import an existing backup (.isar or .json).",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.accent,
                modifier = Modifier.clickable(onClick = onAddHabit)
            ) {
                Text(
                    text = "Add Habit",
                    color = colors.onAccent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp)
                )
            }
            if (!isAgenda) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onImportBackup,
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import Backup (.isar / .json)", color = colors.textPrimary)
                }
            }
        }
    }
}
