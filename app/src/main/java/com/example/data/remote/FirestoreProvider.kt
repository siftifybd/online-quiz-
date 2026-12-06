package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import java.util.concurrent.ConcurrentHashMap

object FirestoreProvider {
    const val DEFAULT_DATABASE_ID = "ai-studio-android-onlinequ-eef2f770-c77b-4b4f-a3ca-2813879b3374"
    private const val CACHE_SIZE_BYTES = 100L * 1024L * 1024L

    private val instances = ConcurrentHashMap<String, FirebaseFirestore>()

    fun resolveDatabaseId(context: Context?): String {
        return runCatching {
            context?.applicationContext?.getString(R.string.firestore_database_id)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: DEFAULT_DATABASE_ID
    }

    fun get(context: Context? = null): FirebaseFirestore {
        val dbId = resolveDatabaseId(context)
        return instances[dbId] ?: synchronized(this) {
            instances[dbId] ?: FirebaseFirestore.getInstance(dbId).also { db ->
                configurePersistentCache(db)
                instances[dbId] = db
            }
        }
    }

    internal fun buildPersistentSettings(): FirebaseFirestoreSettings {
        return FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(
                PersistentCacheSettings.newBuilder()
                    .setSizeBytes(CACHE_SIZE_BYTES)
                    .build()
            )
            .build()
    }

    private fun configurePersistentCache(db: FirebaseFirestore) {
        // Safe if Firestore was already started elsewhere in the process or test harness.
        runCatching {
            db.firestoreSettings = buildPersistentSettings()
        }
    }
}
