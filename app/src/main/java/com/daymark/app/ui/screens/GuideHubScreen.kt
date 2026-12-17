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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.ui.components.CrossfadeBlurIcon
import com.daymark.app.ui.components.MaskedReveal
import com.daymark.app.ui.components.expandSameElement
import com.daymark.app.ui.components.stagedReveal
import com.daymark.app.ui.theme.LocalDayMarkColors

private data class GuideTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val steps: List<String>
)

@Composable
fun GuideHubScreen(
    onReplayWalkthrough: () -> Unit,
    onOpenFeedback: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    var query by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val topics = remember(colors.accent) {
        listOf(
            GuideTopic(
                id = "schedules",
                title = "Smart Habit Schedules",
                subtitle = "Everyday, Weekly, Monthly, or X-days/period",
                icon = Icons.Rounded.CalendarMonth,
                tint = colors.accent,
                steps = listOf(
                    "Tap + at the bottom to create a habit and choose Frequency.",
                    "Everyday shows daily. Specific Days of Week / Month only appear on those chosen days.",
                    "X Days per Week/Month lets you pick any flexible days until you hit your target.",
                    "Use the Today / Due / All filter bar on the home screen to focus on what is due right now."
                )
            ),
            GuideTopic(
                id = "modes",
                title = "Tick, Count, Timer & Checklist",
                subtitle = "Track any habit the exact way you do it",
                icon = Icons.Rounded.Timer,
                tint = Color(0xFF60A5FA),
                steps = listOf(
                    "Tick: One tap marks the habit done (with a 4-second Undo bar if you mis-tap).",
                    "Count: Tap to increment glasses, pages, or reps toward your daily goal.",
                    "Focus Timer: Tap to launch the full-screen countdown timer with automatic completion.",
                    "Checklist: Break a habit into sub-steps — completing all steps finishes the habit."
                )
            ),
            GuideTopic(
                id = "routines",
                title = "Daily Routines Mode",
                subtitle = "Step through Morning, Afternoon, or Evening habits",
                icon = Icons.Rounded.PlayCircle,
                tint = Color(0xFF34D399),
                steps = listOf(
                    "Assign Morning, Afternoon, or Evening when creating or editing a habit.",
                    "Tap Start Routine on the Habits screen to enter guided focus mode.",
                    "DayMark focuses on one habit at a time and automatically launches the Focus Timer for timed habits."
                )
            ),
            GuideTopic(
                id = "freezes",
                title = "Streak Freezes",
                subtitle = "Protect your streak on tough days",
                icon = Icons.Rounded.AcUnit,
                tint = Color(0xFF4FC3F7),
                steps = listOf(
                    "Every 7 consecutive days completed on a habit earns +1 Streak Freeze shield (up to 3 stored).",
                    "Long-press a habit card (or open Habit Details) and tap Freeze Day to protect a missed day.",
                    "Note: Streak Freezes are disabled inside Challenge Habits to keep competition 100% fair."
                )
            ),
            GuideTopic(
                id = "challenges",
                title = "Friends, Privacy & Challenges",
                subtitle = "Per-friend visibility & speed-ranked points",
                icon = Icons.Rounded.EmojiEvents,
                tint = Color(0xFFFFB74D),
                steps = listOf(
                    "Share your Friend Code or invite link from the Friends tab.",
                    "New habits start private by default. Open any friend's profile to toggle exactly which habits they can view.",
                    "Personal daily notes NEVER leave your phone and cannot be shared.",
                    "In Challenge Habits, check in first to earn 1st = 10 pts, 2nd = 7 pts, 3rd = 5 pts, 4th+ = 2 pts. Invite more friends anytime from the top bar!"
                )
            ),
            GuideTopic(
                id = "notifications",
                title = "Unstoppable Notifications",
                subtitle = "Exact alarms & Samsung Battery setup",
                icon = Icons.Rounded.NotificationsActive,
                tint = Color(0xFFF472B6),
                steps = listOf(
                    "Enable a reminder time on any habit for escalating alerts (-60m, -45m, -30m, -15m, -5m, on time, and every 15m after).",
                    "Tap ✓ Mark Done directly from the notification shade without opening the app.",
                    "On Samsung/Xiaomi/Oppo phones, open Settings → General → Battery Optimization and set DayMark to Unrestricted."
                )
            ),
            GuideTopic(
                id = "widgets",
                title = "Home Screen Widgets",
                subtitle = "Pin specific habits to your home screen",
                icon = Icons.Rounded.Widgets,
                tint = Color(0xFFA78BFA),
                steps = listOf(
                    "Open Settings → Widgets or long-press your Android home screen → Widgets → DayMark.",
                    "When adding Toggle, Month, or Streak widgets, pick the exact habit you want that widget to track.",
                    "Tap the Toggle or List widget anytime to check off habits straight from your home screen."
                )
            ),
            GuideTopic(
                id = "quit",
                title = "Quit Habits & Clean-Time Counter",
                subtitle = "Live sobriety timer & relapse notes",
                icon = Icons.Rounded.Shield,
                tint = Color(0xFFFB7185),
                steps = listOf(
                    "Choose Quit when creating a habit to track clean days, hours, and minutes live.",
                    "Open the habit detail screen to view your live clean-time counter and milestones.",
                    "If you slip up, tap Log Relapse to reset the timer cleanly and optionally save a private note."
                )
            ),
            GuideTopic(
                id = "backup",
                title = "Backup, Restore & Exports",
                subtitle = "JSON, .isar import, CSV & PDF reports",
                icon = Icons.Rounded.Backup,
                tint = Color(0xFF2DD4BF),
                steps = listOf(
                    "Open Settings → Export Data to save or share a full .json backup, CSV spreadsheet, or printable PDF report.",
                    "Open Settings → Import Data to restore a DayMark .json backup or migrate from a HabitKit .isar file."
                )
            )
        )
    }

    val filtered = remember(topics, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) topics
        else topics.filter { t ->
            t.title.lowercase().contains(q) ||
                t.subtitle.lowercase().contains(q) ||
                t.steps.any { it.lowercase().contains(q) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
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
                text = "How to Use DayMark",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onReplayWalkthrough) {
                Text("Tour", color = colors.accent, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search guides (e.g. freeze, widgets, samsung)") },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = colors.textSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.border,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(filtered, key = { _, t -> t.id }) { idx, topic ->
                val isExpanded = expandedId == topic.id
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .stagedReveal(idx)
                        .expandSameElement()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, if (isExpanded) topic.tint.copy(alpha = 0.5f) else colors.border, RoundedCornerShape(18.dp))
                        .clickable { expandedId = if (isExpanded) null else topic.id }
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(topic.tint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(topic.icon, null, tint = topic.tint, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = topic.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topic.subtitle,
                                fontSize = 12.sp,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CrossfadeBlurIcon(
                            icon = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = colors.textSecondary
                        )
                    }

                    MaskedReveal(visible = isExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            topic.steps.forEachIndexed { stepIdx, stepText ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(topic.tint.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${stepIdx + 1}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = topic.tint
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = stepText,
                                        fontSize = 13.sp,
                                        color = colors.textPrimary,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = onOpenFeedback,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Feedback, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Still stuck? Send Feedback", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
