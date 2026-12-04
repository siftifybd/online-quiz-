package com.example.feature.main

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.core.common.asUiState
import com.example.core.notifications.OnlineQuizMessagingService
import com.example.data.model.ActivityItem
import com.example.data.model.AdminGeneratedQuizResult
import com.example.data.model.AdminManagedUser
import com.example.data.model.AdminSolvedSingleQuestion
import com.example.data.model.AppPublicConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.tasks.await
import com.example.data.model.AutoPaymentRecord
import com.example.data.model.BannerItem
import com.example.data.model.CategoryItem
import com.example.data.model.DepositRequest
import com.example.data.model.EducationalBenefit
import com.example.data.model.FcmInstallationItem
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.IntegrationStatusItem
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LearningPointsAccount
import com.example.data.model.LearningPointsLedgerEntry
import com.example.data.model.NotificationItem
import com.example.data.model.PackUnlockItem
import com.example.data.model.PublicCouponItem
import com.example.data.model.PushNotificationConfig
import com.example.data.model.QuestionReportItem
import com.example.data.model.QuizResult
import com.example.data.model.QuizSession
import com.example.data.model.QuizSheet
import com.example.data.model.RewardLedgerEntry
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
import com.example.data.remote.CreatedSessionResult
import com.example.data.remote.DepositSubmissionResult
import com.example.data.remote.FunctionsRepository
import com.example.data.remote.QuizRepository
import com.example.data.remote.RealtimeDatabaseManager
import com.example.data.remote.WithdrawSubmissionResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(
    private val repository: QuizRepository,
    private val functionsRepository: FunctionsRepository,
    private val currentUserId: String,
    initialLanguageCode: String,
    private val isStudentPreviewMode: Boolean = false
) : ViewModel() {

    private val _claimsIsAdmin = MutableStateFlow(false)

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .asUiState(TAG, "Failed to load user profile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val rtdbAdminFlow = runCatching {
        RealtimeDatabaseManager.observeIsAdmin(currentUserId)
    }.getOrElse { flowOf(false) }

    val isAdmin: StateFlow<Boolean> = if (isStudentPreviewMode) {
        MutableStateFlow(false).asStateFlow()
    } else {
        combine(rtdbAdminFlow, userProfile, _claimsIsAdmin) { rtdbFlag, profileState, claimsFlag ->
            val profile = (profileState as? UiState.Success)?.data
            val roleIsStaff = profile?.role in setOf("admin", "super_admin", "quiz_editor")
            val isBootstrapEmail = profile?.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
            val isBootstrapUid = currentUserId == BOOTSTRAP_ADMIN_UID
            rtdbFlag || roleIsStaff || isBootstrapEmail || isBootstrapUid || claimsFlag
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            currentUserId == BOOTSTRAP_ADMIN_UID
        )
    }

    val publicConfig: StateFlow<AppPublicConfig?> = repository.observePublicConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val banners: StateFlow<List<BannerItem>> = repository.observeActiveBanners()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val subjects: StateFlow<UiState<List<SubjectItem>>> = repository.observeSubjects()
        .asUiState(TAG, "Failed to load subjects")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val categories: StateFlow<List<CategoryItem>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val quizSheets: StateFlow<UiState<List<QuizSheet>>> = repository.observeQuizSheets()
        .asUiState(TAG, "Failed to load quiz sheets")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val packUnlocks: StateFlow<List<PackUnlockItem>> = repository.observePackUnlocks(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userSessions: StateFlow<List<QuizSession>> = repository.observeUserSessions(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userResults: StateFlow<UiState<List<QuizResult>>> = repository.observeUserResults(currentUserId)
        .asUiState(TAG, "Failed to load results")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activityItems: StateFlow<UiState<List<ActivityItem>>> = repository.observeActivity(currentUserId)
        .asUiState(TAG, "Failed to load activity")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userNotifications: StateFlow<UiState<List<NotificationItem>>> = repository.observeUserNotifications(currentUserId)
        .asUiState(TAG, "Failed to load notifications")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val globalAnnouncements: StateFlow<List<GlobalAnnouncement>> = repository.observeGlobalAnnouncements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val supportTickets: StateFlow<UiState<List<SupportTicket>>> = repository.observeSupportTickets(currentUserId)
        .asUiState(TAG, "Failed to load support tickets")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val rewardLedger: StateFlow<UiState<List<RewardLedgerEntry>>> = repository.observeRewardLedger(currentUserId)
        .asUiState(TAG, "Failed to load reward ledger")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val learningPointsAccount: StateFlow<LearningPointsAccount?> =
        repository.observeLearningPointsAccount(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val learningPointsLedger: StateFlow<List<LearningPointsLedgerEntry>> =
        repository.observeLearningPointsLedger(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val educationalBenefits: StateFlow<List<EducationalBenefit>> =
        repository.observeEducationalBenefits()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activeCoupons: StateFlow<List<PublicCouponItem>> =
        repository.observeActiveCoupons()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- Wallet Streams ---
    val walletConfig: StateFlow<WalletConfig> = repository.observeWalletConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), WalletConfig())

    val walletAccount: StateFlow<WalletAccount> = repository.observeWalletAccount(currentUserId)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            WalletAccount(id = currentUserId, userId = currentUserId)
        )

    val walletTransactions: StateFlow<List<WalletTransaction>> = repository.observeWalletTransactions(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val depositRequests: StateFlow<List<DepositRequest>> = repository.observeDepositRequests(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val withdrawalRequests: StateFlow<List<WithdrawalRequest>> = repository.observeWithdrawalRequests(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- Admin Portal Streams (strictly gated on isAdmin to avoid permission errors) ---
    val allBannersAdmin: StateFlow<List<BannerItem>> = isAdmin
        .flatMapLatest { if (it) repository.observeAllBannersAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allDepositsAdmin: StateFlow<List<DepositRequest>> = isAdmin
        .flatMapLatest { if (it) repository.observeAllDepositRequestsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allWithdrawalsAdmin: StateFlow<List<WithdrawalRequest>> = isAdmin
        .flatMapLatest { if (it) repository.observeAllWithdrawalRequestsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val autoPaymentRecordsAdmin: StateFlow<List<AutoPaymentRecord>> = isAdmin
        .flatMapLatest { if (it) repository.observeAutoPaymentRecordsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val systemBackupsAdmin: StateFlow<List<SystemBackupItem>> = isAdmin
        .flatMapLatest { if (it) repository.observeSystemBackupsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val integrationStatusesAdmin: StateFlow<List<IntegrationStatusItem>> = isAdmin
        .flatMapLatest { if (it) repository.observeIntegrationStatusesAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allSubjectsAdmin: StateFlow<List<SubjectItem>> = isAdmin
        .flatMapLatest { if (it) repository.observeAllSubjectsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allQuizSheetsAdmin: StateFlow<List<QuizSheet>> = isAdmin
        .flatMapLatest { if (it) repository.observeAllQuizSheetsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allSupportTicketsAdmin: StateFlow<List<SupportTicket>> = isAdmin
        .flatMapLatest { if (it) repository.observeAllSupportTicketsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val pushConfig: StateFlow<PushNotificationConfig> = repository.observePushConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PushNotificationConfig())

    val allNotificationsAdmin: StateFlow<List<GlobalAnnouncement>> = isAdmin
        .flatMapLatest { if (it) repository.observeAllNotificationsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val fcmInstallationsAdmin: StateFlow<List<FcmInstallationItem>> = isAdmin
        .flatMapLatest { if (it) repository.observeFcmInstallationsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allCouponsAdmin: StateFlow<List<PublicCouponItem>> = isAdmin
        .flatMapLatest { if (it) repository.observeAllCouponsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allBenefitsAdmin: StateFlow<List<EducationalBenefit>> = isAdmin
        .flatMapLatest { if (it) repository.observeAllBenefitsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val questionReportsAdmin: StateFlow<List<QuestionReportItem>> = isAdmin
        .flatMapLatest { if (it) repository.observeQuestionReportsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _adminUsers = MutableStateFlow<List<AdminManagedUser>>(emptyList())
    val adminUsers: StateFlow<List<AdminManagedUser>> = _adminUsers.asStateFlow()

    private val _exportedDataSummary = MutableStateFlow<String?>(null)
    val exportedDataSummary: StateFlow<String?> = _exportedDataSummary.asStateFlow()

    private val _leaderboardState = MutableStateFlow<UiState<List<LeaderboardEntry>>>(UiState.Loading)
    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = _leaderboardState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    private val _adminGeneratedQuizResult = MutableStateFlow<AdminGeneratedQuizResult?>(null)
    val adminGeneratedQuizResult: StateFlow<AdminGeneratedQuizResult?> = _adminGeneratedQuizResult.asStateFlow()

    private val _adminSolvedQuestion = MutableStateFlow<AdminSolvedSingleQuestion?>(null)
    val adminSolvedQuestion: StateFlow<AdminSolvedSingleQuestion?> = _adminSolvedQuestion.asStateFlow()

    private val _impersonatedStudentUser = MutableStateFlow<AdminManagedUser?>(null)
    val impersonatedStudentUser: StateFlow<AdminManagedUser?> = _impersonatedStudentUser.asStateFlow()

    init {
        if (!isStudentPreviewMode) {
            viewModelScope.launch {
                repository.ensureUserProfile(initialLanguageCode)
                functionsRepository.getWalletDashboard()
                syncAdminClaimsFromServer()
            }
            viewModelScope.launch {
                rtdbAdminFlow.collect { rtdbFlag ->
                    if (rtdbFlag && !_claimsIsAdmin.value) {
                        syncAdminClaimsFromServer()
                    }
                }
            }
            viewModelScope.launch {
                isAdmin
                    .flatMapLatest { adminActive ->
                        if (adminActive) repository.observeAllUsersAdmin() else flowOf(emptyList())
                    }
                    .collect { liveUsers ->
                        if (liveUsers.isNotEmpty() || _adminUsers.value.isNotEmpty()) {
                            _adminUsers.value = liveUsers
                        }
                    }
            }
            viewModelScope.launch {
                isAdmin.collect { adminActive ->
                    if (adminActive && _adminUsers.value.isEmpty()) {
                        refreshAdminUsersInternal()
                    }
                }
            }
            viewModelScope.launch {
                isAdmin.collect { adminActive ->
                    if (adminActive) {
                        while (isActive && isAdmin.value) {
                            if (pushConfig.value.autoDispatchScheduled) {
                                functionsRepository.dispatchDueScheduledNotices()
                            }
                            delay(15_000L)
                        }
                    }
                }
            }
        }
    }

    fun loginAsStudentUser(user: AdminManagedUser) {
        val isStaff = user.role in setOf("admin", "super_admin", "quiz_editor") ||
            RealtimeDatabaseManager.isBootstrapAdminUid(user.uid) ||
            user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
        if (isStaff) {
            _actionMessage.value = "Admin account cannot switch into User role."
            return
        }
        if (user.disabled || user.status == "suspended") {
            _actionMessage.value = "Suspended user cannot be opened in Student Session."
            return
        }
        _impersonatedStudentUser.value = user
    }

    fun exitStudentUserPreview() {
        _impersonatedStudentUser.value = null
    }

    private suspend fun syncAdminClaimsFromServer() {
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        if (currentUser != null) {
            val tokenRes = runCatching { currentUser.getIdToken(false).await() }.getOrNull()
            val claims = tokenRes?.claims
            val hasClaim = claims?.get("admin") == true ||
                (claims?.get("role") as? String) in setOf("admin", "super_admin", "quiz_editor")
            if (hasClaim) {
                _claimsIsAdmin.value = true
            }
        }
        val syncRes = functionsRepository.syncMyAdminClaims()
        syncRes.onSuccess { serverIsAdmin ->
            if (serverIsAdmin) {
                _claimsIsAdmin.value = true
                runCatching { FirebaseAuth.getInstance().currentUser?.getIdToken(true)?.await() }
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearAdminAiResults() {
        _adminGeneratedQuizResult.value = null
        _adminSolvedQuestion.value = null
    }

    fun observeReviews(resultId: String) =
        repository.observeResultReviews(resultId, currentUserId)
            .asUiState(TAG, "Failed to load answer reviews")

    fun observeTicketMessages(ticketId: String) =
        repository.observeSupportMessages(ticketId, currentUserId)
            .asUiState(TAG, "Failed to load support messages")

    fun startQuizSession(
        sheetId: String,
        sheetCode: String? = null,
        onStarted: (CreatedSessionResult) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.createQuizSession(sheetId, sheetCode)
            _isBusy.value = false
            res.onSuccess(onStarted)
                .onFailure { err ->
                    val raw = err.localizedMessage
                    _actionMessage.value = if (raw.isNullOrBlank() || raw.equals("NOT_FOUND", ignoreCase = true)) {
                        "Could not start quiz session."
                    } else {
                        raw
                    }
                }
        }
    }

    fun generateAndSolveQuizAdmin(
        topic: String,
        subjectTitle: String,
        difficulty: String,
        language: String,
        questionCount: Int,
        accessType: String,
        priceBdt: Double,
        rewardBdt: Double,
        publishNow: Boolean
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.adminGenerateAndSolveQuiz(
                topic = topic,
                subjectTitle = subjectTitle,
                difficulty = difficulty,
                language = language,
                questionCount = questionCount,
                accessType = accessType,
                priceBdt = priceBdt,
                rewardBdt = rewardBdt,
                publishNow = publishNow
            )
            _isBusy.value = false
            res.onSuccess { generated ->
                _adminGeneratedQuizResult.value = generated
                _actionMessage.value = "Generated & auto-solved ${generated.questionCount} questions (${generated.sheetCode})"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to generate & solve quiz with Gemini"
            }
        }
    }

    fun solveCustomQuestionAdmin(
        questionText: String,
        optionA: String = "",
        optionB: String = "",
        optionC: String = "",
        optionD: String = ""
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.adminSolveQuestionWithGemini(
                questionText = questionText,
                optionA = optionA,
                optionB = optionB,
                optionC = optionC,
                optionD = optionD
            )
            _isBusy.value = false
            res.onSuccess { solved ->
                _adminSolvedQuestion.value = solved
                _actionMessage.value = "Gemini solved question (${solved.correctOption})"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to solve question with Gemini"
            }
        }
    }

    fun refreshWalletDashboard() {
        viewModelScope.launch {
            functionsRepository.getWalletDashboard()
        }
    }

    fun submitDeposit(
        provider: String,
        amount: Double,
        trxId: String,
        senderNumber: String = "",
        onResult: (DepositSubmissionResult) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.submitDepositRequest(provider, amount, trxId, senderNumber)
            _isBusy.value = false
            res.onSuccess(onResult)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Deposit verification failed"
                }
        }
    }

    fun saveWithdrawPinAndAccount(
        provider: String,
        accountNumber: String,
        pin: String,
        currentPin: String = "",
        onSaved: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.saveWithdrawalPinAndAccount(provider, accountNumber, pin, currentPin)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Payout method & Withdrawal PIN saved"
                onSaved()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not save payout settings"
            }
        }
    }

    fun submitWithdraw(
        provider: String,
        accountNumber: String,
        amount: Double,
        pin: String,
        onSubmitted: (WithdrawSubmissionResult) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.submitWithdrawalRequest(provider, accountNumber, amount, pin)
            _isBusy.value = false
            res.onSuccess(onSubmitted)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Withdrawal request failed"
                }
        }
    }

    fun unlockWithWallet(sheetId: String, onUnlocked: () -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.unlockQuizWithWallet(sheetId)
            _isBusy.value = false
            res.onSuccess { newBal ->
                _actionMessage.value = "Quiz unlocked! Remaining balance: ৳$newBal"
                onUnlocked()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Wallet payment failed"
            }
        }
    }

    // --- Admin Portal Actions ---

    fun reviewDepositAdmin(requestId: String, action: String, note: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.reviewDepositRequest(requestId, action, note)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Deposit $action completed" },
                onFailure = { it.localizedMessage ?: "Action failed" }
            )
        }
    }

    fun reviewWithdrawalAdmin(requestId: String, action: String, note: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.reviewWithdrawalRequest(requestId, action, note)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Withdrawal $action completed" },
                onFailure = { it.localizedMessage ?: "Action failed" }
            )
        }
    }

    fun saveWalletConfigAdmin(
        walletEnabled: Boolean,
        autoVerifyEnabled: Boolean,
        minDeposit: Double,
        maxDeposit: Double,
        defaultDepositAmount: Double,
        minWithdraw: Double,
        maxWithdraw: Double,
        providerNumbers: Map<String, String>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.updateWalletConfig(
                walletEnabled,
                autoVerifyEnabled,
                minDeposit,
                maxDeposit,
                defaultDepositAmount,
                minWithdraw,
                maxWithdraw,
                providerNumbers
            )
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Wallet settings updated" },
                onFailure = { it.localizedMessage ?: "Failed to update wallet settings" }
            )
        }
    }

    fun addAutoPaymentRecordAdmin(provider: String, trxId: String, amount: Double, senderNumber: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.addAutoPaymentRecord(provider, trxId, amount, senderNumber)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Auto-payment TrxID added" },
                onFailure = { it.localizedMessage ?: "Failed to add TrxID record" }
            )
        }
    }

    fun grantAdminByEmail(email: String, role: String = "admin") {
        grantAdminByEmailOrUid(email, role, active = true)
    }

    fun grantAdminByEmailOrUid(emailOrUid: String, role: String = "admin", active: Boolean = true) {
        val clean = emailOrUid.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = if (clean.contains("@")) {
                functionsRepository.addAdminByEmail(clean, role, active)
            } else {
                functionsRepository.addAdminByUid(clean, role, active)
            }
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = {
                    refreshAdminUsersInternal()
                    if (active) "Admin role granted to $it" else "Admin role revoked for $it"
                },
                onFailure = { it.localizedMessage ?: "Failed to update admin role" }
            )
        }
    }

    private suspend fun refreshAdminUsersInternal() {
        functionsRepository.adminListUsers().onSuccess { users ->
            _adminUsers.value = users
        }
    }

    fun loadAdminUsersAdmin() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.adminListUsers()
            _isBusy.value = false
            res.onSuccess { users ->
                _adminUsers.value = users
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not load user directory"
            }
        }
    }

    fun setUserBannedAdmin(targetUid: String, banned: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.adminSetUserStatus(targetUid, banned)
            _isBusy.value = false
            res.onSuccess { status ->
                _actionMessage.value = if (banned) "User suspended ($status)" else "User restored ($status)"
                refreshAdminUsersInternal()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update user status"
            }
        }
    }

    fun deleteUserAdmin(targetUid: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.adminDeleteUser(targetUid)
            _isBusy.value = false
            res.onSuccess {
                _adminUsers.value = _adminUsers.value.filterNot { it.uid == targetUid }
                _actionMessage.value = "User account deleted"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to delete user"
            }
        }
    }

    fun createSubjectAdmin(nameEn: String, nameBn: String, descriptionEn: String, order: Long = 1L) {
        if (nameEn.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createSubjectAdmin(nameEn, nameBn, descriptionEn, order)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Subject created" },
                onFailure = { it.localizedMessage ?: "Failed to create subject" }
            )
        }
    }

    fun toggleSubjectArchivedAdmin(subjectId: String, archived: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.toggleSubjectArchivedAdmin(subjectId, archived)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { if (archived) "Subject archived" else "Subject restored" },
                onFailure = { it.localizedMessage ?: "Failed to update subject" }
            )
        }
    }

    fun createManualQuizAdmin(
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
    ) {
        if (subjectId.isBlank() || titleEn.isBlank() || questionText.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createQuizSheetWithSampleQuestionAdmin(
                subjectId = subjectId,
                titleEn = titleEn,
                titleBn = titleBn,
                difficulty = difficulty,
                accessType = accessType,
                priceBdt = priceBdt,
                rewardBdt = rewardBdt,
                questionText = questionText,
                optionA = optionA,
                optionB = optionB,
                optionC = optionC,
                optionD = optionD,
                correctOption = correctOption
            )
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { code -> "Quiz sheet published (#$code)" },
                onFailure = { it.localizedMessage ?: "Failed to create quiz sheet" }
            )
        }
    }

    fun toggleQuizSheetStatusAdmin(sheetId: String, nextStatus: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.toggleQuizSheetStatusAdmin(sheetId, nextStatus)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Quiz sheet status: $nextStatus" },
                onFailure = { it.localizedMessage ?: "Failed to update quiz sheet" }
            )
        }
    }

    fun replySupportTicketAdmin(ticket: SupportTicket, replyText: String, nextStatus: String = "in_progress") {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.sendAdminSupportReply(ticket, replyText, nextStatus)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Support reply sent" },
                onFailure = { it.localizedMessage ?: "Failed to send support reply" }
            )
        }
    }

    fun publishAnnouncementAdmin(titleEn: String, titleBn: String, bodyEn: String, bodyBn: String) {
        publishOrScheduleNoticeAdmin(
            titleEn = titleEn,
            titleBn = titleBn,
            bodyEn = bodyEn,
            bodyBn = bodyBn
        )
    }

    fun publishOrScheduleNoticeAdmin(
        titleEn: String,
        titleBn: String = titleEn,
        bodyEn: String,
        bodyBn: String = bodyEn,
        category: String = "announcements",
        deepLink: String = "",
        scheduledAtMs: Long = 0L,
        targetAudience: String = "all",
        targetUserId: String = "",
        context: Context? = null
    ) {
        if (titleEn.isBlank() || bodyEn.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.publishOrScheduleNotice(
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
            _isBusy.value = false
            res.onSuccess { notice ->
                if (notice.status == "scheduled") {
                    _actionMessage.value = "Notification scheduled for delivery"
                } else {
                    if (context != null) {
                        OnlineQuizMessagingService.showSystemPushNotification(
                            context = context,
                            notificationId = notice.id,
                            title = notice.titleEn,
                            body = notice.bodyEn,
                            category = notice.category,
                            deepLink = notice.deepLink,
                            bypassDedup = true
                        )
                    }
                    _actionMessage.value = "Push notification sent to ${notice.deliveredCount} users"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to send notification"
            }
        }
    }

    fun editNoticeAdmin(
        notificationId: String,
        titleEn: String,
        titleBn: String = titleEn,
        bodyEn: String,
        bodyBn: String = bodyEn,
        category: String = "announcements",
        deepLink: String = "",
        scheduledAtMs: Long = 0L,
        forceSendNow: Boolean = false
    ) {
        if (notificationId.isBlank() || titleEn.isBlank() || bodyEn.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.editNotice(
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
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = {
                    if (forceSendNow) "Scheduled notice pushed now (${it.deliveredCount} users)"
                    else "Notification updated"
                },
                onFailure = { it.localizedMessage ?: "Failed to update notification" }
            )
        }
    }

    fun pushScheduledNowAdmin(notice: GlobalAnnouncement, context: Context? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.editNotice(
                notificationId = notice.id,
                titleEn = notice.titleEn,
                titleBn = notice.titleBn,
                bodyEn = notice.bodyEn,
                bodyBn = notice.bodyBn,
                category = notice.category,
                deepLink = notice.deepLink.orEmpty(),
                scheduledAtMs = 0L,
                forceSendNow = true
            )
            _isBusy.value = false
            res.onSuccess { sent ->
                if (context != null) {
                    OnlineQuizMessagingService.showSystemPushNotification(
                        context = context,
                        notificationId = sent.id,
                        title = sent.titleEn,
                        body = sent.bodyEn,
                        category = sent.category,
                        deepLink = sent.deepLink,
                        bypassDedup = true
                    )
                }
                _actionMessage.value = "Scheduled notification pushed to ${sent.deliveredCount} users"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Push failed"
            }
        }
    }

    fun deleteNoticeAdmin(notificationId: String) {
        if (notificationId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.deleteNotice(notificationId)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Notification deleted" },
                onFailure = { it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun dispatchDueScheduledNoticesNow(context: Context? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.dispatchDueScheduledNotices()
            _isBusy.value = false
            res.onSuccess { list ->
                if (context != null) {
                    list.forEach { notice ->
                        OnlineQuizMessagingService.showSystemPushNotification(
                            context = context,
                            notificationId = notice.id,
                            title = notice.titleEn,
                            body = notice.bodyEn,
                            category = notice.category,
                            deepLink = notice.deepLink,
                            bypassDedup = true
                        )
                    }
                }
                _actionMessage.value = if (list.isEmpty()) {
                    "No due scheduled notifications right now"
                } else {
                    "Dispatched ${list.size} scheduled notifications"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Scheduler check failed"
            }
        }
    }

    fun savePushConfigAdmin(
        webPushVapidKey: String,
        pushEnabled: Boolean,
        autoDispatchScheduled: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.savePushConfig(webPushVapidKey, pushEnabled, autoDispatchScheduled)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Push & VAPID configuration saved" },
                onFailure = { it.localizedMessage ?: "Failed to save push config" }
            )
        }
    }

    fun sendTestPushNotification(context: Context, title: String = "Online Quiz Push Test", body: String = "Firebase Push & Android notification channel are active.") {
        val delivered = OnlineQuizMessagingService.showSystemPushNotification(
            context = context,
            notificationId = "test_${System.currentTimeMillis()}",
            title = title,
            body = body,
            category = "announcements",
            deepLink = "notifications",
            bypassDedup = true
        )
        _actionMessage.value = if (delivered) {
            "Push notification triggered on this device"
        } else {
            "Please grant Android Notification permission first"
        }
    }

    fun setFcmOptIn(enabled: Boolean) {
        viewModelScope.launch {
            repository.setFcmOptIn(enabled)
        }
    }

    fun updateQuestionReportStatusAdmin(reportId: String, nextStatus: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateQuestionReportStatusAdmin(reportId, nextStatus)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Report marked $nextStatus" },
                onFailure = { it.localizedMessage ?: "Failed to update report" }
            )
        }
    }

    fun createCouponAdmin(
        code: String,
        descriptionEn: String,
        benefitType: String,
        targetSheetId: String,
        maxUses: Long
    ) {
        if (code.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createCouponAdmin(code, descriptionEn, descriptionEn, benefitType, targetSheetId, maxUses)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Coupon $it created" },
                onFailure = { it.localizedMessage ?: "Failed to create coupon" }
            )
        }
    }

    fun toggleCouponActiveAdmin(couponId: String, active: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.toggleCouponActiveAdmin(couponId, active)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { if (active) "Coupon activated" else "Coupon paused" },
                onFailure = { it.localizedMessage ?: "Update failed" }
            )
        }
    }

    fun deleteCouponAdmin(couponId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteCouponAdmin(couponId)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Coupon deleted" },
                onFailure = { it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun createBenefitAdmin(titleEn: String, descriptionEn: String, pointsCost: Long, targetSheetId: String) {
        if (titleEn.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createBenefitAdmin(titleEn, titleEn, descriptionEn, pointsCost, targetSheetId)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Learning benefit created" },
                onFailure = { it.localizedMessage ?: "Failed to create benefit" }
            )
        }
    }

    fun toggleBenefitActiveAdmin(benefitId: String, active: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.toggleBenefitActiveAdmin(benefitId, active)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { if (active) "Benefit enabled" else "Benefit disabled" },
                onFailure = { it.localizedMessage ?: "Update failed" }
            )
        }
    }

    fun deleteBenefitAdmin(benefitId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteBenefitAdmin(benefitId)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Benefit deleted" },
                onFailure = { it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun updateAppPublicConfigAdmin(
        walletEnabled: Boolean,
        sliderEnabled: Boolean,
        leaderboardEnabled: Boolean,
        maintenanceMode: Boolean,
        showWalletShortcut: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.adminUpdatePublicSettings(
                walletEnabled = walletEnabled,
                sliderEnabled = sliderEnabled,
                leaderboardEnabled = leaderboardEnabled,
                maintenanceMode = maintenanceMode,
                showWalletShortcut = showWalletShortcut
            )
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "App settings saved" },
                onFailure = { it.localizedMessage ?: "Failed to update app settings" }
            )
        }
    }

    fun configureFirebaseBackup(connected: Boolean, schedule: String = "daily") {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.configureFirebaseBackup(connected, schedule)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { if (connected) "Firebase Backup connected" else "Firebase Backup disconnected" },
                onFailure = { it.localizedMessage ?: "Backup update failed" }
            )
        }
    }

    fun runFirebaseBackupSyncNow() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.runFirebaseBackupSync()
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Backup synced ($it)" },
                onFailure = { it.localizedMessage ?: "Backup sync failed" }
            )
        }
    }

    fun uploadBannerAndCreate(
        context: Context,
        imageUri: Uri?,
        imageUrlInput: String,
        titleEn: String,
        subtitleEn: String,
        placement: String,
        order: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            var finalUrl = imageUrlInput.trim()
            if (imageUri != null) {
                val bytes = runCatching {
                    context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                }.getOrNull()
                if (bytes == null || bytes.size > 3 * 1024 * 1024) {
                    _isBusy.value = false
                    _actionMessage.value = "Selected image must be 3 MB or smaller"
                    return@launch
                }
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val upRes = functionsRepository.uploadPublicBannerImage(base64, "slider_${placement}")
                if (upRes.isFailure) {
                    _isBusy.value = false
                    _actionMessage.value = upRes.exceptionOrNull()?.localizedMessage
                        ?: "ImgBB upload failed. Configure ImgBB API key first."
                    return@launch
                }
                finalUrl = upRes.getOrThrow()
            }
            if (finalUrl.isBlank()) {
                _isBusy.value = false
                _actionMessage.value = "Pick an image or enter an image URL"
                return@launch
            }
            val createRes = repository.createBanner(
                titleEn = titleEn,
                titleBn = titleEn,
                subtitleEn = subtitleEn,
                subtitleBn = subtitleEn,
                imageUrl = finalUrl,
                placement = placement,
                order = order
            )
            _isBusy.value = false
            createRes.onSuccess {
                _actionMessage.value = "Slider banner added ($placement)"
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save banner"
            }
        }
    }

    fun deleteBannerAdmin(bannerId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteBanner(bannerId)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Banner deleted" },
                onFailure = { it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun toggleBannerActiveAdmin(bannerId: String, active: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.toggleBannerActiveAdmin(bannerId, active)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { if (active) "Banner enabled" else "Banner hidden" },
                onFailure = { it.localizedMessage ?: "Failed to update banner" }
            )
        }
    }

    fun updateBannerAdmin(
        bannerId: String,
        titleEn: String,
        subtitleEn: String,
        placement: String,
        order: Long,
        active: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateBannerAdmin(
                bannerId = bannerId,
                titleEn = titleEn,
                titleBn = titleEn,
                subtitleEn = subtitleEn,
                subtitleBn = subtitleEn,
                placement = placement,
                order = order,
                active = active
            )
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Banner updated" },
                onFailure = { it.localizedMessage ?: "Failed to update banner" }
            )
        }
    }

    fun testOrSaveIntegrationKey(provider: String, apiKey: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = if (provider == "gemini") {
                functionsRepository.testGeminiConnection(apiKey)
            } else {
                functionsRepository.testImageBBConnection(apiKey)
            }
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "${provider.uppercase()} status: $it" },
                onFailure = { it.localizedMessage ?: "Integration check failed" }
            )
        }
    }

    fun removeIntegrationKey(provider: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.removeIntegrationSecret(provider)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "${provider.uppercase()} key removed" },
                onFailure = { it.localizedMessage ?: "Remove failed" }
            )
        }
    }

    fun updateProfile(displayName: String, phone: String?, languageCode: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateUserProfile(displayName, phone, languageCode)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Profile updated"
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Update failed"
            }
        }
    }

    fun syncPreferences(prefs: UserPreferencesDoc) {
        viewModelScope.launch {
            repository.syncUserPreferences(prefs)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(ids)
        }
    }

    fun archiveNotification(id: String) {
        viewModelScope.launch {
            repository.archiveNotification(id)
        }
    }

    fun reportQuestion(questionId: String, sheetId: String, sessionId: String, reason: String) {
        viewModelScope.launch {
            val res = repository.reportQuestion(questionId, sheetId, sessionId, reason)
            _actionMessage.value = if (res.isSuccess) {
                "Question report submitted"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to report question"
            }
        }
    }

    fun createSupportTicket(
        subject: String,
        category: String,
        priority: String,
        message: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createSupportTicket(subject, category, priority, message)
            _isBusy.value = false
            res.onSuccess(onCreated)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not create ticket" }
        }
    }

    fun updateSupportTicketStatus(ticketId: String, status: String) {
        viewModelScope.launch {
            val res = repository.updateSupportTicketStatus(ticketId, status)
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Status update failed"
            }
        }
    }

    fun sendSupportMessage(
        context: Context,
        ticketId: String,
        text: String,
        attachmentUri: Uri? = null,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            var url: String? = null
            var name: String? = null
            if (attachmentUri != null) {
                _uploadProgress.value = 0.05f
                val upload = repository.uploadSupportAttachment(
                    context = context,
                    ticketId = ticketId,
                    uri = attachmentUri,
                    onProgress = { _uploadProgress.value = it }
                )
                _uploadProgress.value = null
                if (upload.isFailure) {
                    _isBusy.value = false
                    _actionMessage.value = upload.exceptionOrNull()?.localizedMessage ?: "Upload failed"
                    return@launch
                }
                val pair = upload.getOrNull()
                url = pair?.first
                name = pair?.second
            }
            val res = repository.sendSupportMessage(ticketId, text, url, name)
            _isBusy.value = false
            res.onSuccess { onSent() }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Message failed" }
        }
    }

    fun redeemCoupon(code: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.redeemCoupon(code)
            _isBusy.value = false
            _actionMessage.value = res.getOrElse { it.localizedMessage ?: "Coupon failed" }
        }
    }

    fun redeemLearningBenefit(benefitId: String? = null, sheetId: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.redeemLearningBenefit(benefitId, sheetId)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { remaining -> "Benefit redeemed. Remaining points: $remaining" },
                onFailure = { it.localizedMessage ?: "Redemption unavailable" }
            )
        }
    }

    fun clearExportedDataSummary() {
        _exportedDataSummary.value = null
    }

    fun requestDataExport() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.exportUserData()
            _isBusy.value = false
            res.onSuccess { summary ->
                _exportedDataSummary.value = summary
                _actionMessage.value = summary
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Export unavailable"
            }
        }
    }

    fun requestAccountDeletion() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = functionsRepository.requestAccountDeletion()
            _isBusy.value = false
            _actionMessage.value = res.getOrElse { it.localizedMessage ?: "Deletion request failed" }
        }
    }

    fun loadLeaderboard(sheetId: String? = null) {
        viewModelScope.launch {
            _leaderboardState.value = UiState.Loading
            val res = functionsRepository.getLeaderboard(sheetId = sheetId, limit = 25)
            _leaderboardState.value = res.fold(
                onSuccess = { entries -> UiState.Success(entries) },
                onFailure = { err -> UiState.Error(err.localizedMessage ?: "Failed to load leaderboard") }
            )
        }
    }

    fun uploadAvatar(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.uploadProfileAvatar(context, uri, functionsRepository)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Profile photo updated" },
                onFailure = { it.localizedMessage ?: "Photo upload failed" }
            )
        }
    }

    private companion object {
        const val TAG = "AppViewModel"
        const val STOP_TIMEOUT_MS = 5000L
        const val BOOTSTRAP_ADMIN_EMAIL = "mdaponww2025@gmail.com"
        const val BOOTSTRAP_ADMIN_UID = "LLRnT87ftxSbKIFCp5iVUuFCwSr1"
    }
}
