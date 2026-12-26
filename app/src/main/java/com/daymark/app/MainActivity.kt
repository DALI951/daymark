package com.daymark.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.daymark.app.reminders.HabitReminderScheduler
import com.daymark.app.security.AppLockManager
import com.daymark.app.system.DayMarkQuickTileService
import com.daymark.app.ui.DayMarkApp
import com.daymark.app.ui.DayMarkViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : FragmentActivity() {

    private val viewModel: DayMarkViewModel by viewModels()
    private var suppressNextRelock: Boolean = false
    private var hasPausedOnce: Boolean = false
    private var pendingInstallApk: File? = null
    private var pendingAfterNotifGrant: (() -> Unit)? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            lifecycleScope.launch(Dispatchers.IO) {
                runCatching { HabitReminderScheduler.rescheduleAll(applicationContext) }
            }
            pendingAfterNotifGrant?.invoke()
            Toast.makeText(this, "Notifications enabled ✓", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                this,
                "Allow notifications in Settings so DayMark can remind you on time.",
                Toast.LENGTH_LONG
            ).show()
        }
        pendingAfterNotifGrant = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLinkIntent(intent)

        // Proactively ask for notification permission on Android 13+ if user already has reminders enabled
        lifecycleScope.launch(Dispatchers.IO) {
            val app = application as DayMarkApplication
            val hasReminders = app.repository.getActiveHabitsSync().any { it.reminderEnabled } ||
                app.preferences.currentSettings().streakSaverEnabled
            if (hasReminders && !HabitReminderScheduler.hasNotificationPermission(this@MainActivity)) {
                runOnUiThread { requestNotificationPermissionIfNeeded(openSettingsIfBlocked = false) }
            }
        }

        setContent {
            val biometricAvailable = AppLockManager.canUseBiometrics(this)
            DayMarkApp(
                viewModel = viewModel,
                biometricAvailable = biometricAvailable,
                onSuppressRelock = { suppressNextRelock = true },
                onRequestNotificationPermission = { openSettingsIfBlocked, onGranted ->
                    requestNotificationPermissionIfNeeded(openSettingsIfBlocked, onGranted)
                },
                onOpenExactAlarmSettings = {
                    suppressNextRelock = true
                    openExactAlarmSettings()
                },
                onOpenBatterySettings = {
                    suppressNextRelock = true
                    openBatterySettings()
                },
                onShareFile = { uri, mime, title ->
                    suppressNextRelock = true
                    shareFileUri(uri, mime, title)
                },
                onInstallUpdateApk = { apkFile ->
                    suppressNextRelock = true
                    val launched = viewModel.installDownloadedUpdate(apkFile)
                    pendingInstallApk = if (!launched) apkFile else null
                },
                onRequestBiometricUnlock = {
                    val settings = viewModel.uiState.value.settings
                    AppLockManager.showBiometricPrompt(
                        activity = this,
                        negativeButtonText = if (settings.hasPin) "Use PIN" else "Cancel",
                        onSuccess = { viewModel.unlockApp() },
                        onError = { /* User stays on lock screen or uses PIN fallback */ }
                    )
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        if (intent?.action == DayMarkQuickTileService.ACTION_SHORTCUT) {
            val route = intent.getStringExtra(DayMarkQuickTileService.EXTRA_SHORTCUT_ROUTE)
            viewModel.dispatchShortcutAction(route)
            return
        }
        val data = intent?.data ?: return
        val segments = data.pathSegments.filter { it.isNotBlank() }

        // Challenge invite deep link: daymark://challenge/CODE or https://modali.powerpme.com/daymark/c/CODE
        val challengeCode = when {
            data.scheme == "daymark" && data.host == "challenge" -> segments.firstOrNull()
            data.host == "modali.powerpme.com" -> {
                val cIdx = segments.indexOf("c")
                if (cIdx >= 0 && cIdx + 1 < segments.size) segments[cIdx + 1] else null
            }
            else -> null
        }
        if (!challengeCode.isNullOrBlank()) {
            viewModel.handleChallengeInviteCode(challengeCode)
            return
        }

        val friendCode = when {
            data.scheme == "daymark" && data.host == "invite" -> segments.firstOrNull()
            data.host == "modali.powerpme.com" -> {
                val inviteIdx = segments.indexOf("invite")
                if (inviteIdx >= 0 && inviteIdx + 1 < segments.size) segments[inviteIdx + 1] else null
            }
            else -> null
        }
        if (!friendCode.isNullOrBlank()) {
            viewModel.handleInviteCode(friendCode)
        }
    }

    override fun onStart() {
        super.onStart()
        pendingInstallApk?.let { apk ->
            if (packageManager.canRequestPackageInstalls()) {
                pendingInstallApk = null
                suppressNextRelock = true
                viewModel.installDownloadedUpdate(apk)
            }
        }

        if (suppressNextRelock) {
            suppressNextRelock = false
            viewModel.refreshToday()
            return
        }

        viewModel.onAppForegrounded(checkUpdates = hasPausedOnce)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            hasPausedOnce = true
            viewModel.onAppBackgrounded()
        }
    }

    private fun requestNotificationPermissionIfNeeded(
        openSettingsIfBlocked: Boolean = false,
        onAlreadyGranted: (() -> Unit)? = null
    ) {
        if (HabitReminderScheduler.hasNotificationPermission(this)) {
            onAlreadyGranted?.invoke()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val runtimeGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!runtimeGranted) {
                pendingAfterNotifGrant = onAlreadyGranted
                suppressNextRelock = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        if (openSettingsIfBlocked) {
            suppressNextRelock = true
            openAppNotificationSettings()
        }
    }

    private fun openAppNotificationSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            startActivity(intent)
        }.onFailure {
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                )
            }
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:$packageName")
                    }
                )
            }.onFailure { openAppNotificationSettings() }
        } else {
            openAppNotificationSettings()
        }
    }

    private fun openBatterySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }.onFailure {
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                )
            }
        }
    }

    private fun shareFileUri(uri: Uri, mimeType: String, title: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, title))
        }.onFailure {
            Toast.makeText(this, "Share failed: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }
}
