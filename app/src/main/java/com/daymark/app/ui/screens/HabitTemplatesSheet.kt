package com.daymark.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitType
import com.daymark.app.data.model.PeriodUnit
import com.daymark.app.data.model.TimeOfDay
import com.daymark.app.data.model.TrackingType
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor

data class HabitTemplate(
    val id: String,
    val pack: String,
    val title: String,
    val description: String,
    val colorHex: Long,
    val iconKey: String,
    val habitType: HabitType = HabitType.BUILD,
    val frequencyType: FrequencyType = FrequencyType.EVERYDAY,
    val frequencyDaysCsv: String = "",
    val targetDaysPerPeriod: Int = 3,
    val periodUnit: PeriodUnit = PeriodUnit.WEEK,
    val trackingType: TrackingType = TrackingType.TICK,
    val targetCount: Int = 1,
    val countUnit: String = "",
    val timerTargetMinutes: Int = 15,
    val checklistItems: List<String> = emptyList(),
    val timeOfDay: TimeOfDay = TimeOfDay.ANYTIME,
    val cueTrigger: String = ""
) {
    fun toHabitEntity(): HabitEntity = HabitEntity(
        title = title,
        description = description,
        colorHex = colorHex,
        iconKey = iconKey,
        type = habitType.name,
        frequencyType = frequencyType.name,
        frequencyDaysCsv = frequencyDaysCsv,
        targetDaysPerPeriod = targetDaysPerPeriod,
        periodUnit = periodUnit.name,
        trackingType = trackingType.name,
        targetCount = targetCount,
        countUnit = countUnit,
        checklistItemsJson = HabitEntity.encodeChecklist(checklistItems),
        timeOfDay = timeOfDay.name,
        cueTrigger = cueTrigger,
        timerTargetMinutes = timerTargetMinutes,
        quitStartEpochMillis = if (habitType == HabitType.QUIT) System.currentTimeMillis() else 0L
    )

    fun badgeSummary(): String {
        val track = when (trackingType) {
            TrackingType.TICK -> if (habitType == HabitType.QUIT) "Quit Counter" else "Daily Check"
            TrackingType.COUNT -> "$targetCount ${countUnit.ifBlank { "times" }}"
            TrackingType.TIMER -> "${timerTargetMinutes}m Focus"
            TrackingType.CHECKLIST -> "${checklistItems.size} steps"
        }
        val freq = when (frequencyType) {
            FrequencyType.EVERYDAY -> "Everyday"
            FrequencyType.SPECIFIC_DAYS_OF_WEEK -> "Weekly"
            FrequencyType.SPECIFIC_DAYS_OF_MONTH -> "Monthly"
            FrequencyType.SOME_DAYS_PER_PERIOD -> "${targetDaysPerPeriod}x / ${periodUnit.label.lowercase()}"
        }
        return "$freq · $track"
    }
}

object HabitTemplateCatalog {
    val packs: List<String> = listOf("All", "Morning", "Fitness", "Deep Focus", "Faith & Mind", "Detox")

