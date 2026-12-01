package com.daymark.app.ui.screens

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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.DashboardLayout
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.TrackingType
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.ui.DayMarkUiState
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.components.AddNoteDialog
import com.daymark.app.ui.components.ChecklistCheckInDialog
import com.daymark.app.ui.components.HabitHeatmapGrid
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor

@Composable
fun HabitsDashboardScreen(
    uiState: DayMarkUiState,
    onToggleHabit: (HabitEntity) -> Unit,
    onToggleChecklistItem: (HabitEntity, Int) -> Unit,
    onSaveNote: (Long, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onOpenLayoutPicker: () -> Unit,
    onOpenShareProgress: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddHabit: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    var noteHabit by remember { mutableStateOf<HabitWithDetails?>(null) }
    var checklistHabit by remember { mutableStateOf<HabitWithDetails?>(null) }

    val filtered = remember(uiState.habits, uiState.selectedCategoryId, uiState.settings.dashboardLayout) {
        val byCategory = uiState.selectedCategoryId?.let { cid ->
            uiState.habits.filter { it.habit.categoryId == cid }
        } ?: uiState.habits

        if (uiState.settings.dashboardLayout == DashboardLayout.AGENDA) {
            byCategory.filter { it.stats.scheduledToday }
        } else {
            byCategory
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Header matching reference: "Today, 1st Dec" + circular action icons
        DayMarkTopBar(
            dateText = HabitStreakEngine.formatOrdinalDayMonth(uiState.today),
            layout = uiState.settings.dashboardLayout,
            onOpenLayoutPicker = onOpenLayoutPicker,
            onOpenShareProgress = onOpenShareProgress,
            onOpenSettings = onOpenSettings
        )

        // Category Filter Chips (if any categories exist)
        if (uiState.categories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp)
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
                isAgenda = uiState.settings.dashboardLayout == DashboardLayout.AGENDA,
                onAddHabit = onOpenAddHabit
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.settings.dashboardLayout == DashboardLayout.AGENDA) {
                    val doneCount = filtered.count { it.stats.completedToday }
                    item(key = "agenda_progress") {
                        AgendaProgressBanner(done = doneCount, total = filtered.size)
                    }
                    val todo = filtered.filter { !it.stats.completedToday }
                    val done = filtered.filter { it.stats.completedToday }
                    if (todo.isNotEmpty()) {
                        item(key = "hdr_todo") {
                            Text(
                                text = "TO DO TODAY (${todo.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                            )
                        }
                        items(todo, key = { "todo_${it.habit.id}" }) { item ->
                            HabitListRowCard(
                                item = item,
                                today = uiState.today,
                                showAddNote = uiState.settings.showAddNoteButton,
                                onCardClick = { onOpenHabitDetail(item.habit.id) },
                                onCheckClick = {
                                    if (item.habit.trackingTypeEnum() == TrackingType.CHECKLIST && item.habit.checklistItems().isNotEmpty()) {
                                        checklistHabit = item
                                    } else {
                                        onToggleHabit(item.habit)
                                    }
                                },
                                onNoteClick = { noteHabit = item }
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
                        items(done, key = { "done_${it.habit.id}" }) { item ->
                            HabitListRowCard(
                                item = item,
                                today = uiState.today,
                                showAddNote = uiState.settings.showAddNoteButton,
                                onCardClick = { onOpenHabitDetail(item.habit.id) },
                                onCheckClick = {
                                    if (item.habit.trackingTypeEnum() == TrackingType.CHECKLIST && item.habit.checklistItems().isNotEmpty()) {
                                        checklistHabit = item
                                    } else {
                                        onToggleHabit(item.habit)
                                    }
                                },
                                onNoteClick = { noteHabit = item }
                            )
                        }
                    }
                } else if (uiState.settings.dashboardLayout == DashboardLayout.LIST) {
                    items(filtered, key = { it.habit.id }) { item ->
                        HabitListRowCard(
                            item = item,
                            today = uiState.today,
                            showAddNote = uiState.settings.showAddNoteButton,
                            onCardClick = { onOpenHabitDetail(item.habit.id) },
                            onCheckClick = {
                                if (item.habit.trackingTypeEnum() == TrackingType.CHECKLIST && item.habit.checklistItems().isNotEmpty()) {
                                    checklistHabit = item
                                } else {
                                    onToggleHabit(item.habit)
                                }
                            },
                            onNoteClick = { noteHabit = item }
                        )
                    }
                } else {
                    // GRID VIEW (Streak-based heatmap cards)
                    items(filtered, key = { it.habit.id }) { item ->
                        HabitGridStreakCard(
                            item = item,
                            today = uiState.today,
                            showAddNote = uiState.settings.showAddNoteButton,
                            onCardClick = { onOpenHabitDetail(item.habit.id) },
                            onCheckClick = {
                                if (item.habit.trackingTypeEnum() == TrackingType.CHECKLIST && item.habit.checklistItems().isNotEmpty()) {
                                    checklistHabit = item
                                } else {
                                    onToggleHabit(item.habit)
                                }
                            },
                            onNoteClick = { noteHabit = item }
                        )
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
                onSaveNote(target.habit.id, note)
                noteHabit = null
            }
        )
    }

    checklistHabit?.let { target ->
        val fresh = uiState.habits.firstOrNull { it.habit.id == target.habit.id } ?: target
        ChecklistCheckInDialog(
            habit = fresh.habit,
            log = fresh.todayLog,
            onToggleItem = { idx -> onToggleChecklistItem(fresh.habit, idx) },
            onDismiss = { checklistHabit = null }
        )
    }
}

@Composable
fun DayMarkTopBar(
    dateText: String,
    layout: DashboardLayout? = null,
    onOpenLayoutPicker: (() -> Unit)? = null,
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
                    append("Today, ")
                }
                withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Medium)) {
                    append(dateText)
                }
            },
            fontSize = 23.sp
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (layout != null && onOpenLayoutPicker != null) {
                val layoutIcon = when (layout) {
                    DashboardLayout.GRID -> Icons.Rounded.GridView
                    DashboardLayout.LIST -> Icons.Rounded.ViewStream
                    DashboardLayout.AGENDA -> Icons.Rounded.ViewAgenda
                }
                TopCircleIconButton(
                    icon = layoutIcon,
                    contentDescription = "Switch Layout",
                    tint = colors.accent,
                    onClick = onOpenLayoutPicker
                )
            }
            TopCircleIconButton(
                icon = Icons.Rounded.Share,
                contentDescription = "Share Progress",
                tint = colors.textPrimary,
                onClick = onOpenShareProgress
            )
            TopCircleIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = colors.textPrimary,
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
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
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
            .border(1.dp, if (selected) colors.accent else colors.border, RoundedCornerShape(20.dp))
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
private fun AgendaProgressBanner(done: Int, total: Int) {
    val colors = LocalDayMarkColors.current
    val pct = if (total == 0) 0f else done.toFloat() / total.toFloat()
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Focus", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    "$done / $total done",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { pct },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = colors.accent,
                trackColor = colors.surfaceElevated
            )
        }
    }
}

