package com.example

import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.configureAppCheck
import com.example.ui.ExternalPaymentTrigger
import com.example.ui.VyaparAppRoot
import com.example.ui.components.AmbientGlassBackground
import com.example.ui.theme.ThemePreference
import com.example.ui.theme.VyaparFlowTheme
import com.example.util.DisplayPerformanceController
import com.example.util.VyaparNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val externalPaymentTrigger = MutableStateFlow<ExternalPaymentTrigger?>(null)
    private var displayModeListener: DisplayManager.DisplayListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable GPU hardware acceleration, max native 120Hz/144Hz+ refresh rate & ARR frame pacing
        DisplayPerformanceController.configureHighRefreshAndFramePacing(this)
        displayModeListener = DisplayPerformanceController.registerDisplayModeListener(this)

        // STEP 3: Initialize notification channels for real-time ONDC orders, UPI Soundbox & low-stock alerts
        VyaparNotificationManager.ensureChannels(this)

        // STEP 4: Capture external payment clearance deep-links (vyaparflow://payment?type=udhaar&party=...&amount=...)
        parseExternalPaymentIntent(intent)

        // STEP 5: Enable Edge-to-Edge and render auth-gated Liquid Bharat Glass Compose UI
        enableEdgeToEdge()
        setContent {
            var themePreference by rememberSaveable { mutableStateOf(ThemePreference.SYSTEM) }
            val activeExternalTrigger by externalPaymentTrigger.collectAsStateWithLifecycle()

            VyaparFlowTheme(themePreference = themePreference) {
                AmbientGlassBackground {
                    VyaparAppRoot(
                        themePreference = themePreference,
                        onSelectTheme = { themePreference = it },
                        externalTrigger = activeExternalTrigger,
                        onConsumeExternalTrigger = { externalPaymentTrigger.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseExternalPaymentIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        DisplayPerformanceController.configureHighRefreshAndFramePacing(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            DisplayPerformanceController.configureHighRefreshAndFramePacing(this)
        }
    }

    override fun onDestroy() {
        DisplayPerformanceController.unregisterDisplayModeListener(this, displayModeListener)
        displayModeListener = null
        super.onDestroy()
    }

    private fun parseExternalPaymentIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme?.equals("vyaparflow", ignoreCase = true) != true) return
        val type = uri.getQueryParameter("type")?.trim().orEmpty().ifBlank { "udhaar" }
        val party = uri.getQueryParameter("party")?.trim().orEmpty()
        val amount = uri.getQueryParameter("amount")?.trim()?.toDoubleOrNull()
        externalPaymentTrigger.value = ExternalPaymentTrigger(
            id = System.nanoTime(),
            type = type,
            party = party,
            amount = amount
        )
    }
}
