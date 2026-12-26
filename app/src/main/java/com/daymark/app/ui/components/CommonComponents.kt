package com.daymark.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.ui.theme.HabitIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitLogEntity
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Simple, bold, dead-centered DayMark app icon:
 * Vibrant accent rounded square with a centered dark circle and crisp bold accent checkmark.
 */
@Composable
fun DayMarkLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    accentColor: Color = Color(0xFFFFD600)
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val bgRadius = s * 0.24f
        drawRoundRect(
            color = accentColor,
            size = Size(s, s),
            cornerRadius = CornerRadius(bgRadius, bgRadius)
        )
        val center = Offset(s / 2f, s / 2f)
        drawCircle(
            color = Color(0xFF111111),
            radius = s * 0.34f,
            center = center
        )
        val check = Path().apply {
            moveTo(s * 0.34f, s * 0.51f)
            lineTo(s * 0.46f, s * 0.63f)
            lineTo(s * 0.67f, s * 0.38f)
        }
        drawPath(
            path = check,
            color = accentColor,
            style = Stroke(width = s * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Exact sleek pill toggle switch matching the reference General Settings & Add Habit screenshots.
 */
@Composable
fun DayMarkSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    activeColor: Color = LocalDayMarkColors.current.accent,
    outlineWhenOff: Boolean = false
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) activeColor else if (outlineWhenOff) Color.Black else Color(0xFF2B2B2B),
        label = "switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) contrastContentColor(activeColor) else Color.White,
        label = "switch_thumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 4.dp,
        label = "switch_offset"
    )
    Box(
        modifier = Modifier
            .width(50.dp)
            .height(29.dp)
            .clip(CircleShape)
            .background(trackColor)
            .then(
                if (!checked && outlineWhenOff) {
                    Modifier.border(1.8.dp, Color.White, CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(21.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Custom 2x2 rounded-tile Grid icon matching the bottom-left nav icon in Screenshot_20261201_213611.
 */
@Composable
fun BottomGridIcon(tint: Color, size: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        val gap = s * 0.14f
        val tile = (s - gap) / 2f
        val cr = CornerRadius(s * 0.12f, s * 0.12f)
        drawRoundRect(tint, Offset(0f, 0f), Size(tile, tile), cr)
        drawRoundRect(tint, Offset(tile + gap, 0f), Size(tile, tile), cr)
        drawRoundRect(tint, Offset(0f, tile + gap), Size(tile, tile), cr)
        drawRoundRect(tint, Offset(tile + gap, tile + gap), Size(tile, tile), cr)
    }
}

/**
 * Custom rounded-square Timeline Bars icon matching the yellow bottom-right nav icon in Screenshot_20261201_213611.
 */
@Composable
fun BottomTimelineIcon(active: Boolean, activeColor: Color, inactiveColor: Color, size: Dp = 27.dp) {
    val bg = if (active) activeColor else inactiveColor
    val barColor = if (active) contrastContentColor(activeColor) else Color(0xFF000000)
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        drawRoundRect(color = bg, size = Size(s, s), cornerRadius = CornerRadius(s * 0.22f, s * 0.22f))
        val h = s * 0.12f
        val cr = CornerRadius(h / 2f, h / 2f)
        // Top bar (left-aligned)
        drawRoundRect(barColor, Offset(s * 0.18f, s * 0.24f), Size(s * 0.36f, h), cr)
        // Middle bar (right-aligned)
        drawRoundRect(barColor, Offset(s * 0.44f, s * 0.44f), Size(s * 0.38f, h), cr)
        // Bottom bar (center-left)
        drawRoundRect(barColor, Offset(s * 0.24f, s * 0.64f), Size(s * 0.46f, h), cr)
    }
}

/**
 * Gold ribbon medal badge matching "Unlocked N day streak" in Screenshot_20261201_213611.
 */
@Composable
fun StreakMedalBadge(size: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        // Red/orange ribbons at bottom
        val leftRibbon = Path().apply {
            moveTo(s * 0.30f, s * 0.62f)
            lineTo(s * 0.22f, s * 0.96f)
            lineTo(s * 0.38f, s * 0.86f)
            lineTo(s * 0.48f, s * 0.96f)
            lineTo(s * 0.48f, s * 0.62f)
            close()
        }
        val rightRibbon = Path().apply {
            moveTo(s * 0.70f, s * 0.62f)
            lineTo(s * 0.78f, s * 0.96f)
            lineTo(s * 0.62f, s * 0.86f)
            lineTo(s * 0.52f, s * 0.96f)
            lineTo(s * 0.52f, s * 0.62f)
            close()
        }
        drawPath(leftRibbon, Color(0xFFE65100))
        drawPath(rightRibbon, Color(0xFFFF6D00))
        // Outer scalloped gold seal
        drawCircle(color = Color(0xFFFFB300), radius = s * 0.36f, center = Offset(s * 0.5f, s * 0.44f))
        // Inner bright gold face
        drawCircle(color = Color(0xFFFFE082), radius = s * 0.26f, center = Offset(s * 0.5f, s * 0.44f))
        // Inner ring highlight
        drawCircle(
            color = Color(0xFFF57F17),
            radius = s * 0.14f,
            center = Offset(s * 0.5f, s * 0.44f),
            style = Stroke(width = s * 0.05f)
        )
    }
}

/**
 * Geometric Triangle + Square + Circle Categories emblem matching Screenshot_20261201_213715.
 */
@Composable
fun CategoriesGeometricIcon(tint: Color, size: Dp = 56.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        // Top triangle
        val tri = Path().apply {
            moveTo(s * 0.50f, s * 0.06f)
            lineTo(s * 0.74f, s * 0.46f)
            lineTo(s * 0.26f, s * 0.46f)
            close()
        }
        drawPath(tri, tint)
        // Bottom-left square
        drawRoundRect(
            color = tint,
            topLeft = Offset(s * 0.12f, s * 0.54f),
            size = Size(s * 0.34f, s * 0.34f),
            cornerRadius = CornerRadius(s * 0.04f, s * 0.04f)
        )
        // Bottom-right circle
        drawCircle(
            color = tint,
            radius = s * 0.18f,
            center = Offset(s * 0.72f, s * 0.71f)
        )
    }
}

data class HabitGridMonthMarker(
    val column: Int,
    val label: String
)

data class HabitGridSpec(
    val startDate: LocalDate,
    val weekColumns: Int,
    val filterYear: Int?,
    val monthMarkers: List<HabitGridMonthMarker>,
    val todayColumn: Int?
)

/**
 * Pure geometry calculator for the sideways-scrollable full-year (53-54 weeks) or continuous
 * rolling 56-week habit heatmap grid. Pure display logic — never mutates logs or streaks.
 */
fun computeHabitGridSpec(
    today: LocalDate,
    yearMode: Boolean,
    displayYear: Int = today.year,
    rollingWeeks: Int = 56
): HabitGridSpec {
    if (yearMode) {
        val jan1 = LocalDate.of(displayYear, 1, 1)
        val dec31 = LocalDate.of(displayYear, 12, 31)
        val startDate = jan1.minusDays((jan1.dayOfWeek.value % 7).toLong())
        val endOfLastWeek = dec31.plusDays((6 - (dec31.dayOfWeek.value % 7)).toLong())
        val weekColumns = ((ChronoUnit.DAYS.between(startDate, endOfLastWeek) + 1L) / 7L).toInt().coerceAtLeast(52)

        val markers = (1..12).map { monthNum ->
            val firstOfMonth = LocalDate.of(displayYear, monthNum, 1)
            val col = (ChronoUnit.DAYS.between(startDate, firstOfMonth) / 7L).toInt()
            HabitGridMonthMarker(
                column = col,
                label = firstOfMonth.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            )
        }
        val todayCol = if (today.year == displayYear) {
            (ChronoUnit.DAYS.between(startDate, today) / 7L).toInt().coerceIn(0, weekColumns - 1)
        } else {
            null
        }
        return HabitGridSpec(
            startDate = startDate,
            weekColumns = weekColumns,
            filterYear = displayYear,
            monthMarkers = markers,
            todayColumn = todayCol
        )
    } else {
        val weeks = rollingWeeks.coerceAtLeast(1)
        val sundayOffset = today.dayOfWeek.value % 7
        val endOfWeek = today.plusDays((6 - sundayOffset).toLong())
        val startDate = endOfWeek.minusDays(weeks * 7L - 1L)

        val markers = mutableListOf<HabitGridMonthMarker>()
        for (col in 0 until weeks) {
            var firstOfMonthInCol: LocalDate? = null
            for (row in 0 until 7) {
                val d = startDate.plusDays(col * 7L + row)
                if (!d.isAfter(today) && d.dayOfMonth == 1) {
                    firstOfMonthInCol = d
                    break
                }
            }
            if (firstOfMonthInCol != null) {
                markers.add(
                    HabitGridMonthMarker(
                        column = col,
                        label = firstOfMonthInCol.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                    )
                )
            } else if (col == 0) {
                // Only add col-0 label if col 1 doesn't already start a new month (avoids overlap)
                val col1HasMonthStart = (0 until 7).any { r ->
                    startDate.plusDays(7L + r).dayOfMonth == 1
                }
                if (!col1HasMonthStart) {
                    markers.add(
                        HabitGridMonthMarker(
                            column = 0,
                            label = startDate.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                        )
                    )
                }
            }
        }
        return HabitGridSpec(
            startDate = startDate,
            weekColumns = weeks,
            filterYear = null,
            monthMarkers = markers,
            todayColumn = weeks - 1
        )
    }
}

/**
 * Pure hit-test mapper from a Canvas tap position (px) to the exact [LocalDate] in a [HabitGridSpec].
 * Returns null if the tapped cell is out of bounds or in the future.
 */
fun resolveHeatmapTapDate(
    spec: HabitGridSpec,
    tapX: Float,
    tapY: Float,
    cellPx: Float,
    gapPx: Float,
    today: LocalDate
): LocalDate? {
    val step = cellPx + gapPx
    if (step <= 0f || tapX < 0f || tapY < 0f) return null
    val col = (tapX / step).toInt()
    val row = (tapY / step).toInt()
    if (col !in 0 until spec.weekColumns || row !in 0 until 7) return null
    val date = spec.startDate.plusDays(col * 7L + row)
    if (spec.filterYear != null && date.year != spec.filterYear) return null
    if (date.isAfter(today)) return null
    return date
}

/**
 * Sideways-scrollable full-year (or continuous 56-week) 7-row habit heatmap with optional
 * month labels above each ~4-week block, top-right year switcher, and optional tap-to-inspect
 * cell popover for instant logging on any historical day.
 */
@Composable
fun HabitHeatmapGrid(
    habit: HabitEntity,
    logs: List<HabitLogEntity>,
    today: LocalDate,
    weeks: Int = 56,
    showMonthLabels: Boolean = true,
    yearMode: Boolean = true,
    onToggleDate: ((LocalDate) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDayMarkColors.current
    val habitColor = Color(habit.colorHex)
    val logMap = remember(logs) { logs.associateBy { it.epochDay } }
    var inspectedDate by remember(habit.id) { mutableStateOf<LocalDate?>(null) }

    var displayYear by remember(today.year, yearMode) { mutableIntStateOf(today.year) }
    val earliestYear = remember(logs, today.year) {
        val minLogYear = logs.minOfOrNull { LocalDate.ofEpochDay(it.epochDay).year } ?: today.year
        minOf(today.year - 1, minLogYear)
    }

    val spec = remember(today, yearMode, displayYear, weeks) {
        computeHabitGridSpec(
            today = today,
            yearMode = yearMode,
            displayYear = displayYear,
            rollingWeeks = weeks
        )
    }

    val cellDp = 11.dp
    val gapDp = 2.6.dp
    val stepDp = cellDp + gapDp
    val gridWidthDp = stepDp * spec.weekColumns - gapDp
    val gridHeightDp = cellDp * 7 + gapDp * 6

    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    LaunchedEffect(displayYear, yearMode, spec.weekColumns) {
        val stepPx = with(density) { stepDp.toPx() }
        val targetCol = spec.todayColumn
        if (!yearMode) {
            scrollState.scrollTo(scrollState.maxValue)
        } else if (targetCol != null) {
            // Keep Jan-Apr at left (0); scroll later months into view comfortably
            val desiredPx = ((targetCol - 16).coerceAtLeast(0) * stepPx).toInt()
            scrollState.scrollTo(desiredPx.coerceIn(0, scrollState.maxValue))
        } else {
            scrollState.scrollTo(0)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (yearMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(999.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val canPrev = displayYear > earliestYear - 3
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canPrev) { displayYear -= 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous year",
                            tint = if (canPrev) colors.textPrimary else colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = displayYear.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (displayYear == today.year) colors.textPrimary else colors.accent,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    val canNext = displayYear < today.year
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canNext) { displayYear += 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Next year",
                            tint = if (canNext) colors.textPrimary else colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
        ) {
            if (showMonthLabels) {
                Box(
                    modifier = Modifier
                        .width(gridWidthDp)
                        .height(16.dp)
                ) {
                    spec.monthMarkers.forEach { marker ->
                        Text(
                            text = marker.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textMuted,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.offset(x = stepDp * marker.column)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
            }

            val cellPx = with(density) { cellDp.toPx() }
            val gapPx = with(density) { gapDp.toPx() }

            Canvas(
                modifier = Modifier
                    .width(gridWidthDp)
                    .height(gridHeightDp)
                    .then(
                        if (onToggleDate != null) {
                            Modifier.pointerInput(spec, today) {
                                detectTapGestures { offset ->
                                    val hit = resolveHeatmapTapDate(
                                        spec = spec,
                                        tapX = offset.x,
                                        tapY = offset.y,
                                        cellPx = cellPx,
                                        gapPx = gapPx,
                                        today = today
                                    )
                                    inspectedDate = if (hit != null && hit == inspectedDate) null else hit
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                val cellSize = cellDp.toPx()
                val gap = gapDp.toPx()
                val cr = CornerRadius(2.4.dp.toPx(), 2.4.dp.toPx())
                val emptyScheduledColor = if (colors.isDark) habitColor.copy(alpha = 0.16f) else habitColor.copy(alpha = 0.19f)
                val futureEmptyColor = if (colors.isDark) habitColor.copy(alpha = 0.06f) else habitColor.copy(alpha = 0.07f)
                val restDayColor = if (colors.isDark) habitColor.copy(alpha = 0.045f) else habitColor.copy(alpha = 0.06f)
                val freezeColor = Color(0xFF4FC3F7)
                val microWinColor = colors.microWin
                val todayRingStroke = Stroke(width = 1.1.dp.toPx())

                for (col in 0 until spec.weekColumns) {
                    for (row in 0 until 7) {
                        val dayIndex = col * 7 + row
                        val date = spec.startDate.plusDays(dayIndex.toLong())
                        if (spec.filterYear != null && date.year != spec.filterYear) continue
                        if (spec.filterYear == null && date.isAfter(today)) continue

                        val x = col * (cellSize + gap)
                        val y = row * (cellSize + gap)
                        val isFuture = date.isAfter(today)
                        val log = if (isFuture) null else logMap[date.toEpochDay()]
                        val scheduled = HabitStreakEngine.isScheduledOn(habit, date)

                        val partialRatio = if (log != null && !log.isCompleted && !log.isFrozen && !log.isMicroWin) {
                            when (habit.trackingType) {
                                "CHECKLIST" -> {
                                    val total = habit.checklistItems().size
                                    if (total > 0) (log.completedChecklistIndices().size.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                }
                                "COUNT" -> (log.completedCount.toFloat() / habit.targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                                "TIMER" -> (log.timerSecondsSpent.toFloat() / (habit.timerTargetMinutes.coerceAtLeast(1) * 60).toFloat()).coerceIn(0f, 1f)
                                else -> 0f
                            }
                        } else 0f

                        val cellColor = when {
                            isFuture -> futureEmptyColor
                            log?.isCompleted == true -> habitColor
                            log?.isFrozen == true -> freezeColor
                            log?.isMicroWin == true -> habitColor.copy(alpha = 0.34f)
                            partialRatio > 0f -> habitColor.copy(alpha = 0.22f + 0.62f * partialRatio)
                            scheduled -> emptyScheduledColor
                            else -> restDayColor
                        }
                        drawRoundRect(
                            color = cellColor,
                            topLeft = Offset(x, y),
                            size = Size(cellSize, cellSize),
                            cornerRadius = cr
                        )
                        if (log?.isMicroWin == true && !log.isCompleted) {
                            drawCircle(
                                color = microWinColor,
                                radius = cellSize * 0.24f,
                                center = Offset(x + cellSize / 2f, y + cellSize / 2f)
                            )
                        }
                        if (date == inspectedDate) {
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(x, y),
                                size = Size(cellSize, cellSize),
                                cornerRadius = cr,
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        } else if (date == today && log?.isCompleted != true) {
                            drawRoundRect(
                                color = habitColor.copy(alpha = 0.85f),
                                topLeft = Offset(x, y),
                                size = Size(cellSize, cellSize),
                                cornerRadius = cr,
                                style = todayRingStroke
                            )
                        }
                    }
                }
            }
        }

        // Interactive Date Popover Strip when user taps any heatmap square
        val selDay = inspectedDate
        if (selDay != null && onToggleDate != null) {
            val selLog = logMap[selDay.toEpochDay()]
            val statusText = when {
                selLog?.isCompleted == true -> "Completed"
                selLog?.isFrozen == true -> "Frozen"
                selLog?.isMicroWin == true -> "Micro-Win"
                (selLog?.completedCount ?: 0) > 0 -> "Logged ${selLog?.completedCount}/${habit.targetCount}"
                else -> "Not logged"
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${HabitStreakEngine.formatOrdinalDayMonth(selDay)}, ${selDay.year} · $statusText",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    val noteBody = selLog?.note?.takeIf { it.isNotBlank() }?.let { raw ->
                        val (nTitle, nBody) = HabitStreakEngine.splitNoteTitleAndBody(raw)
                        nBody.ifBlank { nTitle }
                    }
                    if (!noteBody.isNullOrBlank()) {
                        Text(
                            text = noteBody,
                            fontSize = 10.5.sp,
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(habitColor)
                        .clickable {
                            onToggleDate(selDay)
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (selLog?.isCompleted == true) "Undo" else "Mark Done",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = contrastContentColor(habitColor)
                    )
                }
            }
        }
    }
}

@Composable
fun ConfettiBurstOverlay(trigger: Int) {
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    val particles = remember(trigger) {
        val palette = listOf(
            Color(0xFFFFD600), Color(0xFFEF5350), Color(0xFF29B6F6),
            Color(0xFF4CAF50), Color(0xFFAB47BC), Color(0xFFFF9800)
        )
        List(36) {
            val angle = Random.nextFloat() * 360f
            val speed = 0.25f + Random.nextFloat() * 0.75f
            Triple(angle, speed, palette[it % palette.size])
        }
    }

    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = LinearEasing))
    }

    val t = progress.value
    if (t <= 0f || t >= 1f) return

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.35f
        val maxDist = size.minDimension * 0.45f
        particles.forEach { (angleDeg, speed, color) ->
            val rad = Math.toRadians(angleDeg.toDouble())
            val dist = maxDist * speed * t
            val gravity = size.height * 0.22f * t * t
            val x = cx + (cos(rad) * dist).toFloat()
            val y = cy + (sin(rad) * dist).toFloat() + gravity
            drawCircle(
                color = color.copy(alpha = (1f - t).coerceIn(0f, 1f)),
                radius = 5.dp.toPx() * (1f - t * 0.35f),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun UpdateReadyDialog(
    version: String,
    features: List<String>,
    downloadProgressPercent: Int? = null,
    onInstallNow: () -> Unit,
    onLater: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val isDownloading = downloadProgressPercent != null
    Dialog(
        onDismissRequest = { /* Mandatory update — cannot dismiss */ },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF141414),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, Color(0xFF282828), RoundedCornerShape(24.dp))
                    .padding(22.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = if (isDownloading) "Downloading Update" else "Update Required",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "DayMark v$version",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accent
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "What's New",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF9E9E9E)
                )
                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    features.forEach { bullet ->
                        Row(
                            modifier = Modifier.padding(vertical = 3.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = bullet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFEDEDED)
                            )
                        }
                    }
                }

                if (isDownloading) {
                    Spacer(Modifier.height(14.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { (downloadProgressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = colors.accent,
                        trackColor = Color(0xFF282828)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Downloading... $downloadProgressPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9E9E9E)
                    )
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onInstallNow,
                    enabled = !isDownloading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = contrastContentColor(colors.accent)
                    )
                ) {
                    Text(
                        text = if (isDownloading) "Downloading Update..." else "Update Now",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

/**
 * Exact Count Habit Bottom Sheet matching uploaded Count check-in screenshot:
 * Circular habit icon + title + "Count · 1st Dec", large (-) [count / target unit] (+) row,
 * and thick rounded progress bar at bottom. Tapping the count number lets you enter a custom value.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountCheckInBottomSheet(
    habit: HabitEntity,
    date: LocalDate,
    currentCount: Int,
    onCountChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habitColor = Color(habit.colorHex)
    val target = habit.targetCount.coerceAtLeast(1)
    var showExactInput by remember { mutableStateOf(false) }
    var exactDraft by remember(currentCount) { mutableStateOf(currentCount.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color.Black else colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(habitColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = HabitIcons.resolve(habit.iconKey),
                        contentDescription = null,
                        tint = contrastContentColor(habitColor),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = habit.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Count · ${HabitStreakEngine.formatOrdinalDayMonth(date)}",
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(habitColor.copy(alpha = 0.16f))
                        .clickable { if (currentCount > 0) onCountChange(currentCount - 1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            exactDraft = currentCount.toString()
                            showExactInput = true
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$currentCount",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    val unitStr = habit.countUnit.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                    Text(
                        text = "/ $target$unitStr",
                        fontSize = 14.sp,
                        color = colors.textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(habitColor)
                        .clickable { onCountChange(currentCount + 1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase",
                        tint = contrastContentColor(habitColor),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            LinearProgressIndicator(
                progress = { (currentCount.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = habitColor,
                trackColor = habitColor.copy(alpha = 0.20f)
            )

            Spacer(Modifier.height(28.dp))
        }
    }

    if (showExactInput) {
        AlertDialog(
            onDismissRequest = { showExactInput = false },
            containerColor = colors.surface,
            title = { Text("Enter Count", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = exactDraft,
                    onValueChange = { exactDraft = it.filter(Char::isDigit).take(5) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCountChange(exactDraft.toIntOrNull()?.coerceAtLeast(0) ?: currentCount)
                        showExactInput = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = habitColor, contentColor = contrastContentColor(habitColor))
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExactInput = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
fun AddNoteDialog(
    habitTitle: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = LocalDayMarkColors.current
    var text by remember(initialNote) { mutableStateOf(initialNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = "Note for $habitTitle",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("How did it go today?", color = colors.textSecondary) },
                minLines = 3,
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun ChecklistCheckInDialog(
    habit: HabitEntity,
    log: HabitLogEntity?,
    onToggleItem: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val items = remember(habit) { habit.checklistItems() }
    val completed = log?.completedChecklistIndices() ?: emptySet()
    val habitColor = Color(habit.colorHex)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(habit.title, color = colors.textPrimary, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (items.isEmpty()) {
                    Text("No checklist items yet.", color = colors.textSecondary)
                } else {
                    items.forEachIndexed { idx, item ->
                        val checked = idx in completed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceElevated)
                                .clickable { onToggleItem(idx) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleItem(idx) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = habitColor,
                                    checkmarkColor = contrastContentColor(habitColor)
                                )
                            )
                            Text(
                                text = item,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = colors.accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitQuickActionSheet(
    habit: HabitEntity,
    date: LocalDate,
    isCompleted: Boolean,
    isFrozen: Boolean,
    isMicroWin: Boolean = false,
    availableFreezes: Int,
    onToggleComplete: () -> Unit,
    onToggleMicroWin: () -> Unit = {},
    onStartFocusTimer: () -> Unit,
    onAddNote: () -> Unit,
    onToggleFreeze: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val habitColor = Color(habit.colorHex)
    val freezeCyan = Color(0xFF4FC3F7)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF0E0E0E) else colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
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
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = HabitStreakEngine.formatOrdinalDayMonth(date),
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            QuickActionRow(
                icon = Icons.Rounded.CheckCircle,
                tint = habitColor,
                title = if (isCompleted) "Undo Check-in" else "Mark Complete",
                subtitle = if (isCompleted) "Clear completion for this day" else "Log habit as done",
                onClick = { onToggleComplete(); onDismiss() }
            )
            QuickActionRow(
                icon = Icons.Rounded.AutoAwesome,
                tint = colors.microWin,
                title = if (isMicroWin) "Clear Micro-Win" else "Log Micro-Win (2-Min Fallback)",
                subtitle = habit.microVersion.ifBlank { "Protect momentum on low-energy days" },
                onClick = { onToggleMicroWin(); onDismiss() }
            )
            QuickActionRow(
                icon = Icons.Rounded.Timer,
                tint = colors.accent,
                title = "Focus Timer",
                subtitle = "Launch distraction-free ${habit.timerTargetMinutes}m session",
                onClick = { onDismiss(); onStartFocusTimer() }
            )
            QuickActionRow(
                icon = Icons.Rounded.AcUnit,
                tint = freezeCyan,
                title = if (isFrozen) "Remove Streak Freeze" else "Freeze Day ($availableFreezes left)",
                subtitle = if (isFrozen) "Restore normal day status" else "Protect streak on a sick or rest day",
                onClick = { onToggleFreeze(); onDismiss() }
            )
            QuickActionRow(
                icon = Icons.AutoMirrored.Rounded.NoteAdd,
                tint = colors.textPrimary,
                title = "Add / Edit Note",
                subtitle = "Write a quick journal note for this day",
                onClick = { onDismiss(); onAddNote() }
            )
            QuickActionRow(
                icon = Icons.Rounded.Edit,
                tint = colors.textSecondary,
                title = "Edit Habit",
                subtitle = "Change schedule, cue, icon, or goal",
                onClick = { onDismiss(); onEdit() }
            )
            QuickActionRow(
                icon = Icons.Rounded.Archive,
                tint = colors.danger,
                title = "Archive Habit",
                subtitle = "Hide from dashboard while keeping history",
                onClick = { onArchive(); onDismiss() }
            )
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text(subtitle, fontSize = 12.sp, color = colors.textSecondary)
        }
    }
}

@Composable
fun AppLockScreenOverlay(
    biometricAvailable: Boolean,
    hasPin: Boolean,
    onRequestBiometric: () -> Unit,
    onVerifyPin: (String) -> Boolean
) {
    val colors = LocalDayMarkColors.current
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (biometricAvailable) {
            onRequestBiometric()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(24.dp))
                DayMarkLogoMark(size = 64.dp, accentColor = colors.accent)
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "DayMark is Locked",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (hasPin) "Enter your 4-digit PIN or use Biometrics" else "Authenticate with Face Unlock or Fingerprint",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF9E9E9E),
                    textAlign = TextAlign.Center
                )
            }

            if (hasPin) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        repeat(4) { idx ->
                            val filled = idx < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) colors.accent else Color(0xFF2B2B2B))
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = errorMsg.orEmpty(),
                        color = colors.danger,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.height(20.dp)
                    )
                    Spacer(Modifier.height(16.dp))

                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("BIO", "0", "DEL")
                    )
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (key == "BIO" || key == "DEL") Color.Transparent
                                            else Color(0xFF181818)
                                        )
                                        .clickable {
                                            when (key) {
                                                "BIO" -> if (biometricAvailable) onRequestBiometric()
                                                "DEL" -> {
                                                    if (enteredPin.isNotEmpty()) {
                                                        enteredPin = enteredPin.dropLast(1)
                                                        errorMsg = null
                                                    }
                                                }
                                                else -> {
                                                    if (enteredPin.length < 4) {
                                                        enteredPin += key
                                                        errorMsg = null
                                                        if (enteredPin.length == 4) {
                                                            if (!onVerifyPin(enteredPin)) {
                                                                errorMsg = "Incorrect PIN. Try again."
                                                                enteredPin = ""
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (key) {
                                        "BIO" -> if (biometricAvailable) {
                                            Icon(
                                                Icons.Rounded.Fingerprint,
                                                contentDescription = "Biometric Unlock",
                                                tint = colors.accent,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                        "DEL" -> Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        else -> Text(
                                            text = key,
                                            color = Color.White,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = onRequestBiometric,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = contrastContentColor(colors.accent)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Unlock with Face / Fingerprint", fontWeight = FontWeight.Bold)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color(0xFF666666),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "100% Offline & Private",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF666666)
                )
            }
        }
    }
}
