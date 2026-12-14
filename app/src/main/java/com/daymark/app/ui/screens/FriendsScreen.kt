package com.daymark.app.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.remote.FriendItemDto
import com.daymark.app.data.remote.FriendRequestDto
import com.daymark.app.data.remote.UserDto
import com.daymark.app.data.remote.UserSearchHitDto
import com.daymark.app.ui.theme.LocalDayMarkColors

@Composable
fun FriendsScreen(
    currentUser: UserDto?,
    friends: List<FriendItemDto>,
    incomingRequests: List<FriendRequestDto>,
    outgoingRequests: List<FriendRequestDto>,
    searchResults: List<UserSearchHitDto>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSearchUsers: (String) -> Unit,
    onSendRequestByUserId: (Long) -> Unit,
    onSendRequestByCodeOrUsername: (String) -> Unit,
    onAcceptRequest: (Long) -> Unit,
    onDeclineRequest: (Long) -> Unit,
    onOpenFriendProfile: (Long) -> Unit,
    onCopyToast: (String) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Friends", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                Text(
                    "Share habits selectively · Notes always stay private",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
            IconButton(onClick = onRefresh) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accent)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = colors.textPrimary)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Invite Card
            if (currentUser != null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(16.dp)
                    ) {
                        Text("Invite Friends", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "@${currentUser.username.orEmpty()} · Code: ${currentUser.friendCode}",
                            fontSize = 13.sp,
                            color = colors.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join me on DayMark! Add me with code ${currentUser.friendCode} or tap: ${currentUser.inviteUrl}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share DayMark Invite"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Link", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(currentUser.friendCode))
                                    onCopyToast("Friend code copied!")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated, contentColor = colors.textPrimary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Code", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Search / Add by @username or Friend Code
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            onSearchUsers(it.trim())
                        },
                        placeholder = { Text("Search @username or friend code", fontSize = 13.sp) },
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
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = query.trim()
                            if (clean.isNotEmpty()) {
                                onSendRequestByCodeOrUsername(clean)
                                query = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "Add Friend")
                    }
                }
            }

            // Search results
            if (query.trim().length >= 2 && searchResults.isNotEmpty()) {
                item {
                    Text("Search Results", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary)
                }
                items(searchResults, key = { "sr_${it.userId}" }) { hit ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hit.displayName, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text("@${hit.username.orEmpty()} · ${hit.friendCode}", fontSize = 12.sp, color = colors.textSecondary)
                        }
                        Button(
                            onClick = {
                                onSendRequestByUserId(hit.userId)
                                query = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Incoming friend requests
            if (incomingRequests.isNotEmpty()) {
                item {
                    Text("Friend Requests (${incomingRequests.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                }
                items(incomingRequests, key = { "in_${it.requestId}" }) { req ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.displayName, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text("@${req.username.orEmpty()}", fontSize = 12.sp, color = colors.textSecondary)
                        }
                        IconButton(onClick = { onAcceptRequest(req.requestId) }) {
                            Icon(Icons.Rounded.Check, contentDescription = "Accept", tint = colors.accent)
                        }
                        IconButton(onClick = { onDeclineRequest(req.requestId) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Decline", tint = colors.danger)
                        }
                    }
                }
            }

            // Friends List
            item {
                Text("Your Friends (${friends.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary)
            }

            if (friends.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No friends yet! Share your invite link or search by @username above.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(friends, key = { "fr_${it.userId}" }) { friend ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .clickable { onOpenFriendProfile(friend.userId) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (friend.displayName.firstOrNull() ?: '?').uppercase(),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = colors.accent
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(friend.displayName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.textPrimary)
                            Text(
                                "@${friend.username.orEmpty()} · Sharing ${friend.sharedByMeCount} · Viewing ${friend.sharedWithMeCount}",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                        Icon(
                            Icons.Rounded.Security,
                            contentDescription = "Privacy & Profile",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Outgoing requests
            if (outgoingRequests.isNotEmpty()) {
                item {
                    Text("Sent Requests (${outgoingRequests.size})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textMuted)
                }
                items(outgoingRequests, key = { "out_${it.requestId}" }) { req ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.displayName, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                            Text("Pending · @${req.username.orEmpty()}", fontSize = 12.sp, color = colors.textMuted)
                        }
                        IconButton(onClick = { onDeclineRequest(req.requestId) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = colors.textSecondary)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
