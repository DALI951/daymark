package com.daymark.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.model.HabitEntity
import com.daymark.app.domain.HabitStreakEngine
import com.daymark.app.ui.theme.habitTintedDarkBg
import java.time.LocalDate

/**
 * Exact Full-Screen Tinted Note Editor matching the uploaded Note screenshot:
 * Full habit-tinted dark background, top bar with Back arrow & red Trash icon,
 * date subtitle ("December 1, 2026"), borderless Title input, and borderless Note body.
 */
@Composable
fun NoteEditorScreen(
    habit: HabitEntity,
    date: LocalDate,
    initialRawNote: String,
    onSaveAndBack: (String) -> Unit,
    onDeleteAndBack: () -> Unit
) {
    val (initTitle, initBody) = remember(initialRawNote) {
        HabitStreakEngine.splitNoteTitleAndBody(initialRawNote)
    }
    var title by remember(initTitle) { mutableStateOf(initTitle) }
    var body by remember(initBody) { mutableStateOf(initBody) }

    val habitColor = Color(habit.colorHex)
    val bgColor = habitTintedDarkBg(habitColor, alpha = 0.18f)

    fun saveAndExit() {
        val encoded = HabitStreakEngine.encodeNoteTitleAndBody(title, body)
        onSaveAndBack(encoded)
    }

    BackHandler { saveAndExit() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { saveAndExit() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Save and Back",
                    tint = Color.White
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onDeleteAndBack) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete Note",
                    tint = Color(0xFFE5534B)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Text(
                text = HabitStreakEngine.formatFullDate(date),
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.38f)
            )
            Spacer(Modifier.height(10.dp))

            BasicTextField(
                value = title,
                onValueChange = { title = it },
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(habitColor),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (title.isEmpty()) {
                        Text("Title", fontSize = 24.sp, color = Color.White.copy(alpha = 0.45f))
                    }
                    inner()
                }
            )

            Spacer(Modifier.height(16.dp))

            BasicTextField(
                value = body,
                onValueChange = { body = it },
                textStyle = TextStyle(
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                ),
                cursorBrush = SolidColor(habitColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                decorationBox = { inner ->
                    if (body.isEmpty()) {
                        Text("Note", fontSize = 16.sp, color = Color.White.copy(alpha = 0.45f))
                    }
                    inner()
                }
            )
        }
    }
}