@Composable
private fun HabitGridStreakCard(
    item: HabitWithDetails,
    today: java.time.LocalDate,
    showAddNote: Boolean,
    onCardClick: () -> Unit,
    onCheckClick: () -> Unit,
    onNoteClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habit = item.habit
    val habitColor = Color(habit.colorHex)
    val done = item.stats.completedToday

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(habitColor.copy(alpha = 0.18f)),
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
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (item.stats.currentStreak > 0) habitColor else colors.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${item.stats.currentStreak} day streak",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hasNote) habitColor.copy(alpha = 0.20f) else colors.surfaceElevated)
                            .clickable(onClick = onNoteClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Add Note",
                            tint = if (hasNote) habitColor else colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }

                HabitCheckButton(
                    habit = habit,
                    done = done,
                    currentCount = item.todayLog?.completedCount ?: 0,
                    onClick = onCheckClick
                )
            }

            Spacer(Modifier.height(14.dp))

            HabitHeatmapGrid(
                habit = habit,
                logs = item.logs,
                today = today,
                weeks = 16
            )
        }
    }
}

@Composable
private fun HabitListRowCard(
    item: HabitWithDetails,
    today: java.time.LocalDate,
    showAddNote: Boolean,
    onCardClick: () -> Unit,
    onCheckClick: () -> Unit,
    onNoteClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habit = item.habit
    val habitColor = Color(habit.colorHex)
    val done = item.stats.completedToday
    val completedEpochDays = remember(item.logs) {
        item.logs.filter { it.isCompleted }.map { it.epochDay }.toSet()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onCardClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Colored vertical accent bar matching List Widget aesthetic
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(habitColor)
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(habitColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = HabitIcons.resolve(habit.iconKey),
                    contentDescription = null,
                    tint = habitColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (done) colors.textSecondary else colors.textPrimary,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Last 7 days mini indicators
                    for (offset in 6 downTo 0) {
                        val d = today.minusDays(offset.toLong())
                        val isDone = d.toEpochDay() in completedEpochDays
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isDone) habitColor else habitColor.copy(alpha = 0.18f))
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${item.stats.currentStreak}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }

            if (showAddNote) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = "Add Note",
                    tint = if (!item.todayLog?.note.isNullOrBlank()) habitColor else colors.textMuted,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNoteClick)
                        .padding(3.dp)
                )
                Spacer(Modifier.width(8.dp))
            }

            HabitCheckButton(
                habit = habit,
                done = done,
                currentCount = item.todayLog?.completedCount ?: 0,
                onClick = onCheckClick
            )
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
    val colors = LocalDayMarkColors.current
    val tracking = habit.trackingTypeEnum()

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(
                when {
                    done -> habitColor
                    tracking == TrackingType.COUNT && currentCount > 0 -> habitColor.copy(alpha = 0.25f)
                    else -> colors.surfaceElevated
                }
            )
            .border(
                width = 1.5.dp,
                color = if (done) habitColor else habitColor.copy(alpha = 0.55f),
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
                modifier = Modifier.size(22.dp)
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
                modifier = Modifier.size(20.dp)
            )
            else -> Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Mark Done",
                tint = habitColor.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun EmptyHabitsState(
    isAgenda: Boolean,
    onAddHabit: () -> Unit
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
                text = if (isAgenda) "No habits scheduled today" else "Start your first habit",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap the + button below to track daily streaks, counts, or checklists.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.accent,
                modifier = Modifier.clickable(onClick = onAddHabit)
            ) {
                Text(
                    text = "Add Habit",
                    color = colors.onAccent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }
    }
}
