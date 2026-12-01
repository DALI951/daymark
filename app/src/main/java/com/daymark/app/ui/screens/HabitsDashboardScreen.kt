package com.daymark.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.daymark.app.ui.components.ChecklistCheckInDialog
import com.daymark.app.ui.components.CountCheckInBottomSheet
import com.daymark.app.ui.components.HabitHeatmapGrid
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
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
    onOpenNoteEditor: (Long, LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenHabitScore: () -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onOpenShareProgress: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddHabit: () -> Unit,
    onImportBackup: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    var showDueOnly by remember { mutableStateOf(false) }
    var checklistTarget by remember { mutableStateOf<Pair<HabitWithDetails, LocalDate>?>(null) }
    var countTarget by remember { mutableStateOf<Pair<HabitWithDetails, LocalDate>?>(null) }

    val selectedDate = uiState.selectedDate
    val today = uiState.today

    val categoryFiltered = remember(uiState.habits, uiState.selectedCategoryId) {
        uiState.selectedCategoryId?.let { cid ->
            uiState.habits.filter { it.habit.categoryId == cid }
        } ?: uiState.habits
    }

    val dueHabits = remember(categoryFiltered, selectedDate) {
        categoryFiltered.filter {
            HabitStreakEngine.isScheduledOn(it.habit, selectedDate) && it.todayLog?.isCompleted != true
        }
    }

    val displayedHabits = remember(categoryFiltered, dueHabits, showDueOnly) {
        if (showDueOnly) dueHabits else categoryFiltered
    }

    val overallScore = remember(uiState.habits) {
        if (uiState.habits.isEmpty()) 0.0
        else uiState.habits.map { it.stats.habitScorePercent }.average()
    }

    val headerPrefix = if (selectedDate == today) {
        "Today"
    } else {
        selectedDate.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))
    }

    fun handleCheckTap(item: HabitWithDetails, date: LocalDate) {
        when (item.habit.trackingTypeEnum()) {
            TrackingType.CHECKLIST -> {
                if (item.habit.checklistItems().isNotEmpty()) checklistTarget = item to date
                else onToggleHabit(item.habit, date)
            }
            TrackingType.COUNT -> countTarget = item to date
            TrackingType.TICK -> onToggleHabit(item.habit, date)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Exact Top Bar: "Today, 1st Dec" + Share + Settings (no Crown)
        DayMarkTopBar(
            prefixText = headerPrefix,
            dateText = HabitStreakEngine.formatOrdinalDayMonth(selectedDate),
            onTitleClick = { if (selectedDate != today) onSelectDate(today) },
            onOpenShareProgress = onOpenShareProgress,
            onOpenSettings = onOpenSettings
        )

        if (uiState.habits.isEmpty()) {
            EmptyHabitsState(
                onAddHabit = onOpenAddHabit,
                onImportBackup = onImportBackup
            )
        } else {
            val layout = uiState.settings.dashboardLayout

            // In Grid View & Agenda View, the scrollable day progress ribbon sits right under Top Bar
            if (layout != DashboardLayout.LIST) {
                ScrollableDayProgressRibbon(
                    today = today,
                    selectedDate = selectedDate,
                    habits = uiState.habits.map { it.habit },
                    allLogs = uiState.allLogs,
                    onSelectDate = onSelectDate
                )
            }

            // Filter [All (N) | Due (M)] + Habit Score [gauge X.X%] row matching exact reference screenshots
            FilterAndScoreRow(
                allCount = categoryFiltered.size,
                dueCount = dueHabits.size,
                showDueOnly = showDueOnly,
                overallScore = overallScore,
                onSelectAll = { showDueOnly = false },
                onSelectDue = { showDueOnly = true },
                onOpenHabitScore = onOpenHabitScore
            )

            // Category filter chips ONLY when user has created categories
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

            when (layout) {
                DashboardLayout.GRID -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(displayedHabits, key = { it.habit.id }) { item ->
                            HabitGridCard(
                                item = item,
                                today = today,
                                showAddNote = uiState.settings.showAddNoteButton,
                                onCardClick = { onOpenHabitDetail(item.habit.id) },
                                onNoteClick = { onOpenNoteEditor(item.habit.id, selectedDate) },
                                onCheckClick = { handleCheckTap(item, selectedDate) }
                            )
                        }
                    }
                }

                DashboardLayout.LIST -> {
                    // Exact List Matrix View matching uploaded List View screenshot
                    HabitListMatrixView(
                        habits = displayedHabits,
                        allHabits = uiState.habits.map { it.habit },
                        allLogs = uiState.allLogs,
                        today = today,
                        selectedDate = selectedDate,
                        onSelectDate = onSelectDate,
                        onOpenHabitDetail = onOpenHabitDetail,
                        onTapCell = { item, date -> handleCheckTap(item, date) }
                    )
                }

                DashboardLayout.AGENDA -> {
                    // Exact Agenda View matching uploaded Agenda screenshot (compact single-row cards)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(displayedHabits, key = { it.habit.id }) { item ->
                            HabitAgendaCard(
                                item = item,
                                showAddNote = uiState.settings.showAddNoteButton,
                                onCardClick = { onOpenHabitDetail(item.habit.id) },
                                onNoteClick = { onOpenNoteEditor(item.habit.id, selectedDate) },
                                onCheckClick = { handleCheckTap(item, selectedDate) }
                            )
                        }
                    }
                }
            }
        }
    }

    checklistTarget?.let { (target, date) ->
        val fresh = uiState.habits.firstOrNull { it.habit.id == target.habit.id } ?: target
        val logForDate = fresh.logs.firstOrNull { it.epochDay == date.toEpochDay() }
        ChecklistCheckInDialog(
            habit = fresh.habit,
            log = logForDate,
            onToggleItem = { idx -> onToggleChecklistItem(fresh.habit, date, idx) },
            onDismiss = { checklistTarget = null }
        )
    }

    countTarget?.let { (target, date) ->
        val fresh = uiState.habits.firstOrNull { it.habit.id == target.habit.id } ?: target
        val logForDate = fresh.logs.firstOrNull { it.epochDay == date.toEpochDay() }
        CountCheckInBottomSheet(
            habit = fresh.habit,
            date = date,
            currentCount = logForDate?.completedCount ?: 0,
            onCountChange = { newCount -> onSetHabitCount(fresh.habit, date, newCount) },
            onDismiss = { countTarget = null }
        )
    }
}

