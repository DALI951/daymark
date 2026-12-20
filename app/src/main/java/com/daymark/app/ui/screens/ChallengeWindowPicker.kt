package com.daymark.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.remote.ChallengeWindowFormat
import com.daymark.app.ui.theme.LocalDayMarkColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengeWindowSection(
    openMinute: Int?,
    closeMinute: Int?,
    onWindowChange: (open: Int?, close: Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDayMarkColors.current
    val isCustom = openMinute != null
    var pickingTarget by remember { mutableStateOf<String?>(null) } // "OPEN" or "CLOSE"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Check-In Window", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.textPrimary)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(false to "All day", true to "Set hours").forEach { (custom, label) ->
                val sel = isCustom == custom
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) colors.accent else colors.surface)
                        .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                        .clickable {
                            if (!custom) {
                                onWindowChange(null, null)
                            } else if (openMinute == null) {
                                onWindowChange(360, null) // Default 06:00 onwards
                            }
                        }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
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

        if (openMinute != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Opens at
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .clickable { pickingTarget = "OPEN" }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AccessTime, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Opens at", fontSize = 11.sp, color = colors.textSecondary)
                        Text(
                            text = ChallengeWindowFormat.formatMinute(openMinute),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary
                        )
                    }
                }

                // Optional Closes at
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .clickable { pickingTarget = "CLOSE" }
                        .padding(start = 12.dp, end = if (closeMinute != null) 4.dp else 12.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.AccessTime,
                        null,
                        tint = if (closeMinute != null) colors.accent else colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Closes (opt.)", fontSize = 11.sp, color = colors.textSecondary, maxLines = 1)
                        Text(
                            text = closeMinute?.let { ChallengeWindowFormat.formatMinute(it) } ?: "Midnight",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (closeMinute != null) colors.textPrimary else colors.textMuted,
                            maxLines = 1
                        )
                    }
                    if (closeMinute != null) {
                        IconButton(
                            onClick = { onWindowChange(openMinute, null) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear closing time", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (closeMinute != null && closeMinute <= openMinute) {
                Text(
                    text = "Closing time must be later than opening time.",
                    fontSize = 12.sp,
                    color = colors.danger,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = "Blocks early-morning check-ins — members can check in ${ChallengeWindowFormat.label(openMinute, closeMinute)}.",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }
    }

    if (pickingTarget != null) {
        val initialMin = if (pickingTarget == "OPEN") {
            openMinute ?: 360
        } else {
            closeMinute ?: ((openMinute ?: 360) + 60).coerceAtMost(1439)
        }
        val tpState = rememberTimePickerState(
            initialHour = initialMin / 60,
            initialMinute = initialMin % 60,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { pickingTarget = null },
            containerColor = colors.surface,
            title = {
                Text(
                    text = if (pickingTarget == "OPEN") "Check-ins Open At" else "Check-ins Close At",
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(
                        state = tpState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = colors.surfaceElevated,
                            selectorColor = colors.accent,
                            containerColor = colors.surface,
                            timeSelectorSelectedContainerColor = colors.accent.copy(alpha = 0.22f),
                            timeSelectorUnselectedContainerColor = colors.surfaceElevated,
                            timeSelectorSelectedContentColor = colors.accent,
                            timeSelectorUnselectedContentColor = colors.textPrimary,
                            clockDialSelectedContentColor = colors.onAccent,
                            clockDialUnselectedContentColor = colors.textPrimary
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val mins = tpState.hour * 60 + tpState.minute
                        if (pickingTarget == "OPEN") {
                            onWindowChange(mins, closeMinute)
                        } else {
                            onWindowChange(openMinute ?: 360, mins)
                        }
                        pickingTarget = null
                    }
                ) {
                    Text("Set Time", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingTarget = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
