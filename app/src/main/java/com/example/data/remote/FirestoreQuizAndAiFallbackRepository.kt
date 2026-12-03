package com.example.data.remote

import android.content.Context
import android.util.Base64
import com.example.core.security.SecureApiKeyStore
import com.example.data.model.AdminGeneratedQuizResult
import com.example.data.model.AdminSolvedQuestionItem
import com.example.data.model.AdminSolvedSingleQuestion
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LearningPointsAccount
import com.example.data.model.PackUnlockItem
import com.example.data.model.QuizResponse
import com.example.data.model.QuizResult
import com.example.data.model.QuizSession
import com.example.data.model.QuizSheet
import com.example.data.model.SessionQuestion
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

class FirestoreQuizAndAiFallbackRepository(
    private val context: Context? = null,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val db: FirebaseFirestore
        get() = resolveFirestoreInstance(context)

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in first.")

    suspend fun createQuizSession(sheetId: String, sheetCode: String?): Result<CreatedSessionResult> = runCatching {
        val uid = requireUid()
        val sheetSnap = if (sheetId.isNotBlank()) {
            db.collection("quiz_sheets").document(sheetId).get().await()
        } else {
            val code = sheetCode?.trim().orEmpty()
            require(code.isNotBlank()) { "Quiz sheet ID or code is required" }
            db.collection("quiz_sheets").whereEqualTo("sheetCode", code).limit(1).get().await()
                .documents.firstOrNull() ?: error("Quiz sheet not found")
        }
        val sheet = sheetSnap.toObject(QuizSheet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: error("Quiz sheet not found")
        require(sheet.status in setOf("published", "scheduled")) { "This quiz is currently closed" }

        if (sheet.accessType == "paid_pack" && sheet.priceBdt > 0.0) {
            val unlockSnap = db.collection("pack_unlocks").document("${uid}_${sheet.id}").get().await()
            val unlocked = unlockSnap.exists() && unlockSnap.getBoolean("active") != false
            require(unlocked) { "Please unlock this paid quiz pack first." }
        }

        val previousResults = db.collection("quiz_results")
            .whereEqualTo("userId", uid)
            .whereEqualTo("sheetId", sheet.id)
            .get()
            .await()
        require(previousResults.size() < sheet.attemptLimit) { "Attempt limit reached for this quiz." }

        val questionDocs = db.collection("questions")
            .whereEqualTo("bankId", sheet.bankId)
            .whereEqualTo("status", "approved")
            .get()
            .await()
            .documents
        require(questionDocs.isNotEmpty()) { "No approved questions available for this quiz yet." }

        val sessionQuestions = questionDocs
            .take(sheet.questionCount.toInt().coerceAtLeast(1))
            .mapIndexed { idx, doc ->
                mapOf(
                    "questionId" to doc.id,
                    "order" to (idx + 1).toLong(),
                    "questionTextEn" to (doc.getString("questionTextEn") ?: ""),
                    "questionTextBn" to (doc.getString("questionTextBn") ?: doc.getString("questionTextEn") ?: ""),
                    "optionAEn" to (doc.getString("optionAEn") ?: ""),
                    "optionBEn" to (doc.getString("optionBEn") ?: ""),
                    "optionCEn" to (doc.getString("optionCEn") ?: ""),
                    "optionDEn" to (doc.getString("optionDEn") ?: ""),
                    "optionABn" to (doc.getString("optionABn") ?: doc.getString("optionAEn") ?: ""),
                    "optionBBn" to (doc.getString("optionBBn") ?: doc.getString("optionBEn") ?: ""),
                    "optionCBn" to (doc.getString("optionCBn") ?: doc.getString("optionCEn") ?: ""),
                    "optionDBn" to (doc.getString("optionDBn") ?: doc.getString("optionDEn") ?: ""),
                    "imageUrl" to doc.getString("imageUrl"),
                    "marks" to (doc.getDouble("marks") ?: sheet.marksPerQuestion),
                    "negativeMarks" to (doc.getDouble("negativeMarks") ?: sheet.negativeMarks)
                )
            }

        val sessionRef = db.collection("quiz_sessions").document()
        val expiresAt = Timestamp(Date(System.currentTimeMillis() + sheet.durationSeconds * 1000L))
        sessionRef.set(
            mapOf(
                "userId" to uid,
                "sheetId" to sheet.id,
                "sheetCode" to sheet.sheetCode,
                "subjectId" to sheet.subjectId,
                "titleEn" to sheet.titleEn,
                "titleBn" to sheet.titleBn,
                "answerPolicy" to sheet.answerPolicy,
                "pauseOnNetworkLoss" to sheet.pauseOnNetworkLoss,
                "durationSeconds" to sheet.durationSeconds,
                "marksPerQuestion" to sheet.marksPerQuestion,
                "negativeMarks" to sheet.negativeMarks,
                "questionCount" to sessionQuestions.size.toLong(),
                "acceptedCount" to 0L,
                "status" to "in_progress",
                "questions" to sessionQuestions,
                "startedAt" to FieldValue.serverTimestamp(),
                "expiresAt" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        CreatedSessionResult(sessionId = sessionRef.id, sheetCode = sheet.sheetCode)
    }

    suspend fun saveQuizAnswer(
        sessionId: String,
        questionId: String,
        selectedOption: String,
        answerPolicy: String
    ): Result<Boolean> = runCatching {
        val uid = requireUid()
        val locked = answerPolicy != "editable_until_submit"
        val sessionRef = db.collection("quiz_sessions").document(sessionId)
        val respRef = sessionRef.collection("responses").document(questionId)
        val existing = respRef.get().await()
        if (locked && existing.exists() && existing.getBoolean("locked") == true) {
            return@runCatching true
        }
        respRef.set(
            mapOf(
                "userId" to uid,
                "questionId" to questionId,
                "selectedOption" to selectedOption.trim().uppercase(),
                "locked" to locked,
                "answeredAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        val totalAnswered = sessionRef.collection("responses").whereEqualTo("userId", uid).get().await().size().toLong()
        sessionRef.update(
            mapOf(
                "acceptedCount" to totalAnswered,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        locked
    }

    suspend fun submitQuiz(sessionId: String): Result<SubmittedQuizResult> = runCatching {
        val uid = requireUid()
        val sessionRef = db.collection("quiz_sessions").document(sessionId)
        val sessionSnap = sessionRef.get().await()
        val session = sessionSnap.toObject(QuizSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: error("Exam session not found")
        require(session.userId == uid) { "Session belongs to a different user" }

        val existingResult = db.collection("quiz_results")
            .whereEqualTo("userId", uid)
            .whereEqualTo("sessionId", sessionId)
            .limit(1)
            .get()
            .await()
            .documents
            .firstOrNull()
        if (existingResult != null) {
            return@runCatching SubmittedQuizResult(
                resultId = existingResult.id,
                score = existingResult.getDouble("score") ?: 0.0,
                totalMarks = existingResult.getDouble("totalMarks") ?: 0.0
            )
        }

        val sheetSnap = db.collection("quiz_sheets").document(session.sheetId).get().await()
        val passPercentage = (sheetSnap.get("passPercentage") as? Number)?.toDouble() ?: 40.0
        val certEnabled = sheetSnap.getBoolean("certificateEnabled") ?: false
        val responsesSnap = sessionRef.collection("responses").whereEqualTo("userId", uid).get().await()
        val responseMap = responsesSnap.toObjects(QuizResponse::class.java).associateBy { it.questionId }

        val questionDocs = db.collection("questions")
            .whereEqualTo("bankId", sheetSnap.getString("bankId").orEmpty())
            .whereEqualTo("status", "approved")
            .get()
            .await()
            .documents
            .associateBy { it.id }

        var score = 0.0
        var totalMarks = 0.0
        var correctCount = 0L
        var incorrectCount = 0L
        var skippedCount = 0L
        val reviewDocs = mutableListOf<Pair<String, Map<String, Any?>>>()

        session.questions.forEachIndexed { idx, sq ->
            val qDoc = questionDocs[sq.questionId]
            val correctOpt = qDoc?.getString("correctOption")?.uppercase().orEmpty()
            val selected = responseMap[sq.questionId]?.selectedOption?.uppercase()
            val marks = sq.marks.coerceAtLeast(0.5)
            val neg = sq.negativeMarks.coerceAtLeast(0.0)
            totalMarks += marks

            val (status, delta) = when {
                selected.isNullOrBlank() -> {
                    skippedCount++
                    "skipped" to 0.0
                }
                selected == correctOpt -> {
                    correctCount++
                    score += marks
                    "correct" to marks
                }
                else -> {
                    incorrectCount++
                    score -= neg
                    "incorrect" to -neg
                }
            }
            reviewDocs += sq.questionId to mapOf(
                "userId" to uid,
                "questionId" to sq.questionId,
                "order" to (idx + 1).toLong(),
                "questionTextEn" to sq.questionTextEn,
                "questionTextBn" to sq.questionTextBn,
                "selectedOption" to selected,
                "correctOption" to correctOpt,
                "status" to status,
                "explanationEn" to (qDoc?.getString("explanationEn") ?: ""),
                "explanationBn" to (qDoc?.getString("explanationBn") ?: qDoc?.getString("explanationEn") ?: ""),
                "marksDelta" to delta,
                "answersReleased" to true
            )
        }
        val finalScore = score.coerceAtLeast(0.0)
        val percentage = if (totalMarks > 0.0) (finalScore / totalMarks) * 100.0 else 0.0
        val answered = (correctCount + incorrectCount).coerceAtLeast(1L)
        val accuracy = (correctCount.toDouble() / answered.toDouble()) * 100.0
        val passed = percentage >= passPercentage
        val startedMs = session.startedAt?.toDate()?.time ?: System.currentTimeMillis()
        val timeTaken = ((System.currentTimeMillis() - startedMs) / 1000L).coerceIn(1L, session.durationSeconds)

        val resultRef = db.collection("quiz_results").document()
        val batch = db.batch()
        batch.update(
            sessionRef,
            mapOf(
                "status" to "submitted",
                "submittedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            resultRef,
            mapOf(
                "userId" to uid,
                "sessionId" to sessionId,
                "sheetId" to session.sheetId,
                "sheetCode" to session.sheetCode,
                "subjectId" to session.subjectId,
                "titleEn" to session.titleEn,
                "titleBn" to session.titleBn,
                "score" to finalScore,
                "totalMarks" to totalMarks,
                "percentage" to percentage,
                "correctCount" to correctCount,
                "incorrectCount" to incorrectCount,
                "skippedCount" to skippedCount,
                "timeTakenSeconds" to timeTaken,
                "accuracy" to accuracy,
                "passed" to passed,
                "published" to true,
                "answersReleased" to true,
                "certificateEnabled" to certEnabled,
                "rewardEarnedBdt" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        reviewDocs.forEach { (qId, payload) ->
            batch.set(resultRef.collection("reviews").document(qId), payload)
        }
        batch.commit().await()

        SubmittedQuizResult(resultId = resultRef.id, score = finalScore, totalMarks = totalMarks)
    }

    suspend fun redeemCoupon(code: String): Result<String> = runCatching {
        val uid = requireUid()
        val clean = code.trim().uppercase()
        require(clean.length >= 3) { "Enter a valid coupon code" }
        val couponSnap = db.collection("coupons")
            .whereEqualTo("code", clean)
            .whereEqualTo("active", true)
            .limit(1)
            .get()
            .await()
            .documents
            .firstOrNull() ?: error("Coupon code not found or expired")

        val maxUses = couponSnap.getLong("maxUses") ?: 0L
        val usedCount = couponSnap.getLong("usedCount") ?: 0L
        require(maxUses <= 0L || usedCount < maxUses) { "Coupon usage limit reached" }

        val targetSheetId = couponSnap.getString("targetSheetId").orEmpty()
        val redemptionRef = db.collection("coupon_redemptions").document("${uid}_${couponSnap.id}")
        val already = redemptionRef.get().await().exists()
        require(!already) { "You have already redeemed this coupon" }

        val batch = db.batch()
        batch.set(
            redemptionRef,
            mapOf(
                "userId" to uid,
                "couponId" to couponSnap.id,
                "code" to clean,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(couponSnap.reference, "usedCount", usedCount + 1L)
        if (targetSheetId.isNotBlank()) {
            batch.set(
                db.collection("pack_unlocks").document("${uid}_$targetSheetId"),
                mapOf(
                    "userId" to uid,
                    "sheetId" to targetSheetId,
                    "source" to "coupon",
                    "referenceId" to clean,
                    "priceBdtSnapshot" to 0.0,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        "Coupon $clean redeemed successfully"
    }

    suspend fun redeemLearningBenefit(benefitId: String?, sheetId: String?): Result<Long> = runCatching {
        val uid = requireUid()
        val cost = if (!sheetId.isNullOrBlank()) {
            db.collection("quiz_sheets").document(sheetId).get().await().getLong("learningPointsCost") ?: 50L
        } else if (!benefitId.isNullOrBlank()) {
            db.collection("educational_benefits").document(benefitId).get().await().getLong("pointsCost") ?: 50L
        } else {
            error("Select a benefit or quiz pack")
        }
        val accRef = db.collection("learning_points_accounts").document(uid)
        val remaining = db.runTransaction { tx ->
            val snap = tx.get(accRef)
            val acc = snap.toObject(LearningPointsAccount::class.java) ?: LearningPointsAccount(id = uid, userId = uid)
            require(acc.availablePoints >= cost) { "Insufficient learning points ($cost required)" }
            val next = acc.availablePoints - cost
            tx.set(
                accRef,
                mapOf(
                    "userId" to uid,
                    "availablePoints" to next,
                    "totalEarned" to acc.totalEarned,
                    "totalRedeemed" to (acc.totalRedeemed + cost),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            if (!sheetId.isNullOrBlank()) {
                tx.set(
                    db.collection("pack_unlocks").document("${uid}_$sheetId"),
                    mapOf(
                        "userId" to uid,
                        "sheetId" to sheetId,
                        "source" to "learning_points",
                        "referenceId" to "points",
                        "priceBdtSnapshot" to 0.0,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            next
        }.await()
        remaining
    }

    suspend fun getLeaderboard(sheetId: String?, limit: Int): Result<List<LeaderboardEntry>> = runCatching {
        val uid = requireUid()
        val configSnap = db.collection("app_config").document("public_settings").get().await()
        if (configSnap.getBoolean("leaderboardEnabled") == false) {
            return@runCatching emptyList()
        }
        var query = db.collection("quiz_results").whereEqualTo("published", true)
        if (!sheetId.isNullOrBlank()) {
            query = query.whereEqualTo("sheetId", sheetId)
        }
        val docs = query.limit(200).get().await().toObjects(QuizResult::class.java)
        val grouped = docs.groupBy { it.userId }.mapNotNull { (userId, rows) ->
            if (userId.isBlank() || rows.isEmpty()) return@mapNotNull null
            val best = rows.maxByOrNull { it.percentage } ?: rows.first()
            LeaderboardEntry(
                rank = 0,
                maskedName = if (userId == uid) "You (${userId.take(4)})" else "Student ${userId.takeLast(4).uppercase()}",
                isCurrentUser = userId == uid,
                sheetId = sheetId,
                titleEn = best.titleEn,
                titleBn = best.titleBn,
                bestPercentage = best.percentage,
                avgAccuracy = rows.map { it.accuracy }.average(),
                bestScore = best.score,
                totalMarks = best.totalMarks,
                attemptsCount = rows.size,
                bestTimeSeconds = rows.minOf { it.timeTakenSeconds }
            )
        }
            .sortedWith(compareByDescending<LeaderboardEntry> { it.bestPercentage }.thenBy { it.bestTimeSeconds })
            .take(limit.coerceIn(1, 50))
            .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
        grouped
    }

    suspend fun exportUserData(): Result<String> = runCatching {
        val uid = requireUid()
        val userDoc = db.collection("users").document(uid).get().await()
        val resultsCount = db.collection("quiz_results").whereEqualTo("userId", uid).get().await().size()
        val txCount = db.collection("wallet_transactions").whereEqualTo("userId", uid).get().await().size()
        val email = userDoc.getString("email").orEmpty()
        val name = userDoc.getString("fullName") ?: userDoc.getString("displayName") ?: "Student"
        "Account: $name ($email)\nUID: $uid\nCompleted Exams: $resultsCount\nWallet Transactions: $txCount"
    }

    suspend fun requestAccountDeletion(): Result<String> = runCatching {
        val uid = requireUid()
        db.collection("support_tickets").add(
            mapOf(
                "userId" to uid,
                "subject" to "Account Deletion Request",
                "category" to "account",
                "priority" to "high",
                "status" to "open",
                "lastMessagePreview" to "User requested permanent account deletion",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        "Deletion request submitted to Admin Support."
    }

    suspend fun testGeminiConnection(apiKey: String?, modelName: String): Result<String> = runCatching {
        requireUid()
        val effectiveKey = apiKey?.trim()?.takeIf { it.isNotBlank() }
            ?: SecureApiKeyStore.getKey(context, "gemini")
            ?: error("Enter a Gemini API key first.")

        val status = GeminiDirectClient.testConnection(effectiveKey, modelName).getOrThrow()
        SecureApiKeyStore.saveKey(context, "gemini", effectiveKey)
        db.collection("integration_status").document("gemini").set(
            mapOf(
                "provider" to "gemini",
                "status" to "connected",
                "maskedKeyHint" to SecureApiKeyStore.maskedHint(effectiveKey),
                "modelName" to modelName,
                "lastMessage" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        status
    }

    suspend fun testImageBBConnection(apiKey: String?): Result<String> = runCatching {
        requireUid()
        val effectiveKey = apiKey?.trim()?.takeIf { it.isNotBlank() }
            ?: SecureApiKeyStore.getKey(context, "imagebb")
            ?: error("Enter an ImgBB API key first.")

        val status = ImgBbDirectClient.testConnection(effectiveKey).getOrThrow()
        SecureApiKeyStore.saveKey(context, "imagebb", effectiveKey)
        db.collection("integration_status").document("imagebb").set(
            mapOf(
                "provider" to "imagebb",
                "status" to "connected",
                "maskedKeyHint" to SecureApiKeyStore.maskedHint(effectiveKey),
                "lastMessage" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        status
    }

    suspend fun removeIntegrationSecret(provider: String): Result<Unit> = runCatching {
        requireUid()
        val clean = provider.trim().lowercase()
        SecureApiKeyStore.removeKey(context, clean)
        db.collection("integration_status").document(clean).set(
            mapOf(
                "provider" to clean,
                "status" to "not_configured",
                "maskedKeyHint" to "",
                "lastMessage" to "Removed",
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    suspend fun uploadPublicBannerImage(base64Image: String, name: String): Result<String> = runCatching {
        requireUid()
        val imgbbKey = SecureApiKeyStore.getKey(context, "imagebb")
        if (!imgbbKey.isNullOrBlank()) {
            return@runCatching ImgBbDirectClient.uploadImage(imgbbKey, base64Image, name).getOrThrow()
        }
        val rawBytes = Base64.decode(base64Image, Base64.DEFAULT)
        val ref = storage.reference.child("banners/${name.take(24)}_${UUID.randomUUID().toString().take(8)}.jpg")
        ref.putBytes(rawBytes).await()
        ref.downloadUrl.await().toString()
    }

    suspend fun uploadUserAvatarImageBB(base64Image: String): Result<String> = runCatching {
        val uid = requireUid()
        val imgbbKey = SecureApiKeyStore.getKey(context, "imagebb")
            ?.takeIf { it.isNotBlank() }
            ?: error("ImgBB key unavailable locally")
        val url = ImgBbDirectClient.uploadImage(imgbbKey, base64Image, "avatar_$uid").getOrThrow()
        db.collection("users").document(uid).update(
            mapOf(
                "photoUrl" to url,
                "photoURL" to url,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        runCatching {
            auth.currentUser?.updateProfile(
                UserProfileChangeRequest.Builder().setPhotoUri(android.net.Uri.parse(url)).build()
            )?.await()
        }
        url
    }

    suspend fun adminGenerateAndSolveQuiz(
        topic: String,
        subjectTitle: String,
        difficulty: String,
        language: String,
        questionCount: Int,
        accessType: String,
        priceBdt: Double,
        rewardBdt: Double,
        publishNow: Boolean
    ): Result<AdminGeneratedQuizResult> = runCatching {
        val uid = requireUid()
        val geminiKey = SecureApiKeyStore.getKey(context, "gemini")
            ?: error("Configure Gemini API key in Backup & Keys tab first.")
        val solved = GeminiDirectClient.generateQuizQuestions(
            apiKey = geminiKey,
            topic = topic,
            difficulty = difficulty,
            language = language,
            questionCount = questionCount
        ).getOrThrow()

        val cleanSubjName = subjectTitle.trim().ifBlank { topic.trim().take(48) }
        val existingSub = db.collection("subjects").whereEqualTo("nameEn", cleanSubjName).limit(1).get().await()
        val subjectRef = if (!existingSub.isEmpty) {
            existingSub.documents.first().reference
        } else {
            db.collection("subjects").document().also { ref ->
                ref.set(
                    mapOf(
                        "nameEn" to cleanSubjName,
                        "nameBn" to cleanSubjName,
                        "descriptionEn" to "AI-generated study subject",
                        "descriptionBn" to "AI-generated study subject",
                        "iconName" to "school",
                        "order" to 10L,
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        val bankRef = db.collection("question_banks").document()
        val sheetRef = db.collection("quiz_sheets").document()
        val sheetCode = "AI${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
        val status = if (publishNow) "published" else "draft"

        val batch = db.batch()
        batch.set(
            bankRef,
            mapOf(
                "subjectId" to subjectRef.id,
                "titleEn" to topic.trim().take(150),
                "titleBn" to topic.trim().take(150),
                "questionCount" to solved.size.toLong(),
                "status" to "active",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val finalSolved = solved.mapIndexed { idx, item ->
            val qRef = db.collection("questions").document()
            batch.set(
                qRef,
                mapOf(
                    "subjectId" to subjectRef.id,
                    "bankId" to bankRef.id,
                    "language" to language.takeIf { it in setOf("en", "bn", "bilingual") }.orEmpty().ifBlank { "bilingual" },
                    "questionTextEn" to item.questionTextEn,
                    "questionTextBn" to item.questionTextBn.ifBlank { item.questionTextEn },
                    "optionAEn" to item.optionAEn,
                    "optionBEn" to item.optionBEn,
                    "optionCEn" to item.optionCEn,
                    "optionDEn" to item.optionDEn,
                    "optionABn" to item.optionAEn,
                    "optionBBn" to item.optionBEn,
                    "optionCBn" to item.optionCEn,
                    "optionDBn" to item.optionDEn,
                    "correctOption" to item.correctOption,
                    "explanationEn" to item.explanationEn,
                    "explanationBn" to item.explanationBn,
                    "difficulty" to difficulty.takeIf { it in setOf("easy", "medium", "hard") }.orEmpty().ifBlank { "medium" },
                    "marks" to 1.0,
                    "negativeMarks" to 0.0,
                    "status" to "approved",
                    "version" to 1L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            item.copy(number = idx + 1, id = qRef.id)
        }
        batch.set(
            sheetRef,
            mapOf(
                "subjectId" to subjectRef.id,
                "bankId" to bankRef.id,
                "titleEn" to topic.trim().take(160),
                "titleBn" to topic.trim().take(160),
                "descriptionEn" to "Gemini Auto-Solved Quiz ($sheetCode)",
                "descriptionBn" to "জেমিনি অটো-সমাধানকৃত কুইজ ($sheetCode)",
                "questionCount" to finalSolved.size.toLong(),
                "durationSeconds" to (finalSolved.size * 60L).coerceAtLeast(180L),
                "marksPerQuestion" to 1.0,
                "negativeMarks" to 0.0,
                "passPercentage" to 40L,
                "attemptLimit" to 10L,
                "answerPolicy" to "editable_until_submit",
                "accessType" to if (accessType == "paid_pack") "paid_pack" else "free",
                "priceBdt" to if (accessType == "paid_pack") priceBdt.coerceAtLeast(0.0) else 0.0,
                "rewardBdt" to rewardBdt.coerceAtLeast(0.0),
                "featured" to true,
                "status" to status,
                "sheetCode" to sheetCode,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()

        AdminGeneratedQuizResult(
            sheetId = sheetRef.id,
            sheetCode = sheetCode,
            subjectId = subjectRef.id,
            bankId = bankRef.id,
            title = topic.trim(),
            status = status,
            questionCount = finalSolved.size,
            solvedQuestions = finalSolved
        )
    }

    suspend fun adminSolveQuestionWithGemini(
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String
    ): Result<AdminSolvedSingleQuestion> = runCatching {
        requireUid()
        val geminiKey = SecureApiKeyStore.getKey(context, "gemini")
            ?: error("Configure Gemini API key in Backup & Keys tab first.")
        GeminiDirectClient.solveQuestion(geminiKey, questionText, optionA, optionB, optionC, optionD).getOrThrow()
    }
}
