package com.example.core.notifications

import android.content.Context
import androidx.annotation.Keep
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.components.Component
import com.google.firebase.components.ComponentRegistrar
import com.google.firebase.components.Dependency
import com.google.firebase.iid.internal.FirebaseInstanceIdInternal
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Replaces legacy `com.google.firebase:firebase-iid` (which eagerly triggers Play Services
 * `SyncTask` / `TOO_MANY_REGISTRATIONS` on startup and on every Firebase Functions call).
 * Provides [FirebaseInstanceIdInternal] strictly from locally cached opt-in state without ever
 * triggering background Play Services token retrieval or topic sync.
 */
@Keep
class OnlineQuizInstanceIdRegistrar : ComponentRegistrar {

    override fun getComponents(): List<Component<*>> {
        val iidComponent = Component.builder(FirebaseInstanceIdInternal::class.java)
            .name("onlinequiz-safe-iid")
            .add(Dependency.required(FirebaseApp::class.java))
            .factory { container ->
                val app = container.get(FirebaseApp::class.java)
                val ctx = app.applicationContext
                SafeFirebaseInstanceIdInternal(ctx)
            }
            .build()
        return listOf(iidComponent)
    }

    private class SafeFirebaseInstanceIdInternal(
        private val appContext: Context
    ) : FirebaseInstanceIdInternal {

        override fun getId(): String {
            return getCachedInstallationId(appContext)
        }

        override fun getToken(): String? {
            return getCachedToken(appContext)
        }

        override fun getTokenTask(): Task<String> {
            val cached = getCachedToken(appContext)
            return if (!cached.isNullOrBlank()) {
                Tasks.forResult(cached)
            } else {
                Tasks.forException(IllegalStateException("FCM token unavailable until user opt-in"))
            }
        }

        override fun deleteToken(authorizedEntity: String, scope: String) {
            clearCachedToken(appContext)
        }

        override fun addNewTokenListener(listener: FirebaseInstanceIdInternal.NewTokenListener) {
            listeners.add(listener)
        }
    }

    companion object {
        private const val PREFS_NAME = "online_quiz_fcm_prefs"
        private const val KEY_CACHED_TOKEN = "fcm_cached_token"
        private const val KEY_CACHED_FID = "fcm_cached_fid"
        private val listeners = CopyOnWriteArraySet<FirebaseInstanceIdInternal.NewTokenListener>()

        private fun prefs(context: Context) =
            (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        fun getCachedToken(context: Context): String? {
            return runCatching {
                prefs(context)
                    .getString(KEY_CACHED_TOKEN, null)
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }

        fun cacheToken(context: Context, token: String) {
            if (token.isBlank()) return
            runCatching {
                prefs(context)
                    .edit()
                    .putString(KEY_CACHED_TOKEN, token)
                    .apply()
            }
            listeners.forEach { listener ->
                runCatching { listener.onNewToken(token) }
            }
        }

        fun clearCachedToken(context: Context) {
            runCatching {
                prefs(context)
                    .edit()
                    .remove(KEY_CACHED_TOKEN)
                    .apply()
            }
        }

        fun getCachedInstallationId(context: Context): String {
            return runCatching {
                prefs(context)
                    .getString(KEY_CACHED_FID, "")
                    .orEmpty()
            }.getOrDefault("")
        }
    }
}
