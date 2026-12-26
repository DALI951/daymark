package com.daymark.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.DashboardLayout
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.HabitType
import com.daymark.app.data.model.HomeFilterMode
import com.daymark.app.data.model.PeriodUnit
import com.daymark.app.data.model.TimeOfDay
import com.daymark.app.data.model.TrackingType
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.components.ChecklistCheckInDialog
import com.daymark.app.ui.components.CountCheckInBottomSheet
import com.daymark.app.ui.components.CrossfadeBlurIcon
import com.daymark.app.ui.components.HabitHeatmapGrid
import com.daymark.app.ui.components.HabitQuickActionSheet
import com.daymark.app.ui.components.RollingNumberText
import com.daymark.app.ui.components.SwipeableHabitContainer
import com.daymark.app.ui.components.bouncyClick
import com.daymark.app.ui.components.pulseOnConfirm
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import com.daymark.app.ui.theme.studioCardSurface
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsDashboardScreen(
    uiState: DayMarkUiState,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSelectDate: (LocalDate) -> Unit,
    onToggleHabit: (HabitEntity, LocalDate) -> Unit,
    onSetHabitCount: (HabitEntity, LocalDate, Int) -> Unit,
    onToggleChecklistItem: (HabitEntity, LocalDate, Int) -> Unit,
    onToggleFreeze: (HabitEntity, LocalDate) -> Unit,
    onToggleMicroWin: (HabitEntity, LocalDate) -> Unit = { _, _ -> },
    onOpenDailyMood: () -> Unit = {},
    onOpenMasteryVault: () -> Unit = {},
    onOpenFocusTimer: (Long, LocalDate) -> Unit,
    onOpenNoteEditor: (Long, LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (Long) -> Unit,
    onArchiveHabit: (Long) -> Unit,
    onOpenHabitScore: () -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onOpenShareProgress: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onOpenFeedbackRoadmap: () -> Unit = {},
    onDismissRoadmapBanner: () -> Unit = {},
    onStartRoutine: (String) -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenAddHabit: () -> Unit,
    onOpenTemplates: () -> Unit,
    onImportBackup: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = uiState.settings.hapticsEnabled
    val weekStartDay = uiState.settings.weekStartDay

    var filterMode by remember { mutableStateOf(HomeFilterMode.SCHEDULED) }
    var selectedRoutine by remember { mutableStateOf<TimeOfDay?>(null) }
    var checklistTarget by remember { mutableStateOf<Pair<HabitWithDetails, LocalDate>?>(null) }
    var countTarget by remember { mutableStateOf<Pair<HabitWithDetails, LocalDate>?>(null) }
    var quickActionTarget by remember { mutableStateOf<Pair<HabitWithDetails, LocalDate>?>(null) }

    val selectedDate = uiState.selectedDate
    val today = uiState.today

    val hasAnyRoutineAssigned = remember(uiState.habits) {
        uiState.habits.any { it.habit.timeOfDayEnum() != TimeOfDay.ANYTIME }
    }

    val categoryAndRoutineFiltered = remember(uiState.habits, uiState.selectedCategoryId, selectedRoutine) {
        uiState.habits.filter { item ->
            val catOk = uiState.selectedCategoryId == null || item.habit.categoryId == uiState.selectedCategoryId
            val routineOk = selectedRoutine == null || item.habit.timeOfDayEnum() == selectedRoutine
            catOk && routineOk
        }
    }

    // CRITICAL: Scheduled habits for selectedDate ONLY include habits scheduled on selectedDate
    // (or already completed/frozen on selectedDate), so weekly/monthly habits ONLY appear on their days!
    val scheduledForDay = remember(categoryAndRoutineFiltered, uiState.allLogs, selectedDate, weekStartDay) {
        categoryAndRoutineFiltered.filter {
            HabitStreakEngine.isVisibleForDay(it.habit, uiState.allLogs, selectedDate, weekStartDay)
        }
    }

    val dueHabits = remember(categoryAndRoutineFiltered, uiState.allLogs, selectedDate, weekStartDay) {
        categoryAndRoutineFiltered.filter {
            HabitStreakEngine.isDueOn(it.habit, uiState.allLogs, selectedDate, weekStartDay)
        }
    }

    val hasOffDayHabits = scheduledForDay.size < categoryAndRoutineFiltered.size
    val effectiveFilterMode = if (!hasOffDayHabits && filterMode == HomeFilterMode.ALL) {
        HomeFilterMode.SCHEDULED
    } else {
        filterMode
    }

    val displayedHabits = remember(categoryAndRoutineFiltered, scheduledForDay, dueHabits, effectiveFilterMode) {
        when (effectiveFilterMode) {
            HomeFilterMode.SCHEDULED -> scheduledForDay
            HomeFilterMode.DUE -> dueHabits
            HomeFilterMode.ALL -> categoryAndRoutineFiltered
        }
    }

    val isPerfectDay = scheduledForDay.isNotEmpty() && dueHabits.isEmpty()

    val overallScore = remember(uiState.habits) {
        if (uiState.habits.isEmpty()) 0.0
        else uiState.habits.map { it.stats.habitScorePercent }.average()
    }

    val headerPrefix = if (selectedDate == today) {
        "Today"
    } else {
        selectedDate.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))
    }

    fun performCheckHaptic() {
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun handleCheckTap(item: HabitWithDetails, date: LocalDate) {
        performCheckHaptic()
        val logOnDate = item.logs.firstOrNull { it.epochDay == date.toEpochDay() }
        when (item.habit.trackingTypeEnum()) {
            TrackingType.CHECKLIST -> {
                if (item.habit.checklistItems().isNotEmpty()) checklistTarget = item to date
                else onToggleHabit(item.habit, date)
            }
            TrackingType.COUNT -> countTarget = item to date
            TrackingType.TIMER -> {
                if (logOnDate?.isCompleted == true) {
                    onToggleHabit(item.habit, date)
                } else {
                    onOpenFocusTimer(item.habit.id, date)
                }
            }
            TrackingType.TICK -> onToggleHabit(item.habit, date)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Exact Top Bar: "Today, 1st Dec" + Guide + Share + Settings
        DayMarkTopBar(
            prefixText = headerPrefix,
            dateText = HabitStreakEngine.formatOrdinalDayMonth(selectedDate),
            onTitleClick = { if (selectedDate != today) onSelectDate(today) },
            onOpenFeedbackRoadmap = onOpenFeedbackRoadmap,
            onOpenGuide = onOpenGuide,
            onOpenShareProgress = onOpenShareProgress,
            onOpenSettings = onOpenSettings
        )

        if (!uiState.settings.dismissedRoadmapBanner) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accent.copy(alpha = 0.12f))
                    .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .clickable {
                        onDismissRoadmapBanner()
                        onOpenFeedbackRoadmap()
                    }
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Help shape DayMark · Public Roadmap",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Vote on upcoming features or suggest your own idea →",
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onDismissRoadmapBanner() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f)
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.habits.isEmpty()) {
            EmptyHabitsState(
                onAddHabit = onOpenAddHabit,
                onOpenTemplates = onOpenTemplates,
                onImportBackup = onImportBackup
            )
        } else {
            val layout = uiState.settings.dashboardLayout

            if (layout != DashboardLayout.LIST) {
                ScrollableDayProgressRibbon(
                    today = today,
                    selectedDate = selectedDate,
                    habits = uiState.habits.map { it.habit },
                    allLogs = uiState.allLogs,
                    weekStartDay = weekStartDay,
                    onSelectDate = onSelectDate
                )
            }

            // Filter [Today (N) | Due (M) | All (T)] + Habit Score [gauge X.X%]
            FilterAndScoreRow(
                dayLabel = if (selectedDate == today) "Today" else headerPrefix,
                scheduledCount = scheduledForDay.size,
                dueCount = dueHabits.size,
                allCount = categoryAndRoutineFiltered.size,
                showAllTab = hasOffDayHabits,
                activeMode = effectiveFilterMode,
                overallScore = overallScore,
                onSelectMode = { filterMode = it },
                onOpenHabitScore = onOpenHabitScore
            )

            // Optional Time-of-Day routine filter chips (shown ONLY if user assigned Morning/Afternoon/Evening to a habit)
            if (hasAnyRoutineAssigned) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                ) {
                    item {
                        RoutineChip(
                            label = "All Day",
                            icon = null,
                            selected = selectedRoutine == null,
                            onClick = { selectedRoutine = null }
                        )
                    }
                    listOf(TimeOfDay.MORNING, TimeOfDay.AFTERNOON, TimeOfDay.EVENING).forEach { slot ->
                        item {
                            val slotIcon = when (slot) {
                                TimeOfDay.MORNING -> Icons.Rounded.WbSunny
                                TimeOfDay.AFTERNOON -> Icons.Rounded.WbTwilight
                                TimeOfDay.EVENING -> Icons.Rounded.DarkMode
                                TimeOfDay.ANYTIME -> null
                            }
                            RoutineChip(
                                label = slot.label,
                                icon = slotIcon,
                                selected = selectedRoutine == slot,
                                onClick = { selectedRoutine = if (selectedRoutine == slot) null else slot }
                            )
                        }
                    }
                }
            }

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

            // Compact Daily Pulse & Mastery Vault quick strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val moodCheck = uiState.todayCheckIn
                val moodLabel = if (moodCheck != null) {
                    "Pulse ${moodCheck.moodScore}/5 · Energy ${moodCheck.energyScore}/5"
                } else {
                    "Log Daily Pulse"
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .studioCardSurface(
                            cornerRadius = 14.dp,
                            highlightColor = colors.freeze,
                            isActiveGlow = moodCheck != null
                        )
                        .bouncyClick(onClick = onOpenDailyMood)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Mood, null, tint = colors.freeze, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = moodLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val peakStreak = remember(uiState.habits) { uiState.habits.maxOfOrNull { it.stats.bestStreak } ?: 0 }
                Row(
                    modifier = Modifier
                        .studioCardSurface(
                            cornerRadius = 14.dp,
                            highlightColor = colors.accent,
                            isActiveGlow = peakStreak >= 7
                        )
                        .bouncyClick(onClick = onOpenMasteryVault)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Vault",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                }
            }

            // Sleek Perfect Day banner when 100% of selectedDate's scheduled habits are completed/frozen
            if (isPerfectDay && effectiveFilterMode != HomeFilterMode.DUE) {
                PerfectDayPill(
                    count = scheduledForDay.size,
                    isToday = selectedDate == today,
                    onShareClick = onOpenShareProgress
                )
            } else if (selectedDate == today && dueHabits.isNotEmpty()) {
                val routineName = selectedRoutine?.let { "${it.label} Routine" } ?: "Today's Routine"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable { onStartRoutine(routineName) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Start $routineName (${dueHabits.size} due)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text("Go", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                }
            }

            if (displayedHabits.isEmpty()) {
                EmptyFilteredDayState(
                    filterMode = effectiveFilterMode,
                    dayLabel = if (selectedDate == today) "today" else selectedDate.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)),
                    totalHabitCount = categoryAndRoutineFiltered.size,
                    onShowAll = { filterMode = HomeFilterMode.ALL },
                    onShowScheduled = { filterMode = HomeFilterMode.SCHEDULED }
                )
            } else {
                when (layout) {
                    DashboardLayout.GRID -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(displayedHabits, key = { it.habit.id }) { item ->
                                HabitGridCard(
                                    item = item,
                                    selectedDate = selectedDate,
                                    today = today,
                                    weekStartDay = weekStartDay,
                                    hapticsEnabled = hapticsEnabled,
                                    showAddNote = uiState.settings.showAddNoteButton,
                                    showGridMonthLabels = uiState.settings.showGridMonthLabels,
                                    gridYearMode = uiState.settings.gridYearMode,
                                    onCardClick = { onOpenHabitDetail(item.habit.id) },
                                    onCardLongClick = {
                                        performCheckHaptic()
                                        quickActionTarget = item to selectedDate
                                    },
                                    onNoteClick = { onOpenNoteEditor(item.habit.id, selectedDate) },
                                    onCheckClick = { handleCheckTap(item, selectedDate) },
                                    onMicroWinSwipe = { onToggleMicroWin(item.habit, selectedDate) },
                                    onToggleHeatmapDate = { date -> handleCheckTap(item, date) }
                                )
                            }
                        }
                    }

                    DashboardLayout.LIST -> {
                        HabitListMatrixView(
                            habits = displayedHabits,
                            allHabits = uiState.habits.map { it.habit },
                            allLogs = uiState.allLogs,
                            today = today,
                            selectedDate = selectedDate,
                            weekStartDay = weekStartDay,
                            onSelectDate = onSelectDate,
                            onOpenHabitDetail = onOpenHabitDetail,
                            onTapCell = { item, date -> handleCheckTap(item, date) }
                        )
                    }

                    DashboardLayout.AGENDA -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(displayedHabits, key = { it.habit.id }) { item ->
                                HabitAgendaCard(
                                    item = item,
                                    selectedDate = selectedDate,
                                    weekStartDay = weekStartDay,
                                    hapticsEnabled = hapticsEnabled,
                                    showAddNote = uiState.settings.showAddNoteButton,
                                    onCardClick = { onOpenHabitDetail(item.habit.id) },
                                    onCardLongClick = {
                                        performCheckHaptic()
                                        quickActionTarget = item to selectedDate
                                    },
                                    onNoteClick = { onOpenNoteEditor(item.habit.id, selectedDate) },
                                    onCheckClick = { handleCheckTap(item, selectedDate) },
                                    onMicroWinSwipe = { onToggleMicroWin(item.habit, selectedDate) }
                                )
                            }
                        }
                    }

                    DashboardLayout.TIMELINE -> {
                        DayVisualTimelineView(
                            habits = displayedHabits,
                            selectedDate = selectedDate,
                            isToday = selectedDate == today,
                            weekStartDay = weekStartDay,
                            hapticsEnabled = hapticsEnabled,
                            showAddNote = uiState.settings.showAddNoteButton,
                            onCardClick = { onOpenHabitDetail(it.habit.id) },
                            onCardLongClick = {
                                performCheckHaptic()
                                quickActionTarget = it to selectedDate
                            },
                            onNoteClick = { onOpenNoteEditor(it.habit.id, selectedDate) },
                            onCheckClick = { handleCheckTap(it, selectedDate) },
                            onMicroWinSwipe = { onToggleMicroWin(it.habit, selectedDate) }
                        )
                    }
                }
            }
        }
        }
        } // end PullToRefreshBox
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

    quickActionTarget?.let { (target, date) ->
        val fresh = uiState.habits.firstOrNull { it.habit.id == target.habit.id } ?: target
        val logForDate = fresh.logs.firstOrNull { it.epochDay == date.toEpochDay() }
        HabitQuickActionSheet(
            habit = fresh.habit,
            date = date,
            isCompleted = logForDate?.isCompleted == true,
            isFrozen = logForDate?.isFrozen == true && logForDate.isCompleted.not(),
            isMicroWin = logForDate?.isMicroWin == true && logForDate.isCompleted.not(),
            availableFreezes = fresh.stats.availableFreezes,
            onToggleComplete = { onToggleHabit(fresh.habit, date) },
            onToggleMicroWin = { onToggleMicroWin(fresh.habit, date) },
            onStartFocusTimer = { onOpenFocusTimer(fresh.habit.id, date) },
            onAddNote = { onOpenNoteEditor(fresh.habit.id, date) },
            onToggleFreeze = { onToggleFreeze(fresh.habit, date) },
            onEdit = { onEditHabit(fresh.habit.id) },
            onArchive = { onArchiveHabit(fresh.habit.id) },
            onDismiss = { quickActionTarget = null }
        )
    }
}

