package com.daymark.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.TrackingType
import com.daymark.app.ui.HabitWithDetails
import com.daymark.app.ui.components.pulseOnConfirm
import com.daymark.app.ui.components.stagedReveal
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.time.LocalDate

@Composable
fun RoutineRunnerScreen(
    routineLabel: String,
    habits: List<HabitWithDetails>,
    today: LocalDate,
    onCompleteHabit: (HabitEntity) -> Unit,
    onLaunchTimer: (Long) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    var currentIndex by remember(habits.size) { mutableIntStateOf(0) }
    var completedInSession by remember { mutableIntStateOf(0) }
    var confirmPulse by remember { mutableIntStateOf(0) }

    val currentItem = habits.getOrNull(currentIndex)
    val isFinished = currentItem == null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(bottom = 20.dp)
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routineLabel,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (habits.isNotEmpty() && !isFinished) {
                    Text(
                        text = "Step ${currentIndex + 1} of ${habits.size}",
                        fontSize = 12.sp,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (habits.isNotEmpty()) {
            val progress = if (isFinished) 1f else (currentIndex.toFloat() / habits.size.toFloat())
            LinearProgressIndicator(
                progress = { progress },
                color = colors.accent,
                trackColor = colors.surfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isFinished) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.stagedReveal(0)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = colors.accent, modifier = Modifier.size(44.dp))
                    }
                    Text("Routine Complete!", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                    Text(
                        text = "You crushed $completedInSession habit${if (completedInSession == 1) "" else "s"} in this session.",
                        fontSize = 14.sp,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                        modifier = Modifier.heightIn(min = 50.dp)
                    ) {
                        Text("Back to Habits", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            } else {
                val habit = currentItem.habit
                val accent = Color(habit.colorHex)
                val todayDone = currentItem.logs.any { it.epochDay == today.toEpochDay() && it.isCompleted }

                // Stage the Focus: single centered spotlight card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.surface)
                        .border(1.5.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                        .padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = HabitIcons.resolve(habit.iconKey),
                            contentDescription = null,
                            tint = contrastContentColor(accent),
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Text(
                        text = habit.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    if (habit.description.isNotBlank()) {
                        Text(
                            text = habit.description,
                            fontSize = 14.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = when (habit.trackingTypeEnum()) {
                            TrackingType.TIMER -> "Focus Timer · ${habit.timerTargetMinutes} min"
                            TrackingType.COUNT -> "Target: ${habit.targetCount} ${habit.countUnit}".trim()
                            TrackingType.CHECKLIST -> "${habit.checklistItems().size} steps"
                            TrackingType.TICK -> "${currentItem.stats.currentStreak}d current streak"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )

                    if (habit.trackingTypeEnum() == TrackingType.TIMER && !todayDone) {
                        OutlinedButton(
                            onClick = { onLaunchTimer(habit.id) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open ${habit.timerTargetMinutes}m Focus Timer", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Thumb-zone Fitts's Law controls
        if (!isFinished && currentItem != null) {
            val habit = currentItem.habit
            val accent = Color(habit.colorHex)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { currentIndex++ },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier.heightIn(min = 54.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Skip", color = colors.textSecondary, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        confirmPulse++
                        onCompleteHabit(habit)
                        completedInSession++
                        currentIndex++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = contrastContentColor(accent)),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 54.dp)
                        .pulseOnConfirm(confirmPulse)
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Mark Done & Next", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
                }
            }
        }
    }
}