    val all: List<HabitTemplate> = listOf(
        // Morning
        HabitTemplate(
            id = "hydrate",
            pack = "Morning",
            title = "Drink Water",
            description = "Stay hydrated throughout the day.",
            colorHex = 0xFF29B6F6L,
            iconKey = "drop",
            trackingType = TrackingType.COUNT,
            targetCount = 8,
            countUnit = "glasses",
            timeOfDay = TimeOfDay.MORNING,
            cueTrigger = "Right after waking up"
        ),
        HabitTemplate(
            id = "morning_sunlight",
            pack = "Morning",
            title = "Morning Sunlight",
            description = "Get 10 minutes of natural daylight early.",
            colorHex = 0xFFFFD600L,
            iconKey = "sun",
            trackingType = TrackingType.TIMER,
            timerTargetMinutes = 10,
            timeOfDay = TimeOfDay.MORNING,
            cueTrigger = "Within 30 min of waking"
        ),
        HabitTemplate(
            id = "morning_routine",
            pack = "Morning",
            title = "Morning Routine",
            description = "Win the first 30 minutes of your day.",
            colorHex = 0xFFFF9800L,
            iconKey = "alarm",
            trackingType = TrackingType.CHECKLIST,
            checklistItems = listOf("Make bed", "Drink water", "Stretch 5 min", "Plan top 3 tasks"),
            timeOfDay = TimeOfDay.MORNING,
            cueTrigger = "As soon as alarm goes off"
        ),

        // Fitness
        HabitTemplate(
            id = "pushups",
            pack = "Fitness",
            title = "Push-Ups",
            description = "Build upper-body strength with daily reps.",
            colorHex = 0xFFEF5350L,
            iconKey = "dumbbell",
            trackingType = TrackingType.COUNT,
            targetCount = 30,
            countUnit = "reps",
            timeOfDay = TimeOfDay.ANYTIME,
            cueTrigger = "Before taking a shower"
        ),
        HabitTemplate(
            id = "gym_3x",
            pack = "Fitness",
            title = "Gym Workout",
            description = "Strength training 3 days a week.",
            colorHex = 0xFFFF5722L,
            iconKey = "dumbbell",
            frequencyType = FrequencyType.SOME_DAYS_PER_PERIOD,
            targetDaysPerPeriod = 3,
            periodUnit = PeriodUnit.WEEK,
            trackingType = TrackingType.TICK,
            timeOfDay = TimeOfDay.AFTERNOON,
            cueTrigger = "Right after work / classes"
        ),
        HabitTemplate(
            id = "walk_8k",
            pack = "Fitness",
            title = "Daily Walk",
            description = "Clear your head with a brisk 20-minute walk.",
            colorHex = 0xFF4CAF50L,
            iconKey = "walk",
            trackingType = TrackingType.TIMER,
            timerTargetMinutes = 20,
            timeOfDay = TimeOfDay.AFTERNOON,
            cueTrigger = "After lunch"
        ),

        // Deep Focus
        HabitTemplate(
            id = "deep_work",
            pack = "Deep Focus",
            title = "Deep Work Block",
            description = "Zero distractions, single-task focus session.",
            colorHex = 0xFF7C4DFFL,
            iconKey = "computer",
            frequencyType = FrequencyType.SPECIFIC_DAYS_OF_WEEK,
            frequencyDaysCsv = "1,2,3,4,5",
            trackingType = TrackingType.TIMER,
            timerTargetMinutes = 45,
            timeOfDay = TimeOfDay.MORNING,
            cueTrigger = "Phone in another room"
        ),
        HabitTemplate(
            id = "read_pages",
            pack = "Deep Focus",
            title = "Read Books",
            description = "Read 15 pages every day to compound knowledge.",
            colorHex = 0xFF42A5F5L,
            iconKey = "book",
            trackingType = TrackingType.COUNT,
            targetCount = 15,
            countUnit = "pages",
            timeOfDay = TimeOfDay.EVENING,
            cueTrigger = "Before going to sleep"
        ),
        HabitTemplate(
            id = "code_practice",
            pack = "Deep Focus",
            title = "Daily Coding",
            description = "Ship code or practice problem solving.",
            colorHex = 0xFF26C6DAL,
            iconKey = "code",
            trackingType = TrackingType.TIMER,
            timerTargetMinutes = 30,
            timeOfDay = TimeOfDay.ANYTIME,
            cueTrigger = "After opening laptop"
        ),

        // Faith & Mind
        HabitTemplate(
            id = "fajr",
            pack = "Faith & Mind",
            title = "Wake Up for Fajr",
            description = "Start every day on time with prayer and peace.",
            colorHex = 0xFFFFD600L,
            iconKey = "home",
            trackingType = TrackingType.TICK,
            timeOfDay = TimeOfDay.MORNING,
            cueTrigger = "At first Fajr alarm"
        ),
        HabitTemplate(
            id = "quran_read",
            pack = "Faith & Mind",
            title = "Read Quran",
            description = "Consistent daily recitation and reflection.",
            colorHex = 0xFF26A69AL,
            iconKey = "menu_book",
            trackingType = TrackingType.COUNT,
            targetCount = 4,
            countUnit = "pages",
            timeOfDay = TimeOfDay.MORNING,
            cueTrigger = "Right after Fajr"
        ),
        HabitTemplate(
            id = "gratitude",
            pack = "Faith & Mind",
            title = "Evening Gratitude",
            description = "Reflect on 3 blessings before sleep.",
            colorHex = 0xFFAB47BCL,
            iconKey = "journal",
            trackingType = TrackingType.TICK,
            timeOfDay = TimeOfDay.EVENING,
            cueTrigger = "When getting into bed"
        ),
        HabitTemplate(
            id = "meditate",
            pack = "Faith & Mind",
            title = "Breathe & Reset",
            description = "Quiet your mind with intentional breathing.",
            colorHex = 0xFF66BB6AL,
            iconKey = "meditate",
            trackingType = TrackingType.TIMER,
            timerTargetMinutes = 10,
            timeOfDay = TimeOfDay.ANYTIME,
            cueTrigger = "Before starting afternoon work"
        ),

        // Detox (Quit Habits!)
        HabitTemplate(
            id = "no_doomscroll",
            pack = "Detox",
            title = "No Doomscrolling",
            description = "Stay free from mindless short-form feeds.",
            colorHex = 0xFFEC407AL,
            iconKey = "no_phone",
            habitType = HabitType.QUIT,
            trackingType = TrackingType.TICK,
            timeOfDay = TimeOfDay.EVENING,
            cueTrigger = "Plug phone in across the room"
        ),
        HabitTemplate(
            id = "no_sugar",
            pack = "Detox",
            title = "No Junk Food",
            description = "Stay clean from processed sugar and fast food.",
            colorHex = 0xFFE57358L,
            iconKey = "no_food",
            habitType = HabitType.QUIT,
            trackingType = TrackingType.TICK,
            timeOfDay = TimeOfDay.ANYTIME,
            cueTrigger = "Keep healthy snacks ready"
        ),
        HabitTemplate(
            id = "sleep_early",
            pack = "Detox",
            title = "Screens Off by 11 PM",
            description = "Protect deep restorative sleep every night.",
            colorHex = 0xFF5E35B1L,
            iconKey = "sleep",
            trackingType = TrackingType.TICK,
            timeOfDay = TimeOfDay.EVENING,
            cueTrigger = "When bedtime reminder fires"
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTemplatesSheet(
    actionLabel: String = "Add",
    onSelectTemplate: (HabitTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    var selectedPack by remember { mutableStateOf("All") }
    val filtered = remember(selectedPack) {
        if (selectedPack == "All") HabitTemplateCatalog.all
        else HabitTemplateCatalog.all.filter { it.pack == selectedPack }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF0C0C0C) else colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Habit Templates",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Curated science-backed habits — pick any to customize or add",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HabitTemplateCatalog.packs) { pack ->
                    val sel = selectedPack == pack
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (sel) colors.accent else colors.surfaceElevated)
                            .clickable { selectedPack = pack }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = pack,
                            fontSize = 13.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) colors.onAccent else colors.textPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { tpl ->
                    val hc = Color(tpl.colorHex)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTemplate(tpl) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(hc.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = HabitIcons.resolve(tpl.iconKey),
                                    contentDescription = null,
                                    tint = hc,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tpl.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tpl.badgeSummary(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = hc
                                )
                                if (tpl.cueTrigger.isNotBlank()) {
                                    Text(
                                        text = "Cue: ${tpl.cueTrigger}",
                                        fontSize = 11.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = hc,
                                modifier = Modifier.clickable { onSelectTemplate(tpl) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = actionLabel,
                                        tint = contrastContentColor(hc),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = actionLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = contrastContentColor(hc)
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
