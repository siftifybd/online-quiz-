package com.example.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class OnlineQuizMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        @Suppress("DEPRECATION")
        super.onNewToken(token)
        OnlineQuizInstanceIdRegistrar.cacheToken(applicationContext, token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        serviceScope.launch {
            registerFcmToken(applicationContext, uid, token, "en")
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name)
        val body = message.notification?.body ?: message.data["body"] ?: return
        showLocalNotification(title, body, message.data["deepLink"])
    }

    private fun showLocalNotification(title: String, body: String, deepLink: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = getString(R.string.notification_channel_id)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!deepLink.isNullOrBlank()) {
                putExtra("deepLink", deepLink)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }

    companion object {
        private const val TAG = "FcmService"
        private const val PREFS_NAME = "online_quiz_fcm_prefs"
        private const val FCM_SDK_PREFS = "com.google.firebase.messaging"
        private const val KEY_FCM_SDK_AUTO_INIT = "auto_init"
        private const val KEY_HARD_FAILURE_AT = "fcm_hard_failure_at_ms"
        private const val KEY_USER_OPT_IN = "fcm_user_opt_in"
        private const val HARD_FAILURE_COOLDOWN_MS = 24L * 60L * 60L * 1000L

        /**
         * Must be invoked before FirebaseApp.initializeApp(context) so eager FirebaseMessaging
         * initialization never reads a stale `auto_init = true` preference on devices/emulators
         * where push has not been opted into or Play Services returned TOO_MANY_REGISTRATIONS.
         */
        @Suppress("ApplySharedPref")
        fun ensureAutoInitDisabledOnStartup(context: Context) {
            val appPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val optedIn = appPrefs.getBoolean(KEY_USER_OPT_IN, false)
            val lastFailureAt = appPrefs.getLong(KEY_HARD_FAILURE_AT, 0L)
            val inCooldown = lastFailureAt > 0L && System.currentTimeMillis() - lastFailureAt < HARD_FAILURE_COOLDOWN_MS
            val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

            if (!optedIn || inCooldown || !permissionGranted) {
                context.getSharedPreferences(FCM_SDK_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_FCM_SDK_AUTO_INIT, false)
                    .commit()
            }
        }

        suspend fun syncFcmTokenIfEligible(
            context: Context,
            userId: String,
            language: String,
            forceRetry: Boolean = false
        ) {
            if (userId.isBlank()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                ensureAutoInitDisabledOnStartup(context)
                return
            }

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (forceRetry) {
                prefs.edit().putBoolean(KEY_USER_OPT_IN, true).apply()
            } else {
                val lastFailureAt = prefs.getLong(KEY_HARD_FAILURE_AT, 0L)
                if (lastFailureAt > 0L && System.currentTimeMillis() - lastFailureAt < HARD_FAILURE_COOLDOWN_MS) {
                    return
                }
            }

            val playServicesStatus = runCatching {
                GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
            }.getOrDefault(ConnectionResult.SERVICE_MISSING)
            if (playServicesStatus != ConnectionResult.SUCCESS) {
                Log.i(TAG, "Skipping FCM registration: Google Play Services unavailable ($playServicesStatus)")
                return
            }

            withContext(Dispatchers.IO) {
                val cached = OnlineQuizInstanceIdRegistrar.getCachedToken(context)
                if (!cached.isNullOrBlank()) {
                    prefs.edit()
                        .remove(KEY_HARD_FAILURE_AT)
                        .putBoolean(KEY_USER_OPT_IN, true)
                        .apply()
                    registerFcmToken(context, userId, cached, language)
                    return@withContext
                }

                try {
                    val messaging = FirebaseMessaging.getInstance()
                    messaging.isAutoInitEnabled = true
                    @Suppress("DEPRECATION")
                    val token = messaging.token.await()
                    OnlineQuizInstanceIdRegistrar.cacheToken(context, token)
                    prefs.edit()
                        .remove(KEY_HARD_FAILURE_AT)
                        .putBoolean(KEY_USER_OPT_IN, true)
                        .apply()
                    registerFcmToken(context, userId, token, language)
                } catch (e: Exception) {
                    val message = e.message.orEmpty()
                    if (message.contains("TOO_MANY_REGISTRATIONS", ignoreCase = true) ||
                        message.contains("FIS_AUTH_ERROR", ignoreCase = true)
                    ) {
                        runCatching { FirebaseMessaging.getInstance().isAutoInitEnabled = false }
                        context.getSharedPreferences(FCM_SDK_PREFS, Context.MODE_PRIVATE)
                            .edit()
                            .putBoolean(KEY_FCM_SDK_AUTO_INIT, false)
                            .apply()
                        prefs.edit().putLong(KEY_HARD_FAILURE_AT, System.currentTimeMillis()).apply()
                        Log.w(TAG, "FCM disabled on this device due to Play Services registration limit ($message)")
                    } else {
                        Log.w(TAG, "FCM token retrieval skipped: $message")
                    }
                }
            }
        }

        suspend fun registerFcmToken(
            context: Context,
            userId: String,
            token: String,
            language: String
        ) {
            if (userId.isBlank() || token.length < 10) return
            val installationId = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID
            )?.takeIf { it.isNotBlank() } ?: userId
            val safeId = installationId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            val docRef = db.collection("fcm_installations").document(safeId)
            try {
                val snapshot = docRef.get().await()
                val normalizedLang = if (language == "bn") "bn" else "en"
                if (snapshot.exists() && snapshot.getString("userId") == userId) {
                    docRef.update(
                        mapOf(
                            "token" to token,
                            "platform" to "android",
                            "language" to normalizedLang,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "userId" to userId,
                            "token" to token,
                            "platform" to "android",
                            "language" to normalizedLang,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (e: Exception) {
                Log.w(TAG, "FCM token registration skipped or failed: ${e.message}")
                handleFirestoreError(e, OperationType.WRITE, docRef.path)
            }
        }
    }
}
