package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uid: String = "",
    val displayName: String = "",
    val fullName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val photoURL: String? = null,
    val phone: String? = null,
    val phoneNumber: String? = null,
    val authProvider: String = "email",
    val role: String = "user",
    val accountStatus: String = "active",
    val preferredLanguage: String = "en",
    val status: String = "active",
    val fcmOptIn: Boolean = false,
    val smsOptIn: Boolean = false,
    val emailVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveName: String
        get() = fullName.ifBlank { displayName }

    val effectivePhoto: String?
        get() = photoURL ?: photoUrl

    val effectivePhone: String?
        get() = phoneNumber ?: phone

    val isSuspended: Boolean
        get() = status == "suspended" || accountStatus == "suspended"
}

@Keep
@IgnoreExtraProperties
data class UserPreferencesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeId: String = "midnight_navy",
    val themeMode: String = "system",
    val language: String = "en",
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val textScale: Double = 1.0,
    val notifyExams: Boolean = true,
    val notifyResults: Boolean = true,
    val notifyAnnouncements: Boolean = true,
    val notifySupport: Boolean = true,
    val accentPreset: String = "default",
    val quietHoursEnabled: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubjectItem(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameBn: String = "",
    val descriptionEn: String = "",
    val descriptionBn: String = "",
    val iconName: String = "school",
    val colorHex: String = "#F5B942",
    val order: Long = 0L,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val nameEn: String = "",
    val nameBn: String = "",
    val parentId: String? = null,
    val order: Long = 0L,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizSheet(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val categoryId: String? = null,
    val bankId: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val descriptionEn: String = "",
    val descriptionBn: String = "",
    val syllabusEn: String? = null,
    val syllabusBn: String? = null,
    val questionCount: Long = 10L,
    val durationSeconds: Long = 600L,
    val marksPerQuestion: Double = 1.0,
    val negativeMarks: Double = 0.0,
    val passPercentage: Long = 40L,
    val attemptLimit: Long = 3L,
    val answerPolicy: String = "lock_on_first_select",
    val pauseOnNetworkLoss: Boolean = false,
    val delayedResultRelease: Boolean = false,
    val resultReleaseAt: Timestamp? = null,
    val difficulty: String = "mixed",
    val language: String = "bilingual",
    val accessType: String = "free",
    val priceBdt: Double = 0.0,
    val rewardBdt: Double = 0.0,
    val learningPointsCost: Long = 0L,
    val aiPersonalized: Boolean = false,
    val featured: Boolean = false,
    val dailyChallenge: Boolean = false,
    val certificateEnabled: Boolean = false,
    val status: String = "published",
    val sheetCode: String = "",
    val startsAt: Timestamp? = null,
    val endsAt: Timestamp? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SessionQuestion(
    val questionId: String = "",
    val order: Long = 0L,
    val questionTextEn: String = "",
    val questionTextBn: String = "",
    val optionAEn: String = "",
    val optionBEn: String = "",
    val optionCEn: String = "",
    val optionDEn: String = "",
    val optionABn: String = "",
    val optionBBn: String = "",
    val optionCBn: String = "",
    val optionDBn: String = "",
    val imageUrl: String? = null,
    val marks: Double = 1.0,
    val negativeMarks: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class QuizSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sheetId: String = "",
    val sheetCode: String = "",
    val subjectId: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val answerPolicy: String = "lock_on_first_select",
    val pauseOnNetworkLoss: Boolean = false,
    val durationSeconds: Long = 600L,
    val marksPerQuestion: Double = 1.0,
    val negativeMarks: Double = 0.0,
    val questionCount: Long = 0L,
    val acceptedCount: Long = 0L,
    val status: String = "in_progress",
    val questions: List<SessionQuestion> = emptyList(),
    @ServerTimestamp val startedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    val submittedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizResponse(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val selectedOption: String = "",
    val locked: Boolean = true,
    @ServerTimestamp val answeredAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val sheetId: String = "",
    val sheetCode: String = "",
    val subjectId: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val score: Double = 0.0,
    val totalMarks: Double = 0.0,
    val percentage: Double = 0.0,
    val correctCount: Long = 0L,
    val incorrectCount: Long = 0L,
    val skippedCount: Long = 0L,
    val timeTakenSeconds: Long = 0L,
    val accuracy: Double = 0.0,
    val passed: Boolean = false,
    val published: Boolean = true,
    val answersReleased: Boolean = true,
    val certificateEnabled: Boolean = false,
    val rewardEarnedBdt: Double = 0.0,
    val rank: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnswerReviewItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val order: Long = 0L,
    val questionTextEn: String = "",
    val questionTextBn: String = "",
    val selectedOption: String? = null,
    val correctOption: String = "",
    val status: String = "skipped",
    val explanationEn: String = "",
    val explanationBn: String = "",
    val marksDelta: Double = 0.0,
    val answersReleased: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class ActivityItem(
    @DocumentId val id: String = "",
    val type: String = "quiz_started",
    val titleEn: String = "",
    val titleBn: String = "",
    val subtitleEn: String = "",
    val subtitleBn: String = "",
    val refId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val bodyEn: String = "",
    val bodyBn: String = "",
    val category: String = "announcements",
    val deepLink: String? = null,
    val read: Boolean = false,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GlobalAnnouncement(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val bodyEn: String = "",
    val bodyBn: String = "",
    val category: String = "announcements",
    val deepLink: String? = null,
    val status: String = "sent",
    val targetAudience: String = "all",
    val targetUserId: String? = null,
    val scheduledAtMs: Long = 0L,
    val sentAtMs: Long = 0L,
    val deliveredCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BannerItem(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val subtitleEn: String = "",
    val subtitleBn: String = "",
    val imageUrl: String = "",
    val deepLink: String = "",
    val placement: String = "home",
    val order: Long = 0L,
    val language: String = "all",
    val active: Boolean = true,
    val startAt: Timestamp? = null,
    val endAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val category: String = "general",
    val priority: String = "normal",
    val status: String = "open",
    val assignedTo: String? = null,
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val userId: String = "",
    val senderId: String = "",
    val senderRole: String = "user",
    val text: String = "",
    val attachmentUrl: String? = null,
    val attachmentName: String? = null,
    val internalNote: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardLedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val programId: String = "",
    val type: String = "eligible_pending",
    val amountLabel: String = "",
    val noteEn: String = "",
    val noteBn: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PackUnlockItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sheetId: String = "",
    val source: String = "coupon",
    val referenceId: String = "",
    val priceBdtSnapshot: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningPointsAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val availablePoints: Long = 0L,
    val totalEarned: Long = 0L,
    val totalRedeemed: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningPointsLedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "grant",
    val pointsDelta: Long = 0L,
    val reasonEn: String = "",
    val reasonBn: String = "",
    val refId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EducationalBenefit(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val descriptionEn: String = "",
    val descriptionBn: String = "",
    val pointsCost: Long = 0L,
    val targetSheetId: String = "",
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class AppPublicConfig(
    @DocumentId val id: String = "",
    val defaultTheme: String = "midnight_navy",
    val enabledThemes: List<String> = listOf(
        "midnight_navy",
        "royal_indigo",
        "emerald_focus",
        "light_academic",
        "sunset_coral"
    ),
    val accentPreset: String = "default",
    val homeSectionOrder: List<String> = emptyList(),
    val showWalletShortcut: Boolean = true,
    val showLeaderboardShortcut: Boolean = true,
    val sliderEnabled: Boolean = true,
    val walletEnabled: Boolean = true,
    val backupConnected: Boolean = false,
    val rewardsEnabled: Boolean = false,
    val learningPointsEnabled: Boolean = false,
    val educationalBenefitsEnabled: Boolean = false,
    val leaderboardEnabled: Boolean = true,
    val paymentGatewayConfigured: Boolean = false,
    val maintenanceMode: Boolean = false,
    val maintenanceMessageEn: String = "",
    val maintenanceMessageBn: String = "",
    val termsEn: String = "",
    val termsBn: String = "",
    val privacyEn: String = "",
    val privacyBn: String = "",
    val faqEn: String = "",
    val faqBn: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicCouponItem(
    @DocumentId val id: String = "",
    val code: String = "",
    val descriptionEn: String = "",
    val descriptionBn: String = "",
    val benefitType: String = "pack_unlock",
    val targetSheetId: String = "",
    val maxUses: Long = 0L,
    val usedCount: Long = 0L,
    val active: Boolean = true
)

@Keep
data class LeaderboardEntry(
    val rank: Int = 0,
    val maskedName: String = "",
    val isCurrentUser: Boolean = false,
    val sheetId: String? = null,
    val titleEn: String = "",
    val titleBn: String = "",
    val bestPercentage: Double = 0.0,
    val avgAccuracy: Double = 0.0,
    val bestScore: Double = 0.0,
    val totalMarks: Double = 0.0,
    val attemptsCount: Int = 0,
    val bestTimeSeconds: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class WalletConfig(
    @DocumentId val id: String = "wallet_settings",
    val walletEnabled: Boolean = true,
    val autoVerifyEnabled: Boolean = true,
    val minDeposit: Double = 20.0,
    val maxDeposit: Double = 50000.0,
    val defaultDepositAmount: Double = 50.0,
    val minWithdraw: Double = 100.0,
    val maxWithdraw: Double = 25000.0,
    val quickDepositAmounts: List<Double> = listOf(50.0, 100.0, 200.0, 500.0),
    val providerNumbers: Map<String, String> = mapOf(
        "bkash" to "01812-345678",
        "nagad" to "01712-345678",
        "rocket" to "01912-3456789",
        "upay" to "01612-345678"
    ),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val addMoneyBalance: Double = 0.0,
    val rewardBalance: Double = 0.0,
    val totalBalance: Double = 0.0,
    val verified: Boolean = true,
    val hasWithdrawPin: Boolean = false,
    val savedMethod: String = "",
    val savedAccountNumber: String = "",
    val savedAccountMasked: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "deposit",
    val direction: String = "credit",
    val amount: Double = 0.0,
    val provider: String = "",
    val trxId: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val status: String = "completed",
    val refId: String = "",
    val balanceAfter: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DepositRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val provider: String = "bkash",
    val amount: Double = 0.0,
    val trxId: String = "",
    val senderNumber: String = "",
    val merchantNumber: String = "",
    val status: String = "pending",
    val autoVerified: Boolean = false,
    val verifiedBy: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val provider: String = "bkash",
    val accountNumber: String = "",
    val accountMasked: String = "",
    val amount: Double = 0.0,
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AutoPaymentRecord(
    @DocumentId val id: String = "",
    val provider: String = "bkash",
    val trxId: String = "",
    val amount: Double = 0.0,
    val senderNumber: String = "",
    val note: String = "",
    val status: String = "unused",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemBackupItem(
    @DocumentId val id: String = "",
    val usersCount: Long = 0L,
    val subjectsCount: Long = 0L,
    val quizSheetsCount: Long = 0L,
    val questionsCount: Long = 0L,
    val bannersCount: Long = 0L,
    val pendingDepositsCount: Long = 0L,
    val pendingWithdrawalsCount: Long = 0L,
    val totalWalletBalanceBdt: Double = 0.0,
    val triggeredBy: String = "",
    val syncedAtMs: Long = 0L,
    val status: String = "completed",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IntegrationStatusItem(
    @DocumentId val id: String = "",
    val provider: String = "",
    val status: String = "not_configured",
    val maskedKeyHint: String = "",
    val modelName: String = "",
    val schedule: String = "daily",
    val lastMessage: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
data class AdminSolvedQuestionItem(
    val number: Int = 0,
    val id: String = "",
    val questionTextEn: String = "",
    val questionTextBn: String = "",
    val optionAEn: String = "",
    val optionBEn: String = "",
    val optionCEn: String = "",
    val optionDEn: String = "",
    val correctOption: String = "",
    val explanationEn: String = "",
    val explanationBn: String = ""
)

@Keep
data class AdminGeneratedQuizResult(
    val sheetId: String = "",
    val sheetCode: String = "",
    val subjectId: String = "",
    val bankId: String = "",
    val title: String = "",
    val status: String = "published",
    val questionCount: Int = 0,
    val solvedQuestions: List<AdminSolvedQuestionItem> = emptyList()
)

@Keep
data class AdminSolvedSingleQuestion(
    val correctOption: String = "",
    val answerText: String = "",
    val explanationEn: String = "",
    val explanationBn: String = ""
)

@Keep
data class AdminManagedUser(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val role: String = "user",
    val status: String = "active",
    val emailVerified: Boolean = false,
    val disabled: Boolean = false,
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class QuestionReportItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val sheetId: String = "",
    val sessionId: String = "",
    val reason: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FcmInstallationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val token: String = "",
    val platform: String = "android",
    val language: String = "en",
    val webPushVapidKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PushNotificationConfig(
    @DocumentId val id: String = "push_settings",
    val webPushVapidKey: String = "BCX3txyGs6unrrcvgk0est6SN7C80YlXBARWgrATafgPz7LUV0H2Pi4SM-rWiipjcQWdV7iiJX9btBAgwV7ptgo",
    val pushEnabled: Boolean = true,
    val autoDispatchScheduled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

