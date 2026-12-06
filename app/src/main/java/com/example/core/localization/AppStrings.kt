package com.example.core.localization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val nativeLabel: String) {
    ENGLISH("en", "English"),
    BANGLA("bn", "বাংলা");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }
val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }

@Composable
fun strings(): AppStrings = LocalAppStrings.current

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.BANGLA -> BanglaStrings
}

fun bilingualText(en: String, bn: String, lang: AppLanguage): Pair<String, String?> {
    return when (lang) {
        AppLanguage.BANGLA -> if (bn.isNotBlank()) bn to null else en to "English fallback"
        AppLanguage.ENGLISH -> if (en.isNotBlank()) en to null else bn to "বাংলা fallback"
    }
}

fun formatNumberForLanguage(value: Number, lang: AppLanguage): String {
    val raw = value.toString()
    if (lang != AppLanguage.BANGLA) return raw
    val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString {
        for (ch in raw) {
            if (ch in '0'..'9') append(bnDigits[ch - '0']) else append(ch)
        }
    }
}

fun formatBdtPrice(amountBdt: Double, lang: AppLanguage): String {
    val safe = if (amountBdt.isFinite() && amountBdt > 0.0) amountBdt else 0.0
    return if (safe % 1.0 == 0.0) {
        "৳${formatNumberForLanguage(safe.toLong(), lang)}"
    } else {
        val numeric = String.format(java.util.Locale.US, "%.2f", safe)
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val out = if (lang == AppLanguage.BANGLA) {
            numeric.map { ch -> if (ch in '0'..'9') bnDigits[ch - '0'] else ch }.joinToString("")
        } else numeric
        "৳$out"
    }
}

fun localizedOptionLabel(canonicalKey: String, lang: AppLanguage): String {
    if (lang != AppLanguage.BANGLA) return canonicalKey.uppercase()
    return when (canonicalKey.uppercase()) {
        "A" -> "ক"
        "B" -> "খ"
        "C" -> "গ"
        "D" -> "ঘ"
        else -> canonicalKey.uppercase()
    }
}

interface AppStrings {
    val appName: String
    val tagline: String
    val navHome: String
    val navExplore: String
    val navResults: String
    val navNotifications: String
    val navProfile: String
    val welcomeTitle: String
    val welcomeSubtitle: String
    val chooseLanguage: String
    val continueBtn: String
    val signInTitle: String
    val signInSubtitle: String
    val signInWithGoogle: String
    val emailAuthTitle: String
    val emailAuthNotConfigured: String
    val facebookAuthTitle: String
    val facebookAuthNotConfigured: String
    val verifyEmailTitle: String
    val verifyEmailBody: String
    val resendVerification: String
    val iHaveVerified: String
    val openEmailApp: String
    val changeEmailSignOut: String
    val accountBlockedTitle: String
    val accountBlockedBody: String
    val greetingHello: String
    val quickContinue: String
    val quickExplore: String
    val quickResults: String
    val quickActivity: String
    val subjectsTitle: String
    val featuredQuizzes: String
    val recentQuizzes: String
    val upcomingExams: String
    val dailyChallenge: String
    val recentResult: String
    val rewardsTitle: String
    val announcementsTitle: String
    val needHelpTitle: String
    val openSupport: String
    val searchQuizzesHint: String
    val filterAll: String
    val filterFree: String
    val filterApproved: String
    val difficultyEasy: String
    val difficultyMedium: String
    val difficultyHard: String
    val quizDetails: String
    val rulesTitle: String
    val durationLabel: String
    val questionsLabel: String
    val marksLabel: String
    val negativeMarksLabel: String
    val attemptLimitLabel: String
    val answerPolicyLabel: String
    val lockOnFirstSelectDesc: String
    val editableUntilSubmitDesc: String
    val networkLossWarning: String
    val startQuizBtn: String
    val showQrCodeBtn: String
    val sheetCodeLabel: String
    val lookupByCode: String
    val enterSheetCode: String
    val answerLockedNotice: String
    val answerEditableNotice: String
    val submitQuizBtn: String
    val confirmSubmitTitle: String
    val confirmSubmitBody: String
    val exitExamTitle: String
    val exitExamBody: String
    val cancel: String
    val confirm: String
    val retry: String
    val loading: String
    val emptyTitle: String
    val emptySubtitle: String
    val offlineBanner: String
    val scoreLabel: String
    val correctLabel: String
    val incorrectLabel: String
    val skippedLabel: String
    val accuracyLabel: String
    val timeTakenLabel: String
    val passedLabel: String
    val failedLabel: String
    val reviewAnswersBtn: String
    val retakeBtn: String
    val backHomeBtn: String
    val reportQuestionBtn: String
    val delayedReleaseNotice: String
    val totalAttempts: String
    val avgScore: String
    val bestScore: String
    val completedExams: String
    val activityTitle: String
    val notificationsTitle: String
    val markAllRead: String
    val enablePushBanner: String
    val enablePushBtn: String
    val walletTitle: String
    val walletNotice: String
    val redeemCoupon: String
    val couponCodeHint: String
    val profileTitle: String
    val editProfile: String
    val displayNameLabel: String
    val phoneLabel: String
    val saveBtn: String
    val settingsTitle: String
    val themeTitle: String
    val themeModeLabel: String
    val languageLabel: String
    val reduceMotionLabel: String
    val soundLabel: String
    val hapticsLabel: String
    val textSizeLabel: String
    val exportDataBtn: String
    val deleteAccountBtn: String
    val deleteAccountConfirm: String
    val signOutBtn: String
    val supportTitle: String
    val newTicketBtn: String
    val ticketSubjectHint: String
    val messageHint: String
    val attachFileBtn: String
    val sendBtn: String
    val faqTitle: String
    val termsTitle: String
    val privacyTitle: String
    val educationalComplianceNote: String
    // Auth Screens (Reference UI & Complete Flows)
    val brandOnline: String
    val brandQuiz: String
    val mottoLearn: String
    val mottoPractice: String
    val mottoEarn: String
    val loginHeroSubtitle: String
    val continueWithGoogle: String
    val continueWithFacebook: String
    val orDivider: String
    val emailAddressHint: String
    val passwordHint: String
    val confirmPasswordHint: String
    val rememberMe: String
    val forgotPasswordLink: String
    val loginButton: String
    val dontHaveAccount: String
    val registerNowLink: String
    val createAccountPrefix: String
    val createAccountSuffix: String
    val joinQuizRevolutionPrefix: String
    val joinQuizRevolutionHighlight: String
    val fullNameHint: String
    val phoneOptionalHint: String
    val registerButton: String
    val orRegisterWith: String
    val googleShort: String
    val facebookShort: String
    val agreePrefix: String
    val termsAndConditions: String
    val andConjunction: String
    val privacyPolicyLink: String
    val alreadyHaveAccount: String
    val loginLink: String
    val forgotPasswordTitle: String
    val forgotPasswordSubtitle: String
    val sendResetLinkBtn: String
    val backToLoginBtn: String
    val resetLinkSentMsg: String
    val verificationSentMsg: String
    val verificationNotYetMsg: String
    val showPasswordDesc: String
    val hidePasswordDesc: String
    val backButtonDesc: String
    val passwordStrengthWeak: String
    val passwordStrengthMedium: String
    val passwordStrengthStrong: String
    val errNameRequired: String
    val errEmailInvalid: String
    val errPhoneInvalid: String
    val errPasswordWeak: String
    val errPasswordMismatch: String
    val errTermsRequired: String
    val errWrongCredentials: String
    val errEmailInUse: String
    val errUserDisabled: String
    val errTooManyRequests: String
    val errNetwork: String
    val errProviderNotConfigured: String
    val errFacebookNotConfigured: String
    val termsDialogBody: String
    val privacyDialogBody: String
    // V2 Paid Educational Packs (BDT ৳), 5th Theme, Learning Points, Support & Settings Polish
    val filterPaidPacks: String
    val paidPackLabel: String
    val unlockedBadge: String
    val unlockPackTitle: String
    val unlockPackBtn: String
    val unlockWithCoupon: String
    val unlockWithPoints: String
    val gatewayStatusTitle: String
    val gatewayStatusBody: String
    val agreeRulesCheckbox: String
    val continueLearningTitle: String
    val resumeBtn: String
    val newlyPublishedTitle: String
    val streakSummaryTitle: String
    val sunsetCoralTheme: String
    val accentColorTitle: String
    val notifPrefsTitle: String
    val notifExamsLabel: String
    val notifResultsLabel: String
    val notifAnnouncementsLabel: String
    val notifSupportLabel: String
    val quietHoursLabel: String
    val openOsNotifSettings: String
    val changePasswordBtn: String
    val changePasswordSentMsg: String
    val aboutLicensesBtn: String
    val aboutLicensesBody: String
    val connectedProvidersLabel: String
    val memberSinceLabel: String
    val certificatesEarnedLabel: String
    val learningPointsTitle: String
    val learningPointsNotCashBadge: String
    val availablePointsLabel: String
    val totalEarnedLabel: String
    val totalRedeemedLabel: String
    val benefitsCatalogTitle: String
    val redeemBenefitBtn: String
    val pointsLedgerTitle: String
    val archiveBtn: String
    val learningBenefitsFilter: String
    val closeTicketBtn: String
    val reopenTicketBtn: String
    val attachPdfOrImageBtn: String
    val shareCertificateBtn: String
    val subjectAnalyticsTitle: String
    val searchResultsHint: String
    val filterPassed: String
    val filterFailed: String
    val sortNewest: String
    val sortPopular: String
    val sortDifficulty: String
    val scanQrBtn: String
    val qrScannerTitle: String
    val qrScannerHint: String
    val scanFromGalleryBtn: String
    val cameraPermissionDenied: String
    val grantPermissionBtn: String
    val qrNotFoundMsg: String
    val leaderboardTitle: String
    val leaderboardEmpty: String
    val rankLabel: String
    val allQuizzesFilter: String
    val topPerformersSubtitle: String
    val youBadge: String
    val recentSearchesTitle: String
    val clearLabel: String
    val changeAvatarBtn: String
    val printCertificateBtn: String
    val availableCouponsTitle: String
    val applyCouponBtn: String
    val navWallet: String
    val continueWithGithub: String
    val githubShort: String
    val walletHomeHello: String
    val yourWalletBalance: String
    val viewDetailsBtn: String
    val addMoneyBtn: String
    val withdrawBtn: String
    val couponsQuickBtn: String
    val playQuizEarnTitle: String
    val playQuizEarnSubtitle: String
    val walletDashboardTitle: String
    val availableBalanceLabel: String
    val verifiedBadgeLabel: String
    val addMoneyBalanceLabel: String
    val rewardBalanceLabel: String
    val recentTransactionsTitle: String
    val choosePaymentMethod: String
    val enterAmountLabel: String
    val enterCustomAmountHint: String
    val proceedToPayBtn: String
    val paymentTitle: String
    val sendMoneyToLabel: String
    val copyNumberBtn: String
    val copyAmountBtn: String
    val transactionIdLabel: String
    val trxIdHint: String
    val pasteBtn: String
    val verifyPaymentBtn: String
    val autoVerifyHint: String
    val paymentSuccessTitle: String
    val addedToWalletMsg: String
    val newBalanceLabel: String
    val backToWalletBtn: String
    val verifiedByFirebaseLabel: String
    val depositPendingTitle: String
    val depositPendingDesc: String
    val withdrawMoneyTitle: String
    val minimumWithdrawLabel: String
    val requestWithdrawBtn: String
    val selectMethodTitle: String
    val instantBadge: String
    val nextBtn: String
    val savedPayoutMethodTitle: String
    val accountNumberLabel: String
    val withdrawPinLabel: String
    val currentPinLabel: String
    val savePayoutPinBtn: String
    val confirmWithdrawalTitle: String
    val methodLabel: String
    val amountLabel: String
    val accountLabel: String
    val withdrawProcessingNotice: String
    val confirmRequestBtn: String
    val withdrawalStatusTitle: String
    val requestSubmittedTitle: String
    val requestSubmittedDesc: String
    val trackStatusBtn: String
    val payWithWalletBtn: String
    val rewardPrizeLabel: String
    val rewardWonLabel: String
    val insufficientWalletBalance: String
    val walletDisabledNotice: String
    val copiedToClipboardMsg: String
    val aiAutoQuizTitle: String
    val aiAutoQuizSubtitle: String
    val generateAiQuizBtn: String
    val quizTopicHint: String
    val generatingQuizLabel: String
    val adminPortalTitle: String
    val adminPortalSubtitle: String
    val pendingDepositsTab: String
    val pendingWithdrawalsTab: String
    val walletConfigTab: String
    val addAdminByEmailLabel: String
    val grantAdminBtn: String
    val backupSyncTab: String
    val connectBackupBtn: String
    val disconnectBackupBtn: String
    val syncBackupNowBtn: String
    val authSliderMaxWarning: String
    val placementLabel: String
    val approveBtn: String
    val rejectBtn: String
    val addAutoPayBtn: String
    val userPortalLabel: String
    val adminPortalLabel: String
    val switchToUserPortalBtn: String
    val switchToAdminPortalBtn: String
    val adminRoleChip: String
    val adminOverviewTab: String
    val pendingCountLabel: String
    val quickManageTitle: String
    val geminiAiStudioTab: String
    val adminAiStudioSubtitle: String
    val generateAndSolveBtn: String
    val solveCustomQuestionBtn: String
    val solvedResultTitle: String
    val correctAnswerLabel: String
    val explanationLabel: String
    val publishQuizNowLabel: String
    val questionInputHint: String
    val solvedQuestionsReadyLabel: String
    val playQuizLabel: String
    val slidersTabLabel: String
    val adminsTabLabel: String
    val adminDrawerMenuDesc: String
    val adminUsersTab: String
    val adminSubjectsQuizzesTab: String
    val adminSupportNoticesTab: String
    val adminAppSettingsTab: String
    val banUserBtn: String
    val unbanUserBtn: String
    val deleteUserBtn: String
    val grantAdminByUidLabel: String
    val grantAdminEmailOrUidHint: String
    val searchUsersHint: String
    val createSubjectTitle: String
    val createQuizTitle: String
    val sendAdminReplyBtn: String
    val publishNoticeBtn: String
    val maintenanceModeLabel: String
    val sliderEnabledLabel: String
    val leaderboardEnabledLabel: String
    val v2BadgeLabel: String
    val shareExportBtn: String
    val userBannedBadge: String
    val userActiveBadge: String
    val studentLoginBtn: String
    val studentPortalSessionBanner: String
    val backToAdminPortalBtn: String
    val adminCannotEnterUserRoleMsg: String
    val adminNotificationsTab: String
    val pushScheduleTitle: String
    val sendNowLabel: String
    val scheduleForLaterLabel: String
    val pushScheduledBadge: String
    val pushSentBadge: String
    val pushNowBtn: String
    val editNoticeTitle: String
    val deleteNoticeBtn: String
    val targetAudienceLabel: String
    val targetAllUsersLabel: String
    val targetSpecificUserLabel: String
    val targetUidOrEmailHint: String
    val fcmTokenLabel: String
    val webPushVapidLabel: String
    val registeredDevicesLabel: String
    val refreshTokenBtn: String
    val copyTokenBtn: String
    val pushAutoDispatchLabel: String
    val couponsAdminTitle: String
    val benefitsAdminTitle: String
    val questionReportsTitle: String
    val markReviewedBtn: String
    val markResolvedBtn: String
    val editBannerTitle: String
    val pushPermissionGrantedLabel: String
    val pushPermissionDeniedLabel: String
    val pushChannelActiveDesc: String
    val resendPushBtn: String
    val openNotificationSettingsBtn: String
    val livePushAlertBadge: String
    val openBtn: String
    val dismissBtn: String
    val homeEnablePushTitle: String
    val homeEnablePushSubtitle: String
    val adminOperationsTab: String
    val draftQuestionsTitle: String
    val pendingResultsTitle: String
    val liveSessionsTitle: String
    val auditLogsTitle: String
    val addQuestionBtn: String
    val editSheetBtn: String
    val deleteSheetBtn: String
    val publishResultBtn: String
    val finalizeSessionBtn: String
    val noInternetTitle: String
    val noInternetBody: String
    val checkWifiMobileDataHint: String
    val retryConnectionBtn: String
    val openInternetSettingsBtn: String
    val depositModeLabel: String
    val autoModeLabel: String
    val manualModeLabel: String
    val autoVerifyActiveHint: String
    val manualVerifyActiveHint: String
    val receiptDetailTitle: String
    val receiptIdLabel: String
    val verificationModeLabel: String
    val verificationSourceLabel: String
    val merchantAccountLabel: String
    val senderNumberLabel: String
    val adminNoteLabel: String
    val methodDisabledMsg: String
    val tapForReceiptHint: String
    val enabledMethodsLabel: String
    val connectedSignalLabel: String
    val disconnectedSignalLabel: String
    val latencyLabel: String
    val testAndSaveBtn: String
    val loginSliderSettingsTitle: String
    val enableAuthSliderLabel: String
    val showOnLoginLabel: String
    val showOnRegisterLabel: String
    val autoPlaySliderLabel: String
    val sliderIntervalLabel: String
    val transitionEffectLabel: String
    val swipeEnabledLabel: String
    val showIndicatorsLabel: String
    val infiniteLoopLabel: String
    val wrongOnlyFilterLabel: String
    // V8 Master Spec additions
    val orangePinkTheme: String
    val drawerMenuDesc: String
    val myQuizzesTitle: String
    val savedQuestionsTitle: String
    val achievementsTitle: String
    val contactUsTitle: String
    val streakDaysLabel: String
    val unlockedPacksSection: String
    val inProgressSessionsSection: String
    val completedAttemptsSection: String
    val bookmarkQuestionLabel: String
    val removeBookmarkLabel: String
    val perQuestionTimerLabel: String
    val confirmLockActionBtn: String
    val backwardNavDisabledNotice: String
    val screenProtectionActiveNote: String
    val screenProtectionDisclosure: String
    val dynamicWatermarkLabel: String
    val generationModeLabel: String
    val generationModeCommon: String
    val generationModePersonalized: String
    val paymentsComingSoonTitle: String
    val paymentsUnavailableNotice: String
    val leaderboardScopeGlobal: String
    val leaderboardScopeWeekly: String
    val leaderboardScopeMonthly: String
    val leaderboardScopeCategory: String
    val leaderboardScopeSheet: String
    val leaderboardSuspendedNotice: String
    val verificationCodeLabel: String
    val attemptNumberLabel: String
    val reportDownloadBlockedNotice: String
    val updateAvailableTitle: String
    val forceUpdateTitle: String
    val updateNowBtn: String
    val laterBtn: String
    val phoneRequiredError: String
    val adminCategoriesBankTab: String
    val adminLookupModerationTab: String
    val adminBrandingFlagsTab: String
    val adminReportsDiagnosticsTab: String
    val csvBulkImportTitle: String
    val importCsvBtn: String
    val lookupByCodeOrIdHint: String
    val searchLookupBtn: String
    val suspendLeaderboardBtn: String
    val restoreLeaderboardBtn: String
    val brandingSettingsTitle: String
    val featureFlagsTitle: String
    val diagnosticsHealthTitle: String
    val runDiagnosticsBtn: String
    val exportCsvReportBtn: String
    val ownerContactLabel: String
    val organizationNameLabel: String
    val websiteLabel: String
    val copyUidMsg: String
    val aiExplainBtn: String
    val explainingWithAiLabel: String
    val wsTransportLabel: String
    // Gemini Live & AI Settings + Question Config + Honest Payment labels
    val geminiLiveSettingsTitle: String
    val geminiLiveSettingsSubtitle: String
    val openGeminiLiveSettingsBtn: String
    val restApiStatusLabel: String
    val liveWsStatusLabel: String
    val handshakeRttLabel: String
    val geminiTextRttLabel: String
    val wsConnectBtn: String
    val wsDisconnectBtn: String
    val wsPingCheckBtn: String
    val wsTextTestBtn: String
    val wsReconnectBtn: String
    val saveAndValidateKeyBtn: String
    val clearKeyBtn: String
    val getGeminiKeyBtn: String
    val copyDiagnosticsBtn: String
    val liveModelLabel: String
    val restModelLabel: String
    val diagnosticsPanelTitle: String
    val confirmClearKeyTitle: String
    val confirmClearKeyBody: String
    val questionConfigTitle: String
    val questionConfigSubtitle: String
    val openQuestionConfigBtn: String
    val questionCountSliderLabel: String
    val enablePerQuestionTimerLabel: String
    val perQuestionTimeLabel: String
    val customSecondsLabel: String
    val calculatedDurationLabel: String
    val customTotalDurationLabel: String
    val autoAdvanceTimeoutLabel: String
    val markTimeoutSkippedLabel: String
    val allowBackNavConfigLabel: String
    val randomizeOrderLabel: String
    val randomizeOptionsLabel: String
    val marksPerQuestionLabel: String
    val negativeMarksInputLabel: String
    val passPercentageLabel: String
    val delayedResultLabel: String
    val certificateEnabledLabel: String
    val applyConfigBtn: String
    val resetDefaultsBtn: String
    val gatewayNotConfiguredLabel: String
    val gatewayNotConfiguredNotice: String
}

