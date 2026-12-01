package com.example.data.remote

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
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("asia-southeast1")
) {
    suspend fun createQuizSession(sheetId: String, sheetCode: String? = null): Result<CreatedSessionResult> {
        return try {
            val payload = hashMapOf<String, Any>(
                "sheetId" to sheetId,
                "idempotencyKey" to UUID.randomUUID().toString()
            )
            if (!sheetCode.isNullOrBlank()) {
                payload["sheetCode"] = sheetCode.trim()
            }
            val result = functions
                .getHttpsCallable("createQuizSession")
                .call(payload)
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            val sessionId = map["sessionId"] as? String ?: error("Missing sessionId from server")
            val code = map["sheetCode"] as? String ?: (sheetCode ?: "")
            Result.success(CreatedSessionResult(sessionId = sessionId, sheetCode = code))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generatePersonalizedQuizSession(
        topic: String,
        sheetId: String? = null,
        subjectId: String? = null,
        difficulty: String = "medium",
        language: String = "bilingual",
        questionCount: Int = 5
    ): Result<CreatedSessionResult> {
        return try {
            val payload = hashMapOf<String, Any>(
                "topic" to topic.trim(),
                "difficulty" to difficulty,
                "language" to language,
                "questionCount" to questionCount.coerceIn(3, 15)
            )
            if (!sheetId.isNullOrBlank()) payload["sheetId"] = sheetId
            if (!subjectId.isNullOrBlank()) payload["subjectId"] = subjectId
            val result = functions
                .getHttpsCallable("generatePersonalizedQuizSession")
                .call(payload)
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            val sessionId = map["sessionId"] as? String ?: error("Missing sessionId from Gemini generator")
            val code = map["sheetCode"] as? String ?: ""
            Result.success(CreatedSessionResult(sessionId = sessionId, sheetCode = code))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveQuizAnswer(
        sessionId: String,
        questionId: String,
        selectedOption: String,
        answerPolicy: String
    ): Result<Boolean> {
        val callableName = if (answerPolicy == "editable_until_submit") {
            "updateEditableAnswer"
        } else {
            "saveFirstAnswer"
        }
        return try {
            val payload = hashMapOf(
                "sessionId" to sessionId,
                "questionId" to questionId,
                "selectedOption" to selectedOption
            )
            val result = functions
                .getHttpsCallable(callableName)
                .call(payload)
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            val locked = map["locked"] as? Boolean ?: (answerPolicy != "editable_until_submit")
            Result.success(locked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitQuiz(
        sessionId: String,
        idempotencyKey: String
    ): Result<SubmittedQuizResult> {
        return try {
            val payload = hashMapOf(
                "sessionId" to sessionId,
                "idempotencyKey" to idempotencyKey
            )
            val result = functions
                .getHttpsCallable("submitQuiz")
                .call(payload)
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            val resultId = map["resultId"] as? String ?: error("Missing resultId")
            val score = (map["score"] as? Number)?.toDouble() ?: 0.0
            val totalMarks = (map["totalMarks"] as? Number)?.toDouble() ?: 0.0
            Result.success(SubmittedQuizResult(resultId = resultId, score = score, totalMarks = totalMarks))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun redeemCoupon(code: String): Result<String> {
        return try {
            val result = functions
                .getHttpsCallable("redeemCoupon")
                .call(hashMapOf("code" to code.trim().uppercase()))
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            val message = map["message"] as? String ?: "Coupon redeemed"
            Result.success(message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportUserData(): Result<String> {
        return try {
            val result = functions
                .getHttpsCallable("exportUserData")
                .call(emptyMap<String, Any>())
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(map["summary"] as? String ?: "Data export prepared")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun requestAccountDeletion(): Result<String> {
        return try {
            val result = functions
                .getHttpsCallable("requestAccountDeletion")
                .call(emptyMap<String, Any>())
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(map["message"] as? String ?: "Deletion request submitted")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun redeemLearningBenefit(
        benefitId: String? = null,
        sheetId: String? = null
    ): Result<Long> {
        return try {
            val payload = hashMapOf<String, Any>()
            if (!benefitId.isNullOrBlank()) payload["benefitId"] = benefitId
            if (!sheetId.isNullOrBlank()) payload["sheetId"] = sheetId
            val result = functions
                .getHttpsCallable("redeemLearningBenefit")
                .call(payload)
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            val remaining = (map["availablePoints"] as? Number)?.toLong() ?: 0L
            Result.success(remaining)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getLeaderboard(
        sheetId: String? = null,
        limit: Int = 25
    ): Result<List<LeaderboardEntry>> {
        return try {
            val payload = hashMapOf<String, Any>("limit" to limit.coerceIn(1, 50))
            if (!sheetId.isNullOrBlank()) {
                payload["sheetId"] = sheetId
            }
            val result = functions
                .getHttpsCallable("getLeaderboard")
                .call(payload)
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            val enabled = map["enabled"] as? Boolean ?: true
            if (!enabled) {
                return Result.success(emptyList())
            }
            val rawList = map["entries"] as? List<*> ?: emptyList<Any>()
            val entries = rawList.mapNotNull { item ->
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
            Result.success(entries)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Wallet, Deposit & Withdrawal Callables ---

    suspend fun getWalletDashboard(): Result<Unit> = runCallableUnit("getWalletDashboard", emptyMap())

    suspend fun submitDepositRequest(
        provider: String,
        amount: Double,
        trxId: String,
        senderNumber: String = ""
    ): Result<DepositSubmissionResult> {
        return try {
            val payload = hashMapOf<String, Any>(
                "provider" to provider.trim().lowercase(),
                "amount" to amount,
                "trxId" to trxId.trim().uppercase(),
                "senderNumber" to senderNumber.trim()
            )
            val result = functions.getHttpsCallable("submitDepositRequest").call(payload).await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(
                DepositSubmissionResult(
                    requestId = map["requestId"] as? String ?: "",
                    status = map["status"] as? String ?: "pending",
                    autoVerified = map["autoVerified"] as? Boolean ?: false,
                    newBalance = (map["newBalance"] as? Number)?.toDouble() ?: 0.0,
                    amount = (map["amount"] as? Number)?.toDouble() ?: amount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveWithdrawalPinAndAccount(
        provider: String,
        accountNumber: String,
        pin: String,
        currentPin: String = ""
    ): Result<String> {
        return try {
            val payload = hashMapOf<String, Any>(
                "provider" to provider.trim().lowercase(),
                "accountNumber" to accountNumber.trim(),
                "pin" to pin.trim()
            )
            if (currentPin.isNotBlank()) payload["currentPin"] = currentPin.trim()
            val result = functions.getHttpsCallable("saveWithdrawalPinAndAccount").call(payload).await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(map["savedAccountMasked"] as? String ?: accountNumber.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawalRequest(
        provider: String,
        accountNumber: String,
        amount: Double,
        pin: String
    ): Result<WithdrawSubmissionResult> {
        return try {
            val payload = hashMapOf<String, Any>(
                "provider" to provider.trim().lowercase(),
                "accountNumber" to accountNumber.trim(),
                "amount" to amount,
                "pin" to pin.trim()
            )
            val result = functions.getHttpsCallable("submitWithdrawalRequest").call(payload).await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(
                WithdrawSubmissionResult(
                    requestId = map["requestId"] as? String ?: "",
                    status = map["status"] as? String ?: "pending",
                    amount = (map["amount"] as? Number)?.toDouble() ?: amount,
                    newBalance = (map["newBalance"] as? Number)?.toDouble() ?: 0.0,
                    accountMasked = map["accountMasked"] as? String ?: accountNumber.trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun unlockQuizWithWallet(sheetId: String): Result<Double> {
        return try {
            val result = functions
                .getHttpsCallable("unlockQuizWithWallet")
                .call(hashMapOf("sheetId" to sheetId))
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success((map["newBalance"] as? Number)?.toDouble() ?: 0.0)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Admin Portal Callables ---

    suspend fun reviewDepositRequest(requestId: String, action: String, adminNote: String = ""): Result<Unit> =
        runCallableUnit(
            "reviewDepositRequest",
            mapOf("requestId" to requestId, "action" to action, "adminNote" to adminNote)
        )

    suspend fun reviewWithdrawalRequest(requestId: String, action: String, adminNote: String = ""): Result<Unit> =
        runCallableUnit(
            "reviewWithdrawalRequest",
            mapOf("requestId" to requestId, "action" to action, "adminNote" to adminNote)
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
    ): Result<Unit> = runCallableUnit(
        "updateWalletConfig",
        mapOf(
            "walletEnabled" to walletEnabled,
            "autoVerifyEnabled" to autoVerifyEnabled,
            "minDeposit" to minDeposit,
            "maxDeposit" to maxDeposit,
            "defaultDepositAmount" to defaultDepositAmount,
            "minWithdraw" to minWithdraw,
            "maxWithdraw" to maxWithdraw,
            "providerNumbers" to providerNumbers
        )
    )

    suspend fun addAutoPaymentRecord(
        provider: String,
        trxId: String,
        amount: Double,
        senderNumber: String = ""
    ): Result<Unit> = runCallableUnit(
        "addAutoPaymentRecord",
        mapOf(
            "provider" to provider.trim().lowercase(),
            "trxId" to trxId.trim().uppercase(),
            "amount" to amount,
            "senderNumber" to senderNumber.trim()
        )
    )

    suspend fun addAdminByEmail(email: String, role: String = "admin", active: Boolean = true): Result<String> {
        return try {
            val result = functions
                .getHttpsCallable("addAdminByEmail")
                .call(mapOf("email" to email.trim().lowercase(), "role" to role, "active" to active))
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(map["email"] as? String ?: email.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun configureFirebaseBackup(connected: Boolean, schedule: String = "daily"): Result<Unit> =
        runCallableUnit("configureFirebaseBackup", mapOf("connected" to connected, "schedule" to schedule))

    suspend fun runFirebaseBackupSync(): Result<String> {
        return try {
            val result = functions.getHttpsCallable("runFirebaseBackupSync").call(emptyMap<String, Any>()).await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(map["backupId"] as? String ?: "synced")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadPublicBannerImage(base64Image: String, name: String = "banner"): Result<String> {
        return try {
            val result = functions
                .getHttpsCallable("uploadPublicBannerImage")
                .call(mapOf("base64Image" to base64Image, "name" to name))
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(map["url"] as? String ?: error("ImgBB did not return a URL"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadUserAvatarImageBB(base64Image: String): Result<String> {
        return try {
            val result = functions
                .getHttpsCallable("uploadUserAvatarImageBB")
                .call(mapOf("base64Image" to base64Image))
                .await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(map["url"] as? String ?: error("ImgBB did not return an avatar URL"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun testGeminiConnection(apiKey: String? = null, modelName: String = "gemini-2.5-flash"): Result<String> {
        return try {
            val payload = hashMapOf<String, Any>("modelName" to modelName)
            if (!apiKey.isNullOrBlank()) payload["apiKey"] = apiKey.trim()
            val result = functions.getHttpsCallable("testGeminiConnection").call(payload).await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(map["status"] as? String ?: "connected")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun testImageBBConnection(apiKey: String? = null): Result<String> {
        return try {
            val payload = hashMapOf<String, Any>()
            if (!apiKey.isNullOrBlank()) payload["apiKey"] = apiKey.trim()
            val result = functions.getHttpsCallable("testImageBBConnection").call(payload).await()
            val map = result.getData() as? Map<*, *> ?: emptyMap<Any, Any>()
            Result.success(map["status"] as? String ?: "connected")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeIntegrationSecret(provider: String): Result<Unit> =
        runCallableUnit("removeIntegrationSecret", mapOf("provider" to provider))

    private suspend fun runCallableUnit(name: String, payload: Map<String, Any>): Result<Unit> {
        return try {
            functions.getHttpsCallable(name).call(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
