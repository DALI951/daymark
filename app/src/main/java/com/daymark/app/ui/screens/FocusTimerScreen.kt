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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import kotlinx.coroutines.delay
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
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val habitColor = Color(habit.colorHex)

    var isStopwatch by remember { mutableStateOf(false) }
    var targetMinutes by remember(habit.id) { mutableIntStateOf(habit.timerTargetMinutes.coerceIn(1, 180)) }
    var elapsedSeconds by remember(habit.id) { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    val totalTargetSeconds = (targetMinutes * 60).coerceAtLeast(60)
    val remainingSeconds = (totalTargetSeconds - elapsedSeconds).coerceAtLeast(0)

    // Keep screen awake only while timer is actively running
    DisposableEffect(isRunning) {
        view.keepScreenOn = isRunning
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(isRunning, isStopwatch, totalTargetSeconds) {
        while (isRunning) {
            delay(1000L)
            elapsedSeconds += 1
            if (!isStopwatch && elapsedSeconds >= totalTargetSeconds) {
                isRunning = false
                finished = true
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                break
            }
        }
    }

    BackHandler { onBack() }

    val pulseTransition = rememberInfiniteTransition(label = "focus_pulse")
    val breatheScale by pulseTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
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
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )

    val displaySeconds = if (isStopwatch) elapsedSeconds else remainingSeconds
    val timeFormatted = remember(displaySeconds) { formatSecondsClock(displaySeconds) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Subtle cinematic radial breathing glow in habitColor
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowAlpha = if (isRunning) 0.20f else if (finished) 0.28f else 0.11f
            val radius = size.minDimension * 0.62f * (if (isRunning) breatheScale else 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(habitColor.copy(alpha = glowAlpha), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.43f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width / 2f, size.height * 0.43f)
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
                        .background(Color(0xFF141414))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Mode switcher (Countdown / Stopwatch)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF141414))
                        .padding(3.dp)
                ) {
                    TimerModePill(
                        label = "Countdown",
                        selected = !isStopwatch,
                        accent = habitColor,
                        onClick = {
                            if (isStopwatch) {
                                isRunning = false
                                finished = false
                                elapsedSeconds = 0
                                isStopwatch = false
                            }
                        }
                    )
                    TimerModePill(
                        label = "Stopwatch",
                        selected = isStopwatch,
                        accent = habitColor,
                        onClick = {
                            if (!isStopwatch) {
                                isRunning = false
                                finished = false
                                elapsedSeconds = 0
                                isStopwatch = true
                            }
                        }
                    )
                }

                Spacer(Modifier.size(42.dp))
            }

            // Habit Header Pill
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF141414))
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
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (habit.cueTrigger.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = habit.cueTrigger,
                        fontSize = 12.sp,
                        color = Color(0xFF8E8E93),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Giant Precision Circular Dial
            Box(
                modifier = Modifier.size(274.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 12.dp.toPx()
                    val inset = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = Color(0xFF1C1C1C),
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
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        color = if (finished || isRunning) habitColor else Color(0xFF8E8E93)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = timeFormatted,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White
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
                        color = Color(0xFF8E8E93)
                    )
                }
            }

            // Quick duration preset pills (countdown mode when not finished)
            if (!isStopwatch) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(5, 15, 25, 45).forEach { mins ->
                        val selected = targetMinutes == mins && elapsedSeconds == 0
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) habitColor.copy(alpha = 0.22f) else Color(0xFF141414),
                            modifier = Modifier.clickable {
                                isRunning = false
                                finished = false
                                elapsedSeconds = 0
                                targetMinutes = mins
                            }
                        ) {
                            Text(
                                text = "${mins}m",
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) habitColor else Color(0xFFCCCCCC),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF141414),
                        modifier = Modifier.clickable {
                            targetMinutes = (targetMinutes + 5).coerceAtMost(180)
                            finished = false
                        }
                    ) {
                        Text(
                            text = "+5m",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(34.dp))
            }

            // Bottom transport controls + Complete & Log button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF161616))
                            .clickable {
                                isRunning = false
                                finished = false
                                elapsedSeconds = 0
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(habitColor)
                            .clickable {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (finished) {
                                    finished = false
                                    elapsedSeconds = 0
                                    isRunning = true
                                } else {
                                    isRunning = !isRunning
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

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (elapsedSeconds > 0 || finished) habitColor.copy(alpha = 0.20f) else Color(0xFF161616))
                            .clickable {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                val secsToLog = if (elapsedSeconds > 0) elapsedSeconds else totalTargetSeconds
                                onCompleteSession(secsToLog, true)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Finish and Log",
                            tint = if (elapsedSeconds > 0 || finished) habitColor else Color(0xFF8E8E93),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val secsToLog = if (elapsedSeconds > 0) elapsedSeconds else totalTargetSeconds
                        onCompleteSession(secsToLog, true)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (finished) habitColor else Color(0xFF181818),
                        contentColor = if (finished) contrastContentColor(habitColor) else Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (finished) "Complete & Log Session" else if (elapsedSeconds >= 60) "Finish Early & Mark Done (${elapsedSeconds / 60}m)" else "Mark Habit Complete",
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
            color = if (selected) contrastContentColor(accent) else Color(0xFF9E9E9E)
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
