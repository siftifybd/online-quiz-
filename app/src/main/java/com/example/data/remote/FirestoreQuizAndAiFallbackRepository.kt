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
import com.example.data.model.QuestionGenConfig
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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Collections
import java.util.Date
import java.util.UUID

class FirestoreQuizAndAiFallbackRepository(
    private val context: Context? = null,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val db: FirebaseFirestore
        get() = FirestoreProvider.get(context)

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

        val (unlockSnap, previousResults, questionDocs) = coroutineScope {
            val unlockDeferred = async {
                if (sheet.accessType == "paid_pack" && sheet.priceBdt > 0.0) {
                    db.collection("pack_unlocks").document("${uid}_${sheet.id}").get().await()
                } else null
            }
            val prevDeferred = async {
                db.collection("quiz_results")
                    .whereEqualTo("userId", uid)
                    .whereEqualTo("sheetId", sheet.id)
                    .get()
                    .await()
            }
            val qDeferred = async {
                db.collection("questions")
                    .whereEqualTo("bankId", sheet.bankId)
                    .whereEqualTo("status", "approved")
                    .get()
                    .await()
                    .documents
            }
            Triple(unlockDeferred.await(), prevDeferred.await(), qDeferred.await())
        }
        if (sheet.accessType == "paid_pack" && sheet.priceBdt > 0.0) {
            val unlocked = unlockSnap != null && unlockSnap.exists() && unlockSnap.getBoolean("active") != false
            require(unlocked) { "Please unlock this paid quiz pack first." }
        }
        require(previousResults.size() < sheet.attemptLimit) { "Attempt limit reached for this quiz." }
        require(questionDocs.isNotEmpty()) { "No approved questions available for this quiz yet." }

        val secureRandom = SecureRandom()
        val shouldShuffleQuestions = sheet.randomizeQuestionOrder ||
            sheet.generationMode in setOf("common_bank_randomized", "personalized_bank", "personalized")
        val orderedDocs = questionDocs.toMutableList().apply {
            if (shouldShuffleQuestions) {
                Collections.shuffle(this, secureRandom)
            }
        }

        val optionKeyMap = mutableMapOf<String, List<String>>()
        val optionSlots = listOf("A", "B", "C", "D")

        val sessionQuestions = orderedDocs
            .take(sheet.questionCount.toInt().coerceIn(1, 50))
            .mapIndexed { idx, doc ->
                val rawOptionsEn = mapOf(
                    "A" to (doc.getString("optionAEn") ?: ""),
                    "B" to (doc.getString("optionBEn") ?: ""),
                    "C" to (doc.getString("optionCEn") ?: ""),
                    "D" to (doc.getString("optionDEn") ?: "")
                )
                val rawOptionsBn = mapOf(
                    "A" to (doc.getString("optionABn") ?: doc.getString("optionAEn") ?: ""),
                    "B" to (doc.getString("optionBBn") ?: doc.getString("optionBEn") ?: ""),
                    "C" to (doc.getString("optionCBn") ?: doc.getString("optionCEn") ?: ""),
                    "D" to (doc.getString("optionDBn") ?: doc.getString("optionDEn") ?: "")
                )
                val shuffledOriginals = optionSlots.toMutableList().also { list ->
                    if (sheet.randomizeOptions) {
                        Collections.shuffle(list, secureRandom)
                    }
                }
                if (sheet.randomizeOptions) {
                    optionKeyMap[doc.id] = shuffledOriginals
                }
                mapOf(
                    "questionId" to doc.id,
                    "order" to (idx + 1).toLong(),
                    "questionTextEn" to (doc.getString("questionTextEn") ?: ""),
                    "questionTextBn" to (doc.getString("questionTextBn") ?: doc.getString("questionTextEn") ?: ""),
                    "optionAEn" to rawOptionsEn[shuffledOriginals[0]].orEmpty(),
                    "optionBEn" to rawOptionsEn[shuffledOriginals[1]].orEmpty(),
                    "optionCEn" to rawOptionsEn[shuffledOriginals[2]].orEmpty(),
                    "optionDEn" to rawOptionsEn[shuffledOriginals[3]].orEmpty(),
                    "optionABn" to rawOptionsBn[shuffledOriginals[0]].orEmpty(),
                    "optionBBn" to rawOptionsBn[shuffledOriginals[1]].orEmpty(),
                    "optionCBn" to rawOptionsBn[shuffledOriginals[2]].orEmpty(),
                    "optionDBn" to rawOptionsBn[shuffledOriginals[3]].orEmpty(),
                    "imageUrl" to doc.getString("imageUrl"),
                    "marks" to (doc.getDouble("marks") ?: sheet.marksPerQuestion),
                    "negativeMarks" to (doc.getDouble("negativeMarks") ?: sheet.negativeMarks)
                )
            }

        val attemptNumber = (previousResults.size() + 1).toLong()
        val generatedSheetNumber = "SET-${sheet.sheetCode.ifBlank { sheet.id.take(4).uppercase() }}-$attemptNumber-${UUID.randomUUID().toString().take(4).uppercase()}"

        val sessionRef = db.collection("quiz_sessions").document()
        val nowMs = System.currentTimeMillis()
        val expiresAtMillis = nowMs + sheet.durationSeconds.coerceAtLeast(10L) * 1000L
        val expiresAt = Timestamp(Date(expiresAtMillis))
        val initialDeadlines = if (sheet.perQuestionSeconds > 0L) {
            mapOf("0" to minOf(nowMs + sheet.perQuestionSeconds * 1000L, expiresAtMillis))
        } else {
            emptyMap()
        }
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
                "perQuestionSeconds" to sheet.perQuestionSeconds,
                "autoAdvanceOnQuestionTimeout" to sheet.autoAdvanceOnQuestionTimeout,
                "markTimeoutUnansweredAsSkipped" to sheet.markTimeoutUnansweredAsSkipped,
                "allowQuestionBackNav" to sheet.allowQuestionBackNav,
                "randomizeQuestionOrder" to sheet.randomizeQuestionOrder,
                "randomizeOptions" to sheet.randomizeOptions,
                "secureScreenEnabled" to sheet.secureScreenEnabled,
                "watermarkEnabled" to sheet.watermarkEnabled,
                "allowReportDownload" to sheet.allowReportDownload,
                "generationMode" to sheet.generationMode,
                "attemptNumber" to attemptNumber,
                "generatedSheetNumber" to generatedSheetNumber,
                "assignmentId" to sessionRef.id,
                "marksPerQuestion" to sheet.marksPerQuestion,
                "negativeMarks" to sheet.negativeMarks,
                "questionCount" to sessionQuestions.size.toLong(),
                "acceptedCount" to 0L,
                "currentQuestionIndex" to 0L,
                "questionDeadlinesMs" to initialDeadlines,
                "optionKeyMap" to optionKeyMap,
                "status" to "in_progress",
                "questions" to sessionQuestions,
                "startedAt" to FieldValue.serverTimestamp(),
                "expiresAt" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        runCatching {
            db.collection("quiz_assignments").document(sessionRef.id).set(
                mapOf(
                    "userId" to uid,
                    "sheetId" to sheet.id,
                    "sheetCode" to sheet.sheetCode,
                    "sessionId" to sessionRef.id,
                    "generatedSheetNumber" to generatedSheetNumber,
                    "attemptNumber" to attemptNumber,
                    "questionIds" to sessionQuestions.mapNotNull { it["questionId"] as? String },
                    "generationMode" to sheet.generationMode,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        CreatedSessionResult(sessionId = sessionRef.id, sheetCode = sheet.sheetCode)
    }

    suspend fun saveQuizAnswer(
        sessionId: String,
        questionId: String,
        selectedOption: String,
        answerPolicy: String,
        questionIndex: Int = -1
    ): Result<Boolean> = runCatching {
        val uid = requireUid()
        val locked = answerPolicy != "editable_until_submit"
        val sessionRef = db.collection("quiz_sessions").document(sessionId)
        val sessionSnap = sessionRef.get().await()
        val status = sessionSnap.getString("status").orEmpty()
        require(status == "in_progress") { "Exam session is no longer active." }

        val nowMs = System.currentTimeMillis()
        val expiresAtMs = sessionSnap.getTimestamp("expiresAt")?.toDate()?.time
        if (expiresAtMs != null && nowMs > expiresAtMs) {
            error("Exam time has expired.")
        }
        if (questionIndex >= 0) {
            @Suppress("UNCHECKED_CAST")
            val deadlines = sessionSnap.get("questionDeadlinesMs") as? Map<String, Any?>
            val qDeadline = (deadlines?.get(questionIndex.toString()) as? Number)?.toLong()
            if (qDeadline != null && qDeadline > 0L && nowMs > qDeadline) {
                error("Question time has expired.")
            }
        }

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
        val updateFields = mutableMapOf<String, Any>(
            "acceptedCount" to totalAnswered,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (questionIndex >= 0) {
            updateFields["currentQuestionIndex"] = questionIndex.toLong()
        }
        sessionRef.update(updateFields).await()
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

        val (sheetSnap, responsesSnap) = coroutineScope {
            val sheetDef = async { db.collection("quiz_sheets").document(session.sheetId).get().await() }
            val respDef = async { sessionRef.collection("responses").whereEqualTo("userId", uid).get().await() }
            sheetDef.await() to respDef.await()
        }
        val passPercentage = (sheetSnap.get("passPercentage") as? Number)?.toDouble() ?: 40.0
        val certEnabled = sheetSnap.getBoolean("certificateEnabled") ?: false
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
        val displaySlots = listOf("A", "B", "C", "D")

        session.questions.forEachIndexed { idx, sq ->
            val qDoc = questionDocs[sq.questionId]
            val canonicalCorrect = qDoc?.getString("correctOption")?.uppercase().orEmpty()
            val mappedList = session.optionKeyMap[sq.questionId]
            val correctOpt = if (mappedList != null && mappedList.size == 4) {
                val mappedIdx = mappedList.indexOfFirst { it.equals(canonicalCorrect, ignoreCase = true) }
                if (mappedIdx in 0..3) displaySlots[mappedIdx] else canonicalCorrect
            } else {
                canonicalCorrect
            }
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
        val verificationCode = "VRF-${resultRef.id.take(4).uppercase()}-${session.sheetCode.take(4).uppercase()}"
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
                "allowReportDownload" to session.allowReportDownload,
                "attemptNumber" to session.attemptNumber,
                "generatedSheetNumber" to session.generatedSheetNumber,
                "leaderboardSuspended" to false,
                "verificationCode" to verificationCode,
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

    suspend fun getLeaderboard(
        sheetId: String?,
        limit: Int,
        scope: String = "global",
        subjectId: String? = null
    ): Result<List<LeaderboardEntry>> = runCatching {
        val uid = requireUid()
        val configSnap = db.collection("app_config").document("public_settings").get().await()
        if (configSnap.getBoolean("leaderboardEnabled") == false) {
            return@runCatching emptyList()
        }
        var query = db.collection("quiz_results").whereEqualTo("published", true)
        if (!sheetId.isNullOrBlank()) {
            query = query.whereEqualTo("sheetId", sheetId)
        } else if (!subjectId.isNullOrBlank()) {
            query = query.whereEqualTo("subjectId", subjectId)
        }
        val nowMs = System.currentTimeMillis()
        val cutoffMs = when (scope.lowercase()) {
            "weekly" -> nowMs - 7L * 24L * 3600L * 1000L
            "monthly" -> nowMs - 30L * 24L * 3600L * 1000L
            else -> 0L
        }
        val docs = query.limit(250).get().await()
            .toObjects(QuizResult::class.java)
            .filter { res ->
                !res.leaderboardSuspended &&
                    (cutoffMs == 0L || (res.createdAt?.toDate()?.time ?: 0L) >= cutoffMs)
            }
        val grouped = docs.groupBy { it.userId }.mapNotNull { (userId, rows) ->
            if (userId.isBlank() || rows.isEmpty()) return@mapNotNull null
            val best = rows.maxByOrNull { it.percentage } ?: rows.first()
            LeaderboardEntry(
                rank = 0,
                maskedName = if (userId == uid) "You (${userId.take(4)})" else "Student ${userId.takeLast(4).uppercase()}",
                isCurrentUser = userId == uid,
                sheetId = sheetId ?: subjectId,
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
        val (userDoc, resultsCount, txCount) = coroutineScope {
            val userDef = async { db.collection("users").document(uid).get().await() }
            val resDef = async { db.collection("quiz_results").whereEqualTo("userId", uid).get().await().size() }
            val txDef = async { db.collection("wallet_transactions").whereEqualTo("userId", uid).get().await().size() }
            Triple(userDef.await(), resDef.await(), txDef.await())
        }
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

    suspend fun persistGeminiDiagnostics(snapshot: GeminiDiagnosticsSnapshot): Result<Unit> = runCatching {
        requireUid()
        val overallStatus = when {
            snapshot.liveState == GeminiLiveConnectionState.CONNECTED || snapshot.restStatus == "connected" -> "connected"
            snapshot.liveState == GeminiLiveConnectionState.ERROR || snapshot.restStatus == "error" -> "error"
            !snapshot.hasKeyConfigured -> "not_configured"
            else -> "idle"
        }
        val safeSummary = GeminiDiagnosticsSanitizer.sanitize(
            snapshot.safeErrorMessage.ifBlank { snapshot.restMessage }.ifBlank { snapshot.liveState.name }
        ).take(200)
        db.collection("integration_status").document("gemini").set(
            mapOf(
                "provider" to "gemini",
                "status" to overallStatus,
                "restStatus" to snapshot.restStatus,
                "liveWebSocketStatus" to snapshot.liveState.name,
                "maskedKeyHint" to snapshot.maskedKeyHint,
                "modelName" to snapshot.restModel,
                "restModel" to snapshot.restModel,
                "liveModel" to snapshot.liveModel,
                "latencyMs" to snapshot.restLatencyMs,
                "restLatencyMs" to snapshot.restLatencyMs,
                "liveHandshakeMs" to snapshot.wsHandshakeRttMs,
                "liveTextLatencyMs" to snapshot.geminiTextRttMs,
                "lastCloseCode" to (snapshot.lastCloseCode?.toLong() ?: 0L),
                "lastErrorCategory" to snapshot.errorCategory.name,
                "checkedAtMs" to snapshot.lastCheckedAtMs,
                "lastMessage" to safeSummary,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    suspend fun testGeminiConnection(
        apiKey: String?,
        modelName: String,
        liveModel: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL
    ): Result<String> = runCatching {
        requireUid()
        val effectiveKey = apiKey?.trim()?.takeIf { it.isNotBlank() }
            ?: SecureApiKeyStore.getKey(context, "gemini")
            ?: error("Enter a Gemini API key first.")

        val startedAt = System.currentTimeMillis()
        val res = GeminiDirectClient.testConnection(effectiveKey, modelName, liveModel)
        val latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        val checkedAtMs = System.currentTimeMillis()
        val docRef = db.collection("integration_status").document("gemini")
        val hint = SecureApiKeyStore.maskedHint(effectiveKey)
        if (res.isSuccess) {
            val status = res.getOrThrow()
            val wsOk = status.contains("WebSocket", ignoreCase = true)
            val restOk = status.contains("REST", ignoreCase = true)
            SecureApiKeyStore.saveKey(context, "gemini", effectiveKey)
            docRef.set(
                mapOf(
                    "provider" to "gemini",
                    "status" to "connected",
                    "restStatus" to if (restOk) "connected" else "error",
                    "liveWebSocketStatus" to if (wsOk) "CONNECTED" else "ERROR",
                    "maskedKeyHint" to hint,
                    "modelName" to modelName,
                    "restModel" to modelName,
                    "liveModel" to liveModel,
                    "latencyMs" to latencyMs,
                    "restLatencyMs" to latencyMs,
                    "checkedAtMs" to checkedAtMs,
                    "lastMessage" to "$status • ${latencyMs}ms",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            "$status (${latencyMs}ms)"
        } else {
            val errMsg = GeminiDiagnosticsSanitizer.sanitize(res.exceptionOrNull()?.localizedMessage)
                .ifBlank { "Gemini connection failed" }
            docRef.set(
                mapOf(
                    "provider" to "gemini",
                    "status" to "error",
                    "restStatus" to "error",
                    "liveWebSocketStatus" to "ERROR",
                    "maskedKeyHint" to hint,
                    "modelName" to modelName,
                    "restModel" to modelName,
                    "liveModel" to liveModel,
                    "latencyMs" to latencyMs,
                    "checkedAtMs" to checkedAtMs,
                    "lastMessage" to errMsg.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            error(errMsg)
        }
    }

    suspend fun testImageBBConnection(apiKey: String?): Result<String> = runCatching {
        requireUid()
        val effectiveKey = apiKey?.trim()?.takeIf { it.isNotBlank() }
            ?: SecureApiKeyStore.getKey(context, "imagebb")
            ?: error("Enter an ImgBB API key first.")

        val startedAt = System.currentTimeMillis()
        val res = ImgBbDirectClient.testConnection(effectiveKey)
        val latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        val checkedAtMs = System.currentTimeMillis()
        val docRef = db.collection("integration_status").document("imagebb")
        if (res.isSuccess) {
            SecureApiKeyStore.saveKey(context, "imagebb", effectiveKey)
            docRef.set(
                mapOf(
                    "provider" to "imagebb",
                    "status" to "connected",
                    "maskedKeyHint" to SecureApiKeyStore.maskedHint(effectiveKey),
                    "latencyMs" to latencyMs,
                    "checkedAtMs" to checkedAtMs,
                    "lastMessage" to "Live upload handshake OK (${latencyMs}ms)",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            "connected (${latencyMs}ms)"
        } else {
            val errMsg = res.exceptionOrNull()?.localizedMessage ?: "ImgBB connection failed"
            docRef.set(
                mapOf(
                    "provider" to "imagebb",
                    "status" to "error",
                    "maskedKeyHint" to SecureApiKeyStore.maskedHint(effectiveKey),
                    "latencyMs" to latencyMs,
                    "checkedAtMs" to checkedAtMs,
                    "lastMessage" to errMsg.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            error(errMsg)
        }
    }

    suspend fun removeIntegrationSecret(provider: String): Result<Unit> = runCatching {
        requireUid()
        val clean = provider.trim().lowercase()
        SecureApiKeyStore.removeKey(context, clean)
        val resetPayload = mutableMapOf<String, Any>(
            "provider" to clean,
            "status" to "not_configured",
            "maskedKeyHint" to "",
            "lastMessage" to "Removed",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (clean == "gemini") {
            resetPayload["restStatus"] = "not_configured"
            resetPayload["liveWebSocketStatus"] = "NOT_CONFIGURED"
            resetPayload["lastErrorCategory"] = "NONE"
            resetPayload["lastCloseCode"] = 0L
        }
        db.collection("integration_status").document(clean).set(
            resetPayload,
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
        publishNow: Boolean,
        modelName: String = GeminiModelCatalog.DEFAULT_REST_MODEL,
        liveModelName: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL,
        systemPrefix: String = "",
        defaultMarks: Double = 1.0,
        requireExplanations: Boolean = true,
        questionConfig: QuestionGenConfig? = null
    ): Result<AdminGeneratedQuizResult> = runCatching {
        val uid = requireUid()
        val geminiKey = SecureApiKeyStore.getKey(context, "gemini")
            ?: error("Configure Gemini API key in Gemini Live & AI Settings first.")
        val baseCfg = (questionConfig ?: QuestionGenConfig(
            questionCount = questionCount,
            difficulty = difficulty,
            language = language,
            marksPerQuestion = defaultMarks
        )).copy(
            questionCount = questionCount.coerceIn(1, 10),
            difficulty = difficulty,
            language = language
        ).normalized()

        val (solved, transportUsed) = GeminiDirectClient.generateQuizQuestions(
            apiKey = geminiKey,
            topic = topic,
            difficulty = baseCfg.difficulty,
            language = baseCfg.language,
            questionCount = baseCfg.questionCount,
            modelName = modelName,
            liveModelName = liveModelName,
            systemPrefix = systemPrefix,
            requireExplanations = requireExplanations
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
        val effectiveMarks = baseCfg.marksPerQuestion.coerceAtLeast(0.5)
        val perQSec = baseCfg.effectivePerQuestionSeconds()
        val sheetDurationSec = baseCfg.effectiveTotalExamSeconds().coerceAtLeast(30L)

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
                    "language" to baseCfg.language,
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
                    "difficulty" to baseCfg.difficulty,
                    "marks" to effectiveMarks,
                    "negativeMarks" to baseCfg.negativeMarks,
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
                "durationSeconds" to sheetDurationSec,
                "perQuestionSeconds" to perQSec,
                "autoAdvanceOnQuestionTimeout" to baseCfg.autoAdvanceOnQuestionTimeout,
                "markTimeoutUnansweredAsSkipped" to baseCfg.markTimeoutUnansweredAsSkipped,
                "allowQuestionBackNav" to baseCfg.allowQuestionBackNav,
                "randomizeQuestionOrder" to baseCfg.randomizeQuestionOrder,
                "randomizeOptions" to baseCfg.randomizeOptions,
                "generationMode" to baseCfg.generationMode,
                "marksPerQuestion" to effectiveMarks,
                "negativeMarks" to baseCfg.negativeMarks,
                "passPercentage" to baseCfg.passPercentage.toLong(),
                "delayedResultRelease" to baseCfg.delayedResultRelease,
                "certificateEnabled" to baseCfg.certificateEnabled,
                "attemptLimit" to 10L,
                "answerPolicy" to baseCfg.answerPolicy,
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
            solvedQuestions = finalSolved,
            transport = transportUsed
        )
    }

    suspend fun adminSolveQuestionWithGemini(
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        modelName: String = GeminiModelCatalog.DEFAULT_REST_MODEL,
        liveModelName: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL,
        systemPrefix: String = ""
    ): Result<AdminSolvedSingleQuestion> = runCatching {
        requireUid()
        val geminiKey = SecureApiKeyStore.getKey(context, "gemini")
            ?: error("Configure Gemini API key in Gemini Live & AI Settings first.")
        GeminiDirectClient.solveQuestion(
            apiKey = geminiKey,
            questionText = questionText,
            optionA = optionA,
            optionB = optionB,
            optionC = optionC,
            optionD = optionD,
            modelName = modelName,
            liveModelName = liveModelName,
            systemPrefix = systemPrefix
        ).getOrThrow()
    }

    suspend fun explainQuestionWithGemini(
        questionText: String,
        selectedOption: String?,
        correctOption: String,
        existingExplanation: String,
        languageCode: String,
        modelName: String = GeminiModelCatalog.DEFAULT_REST_MODEL,
        liveModelName: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL,
        systemPrefix: String = ""
    ): Result<GeminiGenerationOutput> = runCatching {
        requireUid()
        val geminiKey = SecureApiKeyStore.getKey(context, "gemini")
            ?: error("Gemini API key is not configured on this device. Ask Admin to connect Gemini in Gemini Live & AI Settings.")
        GeminiDirectClient.explainQuestion(
            apiKey = geminiKey,
            questionText = questionText,
            selectedOption = selectedOption,
            correctOption = correctOption,
            existingExplanation = existingExplanation,
            languageCode = languageCode,
            modelName = modelName,
            liveModelName = liveModelName,
            systemPrefix = systemPrefix
        ).getOrThrow()
    }
}