/**
 * Exact horizontally scrollable day progress ribbon ending on Today at the right edge
 * (Wed 25 | Thu 26 | Fri 27 | Sat 28 | Sun 29 | Mon 30 | Tue 1).
 */
@Composable
private fun ScrollableDayProgressRibbon(
    today: LocalDate,
    selectedDate: LocalDate,
    habits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onSelectDate: (LocalDate) -> Unit
) {
    val completedByDay = remember(allLogs) {
        allLogs.filter { it.isCompleted }.groupBy { it.epochDay }.mapValues { (_, v) -> v.map { it.habitId }.toSet() }
    }
    val days = remember(today) { (0L until 60L).map { today.minusDays(it) } } // index 0 = Today (rightmost with reverseLayout)

    LazyRow(
        reverseLayout = true,
        contentPadding = PaddingValues(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp)
    ) {
        items(days, key = { it.toEpochDay() }) { day ->
            val scheduled = habits.filter { HabitStreakEngine.isScheduledOn(it, day) }
            val doneSet = completedByDay[day.toEpochDay()].orEmpty()
            val doneCount = scheduled.count { it.id in doneSet }
            val ratio = if (scheduled.isEmpty()) 0f else (doneCount.toFloat() / scheduled.size.toFloat()).coerceIn(0f, 1f)
            DayProgressCircleItem(
                day = day,
                isSelected = day == selectedDate,
                ratio = ratio,
                onClick = { onSelectDate(day) }
            )
        }
    }
}

@Composable
private fun DayProgressCircleItem(
    day: LocalDate,
    isSelected: Boolean,
    ratio: Float,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val dayShort = remember(day) {
        day.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dayShort,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) colors.textPrimary else colors.textSecondary
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 3.6.dp.toPx()
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = if (colors.isDark) Color(0xFF282828) else Color(0xFFE0E0E0),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW)
                )
                if (ratio > 0f) {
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
            }
            Text(
                text = day.dayOfMonth.toString(),
                fontSize = 15.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = colors.textPrimary
            )
        }
    }
}

/**
 * Exact Filter [All (N) | Due (M)] + Habit Score [gauge X.X%] row matching Screenshot_20261201_231047.
 */
@Composable
private fun FilterAndScoreRow(
    allCount: Int,
    dueCount: Int,
    showDueOnly: Boolean,
    overallScore: Double,
    onSelectAll: () -> Unit,
    onSelectDue: () -> Unit,
    onOpenHabitScore: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val scoreText = if (overallScore <= 0.0) "0%" else String.format(Locale.US, "%.1f%%", overallScore)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text("Filter", fontSize = 12.sp, color = colors.textSecondary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (!showDueOnly) colors.accent else Color.Transparent)
                        .clickable(onClick = onSelectAll)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "All ($allCount)",
                        fontSize = 14.sp,
                        fontWeight = if (!showDueOnly) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (!showDueOnly) colors.onAccent else colors.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (showDueOnly) colors.accent else Color.Transparent)
                        .clickable(onClick = onSelectDue)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "Due ($dueCount)",
                        fontSize = 14.sp,
                        fontWeight = if (showDueOnly) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (showDueOnly) colors.onAccent else colors.textPrimary
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text("Habit Score", fontSize = 12.sp, color = colors.textSecondary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenHabitScore)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = "Habit Score",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = scoreText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }
        }
    }
}

/**
 * Exact Grid View Habit Card matching Screenshot_20261201_231047 & media_...eef3.
 */
@Composable
private fun HabitGridCard(
    item: HabitWithDetails,
    today: LocalDate,
    showAddNote: Boolean,
    onCardClick: () -> Unit,
    onNoteClick: () -> Unit,
    onCheckClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            HabitCardHeaderRow(
                item = item,
                showAddNote = showAddNote,
                onNoteClick = onNoteClick,
                onCheckClick = onCheckClick
            )
            Spacer(Modifier.height(14.dp))
            HabitHeatmapGrid(
                habit = item.habit,
                logs = item.logs,
                today = today,
                weeks = 23
            )
        }
    }
}