object EnglishStrings : AppStrings {
    override val appName = "Online Quiz"
    override val tagline = "Learn, Practice & Excel"
    override val navHome = "Home"
    override val navExplore = "Explore"
    override val navResults = "Results"
    override val navNotifications = "Notices"
    override val navProfile = "Profile"
    override val welcomeTitle = "Welcome to Online Quiz"
    override val welcomeSubtitle = "Bilingual academic assessments, instant analytics, and guided answer review for students."
    override val chooseLanguage = "Choose your language"
    override val continueBtn = "Continue"
    override val signInTitle = "Sign in to your study space"
    override val signInSubtitle = "Securely sync your attempts, progress, and certificates across devices."
    override val signInWithGoogle = "Sign in with Google"
    override val emailAuthTitle = "Email & Password"
    override val emailAuthNotConfigured = "Not configured — enable Email/Password provider in Firebase Console to activate."
    override val facebookAuthTitle = "Facebook Login"
    override val facebookAuthNotConfigured = "Not configured — requires Meta Developer App ID and Firebase provider setup."
    override val verifyEmailTitle = "Verify your email"
    override val verifyEmailBody = "Please check your inbox and verify your email address before accessing exams."
    override val resendVerification = "Resend verification email"
    override val iHaveVerified = "I have verified"
    override val openEmailApp = "Open email app"
    override val changeEmailSignOut = "Sign out / switch account"
    override val accountBlockedTitle = "Account Suspended"
    override val accountBlockedBody = "Your account is currently suspended. Contact Support for assistance."
    override val greetingHello = "Welcome back"
    override val quickContinue = "Continue"
    override val quickExplore = "Explore"
    override val quickResults = "Results"
    override val quickActivity = "Activity"
    override val subjectsTitle = "Subjects"
    override val featuredQuizzes = "Featured Quizzes"
    override val recentQuizzes = "Recently Added"
    override val upcomingExams = "Upcoming Exams"
    override val dailyChallenge = "Daily Practice Challenge"
    override val recentResult = "Recent Result"
    override val rewardsTitle = "Educational Incentives"
    override val announcementsTitle = "Announcements"
    override val needHelpTitle = "Need help with an exam?"
    override val openSupport = "Open Support Chat"
    override val searchQuizzesHint = "Search subjects or quizzes..."
    override val filterAll = "All"
    override val filterFree = "Free"
    override val filterApproved = "Approved Access"
    override val difficultyEasy = "Easy"
    override val difficultyMedium = "Medium"
    override val difficultyHard = "Hard"
    override val quizDetails = "Quiz Details"
    override val rulesTitle = "Exam Rules & Policy"
    override val durationLabel = "Duration"
    override val questionsLabel = "Questions"
    override val marksLabel = "Marks / Question"
    override val negativeMarksLabel = "Negative Marking"
    override val attemptLimitLabel = "Attempt Limit"
    override val answerPolicyLabel = "Answer Policy"
    override val lockOnFirstSelectDesc = "Lock on first selection — once you pick an option, it is saved and locked."
    override val editableUntilSubmitDesc = "Editable until submit — you may change selections before final submission."
    override val networkLossWarning = "Timer continues on server if connection drops. Answers already saved are preserved."
    override val startQuizBtn = "Start Exam Now"
    override val showQrCodeBtn = "Show QR / Code"
    override val sheetCodeLabel = "Sheet Code"
    override val lookupByCode = "Join by Code"
    override val enterSheetCode = "Enter Quiz Sheet Code"
    override val answerLockedNotice = "Answer saved and locked"
    override val answerEditableNotice = "Editable until final submit"
    override val submitQuizBtn = "Submit Exam"
    override val confirmSubmitTitle = "Submit Exam?"
    override val confirmSubmitBody = "Unanswered questions will be marked as Skipped. Are you sure you want to submit?"
    override val exitExamTitle = "Leave Exam?"
    override val exitExamBody = "Your server timer will continue running. Previously saved answers are safe."
    override val cancel = "Cancel"
    override val confirm = "Confirm"
    override val retry = "Retry"
    override val loading = "Loading..."
    override val emptyTitle = "Nothing here yet"
    override val emptySubtitle = "Check back soon or try adjusting your filters."
    override val offlineBanner = "Connection interrupted. Showing last synced state."
    override val scoreLabel = "Score"
    override val correctLabel = "Correct"
    override val incorrectLabel = "Incorrect"
    override val skippedLabel = "Skipped"
    override val accuracyLabel = "Accuracy"
    override val timeTakenLabel = "Time Taken"
    override val passedLabel = "Passed"
    override val failedLabel = "Needs Review"
    override val reviewAnswersBtn = "Review Answers"
    override val retakeBtn = "Retake Quiz"
    override val backHomeBtn = "Back to Home"
    override val reportQuestionBtn = "Report Question"
    override val delayedReleaseNotice = "Answer explanations are scheduled for delayed release by your instructor."
    override val totalAttempts = "Attempts"
    override val avgScore = "Avg Score"
    override val bestScore = "Best Score"
    override val completedExams = "Completed"
    override val activityTitle = "Activity Log"
    override val notificationsTitle = "Notifications"
    override val markAllRead = "Mark all read"
    override val enablePushBanner = "Stay informed about upcoming exams and published results."
    override val enablePushBtn = "Enable Push Alerts"
    override val walletTitle = "Rewards & Ledger"
    override val walletNotice = "Verified bKash, Nagad, Rocket & Upay wallet transactions, coupons, and educational incentives. No gambling or wagering."
    override val redeemCoupon = "Redeem Access Coupon"
    override val couponCodeHint = "Enter coupon code"
    override val profileTitle = "Profile & Account"
    override val editProfile = "Edit Profile"
    override val displayNameLabel = "Display Name"
    override val phoneLabel = "Phone (Optional)"
    override val saveBtn = "Save"
    override val settingsTitle = "Settings"
    override val themeTitle = "Visual Theme"
    override val themeModeLabel = "Appearance Mode"
    override val languageLabel = "Language / ভাষা"
    override val reduceMotionLabel = "Reduce Motion"
    override val soundLabel = "Exam Sound Alerts"
    override val hapticsLabel = "Haptic Feedback"
    override val textSizeLabel = "Text Size"
    override val exportDataBtn = "Request Data Export"
    override val deleteAccountBtn = "Request Account Deletion"
    override val deleteAccountConfirm = "This schedules permanent deletion of your profile and exam history."
    override val signOutBtn = "Sign Out"
    override val supportTitle = "Help & Support"
    override val newTicketBtn = "New Support Ticket"
    override val ticketSubjectHint = "Briefly describe your issue"
    override val messageHint = "Write a message..."
    override val attachFileBtn = "Attach Image"
    override val sendBtn = "Send"
    override val faqTitle = "Frequently Asked Questions"
    override val termsTitle = "Terms of Service"
    override val privacyTitle = "Privacy Policy"
    override val educationalComplianceNote = "Free & skill-based educational assessment platform. No paid entry contests or wagering."
    override val brandOnline = "Online"
    override val brandQuiz = "Quiz"
    override val mottoLearn = "Learn"
    override val mottoPractice = "Practice"
    override val mottoEarn = "Earn"
    override val loginHeroSubtitle = "Challenge your knowledge with exciting quizzes!"
    override val continueWithGoogle = "Continue with Google"
    override val continueWithFacebook = "Continue with Facebook"
    override val orDivider = "OR"
    override val emailAddressHint = "Email Address"
    override val passwordHint = "Password"
    override val confirmPasswordHint = "Confirm Password"
    override val rememberMe = "Remember Me"
    override val forgotPasswordLink = "Forgot Password?"
    override val loginButton = "Login"
    override val dontHaveAccount = "Don't have an account?"
    override val registerNowLink = "Register Now"
    override val createAccountPrefix = "Create"
    override val createAccountSuffix = "Account"
    override val joinQuizRevolutionPrefix = "Join the"
    override val joinQuizRevolutionHighlight = "Quiz Revolution!"
    override val fullNameHint = "Full Name"
    override val phoneOptionalHint = "Phone Number (Optional)"
    override val registerButton = "Register"
    override val orRegisterWith = "OR Register with"
    override val googleShort = "Google"
    override val facebookShort = "Facebook"
    override val agreePrefix = "I agree to the"
    override val termsAndConditions = "Terms & Conditions"
    override val andConjunction = "and"
    override val privacyPolicyLink = "Privacy Policy"
    override val alreadyHaveAccount = "Already have an account?"
    override val loginLink = "Login"
    override val forgotPasswordTitle = "Reset Password"
    override val forgotPasswordSubtitle = "Enter your registered email address and we will send you a password reset link."
    override val sendResetLinkBtn = "Send Reset Link"
    override val backToLoginBtn = "Back to Login"
    override val resetLinkSentMsg = "Password reset email sent. Please check your inbox and spam folder."
    override val verificationSentMsg = "Verification email sent. Please check your inbox."
    override val verificationNotYetMsg = "Email is not verified yet. Please click the verification link in your inbox."
    override val showPasswordDesc = "Show password"
    override val hidePasswordDesc = "Hide password"
    override val backButtonDesc = "Back"
    override val passwordStrengthWeak = "Weak"
    override val passwordStrengthMedium = "Medium"
    override val passwordStrengthStrong = "Strong"
    override val errNameRequired = "Please enter your full name (at least 2 characters)."
    override val errEmailInvalid = "Please enter a valid email address."
    override val errPhoneInvalid = "Please enter a valid phone number or leave it blank."
    override val errPasswordWeak = "Password must be at least 8 characters and include letters and numbers."
    override val errPasswordMismatch = "Passwords do not match."
    override val errTermsRequired = "You must agree to the Terms & Conditions and Privacy Policy."
    override val errWrongCredentials = "Incorrect email or password. If you haven't registered yet or signed up with Google/GitHub, tap Register or Forgot Password."
    override val errEmailInUse = "An account with this email address already exists."
    override val errUserDisabled = "This account has been disabled. Contact Support for assistance."
    override val errTooManyRequests = "Too many attempts. Please wait a moment and try again."
    override val errNetwork = "Network connection unavailable. Check your internet and try again."
    override val errProviderNotConfigured = "This sign-in provider is not enabled yet in Firebase Console."
    override val errFacebookNotConfigured = "Facebook Login requires configuring your Meta App ID and Firebase Facebook provider (see README_SETUP.md)."
    override val termsDialogBody = "Online Quiz is a skill-based educational assessment platform. By creating an account you agree to follow fair exam conduct, avoid automated scraping or answer-key tampering, and respect academic integrity. No paid wagering or gambling is permitted."
    override val privacyDialogBody = "We collect your name, email, optional phone number, language preference, and quiz attempt records strictly to authenticate your account, sync exam progress, and publish verified results. Your data is protected by Firebase security rules and never sold."
    override val filterPaidPacks = "Paid Packs (৳)"
    override val paidPackLabel = "Paid Pack"
    override val unlockedBadge = "Unlocked"
    override val unlockPackTitle = "Unlock Educational Pack"
    override val unlockPackBtn = "Unlock Pack"
    override val unlockWithCoupon = "Redeem Pack Coupon"
    override val unlockWithPoints = "Unlock with Learning Points"
    override val gatewayStatusTitle = "Wallet Checkout & Access"
    override val gatewayStatusBody = "Wallet checkout is currently paused by Admin or requires Wallet Add Money (bKash, Nagad, Rocket, Upay). You can also unlock paid educational packs using Admin-issued Coupons or eligible Learning Points."
    override val agreeRulesCheckbox = "I understand the exam rules, duration, and answer lock policy."
    override val continueLearningTitle = "Continue Learning"
    override val resumeBtn = "Resume"
    override val newlyPublishedTitle = "Newly Published"
    override val streakSummaryTitle = "Study Progress"
    override val sunsetCoralTheme = "Sunset Coral"
    override val accentColorTitle = "Accent Highlight"
    override val notifPrefsTitle = "Notification Preferences"
    override val notifExamsLabel = "Exam Reminders"
    override val notifResultsLabel = "Published Results"
    override val notifAnnouncementsLabel = "Announcements"
    override val notifSupportLabel = "Support Replies"
    override val quietHoursLabel = "Quiet Hours (10 PM – 7 AM)"
    override val openOsNotifSettings = "Android Notification Settings"
    override val changePasswordBtn = "Send Password Reset Email"
    override val changePasswordSentMsg = "Password reset instructions sent to your email."
    override val aboutLicensesBtn = "About & Open-Source Licenses"
    override val aboutLicensesBody = "Online Quiz v2.0 — Native Kotlin & Jetpack Compose bilingual assessment platform backed by Firebase Cloud Functions, Firestore, FCM push, and verified Taka (৳) Wallet management."
    override val connectedProvidersLabel = "Connected Sign-In Methods"
    override val memberSinceLabel = "Member Since"
    override val certificatesEarnedLabel = "Certificates"
    override val learningPointsTitle = "Learning Points (Not Cash)"
    override val learningPointsNotCashBadge = "Educational Only • Non-Cash"
    override val availablePointsLabel = "Available Points"
    override val totalEarnedLabel = "Total Earned"
    override val totalRedeemedLabel = "Redeemed"
    override val benefitsCatalogTitle = "Educational Benefits"
    override val redeemBenefitBtn = "Redeem Benefit"
    override val pointsLedgerTitle = "Learning Points History"
    override val archiveBtn = "Archive"
    override val learningBenefitsFilter = "Learning Benefits"
    override val closeTicketBtn = "Mark Resolved"
    override val reopenTicketBtn = "Reopen Ticket"
    override val attachPdfOrImageBtn = "Attach Image / PDF"
    override val shareCertificateBtn = "Share Result Certificate"
    override val subjectAnalyticsTitle = "Subject Performance"
    override val searchResultsHint = "Search results by title or code..."
    override val filterPassed = "Passed"
    override val filterFailed = "Needs Review"
    override val sortNewest = "Newest"
    override val sortPopular = "Questions"
    override val sortDifficulty = "Difficulty"
    override val scanQrBtn = "Scan QR"
    override val qrScannerTitle = "Scan Quiz QR Code"
    override val qrScannerHint = "Point your camera at a Quiz Sheet QR code or pick a QR image from your gallery."
    override val scanFromGalleryBtn = "Scan from Gallery Image"
    override val cameraPermissionDenied = "Camera permission is required for live QR scanning. You can grant access or scan a QR image from your gallery."
    override val grantPermissionBtn = "Allow Camera"
    override val qrNotFoundMsg = "No valid Online Quiz QR code detected in this image."
    override val leaderboardTitle = "Leaderboard"
    override val leaderboardEmpty = "No verified exam scores on this leaderboard yet."
    override val rankLabel = "Rank"
    override val allQuizzesFilter = "All Quizzes"
    override val topPerformersSubtitle = "Privacy-safe student rankings based on best score and accuracy."
    override val youBadge = "You"
    override val recentSearchesTitle = "Recent Searches"
    override val clearLabel = "Clear"
    override val changeAvatarBtn = "Change Photo"
    override val printCertificateBtn = "Print / Save PDF"
    override val availableCouponsTitle = "Available Access Coupons"
    override val applyCouponBtn = "Apply"
    override val navWallet = "Wallet"
    override val continueWithGithub = "Continue with GitHub"
    override val githubShort = "GitHub"
    override val walletHomeHello = "Hello"
    override val yourWalletBalance = "Your Wallet Balance"
    override val viewDetailsBtn = "View Details"
    override val addMoneyBtn = "Add Money"
    override val withdrawBtn = "Withdraw"
    override val couponsQuickBtn = "Coupons"
    override val playQuizEarnTitle = "Play Quiz"
    override val playQuizEarnSubtitle = "Earn Points & Rewards"
    override val walletDashboardTitle = "Wallet Dashboard"
    override val availableBalanceLabel = "Available Balance"
    override val verifiedBadgeLabel = "Verified"
    override val addMoneyBalanceLabel = "Add Money Balance"
    override val rewardBalanceLabel = "Reward Balance"
    override val recentTransactionsTitle = "Recent Transactions"
    override val choosePaymentMethod = "Choose Payment Method"
    override val enterAmountLabel = "Enter Amount"
    override val enterCustomAmountHint = "Enter Custom Amount"
    override val proceedToPayBtn = "Proceed to Pay"
    override val paymentTitle = "Payment"
    override val sendMoneyToLabel = "Send Money to"
    override val copyNumberBtn = "Copy Number"
    override val copyAmountBtn = "Copy Amount"
    override val transactionIdLabel = "Transaction ID (TrxID)"
    override val trxIdHint = "e.g. 9FK7H6..."
    override val pasteBtn = "Paste"
    override val verifyPaymentBtn = "Verify Payment"
    override val autoVerifyHint = "After payment, click verify. Your wallet will be updated automatically."
    override val paymentSuccessTitle = "Payment Successful!"
    override val addedToWalletMsg = "Added to Your Wallet"
    override val newBalanceLabel = "New Balance"
    override val backToWalletBtn = "Back to Wallet"
    override val verifiedByFirebaseLabel = "Verified by Firebase"
    override val depositPendingTitle = "Deposit Submitted"
    override val depositPendingDesc = "Your TrxID is queued for admin review. You will be notified once verified."
    override val withdrawMoneyTitle = "Withdraw Money"
    override val minimumWithdrawLabel = "Minimum Withdraw"
    override val requestWithdrawBtn = "Request Withdraw"
    override val selectMethodTitle = "Select Method"
    override val instantBadge = "Instant"
    override val nextBtn = "Next"
    override val savedPayoutMethodTitle = "Saved Payout Method & PIN"
    override val accountNumberLabel = "Account Number"
    override val withdrawPinLabel = "Withdrawal PIN (4–6 digits)"
    override val currentPinLabel = "Current PIN (if changing)"
    override val savePayoutPinBtn = "Save Payout Method & PIN"
    override val confirmWithdrawalTitle = "Confirm Withdrawal"
    override val methodLabel = "Method"
    override val amountLabel = "Amount"
    override val accountLabel = "Account"
    override val withdrawProcessingNotice = "Request will be processed within 1-24 hours."
    override val confirmRequestBtn = "Confirm Request"
    override val withdrawalStatusTitle = "Withdrawal Status"
    override val requestSubmittedTitle = "Request Submitted!"
    override val requestSubmittedDesc = "Your withdrawal request has been successfully submitted."
    override val trackStatusBtn = "Track Status"
    override val payWithWalletBtn = "Pay with Wallet"
    override val rewardPrizeLabel = "Pass & Win"
    override val rewardWonLabel = "Reward Credited"
    override val insufficientWalletBalance = "Insufficient wallet balance. Add money in the Wallet tab first."
    override val walletDisabledNotice = "Wallet transactions are currently disabled by Admin."
    override val copiedToClipboardMsg = "Copied to clipboard"
    override val aiAutoQuizTitle = "AI Personalized Quiz"
    override val aiAutoQuizSubtitle = "Unique Gemini AI questions generated per student"
    override val generateAiQuizBtn = "Generate & Start AI Quiz"
    override val quizTopicHint = "Topic (e.g. Physics Optics, BCS Math)"
    override val generatingQuizLabel = "Generating unique AI quiz..."
    override val adminPortalTitle = "Admin Portal"
    override val adminPortalSubtitle = "Real-time management via Firebase & RTDB"
    override val pendingDepositsTab = "Deposits"
    override val pendingWithdrawalsTab = "Withdraws"
    override val walletConfigTab = "Wallet Config"
    override val addAdminByEmailLabel = "Grant Admin by Email"
    override val grantAdminBtn = "Grant Admin"
    override val backupSyncTab = "Backup"
    override val connectBackupBtn = "Connect Backup"
    override val disconnectBackupBtn = "Disconnect"
    override val syncBackupNowBtn = "Sync Backup Now"
    override val authSliderMaxWarning = "Auth login/register slider displays up to 3 active slides."
    override val placementLabel = "Placement"
    override val approveBtn = "Approve"
    override val rejectBtn = "Reject"
    override val addAutoPayBtn = "Add Auto-Pay TrxID"
    override val userPortalLabel = "User Portal"
    override val adminPortalLabel = "Admin Portal"
    override val switchToUserPortalBtn = "User Mode"
    override val switchToAdminPortalBtn = "Switch to Admin Portal"
    override val adminRoleChip = "Admin"
    override val adminOverviewTab = "Overview"
    override val pendingCountLabel = "Pending Review"
    override val quickManageTitle = "Quick Management"
    override val geminiAiStudioTab = "Gemini AI"
    override val adminAiStudioSubtitle = "Generate quizzes, auto-solve answers & publish directly to Firebase"
    override val generateAndSolveBtn = "Generate & Auto-Solve"
    override val solveCustomQuestionBtn = "Solve with Gemini"
    override val solvedResultTitle = "Auto-Solved Answer Key"
    override val correctAnswerLabel = "Correct Answer"
    override val explanationLabel = "Solution & Explanation"
    override val publishQuizNowLabel = "Publish immediately to User Portal"
    override val questionInputHint = "Paste or type any question to solve..."
    override val solvedQuestionsReadyLabel = "Questions generated & auto-solved"
    override val playQuizLabel = "Play Quiz"
    override val slidersTabLabel = "Sliders"
    override val adminsTabLabel = "Admins"
    override val adminDrawerMenuDesc = "Open Admin Navigation"
    override val adminUsersTab = "Users & Roles"
    override val adminSubjectsQuizzesTab = "Subjects & Quizzes"
    override val adminSupportNoticesTab = "Support & Notices"
    override val adminAppSettingsTab = "App Settings"
    override val banUserBtn = "Ban"
    override val unbanUserBtn = "Unban"
    override val deleteUserBtn = "Delete"
    override val grantAdminByUidLabel = "Grant or Revoke Admin (Email or UID)"
    override val grantAdminEmailOrUidHint = "Admin Email or Firebase UID"
    override val searchUsersHint = "Search users by name, email or UID..."
    override val createSubjectTitle = "Create New Subject"
    override val createQuizTitle = "Create Quiz Sheet"
    override val sendAdminReplyBtn = "Send Reply"
    override val publishNoticeBtn = "Publish Announcement & Alert"
    override val maintenanceModeLabel = "Maintenance Mode"
    override val sliderEnabledLabel = "Enable Image Sliders"
    override val leaderboardEnabledLabel = "Enable Leaderboard"
    override val v2BadgeLabel = "v2.0"
    override val shareExportBtn = "Share Summary"
    override val userBannedBadge = "BANNED"
    override val userActiveBadge = "ACTIVE"
    override val studentLoginBtn = "Login"
    override val studentPortalSessionBanner = "Student Session"
    override val backToAdminPortalBtn = "Back to Admin"
    override val adminCannotEnterUserRoleMsg = "Admin account cannot switch into User role."
    override val adminNotificationsTab = "Notifications"
    override val pushScheduleTitle = "Push & Schedule Studio"
    override val sendNowLabel = "Send Immediately"
    override val scheduleForLaterLabel = "Schedule Delivery"
    override val pushScheduledBadge = "SCHEDULED"
    override val pushSentBadge = "SENT"
    override val pushNowBtn = "Push Now"
    override val editNoticeTitle = "Edit Notification"
    override val deleteNoticeBtn = "Delete Notification"
    override val targetAudienceLabel = "Target Audience"
    override val targetAllUsersLabel = "All Students"
    override val targetSpecificUserLabel = "Specific UID / Email"
    override val targetUidOrEmailHint = "Target Student UID or Email"
    override val fcmTokenLabel = "Device FCM Token"
    override val webPushVapidLabel = "Web Push Certificate (VAPID Key)"
    override val registeredDevicesLabel = "Registered FCM Devices"
    override val refreshTokenBtn = "Refresh Token"
    override val copyTokenBtn = "Copy Token"
    override val pushAutoDispatchLabel = "Auto-Dispatch Scheduled Push"
    override val couponsAdminTitle = "Access Coupons"
    override val benefitsAdminTitle = "Educational Benefits"
    override val questionReportsTitle = "Reported Questions"
    override val markReviewedBtn = "Reviewed"
    override val markResolvedBtn = "Resolve"
    override val editBannerTitle = "Edit Slider Banner"
    override val pushPermissionGrantedLabel = "Android Push Permission Granted"
    override val pushPermissionDeniedLabel = "Push Permission Required"
    override val pushChannelActiveDesc = "Real-time notifications deliver directly to this phone."
    override val resendPushBtn = "Resend Push"
    override val openNotificationSettingsBtn = "OS Notification Settings"
    override val livePushAlertBadge = "Live Alert"
    override val openBtn = "Open"
    override val dismissBtn = "Dismiss"
    override val homeEnablePushTitle = "Enable Instant Push Alerts"
    override val homeEnablePushSubtitle = "Receive exam reminders, results & admin notices directly on your phone."
    override val adminOperationsTab = "Operations & Logs"
    override val draftQuestionsTitle = "AI Draft Questions Queue"
    override val pendingResultsTitle = "Pending Result Release"
    override val liveSessionsTitle = "Active Quiz Sessions"
    override val auditLogsTitle = "Admin Audit Logs"
    override val addQuestionBtn = "Add Question"
    override val editSheetBtn = "Edit Sheet"
    override val deleteSheetBtn = "Delete Sheet"
    override val publishResultBtn = "Publish Result"
    override val finalizeSessionBtn = "Finalize Expired"
    override val noInternetTitle = "No Internet Connection"
    override val noInternetBody = "Online Quiz requires an active internet connection to sync exams, wallets, and live notifications."
    override val checkWifiMobileDataHint = "Turn on Wi-Fi or Mobile Data and tap Retry."
    override val retryConnectionBtn = "Retry Connection"
    override val openInternetSettingsBtn = "Wi-Fi & Internet Settings"
    override val depositModeLabel = "Verification Mode"
    override val autoModeLabel = "DB Record Match (Manual)"
    override val manualModeLabel = "Manual Review"
    override val autoVerifyActiveHint = "Admin Review / DB Record Match — live merchant webhook gateway is not configured."
    override val manualVerifyActiveHint = "Manual verification mode — Admin reviews your TrxID in Firebase Database."
    override val receiptDetailTitle = "Payment Receipt"
    override val receiptIdLabel = "Receipt ID"
    override val verificationModeLabel = "Verification Mode"
    override val verificationSourceLabel = "Verified By"
    override val merchantAccountLabel = "Merchant / Agent Account"
    override val senderNumberLabel = "Sender Account"
    override val adminNoteLabel = "Admin Note"
    override val methodDisabledMsg = "This payment method is currently disabled by Admin."
    override val tapForReceiptHint = "Tap any item for full receipt"
    override val enabledMethodsLabel = "Enabled Payment Methods"
    override val connectedSignalLabel = "Connected"
    override val disconnectedSignalLabel = "Disconnected / Error"
    override val latencyLabel = "Latency"
    override val testAndSaveBtn = "Save & Test Signal"
    override val loginSliderSettingsTitle = "Login & Register Slider Settings"
    override val enableAuthSliderLabel = "Enable Auth Screen Slider"
    override val showOnLoginLabel = "Show on Login Screen"
    override val showOnRegisterLabel = "Show on Register Screen"
    override val autoPlaySliderLabel = "Auto-Play Slides"
    override val sliderIntervalLabel = "Slide Interval (seconds)"
    override val transitionEffectLabel = "Transition Effect"
    override val swipeEnabledLabel = "Allow User Swipe"
    override val showIndicatorsLabel = "Show Dot Indicators"
    override val infiniteLoopLabel = "Infinite Loop"
    override val wrongOnlyFilterLabel = "Wrong Only"
    override val orangePinkTheme = "Orange-Pink Modern"
    override val drawerMenuDesc = "Open navigation menu"
    override val myQuizzesTitle = "My Quizzes & Attempts"
    override val savedQuestionsTitle = "Saved Questions"
    override val achievementsTitle = "Achievements & Streaks"
    override val contactUsTitle = "Contact Us & About"
    override val streakDaysLabel = "Day Streak"
    override val unlockedPacksSection = "Unlocked Packs"
    override val inProgressSessionsSection = "In-Progress Exams"
    override val completedAttemptsSection = "Completed Attempts"
    override val bookmarkQuestionLabel = "Save Question"
    override val removeBookmarkLabel = "Saved"
    override val perQuestionTimerLabel = "Question Time"
    override val confirmLockActionBtn = "Confirm & Lock Answer"
    override val backwardNavDisabledNotice = "Backward question navigation is disabled for this exam."
    override val screenProtectionActiveNote = "Screen capture protection enabled (FLAG_SECURE)"
    override val screenProtectionDisclosure = "Screen recording & screenshots are restricted by Android FLAG_SECURE where supported by your device."
    override val dynamicWatermarkLabel = "Exam Watermark"
    override val generationModeLabel = "Paper Mode"
    override val generationModeCommon = "Common Sheet"
    override val generationModePersonalized = "Unique / Shuffled Sheet"
    override val paymentsComingSoonTitle = "Coming Soon"
    override val paymentsUnavailableNotice = "Payments are temporarily unavailable. You can still access free quizzes and admin-issued coupons."
    override val leaderboardScopeGlobal = "Global"
    override val leaderboardScopeWeekly = "Weekly"
    override val leaderboardScopeMonthly = "Monthly"
    override val leaderboardScopeCategory = "Subject"
    override val leaderboardScopeSheet = "Sheet"
    override val leaderboardSuspendedNotice = "Removed from public leaderboard by moderation."
    override val verificationCodeLabel = "Verify Code"
    override val attemptNumberLabel = "Attempt"
    override val reportDownloadBlockedNotice = "Report download/print is disabled for this quiz sheet until released by Admin."
    override val updateAvailableTitle = "App Update Available"
    override val forceUpdateTitle = "Update Required"
    override val updateNowBtn = "Update Now"
    override val laterBtn = "Later"
    override val phoneRequiredError = "Phone number is required by administrator policy."
    override val adminCategoriesBankTab = "Categories & Bank"
    override val adminLookupModerationTab = "Lookup & Moderation"
    override val adminBrandingFlagsTab = "Branding & Flags"
    override val adminReportsDiagnosticsTab = "Reports & Health"
    override val csvBulkImportTitle = "CSV / Bulk Question Import"
    override val importCsvBtn = "Import Parsed Questions"
    override val lookupByCodeOrIdHint = "Enter Sheet Code, UID, Session ID, or Result ID..."
    override val searchLookupBtn = "Lookup"
    override val suspendLeaderboardBtn = "Suspend Rank"
    override val restoreLeaderboardBtn = "Restore Rank"
    override val brandingSettingsTitle = "Brand & Contact Identity"
    override val featureFlagsTitle = "Feature Flags & Rollout"
    override val diagnosticsHealthTitle = "Data Health & Diagnostics"
    override val runDiagnosticsBtn = "Run Health Check"
    override val exportCsvReportBtn = "Export / Share CSV Report"
    override val ownerContactLabel = "Owner / Instructor"
    override val organizationNameLabel = "Organization / Academy"
    override val websiteLabel = "Official Website"
    override val copyUidMsg = "UID copied"
    override val aiExplainBtn = "Explain with Gemini AI"
    override val explainingWithAiLabel = "Explaining via Gemini WebSocket..."
    override val wsTransportLabel = "WebSocket Live"
    override val geminiLiveSettingsTitle = "Gemini Live & AI Settings"
    override val geminiLiveSettingsSubtitle = "Manage Android Keystore API keys, REST vs Bidi Live WebSocket state, handshake ping, text test, and sanitized diagnostics."
    override val openGeminiLiveSettingsBtn = "Gemini Live & AI Settings"
    override val restApiStatusLabel = "REST API Status"
    override val liveWsStatusLabel = "Live WebSocket State"
    override val handshakeRttLabel = "WS Handshake / Setup Ping"
    override val geminiTextRttLabel = "Gemini Text Turn RTT"
    override val wsConnectBtn = "Connect Live WS"
    override val wsDisconnectBtn = "Disconnect"
    override val wsPingCheckBtn = "WS Ping / Setup Check"
    override val wsTextTestBtn = "Run Text Test"
    override val wsReconnectBtn = "Reconnect"
    override val saveAndValidateKeyBtn = "Save & Validate Key"
    override val clearKeyBtn = "Clear Stored Key"
    override val getGeminiKeyBtn = "Get Gemini API Key"
    override val copyDiagnosticsBtn = "Copy Diagnostics"
    override val liveModelLabel = "Live WebSocket Model"
    override val restModelLabel = "REST Fallback Model"
    override val diagnosticsPanelTitle = "Sanitized Diagnostics"
    override val confirmClearKeyTitle = "Clear Gemini API Key?"
    override val confirmClearKeyBody = "Removes the encrypted key from Android Keystore on this device and disconnects the active WebSocket."
    override val questionConfigTitle = "Question Configuration"
    override val questionConfigSubtitle = "Configure question count (1–10), per-question timers, back-navigation, answer policy, shuffling, and grading."
    override val openQuestionConfigBtn = "Question Configuration"
    override val questionCountSliderLabel = "Question Count (1–10)"
    override val enablePerQuestionTimerLabel = "Enable Per-Question Timer"
    override val perQuestionTimeLabel = "Time per Question"
    override val customSecondsLabel = "Custom Seconds (5–300s)"
    override val calculatedDurationLabel = "Auto-Calculated Total Duration"
    override val customTotalDurationLabel = "Optional Total Cap (seconds, blank = auto)"
    override val autoAdvanceTimeoutLabel = "Auto-Advance on Question Timeout"
    override val markTimeoutSkippedLabel = "Mark Timed-Out Unanswered as Skipped"
    override val allowBackNavConfigLabel = "Allow Going Back to Previous Questions"
    override val randomizeOrderLabel = "Randomize Question Order (SecureRandom)"
    override val randomizeOptionsLabel = "Randomize A/B/C/D Options per Session"
    override val marksPerQuestionLabel = "Marks per Question"
    override val negativeMarksInputLabel = "Negative Marks per Wrong Answer"
    override val passPercentageLabel = "Pass Percentage (%)"
    override val delayedResultLabel = "Delayed Result Release"
    override val certificateEnabledLabel = "Enable Certificate on Pass"
    override val applyConfigBtn = "Apply Question Config"
    override val resetDefaultsBtn = "Reset Defaults"
    override val gatewayNotConfiguredLabel = "Gateway Not Configured"
    override val gatewayNotConfiguredNotice = "Live bKash/Nagad/Rocket/Upay auto-gateway webhook is not configured. Deposits are queued in Firebase Database for Manual Admin Verification."
}

