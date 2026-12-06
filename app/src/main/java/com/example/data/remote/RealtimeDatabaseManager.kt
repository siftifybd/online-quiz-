package com.example.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

@IgnoreExtraProperties
data class RtdbCategory(
    val id: String = "",
    val nameEn: String = "",
    val nameBn: String = "",
    val descriptionEn: String = "",
    val descriptionBn: String = "",
    val iconName: String = "school",
    val order: Long = 0L,
    val questionCount: Long = 0L,
    val archived: Boolean = false,
    val updatedAt: Long = 0L
)

@IgnoreExtraProperties
data class RtdbHighScore(
    val uid: String = "",
    val displayName: String = "",
    val categoryId: String = "",
    val score: Double = 0.0,
    val totalMarks: Double = 0.0,
    val accuracy: Double = 0.0,
    val timeTakenSeconds: Long = 0L,
    val achievedAt: Long = 0L
)

@IgnoreExtraProperties
data class RtdbPushEvent(
    val noticeId: String = "",
    val title: String = "",
    val titleBn: String = "",
    val body: String = "",
    val bodyBn: String = "",
    val category: String = "announcements",
    val deepLink: String = "",
    val targetAudience: String = "all",
    val targetUserId: String = "",
    val targetCount: Long = 0L,
    val pushedAtMs: Long = 0L,
    val versionMs: Long = 0L
)

/**
 * Centralized Firebase Authentication & Realtime Database initializer and typed data access helper.
 * Mirrors the flat scalable schema defined in /database.schema.json and secured by /database.rules.json.
 */
object RealtimeDatabaseManager {
    private const val TAG = "RealtimeDbManager"
    const val DEFAULT_RTDB_URL = "https://golden-ripsaw-449503-c9-default-rtdb.firebaseio.com"

    @Volatile
    private var persistenceConfigured = false

    fun initializeAuth(): FirebaseAuth = Firebase.auth

    fun initializeDatabase(databaseUrl: String = DEFAULT_RTDB_URL): FirebaseDatabase {
        val db = Firebase.database(databaseUrl)
        if (!persistenceConfigured) {
            synchronized(this) {
                if (!persistenceConfigured) {
                    runCatching { db.setPersistenceEnabled(true) }
                        .onFailure { Log.d(TAG, "RTDB persistence already initialized: ${it.message}") }
                    runCatching { db.getReference("categories").keepSynced(true) }
                    persistenceConfigured = true
                }
            }
        }
        return db
    }

    fun usersRef(db: FirebaseDatabase = initializeDatabase()): DatabaseReference =
        db.getReference("users")

    fun adminsRef(db: FirebaseDatabase = initializeDatabase()): DatabaseReference =
        db.getReference("admins")

    fun walletMirrorsRef(uid: String, db: FirebaseDatabase = initializeDatabase()): DatabaseReference =
        db.getReference("wallet_mirrors").child(uid)

    fun autoPaymentsRef(db: FirebaseDatabase = initializeDatabase()): DatabaseReference =
        db.getReference("auto_payments")

    fun categoriesRef(db: FirebaseDatabase = initializeDatabase()): DatabaseReference =
        db.getReference("categories")

    fun questionsRef(categoryId: String, db: FirebaseDatabase = initializeDatabase()): DatabaseReference =
        db.getReference("questions").child(categoryId)

    fun highScoresRef(categoryId: String, db: FirebaseDatabase = initializeDatabase()): DatabaseReference =
        db.getReference("highScores").child(categoryId)

    fun fcmTokensRef(db: FirebaseDatabase = initializeDatabase()): DatabaseReference =
        db.getReference("fcm_tokens")

    fun pushEventsRef(db: FirebaseDatabase = initializeDatabase()): DatabaseReference =
        db.getReference("push_events")

    const val BOOTSTRAP_SUPER_ADMIN_UID = "LLRnT87ftxSbKIFCp5iVUuFCwSr1"

    fun isBootstrapAdminUid(uid: String?): Boolean = uid?.trim() == BOOTSTRAP_SUPER_ADMIN_UID

    fun isAdminSnapshot(snapshot: DataSnapshot): Boolean {
        if (!snapshot.exists()) return false
        val raw = snapshot.value
        if (raw is Boolean) return raw
        val active = snapshot.child("active").getValue(Boolean::class.java)
        val role = snapshot.child("role").getValue(String::class.java).orEmpty()
        return active == true && role in setOf("admin", "super_admin", "quiz_editor")
    }

    fun observeIsAdmin(uid: String, db: FirebaseDatabase = initializeDatabase()): Flow<Boolean> = callbackFlow {
        if (uid.isBlank()) {
            trySend(false)
            awaitClose { }
            return@callbackFlow
        }
        if (isBootstrapAdminUid(uid)) {
            trySend(true)
        }
        val ref = adminsRef(db).child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(isBootstrapAdminUid(uid) || isAdminSnapshot(snapshot))
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(isBootstrapAdminUid(uid))
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeCategories(db: FirebaseDatabase = initializeDatabase()): Flow<List<RtdbCategory>> = callbackFlow {
        val query = categoriesRef(db).orderByChild("order")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { child ->
                    child.getValue(RtdbCategory::class.java)?.copy(id = child.key.orEmpty())
                }.filter { !it.archived }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    suspend fun upsertUserNode(
        uid: String,
        displayName: String,
        email: String,
        preferredLanguage: String,
        db: FirebaseDatabase = initializeDatabase()
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        val ref = usersRef(db).child(uid)
        val snapshot = ref.get().await()
        if (!snapshot.exists()) {
            ref.setValue(
                mapOf(
                    "uid" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "preferredLanguage" to if (preferredLanguage == "bn") "bn" else "en",
                    "status" to "active",
                    "totalPoints" to 0,
                    "quizzesCompleted" to 0,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            ).await()
        } else {
            ref.updateChildren(
                mapOf(
                    "displayName" to displayName,
                    "preferredLanguage" to if (preferredLanguage == "bn") "bn" else "en",
                    "updatedAt" to now
                )
            ).await()
        }
    }

    suspend fun recordHighScoreIfHigher(
        entry: RtdbHighScore,
        db: FirebaseDatabase = initializeDatabase()
    ): Result<Unit> = runCatching {
        val ref = highScoresRef(entry.categoryId, db).child(entry.uid)
        val current = ref.get().await().getValue(RtdbHighScore::class.java)
        if (current == null || entry.score >= current.score) {
            ref.setValue(entry).await()
        }
    }

    fun observePushEvents(db: FirebaseDatabase = initializeDatabase()): Flow<List<RtdbPushEvent>> = callbackFlow {
        val query = pushEventsRef(db).orderByChild("pushedAtMs").limitToLast(25)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val events = snapshot.children.mapNotNull { child ->
                    child.getValue(RtdbPushEvent::class.java)?.let { ev ->
                        if (ev.noticeId.isBlank()) ev.copy(noticeId = child.key.orEmpty()) else ev
                    }
                }.sortedByDescending { it.pushedAtMs }
                trySend(events)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }
}
