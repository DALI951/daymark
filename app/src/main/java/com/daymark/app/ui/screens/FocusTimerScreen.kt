package com.daymark.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.FocusSoundscape
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.focus.FocusTimerService
import com.daymark.app.ui.components.bouncyClick
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.time.LocalDate
import java.util.Locale

@Composable
fun FocusTimerScreen(
    habit: HabitEntity,
    date: LocalDate,
    alreadySpentSeconds: Int,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onCompleteSession: (elapsedSeconds: Int, markComplete: Boolean) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val habitColor = Color(habit.colorHex)

    val serviceState by FocusTimerService.state.collectAsState()
    val boundToThis = serviceState.habitId == habit.id && serviceState.epochDay == date.toEpochDay() && serviceState.isActive

    var localIsStopwatch by remember(habit.id) { mutableStateOf(false) }
    var localTargetMinutes by remember(habit.id) { mutableIntStateOf(habit.timerTargetMinutes.coerceIn(1, 180)) }
    var localSoundscape by remember { mutableStateOf(serviceState.soundscape) }

    val isStopwatch = if (boundToThis) serviceState.isStopwatch else localIsStopwatch
    val targetMinutes = if (boundToThis) serviceState.targetMinutes else localTargetMinutes
    val elapsedSeconds = if (boundToThis) serviceState.elapsedSeconds else 0
    val isRunning = boundToThis && serviceState.isRunning
    val finished = boundToThis && serviceState.isFinished
    val activeSoundscape = if (boundToThis) serviceState.soundscape else localSoundscape

    val totalTargetSeconds = (targetMinutes * 60).coerceAtLeast(60)
    val remainingSeconds = (totalTargetSeconds - elapsedSeconds).coerceAtLeast(0)

    DisposableEffect(isRunning) {
        view.keepScreenOn = isRunning
        onDispose { view.keepScreenOn = false }
    }

    BackHandler { onBack() }

    val pulseTransition = rememberInfiniteTransition(label = "focus_pulse")
    val breatheScale by pulseTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val rawProgress = if (isStopwatch) {
        ((elapsedSeconds % 60) / 60f)
    } else {
        (elapsedSeconds.toFloat() / totalTargetSeconds.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )

    val displaySeconds = if (isStopwatch) elapsedSeconds else remainingSeconds
    val timeFormatted = remember(displaySeconds) { formatSecondsClock(displaySeconds) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Atmospheric radial breathing glow in habitColor
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowAlpha = if (isRunning) 0.22f else if (finished) 0.30f else 0.11f
            val radius = size.minDimension * 0.65f * (if (isRunning) breatheScale else 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(habitColor.copy(alpha = glowAlpha), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.42f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width / 2f, size.height * 0.42f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.border, CircleShape)
                        .bouncyClick(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Mode switcher (Countdown / Stopwatch)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .padding(3.dp)
                ) {
                    TimerModePill(
                        label = "Countdown",
                        selected = !isStopwatch,
                        accent = habitColor,
                        onClick = {
                            if (isStopwatch) {
                                FocusTimerService.cancelSession(context)
                                localIsStopwatch = false
                            }
                        }
                    )
                    TimerModePill(
                        label = "Stopwatch",
                        selected = isStopwatch,
                        accent = habitColor,
                        onClick = {
                            if (!isStopwatch) {
                                FocusTimerService.cancelSession(context)
                                localIsStopwatch = true
                            }
                        }
                    )
                }

                Spacer(Modifier.size(42.dp))
            }

            // Habit Header Pill + Background badge
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = HabitIcons.resolve(habit.iconKey),
                        contentDescription = null,
                        tint = habitColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = habit.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isRunning) "Runs in background & lock screen · Live notification active"
                    else habit.cueTrigger.ifBlank { "Offline Focus Studio · Background-ready" },
                    fontSize = 11.5.sp,
                    color = if (isRunning) habitColor else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Giant Precision Circular Dial
            Box(
                modifier = Modifier.size(258.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 12.dp.toPx()
                    val inset = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = colors.surfaceElevated,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW)
                    )
                    val sweep = if (finished) 360f else (360f * animatedProgress)
                    if (sweep > 0f) {
                        drawArc(
                            color = habitColor,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (finished) "SESSION COMPLETE" else if (isRunning) "FOCUSING" else if (elapsedSeconds > 0) "PAUSED" else "READY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp,
                        color = if (finished || isRunning) habitColor else colors.textSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = timeFormatted,
                        style = TextStyle(
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                            color = colors.textPrimary
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    val loggedBeforeMin = alreadySpentSeconds / 60
                    Text(
                        text = when {
                            isStopwatch -> HabitStreakEngine.formatOrdinalDayMonth(date)
                            loggedBeforeMin > 0 -> "Goal ${targetMinutes}m · ${loggedBeforeMin}m logged today"
                            else -> "Goal: ${targetMinutes} min · ${HabitStreakEngine.formatOrdinalDayMonth(date)}"
                        },
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            }

            // Ambient Soundscapes Selector (100% Offline Procedural Audio)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = habitColor, modifier = Modifier.size(15.dp))
                    Text(
                        text = "AMBIENT SOUNDSCAPE",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = colors.textSecondary
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FocusSoundscape.entries.forEach { mode ->
                        val sel = activeSoundscape == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (sel) habitColor.copy(alpha = 0.20f) else colors.surface)
                                .border(
                                    1.dp,
                                    if (sel) habitColor else colors.border,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    localSoundscape = mode
                                    FocusTimerService.setSoundscape(context, mode)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) habitColor else colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Quick duration preset pills
            if (!isStopwatch) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(5, 15, 25, 45).forEach { mins ->
                        val selected = targetMinutes == mins && elapsedSeconds == 0
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) habitColor.copy(alpha = 0.22f) else colors.surface,
                            modifier = Modifier
                                .border(1.dp, if (selected) habitColor else colors.border, RoundedCornerShape(16.dp))
                                .clickable {
                                    FocusTimerService.cancelSession(context)
                                    localTargetMinutes = mins
                                }
                        ) {
                            Text(
                                text = "${mins}m",
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) habitColor else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        modifier = Modifier
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .clickable {
                                if (boundToThis) {
                                    FocusTimerService.addMinutes(context, 5)
                                } else {
                                    localTargetMinutes = (localTargetMinutes + 5).coerceAtMost(180)
                                }
                            }
                    ) {
                        Text(
                            text = "+5m",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Bottom transport controls + Cancel/Stop + Complete & Log button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Explicit Stop / Cancel control (immediately kills background service + soundscape)
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (boundToThis) colors.danger.copy(alpha = 0.16f) else colors.surface)
                            .border(1.dp, if (boundToThis) colors.danger.copy(alpha = 0.5f) else colors.border, CircleShape)
                            .bouncyClick {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                FocusTimerService.cancelSession(context)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop and Cancel Session",
                            tint = if (boundToThis) colors.danger else colors.textMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Play / Pause Foreground Service
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(habitColor)
                            .bouncyClick {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (boundToThis && !finished) {
                                    FocusTimerService.togglePause(context)
                                } else {
                                    FocusTimerService.startOrResume(
                                        context = context,
                                        habitId = habit.id,
                                        habitTitle = habit.title,
                                        epochDay = date.toEpochDay(),
                                        targetMinutes = localTargetMinutes,
                                        isStopwatch = localIsStopwatch,
                                        soundscape = activeSoundscape
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isRunning) "Pause" else "Start",
                            tint = contrastContentColor(habitColor),
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    // Quick Check Complete
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (elapsedSeconds > 0 || finished) habitColor.copy(alpha = 0.20f) else colors.surface)
                            .border(1.dp, colors.border, CircleShape)
                            .bouncyClick {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                val secsToLog = if (elapsedSeconds > 0) elapsedSeconds else totalTargetSeconds
                                FocusTimerService.cancelSession(context)
                                onCompleteSession(secsToLog, true)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Finish and Log",
                            tint = if (elapsedSeconds > 0 || finished) habitColor else colors.textSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val secsToLog = if (elapsedSeconds > 0) elapsedSeconds else totalTargetSeconds
                        FocusTimerService.cancelSession(context)
                        onCompleteSession(secsToLog, true)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (finished) habitColor else colors.surface,
                        contentColor = if (finished) contrastContentColor(habitColor) else colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (finished) "Done · Return to Dashboard"
                        else if (elapsedSeconds >= 60) "Finish Early & Mark Done (${elapsedSeconds / 60}m)"
                        else "Mark Habit Complete",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerModePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(17.dp))
            .background(if (selected) accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) contrastContentColor(accent) else colors.textSecondary
        )
    }
}

private fun formatSecondsClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}