@Composable
private fun PerfectDayPill(
    count: Int,
    isToday: Boolean,
    onShareClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.accent.copy(alpha = 0.12f))
            .clickable(onClick = onShareClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isToday) "Perfect Day · All $count habits done!" else "Perfect Day · $count/$count completed",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Share",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = colors.accent,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun EmptyFilteredDayState(
    filterMode: HomeFilterMode,
    dayLabel: String,
    totalHabitCount: Int,
    onShowAll: () -> Unit,
    onShowScheduled: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = when (filterMode) {
                    HomeFilterMode.DUE -> "All caught up!"
                    HomeFilterMode.SCHEDULED -> "Nothing scheduled for $dayLabel"
                    HomeFilterMode.ALL -> "No matching habits"
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = when (filterMode) {
                    HomeFilterMode.DUE -> "You've completed every scheduled habit for $dayLabel."
                    HomeFilterMode.SCHEDULED -> "You have $totalHabitCount habit${if (totalHabitCount == 1) "" else "s"} scheduled on other days."
                    HomeFilterMode.ALL -> "Try clearing your routine or category filter."
                },
                fontSize = 13.sp,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            if (filterMode == HomeFilterMode.SCHEDULED && totalHabitCount > 0) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    modifier = Modifier.clickable(onClick = onShowAll)
                ) {
                    Text(
                        text = "View All Habits ($totalHabitCount)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            } else if (filterMode == HomeFilterMode.DUE) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    modifier = Modifier.clickable(onClick = onShowScheduled)
                ) {
                    Text(
                        text = "Show Completed",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

/**
 * Horizontally scrollable day progress ribbon ending on Today at the right edge.
 * Progress ring denominator accurately respects each day's scheduled habits!
 */
@Composable
private fun ScrollableDayProgressRibbon(
    today: LocalDate,
    selectedDate: LocalDate,
    habits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    weekStartDay: Int,
    onSelectDate: (LocalDate) -> Unit
) {
    val logsByDay = remember(allLogs) {
        allLogs.groupBy { it.epochDay }
            .mapValues { (_, v) -> v.associateBy { it.habitId } }
    }
    val days = remember(today) { (0L until 60L).map { today.minusDays(it) } }

    LazyRow(
        reverseLayout = true,
        contentPadding = PaddingValues(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp)
    ) {
        items(days, key = { it.toEpochDay() }) { day ->
            val scheduled = habits.filter { HabitStreakEngine.isVisibleForDay(it, allLogs, day, weekStartDay) }
            val dayLogs = logsByDay[day.toEpochDay()].orEmpty()
            val doneSum = scheduled.sumOf { habit ->
                habitCompletionRatio(habit, dayLogs[habit.id]).toDouble()
            }.toFloat()
            val ratio = if (scheduled.isEmpty()) 0f else (doneSum / scheduled.size.toFloat()).coerceIn(0f, 1f)
            DayProgressCircleItem(
                day = day,
                isSelected = day == selectedDate,
                ratio = ratio,
                onClick = { onSelectDate(day) }
            )
        }
    }
}

private fun habitCompletionRatio(habit: HabitEntity, log: HabitLogEntity?): Float {
    if (log == null) return 0f
    if (log.isCompleted || log.isFrozen) return 1f
    if (log.isMicroWin) return 0.65f
    return when (habit.trackingTypeEnum()) {
        TrackingType.CHECKLIST -> {
            val total = habit.checklistItems().size
            if (total <= 0) 0f else (log.completedChecklistIndices().size.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
        TrackingType.COUNT -> {
            val target = habit.targetCount.coerceAtLeast(1)
            (log.completedCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        }
        TrackingType.TIMER -> {
            val targetSec = habit.timerTargetMinutes.coerceAtLeast(1) * 60
            (log.timerSecondsSpent.toFloat() / targetSec.toFloat()).coerceIn(0f, 1f)
        }
        TrackingType.TICK -> 0f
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
 * Filter [Today (N) | Due (M) | All (T)] + Habit Score [gauge X.X%] row.
 * When no off-day habits exist on the selected day, collapses cleanly to [Today (N) | Due (M)].
 */
@Composable
private fun FilterAndScoreRow(
    dayLabel: String,
    scheduledCount: Int,
    dueCount: Int,
    allCount: Int,
    showAllTab: Boolean,
    activeMode: HomeFilterMode,
    overallScore: Double,
    onSelectMode: (HomeFilterMode) -> Unit,
    onOpenHabitScore: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val scoreText = if (overallScore <= 0.0) "0%" else String.format(Locale.US, "%.1f%%", overallScore)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Filter", fontSize = 12.sp, color = colors.textSecondary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            ) {
                FilterSegmentTab(
                    label = "$dayLabel ($scheduledCount)",
                    selected = activeMode == HomeFilterMode.SCHEDULED,
                    compact = showAllTab,
                    onClick = { onSelectMode(HomeFilterMode.SCHEDULED) }
                )
                FilterSegmentTab(
                    label = "Due ($dueCount)",
                    selected = activeMode == HomeFilterMode.DUE,
                    compact = showAllTab,
                    onClick = { onSelectMode(HomeFilterMode.DUE) }
                )
                if (showAllTab) {
                    FilterSegmentTab(
                        label = "All ($allCount)",
                        selected = activeMode == HomeFilterMode.ALL,
                        compact = true,
                        onClick = { onSelectMode(HomeFilterMode.ALL) }
                    )
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text("Habit Score", fontSize = 12.sp, color = colors.textSecondary, maxLines = 1, softWrap = false)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenHabitScore)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = "Habit Score",
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                RollingNumberText(
                    text = scoreText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun FilterSegmentTab(
    label: String,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            fontSize = if (compact) 13.sp else 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.onAccent else colors.textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitGridCard(
    item: HabitWithDetails,
    selectedDate: LocalDate,
    today: LocalDate,
    weekStartDay: Int,
    hapticsEnabled: Boolean = true,
    showAddNote: Boolean,
    showGridMonthLabels: Boolean,
    gridYearMode: Boolean,
    onCardClick: () -> Unit,
    onCardLongClick: () -> Unit,
    onNoteClick: () -> Unit,
    onCheckClick: () -> Unit,
    onMicroWinSwipe: () -> Unit = {},
    onToggleHeatmapDate: (LocalDate) -> Unit = {}
) {
    val colors = LocalDayMarkColors.current
    val habitColor = Color(item.habit.colorHex)
    val done = item.todayLog?.isCompleted == true
    val microWin = item.todayLog?.isMicroWin == true && !done

    SwipeableHabitContainer(
        accentColor = habitColor,
        microWinColor = colors.microWin,
        isCompleted = done,
        isMicroWin = microWin,
        hapticsEnabled = hapticsEnabled,
        cornerRadius = 20.dp,
        onSwipeComplete = onCheckClick,
        onSwipeMicroWin = onMicroWinSwipe
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .studioCardSurface(
                    cornerRadius = 20.dp,
                    highlightColor = if (microWin) colors.microWin else habitColor,
                    isActiveGlow = done || microWin
                )
                .combinedClickable(onClick = onCardClick, onLongClick = onCardLongClick)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                HabitCardHeaderRow(
                    item = item,
                    selectedDate = selectedDate,
                    weekStartDay = weekStartDay,
                    showAddNote = showAddNote,
                    onNoteClick = onNoteClick,
                    onCheckClick = onCheckClick
                )
                Spacer(Modifier.height(10.dp))
                HabitHeatmapGrid(
                    habit = item.habit,
                    logs = item.logs,
                    today = today,
                    weeks = 56,
                    showMonthLabels = showGridMonthLabels,
                    yearMode = gridYearMode,
                    onToggleDate = onToggleHeatmapDate
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitAgendaCard(
    item: HabitWithDetails,
    selectedDate: LocalDate,
    weekStartDay: Int,
    hapticsEnabled: Boolean = true,
    showAddNote: Boolean,
    onCardClick: () -> Unit,
    onCardLongClick: () -> Unit,
    onNoteClick: () -> Unit,
    onCheckClick: () -> Unit,
    onMicroWinSwipe: () -> Unit = {}
) {
    val colors = LocalDayMarkColors.current
    val habitColor = Color(item.habit.colorHex)
    val done = item.todayLog?.isCompleted == true
    val microWin = item.todayLog?.isMicroWin == true && !done

    SwipeableHabitContainer(
        accentColor = habitColor,
        microWinColor = colors.microWin,
        isCompleted = done,
        isMicroWin = microWin,
        hapticsEnabled = hapticsEnabled,
        cornerRadius = 18.dp,
        onSwipeComplete = onCheckClick,
        onSwipeMicroWin = onMicroWinSwipe
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .studioCardSurface(
                    cornerRadius = 18.dp,
                    highlightColor = if (microWin) colors.microWin else habitColor,
                    isActiveGlow = done || microWin
                )
                .combinedClickable(onClick = onCardClick, onLongClick = onCardLongClick)
                .padding(14.dp)
        ) {
            HabitCardHeaderRow(
                item = item,
                selectedDate = selectedDate,
                weekStartDay = weekStartDay,
                showAddNote = showAddNote,
                onNoteClick = onNoteClick,
                onCheckClick = onCheckClick
            )
        }
    }
}

/**
 * 4th Dashboard Layout: 24-Hour Chronological Day Timeline with live NOW indicator
 * and Habit Stacking cue chains (Morning -> Afternoon -> Evening -> Anytime).
 */
@Composable
private fun DayVisualTimelineView(
    habits: List<HabitWithDetails>,
    selectedDate: LocalDate,
    isToday: Boolean,
    weekStartDay: Int,
    hapticsEnabled: Boolean,
    showAddNote: Boolean,
    onCardClick: (HabitWithDetails) -> Unit,
    onCardLongClick: (HabitWithDetails) -> Unit,
    onNoteClick: (HabitWithDetails) -> Unit,
    onCheckClick: (HabitWithDetails) -> Unit,
    onMicroWinSwipe: (HabitWithDetails) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val currentHour = remember { LocalTime.now().hour }
    val activeSlot = when {
        !isToday -> null
        currentHour in 5..11 -> TimeOfDay.MORNING
        currentHour in 12..17 -> TimeOfDay.AFTERNOON
        else -> TimeOfDay.EVENING
    }

    val sections = remember(habits) {
        val slots = listOf(
            Triple(TimeOfDay.MORNING, "Morning · 06:00 – 12:00", Icons.Rounded.WbSunny),
            Triple(TimeOfDay.AFTERNOON, "Afternoon · 12:00 – 18:00", Icons.Rounded.WbTwilight),
            Triple(TimeOfDay.EVENING, "Evening · 18:00 – 24:00", Icons.Rounded.DarkMode),
            Triple(TimeOfDay.ANYTIME, "Flexible · Anytime Today", Icons.Rounded.Schedule)
        )
        slots.mapNotNull { (slot, label, icon) ->
            val itemsInSlot = habits.filter { it.habit.timeOfDayEnum() == slot }
                .sortedBy { h ->
                    when {
                        h.habit.scheduledHour in 0..23 -> h.habit.scheduledHour * 60
                        h.habit.reminderEnabled -> h.habit.reminderHour * 60 + h.habit.reminderMinute
                        else -> 9999
                    }
                }
            if (itemsInSlot.isEmpty()) null else Triple(slot to label, icon, itemsInSlot)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        sections.forEach { (slotPair, icon, itemsInSlot) ->
            val (slot, label) = slotPair
            val isNowBlock = slot == activeSlot
            item(key = "tl_header_${slot.name}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isNowBlock) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = label.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                        color = if (isNowBlock) colors.accent else colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    if (isNowBlock) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.accent.copy(alpha = 0.16f))
                                .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "NOW · %02d:00", currentHour),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.accent
                            )
                        }
                    }
                }
            }
            items(itemsInSlot, key = { "tl_${it.habit.id}" }) { item ->
                val timeTag = when {
                    item.habit.scheduledHour in 0..23 -> String.format(Locale.US, "%02d:00", item.habit.scheduledHour)
                    item.habit.reminderEnabled -> String.format(Locale.US, "%02d:%02d", item.habit.reminderHour, item.habit.reminderMinute)
                    else -> "Flex"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .width(46.dp)
                            .padding(top = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = timeTag,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (item.todayLog?.isCompleted == true) Color(item.habit.colorHex) else colors.textSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (item.todayLog?.isCompleted == true) Color(item.habit.colorHex)
                                    else if (item.todayLog?.isMicroWin == true) colors.microWin
                                    else colors.border
                                )
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (item.habit.cueTrigger.isNotBlank()) {
                            Text(
                                text = "↳ ${item.habit.cueTrigger}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accent.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
                            )
                        }
                        HabitAgendaCard(
                            item = item,
                            selectedDate = selectedDate,
                            weekStartDay = weekStartDay,
                            hapticsEnabled = hapticsEnabled,
                            showAddNote = showAddNote,
                            onCardClick = { onCardClick(item) },
                            onCardLongClick = { onCardLongClick(item) },
                            onNoteClick = { onNoteClick(item) },
                            onCheckClick = { onCheckClick(item) },
                            onMicroWinSwipe = { onMicroWinSwipe(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitCardHeaderRow(
    item: HabitWithDetails,
    selectedDate: LocalDate,
    weekStartDay: Int,
    showAddNote: Boolean,
    onNoteClick: () -> Unit,
    onCheckClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habit = item.habit
    val habitColor = Color(habit.colorHex)
    val freezeCyan = Color(0xFF4FC3F7)
    val done = item.todayLog?.isCompleted == true
    val frozen = item.todayLog?.isFrozen == true && !done
    val microWin = item.todayLog?.isMicroWin == true && !done
    val scheduled = HabitStreakEngine.isScheduledOn(habit, selectedDate)

    val subtitle = when {
        frozen -> "Frozen · Streak: ${item.stats.currentStreak}d protected"
        microWin -> "Micro-Win ✨ · Momentum kept (${item.stats.currentStreak}d)"
        !scheduled && !done -> "Rest · ${HabitStreakEngine.nextScheduledLabel(habit, selectedDate)}"
        habit.trackingTypeEnum() == TrackingType.COUNT -> {
            val c = item.todayLog?.completedCount ?: 0
            val u = habit.countUnit.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
            "$c/${habit.targetCount}$u"
        }
        habit.trackingTypeEnum() == TrackingType.CHECKLIST -> {
            val c = item.todayLog?.completedChecklistIndices()?.size ?: 0
            val total = habit.checklistItems().size
            val pct = if (total > 0) ((c.toFloat() / total.toFloat()) * 100f).toInt() else 0
            "$c/$total completed ($pct%)"
        }
        habit.trackingTypeEnum() == TrackingType.TIMER -> {
            val spentMin = (item.todayLog?.timerSecondsSpent ?: 0) / 60
            if (done) "${maxOf(spentMin, habit.timerTargetMinutes)}/${habit.timerTargetMinutes} min · Done"
            else if (spentMin > 0) "$spentMin/${habit.timerTargetMinutes} min"
            else "${habit.timerTargetMinutes}m focus · Streak: ${item.stats.currentStreak}d"
        }
        habit.frequencyTypeEnum() == FrequencyType.SOME_DAYS_PER_PERIOD -> {
            val (pDone, pTarget) = HabitStreakEngine.periodProgress(habit, item.logs, selectedDate, weekStartDay)
            val periodName = if (habit.periodUnitEnum() == PeriodUnit.WEEK) "this week" else "this month"
            if (pDone >= pTarget) "$pDone/$pTarget $periodName ✓"
            else "$pDone/$pTarget $periodName · Streak: ${item.stats.currentStreak}d"
        }
        habit.habitTypeEnum() == HabitType.QUIT -> {
            val s = item.stats.currentStreak
            val word = if (s == 1) "day" else "days"
            "Clean: $s $word"
        }
        else -> {
            val s = item.stats.currentStreak
            val word = if (s == 1) "day" else "days"
            "Streak: $s $word"
        }
    }

    val isTimerPlay = habit.trackingTypeEnum() == TrackingType.TIMER && !done && !frozen

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
                tint = if (frozen) freezeCyan else habitColor,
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
                color = when {
                    frozen -> freezeCyan
                    microWin -> colors.microWin
                    else -> colors.textSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (showAddNote) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(habitColor.copy(alpha = 0.14f))
                    .bouncyClick(onClick = onNoteClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.NoteAdd,
                    contentDescription = "Add Note",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
        }

        // Check / Play / Frozen / Micro-Win button with spring pulse + blur crossfade
        val completionRatio = habitCompletionRatio(habit, item.todayLog)
        val isPartial = !done && !frozen && !microWin && completionRatio > 0f && completionRatio < 1f
        Box(
            modifier = Modifier
                .size(44.dp)
                .pulseOnConfirm(Triple(done, frozen, microWin))
                .clip(CircleShape)
                .background(
                    when {
                        done -> habitColor
                        frozen -> freezeCyan.copy(alpha = 0.22f)
                        microWin -> colors.microWin.copy(alpha = 0.24f)
                        else -> habitColor.copy(alpha = 0.16f)
                    }
                )
                .then(
                    if (microWin) Modifier.border(1.5.dp, colors.microWin, CircleShape)
                    else Modifier
                )
                .bouncyClick(pressedScale = 0.90f, onClick = onCheckClick),
            contentAlignment = Alignment.Center
        ) {
            if (isPartial) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sw = 3.2.dp.toPx()
                    val inset = sw / 2f
                    val arcSize = Size(size.width - sw, size.height - sw)
                    drawArc(
                        color = habitColor.copy(alpha = 0.25f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = sw)
                    )
                    drawArc(
                        color = habitColor,
                        startAngle = -90f,
                        sweepAngle = 360f * completionRatio,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = sw, cap = StrokeCap.Round)
                    )
                }
            }
            CrossfadeBlurIcon(
                icon = when {
                    frozen -> Icons.Rounded.AcUnit
                    microWin -> Icons.Rounded.AutoAwesome
                    isTimerPlay -> Icons.Rounded.PlayArrow
                    else -> Icons.Rounded.Check
                },
                contentDescription = when {
                    done -> "Completed"
                    frozen -> "Frozen"
                    microWin -> "Micro-Win"
                    isPartial -> "${(completionRatio * 100).toInt()}% completed"
                    isTimerPlay -> "Start Focus Timer"
                    else -> "Mark Done"
                },
                tint = when {
                    done -> contrastContentColor(habitColor)
                    frozen -> freezeCyan
                    microWin -> colors.microWin
                    else -> colors.textPrimary
                },
                iconModifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun HabitListMatrixView(
    habits: List<HabitWithDetails>,
    allHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    today: LocalDate,
    selectedDate: LocalDate,
    weekStartDay: Int,
    onSelectDate: (LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onTapCell: (HabitWithDetails, LocalDate) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val freezeCyan = Color(0xFF4FC3F7)
    val days = remember(today) { (29L downTo 0L).map { today.minusDays(it) } }
    val hScroll = rememberScrollState()
    LaunchedEffect(days.size) {
        hScroll.scrollTo(hScroll.maxValue)
    }

    val doneOrFrozenByDay = remember(allLogs) {
        allLogs.filter { it.isCompleted || it.isFrozen }
            .groupBy { it.epochDay }
            .mapValues { (_, v) -> v.map { it.habitId }.toSet() }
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
                Column(
                    modifier = Modifier.width(114.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    days.forEach { day ->
                        val scheduled = allHabits.filter { HabitStreakEngine.isVisibleForDay(it, allLogs, day, weekStartDay) }
                        val doneSet = doneOrFrozenByDay[day.toEpochDay()].orEmpty()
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
                                val isSched = HabitStreakEngine.isScheduledOn(item.habit, day)
                                val cellColor = when {
                                    log?.isCompleted == true -> hc
                                    log?.isFrozen == true -> freezeCyan
                                    (log?.completedCount ?: 0) > 0 || (log?.timerSecondsSpent ?: 0) > 0 -> hc.copy(alpha = 0.52f)
                                    isSched -> hc.copy(alpha = 0.16f)
                                    else -> hc.copy(alpha = 0.05f)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cellColor)
                                        .clickable { onTapCell(item, day) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (log?.isFrozen == true && !log.isCompleted) {
                                        Icon(
                                            Icons.Rounded.AcUnit,
                                            contentDescription = "Frozen",
                                            tint = Color.Black,
                                            modifier = Modifier.size(18.dp)
                                        )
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

@Composable
fun DayMarkTopBar(
    dateText: String,
    prefixText: String = "Today",
    onTitleClick: (() -> Unit)? = null,
    onOpenFeedbackRoadmap: (() -> Unit)? = null,
    onOpenGuide: (() -> Unit)? = null,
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
            fontSize = 24.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .then(if (onTitleClick != null) Modifier.clickable(onClick = onTitleClick) else Modifier)
        )
        Spacer(Modifier.width(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onOpenFeedbackRoadmap != null) {
                TopCircleIconButton(
                    icon = Icons.Rounded.Lightbulb,
                    contentDescription = "Feedback & Roadmap",
                    tint = colors.accent,
                    bgColor = colors.surface,
                    onClick = onOpenFeedbackRoadmap
                )
            }
            if (onOpenGuide != null) {
                TopCircleIconButton(
                    icon = Icons.Rounded.HelpOutline,
                    contentDescription = "How to Use DayMark",
                    tint = colors.textPrimary,
                    bgColor = colors.surface,
                    onClick = onOpenGuide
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
private fun RoutineChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) colors.accent else colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.onAccent else colors.textSecondary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onAccent else colors.textPrimary
        )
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
    onOpenTemplates: () -> Unit,
    onImportBackup: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp),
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
                text = "Tap + below to create your first habit, browse opt-in templates, or import an existing backup (.isar or .json).",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.accent,
                modifier = Modifier.clickable(onClick = onAddHabit)
            ) {
                Text(
                    text = "Add Habit",
                    color = colors.onAccent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenTemplates,
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Browse Templates", color = colors.textPrimary)
            }
            Spacer(Modifier.height(8.dp))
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
