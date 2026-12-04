package com.example.data.remote

import android.content.Context
import com.example.core.security.SecureApiKeyStore
import com.example.data.model.AdminGeneratedQuizResult
import com.example.data.model.AdminManagedUser
import com.example.data.model.AdminSolvedQuestionItem
import com.example.data.model.AdminSolvedSingleQuestion
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.LeaderboardEntry
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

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
    val amount: Double
)

data class WithdrawSubmissionResult(
    val requestId: String,
    val status: String,
    val amount: Double,
    val newBalance: Double,
    val accountMasked: String
)

class FunctionsRepository(
    private val context: Context? = null,
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("asia-southeast1")
) {
    private val adminFallback by lazy { FirestoreAdminFallbackRepository(context = context) }
    private val quizAiFallback by lazy { FirestoreQuizAndAiFallbackRepository(context = context) }

    private suspend inline fun <T> callWithFallback(
        callableName: String,
        payload: Map<String, Any>,
        crossinline mapSuccess: (Map<*, *>) -> T,
        crossinline fallback: suspend () -> Result<T>
    ): Result<T> {
        return try {
            val result = functions.getHttpsCallable(callableName).call(payload).await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(mapSuccess(map))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isFunctionNotDeployed(e)) {
                fallback()
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun createQuizSession(sheetId: String, sheetCode: String? = null): Result<CreatedSessionResult> {
        val payload = hashMapOf<String, Any>(
            "sheetId" to sheetId,
            "idempotencyKey" to UUID.randomUUID().toString()
        )
        if (!sheetCode.isNullOrBlank()) payload["sheetCode"] = sheetCode.trim()
        return callWithFallback(
            callableName = "createQuizSession",
            payload = payload,
            mapSuccess = { map ->
                val sessionId = map["sessionId"] as? String ?: error("Missing sessionId from server")
                val code = map["sheetCode"] as? String ?: (sheetCode ?: "")
                CreatedSessionResult(sessionId = sessionId, sheetCode = code)
            },
            fallback = { quizAiFallback.createQuizSession(sheetId, sheetCode) }
        )
    }

    suspend fun saveQuizAnswer(
        sessionId: String,
        questionId: String,
        selectedOption: String,
        answerPolicy: String
    ): Result<Boolean> {
        val callableName = if (answerPolicy == "editable_until_submit") "updateEditableAnswer" else "saveFirstAnswer"
        return callWithFallback(
            callableName = callableName,
            payload = mapOf(
                "sessionId" to sessionId,
                "questionId" to questionId,
                "selectedOption" to selectedOption
            ),
            mapSuccess = { map -> map["locked"] as? Boolean ?: (answerPolicy != "editable_until_submit") },
            fallback = { quizAiFallback.saveQuizAnswer(sessionId, questionId, selectedOption, answerPolicy) }
        )
    }

    suspend fun submitQuiz(sessionId: String, idempotencyKey: String): Result<SubmittedQuizResult> {
        return callWithFallback(
            callableName = "submitQuiz",
            payload = mapOf("sessionId" to sessionId, "idempotencyKey" to idempotencyKey),
            mapSuccess = { map ->
                SubmittedQuizResult(
                    resultId = map["resultId"] as? String ?: error("Missing resultId"),
                    score = (map["score"] as? Number)?.toDouble() ?: 0.0,
                    totalMarks = (map["totalMarks"] as? Number)?.toDouble() ?: 0.0
                )
            },
            fallback = { quizAiFallback.submitQuiz(sessionId) }
        )
    }

    suspend fun redeemCoupon(code: String): Result<String> {
        return callWithFallback(
            callableName = "redeemCoupon",
            payload = mapOf("code" to code.trim().uppercase()),
            mapSuccess = { map -> map["message"] as? String ?: "Coupon redeemed" },
            fallback = { quizAiFallback.redeemCoupon(code) }
        )
    }

    suspend fun exportUserData(): Result<String> {
        return callWithFallback(
            callableName = "exportUserData",
            payload = emptyMap(),
            mapSuccess = { map -> map["summary"] as? String ?: "Data export prepared" },
            fallback = { quizAiFallback.exportUserData() }
        )
    }

    suspend fun requestAccountDeletion(): Result<String> {
        return callWithFallback(
            callableName = "requestAccountDeletion",
            payload = emptyMap(),
            mapSuccess = { map -> map["message"] as? String ?: "Deletion request submitted" },
            fallback = { quizAiFallback.requestAccountDeletion() }
        )
    }

    suspend fun redeemLearningBenefit(benefitId: String? = null, sheetId: String? = null): Result<Long> {
        val payload = hashMapOf<String, Any>()
        if (!benefitId.isNullOrBlank()) payload["benefitId"] = benefitId
        if (!sheetId.isNullOrBlank()) payload["sheetId"] = sheetId
        return callWithFallback(
            callableName = "redeemLearningBenefit",
            payload = payload,
            mapSuccess = { map -> (map["availablePoints"] as? Number)?.toLong() ?: 0L },
            fallback = { quizAiFallback.redeemLearningBenefit(benefitId, sheetId) }
        )
    }

    suspend fun getLeaderboard(sheetId: String? = null, limit: Int = 25): Result<List<LeaderboardEntry>> {
        val payload = hashMapOf<String, Any>("limit" to limit.coerceIn(1, 50))
        if (!sheetId.isNullOrBlank()) payload["sheetId"] = sheetId
        return callWithFallback(
            callableName = "getLeaderboard",
            payload = payload,
            mapSuccess = { map ->
                val enabled = map["enabled"] as? Boolean ?: true
                if (!enabled) return@callWithFallback emptyList()
                val rawList = map["entries"] as? List<*> ?: emptyList<Any>()
                rawList.mapNotNull { item ->
                    val row = item as? Map<*, *> ?: return@mapNotNull null
                    LeaderboardEntry(
                        rank = (row["rank"] as? Number)?.toInt() ?: 0,
                        maskedName = row["maskedName"] as? String ?: "Student",
                        isCurrentUser = row["isCurrentUser"] as? Boolean ?: false,
                        sheetId = row["sheetId"] as? String,
                        titleEn = row["titleEn"] as? String ?: "",
                        titleBn = row["titleBn"] as? String ?: "",
                        bestPercentage = (row["bestPercentage"] as? Number)?.toDouble() ?: 0.0,
                        avgAccuracy = (row["avgAccuracy"] as? Number)?.toDouble() ?: 0.0,
                        bestScore = (row["bestScore"] as? Number)?.toDouble() ?: 0.0,
                        totalMarks = (row["totalMarks"] as? Number)?.toDouble() ?: 0.0,
                        attemptsCount = (row["attemptsCount"] as? Number)?.toInt() ?: 0,
                        bestTimeSeconds = (row["bestTimeSeconds"] as? Number)?.toLong() ?: 0L
                    )
                }
            },
            fallback = { quizAiFallback.getLeaderboard(sheetId, limit) }
        )
    }

    // --- Wallet, Deposit & Withdrawal Callables ---

    suspend fun getWalletDashboard(): Result<Unit> =
        callWithFallback("getWalletDashboard", emptyMap(), { Unit }, { adminFallback.getWalletDashboard() })

    suspend fun submitDepositRequest(
        provider: String,
        amount: Double,
        trxId: String,
        senderNumber: String = ""
    ): Result<DepositSubmissionResult> {
        return callWithFallback(
            callableName = "submitDepositRequest",
            payload = mapOf(
                "provider" to provider.trim().lowercase(),
                "amount" to amount,
                "trxId" to trxId.trim().uppercase(),
                "senderNumber" to senderNumber.trim()
            ),
            mapSuccess = { map ->
                DepositSubmissionResult(
                    requestId = map["requestId"] as? String ?: "",
                    status = map["status"] as? String ?: "pending",
                    autoVerified = map["autoVerified"] as? Boolean ?: false,
                    newBalance = (map["newBalance"] as? Number)?.toDouble() ?: 0.0,
                    amount = (map["amount"] as? Number)?.toDouble() ?: amount
                )
            },
            fallback = { adminFallback.submitDepositRequest(provider, amount, trxId, senderNumber) }
        )
    }

    suspend fun saveWithdrawalPinAndAccount(
        provider: String,
        accountNumber: String,
        pin: String,
        currentPin: String = ""
    ): Result<String> {
        val payload = hashMapOf<String, Any>(
            "provider" to provider.trim().lowercase(),
            "accountNumber" to accountNumber.trim(),
            "pin" to pin.trim()
        )
        if (currentPin.isNotBlank()) payload["currentPin"] = currentPin.trim()
        return callWithFallback(
            callableName = "saveWithdrawalPinAndAccount",
            payload = payload,
            mapSuccess = { map -> map["savedAccountMasked"] as? String ?: accountNumber.trim() },
            fallback = { adminFallback.saveWithdrawalPinAndAccount(provider, accountNumber, pin, currentPin) }
        )
    }

    suspend fun submitWithdrawalRequest(
        provider: String,
        accountNumber: String,
        amount: Double,
        pin: String
    ): Result<WithdrawSubmissionResult> {
        return callWithFallback(
            callableName = "submitWithdrawalRequest",
            payload = mapOf(
                "provider" to provider.trim().lowercase(),
                "accountNumber" to accountNumber.trim(),
                "amount" to amount,
                "pin" to pin.trim()
            ),
            mapSuccess = { map ->
                WithdrawSubmissionResult(
                    requestId = map["requestId"] as? String ?: "",
                    status = map["status"] as? String ?: "pending",
                    amount = (map["amount"] as? Number)?.toDouble() ?: amount,
                    newBalance = (map["newBalance"] as? Number)?.toDouble() ?: 0.0,
                    accountMasked = map["accountMasked"] as? String ?: accountNumber.trim()
                )
            },
            fallback = { adminFallback.submitWithdrawalRequest(provider, accountNumber, amount, pin) }
        )
    }

    suspend fun unlockQuizWithWallet(sheetId: String): Result<Double> {
        return callWithFallback(
            callableName = "unlockQuizWithWallet",
            payload = mapOf("sheetId" to sheetId),
            mapSuccess = { map -> (map["newBalance"] as? Number)?.toDouble() ?: 0.0 },
            fallback = { adminFallback.unlockQuizWithWallet(sheetId) }
        )
    }

    // --- Admin Portal Callables ---

    suspend fun reviewDepositRequest(requestId: String, action: String, adminNote: String = ""): Result<Unit> =
        callWithFallback(
            callableName = "reviewDepositRequest",
            payload = mapOf("requestId" to requestId, "action" to action, "adminNote" to adminNote),
            mapSuccess = { Unit },
            fallback = { adminFallback.reviewDepositRequest(requestId, action, adminNote) }
        )

    suspend fun reviewWithdrawalRequest(requestId: String, action: String, adminNote: String = ""): Result<Unit> =
        callWithFallback(
            callableName = "reviewWithdrawalRequest",
            payload = mapOf("requestId" to requestId, "action" to action, "adminNote" to adminNote),
            mapSuccess = { Unit },
            fallback = { adminFallback.reviewWithdrawalRequest(requestId, action, adminNote) }
        )

    suspend fun updateWalletConfig(
        walletEnabled: Boolean,
        autoVerifyEnabled: Boolean,
        minDeposit: Double,
        maxDeposit: Double,
        defaultDepositAmount: Double,
        minWithdraw: Double,
        maxWithdraw: Double,
        providerNumbers: Map<String, String>
    ): Result<Unit> = callWithFallback(
        callableName = "updateWalletConfig",
        payload = mapOf(
            "walletEnabled" to walletEnabled,
            "autoVerifyEnabled" to autoVerifyEnabled,
            "minDeposit" to minDeposit,
            "maxDeposit" to maxDeposit,
            "defaultDepositAmount" to defaultDepositAmount,
            "minWithdraw" to minWithdraw,
            "maxWithdraw" to maxWithdraw,
            "providerNumbers" to providerNumbers
        ),
        mapSuccess = { Unit },
        fallback = {
            adminFallback.updateWalletConfig(
                walletEnabled, autoVerifyEnabled, minDeposit, maxDeposit,
                defaultDepositAmount, minWithdraw, maxWithdraw, providerNumbers
            )
        }
    )

    suspend fun addAutoPaymentRecord(
        provider: String,
        trxId: String,
        amount: Double,
        senderNumber: String = ""
    ): Result<Unit> = callWithFallback(
        callableName = "addAutoPaymentRecord",
        payload = mapOf(
            "provider" to provider.trim().lowercase(),
            "trxId" to trxId.trim().uppercase(),
            "amount" to amount,
            "senderNumber" to senderNumber.trim()
        ),
        mapSuccess = { Unit },
        fallback = { adminFallback.addAutoPaymentRecord(provider, trxId, amount, senderNumber) }
    )

    suspend fun addAdminByEmail(email: String, role: String = "admin", active: Boolean = true): Result<String> {
        return callWithFallback(
            callableName = "addAdminByEmail",
            payload = mapOf("email" to email.trim().lowercase(), "role" to role, "active" to active),
            mapSuccess = { map -> map["email"] as? String ?: email.trim() },
            fallback = { adminFallback.grantOrRevokeAdmin(email, role, active) }
        )
    }

    suspend fun configureFirebaseBackup(connected: Boolean, schedule: String = "daily"): Result<Unit> =
        callWithFallback(
            callableName = "configureFirebaseBackup",
            payload = mapOf("connected" to connected, "schedule" to schedule),
            mapSuccess = { Unit },
            fallback = { adminFallback.configureFirebaseBackup(connected, schedule) }
        )

    suspend fun runFirebaseBackupSync(): Result<String> =
        callWithFallback(
            callableName = "runFirebaseBackupSync",
            payload = emptyMap(),
            mapSuccess = { map -> map["backupId"] as? String ?: "synced" },
            fallback = { adminFallback.runFirebaseBackupSync() }
        )

    suspend fun uploadPublicBannerImage(base64Image: String, name: String = "banner"): Result<String> =
        callWithFallback(
            callableName = "uploadPublicBannerImage",
            payload = mapOf("base64Image" to base64Image, "name" to name),
            mapSuccess = { map -> map["url"] as? String ?: error("ImgBB did not return a URL") },
            fallback = { quizAiFallback.uploadPublicBannerImage(base64Image, name) }
        )

    suspend fun uploadUserAvatarImageBB(base64Image: String): Result<String> =
        callWithFallback(
            callableName = "uploadUserAvatarImageBB",
            payload = mapOf("base64Image" to base64Image),
            mapSuccess = { map -> map["url"] as? String ?: error("ImgBB did not return an avatar URL") },
            fallback = { quizAiFallback.uploadUserAvatarImageBB(base64Image) }
        )

    suspend fun testGeminiConnection(apiKey: String? = null, modelName: String = "gemini-2.5-flash"): Result<String> {
        val payload = hashMapOf<String, Any>("modelName" to modelName)
        if (!apiKey.isNullOrBlank()) payload["apiKey"] = apiKey.trim()
        return callWithFallback(
            callableName = "testGeminiConnection",
            payload = payload,
            mapSuccess = { map ->
                if (!apiKey.isNullOrBlank()) SecureApiKeyStore.saveKey(context, "gemini", apiKey.trim())
                map["status"] as? String ?: "connected"
            },
            fallback = { quizAiFallback.testGeminiConnection(apiKey, modelName) }
        )
    }

    suspend fun testImageBBConnection(apiKey: String? = null): Result<String> {
        val payload = hashMapOf<String, Any>()
        if (!apiKey.isNullOrBlank()) payload["apiKey"] = apiKey.trim()
        return callWithFallback(
            callableName = "testImageBBConnection",
            payload = payload,
            mapSuccess = { map ->
                if (!apiKey.isNullOrBlank()) SecureApiKeyStore.saveKey(context, "imagebb", apiKey.trim())
                map["status"] as? String ?: "connected"
            },
            fallback = { quizAiFallback.testImageBBConnection(apiKey) }
        )
    }

    suspend fun removeIntegrationSecret(provider: String): Result<Unit> =
        callWithFallback(
            callableName = "removeIntegrationSecret",
            payload = mapOf("provider" to provider),
            mapSuccess = {
                SecureApiKeyStore.removeKey(context, provider)
                Unit
            },
            fallback = { quizAiFallback.removeIntegrationSecret(provider) }
        )

    suspend fun adminGenerateAndSolveQuiz(
        topic: String,
        subjectTitle: String = "",
        difficulty: String = "medium",
        language: String = "bilingual",
        questionCount: Int = 5,
        accessType: String = "free",
        priceBdt: Double = 0.0,
        rewardBdt: Double = 0.0,
        publishNow: Boolean = true
    ): Result<AdminGeneratedQuizResult> {
        val payload = hashMapOf<String, Any>(
            "topic" to topic.trim(),
            "subjectTitle" to subjectTitle.trim(),
            "difficulty" to difficulty.trim().lowercase(),
            "language" to language.trim().lowercase(),
            "questionCount" to questionCount.coerceIn(2, 15),
            "accessType" to accessType,
            "priceBdt" to priceBdt,
            "rewardBdt" to rewardBdt,
            "publishNow" to publishNow
        )
        return callWithFallback(
            callableName = "adminGenerateAndSolveQuiz",
            payload = payload,
            mapSuccess = { map ->
                val rawQuestions = map["solvedQuestions"] as? List<*> ?: emptyList<Any>()
                val solved = rawQuestions.mapNotNull { row ->
                    val item = row as? Map<*, *> ?: return@mapNotNull null
                    AdminSolvedQuestionItem(
                        number = (item["number"] as? Number)?.toInt() ?: 0,
                        id = item["id"] as? String ?: "",
                        questionTextEn = item["questionTextEn"] as? String ?: "",
                        questionTextBn = item["questionTextBn"] as? String ?: "",
                        optionAEn = item["optionAEn"] as? String ?: "",
                        optionBEn = item["optionBEn"] as? String ?: "",
                        optionCEn = item["optionCEn"] as? String ?: "",
                        optionDEn = item["optionDEn"] as? String ?: "",
                        correctOption = item["correctOption"] as? String ?: "",
                        explanationEn = item["explanationEn"] as? String ?: "",
                        explanationBn = item["explanationBn"] as? String ?: ""
                    )
                }
                AdminGeneratedQuizResult(
                    sheetId = map["sheetId"] as? String ?: "",
                    sheetCode = map["sheetCode"] as? String ?: "",
                    subjectId = map["subjectId"] as? String ?: "",
                    bankId = map["bankId"] as? String ?: "",
                    title = map["title"] as? String ?: topic.trim(),
                    status = map["status"] as? String ?: if (publishNow) "published" else "draft",
                    questionCount = (map["questionCount"] as? Number)?.toInt() ?: solved.size,
                    solvedQuestions = solved
                )
            },
            fallback = {
                quizAiFallback.adminGenerateAndSolveQuiz(
                    topic, subjectTitle, difficulty, language, questionCount,
                    accessType, priceBdt, rewardBdt, publishNow
                )
            }
        )
    }

    suspend fun adminSolveQuestionWithGemini(
        questionText: String,
        optionA: String = "",
        optionB: String = "",
        optionC: String = "",
        optionD: String = ""
    ): Result<AdminSolvedSingleQuestion> {
        val payload = hashMapOf<String, Any>(
            "questionText" to questionText.trim(),
            "optionA" to optionA.trim(),
            "optionB" to optionB.trim(),
            "optionC" to optionC.trim(),
            "optionD" to optionD.trim()
        )
        return callWithFallback(
            callableName = "adminSolveQuestionWithGemini",
            payload = payload,
            mapSuccess = { map ->
                AdminSolvedSingleQuestion(
                    correctOption = map["correctOption"] as? String ?: "N/A",
                    answerText = map["answerText"] as? String ?: "",
                    explanationEn = map["explanationEn"] as? String ?: "",
                    explanationBn = map["explanationBn"] as? String ?: ""
                )
            },
            fallback = {
                quizAiFallback.adminSolveQuestionWithGemini(questionText, optionA, optionB, optionC, optionD)
            }
        )
    }

    suspend fun syncMyAdminClaims(): Result<Boolean> =
        callWithFallback(
            callableName = "syncMyAdminClaims",
            payload = emptyMap(),
            mapSuccess = { map -> map["isAdminPanelRole"] as? Boolean ?: (map["isAdmin"] as? Boolean ?: false) },
            fallback = { adminFallback.syncMyAdminClaims() }
        )

    suspend fun addAdminByUid(targetUid: String, role: String = "admin", active: Boolean = true): Result<String> =
        callWithFallback(
            callableName = "addAdminByUid",
            payload = mapOf("targetUid" to targetUid.trim(), "role" to role, "active" to active),
            mapSuccess = { map -> (map["email"] as? String)?.takeIf { it.isNotBlank() } ?: targetUid.trim() },
            fallback = { adminFallback.grantOrRevokeAdmin(targetUid, role, active) }
        )

    suspend fun adminListUsers(): Result<List<AdminManagedUser>> =
        callWithFallback(
            callableName = "adminListUsers",
            payload = emptyMap(),
            mapSuccess = { map ->
                val rawUsers = map["users"] as? List<*> ?: emptyList<Any>()
                rawUsers.mapNotNull { row ->
                    val item = row as? Map<*, *> ?: return@mapNotNull null
                    AdminManagedUser(
                        uid = item["uid"] as? String ?: "",
                        email = item["email"] as? String ?: "",
                        displayName = item["displayName"] as? String ?: "Student",
                        photoUrl = item["photoUrl"] as? String ?: "",
                        role = item["role"] as? String ?: "user",
                        status = item["status"] as? String ?: "active",
                        emailVerified = item["emailVerified"] as? Boolean ?: false,
                        disabled = item["disabled"] as? Boolean ?: false,
                        createdAtMs = (item["createdAtMs"] as? Number)?.toLong() ?: 0L
                    )
                }
            },
            fallback = { adminFallback.adminListUsers() }
        )

    suspend fun adminSetUserStatus(targetUid: String, banned: Boolean): Result<String> =
        callWithFallback(
            callableName = "adminSetUserStatus",
            payload = mapOf("targetUid" to targetUid.trim(), "banned" to banned),
            mapSuccess = { map -> map["status"] as? String ?: if (banned) "suspended" else "active" },
            fallback = { adminFallback.adminSetUserStatus(targetUid, banned) }
        )

    suspend fun adminDeleteUser(targetUid: String): Result<Unit> =
        callWithFallback(
            callableName = "adminDeleteUser",
            payload = mapOf("targetUid" to targetUid.trim()),
            mapSuccess = { Unit },
            fallback = { adminFallback.adminDeleteUser(targetUid) }
        )

    suspend fun adminUpdatePublicSettings(
        walletEnabled: Boolean,
        sliderEnabled: Boolean,
        leaderboardEnabled: Boolean,
        maintenanceMode: Boolean,
        showWalletShortcut: Boolean
    ): Result<Unit> = callWithFallback(
        callableName = "adminUpdatePublicSettings",
        payload = mapOf(
            "walletEnabled" to walletEnabled,
            "sliderEnabled" to sliderEnabled,
            "leaderboardEnabled" to leaderboardEnabled,
            "maintenanceMode" to maintenanceMode,
            "showWalletShortcut" to showWalletShortcut
        ),
        mapSuccess = { Unit },
        fallback = {
            adminFallback.adminUpdatePublicSettings(
                walletEnabled, sliderEnabled, leaderboardEnabled, maintenanceMode, showWalletShortcut
            )
        }
    )

    suspend fun publishInAppNotice(
        titleEn: String,
        titleBn: String,
        bodyEn: String,
        bodyBn: String
    ): Result<Int> = callWithFallback(
        callableName = "publishInAppNotice",
        payload = mapOf(
            "titleEn" to titleEn.trim(),
            "titleBn" to titleBn.trim().ifBlank { titleEn.trim() },
            "bodyEn" to bodyEn.trim(),
            "bodyBn" to bodyBn.trim().ifBlank { bodyEn.trim() },
            "category" to "announcements"
        ),
        mapSuccess = { map -> (map["deliveredUsers"] as? Number)?.toInt() ?: 0 },
        fallback = { adminFallback.publishInAppNotice(titleEn, titleBn, bodyEn, bodyBn) }
    )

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
        forceSendNow: Boolean = false
    ): Result<GlobalAnnouncement> = adminFallback.editNotification(
        notificationId = notificationId,
        titleEn = titleEn,
        titleBn = titleBn,
        bodyEn = bodyEn,
        bodyBn = bodyBn,
        category = category,
        deepLink = deepLink,
        scheduledAtMs = scheduledAtMs,
        forceSendNow = forceSendNow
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
}