/**
 * Exact Agenda View Habit Card matching uploaded Agenda screenshot (same header row, no heatmap grid).
 */
@Composable
private fun HabitAgendaCard(
    item: HabitWithDetails,
    showAddNote: Boolean,
    onCardClick: () -> Unit,
    onNoteClick: () -> Unit,
    onCheckClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            HabitCardHeaderRow(
                item = item,
                showAddNote = showAddNote,
                onNoteClick = onNoteClick,
                onCheckClick = onCheckClick
            )
        }
    }
}

@Composable
private fun HabitCardHeaderRow(
    item: HabitWithDetails,
    showAddNote: Boolean,
    onNoteClick: () -> Unit,
    onCheckClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habit = item.habit
    val habitColor = Color(habit.colorHex)
    val done = item.todayLog?.isCompleted == true

    val subtitle = when (habit.trackingTypeEnum()) {
        TrackingType.COUNT -> {
            val c = item.todayLog?.completedCount ?: 0
            val u = habit.countUnit.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
            "$c/${habit.targetCount}$u"
        }
        TrackingType.CHECKLIST -> {
            val c = item.todayLog?.completedChecklistIndices()?.size ?: 0
            "$c/${habit.checklistItems().size} completed"
        }
        TrackingType.TICK -> {
            val s = item.stats.currentStreak
            val word = if (s == 1) "day" else "days"
            "Streak: $s $word"
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Dark circular icon container (#1B1B1B) with colored habit icon inside
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = HabitIcons.resolve(habit.iconKey),
                contentDescription = null,
                tint = habitColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = habit.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = colors.textSecondary
            )
        }

        if (showAddNote) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(habitColor.copy(alpha = 0.14f))
                    .clickable(onClick = onNoteClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NoteAdd,
                    contentDescription = "Add Note",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
        }

        // Check button: solid habitColor + contrast check when completed; dark tinted + white check when undone
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (done) habitColor else habitColor.copy(alpha = 0.16f))
                .clickable(onClick = onCheckClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = if (done) "Completed" else "Mark Done",
                tint = if (done) contrastContentColor(habitColor) else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Exact List Matrix View matching uploaded List View screenshot:
 * Left pinned "Habits" accent header + dark habit title pills;
 * Right horizontally scrollable day ring headers + rounded colored square completion tiles.
 */
@Composable
private fun HabitListMatrixView(
    habits: List<HabitWithDetails>,
    allHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    today: LocalDate,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onTapCell: (HabitWithDetails, LocalDate) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val days = remember(today) { (29L downTo 0L).map { today.minusDays(it) } } // chronological, ends on Today at right
    val hScroll = rememberScrollState()
    LaunchedEffect(days.size) {
        hScroll.scrollTo(hScroll.maxValue)
    }

    val completedByDay = remember(allLogs) {
        allLogs.filter { it.isCompleted }.groupBy { it.epochDay }.mapValues { (_, v) -> v.map { it.habitId }.toSet() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 14.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                // Left pinned Habits column
                Column(
                    modifier = Modifier.width(114.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Spacer aligned with weekday text above rings, then yellow "Habits" pill aligned with rings
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Habits",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onAccent
                        )
                    }

                    habits.forEach { item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface)
                                .clickable { onOpenHabitDetail(item.habit.id) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.habit.title,
                                fontSize = 14.sp,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                // Right horizontally scrollable day columns ending on Today
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    days.forEach { day ->
                        val scheduled = allHabits.filter { HabitStreakEngine.isScheduledOn(it, day) }
                        val doneSet = completedByDay[day.toEpochDay()].orEmpty()
                        val ratio = if (scheduled.isEmpty()) 0f else (scheduled.count { it.id in doneSet }.toFloat() / scheduled.size.toFloat()).coerceIn(0f, 1f)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DayProgressCircleItem(
                                day = day,
                                isSelected = day == selectedDate,
                                ratio = ratio,
                                onClick = { onSelectDate(day) }
                            )

                            habits.forEach { item ->
                                val hc = Color(item.habit.colorHex)
                                val log = item.logs.firstOrNull { it.epochDay == day.toEpochDay() }
                                val cellColor = when {
                                    log?.isCompleted == true -> hc
                                    (log?.completedCount ?: 0) > 0 -> hc.copy(alpha = 0.52f)
                                    else -> hc.copy(alpha = 0.16f)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cellColor)
                                        .clickable { onTapCell(item, day) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Exact Top Bar matching screenshots (without Crown):
 * Bold white "Today," + muted gray "1st Dec" on left; clean dark circular Share & Settings on right.
 */
@Composable
fun DayMarkTopBar(
    dateText: String,
    prefixText: String = "Today",
    onTitleClick: (() -> Unit)? = null,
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

@Composable
private fun EmptyHabitsState(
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
                text = "No habits yet",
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
