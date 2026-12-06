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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import com.example.data.remote.RealtimeDatabaseManager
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class InAppPushAlert(
    val id: String,
    val title: String,
    val body: String,
    val category: String = "announcements",
    val deepLink: String = "notifications",
    val timestampMs: Long = System.currentTimeMillis()
)

class OnlineQuizMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        @Suppress("DEPRECATION")
        super.onNewToken(token)
        OnlineQuizInstanceIdRegistrar.cacheToken(applicationContext, token)
        _fcmTokenFlow.value = token
        _lastPushStatusFlow.value = "FCM token refreshed"
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        serviceScope.launch {
            registerFcmToken(applicationContext, uid, token, "en")
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: message.data["titleEn"]
            ?: message.data["titleBn"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: message.data["bodyEn"]
            ?: message.data["bodyBn"]
            ?: return
        val msgId = message.data["notificationId"]
            ?: message.messageId
            ?: "fcm_${System.currentTimeMillis()}"
        val versionMs = message.data["versionMs"] ?: System.currentTimeMillis().toString()
        val category = message.data["category"] ?: "announcements"
        val deepLink = message.data["deepLink"] ?: "notifications"
        showSystemPushNotification(
            context = applicationContext,
            notificationId = msgId,
            title = title,
            body = body,
            category = category,
            deepLink = deepLink,
            bypassDedup = true,
            dedupKey = "${msgId}_${versionMs}",
            emitInAppAlert = true
        )
    }

    companion object {
        private const val TAG = "FcmService"
        private const val PREFS_NAME = "online_quiz_fcm_prefs"
        private const val FCM_SDK_PREFS = "com.google.firebase.messaging"
        private const val KEY_FCM_SDK_AUTO_INIT = "auto_init"
        private const val KEY_HARD_FAILURE_AT = "fcm_hard_failure_at_ms"
        private const val KEY_USER_OPT_IN = "fcm_user_opt_in"
        private const val KEY_SHOWN_PUSH_IDS = "shown_push_notification_ids"
        private const val HARD_FAILURE_COOLDOWN_MS = 24L * 60L * 60L * 1000L

        const val DEFAULT_WEB_PUSH_VAPID_KEY =
            "BCX3txyGs6unrrcvgk0est6SN7C80YlXBARWgrATafgPz7LUV0H2Pi4SM-rWiipjcQWdV7iiJX9btBAgwV7ptgo"

        private val _fcmTokenFlow = MutableStateFlow<String?>(null)
        val fcmTokenFlow: StateFlow<String?> = _fcmTokenFlow.asStateFlow()

        private val _lastPushStatusFlow = MutableStateFlow<String?>(null)
        val lastPushStatusFlow: StateFlow<String?> = _lastPushStatusFlow.asStateFlow()

        private val _inAppPushAlerts = MutableSharedFlow<InAppPushAlert>(extraBufferCapacity = 16)
        val inAppPushAlerts: SharedFlow<InAppPushAlert> = _inAppPushAlerts.asSharedFlow()

        fun refreshCachedTokenState(context: Context): String? {
            val cached = OnlineQuizInstanceIdRegistrar.getCachedToken(context)
            if (!cached.isNullOrBlank()) {
                _fcmTokenFlow.value = cached
            }
            return cached
        }

        fun getWebPushVapidKey(context: Context): String {
            return runCatching {
                context.getString(R.string.firebase_web_push_vapid_key)
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: DEFAULT_WEB_PUSH_VAPID_KEY
        }

        fun isPushPermissionGranted(context: Context): Boolean {
            val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!runtimeGranted) return false
            return runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }
                .getOrDefault(true)
        }

        fun buildNotificationSettingsIntent(context: Context): Intent {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.fromParts("package", context.packageName, null)
                }
            }
        }

        fun computeInstallationDocId(context: Context, userId: String): String {
            val deviceId = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID
            )?.takeIf { it.isNotBlank() } ?: "device"
            val safeUid = userId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
            val safeDevice = deviceId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(70)
            return "${safeUid}_${safeDevice}".take(120)
        }

        fun ensurePushChannel(context: Context): String {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = runCatching { context.getString(R.string.push_channel_id) }
                .getOrElse { "online_quiz_push" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val existing = manager.getNotificationChannel(channelId)
                if (existing == null || existing.importance < NotificationManager.IMPORTANCE_HIGH) {
                    val channelName = runCatching { context.getString(R.string.push_channel_name) }
                        .getOrElse { "Push Alerts & Announcements" }
                    val channelDesc = runCatching { context.getString(R.string.push_channel_desc) }
                        .getOrElse { "Real-time push notifications from Online Quiz Admin" }
                    val channel = NotificationChannel(
                        channelId,
                        channelName,
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = channelDesc
                        enableLights(true)
                        enableVibration(true)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
            return channelId
        }

        fun showSystemPushNotification(
            context: Context,
            notificationId: String,
            title: String,
            body: String,
            category: String = "announcements",
            deepLink: String? = null,
            bypassDedup: Boolean = false,
            dedupKey: String = notificationId,
            emitInAppAlert: Boolean = true
        ): Boolean {
            if (title.isBlank() && body.isBlank()) return false

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existingIds = prefs.getStringSet(KEY_SHOWN_PUSH_IDS, emptySet())?.toMutableSet()
                ?: mutableSetOf()
            val resolvedDedupKey = dedupKey.ifBlank { notificationId }
            if (!bypassDedup && resolvedDedupKey in existingIds) {
                return false
            }

            val resolvedLink = deepLink?.takeIf { it.isNotBlank() } ?: "notifications"
            if (emitInAppAlert) {
                _inAppPushAlerts.tryEmit(
                    InAppPushAlert(
                        id = notificationId,
                        title = title.ifBlank { context.getString(R.string.app_name) },
                        body = body,
                        category = category,
                        deepLink = resolvedLink
                    )
                )
            }

            if (existingIds.size > 200) {
                val trimmed = existingIds.toList().takeLast(120).toMutableSet()
                trimmed.add(resolvedDedupKey)
                prefs.edit().putStringSet(KEY_SHOWN_PUSH_IDS, trimmed).apply()
            } else {
                existingIds.add(resolvedDedupKey)
                prefs.edit().putStringSet(KEY_SHOWN_PUSH_IDS, existingIds).apply()
            }

            if (!isPushPermissionGranted(context)) {
                _lastPushStatusFlow.value = "In-app delivered (OS push permission required)"
                return false
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = ensurePushChannel(context)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("deepLink", resolvedLink)
                putExtra("notificationId", notificationId)
            }
            val requestCode = (notificationId.hashCode() and 0x7fffffff).coerceAtLeast(1001)
            val pendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val subLabel = when (category) {
                "exams" -> "Exam Alert"
                "results" -> "Result Update"
                "learning_benefits" -> "Learning Benefit"
                "support" -> "Support Reply"
                "account" -> "Account Alert"
                else -> "Announcement"
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title.ifBlank { context.getString(R.string.app_name) })
                .setContentText(body)
                .setSubText(subLabel)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            manager.notify(requestCode, builder.build())

            _lastPushStatusFlow.value = "Delivered: $title"
            return true
        }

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

            refreshCachedTokenState(context)

            if (!optedIn || inCooldown || !permissionGranted) {
                context.getSharedPreferences(FCM_SDK_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_FCM_SDK_AUTO_INIT, false)
                    .commit()
            }
        }

        suspend fun getOrFetchFcmToken(
            context: Context,
            userId: String,
            language: String,
            forceRefresh: Boolean = false
        ): Result<String> {
            val cached = OnlineQuizInstanceIdRegistrar.getCachedToken(context)
            if (!forceRefresh && !cached.isNullOrBlank()) {
                _fcmTokenFlow.value = cached
                if (userId.isNotBlank()) {
                    registerFcmToken(context, userId, cached, language)
                }
                return Result.success(cached)
            }

            val playServicesStatus = runCatching {
                GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
            }.getOrDefault(ConnectionResult.SERVICE_MISSING)
            if (playServicesStatus != ConnectionResult.SUCCESS) {
                val msg = "Google Play Services unavailable (code $playServicesStatus) for FCM token."
                _lastPushStatusFlow.value = msg
                return Result.failure(IllegalStateException(msg))
            }

            return withContext(Dispatchers.IO) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                try {
                    val messaging = FirebaseMessaging.getInstance()
                    messaging.isAutoInitEnabled = true
                    @Suppress("DEPRECATION")
                    val token = messaging.token.await()
                    OnlineQuizInstanceIdRegistrar.cacheToken(context, token)
                    _fcmTokenFlow.value = token
                    prefs.edit()
                        .remove(KEY_HARD_FAILURE_AT)
                        .putBoolean(KEY_USER_OPT_IN, true)
                        .apply()
                    if (userId.isNotBlank()) {
                        registerFcmToken(context, userId, token, language)
                    }
                    _lastPushStatusFlow.value = "FCM Token active"
                    Result.success(token)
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
                    }
                    _lastPushStatusFlow.value = message.ifBlank { "FCM token unavailable" }
                    Result.failure(e)
                }
            }
        }

        suspend fun syncFcmTokenIfEligible(
            context: Context,
            userId: String,
            language: String,
            forceRetry: Boolean = false
        ) {
            if (userId.isBlank()) return

            refreshCachedTokenState(context)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                ensureAutoInitDisabledOnStartup(context)
                return
            }

            ensurePushChannel(context)

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (forceRetry) {
                prefs.edit().putBoolean(KEY_USER_OPT_IN, true).apply()
            } else {
                val lastFailureAt = prefs.getLong(KEY_HARD_FAILURE_AT, 0L)
                if (lastFailureAt > 0L && System.currentTimeMillis() - lastFailureAt < HARD_FAILURE_COOLDOWN_MS) {
                    return
                }
            }

            getOrFetchFcmToken(context, userId, language, forceRefresh = forceRetry)
        }

        suspend fun registerFcmToken(
            context: Context,
            userId: String,
            token: String,
            language: String
        ) {
            if (userId.isBlank() || token.length < 10) return
            val safeId = computeInstallationDocId(context, userId)
            val db = com.example.data.remote.FirestoreProvider.get(context)
            val docRef = db.collection("fcm_installations").document(safeId)
            val normalizedLang = if (language == "bn") "bn" else "en"
            val vapidKey = getWebPushVapidKey(context)

            try {
                val snapshot = docRef.get().await()
                if (snapshot.exists() && snapshot.getString("userId") == userId) {
                    docRef.update(
                        mapOf(
                            "token" to token,
                            "platform" to "android",
                            "language" to normalizedLang,
                            "webPushVapidKey" to vapidKey,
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
                            "webPushVapidKey" to vapidKey,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (e: Exception) {
                Log.w(TAG, "FCM token registration skipped or failed: ${e.message}")
                handleFirestoreError(e, OperationType.WRITE, docRef.path)
            }

            runCatching {
                RealtimeDatabaseManager.fcmTokensRef().child(userId).child(safeId).setValue(
                    mapOf(
                        "userId" to userId,
                        "token" to token,
                        "platform" to "android",
                        "language" to normalizedLang,
                        "webPushVapidKey" to vapidKey,
                        "updatedAt" to System.currentTimeMillis()
                    )
                ).await()
            }
        }

        suspend fun unregisterCurrentInstallation(context: Context, userId: String) {
            if (userId.isBlank()) return
            val safeId = computeInstallationDocId(context, userId)
            runCatching {
                val db = com.example.data.remote.FirestoreProvider.get(context)
                db.collection("fcm_installations").document(safeId).delete().await()
            }
            runCatching {
                RealtimeDatabaseManager.fcmTokensRef().child(userId).child(safeId).removeValue().await()
            }
        }
    }
}
