package com.daymark.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.daymark.app.BuildConfig
import com.daymark.app.ui.components.DayMarkLogoMark
import com.daymark.app.ui.theme.LocalDayMarkColors
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    suspendedBanner: Boolean,
    onLoginEmail: (email: String, password: String) -> Unit,
    onRegisterEmail: (email: String, password: String) -> Unit,
    onGoogleIdToken: (idToken: String) -> Unit,
    onError: (String) -> Unit
) {
    val colors = LocalDayMarkColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isRegisterMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var acceptedLegal by remember { mutableStateOf(false) }
    var legalDialogType by remember { mutableStateOf<String?>(null) } // "privacy" or "terms"

    fun openLegalUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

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
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DayMarkLogoMark(size = 68.dp, accentColor = colors.accent)
        Spacer(Modifier.height(14.dp))
        Text(
            text = "DayMark",
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.textPrimary
        )
        Text(
            text = "Track habits, challenge friends & stay unstoppable",
            fontSize = 14.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        if (suspendedBanner) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.danger.copy(alpha = 0.16f))
                    .border(1.dp, colors.danger.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "Your account has been suspended by an administrator.",
                    color = colors.danger,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        // Mode tabs: Sign In / Create Account
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            listOf(false to "Sign In", true to "Create Account").forEach { (reg, label) ->
                val active = isRegisterMode == reg
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) colors.accent else Color.Transparent)
                        .clickable { isRegisterMode = reg }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (active) colors.onAccent else colors.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            leadingIcon = { Icon(Icons.Rounded.Email, null, tint = colors.textSecondary) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(if (isRegisterMode) "Password (min 6 chars)" else "Password") },
            leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = colors.textSecondary) },
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle Password",
                        tint = colors.textSecondary
                    )
                }
            },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(14.dp))

        // Mandatory Privacy Policy & Terms acceptance box before entering the app
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(
                    width = 1.dp,
                    color = if (acceptedLegal) colors.accent.copy(alpha = 0.6f) else colors.border,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { acceptedLegal = !acceptedLegal },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = acceptedLegal,
                    onCheckedChange = { acceptedLegal = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.accent,
                        checkmarkColor = colors.onAccent
                    )
                )
                Text(
                    text = "I am 13+ and accept the Privacy Policy & Terms of Service to enter DayMark",
                    fontSize = 12.sp,
                    color = colors.textPrimary,
                    lineHeight = 16.sp
                )
            }
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Read Privacy Policy",
                    fontSize = 12.sp,
                    color = colors.accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { legalDialogType = "privacy" }
                )
                Text(
                    text = "Read Terms of Service",
                    fontSize = 12.sp,
                    color = colors.accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { legalDialogType = "terms" }
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = errorMessage,
                color = colors.danger,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                if (!acceptedLegal) {
                    onError("Please check the box to accept the Privacy Policy & Terms of Service first.")
                    return@Button
                }
                val cleanEmail = email.trim()
                if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
                    onError("Please enter a valid email address.")
                    return@Button
                }
                if (password.length < 6) {
                    onError("Password must be at least 6 characters.")
                    return@Button
                }
                if (isRegisterMode) onRegisterEmail(cleanEmail, password)
                else onLoginEmail(cleanEmail, password)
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
                Text(
                    text = if (isRegisterMode) "Create Account" else "Sign In",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
            Text("  OR  ", color = colors.textMuted, fontSize = 12.sp)
            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = {
                if (!acceptedLegal) {
                    onError("Please check the box to accept the Privacy Policy & Terms of Service first.")
                    return@OutlinedButton
                }
                val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
                if (webClientId.isBlank()) {
                    onError("Google Sign-In is not configured in this build.")
                    return@OutlinedButton
                }
                val activity = context as? Activity
                if (activity == null) {
                    onError("Unable to launch Google Sign-In from this context.")
                    return@OutlinedButton
                }
                scope.launch {
                    runCatching {
                        val cm = CredentialManager.create(activity)
                        val googleOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(webClientId)
                            .build()
                        val req = GetCredentialRequest.Builder()
                            .addCredentialOption(googleOption)
                            .build()
                        val result = cm.getCredential(activity, req)
                        val cred = result.credential
                        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                            onGoogleIdToken(token)
                        } else {
                            onError("Unexpected Google credential response.")
                        }
                    }.onFailure { err ->
                        onError(err.message ?: "Google Sign-In cancelled.")
                    }
                }
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Text(
                text = "G",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = colors.accent
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Continue with Google",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
        }
    }

    if (legalDialogType != null) {
        val isPrivacy = legalDialogType == "privacy"
        val url = if (isPrivacy) {
            "https://modali.powerpme.com/daymark/legal/privacy.html"
        } else {
            "https://modali.powerpme.com/daymark/legal/terms.html"
        }
        AlertDialog(
            onDismissRequest = { legalDialogType = null },
            containerColor = colors.surface,
            title = {
                Text(
                    if (isPrivacy) "Privacy Policy" else "Terms of Service",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isPrivacy) {
                        Text(
                            "• What we collect: Your email, display name, @username, friend code, profile preferences, synced habits/completions, friend connections, challenge scores, and standard app usage, performance, and crash diagnostics to keep DayMark reliable.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                        Text(
                            "• Private Daily Notes: Your personal daily habit notes stay 100% on your device. They are never uploaded, shared with friends, or visible to admins.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                        Text(
                            "• Per-Friend Control: New habits are private by default. You choose which habits each friend can see, and unfriending revokes access immediately.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                        Text(
                            "• Your Rights: We never sell your data or use ad trackers. You can export your data or permanently delete your account anytime in Settings.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    } else {
                        Text(
                            "• Eligibility: You must be at least 13 years old to use DayMark.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                        Text(
                            "• Motivational Reminders: DayMark personalizes reminders based on your profile (including playful, high-energy competitive banter for men and warm encouragement for women). You can update your profile or disable notifications anytime.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                        Text(
                            "• Acceptable Use: No harassment, spamming, or tampering with leaderboards. Accounts violating these terms may be suspended.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                        Text(
                            "• Disclaimer: DayMark is a habit-tracking tool provided 'AS IS' for general motivation and is not medical, fitness, or professional advice.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    acceptedLegal = true
                    legalDialogType = null
                }) {
                    Text("Accept & Close", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { openLegalUrl(url) }) {
                    Text("Open Full Page", color = colors.textSecondary)
                }
            }
        )
    }
}
