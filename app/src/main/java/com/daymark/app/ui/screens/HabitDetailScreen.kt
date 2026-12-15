package com.daymark.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.data.model.HabitType
import com.daymark.app.data.model.TrackingType
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.domain.TimelineEvent
import com.daymark.app.domain.TimelineEventKind
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.components.ChecklistCheckInDialog
import com.daymark.app.ui.components.CountCheckInBottomSheet
import com.daymark.app.ui.components.StreakMedalBadge
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import com.daymark.app.ui.theme.habitTintedDarkBg
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
    item: HabitWithDetails,
    today: LocalDate,
    weekStartDayIso: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenFocusTimer: (LocalDate) -> Unit,
    onOpenNoteEditor: (LocalDate) -> Unit,
    onToggleDate: (LocalDate) -> Unit,
    onToggleFreezeDate: (LocalDate) -> Unit,
    onSetCount: (LocalDate, Int) -> Unit,
    onToggleChecklistItem: (LocalDate, Int) -> Unit,
    onResetQuitHabit: (String) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habit = item.habit
    val habitColor = Color(habit.colorHex)
    val freezeCyan = Color(0xFF4FC3F7)
    val tintedBg = habitTintedDarkBg(habitColor, alpha = 0.18f)

    val listState = rememberLazyListState()
    val showCollapsedBar by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 220 }
    }

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRelapseDialog by remember { mutableStateOf(false) }
    var showAchievementsSheet by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var countSheetDate by remember { mutableStateOf<LocalDate?>(null) }
    var checklistSheetDate by remember { mutableStateOf<LocalDate?>(null) }

    BackHandler {
        when {
            showDeleteConfirm -> showDeleteConfirm = false
            showRelapseDialog -> showRelapseDialog = false
            showAchievementsSheet -> showAchievementsSheet = false
            showCalendarSheet -> showCalendarSheet = false
            countSheetDate != null -> countSheetDate = null
            checklistSheetDate != null -> checklistSheetDate = null
            else -> onBack()
        }
    }

    val todayLog = remember(item.logs, today) {
        item.logs.firstOrNull { it.epochDay == today.toEpochDay() }
    }
    val completedToday = todayLog?.isCompleted == true
    val frozenToday = todayLog?.isFrozen == true && !completedToday
    val scheduledToday = HabitStreakEngine.isScheduledOn(habit, today)

    val habitTimeline = remember(habit, item.logs, today) {
        HabitStreakEngine.buildTimelineEvents(
            habits = listOf(habit),
            logs = item.logs,
            today = today,
            includeDetailedLogs = true
        )
    }
    val groupedTimeline = remember(habitTimeline) {
        habitTimeline.groupBy { HabitStreakEngine.formatMonthHeader(it.date) }
    }

    fun triggerActionForDate(date: LocalDate) {
        val logOnDate = item.logs.firstOrNull { it.epochDay == date.toEpochDay() }
        when (habit.trackingTypeEnum()) {
            TrackingType.COUNT -> countSheetDate = date
            TrackingType.CHECKLIST -> {
                if (habit.checklistItems().isNotEmpty()) checklistSheetDate = date
                else onToggleDate(date)
            }
            TrackingType.TIMER -> {
                if (logOnDate?.isCompleted == true) onToggleDate(date)
                else onOpenFocusTimer(date)
            }
            TrackingType.TICK -> onToggleDate(date)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 48.dp)
        ) {
            item(key = "hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tintedBg)
                        .padding(top = 64.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(habitColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = HabitIcons.resolve(habit.iconKey),
                            contentDescription = null,
                            tint = contrastContentColor(habitColor),
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = habit.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(10.dp))

                    val statusText = when {
                        completedToday -> "Completed"
                        frozenToday -> "Streak Frozen ❄️"
                        !scheduledToday -> "Rest Day · ${HabitStreakEngine.nextScheduledLabel(habit, today)}"
                        else -> "Pending"
                    }
                    val statusBg = when {
                        frozenToday -> freezeCyan.copy(alpha = 0.22f)
                        completedToday -> habitColor.copy(alpha = 0.24f)
                        else -> habitColor.copy(alpha = 0.12f)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(statusBg)
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = statusText,
                            fontSize = 13.sp,
                            color = if (frozenToday) freezeCyan else Color.White.copy(alpha = 0.85f)
                        )
                    }

                    if (habit.cueTrigger.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Cue: ${habit.cueTrigger}",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.62f),
                            textAlign = TextAlign.Center
                        )
                    }

                    // Live Quit-Habit Sobriety / Clean-Time Counter Card
                    if (habit.habitTypeEnum() == HabitType.QUIT) {
                        Spacer(Modifier.height(14.dp))
                        QuitCleanTimeCard(
                            quitStartEpochMillis = habit.quitStartEpochMillis,
                            createdDateEpochDay = habit.createdDateEpochDay,
                            accentColor = habitColor,
                            onRelapseClick = { showRelapseDialog = true }
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    // Row: (i) Schedule > pill on left | Trophy, Chart, Calendar square buttons on right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable(onClick = onEdit)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = habit.frequencyTypeEnum().label,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailActionSquare(
                                icon = Icons.Rounded.EmojiEvents,
                                contentDescription = "Achievements",
                                onClick = { showAchievementsSheet = true }
                            )
                            DetailActionSquare(
                                icon = Icons.Rounded.BarChart,
                                contentDescription = "Analytics",
                                onClick = onOpenAnalytics
                            )
                            DetailActionSquare(
                                icon = Icons.Rounded.CalendarMonth,
                                contentDescription = "Calendar",
                                onClick = { showCalendarSheet = true }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // 3 KPI tiles row: Current Streak | Best Streak | Score
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroStatTile("${item.stats.currentStreak}", "Current Streak", Modifier.weight(1f))
                        HeroStatTile("${item.stats.bestStreak}", "Best Streak", Modifier.weight(1f))
                        HeroStatTile("${item.stats.habitScorePercent.roundToInt()}%", "Score", Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(12.dp))

                    // 3 functional hero pills: Note | Focus | Freeze (N)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroActionPill(
                            icon = Icons.AutoMirrored.Rounded.NoteAdd,
                            label = "Note",
                            tint = Color.White,
                            bg = Color.White.copy(alpha = 0.07f),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenNoteEditor(today) }
                        )
                        HeroActionPill(
                            icon = Icons.Rounded.Timer,
                            label = "Focus",
                            tint = Color.White,
                            bg = Color.White.copy(alpha = 0.07f),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenFocusTimer(today) }
                        )
                        HeroActionPill(
                            icon = Icons.Rounded.AcUnit,
                            label = if (frozenToday) "Unfreeze" else "Freeze (${item.stats.availableFreezes})",
                            tint = if (frozenToday) freezeCyan else Color.White,
                            bg = if (frozenToday) freezeCyan.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.07f),
                            modifier = Modifier.weight(1f),
                            onClick = { onToggleFreezeDate(today) }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Full-width bright habit-colored Done / Count / Timer CTA button
                    val ctaLabel = when (habit.trackingTypeEnum()) {
                        TrackingType.COUNT -> {
                            val c = todayLog?.completedCount ?: 0
                            val u = habit.countUnit.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                            "$c/${habit.targetCount}$u"
                        }
                        TrackingType.CHECKLIST -> {
                            val c = todayLog?.completedChecklistIndices()?.size ?: 0
                            "$c/${habit.checklistItems().size} Done"
                        }
                        TrackingType.TIMER -> {
                            val spentMin = (todayLog?.timerSecondsSpent ?: 0) / 60
                            if (completedToday) "Done (${maxOf(spentMin, habit.timerTargetMinutes)}m)"
                            else "Start ${habit.timerTargetMinutes}m Focus"
                        }
                        TrackingType.TICK -> if (completedToday) "Done" else "Mark as Done"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (completedToday || habit.trackingTypeEnum() == TrackingType.COUNT) habitColor else habitColor.copy(alpha = 0.88f))
                            .clickable { triggerActionForDate(today) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (habit.trackingTypeEnum() == TrackingType.TIMER && !completedToday) {
                                Icons.Rounded.PlayArrow
                            } else {
                                Icons.Rounded.CheckCircle
                            },
                            contentDescription = null,
                            tint = contrastContentColor(habitColor),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = ctaLabel,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = contrastContentColor(habitColor)
                        )
                    }
                }
            }

            // Per-Habit Vertical Timeline on pure black below hero
            groupedTimeline.forEach { (monthHeader, monthEvents) ->
                item(key = "hdr_$monthHeader") {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .padding(start = 33.dp)
                                .width(4.dp)
                                .height(46.dp)
                                .background(Color(0xFF1A1A1A))
                        )
                        Text(
                            text = monthHeader,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )
                    }
                }
                items(monthEvents, key = { it.id }) { event ->
                    HabitDetailTimelineRow(
                        event = event,
                        onClick = {
                            if (event.kind == TimelineEventKind.NOTE_LOGGED) {
                                onOpenNoteEditor(event.date)
                            }
                        }
                    )
                }
            }
        }

        // Sticky Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (showCollapsedBar) tintedBg else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(26.dp))
            }

            if (showCollapsedBar) {
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(habitColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = HabitIcons.resolve(habit.iconKey),
                        contentDescription = null,
                        tint = contrastContentColor(habitColor),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = habit.title,
                    fontSize = 20.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            Box {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { showMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    containerColor = colors.surface
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Habit", color = colors.textPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = colors.textSecondary) },
                        onClick = { showMenu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Archive Habit", color = colors.textPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.Archive, null, tint = colors.textSecondary) },
                        onClick = { showMenu = false; onArchive() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Habit", color = colors.danger) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = colors.danger) },
                        onClick = { showMenu = false; showDeleteConfirm = true }
                    )
                }
            }
        }
    }

    if (showAchievementsSheet) {
        AchievementsBottomSheet(
            bestStreak = item.stats.bestStreak,
            onDismiss = { showAchievementsSheet = false }
        )
    }

    if (showCalendarSheet) {
        HabitCalendarBottomSheet(
            habit = habit,
            habitColor = habitColor,
            logs = item.logs,
            today = today,
            weekStartDayIso = weekStartDayIso,
            onTapDate = { d -> triggerActionForDate(d) },
            onLongPressDate = { d -> onToggleFreezeDate(d) },
            onDismiss = { showCalendarSheet = false }
        )
    }

    countSheetDate?.let { d ->
        val log = item.logs.firstOrNull { it.epochDay == d.toEpochDay() }
        CountCheckInBottomSheet(
            habit = habit,
            date = d,
            currentCount = log?.completedCount ?: 0,
            onCountChange = { c -> onSetCount(d, c) },
            onDismiss = { countSheetDate = null }
        )
    }

    checklistSheetDate?.let { d ->
        val log = item.logs.firstOrNull { it.epochDay == d.toEpochDay() }
        ChecklistCheckInDialog(
            habit = habit,
            log = log,
            onToggleItem = { idx -> onToggleChecklistItem(d, idx) },
            onDismiss = { checklistSheetDate = null }
        )
    }

    if (showRelapseDialog) {
        RelapseReflectionDialog(
            habitTitle = habit.title,
            accentColor = habitColor,
            onDismiss = { showRelapseDialog = false },
            onConfirmReset = { note ->
                showRelapseDialog = false
                onResetQuitHabit(note)
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface,
            title = { Text("Delete Habit?", color = colors.textPrimary) },
            text = { Text("This will permanently remove \"${habit.title}\" and all its history.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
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
private fun QuitCleanTimeCard(
    quitStartEpochMillis: Long,
    createdDateEpochDay: Long,
    accentColor: Color,
    onRelapseClick: () -> Unit
) {
    val startMs = remember(quitStartEpochMillis, createdDateEpochDay) {
        if (quitStartEpochMillis > 0L) quitStartEpochMillis
        else createdDateEpochDay * 86_400_000L
    }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val diffSec = ((nowMs - startMs) / 1000L).coerceAtLeast(0L)
    val days = diffSec / 86400L
    val hours = (diffSec % 86400L) / 3600L
    val minutes = (diffSec % 3600L) / 60L
    val seconds = diffSec % 60L

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.32f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "CLEAN TIME",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = Color.White.copy(alpha = 0.55f)
                )
                Text(
                    text = String.format(Locale.US, "%dd %02dh %02dm %02ds", days, hours, minutes, seconds),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                )
            }
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable(onClick = onRelapseClick)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = Color(0xFFEF5350), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Reset", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFEF5350))
        }
    }
}

@Composable
private fun RelapseReflectionDialog(
    habitTitle: String,
    accentColor: Color,
    onDismiss: () -> Unit,
    onConfirmReset: (String) -> Unit
) {
    val colors = LocalDayMarkColors.current
    var triggerNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Reset Clean Timer?", color = colors.textPrimary) },
        text = {
            Column {
                Text(
                    text = "Setbacks are data, not defeat. Your Best Streak stays saved. Optionally note what triggered \"$habitTitle\" so you spot the pattern next time:",
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = triggerNote,
                    onValueChange = { triggerNote = it },
                    placeholder = { Text("Trigger or reflection (optional)", color = colors.textMuted) },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReset(triggerNote) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.danger, contentColor = Color.White)
            ) {
                Text("Reset Timer", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep Going", color = colors.textSecondary)
            }
        }
    )
}

@Composable
private fun HeroActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DetailActionSquare(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun HeroStatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Medium, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f), maxLines = 1)
    }
}

