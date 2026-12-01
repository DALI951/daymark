package com.daymark.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.daymark.app.security.AppLockManager
import com.daymark.app.ui.DayMarkApp
import com.daymark.app.ui.DayMarkViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: DayMarkViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val biometricAvailable = AppLockManager.canUseBiometrics(this)
            DayMarkApp(
                viewModel = viewModel,
                biometricAvailable = biometricAvailable,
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
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }
}
