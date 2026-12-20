package com.daymark.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.daymark.app.data.model.ChallengeDurationType
import com.daymark.app.data.model.FrequencyType
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.data.model.HabitType
import com.daymark.app.data.model.TrackingType
import com.daymark.app.data.remote.CreateChallengeRequest
import com.daymark.app.data.remote.FriendItemDto
import com.daymark.app.ui.theme.DayMarkPalette
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.time.ZoneId

@Composable
fun CreateChallengeScreen(
    friends: List<FriendItemDto>,
    isLoading: Boolean,
    onCreate: (CreateChallengeRequest) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var colorHex by remember { mutableLongStateOf(0xFFFFD600L) }
    var iconKey by remember { mutableStateOf("trophy") }
    var habitType by remember { mutableStateOf(HabitType.BUILD) }
    var trackingType by remember { mutableStateOf(TrackingType.TICK) }
    var targetCountStr by remember { mutableStateOf("8") }
    var countUnit by remember { mutableStateOf("") }
    var timerMinsStr by remember { mutableStateOf("15") }
    val checklistItems = remember { mutableStateListOf("Step 1", "Step 2") }
    var newChecklistItem by remember { mutableStateOf("") }

    var durationType by remember { mutableStateOf(ChallengeDurationType.ONGOING) }
    var durationDaysStr by remember { mutableStateOf("7") }
    var checkinOpenMinute by remember { mutableStateOf<Int?>(null) }
    var checkinCloseMinute by remember { mutableStateOf<Int?>(null) }
    var frequencyType by remember { mutableStateOf(FrequencyType.EVERYDAY) }
    var selectedWeekDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5)) }
    val selectedFriendIds = remember { mutableStateListOf<Long>() }
    var validationError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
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
            Text(
                text = "New Challenge",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Rules callout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accent.copy(alpha = 0.12f))
                    .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "Speed Points: 1st = 10 pts · 2nd = 7 pts · 3rd = 5 pts · 4th+ = 2 pts.\nStreak Freezes are disabled in Challenge Habits.",
                    fontSize = 12.sp,
                    color = colors.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Challenge Title") },
                placeholder = { Text("e.g., Morning Workout, Read 20 Pages") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Habit Type: BUILD / QUIT
            Text("Habit Type", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HabitType.entries.forEach { t ->
                    val sel = habitType == t
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent.copy(alpha = 0.18f) else colors.surface)
                            .border(1.5.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { habitType = t }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = t.label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (sel) colors.accent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Tracking Type: 2x2 grid so Tick / Count / Timer / Checklist never cramp on narrow phones
            Text("Tracking Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TrackingType.entries.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { tt ->
                            val sel = trackingType == tt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) colors.accent else colors.surface)
                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                                    .clickable { trackingType = tt }
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tt.label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (sel) colors.onAccent else colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Tracking-type-specific config
            when (trackingType) {
                TrackingType.COUNT -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = targetCountStr,
                            onValueChange = { targetCountStr = it.filter(Char::isDigit).take(4) },
                            label = { Text("Target Count") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = countUnit,
                            onValueChange = { countUnit = it.take(24) },
                            label = { Text("Unit (e.g. pages)") },
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                TrackingType.TIMER -> {
                    OutlinedTextField(
                        value = timerMinsStr,
                        onValueChange = { timerMinsStr = it.filter(Char::isDigit).take(3) },
                        label = { Text("Daily Target Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TrackingType.CHECKLIST -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        checklistItems.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}. $item", color = colors.textPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { if (checklistItems.size > 1) checklistItems.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Close, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newChecklistItem,
                                onValueChange = { newChecklistItem = it },
                                placeholder = { Text("Add checklist item") },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                val clean = newChecklistItem.trim()
                                if (clean.isNotEmpty()) {
                                    checklistItems.add(clean)
                                    newChecklistItem = ""
                                }
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add item", tint = colors.accent)
                            }
                        }
                    }
                }
                TrackingType.TICK -> Unit
            }

            // Schedule / Frequency
            Text("Schedule", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    FrequencyType.EVERYDAY to "Everyday",
                    FrequencyType.SPECIFIC_DAYS_OF_WEEK to "Specific Days"
                ).forEach { (ft, lbl) ->
                    val sel = frequencyType == ft
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surface)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { frequencyType = ft }
                            .padding(11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (sel) colors.onAccent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (frequencyType == FrequencyType.SPECIFIC_DAYS_OF_WEEK) {
                val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    dayLabels.forEach { (iso, lbl) ->
                        val sel = iso in selectedWeekDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) colors.accent.copy(alpha = 0.22f) else colors.surface)
                                .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedWeekDays = if (sel && selectedWeekDays.size > 1) selectedWeekDays - iso else selectedWeekDays + iso
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (sel) colors.accent else colors.textSecondary)
                        }
                    }
                }
            }

            // Duration: Ongoing vs Fixed
            Text("Duration", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ChallengeDurationType.entries.forEach { d ->
                    val sel = durationType == d
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.accent else colors.surface)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { durationType = d }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = d.label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (sel) colors.onAccent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (durationType == ChallengeDurationType.FIXED) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(7, 14, 30).forEach { preset ->
                            val sel = durationDaysStr == preset.toString()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) colors.accent.copy(alpha = 0.2f) else colors.surface)
                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(10.dp))
                                    .clickable { durationDaysStr = preset.toString() }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$preset Days",
                                    color = if (sel) colors.accent else colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = durationDaysStr,
                        onValueChange = { durationDaysStr = it.filter(Char::isDigit).take(3) },
                        label = { Text("Custom Duration (Days)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Check-in Time Window
            ChallengeWindowSection(
                openMinute = checkinOpenMinute,
                closeMinute = checkinCloseMinute,
                onWindowChange = { o, c ->
                    checkinOpenMinute = o
                    checkinCloseMinute = c
                    validationError = null
                }
            )

            // Color & Icon quick pickers
            Text("Color & Icon", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DayMarkPalette.TopRowSwatches.take(12).forEach { hex ->
                    val c = Color(hex)
                    val sel = colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (sel) 2.5.dp else 0.dp, Color.White, CircleShape)
                            .clickable { colorHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (sel) Icon(Icons.Rounded.Check, null, tint = contrastContentColor(c), modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickIcons = listOf("trophy", "dumbbell", "run", "book", "water", "sun", "code", "meditate", "alarm", "star")
                quickIcons.forEach { key ->
                    val sel = iconKey == key
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) Color(colorHex).copy(alpha = 0.24f) else colors.surface)
                            .border(1.dp, if (sel) Color(colorHex) else colors.border, RoundedCornerShape(12.dp))
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(HabitIcons.resolve(key), null, tint = if (sel) Color(colorHex) else colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Invite Friends
            Text("Invite Friends (${selectedFriendIds.size} selected)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
            if (friends.isEmpty()) {
                Text("Add friends in the Friends tab first to invite them!", fontSize = 13.sp, color = colors.textSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    friends.forEach { f ->
                        val checked = f.userId in selectedFriendIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface)
                                .clickable {
                                    if (checked) selectedFriendIds.remove(f.userId) else selectedFriendIds.add(f.userId)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedFriendIds.add(f.userId) else selectedFriendIds.remove(f.userId)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = colors.accent, checkmarkColor = colors.onAccent)
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(f.displayName, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                Text("@${f.username.orEmpty()}", fontSize = 12.sp, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            if (!validationError.isNullOrBlank()) {
                Text(validationError!!, color = colors.danger, fontSize = 13.sp)
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        validationError = "Please enter a challenge title."
                        return@Button
                    }
                    if (checkinOpenMinute != null && checkinCloseMinute != null && checkinCloseMinute!! <= checkinOpenMinute!!) {
                        validationError = "Closing time must be after opening time."
                        return@Button
                    }
                    val req = CreateChallengeRequest(
                        title = cleanTitle,
                        description = description.trim(),
                        iconKey = iconKey,
                        colorHex = colorHex,
                        habitType = habitType.name,
                        trackingType = trackingType.name,
                        targetCount = targetCountStr.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                        countUnit = countUnit.trim(),
                        timerTargetMinutes = timerMinsStr.toIntOrNull()?.coerceAtLeast(1) ?: 15,
                        checklistItemsJson = if (trackingType == TrackingType.CHECKLIST) HabitEntity.encodeChecklist(checklistItems) else "[]",
                        frequencyType = frequencyType.name,
                        frequencyDaysCsv = if (frequencyType == FrequencyType.SPECIFIC_DAYS_OF_WEEK) selectedWeekDays.sorted().joinToString(",") else "",
                        durationType = durationType.name,
                        durationDays = if (durationType == ChallengeDurationType.FIXED) durationDaysStr.toIntOrNull()?.coerceIn(1, 365) ?: 7 else null,
                        timezone = ZoneId.systemDefault().id,
                        checkinOpenMinute = checkinOpenMinute,
                        checkinCloseMinute = checkinCloseMinute,
                        inviteFriendIds = selectedFriendIds.toList()
                    )
                    onCreate(req)
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Text(
                    text = if (isLoading) "Creating..." else "Launch Challenge",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}
