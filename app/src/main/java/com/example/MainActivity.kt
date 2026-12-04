package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.ProvideSafeTextToolbar
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.stringsFor
import com.example.core.navigation.OnlineQuizRoot
import com.example.core.notifications.OnlineQuizMessagingService
import com.example.core.security.configureAppCheck
import com.example.core.theme.OnlineQuizTheme
import com.example.data.local.LocalSettings
import com.example.data.local.PreferencesRepository
import com.example.data.remote.AuthRepository
import com.example.data.remote.RealtimeDatabaseManager
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class MainActivity : ComponentActivity() {
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var realtimeDatabase: FirebaseDatabase
    private val pendingDeepLinkState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Guard FCM auto-init before FirebaseApp initializes eager components, then initialize Firebase & App Check
        OnlineQuizMessagingService.ensureAutoInitDisabledOnStartup(this)
        FirebaseApp.initializeApp(this)
        configureAppCheck(this, intent)

        // STEP 2: Initialize Firebase Authentication & Realtime Database (with offline persistence)
        firebaseAuth = RealtimeDatabaseManager.initializeAuth()
        realtimeDatabase = RealtimeDatabaseManager.initializeDatabase()

        // STEP 3: Enable edge-to-edge display
        enableEdgeToEdge()

        pendingDeepLinkState.value = extractSheetCodeOrRouteFromIntent(intent)

        setContent {
            val prefsRepo = remember { PreferencesRepository(applicationContext) }
            val authRepo = remember { AuthRepository(applicationContext) }
            val settings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = LocalSettings())
            val localizedStrings = remember(settings.language) { stringsFor(settings.language) }
            val currentDeepLink by pendingDeepLinkState

            CompositionLocalProvider(
                LocalAppLanguage provides settings.language,
                LocalAppStrings provides localizedStrings
            ) {
                OnlineQuizTheme(appearance = settings.appearance) {
                    ProvideSafeTextToolbar {
                        OnlineQuizRoot(
                            settings = settings,
                            preferencesRepository = prefsRepo,
                            authRepository = authRepo,
                            initialDeepLinkSheetCode = currentDeepLink
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val extracted = extractSheetCodeOrRouteFromIntent(intent)
        if (!extracted.isNullOrBlank()) {
            pendingDeepLinkState.value = extracted
        }
    }

    private fun extractSheetCodeOrRouteFromIntent(intent: Intent?): String? {
        val data = intent?.data
        if (data != null && data.scheme == "onlinequiz") {
            if (data.host == "quiz") {
                return data.lastPathSegment?.takeIf { it.isNotBlank() }
            }
            if (data.host == "notifications") {
                return "__notifications__"
            }
        }
        val extraDeepLink = intent?.getStringExtra("deepLink")?.trim()
        if (!extraDeepLink.isNullOrBlank()) {
            if (extraDeepLink == "notifications") return "__notifications__"
            val parsed = runCatching { android.net.Uri.parse(extraDeepLink) }.getOrNull()
            if (parsed?.scheme == "onlinequiz" && parsed.host == "quiz") {
                return parsed.lastPathSegment?.takeIf { it.isNotBlank() }
            }
            return extraDeepLink
        }
        return null
    }
}
