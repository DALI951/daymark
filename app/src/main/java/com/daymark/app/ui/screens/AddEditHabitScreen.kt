package com.daymark.app.ui.screens

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.platform.LocalContext
import com.daymark.app.reminders.HabitReminderScheduler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.CategoryEntity
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitType
import com.daymark.app.data.model.PeriodUnit
import com.daymark.app.data.model.TimeOfDay
import com.daymark.app.data.model.TrackingType
import com.daymark.app.ui.components.DayMarkSwitch
import com.daymark.app.ui.theme.DayMarkPalette
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditHabitScreen(
    existingHabit: HabitEntity?,
    categories: List<CategoryEntity>,
    defaultAccentHex: Long,
    onRequestNotificationPermission: (openSettingsIfBlocked: Boolean, onGranted: (() -> Unit)?) -> Unit,
    onBack: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current

    var title by remember(existingHabit) { mutableStateOf(existingHabit?.title.orEmpty()) }
    var description by remember(existingHabit) { mutableStateOf(existingHabit?.description.orEmpty()) }
    var colorHex by remember(existingHabit) { mutableLongStateOf(existingHabit?.colorHex ?: defaultAccentHex) }
    var iconKey by remember(existingHabit) { mutableStateOf(existingHabit?.iconKey ?: "sun") }
    var habitType by remember(existingHabit) { mutableStateOf(existingHabit?.habitTypeEnum() ?: HabitType.BUILD) }
    var frequencyType by remember(existingHabit) { mutableStateOf(existingHabit?.frequencyTypeEnum() ?: FrequencyType.EVERYDAY) }
    var selectedWeekDays by remember(existingHabit) {
        mutableStateOf(
            if (existingHabit?.frequencyTypeEnum() == FrequencyType.SPECIFIC_DAYS_OF_WEEK)
                existingHabit.selectedDays().ifEmpty { setOf(1, 2, 3, 4, 5) }
            else setOf(1, 2, 3, 4, 5)
        )
    }
    var selectedMonthDays by remember(existingHabit) {
        mutableStateOf(
            if (existingHabit?.frequencyTypeEnum() == FrequencyType.SPECIFIC_DAYS_OF_MONTH)
                existingHabit.selectedDays().ifEmpty { setOf(1, 15) }
            else setOf(1, 15)
        )
    }
    var targetDaysPerPeriod by remember(existingHabit) { mutableIntStateOf(existingHabit?.targetDaysPerPeriod ?: 3) }
    var periodUnit by remember(existingHabit) { mutableStateOf(existingHabit?.periodUnitEnum() ?: PeriodUnit.WEEK) }
    var trackingType by remember(existingHabit) { mutableStateOf(existingHabit?.trackingTypeEnum() ?: TrackingType.TICK) }
    var targetCount by remember(existingHabit) { mutableStateOf((existingHabit?.targetCount ?: 5).toString()) }
    var countUnit by remember(existingHabit) { mutableStateOf(existingHabit?.countUnit.orEmpty()) }
    var timerTargetMinutes by remember(existingHabit) { mutableIntStateOf(existingHabit?.timerTargetMinutes ?: 15) }
    var timeOfDay by remember(existingHabit) { mutableStateOf(existingHabit?.timeOfDayEnum() ?: TimeOfDay.ANYTIME) }
    var cueTrigger by remember(existingHabit) { mutableStateOf(existingHabit?.cueTrigger.orEmpty()) }
    var identityStatement by remember(existingHabit) { mutableStateOf(existingHabit?.identityStatement.orEmpty()) }
    var microVersion by remember(existingHabit) { mutableStateOf(existingHabit?.microVersion.orEmpty()) }
    val checklistItems = remember(existingHabit) {
        mutableStateListOf<String>().apply {
            val existing = existingHabit?.checklistItems().orEmpty()
            if (existing.isNotEmpty()) addAll(existing) else addAll(listOf("Step 1", "Step 2"))
        }
    }
    var newChecklistDraft by remember { mutableStateOf("") }
    var reminderEnabled by remember(existingHabit) { mutableStateOf(existingHabit?.reminderEnabled ?: false) }
    var reminderHour by remember(existingHabit) { mutableIntStateOf(existingHabit?.reminderHour ?: 9) }
    var reminderMinute by remember(existingHabit) { mutableIntStateOf(existingHabit?.reminderMinute ?: 0) }
    var selectedCategoryId by remember(existingHabit) { mutableStateOf(existingHabit?.categoryId) }
    var showStreaksOnTimeline by remember(existingHabit) { mutableStateOf(existingHabit?.showStreaksOnTimeline ?: true) }
    var titleError by remember { mutableStateOf(false) }

    var showInlineColorPicker by remember { mutableStateOf(false) }
    var showIconSheet by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }

    val selectedColor = Color(colorHex)

    fun applyTemplate(tpl: HabitTemplate) {
        title = tpl.title
        description = tpl.description
        colorHex = tpl.colorHex
        iconKey = tpl.iconKey
        habitType = tpl.habitType
        frequencyType = tpl.frequencyType
        if (tpl.frequencyType == FrequencyType.SPECIFIC_DAYS_OF_WEEK && tpl.frequencyDaysCsv.isNotBlank()) {
            selectedWeekDays = tpl.frequencyDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        }
        targetDaysPerPeriod = tpl.targetDaysPerPeriod
        periodUnit = tpl.periodUnit
        trackingType = tpl.trackingType
        targetCount = tpl.targetCount.toString()
        countUnit = tpl.countUnit
        timerTargetMinutes = tpl.timerTargetMinutes
        timeOfDay = tpl.timeOfDay
        cueTrigger = tpl.cueTrigger
        if (tpl.checklistItems.isNotEmpty()) {
            checklistItems.clear()
            checklistItems.addAll(tpl.checklistItems)
        }
        titleError = false
    }

    BackHandler {
        when {
            showTemplatesSheet -> showTemplatesSheet = false
            showIconSheet -> showIconSheet = false
            showCategorySheet -> showCategorySheet = false
            else -> onBack()
        }
    }

    fun submitSave() {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            titleError = true
            return
        }
        val freqCsv = when (frequencyType) {
            FrequencyType.SPECIFIC_DAYS_OF_WEEK -> selectedWeekDays.sorted().joinToString(",")
            FrequencyType.SPECIFIC_DAYS_OF_MONTH -> selectedMonthDays.sorted().joinToString(",")
            else -> ""
        }
        val quitStart = when {
            habitType != HabitType.QUIT -> 0L
            (existingHabit?.quitStartEpochMillis ?: 0L) > 0L -> existingHabit!!.quitStartEpochMillis
            else -> System.currentTimeMillis()
        }
        val entity = (existingHabit ?: HabitEntity(title = cleanTitle)).copy(
            title = cleanTitle,
            description = description.trim(),
            colorHex = colorHex,
            iconKey = iconKey,
            type = habitType.name,
            frequencyType = frequencyType.name,
            frequencyDaysCsv = freqCsv,
            targetDaysPerPeriod = targetDaysPerPeriod.coerceAtLeast(1),
            periodUnit = periodUnit.name,
            trackingType = trackingType.name,
            targetCount = targetCount.toIntOrNull()?.coerceAtLeast(1) ?: 1,
            countUnit = countUnit.trim(),
            checklistItemsJson = HabitEntity.encodeChecklist(checklistItems),
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            categoryId = selectedCategoryId,
            showStreaksOnTimeline = showStreaksOnTimeline,
            timeOfDay = timeOfDay.name,
            cueTrigger = cueTrigger.trim(),
            identityStatement = identityStatement.trim(),
            microVersion = microVersion.trim(),
            timerTargetMinutes = timerTargetMinutes.coerceIn(1, 180),
            quitStartEpochMillis = quitStart
        )
        onSave(entity)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
    ) {
        // Top App Bar matching reference: Back arrow | Add Habit | Save ✓
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Text(
                text = if (existingHabit == null) "Add Habit" else "Edit Habit",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (existingHabit == null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .clickable { showTemplatesSheet = true }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Templates", tint = selectedColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Templates", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.width(4.dp))
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { submitSave() }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.Check, contentDescription = "Save", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Title field
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError && it.isNotBlank()) titleError = false
                },
                placeholder = { Text("Enter Habit Title", color = colors.textSecondary) },
                isError = titleError,
                supportingText = if (titleError) ({ Text("Please enter a habit title") }) else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = selectedColor,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Description field
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = { Text("Enter Description (optional)", color = colors.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = selectedColor,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Color & Icon row matching reference (tapping Color expands inline 2-row swatch palette!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showInlineColorPicker = !showInlineColorPicker }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(selectedColor)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Color", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showIconSheet = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = HabitIcons.resolve(iconKey),
                            contentDescription = "Icon",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Icon", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                }
            }

            // Inline 2-row horizontally scrollable 74-color palette matching uploaded Add Habit screenshots
            AnimatedVisibility(visible = showInlineColorPicker) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(DayMarkPalette.TopRowSwatches, DayMarkPalette.BottomRowSwatches).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { hex ->
                                    val c = Color(hex)
                                    val picked = hex == colorHex
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(if (picked) 2.5.dp else 0.dp, Color.White, CircleShape)
                                            .clickable { colorHex = hex }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Type card (Build A Habit | Quit A Habit)
            FormSectionCard(title = "Type") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HabitType.entries.forEach { option ->
                        val active = habitType == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) selectedColor.copy(alpha = 0.28f) else colors.surfaceElevated)
                                .clickable { habitType = option }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                color = if (active) colors.textPrimary else colors.textSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = habitType.helperText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Frequency card
            FormSectionCard(title = "Frequency") {
                FrequencyType.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { frequencyType = option }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = frequencyType == option,
                            onClick = { frequencyType = option },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = selectedColor,
                                unselectedColor = colors.textSecondary
                            )
                        )
                        Text(option.label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    }
                }

                when (frequencyType) {
                    FrequencyType.SPECIFIC_DAYS_OF_WEEK -> {
                        Spacer(Modifier.height(8.dp))
                        val dayNames = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            dayNames.forEach { (iso, label) ->
                                val picked = iso in selectedWeekDays
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (picked) selectedColor else colors.surfaceElevated)
                                        .clickable {
                                            val next = selectedWeekDays.toMutableSet()
                                            if (picked && next.size > 1) next.remove(iso) else next.add(iso)
                                            selectedWeekDays = next
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (picked) contrastContentColor(selectedColor) else colors.textSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    FrequencyType.SPECIFIC_DAYS_OF_MONTH -> {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (1..31).forEach { day ->
                                val picked = day in selectedMonthDays
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (picked) selectedColor else colors.surfaceElevated)
                                        .clickable {
                                            val next = selectedMonthDays.toMutableSet()
                                            if (picked && next.size > 1) next.remove(day) else next.add(day)
                                            selectedMonthDays = next
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.toString(),
                                        fontSize = 12.sp,
                                        color = if (picked) contrastContentColor(selectedColor) else colors.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    FrequencyType.SOME_DAYS_PER_PERIOD -> {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (targetDaysPerPeriod > 1) targetDaysPerPeriod-- },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceElevated)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = colors.textPrimary)
                                }
                                Text(
                                    text = "$targetDaysPerPeriod days",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val max = if (periodUnit == PeriodUnit.WEEK) 7 else 31
                                        if (targetDaysPerPeriod < max) targetDaysPerPeriod++
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceElevated)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = colors.textPrimary)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PeriodUnit.entries.forEach { u ->
                                    val sel = periodUnit == u
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) selectedColor else colors.surfaceElevated)
                                            .clickable {
                                                periodUnit = u
                                                if (u == PeriodUnit.WEEK && targetDaysPerPeriod > 7) targetDaysPerPeriod = 7
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "Per ${u.label}",
                                            color = if (sel) contrastContentColor(selectedColor) else colors.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    FrequencyType.EVERYDAY -> Unit
                }
            }

            // Tracking card (Tick | Count | Checklist)
            FormSectionCard(title = "Tracking") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TrackingType.entries.forEach { option ->
                        val active = trackingType == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) selectedColor.copy(alpha = 0.28f) else colors.surfaceElevated)
                                .clickable { trackingType = option }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                color = if (active) colors.textPrimary else colors.textSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = trackingType.helperText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                if (trackingType == TrackingType.COUNT) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = targetCount,
                            onValueChange = { targetCount = it.filter(Char::isDigit).take(4) },
                            label = { Text("Daily Target") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = countUnit,
                            onValueChange = { countUnit = it },
                            label = { Text("Unit (e.g. pages)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                } else if (trackingType == TrackingType.TIMER) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Focus Goal", color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (timerTargetMinutes > 1) timerTargetMinutes = (timerTargetMinutes - 5).coerceAtLeast(1) },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = colors.textPrimary)
                            }
                            Text(
                                text = "$timerTargetMinutes min",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                            IconButton(
                                onClick = { timerTargetMinutes = (timerTargetMinutes + 5).coerceAtMost(180) },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = colors.textPrimary)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15, 25, 45).forEach { preset ->
                            val picked = timerTargetMinutes == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) selectedColor else colors.surfaceElevated)
                                    .clickable { timerTargetMinutes = preset }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${preset}m",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (picked) contrastContentColor(selectedColor) else colors.textSecondary
                                )
                            }
                        }
                    }
                } else if (trackingType == TrackingType.CHECKLIST) {
                    Spacer(Modifier.height(12.dp))
                    checklistItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove item",
                                tint = colors.textSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { checklistItems.removeAt(idx) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newChecklistDraft,
                            onValueChange = { newChecklistDraft = it },
                            placeholder = { Text("Add checklist item") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(selectedColor)
                                .clickable {
                                    val clean = newChecklistDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        checklistItems.add(clean)
                                        newChecklistDraft = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add", tint = contrastContentColor(selectedColor))
                        }
                    }
                }
            }

            // Routine (Time of Day) & Atomic Habits Cue Stacking Card
            FormSectionCard(title = "Routine & Cue (Optional)") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    TimeOfDay.entries.forEach { slot ->
                        val active = timeOfDay == slot
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) selectedColor.copy(alpha = 0.28f) else colors.surfaceElevated)
                                .clickable { timeOfDay = slot }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = slot.label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) colors.textPrimary else colors.textSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = cueTrigger,
                    onValueChange = { cueTrigger = it },
                    placeholder = { Text("Habit Cue (e.g. After morning coffee)", color = colors.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceElevated,
                        unfocusedContainerColor = colors.surfaceElevated,
                        focusedBorderColor = selectedColor,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = identityStatement,
                    onValueChange = { if (it.length <= 120) identityStatement = it },
                    placeholder = { Text("Identity (e.g. I am becoming someone who reads daily)", color = colors.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceElevated,
                        unfocusedContainerColor = colors.surfaceElevated,
                        focusedBorderColor = selectedColor,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = microVersion,
                    onValueChange = { if (it.length <= 90) microVersion = it },
                    placeholder = { Text("2-Min Micro-Win fallback (e.g. Read 2 pages on tough days)", color = colors.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceElevated,
                        unfocusedContainerColor = colors.surfaceElevated,
                        focusedBorderColor = selectedColor,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Set Reminder toggle card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Set Reminder", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        DayMarkSwitch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                reminderEnabled = enabled
                                if (enabled) {
                                    onRequestNotificationPermission(false, null)
                                }
                            },
                            activeColor = selectedColor,
                            outlineWhenOff = true
                        )
                    }
                    if (reminderEnabled) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Target Time", color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Tap time to pick exact minute",
                                    fontSize = 11.sp,
                                    color = colors.textMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TimeStepperChip(
                                    value = "%02d".format(reminderHour),
                                    onMinus = { reminderHour = (reminderHour + 23) % 24 },
                                    onPlus = { reminderHour = (reminderHour + 1) % 24 },
                                    onValueClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                reminderHour = h
                                                reminderMinute = m
                                            },
                                            reminderHour,
                                            reminderMinute,
                                            true
                                        ).show()
                                    }
                                )
                                Text(":", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                TimeStepperChip(
                                    value = "%02d".format(reminderMinute),
                                    onMinus = { reminderMinute = (reminderMinute + 59) % 60 },
                                    onPlus = { reminderMinute = (reminderMinute + 1) % 60 },
                                    onValueClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                reminderHour = h
                                                reminderMinute = m
                                            },
                                            reminderHour,
                                            reminderMinute,
                                            true
                                        ).show()
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceElevated)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Smart Escalating Reminders (Active)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = selectedColor
                            )
                            Text(
                                text = "Alerts at -60m, -45m, -30m, -15m, -5m before %02d:%02d, right on time, then every 15m after until you check it off.".format(
                                    reminderHour,
                                    reminderMinute
                                ),
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(selectedColor.copy(alpha = 0.18f))
                                        .clickable {
                                            onRequestNotificationPermission(true) {
                                                val ok = HabitReminderScheduler.sendTestNotification(context)
                                                Toast.makeText(
                                                    context,
                                                    if (ok) "Test notification sent!" else "Enable notifications in Android Settings",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Send Test Alert",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = selectedColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Select Category card
            val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCategorySheet = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Select Category", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        text = selectedCategory?.name ?: "None",
                        style = MaterialTheme.typography.bodyMedium,
                        color = selectedCategory?.let { Color(it.colorHex) } ?: colors.textSecondary
                    )
                }
            }

            // Show Streaks on Timeline card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Show Streaks on Timeline", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    DayMarkSwitch(
                        checked = showStreaksOnTimeline,
                        onCheckedChange = { showStreaksOnTimeline = it },
                        activeColor = selectedColor
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showTemplatesSheet) {
        HabitTemplatesSheet(
            actionLabel = "Use",
            onSelectTemplate = { tpl ->
                applyTemplate(tpl)
                showTemplatesSheet = false
            },
            onDismiss = { showTemplatesSheet = false }
        )
    }

    // Full-height searchable 6-column categorized Icon Picker matching uploaded Icons screenshot
    if (showIconSheet) {
        var iconQuery by remember { mutableStateOf("") }
        var selectedIconCategory by remember { mutableStateOf<String?>(null) }

        val filteredIcons = remember(iconQuery, selectedIconCategory) {
            HabitIcons.all.filter { opt ->
                val matchesCat = selectedIconCategory == null || opt.category == selectedIconCategory
                val q = iconQuery.trim().lowercase()
                val matchesQuery = q.isEmpty() || opt.label.lowercase().contains(q) || opt.category.lowercase().contains(q)
                matchesCat && matchesQuery
            }
        }
        val groupedIcons = remember(filteredIcons) {
            filteredIcons.groupBy { it.category }
        }

        ModalBottomSheet(
            onDismissRequest = { showIconSheet = false },
            containerColor = if (colors.isDark) Color.Black else colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Icons",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = iconQuery,
                    onValueChange = { iconQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = colors.textSecondary) },
                    placeholder = { Text("Search icons...", color = colors.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        focusedBorderColor = selectedColor,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    item {
                        val sel = selectedIconCategory == null
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (sel) selectedColor else colors.surface)
                                .clickable { selectedIconCategory = null }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "All",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) contrastContentColor(selectedColor) else colors.textSecondary
                            )
                        }
                    }
                    items(HabitIcons.categories) { cat ->
                        val sel = selectedIconCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (sel) selectedColor else colors.surface)
                                .clickable { selectedIconCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                cat,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) contrastContentColor(selectedColor) else colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    groupedIcons.forEach { (catName, iconsInCat) ->
                        item(key = "cat_$catName") {
                            Text(
                                text = catName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        val rows = iconsInCat.chunked(6)
                        items(rows.size, key = { "${catName}_r$it" }) { rIdx ->
                            val chunk = rows[rIdx]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                chunk.forEach { opt ->
                                    val picked = opt.key == iconKey
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (picked) selectedColor else colors.surface)
                                            .clickable {
                                                iconKey = opt.key
                                                showIconSheet = false
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = opt.icon,
                                            contentDescription = opt.label,
                                            tint = if (picked) contrastContentColor(selectedColor) else Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                repeat(6 - chunk.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCategorySheet = false },
            containerColor = colors.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Select Category", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selectedCategoryId == null) selectedColor.copy(alpha = 0.2f) else colors.surfaceElevated)
                        .clickable {
                            selectedCategoryId = null
                            showCategorySheet = false
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("No Category", color = colors.textPrimary, modifier = Modifier.weight(1f))
                    if (selectedCategoryId == null) Icon(Icons.Rounded.Check, contentDescription = null, tint = selectedColor)
                }
                Spacer(Modifier.height(8.dp))
                categories.forEach { cat ->
                    val picked = selectedCategoryId == cat.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (picked) Color(cat.colorHex).copy(alpha = 0.22f) else colors.surfaceElevated)
                            .clickable {
                                selectedCategoryId = cat.id
                                showCategorySheet = false
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(cat.colorHex))
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(cat.name, color = colors.textPrimary, modifier = Modifier.weight(1f))
                        if (picked) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(cat.colorHex))
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalDayMarkColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun TimeStepperChip(
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onValueClick: (() -> Unit)? = null
) {
    val colors = LocalDayMarkColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceElevated)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.Remove,
            contentDescription = "Decrease",
            tint = colors.textSecondary,
            modifier = Modifier
                .size(22.dp)
                .clickable(onClick = onMinus)
                .padding(2.dp)
        )
        Text(
            text = value,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .then(if (onValueClick != null) Modifier.clickable(onClick = onValueClick) else Modifier)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
        Icon(
            Icons.Rounded.Add,
            contentDescription = "Increase",
            tint = colors.textSecondary,
            modifier = Modifier
                .size(22.dp)
                .clickable(onClick = onPlus)
                .padding(2.dp)
        )
    }
}
