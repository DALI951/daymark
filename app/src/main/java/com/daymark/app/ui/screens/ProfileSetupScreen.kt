package com.daymark.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.NotificationStyle
import com.daymark.app.ui.theme.LocalDayMarkColors

@Composable
fun ProfileSetupScreen(
    initialDisplayName: String,
    isLoading: Boolean,
    errorMessage: String?,
    onComplete: (displayName: String, username: String, style: NotificationStyle) -> Unit
) {
    val colors = LocalDayMarkColors.current
    var displayName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var username by remember { mutableStateOf("") }
    var selectedGender by remember { mutableStateOf<NotificationStyle?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        cursorColor = colors.accent
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Set Up Your Profile",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.textPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Choose your display name, @username, and gender to get started.",
            fontSize = 14.sp,
            color = colors.textSecondary
        )

        Spacer(Modifier.height(22.dp))

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it; localError = null },
            label = { Text("Display Name") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { raw ->
                username = raw.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(24)
                localError = null
            },
            label = { Text("Unique Username") },
            prefix = { Text("@", color = colors.accent, fontWeight = FontWeight.Bold) },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(22.dp))

        Text(
            text = "I am a...",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GenderChoiceCard(
                selected = selectedGender == NotificationStyle.FEMALE,
                accentColor = Color(0xFFF472B6),
                emoji = "👩",
                label = "Woman",
                onClick = { selectedGender = NotificationStyle.FEMALE; localError = null },
                modifier = Modifier.weight(1f)
            )
            GenderChoiceCard(
                selected = selectedGender == NotificationStyle.MALE,
                accentColor = Color(0xFF60A5FA),
                emoji = "👨",
                label = "Man",
                onClick = { selectedGender = NotificationStyle.MALE; localError = null },
                modifier = Modifier.weight(1f)
            )
        }

        val shownError = localError ?: errorMessage
        if (!shownError.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(shownError, color = colors.danger, fontSize = 13.sp)
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                val dn = displayName.trim()
                val un = username.trim()
                val gender = selectedGender
                if (dn.isEmpty()) {
                    localError = "Enter your display name."
                    return@Button
                }
                if (un.length < 3) {
                    localError = "Username must be at least 3 characters."
                    return@Button
                }
                if (gender == null) {
                    localError = "Please select Woman or Man."
                    return@Button
                }
                onComplete(dn, un, gender)
            },
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = colors.onAccent
                )
            } else {
                Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GenderChoiceCard(
    selected: Boolean,
    accentColor: Color,
    emoji: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDayMarkColors.current
    Box(
        modifier = modifier
            .heightIn(min = 106.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) accentColor.copy(alpha = 0.16f) else colors.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accentColor else colors.border,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 30.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = if (selected) accentColor else colors.textPrimary
            )
        }
    }
}
