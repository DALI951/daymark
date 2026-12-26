package com.daymark.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.DailyCheckInEntity
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.ui.theme.LocalDayMarkColors
import java.time.LocalDate

private val MoodOptions = listOf(
    1 to "Rough",
    2 to "Low",
    3 to "Steady",
    4 to "Good",
    5 to "Peak"
)

private val EnergyOptions = listOf(
    1 to "Drained",
    2 to "Tired",
    3 to "Balanced",
    4 to "Charged",
    5 to "Electric"
)

private val FrictionTags = listOf(
    "Smooth Day",
    "Too Tired",
    "No Time",
    "Forgot",
    "Distracted",
    "Traveling"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyMoodPulseSheet(
    date: LocalDate,
    existing: DailyCheckInEntity?,
    onSave: (mood: Int, energy: Int, frictionTag: String, reflection: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    var mood by remember(existing) { mutableIntStateOf(existing?.moodScore ?: 4) }
    var energy by remember(existing) { mutableIntStateOf(existing?.energyScore ?: 3) }
    var friction by remember(existing) { mutableStateOf(existing?.frictionTag.orEmpty()) }
    var reflection by remember(existing) { mutableStateOf(existing?.reflection.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "DAILY PULSE · ${HabitStreakEngine.formatOrdinalDayMonth(date).uppercase()}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = colors.accent
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "How's your mood & energy?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            }

            // Mood selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mood", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary)
                    Text(
                        text = MoodOptions.firstOrNull { it.first == mood }?.second ?: "Steady",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoodOptions.forEach { (score, label) ->
                        val active = mood == score
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) colors.accent else colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (active) colors.accent else colors.border,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { mood = score },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = score.toString(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) colors.onAccent else colors.textPrimary
                            )
                        }
                    }
                }
            }

            // Energy selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Energy", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary)
                    Text(
                        text = EnergyOptions.firstOrNull { it.first == energy }?.second ?: "Balanced",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.freeze
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EnergyOptions.forEach { (score, _) ->
                        val active = energy == score
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) colors.freeze else colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (active) colors.freeze else colors.border,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { energy = score },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = score.toString(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) Color(0xFF06131A) else colors.textPrimary
                            )
                        }
                    }
                }
            }

            // Friction tags
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What shaped today?", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrictionTags.forEach { tag ->
                        val active = friction == tag
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) colors.accent.copy(alpha = 0.18f) else colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (active) colors.accent else colors.border,
                                    CircleShape
                                )
                                .clickable { friction = if (active) "" else tag }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) colors.accent else colors.textPrimary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = reflection,
                onValueChange = { if (it.length <= 240) reflection = it },
                label = { Text("Quick reflection (optional)") },
                placeholder = { Text("One win or takeaway from today...") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(mood, energy, friction, reflection)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Save Daily Pulse", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
