package com.daymark.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.daymark.app.security.AppLockManager
import com.daymark.app.ui.DayMarkApp
import com.daymark.app.ui.DayMarkViewModel
import java.io.File

class MainActivity : FragmentActivity() {

    private val viewModel: DayMarkViewModel by viewModels()
    private var suppressNextRelock: Boolean = false
    private var hasPausedOnce: Boolean = false
    private var pendingInstallApk: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val biometricAvailable = AppLockManager.canUseBiometrics(this)
            DayMarkApp(
                viewModel = viewModel,
                biometricAvailable = biometricAvailable,
                onSuppressRelock = { suppressNextRelock = true },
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

    override fun onStart() {
        super.onStart()
        // If user just returned from granting "Install unknown apps", immediately launch installer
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
