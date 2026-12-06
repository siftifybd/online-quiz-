package com.example.data.remote

import android.content.Context
import com.example.core.security.SecureApiKeyStore
import com.example.data.model.AdminGeneratedQuizResult
import com.example.data.model.AdminManagedUser
import com.example.data.model.AdminSolvedSingleQuestion
import com.example.data.model.BrandingConfig
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LoginSliderSettings
import com.example.data.model.QuestionGenConfig
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class CreatedSessionResult(
    val sessionId: String,
    val sheetCode: String
)

data class SubmittedQuizResult(
    val resultId: String,
    val score: Double,
    val totalMarks: Double
)

data class DepositSubmissionResult(
    val requestId: String,
    val status: String,
    val autoVerified: Boolean,
    val newBalance: Double,
    val amount: Double,
    val receiptId: String = "",
    val modeAtSubmission: String = "",
    val verificationSource: String = ""
)

data class WithdrawSubmissionResult(
    val requestId: String,
    val status: String,
    val amount: Double,
    val newBalance: Double,
    val accountMasked: String
)

/**
 * Pure Firebase Database (Firestore + Realtime Database) & direct Gemini WebSocket / REST repository.
 * Does NOT invoke Firebase Cloud Functions (`FirebaseFunctions`) anywhere at runtime.
 */