object BanglaStrings : AppStrings {
    override val appName = "অনলাইন কুইজ"
    override val tagline = "শিখুন, অনুশীলন করুন এবং এগিয়ে যান"
    override val navHome = "হোম"
    override val navExplore = "বিষয়সমূহ"
    override val navResults = "ফলাফল"
    override val navNotifications = "নোটিশ"
    override val navProfile = "প্রোফাইল"
    override val welcomeTitle = "অনলাইন কুইজে স্বাগতম"
    override val welcomeSubtitle = "দ্বিভাষিক পরীক্ষা, তাৎক্ষণিক বিশ্লেষণ এবং ব্যাখ্যাসহ উত্তর পর্যালোচনা।"
    override val chooseLanguage = "আপনার ভাষা নির্বাচন করুন"
    override val continueBtn = "এগিয়ে যান"
    override val signInTitle = "আপনার অ্যাকাউন্টে সাইন ইন করুন"
    override val signInSubtitle = "আপনার পরীক্ষার অগ্রগতি এবং ফলাফল নিরাপদে সংরক্ষণ করুন।"
    override val signInWithGoogle = "গুগল দিয়ে সাইন ইন করুন"
    override val emailAuthTitle = "ইমেইল ও পাসওয়ার্ড"
    override val emailAuthNotConfigured = "কনফিগার করা হয়নি — সক্রিয় করতে Firebase কনসোলে Email/Password চালু করুন।"
    override val facebookAuthTitle = "ফেসবুক লগইন"
    override val facebookAuthNotConfigured = "কনফিগার করা হয়নি — Meta Developer App ও Firebase সেটআপ প্রয়োজন।"
    override val verifyEmailTitle = "ইমেইল যাচাই করুন"
    override val verifyEmailBody = "পরীক্ষায় অংশ নেওয়ার আগে অনুগ্রহ করে আপনার ইনবক্স থেকে ইমেইল যাচাই করুন।"
    override val resendVerification = "পুনরায় যাচাইকরণ ইমেইল পাঠান"
    override val iHaveVerified = "আমি যাচাই করেছি"
    override val openEmailApp = "ইমেইল অ্যাপ খুলুন"
    override val changeEmailSignOut = "সাইন আউট / অ্যাকাউন্ট পরিবর্তন"
    override val accountBlockedTitle = "অ্যাকাউন্ট স্থগিত"
    override val accountBlockedBody = "আপনার অ্যাকাউন্টটি সাময়িকভাবে স্থগিত করা হয়েছে। সহায়তার জন্য সাপোর্টে যোগাযোগ করুন।"
    override val greetingHello = "স্বাগতম"
    override val quickContinue = "চালিয়ে যান"
    override val quickExplore = "অনুসন্ধান"
    override val quickResults = "ফলাফল"
    override val quickActivity = "কার্যক্রম"
    override val subjectsTitle = "বিষয়সমূহ"
    override val featuredQuizzes = "নির্বাচিত কুইজ"
    override val recentQuizzes = "সাম্প্রতিক যুক্ত কুইজ"
    override val upcomingExams = "আসন্ন পরীক্ষাসমূহ"
    override val dailyChallenge = "দৈনিক অনুশীলন চ্যালেঞ্জ"
    override val recentResult = "সর্বশেষ ফলাফল"
    override val rewardsTitle = "শিক্ষাগত পুরস্কার"
    override val announcementsTitle = "ঘোষণাসমূহ"
    override val needHelpTitle = "পরীক্ষা সংক্রান্ত সহায়তা প্রয়োজন?"
    override val openSupport = "সাপোর্ট চ্যাট খুলুন"
    override val searchQuizzesHint = "বিষয় বা কুইজ খুঁজুন..."
    override val filterAll = "সব"
    override val filterFree = "ফ্রি"
    override val filterApproved = "অনুমোদিত অ্যাক্সেস"
    override val difficultyEasy = "সহজ"
    override val difficultyMedium = "মাঝারি"
    override val difficultyHard = "কঠিন"
    override val quizDetails = "কুইজের বিবরণ"
    override val rulesTitle = "পরীক্ষার নিয়ম ও নীতি"
    override val durationLabel = "সময়কাল"
    override val questionsLabel = "প্রশ্ন সংখ্যা"
    override val marksLabel = "প্রতি প্রশ্নের নম্বর"
    override val negativeMarksLabel = "নেগেটিভ মার্কিং"
    override val attemptLimitLabel = "চেষ্টার সীমা"
    override val answerPolicyLabel = "উত্তর সংরক্ষণ নীতি"
    override val lockOnFirstSelectDesc = "প্রথম নির্বাচনে লক — একবার উত্তর দিলে তা সংরক্ষিত ও লক হয়ে যাবে।"
    override val editableUntilSubmitDesc = "জমা দেওয়ার আগে পরিবর্তনযোগ্য — চূড়ান্ত জমার আগে উত্তর বদলানো যাবে।"
    override val networkLossWarning = "সংযোগ বিচ্ছিন্ন হলেও সার্ভারের সময় চলতে থাকবে। সংরক্ষিত উত্তর নিরাপদ থাকবে।"
    override val startQuizBtn = "পরীক্ষা শুরু করুন"
    override val showQrCodeBtn = "QR / কোড দেখুন"
    override val sheetCodeLabel = "শিট কোড"
    override val lookupByCode = "কোড দিয়ে খুঁজুন"
    override val enterSheetCode = "কুইজ শিট কোড লিখুন"
    override val answerLockedNotice = "উত্তর সংরক্ষিত এবং লক করা হয়েছে"
    override val answerEditableNotice = "চূড়ান্ত জমার আগে পরিবর্তনযোগ্য"
    override val submitQuizBtn = "পরীক্ষা জমা দিন"
    override val confirmSubmitTitle = "পরীক্ষা জমা দেবেন?"
    override val confirmSubmitBody = "উত্তর না দেওয়া প্রশ্নগুলো স্কিপড হিসেবে গণ্য হবে। আপনি কি নিশ্চিত?"
    override val exitExamTitle = "পরীক্ষা থেকে বের হবেন?"
    override val exitExamBody = "সার্ভার টাইমার চলতে থাকবে। পূর্বে সংরক্ষিত উত্তর নিরাপদ রয়েছে।"
    override val cancel = "বাতিল"
    override val confirm = "নিশ্চিত করুন"
    override val retry = "আবার চেষ্টা করুন"
    override val loading = "লোড হচ্ছে..."
    override val emptyTitle = "এখনো কিছু নেই"
    override val emptySubtitle = "পরে আবার দেখুন অথবা ফিল্টার পরিবর্তন করুন।"
    override val offlineBanner = "নেটওয়ার্ক সংযোগ বিচ্ছিন্ন। সর্বশেষ তথ্য দেখানো হচ্ছে।"
    override val scoreLabel = "স্কোর"
    override val correctLabel = "সঠিক"
    override val incorrectLabel = "ভুল"
    override val skippedLabel = "স্কিপড"
    override val accuracyLabel = "সঠিকতা"
    override val timeTakenLabel = "ব্যয়িত সময়"
    override val passedLabel = "উত্তীর্ণ"
    override val failedLabel = "পুনরায় অনুশীলন প্রয়োজন"
    override val reviewAnswersBtn = "উত্তর পর্যালোচনা"
    override val retakeBtn = "পুনরায় দিন"
    override val backHomeBtn = "হোমে ফিরুন"
    override val reportQuestionBtn = "প্রশ্ন রিপোর্ট করুন"
    override val delayedReleaseNotice = "ব্যাখ্যাসহ উত্তর পরবর্তীতে নির্ধারিত সময়ে প্রকাশ করা হবে।"
    override val totalAttempts = "মোট প্রচেষ্টা"
    override val avgScore = "গড় স্কোর"
    override val bestScore = "সর্বোচ্চ স্কোর"
    override val completedExams = "সম্পন্ন পরীক্ষা"
    override val activityTitle = "কার্যক্রম তালিকা"
    override val notificationsTitle = "নোটিফিকেশন"
    override val markAllRead = "সব পঠিত চিহ্নিত করুন"
    override val enablePushBanner = "আসন্ন পরীক্ষা ও প্রকাশিত ফলাফলের তাৎক্ষণিক তথ্য পান।"
    override val enablePushBtn = "পুশ নোটিফিকেশন চালু করুন"
    override val walletTitle = "রিওয়ার্ডস ও লেজার"
    override val walletNotice = "যাচাইকৃত বিকাশ, নগদ, রকেট ও উপায় ওয়ালেট লেনদেন, কুপন এবং শিক্ষাগত পুরস্কার। কোনো জুয়া বা বাজি নেই।"
    override val redeemCoupon = "কুপন রিডিম করুন"
    override val couponCodeHint = "কুপন কোড লিখুন"
    override val profileTitle = "প্রোফাইল ও অ্যাকাউন্ট"
    override val editProfile = "প্রোফাইল সম্পাদনা"
    override val displayNameLabel = "নাম"
    override val phoneLabel = "ফোন নম্বর (ঐচ্ছিক)"
    override val saveBtn = "সংরক্ষণ করুন"
    override val settingsTitle = "সেটিংস"
    override val themeTitle = "থিম নির্বাচন"
    override val themeModeLabel = "ডিসপ্লে মোড"
    override val languageLabel = "ভাষা / Language"
    override val reduceMotionLabel = "অ্যানিমেশন কমান"
    override val soundLabel = "শব্দ সংকেত"
    override val hapticsLabel = "ভাইব্রেশন ফিডব্যাক"
    override val textSizeLabel = "লেখার আকার"
    override val exportDataBtn = "তথ্য এক্সপোর্ট অনুরোধ"
    override val deleteAccountBtn = "অ্যাকাউন্ট মুছে ফেলার অনুরোধ"
    override val deleteAccountConfirm = "এটি আপনার প্রোফাইল ও পরীক্ষার ইতিহাস স্থায়ীভাবে মুছে ফেলার অনুরোধ পাঠাবে।"
    override val signOutBtn = "সাইন আউট"
    override val supportTitle = "সহায়তা ও সাপোর্ট"
    override val newTicketBtn = "নতুন সাপোর্ট টিকিট"
    override val ticketSubjectHint = "সমস্যার সংক্ষিপ্ত বিবরণ লিখুন"
    override val messageHint = "বার্তা লিখুন..."
    override val attachFileBtn = "ছবি সংযুক্ত করুন"
    override val sendBtn = "পাঠান"
    override val faqTitle = "সাধারণ জিজ্ঞাসা"
    override val termsTitle = "ব্যবহারের শর্তাবলী"
    override val privacyTitle = "গোপনীয়তা নীতি"
    override val educationalComplianceNote = "বিনামূল্যে ও দক্ষতা-ভিত্তিক শিক্ষা মূল্যায়ন প্ল্যাটফর্ম। কোনো অর্থ বাজি বা জুয়া নেই।"
    override val brandOnline = "অনলাইন"
    override val brandQuiz = "কুইজ"
    override val mottoLearn = "শিখুন"
    override val mottoPractice = "অনুশীলন"
    override val mottoEarn = "অর্জন"
    override val loginHeroSubtitle = "রোমাঞ্চকর কুইজের মাধ্যমে আপনার জ্ঞান যাচাই করুন!"
    override val continueWithGoogle = "Google দিয়ে চালিয়ে যান"
    override val continueWithFacebook = "Facebook দিয়ে চালিয়ে যান"
    override val orDivider = "অথবা"
    override val emailAddressHint = "ইমেইল"
    override val passwordHint = "পাসওয়ার্ড"
    override val confirmPasswordHint = "পাসওয়ার্ড নিশ্চিত করুন"
    override val rememberMe = "মনে রাখুন"
    override val forgotPasswordLink = "পাসওয়ার্ড ভুলে গেছেন?"
    override val loginButton = "লগইন"
    override val dontHaveAccount = "অ্যাকাউন্ট নেই?"
    override val registerNowLink = "নতুন অ্যাকাউন্ট তৈরি করুন"
    override val createAccountPrefix = "অ্যাকাউন্ট"
    override val createAccountSuffix = "তৈরি করুন"
    override val joinQuizRevolutionPrefix = "যোগ দিন"
    override val joinQuizRevolutionHighlight = "কুইজ বিপ্লবে!"
    override val fullNameHint = "নাম"
    override val phoneOptionalHint = "ফোন নম্বর (ঐচ্ছিক)"
    override val registerButton = "রেজিস্ট্রেশন"
    override val orRegisterWith = "অথবা রেজিস্টার করুন"
    override val googleShort = "Google"
    override val facebookShort = "Facebook"
    override val agreePrefix = "আমি সম্মত"
    override val termsAndConditions = "শর্তাবলী"
    override val andConjunction = "এবং"
    override val privacyPolicyLink = "গোপনীয়তা নীতিতে"
    override val alreadyHaveAccount = "ইতিমধ্যে অ্যাকাউন্ট আছে?"
    override val loginLink = "লগইন"
    override val forgotPasswordTitle = "পাসওয়ার্ড রিসেট"
    override val forgotPasswordSubtitle = "আপনার নিবন্ধিত ইমেইল লিখুন, আমরা পাসওয়ার্ড রিসেট লিংক পাঠাব।"
    override val sendResetLinkBtn = "রিসেট লিংক পাঠান"
    override val backToLoginBtn = "লগইনে ফিরুন"
    override val resetLinkSentMsg = "পাসওয়ার্ড রিসেট ইমেইল পাঠানো হয়েছে। অনুগ্রহ করে ইনবক্স বা স্প্যাম ফোল্ডার দেখুন।"
    override val verificationSentMsg = "যাচাইকরণ ইমেইল পাঠানো হয়েছে। অনুগ্রহ করে ইনবক্স দেখুন।"
    override val verificationNotYetMsg = "ইমেইল এখনো যাচাই হয়নি। ইনবক্সের লিংকে ক্লিক করে আবার চেষ্টা করুন।"
    override val showPasswordDesc = "পাসওয়ার্ড দেখুন"
    override val hidePasswordDesc = "পাসওয়ার্ড লুকান"
    override val backButtonDesc = "পিছনে যান"
    override val passwordStrengthWeak = "দুর্বল"
    override val passwordStrengthMedium = "মাঝারি"
    override val passwordStrengthStrong = "শক্তিশালী"
    override val errNameRequired = "অনুগ্রহ করে আপনার পূর্ণ নাম লিখুন (কমপক্ষে ২ অক্ষর)।"
    override val errEmailInvalid = "অনুগ্রহ করে একটি সঠিক ইমেইল ঠিকানা লিখুন।"
    override val errPhoneInvalid = "সঠিক ফোন নম্বর লিখুন অথবা ঘরটি খালি রাখুন।"
    override val errPasswordWeak = "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে এবং অক্ষর ও সংখ্যা থাকতে হবে।"
    override val errPasswordMismatch = "পাসওয়ার্ড দুটি মিলছে না।"
    override val errTermsRequired = "রেজিস্ট্রেশন করতে শর্তাবলী ও গোপনীয়তা নীতিতে সম্মত হতে হবে।"
    override val errWrongCredentials = "ইমেইল বা পাসওয়ার্ড সঠিক নয়। নতুন অ্যাকাউন্ট করতে Register অথবা Google/GitHub দিয়ে সাইন ইন করে থাকলে Forgot Password চাপুন।"
    override val errEmailInUse = "এই ইমেইল ঠিকানায় ইতিমধ্যে একটি অ্যাকাউন্ট রয়েছে।"
    override val errUserDisabled = "এই অ্যাকাউন্টটি নিষ্ক্রিয় করা হয়েছে। সহায়তার জন্য সাপোর্টে যোগাযোগ করুন।"
    override val errTooManyRequests = "অনেকবার চেষ্টা করা হয়েছে। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।"
    override val errNetwork = "ইন্টারনেট সংযোগ নেই। সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
    override val errProviderNotConfigured = "Firebase কনসোলে এই সাইন-ইন পদ্ধতি এখনো চালু করা হয়নি।"
    override val errFacebookNotConfigured = "Facebook লগইনের জন্য Meta App ID ও Firebase Facebook প্রোভাইডার সেটআপ প্রয়োজন (README_SETUP.md দেখুন)।"
    override val termsDialogBody = "অনলাইন কুইজ একটি দক্ষতা-ভিত্তিক শিক্ষা মূল্যায়ন প্ল্যাটফর্ম। অ্যাকাউন্ট তৈরি করে আপনি পরীক্ষার সততা বজায় রাখতে এবং নিয়ম মেনে চলতে সম্মত হচ্ছেন। এখানে কোনো অর্থ বাজি বা জুয়া নেই।"
    override val privacyDialogBody = "আপনার নাম, ইমেইল, ঐচ্ছিক ফোন নম্বর, ভাষার পছন্দ এবং পরীক্ষার ফলাফল শুধুমাত্র অ্যাকাউন্ট যাচাই ও অগ্রগতি সংরক্ষণের জন্য ব্যবহৃত হয়। আপনার তথ্য Firebase নিরাপত্তা নিয়মে সুরক্ষিত।"
    override val filterPaidPacks = "পেইড প্যাক (৳)"
    override val paidPackLabel = "পেইড প্যাক"
    override val unlockedBadge = "আনলকড"
    override val unlockPackTitle = "পেইড স্টাডি প্যাক আনলক করুন"
    override val unlockPackBtn = "প্যাক আনলক করুন"
    override val unlockWithCoupon = "কুপন কোড দিয়ে আনলক"
    override val unlockWithPoints = "লার্নিং পয়েন্ট দিয়ে আনলক"
    override val gatewayStatusTitle = "ওয়ালেট পেমেন্ট ও অ্যাক্সেস"
    override val gatewayStatusBody = "ওয়ালেট পেমেন্ট সাময়িকভাবে অ্যাডমিন দ্বারা বন্ধ আছে অথবা বিকাশ, নগদ, রকেট ও উপায় ওয়ালেটের মাধ্যমে ব্যালেন্স যোগ করতে হবে। পাশাপাশি অ্যাডমিন কুপন বা লার্নিং পয়েন্ট দিয়েও পেইড প্যাক আনলক করা যাবে।"
    override val agreeRulesCheckbox = "আমি পরীক্ষার নিয়মাবলী, সময়সীমা ও উত্তর লক নীতি বুঝতে পেরেছি।"
    override val continueLearningTitle = "শেখা চালিয়ে যান"
    override val resumeBtn = "পুনরায় শুরু"
    override val newlyPublishedTitle = "নতুন প্রকাশিত"
    override val streakSummaryTitle = "অধ্যয়নের অগ্রগতি"
    override val sunsetCoralTheme = "সানসেট কোরাল"
    override val accentColorTitle = "অ্যাকসেন্ট রঙ"
    override val notifPrefsTitle = "নোটিফিকেশন পছন্দসমূহ"
    override val notifExamsLabel = "পরীক্ষার রিমাইন্ডার"
    override val notifResultsLabel = "ফলাফল প্রকাশ"
    override val notifAnnouncementsLabel = "সাধারণ ঘোষণা"
    override val notifSupportLabel = "সাপোর্ট উত্তর"
    override val quietHoursLabel = "নীরব সময় (রাত ১০টা – সকাল ৭টা)"
    override val openOsNotifSettings = "Android নোটিফিকেশন সেটিংস"
    override val changePasswordBtn = "পাসওয়ার্ড রিসেট ইমেইল পাঠান"
    override val changePasswordSentMsg = "আপনার ইমেইলে পাসওয়ার্ড রিসেটের নির্দেশনা পাঠানো হয়েছে।"
    override val aboutLicensesBtn = "অ্যাপ পরিচিতি ও লাইসেন্স"
    override val aboutLicensesBody = "অনলাইন কুইজ v2.0 — Kotlin ও Jetpack Compose-এ নির্মিত দ্বিভাষিক শিক্ষা মূল্যায়ন প্ল্যাটফর্ম, Firebase Cloud Functions, Firestore, FCM পুশ এবং যাচাইকৃত টাকা (৳) ওয়ালেট সিস্টেম দ্বারা চালিত।"
    override val connectedProvidersLabel = "সংযুক্ত সাইন-ইন পদ্ধতি"
    override val memberSinceLabel = "সদস্য হয়েছেন"
    override val certificatesEarnedLabel = "সার্টিফিকেট"
    override val learningPointsTitle = "লার্নিং পয়েন্ট (নগদ অর্থ নয়)"
    override val learningPointsNotCashBadge = "শুধুমাত্র শিক্ষামূলক • নগদ নয়"
    override val availablePointsLabel = "ব্যবহারযোগ্য পয়েন্ট"
    override val totalEarnedLabel = "মোট অর্জিত"
    override val totalRedeemedLabel = "রিডিমকৃত"
    override val benefitsCatalogTitle = "শিক্ষামূলক সুবিধাসমূহ"
    override val redeemBenefitBtn = "সুবিধা রিডিম করুন"
    override val pointsLedgerTitle = "লার্নিং পয়েন্ট ইতিহাস"
    override val archiveBtn = "আর্কাইভ"
    override val learningBenefitsFilter = "শিক্ষাগত সুবিধা"
    override val closeTicketBtn = "সমাধান হিসেবে চিহ্নিত করুন"
    override val reopenTicketBtn = "টিকিট পুনরায় খুলুন"
    override val attachPdfOrImageBtn = "ছবি / PDF সংযুক্ত করুন"
    override val shareCertificateBtn = "ফলাফলের সার্টিফিকেট শেয়ার"
    override val subjectAnalyticsTitle = "বিষয়ভিত্তিক দক্ষতা"
    override val searchResultsHint = "নাম বা কোড দিয়ে ফলাফল খুঁজুন..."
    override val filterPassed = "উত্তীর্ণ"
    override val filterFailed = "পুনরালোচনা"
    override val sortNewest = "নতুনতম"
    override val sortPopular = "প্রশ্ন সংখ্যা"
    override val sortDifficulty = "কঠিনতা"
    override val scanQrBtn = "QR স্ক্যান"
    override val qrScannerTitle = "কুইজ QR কোড স্ক্যান করুন"
    override val qrScannerHint = "কুইজ শিটের QR কোডের দিকে ক্যামেরা ধরুন অথবা গ্যালারি থেকে QR ছবি বেছে নিন।"
    override val scanFromGalleryBtn = "গ্যালারি ছবি থেকে স্ক্যান"
    override val cameraPermissionDenied = "লাইভ QR স্ক্যানের জন্য ক্যামেরা অনুমতি প্রয়োজন। অনুমতি দিন অথবা গ্যালারি ছবি থেকে স্ক্যান করুন।"
    override val grantPermissionBtn = "ক্যামেরা অনুমতি দিন"
    override val qrNotFoundMsg = "এই ছবিতে কোনো বৈধ অনলাইন কুইজ QR কোড পাওয়া যায়নি।"
    override val leaderboardTitle = "লিডারবোর্ড"
    override val leaderboardEmpty = "এই লিডারবোর্ডে এখনো কোনো যাচাইকৃত ফলাফল নেই।"
    override val rankLabel = "র‍্যাংক"
    override val allQuizzesFilter = "সকল কুইজ"
    override val topPerformersSubtitle = "সর্বোচ্চ স্কোর ও সঠিকতার ভিত্তিতে গোপনীয়তা-সুরক্ষিত র‍্যাংকিং।"
    override val youBadge = "আপনি"
    override val recentSearchesTitle = "সাম্প্রতিক অনুসন্ধান"
    override val clearLabel = "মুছুন"
    override val changeAvatarBtn = "ছবি পরিবর্তন"
    override val printCertificateBtn = "প্রিন্ট / PDF সংরক্ষণ"
    override val availableCouponsTitle = "উপলব্ধ অ্যাক্সেস কুপন"
    override val applyCouponBtn = "প্রয়োগ করুন"
    override val navWallet = "ওয়ালেট"
    override val continueWithGithub = "GitHub দিয়ে চালিয়ে যান"
    override val githubShort = "GitHub"
    override val walletHomeHello = "হ্যালো"
    override val yourWalletBalance = "আপনার ওয়ালেট ব্যালেন্স"
    override val viewDetailsBtn = "বিস্তারিত দেখুন"
    override val addMoneyBtn = "টাকা যোগ"
    override val withdrawBtn = "উইথড্র"
    override val couponsQuickBtn = "কুপন"
    override val playQuizEarnTitle = "কুইজ খেলুন"
    override val playQuizEarnSubtitle = "পয়েন্ট ও পুরস্কার জিতুন"
    override val walletDashboardTitle = "ওয়ালেট ড্যাশবোর্ড"
    override val availableBalanceLabel = "ব্যবহারযোগ্য ব্যালেন্স"
    override val verifiedBadgeLabel = "যাচাইকৃত"
    override val addMoneyBalanceLabel = "অ্যাড মানি ব্যালেন্স"
    override val rewardBalanceLabel = "রিওয়ার্ড ব্যালেন্স"
    override val recentTransactionsTitle = "সাম্প্রতিক লেনদেন"
    override val choosePaymentMethod = "পেমেন্ট মাধ্যম বেছে নিন"
    override val enterAmountLabel = "টাকার পরিমাণ লিখুন"
    override val enterCustomAmountHint = "নিজের পরিমাণ লিখুন"
    override val proceedToPayBtn = "পেমেন্টে এগিয়ে যান"
    override val paymentTitle = "পেমেন্ট"
    override val sendMoneyToLabel = "টাকা পাঠান এই নম্বরে"
    override val copyNumberBtn = "নম্বর কপি"
    override val copyAmountBtn = "পরিমাণ কপি"
    override val transactionIdLabel = "ট্রানজ্যাকশন আইডি (TrxID)"
    override val trxIdHint = "যেমন: 9FK7H6..."
    override val pasteBtn = "পেস্ট"
    override val verifyPaymentBtn = "পেমেন্ট যাচাই করুন"
    override val autoVerifyHint = "পেমেন্টের পর যাচাই চাপুন। আপনার ওয়ালেট স্বয়ংক্রিয়ভাবে আপডেট হবে।"
    override val paymentSuccessTitle = "পেমেন্ট সফল হয়েছে!"
    override val addedToWalletMsg = "আপনার ওয়ালেটে যোগ হয়েছে"
    override val newBalanceLabel = "নতুন ব্যালেন্স"
    override val backToWalletBtn = "ওয়ালেটে ফিরুন"
    override val verifiedByFirebaseLabel = "Firebase দ্বারা যাচাইকৃত"
    override val depositPendingTitle = "ডিপোজিট জমা হয়েছে"
    override val depositPendingDesc = "আপনার TrxID অ্যাডমিন যাচাইয়ের জন্য পাঠানো হয়েছে। যাচাই হলে সাথে সাথে নোটিফিকেশন পাবেন।"
    override val withdrawMoneyTitle = "টাকা উত্তোলন"
    override val minimumWithdrawLabel = "সর্বনিম্ন উইথড্র"
    override val requestWithdrawBtn = "উইথড্র অনুরোধ"
    override val selectMethodTitle = "মাধ্যম নির্বাচন"
    override val instantBadge = "তাৎক্ষণিক"
    override val nextBtn = "পরবর্তী"
    override val savedPayoutMethodTitle = "সংরক্ষিত অ্যাকাউন্ট ও পিন"
    override val accountNumberLabel = "অ্যাকাউন্ট নম্বর"
    override val withdrawPinLabel = "উইথড্র পিন (৪–৬ সংখ্যা)"
    override val currentPinLabel = "বর্তমান পিন (পরিবর্তন করলে)"
    override val savePayoutPinBtn = "অ্যাকাউন্ট ও পিন সংরক্ষণ"
    override val confirmWithdrawalTitle = "উইথড্র নিশ্চিত করুন"
    override val methodLabel = "মাধ্যম"
    override val amountLabel = "পরিমাণ"
    override val accountLabel = "অ্যাকাউন্ট"
    override val withdrawProcessingNotice = "অনুরোধ ১–২৪ ঘণ্টার মধ্যে সম্পন্ন করা হবে।"
    override val confirmRequestBtn = "অনুরোধ নিশ্চিত করুন"
    override val withdrawalStatusTitle = "উইথড্র অবস্থা"
    override val requestSubmittedTitle = "অনুরোধ জমা হয়েছে!"
    override val requestSubmittedDesc = "আপনার উইথড্র অনুরোধ সফলভাবে জমা হয়েছে।"
    override val trackStatusBtn = "অবস্থা দেখুন"
    override val payWithWalletBtn = "ওয়ালেট থেকে পরিশোধ"
    override val rewardPrizeLabel = "পাস করলে পুরস্কার"
    override val rewardWonLabel = "পুরস্কার যোগ হয়েছে"
    override val insufficientWalletBalance = "ওয়ালেটে পর্যাপ্ত ব্যালেন্স নেই। আগে ওয়ালেটে টাকা যোগ করুন।"
    override val walletDisabledNotice = "ওয়ালেট লেনদেন বর্তমানে অ্যাডমিন দ্বারা বন্ধ আছে।"
    override val copiedToClipboardMsg = "ক্লিপবোর্ডে কপি হয়েছে"
    override val aiAutoQuizTitle = "এআই ব্যক্তিগত কুইজ"
    override val aiAutoQuizSubtitle = "প্রতি শিক্ষার্থীর জন্য আলাদা Gemini AI প্রশ্ন"
    override val generateAiQuizBtn = "এআই কুইজ তৈরি ও শুরু"
    override val quizTopicHint = "টপিক লিখুন (যেমন: পদার্থবিজ্ঞান, বিসিএস গণিত)"
    override val generatingQuizLabel = "আপনার জন্য ইউনিক কুইজ তৈরি হচ্ছে..."
    override val adminPortalTitle = "অ্যাডমিন পোর্টাল"
    override val adminPortalSubtitle = "Firebase ও RTDB দিয়ে রিয়েল-টাইম পরিচালনা"
    override val pendingDepositsTab = "ডিপোজিট"
    override val pendingWithdrawalsTab = "উইথড্র"
    override val walletConfigTab = "ওয়ালেট সেটিংস"
    override val addAdminByEmailLabel = "ইমেইল দিয়ে অ্যাডমিন যুক্ত"
    override val grantAdminBtn = "অ্যাডমিন দিন"
    override val backupSyncTab = "ব্যাকআপ"
    override val connectBackupBtn = "ব্যাকআপ সংযুক্ত"
    override val disconnectBackupBtn = "বিচ্ছিন্ন"
    override val syncBackupNowBtn = "এখনই সিংক করুন"
    override val authSliderMaxWarning = "লগইন/রেজিস্ট্রেশন স্লাইডারে সর্বোচ্চ ৩টি স্লাইড দেখানো হয়।"
    override val placementLabel = "অবস্থান"
    override val approveBtn = "অনুমোদন"
    override val rejectBtn = "বাতিল"
    override val addAutoPayBtn = "অটো-পে TrxID যোগ"
    override val userPortalLabel = "ইউজার পোর্টাল"
    override val adminPortalLabel = "অ্যাডমিন পোর্টাল"
    override val switchToUserPortalBtn = "ইউজার মোড"
    override val switchToAdminPortalBtn = "অ্যাডমিন পোর্টালে যান"
    override val adminRoleChip = "অ্যাডমিন"
    override val adminOverviewTab = "ওভারভিউ"
    override val pendingCountLabel = "অপেক্ষমান যাচাই"
    override val quickManageTitle = "দ্রুত পরিচালনা"
    override val geminiAiStudioTab = "জেমিনি এআই"
    override val adminAiStudioSubtitle = "কুইজ তৈরি, অটো-সমাধান ও সরাসরি Firebase-এ প্রকাশ করুন"
    override val generateAndSolveBtn = "তৈরি ও অটো-সমাধান করুন"
    override val solveCustomQuestionBtn = "Gemini দিয়ে সমাধান করুন"
    override val solvedResultTitle = "স্বয়ংক্রিয় সমাধানকৃত উত্তরপত্র"
    override val correctAnswerLabel = "সঠিক উত্তর"
    override val explanationLabel = "সমাধান ও ব্যাখ্যা"
    override val publishQuizNowLabel = "সাথে সাথে ইউজার পোর্টালে প্রকাশ করুন"
    override val questionInputHint = "সমাধানের জন্য যেকোনো প্রশ্ন লিখুন বা পেস্ট করুন..."
    override val solvedQuestionsReadyLabel = "প্রশ্ন তৈরি ও অটো-সমাধান সম্পন্ন"
    override val playQuizLabel = "কুইজ খেলুন"
    override val slidersTabLabel = "স্লাইডার"
    override val adminsTabLabel = "অ্যাডমিন"
    override val adminDrawerMenuDesc = "অ্যাডমিন মেনু খুলুন"
    override val adminUsersTab = "ইউজার ও রোল"
    override val adminSubjectsQuizzesTab = "বিষয় ও কুইজ"
    override val adminSupportNoticesTab = "সাপোর্ট ও নোটিশ"
    override val adminAppSettingsTab = "অ্যাপ সেটিংস"
    override val banUserBtn = "ব্যান"
    override val unbanUserBtn = "আনব্যান"
    override val deleteUserBtn = "মুছুন"
    override val grantAdminByUidLabel = "ইমেইল বা UID দিয়ে অ্যাডমিন দিন / সরান"
    override val grantAdminEmailOrUidHint = "অ্যাডমিন ইমেইল অথবা Firebase UID"
    override val searchUsersHint = "নাম, ইমেইল বা UID দিয়ে খুঁজুন..."
    override val createSubjectTitle = "নতুন বিষয় তৈরি করুন"
    override val createQuizTitle = "নতুন কুইজ শিট তৈরি করুন"
    override val sendAdminReplyBtn = "উত্তর পাঠান"
    override val publishNoticeBtn = "ঘোষণা ও নোটিশ প্রকাশ করুন"
    override val maintenanceModeLabel = "মেইনটেন্যান্স মোড"
    override val sliderEnabledLabel = "ইমেজ স্লাইডার চালু"
    override val leaderboardEnabledLabel = "লিডারবোর্ড চালু"
    override val v2BadgeLabel = "v2.0"
    override val shareExportBtn = "সারসংক্ষেপ শেয়ার"
    override val userBannedBadge = "নিষিদ্ধ"
    override val userActiveBadge = "সক্রিয়"
    override val studentLoginBtn = "লগইন"
    override val studentPortalSessionBanner = "স্টুডেন্ট সেশন"
    override val backToAdminPortalBtn = "অ্যাডমিনে ফিরুন"
    override val adminCannotEnterUserRoleMsg = "অ্যাডমিন অ্যাকাউন্ট ইউজার রোলে যেতে পারবে না।"
    override val adminNotificationsTab = "নোটিফিকেশন"
    override val pushScheduleTitle = "পুশ ও শিডিউল স্টুডিও"
    override val sendNowLabel = "সাথে সাথে পাঠান"
    override val scheduleForLaterLabel = "সময় নির্ধারণ (শিডিউল)"
    override val pushScheduledBadge = "শিডিউলড"
    override val pushSentBadge = "প্রেরিত"
    override val pushNowBtn = "এখনই পুশ করুন"
    override val editNoticeTitle = "নোটিফিকেশন এডিট"
    override val deleteNoticeBtn = "নোটিফিকেশন মুছুন"
    override val targetAudienceLabel = "প্রাপক নির্বাচন"
    override val targetAllUsersLabel = "সকল শিক্ষার্থী"
    override val targetSpecificUserLabel = "নির্দিষ্ট UID / ইমেইল"
    override val targetUidOrEmailHint = "শিক্ষার্থীর UID অথবা ইমেইল লিখুন"
    override val fcmTokenLabel = "ডিভাইস FCM টোকেন"
    override val webPushVapidLabel = "ওয়েব পুশ সার্টিফিকেট (VAPID কী)"
    override val registeredDevicesLabel = "নিবন্ধিত FCM ডিভাইস"
    override val refreshTokenBtn = "টোকেন রিফ্রেশ"
    override val copyTokenBtn = "টোকেন কপি"
    override val pushAutoDispatchLabel = "শিডিউল্ড পুশ অটো-ডেলিভারি"
    override val couponsAdminTitle = "অ্যাক্সেস কুপন ম্যানেজমেন্ট"
    override val benefitsAdminTitle = "শিক্ষামূলক সুবিধা সমূহ"
    override val questionReportsTitle = "প্রশ্ন সংক্রান্ত রিপোর্ট"
    override val markReviewedBtn = "পর্যালোচিত"
    override val markResolvedBtn = "সমাধান"
    override val editBannerTitle = "স্লাইডার ব্যানার এডিট"
    override val pushPermissionGrantedLabel = "Android পুশ পারমিশন চালু আছে"
    override val pushPermissionDeniedLabel = "পুশ পারমিশন অনুমোদন প্রয়োজন"
    override val pushChannelActiveDesc = "নতুন নোটিশ সরাসরি ফোনের নোটিফিকেশন বারে পৌঁছে যাবে।"
    override val resendPushBtn = "পুনরায় পুশ"
    override val openNotificationSettingsBtn = "ফোন নোটিফিকেশন সেটিংস"
    override val livePushAlertBadge = "লাইভ এলার্ট"
    override val openBtn = "খুলুন"
    override val dismissBtn = "বন্ধ"
    override val homeEnablePushTitle = "তাৎক্ষণিক পুশ নোটিফিকেশন চালু করুন"
    override val homeEnablePushSubtitle = "পরীক্ষার রিমাইন্ডার, ফলাফল ও অ্যাডমিন নোটিশ সরাসরি ফোনে পান।"
    override val adminOperationsTab = "অপারেশন ও লগ"
    override val draftQuestionsTitle = "এআই ড্রাফট প্রশ্ন যাচাই"
    override val pendingResultsTitle = "প্রকাশের অপেক্ষায় ফলাফল"
    override val liveSessionsTitle = "চলমান কুইজ সেশন"
    override val auditLogsTitle = "অ্যাডমিন অডিট লগ"
    override val addQuestionBtn = "প্রশ্ন যোগ করুন"
    override val editSheetBtn = "শিট এডিট"
    override val deleteSheetBtn = "শিট মুছুন"
    override val publishResultBtn = "ফলাফল প্রকাশ"
    override val finalizeSessionBtn = "মেয়াদোত্তীর্ণ শেষ"
    override val noInternetTitle = "ইন্টারনেট সংযোগ নেই"
    override val noInternetBody = "পরীক্ষা, ওয়ালেট এবং লাইভ নোটিফিকেশন সিঙ্ক করতে অনলাইন কুইজে সক্রিয় ইন্টারনেট সংযোগ প্রয়োজন।"
    override val checkWifiMobileDataHint = "অনুগ্রহ করে Wi-Fi বা মোবাইল ডাটা চালু করে পুনরায় চেষ্টা করুন।"
    override val retryConnectionBtn = "পুনরায় চেষ্টা করুন"
    override val openInternetSettingsBtn = "Wi-Fi ও ইন্টারনেট সেটিংস"
    override val depositModeLabel = "যাচাইকরণ মোড"
    override val autoModeLabel = "DB রেকর্ড ম্যাচ (ম্যানুয়াল)"
    override val manualModeLabel = "ম্যানুয়াল রিভিউ"
    override val autoVerifyActiveHint = "অ্যাডমিন রিভিউ / DB রেকর্ড যাচাই — লাইভ মার্চেন্ট গেটওয়ে কনফিগার করা হয়নি।"
    override val manualVerifyActiveHint = "ম্যানুয়াল ভেরিফাই চালু আছে — অ্যাডমিন Firebase Database-এ TrxID যাচাই করে ব্যালেন্স যোগ করবেন।"
    override val receiptDetailTitle = "পেমেন্ট রসিদ"
    override val receiptIdLabel = "রসিদ আইডি"
    override val verificationModeLabel = "যাচাইকরণ পদ্ধতি"
    override val verificationSourceLabel = "যাচাই করেছে"
    override val merchantAccountLabel = "মার্চেন্ট / এজেন্ট নম্বর"
    override val senderNumberLabel = "প্রেরকের নম্বর"
    override val adminNoteLabel = "অ্যাডমিন নোট"
    override val methodDisabledMsg = "এই পেমেন্ট মাধ্যমটি বর্তমানে অ্যাডমিন কর্তৃক বন্ধ রয়েছে।"
    override val tapForReceiptHint = "বিস্তারিত রসিদ দেখতে যেকোনো আইটেমে ট্যাপ করুন"
    override val enabledMethodsLabel = "সক্রিয় পেমেন্ট মাধ্যমসমূহ"
    override val connectedSignalLabel = "সংযুক্ত"
    override val disconnectedSignalLabel = "বিচ্ছিন্ন / ত্রুটি"
    override val latencyLabel = "লেটেন্সি"
    override val testAndSaveBtn = "সংরক্ষণ ও টেস্ট সিগন্যাল"
    override val loginSliderSettingsTitle = "লগইন ও রেজিস্টার স্লাইডার সেটিংস"
    override val enableAuthSliderLabel = "অথ স্ক্রিন স্লাইডার চালু"
    override val showOnLoginLabel = "লগইন স্ক্রিনে দেখান"
    override val showOnRegisterLabel = "রেজিস্টার স্ক্রিনে দেখান"
    override val autoPlaySliderLabel = "অটো-প্লে স্লাইড"
    override val sliderIntervalLabel = "স্লাইড সময় (সেকেন্ড)"
    override val transitionEffectLabel = "ট্রানজিশন ইফেক্ট"
    override val swipeEnabledLabel = "ইউজার সোয়াইপ চালু"
    override val showIndicatorsLabel = "ডট ইন্ডিকেটর দেখান"
    override val infiniteLoopLabel = "অবিরাম লুপ"
    override val wrongOnlyFilterLabel = "শুধু ভুল উত্তর"
    override val orangePinkTheme = "অরেঞ্জ-পিংক আধুনিক"
    override val drawerMenuDesc = "নেভিগেশন মেনু খুলুন"
    override val myQuizzesTitle = "আমার কুইজ ও প্রচেষ্টা"
    override val savedQuestionsTitle = "সংরক্ষিত প্রশ্নসমূহ"
    override val achievementsTitle = "অর্জন ও ধারাবাহিকতা"
    override val contactUsTitle = "যোগাযোগ ও পরিচিতি"
    override val streakDaysLabel = "দিনের ধারাবাহিকতা"
    override val unlockedPacksSection = "আনলক করা প্যাক"
    override val inProgressSessionsSection = "চলমান পরীক্ষাসমূহ"
    override val completedAttemptsSection = "সম্পন্ন প্রচেষ্টা"
    override val bookmarkQuestionLabel = "প্রশ্ন সংরক্ষণ"
    override val removeBookmarkLabel = "সংরক্ষিত"
    override val perQuestionTimerLabel = "প্রতি প্রশ্নের সময়"
    override val confirmLockActionBtn = "উত্তর লক ও নিশ্চিত করুন"
    override val backwardNavDisabledNotice = "এই পরীক্ষায় আগের প্রশ্নে ফিরে যাওয়ার সুবিধা বন্ধ রাখা হয়েছে।"
    override val screenProtectionActiveNote = "স্ক্রিন সুরক্ষা চালু আছে (FLAG_SECURE)"
    override val screenProtectionDisclosure = "ডিভাইসের সক্ষমতা অনুযায়ী Android FLAG_SECURE এর মাধ্যমে স্ক্রিনশট ও রেকর্ডিং সীমিত করা হয়েছে।"
    override val dynamicWatermarkLabel = "পরীক্ষার ওয়াটারমার্ক"
    override val generationModeLabel = "প্রশ্নপত্র ধরন"
    override val generationModeCommon = "সাধারণ শিট"
    override val generationModePersonalized = "ভিন্ন / শাফলড শিট"
    override val paymentsComingSoonTitle = "শীঘ্রই আসছে"
    override val paymentsUnavailableNotice = "পেমেন্ট সেবা সাময়িকভাবে বন্ধ আছে। ফ্রি কুইজ এবং অ্যাডমিন কুপন ব্যবহার করতে পারবেন।"
    override val leaderboardScopeGlobal = "সামগ্রিক"
    override val leaderboardScopeWeekly = "সাপ্তাহিক"
    override val leaderboardScopeMonthly = "মাসিক"
    override val leaderboardScopeCategory = "বিষয়ভিত্তিক"
    override val leaderboardScopeSheet = "শিট ভিত্তিক"
    override val leaderboardSuspendedNotice = "মডারেশনের কারণে পাবলিক লিডারবোর্ড থেকে সরানো হয়েছে।"
    override val verificationCodeLabel = "যাচাই কোড"
    override val attemptNumberLabel = "প্রচেষ্টা"
    override val reportDownloadBlockedNotice = "অ্যাডমিন অনুমোদন না দেওয়া পর্যন্ত এই শিটের রিপোর্ট ডাউনলোড বন্ধ আছে।"
    override val updateAvailableTitle = "নতুন আপডেট উপলব্ধ"
    override val forceUpdateTitle = "অ্যাপ আপডেট আবশ্যক"
    override val updateNowBtn = "এখনই আপডেট করুন"
    override val laterBtn = "পরে"
    override val phoneRequiredError = "অ্যাডমিন নীতি অনুযায়ী ফোন নম্বর প্রদান বাধ্যতামূলক।"
    override val adminCategoriesBankTab = "ক্যাটাগরি ও ব্যাংক"
    override val adminLookupModerationTab = "লুকআপ ও মডারেশন"
    override val adminBrandingFlagsTab = "ব্র্যান্ডিং ও ফ্ল্যাগ"
    override val adminReportsDiagnosticsTab = "রিপোর্ট ও স্বাস্থ্য"
    override val csvBulkImportTitle = "CSV / বাল্ক প্রশ্ন ইম্পোর্ট"
    override val importCsvBtn = "প্রশ্নগুলো ইম্পোর্ট করুন"
    override val lookupByCodeOrIdHint = "শিট কোড, UID, সেশন বা রেজাল্ট আইডি লিখুন..."
    override val searchLookupBtn = "খুঁজুন"
    override val suspendLeaderboardBtn = "র‍্যাংক স্থগিত"
    override val restoreLeaderboardBtn = "র‍্যাংক পুনর্বহাল"
    override val brandingSettingsTitle = "ব্র্যান্ড ও যোগাযোগের তথ্য"
    override val featureFlagsTitle = "ফিচার ফ্ল্যাগ ও রোলআউট"
    override val diagnosticsHealthTitle = "ডাটা হেলথ ও ডায়াগনস্টিকস"
    override val runDiagnosticsBtn = "হেলথ চেক চালান"
    override val exportCsvReportBtn = "CSV রিপোর্ট এক্সপোর্ট / শেয়ার"
    override val ownerContactLabel = "পরিচালক / প্রশিক্ষক"
    override val organizationNameLabel = "প্রতিষ্ঠান / একাডেমি"
    override val websiteLabel = "অফিশিয়াল ওয়েবসাইট"
    override val copyUidMsg = "UID কপি হয়েছে"
    override val aiExplainBtn = "Gemini AI দিয়ে ব্যাখ্যা"
    override val explainingWithAiLabel = "Gemini WebSocket-এ ব্যাখ্যা তৈরি হচ্ছে..."
    override val wsTransportLabel = "WebSocket লাইভ"
    override val geminiLiveSettingsTitle = "Gemini Live ও AI সেটিংস"
    override val geminiLiveSettingsSubtitle = "Android Keystore API কী, REST বনাম Bidi Live WebSocket অবস্থা, হ্যান্ডশেক পিং, টেক্সট টেস্ট এবং নিরাপদ ডায়াগনস্টিকস।"
    override val openGeminiLiveSettingsBtn = "Gemini Live ও AI সেটিংস"
    override val restApiStatusLabel = "REST API অবস্থা"
    override val liveWsStatusLabel = "Live WebSocket অবস্থা"
    override val handshakeRttLabel = "WS হ্যান্ডশেক / সেটআপ পিং"
    override val geminiTextRttLabel = "Gemini টেক্সট টার্ন RTT"
    override val wsConnectBtn = "Live WS সংযুক্ত করুন"
    override val wsDisconnectBtn = "বিচ্ছিন্ন করুন"
    override val wsPingCheckBtn = "WS পিং / সেটআপ চেক"
    override val wsTextTestBtn = "টেক্সট টেস্ট চালান"
    override val wsReconnectBtn = "পুনঃসংযোগ করুন"
    override val saveAndValidateKeyBtn = "কী সংরক্ষণ ও যাচাই করুন"
    override val clearKeyBtn = "সংরক্ষিত কী মুছুন"
    override val getGeminiKeyBtn = "Gemini API কী সংগ্রহ করুন"
    override val copyDiagnosticsBtn = "ডায়াগনস্টিকস কপি করুন"
    override val liveModelLabel = "Live WebSocket মডেল"
    override val restModelLabel = "REST ফলব্যাক মডেল"
    override val diagnosticsPanelTitle = "নিরাপদ ডায়াগনস্টিকস"
    override val confirmClearKeyTitle = "Gemini API কী মুছবেন?"
    override val confirmClearKeyBody = "এই ডিভাইসের Android Keystore থেকে এনক্রিপ্টেড কী মুছে ফেলবে এবং সক্রিয় WebSocket সংযোগ বন্ধ করবে।"
    override val questionConfigTitle = "প্রশ্ন কনফিগারেশন"
    override val questionConfigSubtitle = "প্রশ্নের সংখ্যা (১–১০), প্রতি প্রশ্নের সময়, ব্যাক ন্যাভিগেশন, উত্তর নীতি, শাফল এবং নম্বর নির্ধারণ করুন।"
    override val openQuestionConfigBtn = "প্রশ্ন কনফিগারেশন"
    override val questionCountSliderLabel = "প্রশ্নের সংখ্যা (১–১০)"
    override val enablePerQuestionTimerLabel = "প্রতি প্রশ্নের টাইমার চালু"
    override val perQuestionTimeLabel = "প্রতি প্রশ্নের সময়"
    override val customSecondsLabel = "কাস্টম সেকেন্ড (৫–৩০০ সে.)"
    override val calculatedDurationLabel = "স্বয়ংক্রিয় মোট সময়"
    override val customTotalDurationLabel = "ঐচ্ছিক মোট সীমা (সেকেন্ড, খালি = অটো)"
    override val autoAdvanceTimeoutLabel = "সময় শেষ হলে পরের প্রশ্নে অটো-যান"
    override val markTimeoutSkippedLabel = "সময় শেষ হওয়া উত্তরহীন প্রশ্ন স্কিপ ধরুন"
    override val allowBackNavConfigLabel = "আগের প্রশ্নে ফিরে যাওয়ার অনুমতি"
    override val randomizeOrderLabel = "প্রশ্নের ক্রম এলোমেলো করুন (SecureRandom)"
    override val randomizeOptionsLabel = "প্রতি সেশনে A/B/C/D অপশন শাফল করুন"
    override val marksPerQuestionLabel = "প্রতি প্রশ্নের নম্বর"
    override val negativeMarksInputLabel = "ভুল উত্তরে নেগেটিভ মার্ক"
    override val passPercentageLabel = "পাস শতাংশ (%)"
    override val delayedResultLabel = "বিলম্বিত ফলাফল প্রকাশ"
    override val certificateEnabledLabel = "পাস করলে সার্টিফিকেট চালু"
    override val applyConfigBtn = "কনফিগারেশন প্রয়োগ করুন"
    override val resetDefaultsBtn = "ডিফল্ট রিসেট"
    override val gatewayNotConfiguredLabel = "গেটওয়ে কনফিগার করা হয়নি"
    override val gatewayNotConfiguredNotice = "লাইভ bKash/Nagad/Rocket/Upay অটো-গেটওয়ে ওয়েবভুক কনফিগার করা হয়নি। ডিপোজিটগুলো অ্যাডমিনের ম্যানুয়াল যাচাইয়ের জন্য Firebase Database-এ জমা থাকে।"
}