@Composable
private fun HabitDetailTimelineRow(
    event: TimelineEvent,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habitColor = Color(event.habitColorHex)
    val freezeCyan = Color(0xFF4FC3F7)
    val pillBg = when (event.kind) {
        TimelineEventKind.TASK_STARTED, TimelineEventKind.COUNT_LOGGED, TimelineEventKind.NOTE_LOGGED -> Color(0xFF111111)
        TimelineEventKind.STREAK_FROZEN -> freezeCyan.copy(alpha = 0.14f)
        else -> habitColor.copy(alpha = 0.14f)
    }
    val textColor = when (event.kind) {
        TimelineEventKind.TASK_STARTED, TimelineEventKind.COUNT_LOGGED, TimelineEventKind.NOTE_LOGGED -> Color.White
        TimelineEventKind.STREAK_FROZEN -> freezeCyan
        else -> habitColor
    }
    val dateLabel = when (event.kind) {
        TimelineEventKind.COUNT_LOGGED, TimelineEventKind.NOTE_LOGGED, TimelineEventKind.STREAK_FROZEN ->
            HabitStreakEngine.formatMediumDate(event.date)
        else -> HabitStreakEngine.formatShortDate(event.date)
    }

    Box(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            modifier = Modifier
                .padding(start = 33.dp)
                .width(4.dp)
                .fillMaxHeight()
                .background(Color(0xFF1A1A1A))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 14.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (event.kind == TimelineEventKind.STREAK_FROZEN) freezeCyan else habitColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (event.kind == TimelineEventKind.STREAK_FROZEN) Icons.Rounded.AcUnit else HabitIcons.resolve(event.habitIconKey),
                    contentDescription = null,
                    tint = if (event.kind == TimelineEventKind.STREAK_FROZEN) Color.Black else contrastContentColor(habitColor),
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(pillBg)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (event.kind) {
                    TimelineEventKind.STREAK_UNLOCKED -> StreakMedalBadge(size = 24.dp)
                    TimelineEventKind.COUNT_LOGGED -> Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(habitColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, null, tint = contrastContentColor(habitColor), modifier = Modifier.size(14.dp))
                    }
                    TimelineEventKind.STREAK_FROZEN -> Icon(Icons.Rounded.AcUnit, null, tint = freezeCyan, modifier = Modifier.size(22.dp))
                    TimelineEventKind.NOTE_LOGGED -> Icon(Icons.AutoMirrored.Rounded.NoteAdd, null, tint = habitColor, modifier = Modifier.size(22.dp))
                    TimelineEventKind.ONGOING_STREAK, TimelineEventKind.STREAK_ENDED -> Icon(
                        Icons.Rounded.LocalFireDepartment, null, tint = habitColor, modifier = Modifier.size(23.dp)
                    )
                    TimelineEventKind.TASK_STARTED -> Icon(Icons.Rounded.Flag, null, tint = habitColor, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.message,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (event.secondaryText.isNotBlank()) {
                        Text(
                            text = event.secondaryText,
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(dateLabel, fontSize = 12.sp, color = colors.textMuted)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AchievementsBottomSheet(
    bestStreak: Int,
    onDismiss: () -> Unit
) {
    val row1 = listOf(1, 7, 14, 30)
    val row2 = listOf(50, 100, 200, 365, 730)
    val badgeTints = mapOf(
        1 to Color(0xFFFFCA28),
        7 to Color(0xFF4CAF50),
        14 to Color(0xFF26A69A),
        30 to Color(0xFF29B6F6),
        50 to Color(0xFF5C6BC0),
        100 to Color(0xFFAB47BC),
        200 to Color(0xFFEC407A),
        365 to Color(0xFFFF7043),
        730 to Color(0xFFFFD600)
    )

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.Black) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Achievements", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row1.forEach { days ->
                    AchievementMedalItem(
                        days = days,
                        unlocked = bestStreak >= days,
                        tint = badgeTints[days] ?: Color(0xFFFFD600)
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row2.forEach { days ->
                    AchievementMedalItem(
                        days = days,
                        unlocked = bestStreak >= days,
                        tint = badgeTints[days] ?: Color(0xFFFFD600)
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AchievementMedalItem(days: Int, unlocked: Boolean, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center
        ) {
            if (unlocked) {
                StreakMedalBadge(size = 52.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (days == 1) "1 day" else "$days days",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun HabitCalendarBottomSheet(
    habit: HabitEntity,
    habitColor: Color,
    logs: List<HabitLogEntity>,
    today: LocalDate,
    weekStartDayIso: Int,
    onTapDate: (LocalDate) -> Unit,
    onLongPressDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val freezeCyan = Color(0xFF4FC3F7)
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    val doneEpochs = remember(logs) { logs.filter { it.isCompleted }.map { it.epochDay }.toSet() }
    val frozenEpochs = remember(logs) { logs.filter { it.isFrozen && !it.isCompleted }.map { it.epochDay }.toSet() }
    val startDow = DayOfWeek.of(weekStartDayIso.coerceIn(1, 7))
    val dayHeaders = remember(startDow) {
        (0..6).map { startDow.plus(it.toLong()).name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() } }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.Black) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous Month", tint = habitColor)
                }
                Text(
                    text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next Month", tint = habitColor)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        color = Color(0xFF7A7A7A)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            val firstOfMonth = currentMonth.atDay(1)
            val leading = (firstOfMonth.dayOfWeek.value - startDow.value + 7) % 7
            val gridStart = firstOfMonth.minusDays(leading.toLong())
            val totalWeeks = 6

            for (w in 0 until totalWeeks) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0 until 7) {
                        val date = gridStart.plusDays((w * 7 + c).toLong())
                        val inMonth = date.month == currentMonth.month
                        val isFuture = date.isAfter(today)
                        val isDone = date.toEpochDay() in doneEpochs
                        val isFrozen = date.toEpochDay() in frozenEpochs
                        val isSched = HabitStreakEngine.isScheduledOn(habit, date)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isDone -> habitColor.copy(alpha = 0.16f)
                                        isFrozen -> freezeCyan.copy(alpha = 0.18f)
                                        else -> Color.Transparent
                                    }
                                )
                                .then(
                                    when {
                                        isDone -> Modifier.border(1.8.dp, habitColor, RoundedCornerShape(12.dp))
                                        isFrozen -> Modifier.border(1.8.dp, freezeCyan, RoundedCornerShape(12.dp))
                                        else -> Modifier
                                    }
                                )
                                .combinedClickable(
                                    enabled = !isFuture,
                                    onClick = { onTapDate(date) },
                                    onLongClick = { onLongPressDate(date) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                fontSize = 15.sp,
                                fontWeight = if (isDone || isFrozen) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isDone -> Color.White
                                    isFrozen -> freezeCyan
                                    !inMonth -> Color(0xFF333333)
                                    isFuture -> Color(0xFF444444)
                                    !isSched -> Color(0xFF555555)
                                    else -> Color(0xFFB5B5B5)
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Tap any day to check in · Long-press a day to freeze ❄️",
                fontSize = 12.sp,
                color = Color(0xFF6E6E73),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun HabitAnalyticsScreen(
    item: HabitWithDetails,
    today: LocalDate,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habit = item.habit
    val habitColor = Color(habit.colorHex)
    var scoreRangeIndex by remember { mutableIntStateOf(0) }
    var barMonth by remember { mutableStateOf(YearMonth.from(today)) }

    BackHandler { onBack() }

    val rangeDays = when (scoreRangeIndex) {
        0 -> 14
        1 -> 30
        else -> 90
    }
    val scoreHistory = remember(habit, item.logs, today, rangeDays) {
        HabitStreakEngine.computeHabitScoreHistory(habit, item.logs, today, daysBack = rangeDays)
    }
    val totalFocusMins = remember(item.logs) { item.logs.sumOf { it.timerSecondsSpent } / 60 }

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
            Text("Analytics", fontSize = 22.sp, color = colors.textPrimary)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AnalyticsStatBox("${item.stats.currentStreak}", "Current Streak", Modifier.weight(1f))
                    AnalyticsStatBox("${item.stats.bestStreak}", "Best Streak", Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AnalyticsStatBox("${item.stats.totalCompleted}", "Completions", Modifier.weight(1f))
                    AnalyticsStatBox("${item.stats.completionRatePercent}%", "Completion Rate", Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AnalyticsStatBox("${item.stats.totalDaysTracked}", "Total Days", Modifier.weight(1f))
                    AnalyticsStatBox("${item.stats.habitScorePercent.roundToInt()}%", "Score", Modifier.weight(1f))
                }
            }
            if (totalFocusMins > 0 || item.stats.usedFreezes > 0) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AnalyticsStatBox("${totalFocusMins}m", "Focus Logged", Modifier.weight(1f))
                        AnalyticsStatBox("${item.stats.usedFreezes}", "Freezes Used", Modifier.weight(1f))
                    }
                }
            }

            // Score Line Chart Card
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Score", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("14D", "30D", "90D").forEachIndexed { idx, lbl ->
                            val sel = scoreRangeIndex == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) habitColor else colors.surface)
                                    .clickable { scoreRangeIndex = idx }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    lbl,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) contrastContentColor(habitColor) else colors.textSecondary
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            val padL = 24.dp.toPx()
                            val padR = 12.dp.toPx()
                            val padT = 12.dp.toPx()
                            val padB = 12.dp.toPx()
                            val chartW = (size.width - padL - padR).coerceAtLeast(1f)
                            val chartH = (size.height - padT - padB).coerceAtLeast(1f)

                            for (g in 0..4) {
                                val y = padT + chartH * (g / 4f)
                                drawLine(Color(0xFF1F1F1F), Offset(padL, y), Offset(size.width - padR, y), strokeWidth = 1f)
                            }

                            if (scoreHistory.size >= 2) {
                                val path = Path()
                                val pts = scoreHistory.mapIndexed { idx, (_, sc) ->
                                    val x = padL + chartW * (idx.toFloat() / (scoreHistory.size - 1).toFloat())
                                    val y = padT + chartH * (1f - (sc.toFloat() / 100f).coerceIn(0f, 1f))
                                    Offset(x, y)
                                }
                                pts.forEachIndexed { i, p ->
                                    if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                                }
                                drawPath(
                                    path,
                                    color = habitColor,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawCircle(habitColor, radius = 4.5.dp.toPx(), center = pts.first())
                                drawCircle(habitColor, radius = 4.5.dp.toPx(), center = pts.last())
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(HabitStreakEngine.formatShortDate(scoreHistory.first().first), fontSize = 11.sp, color = colors.textMuted)
                            Text(HabitStreakEngine.formatShortDate(scoreHistory.last().first), fontSize = 11.sp, color = colors.textMuted)
                        }
                    }
                }
            }

            // Completion Monthly Bar Chart Card
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Completion", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { barMonth = barMonth.minusMonths(1) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev", tint = habitColor)
                        }
                        Text(
                            barMonth.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)),
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                        IconButton(onClick = { barMonth = barMonth.plusMonths(1) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = habitColor)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val weeklyCounts = remember(item.logs, barMonth) {
                        val done = item.logs.filter { it.isCompleted }.map { LocalDate.ofEpochDay(it.epochDay) }.toSet()
                        val days = HabitStreakEngine.daysInMonth(barMonth)
                        days.chunked(7).map { chunk -> chunk.count { it in done } }
                    }
                    Column(modifier = Modifier.padding(16.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        ) {
                            val n = weeklyCounts.size.coerceAtLeast(1)
                            val barW = size.width / (n * 2f)
                            val gap = (size.width - barW * n) / (n + 1)
                            weeklyCounts.forEachIndexed { idx, cnt ->
                                val x = gap + idx * (barW + gap)
                                drawRoundRect(
                                    color = habitColor.copy(alpha = 0.14f),
                                    topLeft = Offset(x, 0f),
                                    size = Size(barW, size.height),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                                val h = size.height * (cnt / 7f).coerceIn(0f, 1f)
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
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            weeklyCounts.forEachIndexed { i, cnt ->
                                Text("W${i + 1} ($cnt)", fontSize = 11.sp, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            // Full 365-Day Year-in-Pixels Heatmap
            item {
                Spacer(Modifier.height(4.dp))
                Text("Year in Pixels (365 Days)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                YearInPixelsCard(
                    habit = habit,
                    logs = item.logs,
                    today = today
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun YearInPixelsCard(
    habit: HabitEntity,
    logs: List<HabitLogEntity>,
    today: LocalDate
) {
    val colors = LocalDayMarkColors.current
    val habitColor = Color(habit.colorHex)
    val freezeCyan = Color(0xFF4FC3F7)
    val logMap = remember(logs) { logs.associateBy { it.epochDay } }
    val weeks = 53
    val totalDays = weeks * 7
    val startDate = remember(today) {
        val sundayOffset = today.dayOfWeek.value % 7
        val endOfWeek = today.plusDays((6 - sundayOffset).toLong())
        endOfWeek.minusDays((totalDays - 1).toLong())
    }
    val scroll = rememberScrollState()
    LaunchedEffect(Unit) {
        scroll.scrollTo(scroll.maxValue)
    }

    val doneThisYear = remember(logs, today) {
        val cutoff = today.minusDays(364).toEpochDay()
        logs.count { it.isCompleted && it.epochDay in cutoff..today.toEpochDay() }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$doneThisYear completions in last 365 days",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(habitColor))
                    Text("Done", fontSize = 10.sp, color = colors.textMuted)
                    Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(freezeCyan))
                    Text("Frozen", fontSize = 10.sp, color = colors.textMuted)
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(modifier = Modifier.horizontalScroll(scroll)) {
                val cellDp = 11.dp
                val gapDp = 3.dp
                val canvasW = (cellDp + gapDp) * weeks
                val canvasH = (cellDp + gapDp) * 7
                Column {
                    Canvas(modifier = Modifier.width(canvasW).height(canvasH)) {
                        val cellPx = cellDp.toPx()
                        val gapPx = gapDp.toPx()
                        val cr = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                        for (col in 0 until weeks) {
                            for (row in 0 until 7) {
                                val date = startDate.plusDays((col * 7 + row).toLong())
                                if (date.isAfter(today)) continue
                                val log = logMap[date.toEpochDay()]
                                val sched = HabitStreakEngine.isScheduledOn(habit, date)
                                val c = when {
                                    log?.isCompleted == true -> habitColor
                                    log?.isFrozen == true -> freezeCyan
                                    (log?.completedCount ?: 0) > 0 -> habitColor.copy(alpha = 0.5f)
                                    sched -> habitColor.copy(alpha = 0.14f)
                                    else -> habitColor.copy(alpha = 0.045f)
                                }
                                drawRoundRect(
                                    color = c,
                                    topLeft = Offset(col * (cellPx + gapPx), row * (cellPx + gapPx)),
                                    size = Size(cellPx, cellPx),
                                    cornerRadius = cr
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.width(canvasW),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val months = listOf(0, 8, 17, 26, 35, 44, 52).map { col ->
                            startDate.plusDays((col * 7).toLong()).format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))
                        }
                        months.forEach { m ->
                            Text(m, fontSize = 10.sp, color = colors.textMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsStatBox(value: String, label: String, modifier: Modifier = Modifier) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 12.sp, color = colors.textSecondary)
        }
    }
}
