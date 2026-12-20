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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.daymark.app.data.remote.ChallengeMetaDto
import com.daymark.app.data.remote.UpdateChallengeRequest
import com.daymark.app.ui.theme.DayMarkPalette
import com.daymark.app.ui.theme.HabitIcons
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.daymark.app.ui.theme.contrastContentColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditChallengeSheet(
    challenge: ChallengeMetaDto,
    isLoading: Boolean,
    onSave: (UpdateChallengeRequest) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(challenge.id) { mutableStateOf(challenge.title) }
    var description by remember(challenge.id) { mutableStateOf(challenge.description) }
    var colorHex by remember(challenge.id) { mutableLongStateOf(challenge.colorHex) }
    var iconKey by remember(challenge.id) { mutableStateOf(challenge.iconKey) }
    var openMinute by remember(challenge.id) { mutableStateOf(challenge.checkinOpenMinute) }
    var closeMinute by remember(challenge.id) { mutableStateOf(challenge.checkinCloseMinute) }
    var endEpochDay by remember(challenge.id) {
        mutableStateOf(challenge.endEpochDay?.coerceAtLeast(challenge.serverTodayEpochDay))
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedContainerColor = colors.surfaceElevated,
        unfocusedContainerColor = colors.surfaceElevated
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Edit Challenge",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
            Text(
                text = "Tracking mode and targets stay locked so existing check-ins and points stay accurate.",
                fontSize = 12.sp,
                color = colors.textSecondary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(160); validationError = null },
                label = { Text("Challenge Title") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(500) },
                label = { Text("Description (optional)") },
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            ChallengeWindowSection(
                openMinute = openMinute,
                closeMinute = closeMinute,
                onWindowChange = { o, c ->
                    openMinute = o
                    closeMinute = c
                    validationError = null
                }
            )

            if (challenge.durationType == "FIXED" && endEpochDay != null) {
                val curEnd = endEpochDay!!
                val minEnd = challenge.serverTodayEpochDay
                val remainingDays = (curEnd - minEnd + 1).coerceAtLeast(1)
                val formattedDate = remember(curEnd) {
                    LocalDate.ofEpochDay(curEnd).format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("End Date", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { if (curEnd > minEnd) endEpochDay = curEnd - 1 },
                            enabled = curEnd > minEnd
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Shorten by 1 day", tint = if (curEnd > minEnd) colors.textPrimary else colors.textMuted)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formattedDate, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = colors.textPrimary)
                            Text("$remainingDays day${if (remainingDays == 1L) "" else "s"} left (incl. today)", fontSize = 11.sp, color = colors.textSecondary)
                        }
                        IconButton(
                            onClick = { endEpochDay = curEnd + 1 }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Extend by 1 day", tint = colors.accent)
                        }
                    }
                }
            }

            // Color & Icon pickers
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
                            .background(if (sel) Color(colorHex).copy(alpha = 0.24f) else colors.surfaceElevated)
                            .border(1.dp, if (sel) Color(colorHex) else colors.border, RoundedCornerShape(12.dp))
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(HabitIcons.resolve(key), null, tint = if (sel) Color(colorHex) else colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (!validationError.isNullOrBlank()) {
                Text(validationError!!, color = colors.danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        validationError = "Please enter a challenge title."
                        return@Button
                    }
                    if (openMinute != null && closeMinute != null && closeMinute!! <= openMinute!!) {
                        validationError = "Closing time must be after opening time."
                        return@Button
                    }
                    onSave(
                        UpdateChallengeRequest(
                            title = cleanTitle,
                            description = description.trim(),
                            iconKey = iconKey,
                            colorHex = colorHex,
                            checkinOpenMinute = openMinute,
                            checkinCloseMinute = closeMinute,
                            endEpochDay = if (challenge.durationType == "FIXED") endEpochDay else null
                        )
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
            ) {
                Text(
                    text = if (isLoading) "Saving..." else "Save Changes",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