class FunctionsRepository(
    private val context: Context? = null
) {
    private val adminFallback by lazy { FirestoreAdminFallbackRepository(context = context) }
    private val quizAiFallback by lazy { FirestoreQuizAndAiFallbackRepository(context = context) }

    private fun namedFirestore(): FirebaseFirestore = FirestoreProvider.get(context)

    suspend fun createQuizSession(sheetId: String, sheetCode: String? = null): Result<CreatedSessionResult> =
        quizAiFallback.createQuizSession(sheetId, sheetCode)

    suspend fun saveQuizAnswer(
        sessionId: String,
        questionId: String,
        selectedOption: String,
        answerPolicy: String,
        questionIndex: Int = -1
    ): Result<Boolean> = quizAiFallback.saveQuizAnswer(
        sessionId = sessionId,
        questionId = questionId,
        selectedOption = selectedOption,
        answerPolicy = answerPolicy,
        questionIndex = questionIndex
    )

    suspend fun submitQuiz(sessionId: String, idempotencyKey: String): Result<SubmittedQuizResult> =
        quizAiFallback.submitQuiz(sessionId)

    suspend fun redeemCoupon(code: String): Result<String> =
        quizAiFallback.redeemCoupon(code)

    suspend fun exportUserData(): Result<String> =
        quizAiFallback.exportUserData()

    suspend fun requestAccountDeletion(): Result<String> =
        quizAiFallback.requestAccountDeletion()

    suspend fun redeemLearningBenefit(benefitId: String? = null, sheetId: String? = null): Result<Long> =
        quizAiFallback.redeemLearningBenefit(benefitId, sheetId)

    suspend fun getLeaderboard(
        sheetId: String? = null,
        limit: Int = 25,
        scope: String = "global",
        subjectId: String? = null
    ): Result<List<LeaderboardEntry>> =
        quizAiFallback.getLeaderboard(sheetId, limit, scope, subjectId)

    // --- Wallet, Deposit & Withdrawal (Direct Firestore + RTDB) ---

    suspend fun getWalletDashboard(): Result<Unit> =
        adminFallback.getWalletDashboard()

    suspend fun submitDepositRequest(
        provider: String,
        amount: Double,
        trxId: String,
        senderNumber: String = ""
    ): Result<DepositSubmissionResult> =
        adminFallback.submitDepositRequest(provider, amount, trxId, senderNumber)

    suspend fun saveWithdrawalPinAndAccount(
        provider: String,
        accountNumber: String,
        pin: String,
        currentPin: String = ""
    ): Result<String> =
        adminFallback.saveWithdrawalPinAndAccount(provider, accountNumber, pin, currentPin)

    suspend fun submitWithdrawalRequest(
        provider: String,
        accountNumber: String,
        amount: Double,
        pin: String
    ): Result<WithdrawSubmissionResult> =
        adminFallback.submitWithdrawalRequest(provider, accountNumber, amount, pin)

    suspend fun unlockQuizWithWallet(sheetId: String): Result<Double> =
        adminFallback.unlockQuizWithWallet(sheetId)

    // --- Admin Portal Operations (Direct Firestore + RTDB) ---

    suspend fun reviewDepositRequest(requestId: String, action: String, adminNote: String = ""): Result<Unit> =
        adminFallback.reviewDepositRequest(requestId, action, adminNote)

    suspend fun reviewWithdrawalRequest(requestId: String, action: String, adminNote: String = ""): Result<Unit> =
        adminFallback.reviewWithdrawalRequest(requestId, action, adminNote)

    suspend fun updateWalletConfig(
        walletEnabled: Boolean,
        autoVerifyEnabled: Boolean,
        minDeposit: Double,
        maxDeposit: Double,
        defaultDepositAmount: Double,
        minWithdraw: Double,
        maxWithdraw: Double,
        providerNumbers: Map<String, String>,
        depositMode: String? = null,
        methodEnabled: Map<String, Boolean>? = null
    ): Result<Unit> {
        val resolvedMode = (depositMode ?: if (autoVerifyEnabled) "auto" else "manual").trim().lowercase()
        val resolvedAuto = resolvedMode != "manual" && autoVerifyEnabled
        return adminFallback.updateWalletConfig(
            walletEnabled = walletEnabled,
            autoVerifyEnabled = resolvedAuto,
            minDeposit = minDeposit,
            maxDeposit = maxDeposit,
            defaultDepositAmount = defaultDepositAmount,
            minWithdraw = minWithdraw,
            maxWithdraw = maxWithdraw,
            providerNumbers = providerNumbers,
            depositMode = if (resolvedAuto) "auto" else "manual",
            methodEnabled = methodEnabled
        )
    }

    suspend fun addAutoPaymentRecord(
        provider: String,
        trxId: String,
        amount: Double,
        senderNumber: String = ""
    ): Result<Unit> =
        adminFallback.addAutoPaymentRecord(provider, trxId, amount, senderNumber)

    suspend fun addAdminByEmail(email: String, role: String = "admin", active: Boolean = true): Result<String> =
        adminFallback.grantOrRevokeAdmin(email, role, active)

    suspend fun configureFirebaseBackup(connected: Boolean, schedule: String = "daily"): Result<Unit> =
        adminFallback.configureFirebaseBackup(connected, schedule)

    suspend fun runFirebaseBackupSync(): Result<String> =
        adminFallback.runFirebaseBackupSync()

    suspend fun uploadPublicBannerImage(base64Image: String, name: String = "banner"): Result<String> =
        quizAiFallback.uploadPublicBannerImage(base64Image, name)

    suspend fun uploadUserAvatarImageBB(base64Image: String): Result<String> =
        quizAiFallback.uploadUserAvatarImageBB(base64Image)

    suspend fun testGeminiConnection(
        apiKey: String? = null,
        modelName: String = "gemini-2.5-flash",
        liveModel: String = "gemini-2.0-flash-live-001"
    ): Result<String> {
        val localKey = apiKey?.trim()?.takeIf { it.isNotBlank() } ?: SecureApiKeyStore.getKey(context, "gemini")
        return quizAiFallback.testGeminiConnection(localKey, modelName, liveModel)
    }

    suspend fun testImageBBConnection(apiKey: String? = null): Result<String> =
        quizAiFallback.testImageBBConnection(apiKey)

    suspend fun saveLoginSliderSettings(settings: LoginSliderSettings): Result<Unit> =
        adminFallback.saveLoginSliderSettings(settings)

    suspend fun removeIntegrationSecret(provider: String): Result<Unit> =
        quizAiFallback.removeIntegrationSecret(provider)

    suspend fun persistGeminiDiagnostics(snapshot: GeminiDiagnosticsSnapshot): Result<Unit> =
        quizAiFallback.persistGeminiDiagnostics(snapshot)

    suspend fun adminGenerateAndSolveQuiz(
        topic: String,
        subjectTitle: String = "",
        difficulty: String = "medium",
        language: String = "bilingual",
        questionCount: Int = 5,
        accessType: String = "free",
        priceBdt: Double = 0.0,
        rewardBdt: Double = 0.0,
        publishNow: Boolean = true,
        modelName: String = "gemini-2.5-flash",
        liveModelName: String = "gemini-2.0-flash-live-001",
        systemPrefix: String = "",
        defaultMarks: Double = 1.0,
        requireExplanations: Boolean = true,
        questionConfig: QuestionGenConfig? = null
    ): Result<AdminGeneratedQuizResult> = quizAiFallback.adminGenerateAndSolveQuiz(
        topic = topic,
        subjectTitle = subjectTitle,
        difficulty = difficulty,
        language = language,
        questionCount = questionCount,
        accessType = accessType,
        priceBdt = priceBdt,
        rewardBdt = rewardBdt,
        publishNow = publishNow,
        modelName = modelName,
        liveModelName = liveModelName,
        systemPrefix = systemPrefix,
        defaultMarks = defaultMarks,
        requireExplanations = requireExplanations,
        questionConfig = questionConfig
    )

    suspend fun adminSolveQuestionWithGemini(
        questionText: String,
        optionA: String = "",
        optionB: String = "",
        optionC: String = "",
        optionD: String = "",
        modelName: String = "gemini-2.5-flash",
        liveModelName: String = "gemini-2.0-flash-live-001",
        systemPrefix: String = ""
    ): Result<AdminSolvedSingleQuestion> = quizAiFallback.adminSolveQuestionWithGemini(
        questionText = questionText,
        optionA = optionA,
        optionB = optionB,
        optionC = optionC,
        optionD = optionD,
        modelName = modelName,
        liveModelName = liveModelName,
        systemPrefix = systemPrefix
    )

    suspend fun explainQuestionWithGemini(
        questionText: String,
        selectedOption: String?,
        correctOption: String,
        existingExplanation: String,
        languageCode: String,
        modelName: String = "gemini-2.5-flash",
        liveModelName: String = "gemini-2.0-flash-live-001",
        systemPrefix: String = ""
    ): Result<GeminiGenerationOutput> = quizAiFallback.explainQuestionWithGemini(
        questionText = questionText,
        selectedOption = selectedOption,
        correctOption = correctOption,
        existingExplanation = existingExplanation,
        languageCode = languageCode,
        modelName = modelName,
        liveModelName = liveModelName,
        systemPrefix = systemPrefix
    )

    suspend fun syncMyAdminClaims(): Result<Boolean> =
        adminFallback.syncMyAdminClaims()

    suspend fun addAdminByUid(targetUid: String, role: String = "admin", active: Boolean = true): Result<String> =
        adminFallback.grantOrRevokeAdmin(targetUid, role, active)

    suspend fun adminListUsers(): Result<List<AdminManagedUser>> =
        adminFallback.adminListUsers()

    suspend fun adminSetUserStatus(targetUid: String, banned: Boolean): Result<String> =
        adminFallback.adminSetUserStatus(targetUid, banned)

    suspend fun adminDeleteUser(targetUid: String): Result<Unit> =
        adminFallback.adminDeleteUser(targetUid)

    suspend fun adminUpdatePublicSettings(
        walletEnabled: Boolean,
        sliderEnabled: Boolean,
        leaderboardEnabled: Boolean,
        maintenanceMode: Boolean,
        showWalletShortcut: Boolean
    ): Result<Unit> = adminFallback.adminUpdatePublicSettings(
        walletEnabled = walletEnabled,
        sliderEnabled = sliderEnabled,
        leaderboardEnabled = leaderboardEnabled,
        maintenanceMode = maintenanceMode,
        showWalletShortcut = showWalletShortcut
    )

    suspend fun publishInAppNotice(
        titleEn: String,
        titleBn: String,
        bodyEn: String,
        bodyBn: String
    ): Result<Int> = adminFallback.publishInAppNotice(titleEn, titleBn, bodyEn, bodyBn)

    suspend fun publishOrScheduleNotice(
        titleEn: String,
        titleBn: String,
        bodyEn: String,
        bodyBn: String,
        category: String = "announcements",
        deepLink: String = "",
        scheduledAtMs: Long = 0L,
        targetAudience: String = "all",
        targetUserId: String = ""
    ): Result<GlobalAnnouncement> = adminFallback.publishOrScheduleNotification(
        titleEn = titleEn,
        titleBn = titleBn,
        bodyEn = bodyEn,
        bodyBn = bodyBn,
        category = category,
        deepLink = deepLink,
        scheduledAtMs = scheduledAtMs,
        targetAudience = targetAudience,
        targetUserId = targetUserId
    )

    suspend fun editNotice(
        notificationId: String,
        titleEn: String,
        titleBn: String,
        bodyEn: String,
        bodyBn: String,
        category: String = "announcements",
        deepLink: String = "",
        scheduledAtMs: Long = 0L,
        forceSendNow: Boolean = false,
        targetAudience: String? = null,
        targetUserId: String? = null,
        resendPush: Boolean = false
    ): Result<GlobalAnnouncement> = adminFallback.editNotification(
        notificationId = notificationId,
        titleEn = titleEn,
        titleBn = titleBn,
        bodyEn = bodyEn,
        bodyBn = bodyBn,
        category = category,
        deepLink = deepLink,
        scheduledAtMs = scheduledAtMs,
        forceSendNow = forceSendNow,
        targetAudience = targetAudience,
        targetUserId = targetUserId,
        resendPush = resendPush
    )

    suspend fun deleteNotice(notificationId: String): Result<Unit> =
        adminFallback.deleteNotification(notificationId)

    suspend fun dispatchDueScheduledNotices(): Result<List<GlobalAnnouncement>> =
        adminFallback.dispatchDueScheduledNotifications()

    suspend fun savePushConfig(
        webPushVapidKey: String,
        pushEnabled: Boolean,
        autoDispatchScheduled: Boolean
    ): Result<Unit> = adminFallback.savePushConfig(
        webPushVapidKey = webPushVapidKey,
        pushEnabled = pushEnabled,
        autoDispatchScheduled = autoDispatchScheduled
    )

    suspend fun approveQuestionDraft(questionId: String, status: String): Result<Unit> = runCatching {
        val safeStatus = if (status == "approved") "approved" else "archived"
        namedFirestore().collection("questions").document(questionId).update(
            mapOf(
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    suspend fun publishQuizResult(resultId: String): Result<Unit> = runCatching {
        namedFirestore().collection("quiz_results").document(resultId).update(
            mapOf(
                "published" to true,
                "answersReleased" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    suspend fun finalizeExpiredQuiz(sessionId: String, forceClose: Boolean = true): Result<Unit> = runCatching {
        namedFirestore().collection("quiz_sessions").document(sessionId).update(
            mapOf(
                "status" to "expired",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    suspend fun saveBrandingConfig(branding: BrandingConfig): Result<Unit> =
        adminFallback.saveBrandingConfig(branding)

    suspend fun saveFeatureFlagsConfig(flags: FeatureFlagsConfig): Result<Unit> =
        adminFallback.saveFeatureFlagsConfig(flags)

    suspend fun moderateLeaderboardResult(
        resultId: String,
        suspended: Boolean,
        reason: String = ""
    ): Result<Unit> = adminFallback.moderateLeaderboardResult(resultId, suspended, reason)
}
