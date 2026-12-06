package com.example.data.remote

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.core.common.OperationType
import com.example.core.common.handleFirestoreError
import android.util.Base64
import com.example.data.model.ActivityItem
import com.example.data.model.AdminAuditLogItem
import com.example.data.model.AdminManagedUser
import com.example.data.model.AdminQuestionItem
import com.example.data.model.AiSettingsConfig
import com.example.data.model.AnswerReviewItem
import com.example.data.model.AppPublicConfig
import com.example.data.model.AutoPaymentRecord
import com.example.data.model.BannerItem
import com.example.data.model.BrandingConfig
import com.example.data.model.CategoryItem
import com.example.data.model.CsvImportQuestionRow
import com.example.data.model.DepositRequest
import com.example.data.model.DiagnosticCheckItem
import com.example.data.model.EducationalBenefit
import com.example.data.model.FcmInstallationItem
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.IntegrationStatusItem
import com.example.data.model.LearningPointsAccount
import com.example.data.model.LearningPointsLedgerEntry
import com.example.data.model.LoginSliderSettings
import com.example.data.model.NotificationItem
import com.example.data.model.PackUnlockItem
import com.example.data.model.PublicCouponItem
import com.example.data.model.PushNotificationConfig
import com.example.data.model.QuestionReportItem
import com.example.data.model.QuizAssignmentRecord
import com.example.data.model.QuizResponse
import com.example.data.model.QuizResult
import com.example.data.model.QuizSession
import com.example.data.model.QuizSheet
import com.example.data.model.RewardLedgerEntry
import com.example.data.model.SavedQuestionItem
import com.example.data.model.SubjectItem
import com.example.data.model.SupportMessage
import com.example.data.model.SupportTicket
import com.example.data.model.SystemBackupItem
import com.example.data.model.UserPreferencesDoc
import com.example.data.model.UserProfile
import com.example.data.model.WalletAccount
import com.example.data.model.WalletConfig
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class QuizRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    constructor(context: Context) : this(
        db = FirestoreProvider.get(context)
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    // --- User Profile & Preferences ---

    suspend fun ensureUserProfile(
        preferredLanguage: String,
        fullNameOverride: String? = null,
        phoneOverride: String? = null,
        authProvider: String? = null
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/${user.uid}"
        val resolvedProvider = authProvider ?: when {
            user.providerData.any { it.providerId == "google.com" } -> "google"
            user.providerData.any { it.providerId == "facebook.com" } -> "facebook"
            user.providerData.any { it.providerId == "github.com" } -> "github"
            else -> "email"
        }
        val cleanName = fullNameOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: user.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: "Student"
        val cleanPhone = phoneOverride?.trim()?.takeIf { it.isNotBlank() }
        val lang = if (preferredLanguage == "bn") "bn" else "en"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to user.uid,
                    "uid" to user.uid,
                    "displayName" to cleanName.take(80),
                    "fullName" to cleanName.take(80),
                    "email" to (user.email ?: ""),
                    "authProvider" to resolvedProvider,
                    "role" to "user",
                    "accountStatus" to "active",
                    "preferredLanguage" to lang,
                    "status" to "active",
                    "fcmOptIn" to false,
                    "smsOptIn" to false,
                    "emailVerified" to user.isEmailVerified,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let { url ->
                    payload["photoUrl"] = url.take(500)
                    payload["photoURL"] = url.take(500)
                }
                cleanPhone?.let { phone ->
                    payload["phone"] = phone.take(30)
                    payload["phoneNumber"] = phone.take(30)
                }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "emailVerified" to user.isEmailVerified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!fullNameOverride.isNullOrBlank()) {
                    updates["displayName"] = cleanName.take(80)
                    updates["fullName"] = cleanName.take(80)
                }
                if (cleanPhone != null) {
                    updates["phone"] = cleanPhone.take(30)
                    updates["phoneNumber"] = cleanPhone.take(30)
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )
    }

    suspend fun updateUserProfile(
        displayName: String,
        phone: String?,
        preferredLanguage: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = displayName.trim().take(80)
        require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
        val path = "users/$uid"
        return try {
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "fullName" to cleanName,
                "preferredLanguage" to if (preferredLanguage == "bn") "bn" else "en",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!phone.isNullOrBlank()) {
                val cleanPhone = phone.trim().take(30)
                updates["phone"] = cleanPhone
                updates["phoneNumber"] = cleanPhone
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncUserPreferences(prefs: UserPreferencesDoc): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "user_preferences/$uid"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "themeId" to prefs.themeId,
                "themeMode" to prefs.themeMode,
                "language" to prefs.language,
                "soundEnabled" to prefs.soundEnabled,
                "hapticsEnabled" to prefs.hapticsEnabled,
                "reduceMotion" to prefs.reduceMotion,
                "textScale" to prefs.textScale.coerceIn(0.85, 1.4),
                "notifyExams" to prefs.notifyExams,
                "notifyResults" to prefs.notifyResults,
                "notifyAnnouncements" to prefs.notifyAnnouncements,
                "notifySupport" to prefs.notifySupport,
                "accentPreset" to prefs.accentPreset,
                "quietHoursEnabled" to prefs.quietHoursEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("user_preferences").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setFcmOptIn(enabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "fcmOptIn" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Public App Config, Push Config, Banners, Subjects, Quiz Sheets ---

    fun observePublicConfig(): Flow<AppPublicConfig?> =
        db.collection("app_config").document("public_settings")
            .snapshots()
            .map { it.toObject(AppPublicConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(null) }

    fun observeLoginSliderSettings(): Flow<LoginSliderSettings> =
        db.collection("app_config").document("login_slider_settings")
            .snapshots()
            .map { snap ->
                snap.toObject(LoginSliderSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: LoginSliderSettings()
            }
            .catch { emit(LoginSliderSettings()) }

    fun observePushConfig(): Flow<PushNotificationConfig> =
        db.collection("app_config").document("push_settings")
            .snapshots()
            .map { snap ->
                snap.toObject(PushNotificationConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PushNotificationConfig()
            }
            .catch { emit(PushNotificationConfig()) }

    fun observeAuthBanners(): Flow<List<BannerItem>> =
        db.collection("banners")
            .whereEqualTo("active", true)
            .whereEqualTo("placement", "auth")
            .limit(3)
            .snapshots()
            .map { snap ->
                val nowSeconds = Timestamp.now().seconds
                snap.toObjects(BannerItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { banner ->
                        val afterStart = banner.startAt == null || banner.startAt.seconds <= nowSeconds
                        val beforeEnd = banner.endAt == null || banner.endAt.seconds >= nowSeconds
                        afterStart && beforeEnd
                    }
                    .sortedBy { it.order }
                    .take(3)
            }
            .catch { emit(emptyList()) }

    fun observeActiveBanners(): Flow<List<BannerItem>> =
        db.collection("banners")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                val nowSeconds = Timestamp.now().seconds
                snap.toObjects(BannerItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { banner ->
                        val afterStart = banner.startAt == null || banner.startAt.seconds <= nowSeconds
                        val beforeEnd = banner.endAt == null || banner.endAt.seconds >= nowSeconds
                        val isHome = banner.placement != "auth"
                        afterStart && beforeEnd && isHome
                    }
                    .sortedBy { it.order }
            }
            .catch { emit(emptyList()) }

    fun observeSubjects(): Flow<List<SubjectItem>> =
        db.collection("subjects")
            .whereEqualTo("archived", false)
            .snapshots()
            .map { snap ->
                snap.toObjects(SubjectItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.order }
            }

    fun observeCategories(): Flow<List<CategoryItem>> =
        db.collection("categories")
            .whereEqualTo("archived", false)
            .snapshots()
            .map { snap ->
                snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.order }
            }

    fun observeQuizSheets(): Flow<List<QuizSheet>> =
        db.collection("quiz_sheets")
            .whereIn("status", listOf("published", "scheduled", "closed"))
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizSheet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observePackUnlocks(userId: String): Flow<List<PackUnlockItem>> =
        db.collection("pack_unlocks")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PackUnlockItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.active }
            }

    // --- Sessions, Responses, Results, Answer Reviews ---

    fun observeUserSessions(userId: String): Flow<List<QuizSession>> =
        db.collection("quiz_sessions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeSession(sessionId: String): Flow<QuizSession?> =
        db.collection("quiz_sessions").document(sessionId)
            .snapshots()
            .map { it.toObject(QuizSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeSessionResponses(sessionId: String, userId: String): Flow<List<QuizResponse>> =
        db.collection("quiz_sessions").document(sessionId)
            .collection("responses")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizResponse::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeUserResults(userId: String): Flow<List<QuizResult>> =
        db.collection("quiz_results")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeResultReviews(resultId: String, userId: String): Flow<List<AnswerReviewItem>> =
        db.collection("quiz_results").document(resultId)
            .collection("reviews")
            .whereEqualTo("userId", userId)
            .whereEqualTo("answersReleased", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(AnswerReviewItem::class.java)
                    .sortedBy { it.order }
            }

    suspend fun reportQuestion(
        questionId: String,
        sheetId: String,
        sessionId: String,
        reason: String
    ): Result<Unit> {
        val cleanReason = reason.trim().take(500)
        require(cleanReason.length >= 3) { "Reason must be at least 3 characters" }
        var path = "question_reports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("question_reports").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "questionId" to questionId,
                    "sheetId" to sheetId,
                    "sessionId" to sessionId,
                    "reason" to cleanReason,
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Activity & Notifications ---

    fun observeActivity(userId: String): Flow<List<ActivityItem>> =
        db.collection("user_activity").document(userId)
            .collection("items")
            .snapshots()
            .map { snap ->
                snap.toObjects(ActivityItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeUserNotifications(userId: String): Flow<List<NotificationItem>> =
        db.collection("user_notifications").document(userId)
            .collection("items")
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.archived }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeGlobalAnnouncements(): Flow<List<GlobalAnnouncement>> =
        db.collection("notifications")
            .whereEqualTo("status", "sent")
            .snapshots()
            .map { snap ->
                val uid = auth.currentUser?.uid
                snap.toObjects(GlobalAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.targetAudience != "user" || it.targetUserId == uid }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "user_notifications"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("user_notifications").document(uid)
                .collection("items").document(notificationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> {
        var path = "user_notifications"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            ids.forEach { id ->
                val ref = db.collection("user_notifications").document(uid)
                    .collection("items").document(id)
                path = ref.path
                batch.update(ref, mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun archiveNotification(notificationId: String): Result<Unit> {
        var path = "user_notifications"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("user_notifications").document(uid)
                .collection("items").document(notificationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "read" to true,
                    "archived" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Support Tickets & Messages ---

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }

    fun observeSupportMessages(ticketId: String, userId: String): Flow<List<SupportMessage>> =
        db.collection("support_tickets").document(ticketId)
            .collection("messages")
            .whereEqualTo("userId", userId)
            .whereEqualTo("internalNote", false)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun createSupportTicket(
        subject: String,
        category: String,
        priority: String,
        initialMessage: String
    ): Result<String> {
        val cleanSubject = subject.trim().take(160)
        val cleanText = initialMessage.trim().take(2000)
        require(cleanSubject.length >= 2) { "Subject too short" }
        require(cleanText.isNotEmpty()) { "Message cannot be empty" }
        var path = "support_tickets"
        return try {
            val uid = requireUserId()
            val ticketRef = db.collection("support_tickets").document()
            path = ticketRef.path
            val msgRef = ticketRef.collection("messages").document()
            val batch = db.batch()
            batch.set(
                ticketRef,
                mapOf(
                    "userId" to uid,
                    "subject" to cleanSubject,
                    "category" to category.take(60),
                    "priority" to if (priority in listOf("low", "normal", "high")) priority else "normal",
                    "status" to "open",
                    "lastMessagePreview" to cleanText.take(280),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                msgRef,
                mapOf(
                    "ticketId" to ticketRef.id,
                    "userId" to uid,
                    "senderId" to uid,
                    "senderRole" to "user",
                    "text" to cleanText,
                    "internalNote" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(ticketRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendSupportMessage(
        ticketId: String,
        text: String,
        attachmentUrl: String? = null,
        attachmentName: String? = null
    ): Result<Unit> {
        val cleanText = text.trim().take(2000)
        require(cleanText.isNotEmpty()) { "Message cannot be empty" }
        var path = "support_tickets/$ticketId/messages"
        return try {
            val uid = requireUserId()
            val ticketRef = db.collection("support_tickets").document(ticketId)
            val msgRef = ticketRef.collection("messages").document()
            path = msgRef.path
            val msgMap = mutableMapOf<String, Any>(
                "ticketId" to ticketId,
                "userId" to uid,
                "senderId" to uid,
                "senderRole" to "user",
                "text" to cleanText,
                "internalNote" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!attachmentUrl.isNullOrBlank()) msgMap["attachmentUrl"] = attachmentUrl.take(1000)
            if (!attachmentName.isNullOrBlank()) msgMap["attachmentName"] = attachmentName.take(200)

            val batch = db.batch()
            batch.set(msgRef, msgMap)
            batch.update(
                ticketRef,
                mapOf(
                    "lastMessagePreview" to cleanText.take(280),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSupportTicketStatus(ticketId: String, nextStatus: String): Result<Unit> {
        val allowed = if (nextStatus == "resolved") "resolved" else "open"
        var path = "support_tickets/$ticketId"
        return try {
            requireUserId()
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "status" to allowed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadSupportAttachment(
        context: Context,
        ticketId: String,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<Pair<String, String>> {
        return try {
            val uid = requireUserId()
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "image/jpeg"
            require(mimeType.startsWith("image/") || mimeType == "application/pdf") {
                "Unsupported file type: $mimeType"
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read selected file")
            require(bytes.size <= 5 * 1024 * 1024) { "Attachment exceeds 5 MB limit" }

            val ext = if (mimeType == "application/pdf") "pdf" else "jpg"
            val fileName = "att_${UUID.randomUUID().toString().take(8)}.$ext"
            val ref = storage.reference.child("support_attachments/$uid/$ticketId/$fileName")
            val task = ref.putBytes(bytes)
            task.addOnProgressListener { snap ->
                val total = snap.totalByteCount.coerceAtLeast(1L)
                onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f))
            }
            task.await()
            val url = ref.downloadUrl.await().toString()
            Result.success(url to fileName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Optional Rewards & Learning Points Ledger (Feature-Flagged, Non-Cash) ---

    fun observeRewardLedger(userId: String): Flow<List<RewardLedgerEntry>> =
        db.collection("reward_ledger")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RewardLedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeLearningPointsAccount(userId: String): Flow<LearningPointsAccount?> =
        db.collection("learning_points_accounts").document(userId)
            .snapshots()
            .map { it.toObject(LearningPointsAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeLearningPointsLedger(userId: String): Flow<List<LearningPointsLedgerEntry>> =
        db.collection("learning_points_ledger")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(LearningPointsLedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeEducationalBenefits(): Flow<List<EducationalBenefit>> =
        db.collection("educational_benefits")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(EducationalBenefit::class.java)
                    .sortedBy { it.pointsCost }
            }

    fun observeActiveCoupons(): Flow<List<PublicCouponItem>> =
        db.collection("coupons")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(PublicCouponItem::class.java)
                    .filter { coupon -> coupon.maxUses <= 0L || coupon.usedCount < coupon.maxUses }
                    .sortedBy { it.code }
            }

    suspend fun uploadProfileAvatar(
        context: Context,
        uri: Uri,
        functionsRepository: FunctionsRepository? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "image/jpeg"
            require(mimeType.startsWith("image/")) { "Please select an image file" }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read selected image")
            require(bytes.size <= 3 * 1024 * 1024) { "Avatar image must be 3 MB or smaller" }

            // Try ImgBB server proxy first when configured; fall back cleanly to Firebase Storage
            if (functionsRepository != null) {
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val imgBbResult = functionsRepository.uploadUserAvatarImageBB(base64)
                if (imgBbResult.isSuccess) {
                    return imgBbResult
                }
            }

            val ext = when {
                mimeType.contains("png", ignoreCase = true) -> "png"
                mimeType.contains("webp", ignoreCase = true) -> "webp"
                else -> "jpg"
            }
            val ref = storage.reference.child("profile_avatars/$uid/avatar.$ext")
            ref.putBytes(bytes).await()
            val url = ref.downloadUrl.await().toString()
            db.collection("users").document(uid).update(
                mapOf(
                    "photoUrl" to url,
                    "photoURL" to url,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                auth.currentUser?.updateProfile(
                    UserProfileChangeRequest.Builder().setPhotoUri(Uri.parse(url)).build()
                )?.await()
            }
            Result.success(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- Wallet, Deposit & Withdrawal Streams ---

    fun observeWalletConfig(): Flow<WalletConfig> =
        db.collection("app_config").document("wallet_settings")
            .snapshots()
            .map { snap ->
                snap.toObject(WalletConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: WalletConfig()
            }
            .catch { emit(WalletConfig()) }

    fun observeWalletAccount(userId: String): Flow<WalletAccount> =
        db.collection("wallet_accounts").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(WalletAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: WalletAccount(id = userId, userId = userId)
            }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("wallet_transactions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeDepositRequests(userId: String): Flow<List<DepositRequest>> =
        db.collection("deposit_requests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeWithdrawalRequests(userId: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawal_requests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    // --- Admin Portal Streams & Banner CRUD ---

    fun observeAllBannersAdmin(): Flow<List<BannerItem>> =
        db.collection("banners")
            .snapshots()
            .map { snap ->
                snap.toObjects(BannerItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.order }
            }

    fun observeAllDepositRequestsAdmin(): Flow<List<DepositRequest>> =
        db.collection("deposit_requests")
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllWithdrawalRequestsAdmin(): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawal_requests")
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAutoPaymentRecordsAdmin(): Flow<List<AutoPaymentRecord>> =
        db.collection("auto_payment_records")
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(AutoPaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeSystemBackupsAdmin(): Flow<List<SystemBackupItem>> =
        db.collection("system_backups")
            .snapshots()
            .map { snap ->
                snap.toObjects(SystemBackupItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.syncedAtMs }
            }

    fun observeIntegrationStatusesAdmin(): Flow<List<IntegrationStatusItem>> =
        db.collection("integration_status")
            .snapshots()
            .map { snap ->
                snap.toObjects(IntegrationStatusItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun createBanner(
        titleEn: String,
        titleBn: String,
        subtitleEn: String,
        subtitleBn: String,
        imageUrl: String,
        placement: String,
        order: Long = 1L,
        deepLink: String = ""
    ): Result<Unit> {
        return try {
            db.collection("banners").add(
                mapOf(
                    "titleEn" to titleEn.trim(),
                    "titleBn" to titleBn.trim().ifBlank { titleEn.trim() },
                    "subtitleEn" to subtitleEn.trim(),
                    "subtitleBn" to subtitleBn.trim().ifBlank { subtitleEn.trim() },
                    "imageUrl" to imageUrl.trim(),
                    "deepLink" to deepLink.trim(),
                    "placement" to if (placement == "auth") "auth" else "home",
                    "order" to order,
                    "language" to "all",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteBanner(bannerId: String): Result<Unit> {
        return try {
            db.collection("banners").document(bannerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeAllSubjectsAdmin(): Flow<List<SubjectItem>> =
        db.collection("subjects")
            .snapshots()
            .map { snap ->
                snap.toObjects(SubjectItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.order }
            }

    fun observeAllQuizSheetsAdmin(): Flow<List<QuizSheet>> =
        db.collection("quiz_sheets")
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizSheet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }

    fun observeAllSupportTicketsAdmin(): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }

    fun observeAllUsersAdmin(): Flow<List<AdminManagedUser>> =
        db.collection("users")
            .limit(200)
            .snapshots()
            .map { snap ->
                snap.documents.map { doc ->
                    val status = doc.getString("status") ?: doc.getString("accountStatus") ?: "active"
                    val rawRole = doc.getString("role") ?: "user"
                    val resolvedRole = if (RealtimeDatabaseManager.isBootstrapAdminUid(doc.id)) "super_admin" else rawRole
                    AdminManagedUser(
                        uid = doc.id,
                        email = doc.getString("email").orEmpty(),
                        displayName = doc.getString("fullName")?.ifBlank { null }
                            ?: doc.getString("displayName").orEmpty().ifBlank { "Student" },
                        photoUrl = doc.getString("photoURL") ?: doc.getString("photoUrl").orEmpty(),
                        role = resolvedRole,
                        status = status,
                        emailVerified = doc.getBoolean("emailVerified") ?: false,
                        disabled = status == "suspended",
                        createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.createdAtMs }
            }

    suspend fun createSubjectAdmin(
        nameEn: String,
        nameBn: String,
        descriptionEn: String,
        order: Long
    ): Result<String> {
        return try {
            requireUserId()
            val ref = db.collection("subjects").document()
            val cleanEn = nameEn.trim().take(100)
            val cleanBn = nameBn.trim().ifBlank { cleanEn }.take(120)
            ref.set(
                mapOf(
                    "nameEn" to cleanEn,
                    "nameBn" to cleanBn,
                    "descriptionEn" to descriptionEn.trim().take(500),
                    "descriptionBn" to descriptionEn.trim().take(500),
                    "iconName" to "school",
                    "order" to order,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleSubjectArchivedAdmin(subjectId: String, archived: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("subjects").document(subjectId).update(
                mapOf(
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createQuizSheetWithSampleQuestionAdmin(
        subjectId: String,
        titleEn: String,
        titleBn: String,
        difficulty: String,
        accessType: String,
        priceBdt: Double,
        rewardBdt: Double,
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctOption: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val bankRef = db.collection("question_banks").document()
            val qRef = db.collection("questions").document()
            val sheetRef = db.collection("quiz_sheets").document()
            val cleanTitleEn = titleEn.trim().take(160)
            val cleanTitleBn = titleBn.trim().ifBlank { cleanTitleEn }.take(160)
            val sheetCode = "QZ${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
            val batch = db.batch()
            batch.set(
                bankRef,
                mapOf(
                    "subjectId" to subjectId,
                    "titleEn" to cleanTitleEn.take(150),
                    "titleBn" to cleanTitleBn.take(150),
                    "questionCount" to 1L,
                    "status" to "active",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                qRef,
                mapOf(
                    "subjectId" to subjectId,
                    "bankId" to bankRef.id,
                    "language" to "bilingual",
                    "questionTextEn" to questionText.trim(),
                    "questionTextBn" to questionText.trim(),
                    "optionAEn" to optionA.trim(),
                    "optionBEn" to optionB.trim(),
                    "optionCEn" to optionC.trim(),
                    "optionDEn" to optionD.trim(),
                    "optionABn" to optionA.trim(),
                    "optionBBn" to optionB.trim(),
                    "optionCBn" to optionC.trim(),
                    "optionDBn" to optionD.trim(),
                    "correctOption" to correctOption.trim().uppercase().takeIf { it in setOf("A", "B", "C", "D") }.orEmpty().ifBlank { "A" },
                    "difficulty" to difficulty.trim().lowercase().takeIf { it in setOf("easy", "medium", "hard") }.orEmpty().ifBlank { "medium" },
                    "marks" to 1.0,
                    "negativeMarks" to 0.0,
                    "status" to "approved",
                    "version" to 1L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                sheetRef,
                mapOf(
                    "subjectId" to subjectId,
                    "bankId" to bankRef.id,
                    "titleEn" to cleanTitleEn,
                    "titleBn" to cleanTitleBn,
                    "descriptionEn" to "Admin published exam ($sheetCode)",
                    "descriptionBn" to "অ্যাডমিন প্রকাশিত পরীক্ষা ($sheetCode)",
                    "questionCount" to 1L,
                    "durationSeconds" to 300L,
                    "marksPerQuestion" to 1.0,
                    "negativeMarks" to 0.0,
                    "passPercentage" to 40.0,
                    "attemptLimit" to 10L,
                    "answerPolicy" to "editable_until_submit",
                    "accessType" to if (accessType == "paid_pack") "paid_pack" else "free",
                    "priceBdt" to if (accessType == "paid_pack") priceBdt.coerceAtLeast(0.0) else 0.0,
                    "rewardBdt" to rewardBdt.coerceAtLeast(0.0),
                    "featured" to true,
                    "status" to "published",
                    "sheetCode" to sheetCode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(sheetCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleQuizSheetStatusAdmin(sheetId: String, nextStatus: String): Result<Unit> {
        return try {
            requireUserId()
            val allowed = nextStatus.takeIf { it in setOf("draft", "published", "scheduled", "closed", "archived") } ?: "published"
            db.collection("quiz_sheets").document(sheetId).update(
                mapOf(
                    "status" to allowed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendAdminSupportReply(ticket: SupportTicket, replyText: String, nextStatus: String = "in_progress"): Result<Unit> {
        val cleanText = replyText.trim().take(2000)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Reply text is required"))
        return try {
            val uid = requireUserId()
            val ticketRef = db.collection("support_tickets").document(ticket.id)
            val msgRef = ticketRef.collection("messages").document()
            val safeStatus = nextStatus.takeIf { it in setOf("open", "in_progress", "waiting", "resolved") } ?: "in_progress"
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "ticketId" to ticket.id,
                    "userId" to ticket.userId,
                    "senderId" to uid,
                    "senderRole" to "admin",
                    "text" to cleanText,
                    "internalNote" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                ticketRef,
                mapOf(
                    "status" to safeStatus,
                    "lastMessagePreview" to cleanText.take(280),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Push Notifications, FCM Devices, Sliders, Coupons, Benefits & Question Reports Admin ---

    fun observeAllNotificationsAdmin(): Flow<List<GlobalAnnouncement>> =
        db.collection("notifications")
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(GlobalAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { item ->
                        maxOf(item.scheduledAtMs, item.sentAtMs, item.createdAt?.toDate()?.time ?: 0L)
                    }
            }

    fun observeFcmInstallationsAdmin(): Flow<List<FcmInstallationItem>> =
        db.collection("fcm_installations")
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(FcmInstallationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }

    fun observeAllCouponsAdmin(): Flow<List<PublicCouponItem>> =
        db.collection("coupons")
            .snapshots()
            .map { snap ->
                snap.toObjects(PublicCouponItem::class.java)
                    .sortedBy { it.code }
            }

    fun observeAllBenefitsAdmin(): Flow<List<EducationalBenefit>> =
        db.collection("educational_benefits")
            .snapshots()
            .map { snap ->
                snap.toObjects(EducationalBenefit::class.java)
                    .sortedBy { it.pointsCost }
            }

    fun observeQuestionReportsAdmin(): Flow<List<QuestionReportItem>> =
        db.collection("question_reports")
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuestionReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun updateQuestionReportStatusAdmin(reportId: String, nextStatus: String): Result<Unit> = runCatching {
        requireUserId()
        val safeStatus = nextStatus.takeIf { it in setOf("open", "reviewed", "resolved") } ?: "resolved"
        db.collection("question_reports").document(reportId).update(
            mapOf(
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateBannerAdmin(
        bannerId: String,
        titleEn: String,
        titleBn: String,
        subtitleEn: String,
        subtitleBn: String,
        placement: String,
        order: Long,
        active: Boolean
    ): Result<Unit> = runCatching {
        requireUserId()
        val cleanTitleEn = titleEn.trim().take(120)
        require(cleanTitleEn.isNotEmpty()) { "Banner title cannot be empty" }
        db.collection("banners").document(bannerId).update(
            mapOf(
                "titleEn" to cleanTitleEn,
                "titleBn" to titleBn.trim().ifBlank { cleanTitleEn }.take(120),
                "subtitleEn" to subtitleEn.trim().take(300),
                "subtitleBn" to subtitleBn.trim().ifBlank { subtitleEn.trim() }.take(300),
                "placement" to if (placement == "auth") "auth" else "home",
                "order" to order,
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun toggleBannerActiveAdmin(bannerId: String, active: Boolean): Result<Unit> = runCatching {
        requireUserId()
        db.collection("banners").document(bannerId).update(
            mapOf(
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun createCouponAdmin(
        code: String,
        descriptionEn: String,
        descriptionBn: String,
        benefitType: String,
        targetSheetId: String,
        maxUses: Long
    ): Result<String> = runCatching {
        requireUserId()
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "").take(24)
        require(cleanCode.length >= 3) { "Coupon code must be at least 3 characters" }
        val docRef = db.collection("coupons").document(cleanCode)
        docRef.set(
            mapOf(
                "code" to cleanCode,
                "descriptionEn" to descriptionEn.trim().take(240),
                "descriptionBn" to descriptionBn.trim().ifBlank { descriptionEn.trim() }.take(240),
                "benefitType" to if (benefitType == "discount") "discount" else "pack_unlock",
                "targetSheetId" to targetSheetId.trim(),
                "maxUses" to maxUses.coerceAtLeast(0L),
                "usedCount" to 0L,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        cleanCode
    }

    suspend fun toggleCouponActiveAdmin(couponId: String, active: Boolean): Result<Unit> = runCatching {
        requireUserId()
        db.collection("coupons").document(couponId).update(
            mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun deleteCouponAdmin(couponId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("coupons").document(couponId).delete().await()
    }

    suspend fun createBenefitAdmin(
        titleEn: String,
        titleBn: String,
        descriptionEn: String,
        pointsCost: Long,
        targetSheetId: String
    ): Result<String> = runCatching {
        requireUserId()
        val cleanTitle = titleEn.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Benefit title cannot be empty" }
        val ref = db.collection("educational_benefits").document()
        ref.set(
            mapOf(
                "titleEn" to cleanTitle,
                "titleBn" to titleBn.trim().ifBlank { cleanTitle }.take(120),
                "descriptionEn" to descriptionEn.trim().take(300),
                "descriptionBn" to descriptionEn.trim().take(300),
                "pointsCost" to pointsCost.coerceAtLeast(0L),
                "targetSheetId" to targetSheetId.trim(),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    suspend fun toggleBenefitActiveAdmin(benefitId: String, active: Boolean): Result<Unit> = runCatching {
        requireUserId()
        db.collection("educational_benefits").document(benefitId).update(
            mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun deleteBenefitAdmin(benefitId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("educational_benefits").document(benefitId).delete().await()
    }

    suspend fun addQuestionToSheetBankAdmin(
        sheet: QuizSheet,
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctOption: String,
        difficulty: String = "medium"
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val qRef = db.collection("questions").document()
        val bankRef = db.collection("question_banks").document(sheet.bankId)
        val sheetRef = db.collection("quiz_sheets").document(sheet.id)
        val cleanCorrect = correctOption.trim().uppercase().takeIf { it in setOf("A", "B", "C", "D") } ?: "A"
        val cleanDiff = difficulty.trim().lowercase().takeIf { it in setOf("easy", "medium", "hard") } ?: "medium"
        val batch = db.batch()
        batch.set(
            qRef,
            mapOf(
                "subjectId" to sheet.subjectId,
                "bankId" to sheet.bankId,
                "language" to "bilingual",
                "questionTextEn" to questionText.trim(),
                "questionTextBn" to questionText.trim(),
                "optionAEn" to optionA.trim(),
                "optionBEn" to optionB.trim(),
                "optionCEn" to optionC.trim(),
                "optionDEn" to optionD.trim(),
                "optionABn" to optionA.trim(),
                "optionBBn" to optionB.trim(),
                "optionCBn" to optionC.trim(),
                "optionDBn" to optionD.trim(),
                "correctOption" to cleanCorrect,
                "difficulty" to cleanDiff,
                "marks" to sheet.marksPerQuestion.coerceAtLeast(1.0),
                "negativeMarks" to sheet.negativeMarks.coerceAtLeast(0.0),
                "status" to "approved",
                "version" to 1L,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            bankRef,
            mapOf(
                "questionCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            sheetRef,
            mapOf(
                "questionCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }

    suspend fun updateQuizSheetAdmin(
        sheetId: String,
        titleEn: String,
        titleBn: String,
        durationSeconds: Long,
        accessType: String,
        priceBdt: Double,
        rewardBdt: Double,
        delayedResultRelease: Boolean
    ): Result<Unit> = runCatching {
        requireUserId()
        val cleanTitleEn = titleEn.trim().take(160)
        require(cleanTitleEn.isNotEmpty()) { "Sheet title is required" }
        val cleanTitleBn = titleBn.trim().ifBlank { cleanTitleEn }.take(160)
        val safeAccess = if (accessType == "paid_pack") "paid_pack" else "free"
        db.collection("quiz_sheets").document(sheetId).update(
            mapOf(
                "titleEn" to cleanTitleEn,
                "titleBn" to cleanTitleBn,
                "durationSeconds" to durationSeconds.coerceIn(30L, 14400L),
                "accessType" to safeAccess,
                "priceBdt" to if (safeAccess == "paid_pack") priceBdt.coerceAtLeast(0.0) else 0.0,
                "rewardBdt" to rewardBdt.coerceAtLeast(0.0),
                "delayedResultRelease" to delayedResultRelease,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteQuizSheetAdmin(sheetId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("quiz_sheets").document(sheetId).delete().await()
    }

    fun observeDraftQuestionsAdmin(): Flow<List<AdminQuestionItem>> =
        db.collection("questions")
            .whereEqualTo("status", "draft")
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminQuestionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllSessionsAdmin(): Flow<List<QuizSession>> =
        db.collection("quiz_sessions")
            .whereEqualTo("status", "in_progress")
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.startedAt ?: Timestamp(0, 0) }
            }

    fun observePendingResultsAdmin(): Flow<List<QuizResult>> =
        db.collection("quiz_results")
            .whereEqualTo("published", false)
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAuditLogsAdmin(): Flow<List<AdminAuditLogItem>> =
        db.collection("admin_audit_logs")
            .limit(80)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminAuditLogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    // --- V8: Branding, Feature Flags, AI Settings, Saved Questions, Categories & Bank CRUD, Lookup & Diagnostics ---

    fun observeBrandingConfig(): Flow<BrandingConfig> =
        db.collection("app_config").document("branding")
            .snapshots()
            .map { snap ->
                snap.toObject(BrandingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: BrandingConfig()
            }
            .catch { emit(BrandingConfig()) }

    fun observeFeatureFlagsConfig(): Flow<FeatureFlagsConfig> =
        db.collection("app_config").document("feature_flags")
            .snapshots()
            .map { snap ->
                snap.toObject(FeatureFlagsConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: FeatureFlagsConfig()
            }
            .catch { emit(FeatureFlagsConfig()) }

    fun observeAiSettingsConfig(): Flow<AiSettingsConfig> =
        db.collection("app_config").document("ai_settings")
            .snapshots()
            .map { snap ->
                snap.toObject(AiSettingsConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AiSettingsConfig()
            }
            .catch { emit(AiSettingsConfig()) }

    fun observeSavedQuestions(userId: String): Flow<List<SavedQuestionItem>> =
        flow {
            if (userId.isBlank()) {
                emit(emptyList())
                return@flow
            }
            emitAll(
                db.collection("users").document(userId)
                    .collection("saved_questions")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(SavedQuestionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.savedAt ?: Timestamp(0, 0) }
                    }
            )
        }

    suspend fun toggleSavedQuestion(item: SavedQuestionItem, currentlySaved: Boolean): Result<Boolean> = runCatching {
        val uid = requireUserId()
        val cleanId = item.questionId.ifBlank { item.id }.trim()
        require(cleanId.isNotBlank()) { "Question ID required" }
        val docRef = db.collection("users").document(uid)
            .collection("saved_questions").document(cleanId)
        if (currentlySaved) {
            docRef.delete().await()
            false
        } else {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "questionId" to cleanId,
                    "resultId" to item.resultId,
                    "sheetId" to item.sheetId,
                    "sheetCode" to item.sheetCode,
                    "sheetTitleEn" to item.sheetTitleEn,
                    "sheetTitleBn" to item.sheetTitleBn,
                    "questionTextEn" to item.questionTextEn,
                    "questionTextBn" to item.questionTextBn,
                    "selectedOption" to item.selectedOption,
                    "correctOption" to item.correctOption,
                    "explanationEn" to item.explanationEn,
                    "explanationBn" to item.explanationBn,
                    "savedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            true
        }
    }

    suspend fun removeSavedQuestion(questionId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        db.collection("users").document(uid)
            .collection("saved_questions").document(questionId).delete().await()
    }

    fun observeAllCategoriesAdmin(): Flow<List<CategoryItem>> =
        db.collection("categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.order }
            }

    suspend fun saveCategoryAdmin(
        categoryId: String?,
        nameEn: String,
        nameBn: String,
        descriptionEn: String,
        descriptionBn: String,
        iconName: String,
        order: Long,
        archived: Boolean
    ): Result<String> = runCatching {
        requireUserId()
        val cleanEn = nameEn.trim().take(100)
        require(cleanEn.isNotEmpty()) { "Category name is required" }
        val cleanBn = nameBn.trim().ifBlank { cleanEn }.take(120)
        val ref = if (!categoryId.isNullOrBlank()) {
            db.collection("categories").document(categoryId)
        } else {
            db.collection("categories").document()
        }
        val data = mutableMapOf<String, Any>(
            "nameEn" to cleanEn,
            "nameBn" to cleanBn,
            "descriptionEn" to descriptionEn.trim().take(300),
            "descriptionBn" to descriptionBn.trim().ifBlank { descriptionEn.trim() }.take(300),
            "iconName" to iconName.trim().ifBlank { "category" }.take(40),
            "order" to order,
            "archived" to archived,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (categoryId.isNullOrBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
        }
        ref.set(data, SetOptions.merge()).await()
        ref.id
    }

    suspend fun loadQuestionsForBankAdmin(bankId: String): Result<List<AdminQuestionItem>> = runCatching {
        requireUserId()
        db.collection("questions")
            .whereEqualTo("bankId", bankId)
            .get()
            .await()
            .toObjects(AdminQuestionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
    }

    suspend fun saveQuestionAdmin(
        question: AdminQuestionItem,
        sheet: QuizSheet?
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val isNew = question.id.isBlank()
        val qRef = if (isNew) db.collection("questions").document() else db.collection("questions").document(question.id)
        val correct = question.correctOption.trim().uppercase().takeIf { it in setOf("A", "B", "C", "D") } ?: "A"
        val diff = question.difficulty.trim().lowercase().takeIf { it in setOf("easy", "medium", "hard") } ?: "medium"
        val safeStatus = question.status.trim().lowercase().takeIf { it in setOf("draft", "approved", "archived") } ?: "approved"
        val payload = mutableMapOf<String, Any>(
            "subjectId" to question.subjectId.ifBlank { sheet?.subjectId.orEmpty() },
            "bankId" to question.bankId.ifBlank { sheet?.bankId.orEmpty() },
            "topic" to question.topic.trim().take(100),
            "language" to "bilingual",
            "questionTextEn" to question.questionTextEn.trim(),
            "questionTextBn" to question.questionTextBn.trim().ifBlank { question.questionTextEn.trim() },
            "optionAEn" to question.optionAEn.trim(),
            "optionBEn" to question.optionBEn.trim(),
            "optionCEn" to question.optionCEn.trim(),
            "optionDEn" to question.optionDEn.trim(),
            "optionABn" to question.optionABn.trim().ifBlank { question.optionAEn.trim() },
            "optionBBn" to question.optionBBn.trim().ifBlank { question.optionBEn.trim() },
            "optionCBn" to question.optionCBn.trim().ifBlank { question.optionCEn.trim() },
            "optionDBn" to question.optionDBn.trim().ifBlank { question.optionDEn.trim() },
            "explanationEn" to question.explanationEn.trim(),
            "explanationBn" to question.explanationBn.trim().ifBlank { question.explanationEn.trim() },
            "correctOption" to correct,
            "difficulty" to diff,
            "marks" to question.marks.coerceAtLeast(0.5),
            "negativeMarks" to question.negativeMarks.coerceAtLeast(0.0),
            "qualityFlag" to question.qualityFlag.trim(),
            "reviewComment" to question.reviewComment.trim(),
            "sourceLabel" to question.sourceLabel.trim().ifBlank { "manual" },
            "status" to safeStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isNew) {
            payload["version"] = 1L
            payload["createdBy"] = uid
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        val batch = db.batch()
        batch.set(qRef, payload, SetOptions.merge())
        if (isNew && sheet != null) {
            if (sheet.bankId.isNotBlank()) {
                batch.update(
                    db.collection("question_banks").document(sheet.bankId),
                    mapOf("questionCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.update(
                db.collection("quiz_sheets").document(sheet.id),
                mapOf("questionCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        batch.commit().await()
        qRef.id
    }

    suspend fun bulkImportQuestionsAdmin(
        sheet: QuizSheet,
        rows: List<CsvImportQuestionRow>
    ): Result<Int> = runCatching {
        val uid = requireUserId()
        require(rows.isNotEmpty()) { "No valid questions parsed from CSV" }
        rows.chunked(200).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { row ->
                val qRef = db.collection("questions").document()
                val correct = row.correctOption.trim().uppercase().takeIf { it in setOf("A", "B", "C", "D") } ?: "A"
                val diff = row.difficulty.trim().lowercase().takeIf { it in setOf("easy", "medium", "hard") } ?: "medium"
                batch.set(
                    qRef,
                    mapOf(
                        "subjectId" to sheet.subjectId,
                        "bankId" to sheet.bankId,
                        "topic" to row.topic.trim(),
                        "language" to "bilingual",
                        "questionTextEn" to row.questionTextEn.trim(),
                        "questionTextBn" to row.questionTextBn.trim().ifBlank { row.questionTextEn.trim() },
                        "optionAEn" to row.optionAEn.trim(),
                        "optionBEn" to row.optionBEn.trim(),
                        "optionCEn" to row.optionCEn.trim(),
                        "optionDEn" to row.optionDEn.trim(),
                        "optionABn" to row.optionAEn.trim(),
                        "optionBBn" to row.optionBEn.trim(),
                        "optionCBn" to row.optionCEn.trim(),
                        "optionDBn" to row.optionDEn.trim(),
                        "explanationEn" to row.explanationEn.trim(),
                        "explanationBn" to row.explanationEn.trim(),
                        "correctOption" to correct,
                        "difficulty" to diff,
                        "marks" to sheet.marksPerQuestion.coerceAtLeast(1.0),
                        "negativeMarks" to sheet.negativeMarks.coerceAtLeast(0.0),
                        "sourceLabel" to "csv_import",
                        "status" to "approved",
                        "version" to 1L,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
        val updateBatch = db.batch()
        if (sheet.bankId.isNotBlank()) {
            updateBatch.update(
                db.collection("question_banks").document(sheet.bankId),
                mapOf("questionCount" to FieldValue.increment(rows.size.toLong()), "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        updateBatch.update(
            db.collection("quiz_sheets").document(sheet.id),
            mapOf("questionCount" to FieldValue.increment(rows.size.toLong()), "updatedAt" to FieldValue.serverTimestamp())
        )
        updateBatch.commit().await()
        rows.size
    }

    suspend fun updateQuizSheetExamRulesAdmin(
        sheetId: String,
        perQuestionSeconds: Long,
        autoAdvanceOnQuestionTimeout: Boolean,
        allowQuestionBackNav: Boolean,
        secureScreenEnabled: Boolean,
        watermarkEnabled: Boolean,
        allowReportDownload: Boolean,
        generationMode: String
    ): Result<Unit> = runCatching {
        requireUserId()
        val safeGen = if (generationMode in setOf("common", "personalized", "common_bank_randomized", "personalized_bank")) {
            generationMode
        } else {
            "common"
        }
        db.collection("quiz_sheets").document(sheetId).update(
            mapOf(
                "perQuestionSeconds" to perQuestionSeconds.coerceIn(0L, 600L),
                "autoAdvanceOnQuestionTimeout" to autoAdvanceOnQuestionTimeout,
                "allowQuestionBackNav" to allowQuestionBackNav,
                "secureScreenEnabled" to secureScreenEnabled,
                "watermarkEnabled" to watermarkEnabled,
                "allowReportDownload" to allowReportDownload,
                "generationMode" to safeGen,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun ensureQuestionDeadline(
        sessionId: String,
        questionIndex: Int,
        perQuestionSeconds: Long
    ): Result<Long> = runCatching {
        val uid = requireUserId()
        require(perQuestionSeconds > 0L) { "Per-question timer disabled" }
        val sessionRef = db.collection("quiz_sessions").document(sessionId)
        val idxKey = questionIndex.coerceAtLeast(0).toString()
        db.runTransaction { tx ->
            val snap = tx.get(sessionRef)
            val ownerId = snap.getString("userId").orEmpty()
            require(ownerId == uid) { "Session belongs to another user" }
            val status = snap.getString("status").orEmpty()
            require(status == "in_progress") { "Session is not in progress" }

            @Suppress("UNCHECKED_CAST")
            val existingDeadlines = snap.get("questionDeadlinesMs") as? Map<String, Any?>
            val existingVal = (existingDeadlines?.get(idxKey) as? Number)?.toLong()
            if (existingVal != null && existingVal > 0L) {
                return@runTransaction existingVal
            }

            val expiresAtMs = snap.getTimestamp("expiresAt")?.toDate()?.time ?: Long.MAX_VALUE
            val nowMs = System.currentTimeMillis()
            val candidateDeadline = nowMs + (perQuestionSeconds.coerceIn(5L, 600L) * 1000L)
            val effectiveDeadline = minOf(candidateDeadline, expiresAtMs)

            tx.update(
                sessionRef,
                mapOf(
                    "questionDeadlinesMs.$idxKey" to effectiveDeadline,
                    "currentQuestionIndex" to questionIndex.coerceAtLeast(0).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            effectiveDeadline
        }.await()
    }

    suspend fun updateCurrentQuestionIndex(sessionId: String, index: Int): Result<Unit> = runCatching {
        requireUserId()
        db.collection("quiz_sessions").document(sessionId).update(
            mapOf(
                "currentQuestionIndex" to index.coerceAtLeast(0).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    suspend fun saveAiSettingsAdmin(config: AiSettingsConfig): Result<Unit> = runCatching {
        requireUserId()
        db.collection("app_config").document("ai_settings").set(
            mapOf(
                "aiEnabled" to config.aiEnabled,
                "defaultModel" to config.defaultModel.trim().ifBlank { GeminiModelCatalog.DEFAULT_REST_MODEL },
                "liveModel" to config.liveModel.trim().ifBlank { GeminiModelCatalog.DEFAULT_LIVE_MODEL },
                "customPromptPrefix" to config.customPromptPrefix.trim().take(500),
                "defaultDifficulty" to config.defaultDifficulty.takeIf { it in setOf("easy", "medium", "hard") }.orEmpty().ifBlank { "medium" },
                "defaultLanguage" to config.defaultLanguage.takeIf { it in setOf("en", "bn", "bilingual") }.orEmpty().ifBlank { "bilingual" },
                "defaultMarks" to config.defaultMarks.coerceAtLeast(0.5),
                "requireExplanations" to config.requireExplanations,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    fun observeAllResultsAdmin(): Flow<List<QuizResult>> =
        db.collection("quiz_results")
            .limit(120)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllAssignmentsAdmin(): Flow<List<QuizAssignmentRecord>> =
        db.collection("quiz_assignments")
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizAssignmentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun runDiagnosticsCheck(): Result<List<DiagnosticCheckItem>> = runCatching {
        requireUserId()
        coroutineScope {
            val sheetsDef = async { db.collection("quiz_sheets").limit(100).get().await() }
            val brandingDef = async { db.collection("app_config").document("branding").get().await() }
            val flagsDef = async { db.collection("app_config").document("feature_flags").get().await() }
            val vapidDef = async { db.collection("app_config").document("push_settings").get().await() }

            val checks = mutableListOf<DiagnosticCheckItem>()
            val sheets = sheetsDef.await().toObjects(QuizSheet::class.java)
            val zeroQuestionSheets = sheets.filter { it.questionCount <= 0L && it.status == "published" }
            checks += DiagnosticCheckItem(
                id = "sheets_health",
                titleEn = "Published Sheets Integrity",
                titleBn = "প্রকাশিত শিটের অবস্থা",
                status = if (zeroQuestionSheets.isEmpty()) "ok" else "warning",
                detail = if (zeroQuestionSheets.isEmpty()) "${sheets.size} quiz sheets verified"
                else "${zeroQuestionSheets.size} published sheets have 0 questions"
            )
            val brandingSnap = brandingDef.await()
            checks += DiagnosticCheckItem(
                id = "branding_doc",
                titleEn = "Branding & Contact Config",
                titleBn = "ব্র্যান্ডিং ও যোগাযোগ কনফিগ",
                status = if (brandingSnap.exists()) "ok" else "warning",
                detail = if (brandingSnap.exists()) "Configured (${brandingSnap.getString("brandName") ?: "Online Quiz"})"
                else "Using default app branding; save in Branding & Flags tab"
            )
            val flagsSnap = flagsDef.await()
            checks += DiagnosticCheckItem(
                id = "flags_doc",
                titleEn = "Feature Flags & Version Gate",
                titleBn = "ফিচার ফ্ল্যাগ ও ভার্সন পলিসি",
                status = if (flagsSnap.exists()) "ok" else "warning",
                detail = if (flagsSnap.exists()) "Synced (minVersion=${flagsSnap.getLong("minVersionCode") ?: 1})"
                else "Default flags active; save to initialize feature_flags doc"
            )
            val vapidSnap = vapidDef.await()
            checks += DiagnosticCheckItem(
                id = "push_doc",
                titleEn = "Push & VAPID Configuration",
                titleBn = "পুশ ও VAPID কনফিগ",
                status = if (vapidSnap.exists()) "ok" else "warning",
                detail = if (vapidSnap.exists()) "Active push settings loaded" else "Using built-in VAPID certificate"
            )
            checks
        }
    }
}
