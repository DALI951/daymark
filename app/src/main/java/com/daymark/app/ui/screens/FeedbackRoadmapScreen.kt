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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.remote.RoadmapItemDto
import com.daymark.app.ui.components.CrossfadeBlurIcon
import com.daymark.app.ui.components.DayMarkSwitch
import com.daymark.app.ui.components.bouncyClick
import com.daymark.app.ui.components.pulseOnConfirm
import com.daymark.app.ui.components.stagedReveal
import com.daymark.app.ui.theme.LocalDayMarkColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackRoadmapScreen(
    roadmapItems: List<RoadmapItemDto>,
    isLoading: Boolean,
    isSubmitting: Boolean,
    onRefreshRoadmap: () -> Unit,
    onSubmitFeedback: (category: String, message: String, showUsernamePublicly: Boolean, onSuccess: () -> Unit) -> Unit,
    onToggleVote: (Long) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalDayMarkColors.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Send Feedback, 1 = Roadmap & Voting

    var category by remember { mutableStateOf("IDEA") }
    var message by remember { mutableStateOf("") }
    var showUsernamePublicly by remember { mutableStateOf(false) }
    var submitPulse by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onRefreshRoadmap()
    }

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
                text = "Feedback & Roadmap",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Segmented Tabs (Hick's Law: 2 clean choices)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            listOf(0 to "Send Feedback", 1 to "Roadmap (${roadmapItems.size})").forEach { (idx, label) ->
                val sel = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) colors.accent else Color.Transparent)
                        .clickable { activeTab = idx }
                        .padding(vertical = 10.dp),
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

        if (activeTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("What's on your mind?", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Triple("IDEA", "Idea", Icons.Rounded.Lightbulb),
                        Triple("BUG", "Bug", Icons.Rounded.BugReport),
                        Triple("GENERAL", "General", Icons.Rounded.ChatBubbleOutline)
                    ).forEach { (code, label, icon) ->
                        val sel = category == code
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) colors.accent else colors.surface)
                                .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                                .bouncyClick { category = code }
                                .padding(horizontal = 8.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, null, tint = if (sel) colors.onAccent else colors.textSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = label,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (sel) colors.onAccent else colors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(1800) },
                    placeholder = {
                        Text(
                            when (category) {
                                "BUG" -> "Describe what happened and what you expected..."
                                "IDEA" -> "Tell us what feature would make DayMark even better..."
                                else -> "Share your thoughts or suggestions..."
                            }
                        )
                    },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Toggle for whether user wants to be credited if their idea is featured on the public roadmap
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Credit my @username on Roadmap", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.textPrimary)
                        Text(
                            "Off = posted anonymously if featured for voting",
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    DayMarkSwitch(
                        checked = showUsernamePublicly,
                        onCheckedChange = { showUsernamePublicly = it }
                    )
                }

                // Clear, calm disclosure — no checkbox needed
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceElevated)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Submitting sends your message with basic app metadata (app version, device model, layout & habit counts) to help us improve DayMark. Private habit titles and daily notes are never included.",
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        lineHeight = 17.sp
                    )
                }

                Button(
                    onClick = {
                        val clean = message.trim()
                        if (clean.length < 4) return@Button
                        submitPulse++
                        onSubmitFeedback(category, clean, showUsernamePublicly) {
                            message = ""
                        }
                    },
                    enabled = !isSubmitting && message.trim().length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .pulseOnConfirm(submitPulse)
                ) {
                    Text(
                        text = if (isSubmitting) "Sending..." else "Send Feedback",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }
        } else {
            PullToRefreshBox(
                isRefreshing = isLoading,
                onRefresh = onRefreshRoadmap,
                modifier = Modifier.fillMaxSize()
            ) {
                if (roadmapItems.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Lightbulb, null, tint = colors.accent, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("No Roadmap Items Yet", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Submit an idea in the Send Feedback tab — top ideas appear here for everyone to upvote!",
                                fontSize = 13.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(roadmapItems, key = { _, it -> it.id }) { idx, item ->
                            val statusColor = when (item.status) {
                                "SHIPPED" -> Color(0xFF34D399)
                                "IN_PROGRESS" -> colors.accent
                                "PLANNED" -> Color(0xFF60A5FA)
                                else -> colors.textSecondary
                            }
                            val statusLabel = item.status.replace('_', ' ')
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .stagedReveal(idx)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surface)
                                    .border(1.dp, if (item.hasVoted) colors.accent.copy(alpha = 0.45f) else colors.border, RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(statusColor.copy(alpha = 0.16f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(statusLabel, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = statusColor)
                                        }
                                        item.authorHandle?.let { handle ->
                                            Text(handle, fontSize = 11.sp, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Text(item.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
                                    if (item.description.isNotBlank() && item.description != item.title) {
                                        Text(item.description, fontSize = 12.sp, color = colors.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                // Fitts's Law >=48dp upvote target + Pulse to Confirm + Crossfade Blur Icon + Doherty optimistic vote
                                Column(
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 56.dp)
                                        .pulseOnConfirm(item.hasVoted)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (item.hasVoted) colors.accent else colors.surfaceElevated)
                                        .bouncyClick { onToggleVote(item.id) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CrossfadeBlurIcon(
                                        icon = if (item.hasVoted) Icons.Rounded.ThumbUp else Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Upvote",
                                        tint = if (item.hasVoted) colors.onAccent else colors.textPrimary,
                                        iconModifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${item.voteCount}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = if (item.hasVoted) colors.onAccent else colors.textPrimary
                                    )
                                }
                            }
                        }
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }
}
