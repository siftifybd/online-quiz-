package com.example.core.navigation

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.common.UiState
import com.example.core.common.dismissFocusAndTextToolbar
import com.example.core.localization.strings
import com.example.core.notifications.OnlineQuizMessagingService
import com.example.data.local.LocalSettings
import com.example.data.local.PreferencesRepository
import com.example.data.model.UserPreferencesDoc
import com.example.data.remote.AuthErrorCode
import com.example.data.remote.AuthRepository
import com.example.data.remote.FacebookAuthHelper
import com.example.data.remote.FunctionsRepository
import com.example.data.remote.QuizRepository
import com.example.feature.activity.ActivityScreen
import com.example.feature.activity.NotificationsScreen
import com.example.feature.admin.AdminPanelScreen
import com.example.feature.auth.AccountBlockedScreen
import com.example.feature.auth.ActiveAuthProvider
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.ForgotPasswordScreen
import com.example.feature.auth.LoginScreen
import com.example.feature.auth.OnboardingScreen
import com.example.feature.auth.RegisterScreen
import com.example.feature.auth.SplashGateScreen
import com.example.feature.auth.VerifyEmailScreen
import com.example.feature.explore.ExploreScreen
import com.example.feature.explore.QrScannerScreen
import com.example.feature.explore.QuizDetailScreen
import com.example.feature.home.HomeScreen
import com.example.feature.main.AppViewModel
import com.example.feature.profile.ProfileScreen
import com.example.feature.profile.SettingsScreen
import com.example.feature.quiz.QuizSessionScreen
import com.example.feature.quiz.QuizSessionViewModel
import com.example.feature.results.AnswerReviewScreen
import com.example.feature.results.LeaderboardScreen
import com.example.feature.results.ResultDetailScreen
import com.example.feature.results.ResultsDashboardScreen
import com.example.feature.support.SupportChatScreen
import com.example.feature.support.SupportTicketsScreen
import com.example.core.localization.bilingualText
import com.example.feature.wallet.WalletScreen
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.Calendar

private object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val RESULTS = "results"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
    const val QUIZ_DETAIL = "quiz_detail/{sheetId}"
    const val QUIZ_SESSION = "quiz_session/{sessionId}"
    const val RESULT_DETAIL = "result_detail/{resultId}"
    const val ANSWER_REVIEW = "answer_review/{resultId}"
    const val ACTIVITY = "activity"
    const val SETTINGS = "settings"
    const val SUPPORT = "support"
    const val SUPPORT_CHAT = "support_chat/{ticketId}"
    const val WALLET = "wallet"
    const val QR_SCANNER = "qr_scanner"
    const val LEADERBOARD = "leaderboard"
}

private data class BottomTab(
    val route: String,
    val icon: ImageVector,
    val label: String,
    val tag: String
)

private enum class UnauthenticatedDestination {
    LOGIN,
    REGISTER,
    FORGOT_PASSWORD
}

@Composable
fun OnlineQuizRoot(
    settings: LocalSettings,
    preferencesRepository: PreferencesRepository,
    authRepository: AuthRepository,
    initialDeepLinkSheetCode: String?
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                AuthViewModel(
                    authGateway = authRepository,
                    onPersistRememberMe = { remember, email ->
                        preferencesRepository.setRememberMe(remember, email)
                    },
                    initialSavedEmail = settings.savedEmail,
                    initialRememberMe = settings.rememberMe
                )
            }
        }
    )
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(settings.rememberMe, settings.savedEmail) {
        authViewModel.syncRememberedEmail(settings.rememberMe, settings.savedEmail)
    }

    var splashDone by remember { mutableStateOf(false) }
    var autoSignInAttempted by remember { mutableStateOf(false) }
    var authDestination by remember { mutableStateOf(UnauthenticatedDestination.LOGIN) }
    val currentUser by authRepository.observeAuthState().collectAsStateWithLifecycle(initialValue = authRepository.currentUser)

    LaunchedEffect(currentUser?.uid, authDestination) {
        dismissFocusAndTextToolbar(focusManager, textToolbar)
    }

    val authSliderRepo = remember(context) {
        QuizRepository(FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)))
    }
    val authBanners by remember(authSliderRepo) {
        authSliderRepo.observeAuthBanners()
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(splashDone) {
        if (splashDone && !autoSignInAttempted && currentUser == null) {
            autoSignInAttempted = true
            authRepository.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                preferredLanguage = settings.language.code,
                onAuthSuccess = {},
                onUnauthenticated = {}
            )
        }
    }

    fun triggerGoogleSignIn() {
        authViewModel.setExternalProviderLoading(ActiveAuthProvider.GOOGLE)
        authRepository.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            preferredLanguage = settings.language.code,
            onAuthSuccess = { authViewModel.onExternalProviderCancelled() },
            onAuthError = { code, msg ->
                authViewModel.onExternalProviderError(code, msg, settings.language)
            },
            onAuthCancelled = { authViewModel.onExternalProviderCancelled() }
        )
    }

    fun triggerFacebookLogin() {
        authViewModel.setExternalProviderLoading(ActiveAuthProvider.FACEBOOK)
        FacebookAuthHelper.launchLogin(
            context = context,
            onTokenReceived = { token ->
                authViewModel.onFacebookAccessTokenReceived(token, settings.language)
            },
            onCancelled = { authViewModel.onExternalProviderCancelled() },
            onNotConfigured = {
                authViewModel.onExternalProviderError(
                    AuthErrorCode.FACEBOOK_NOT_CONFIGURED,
                    null,
                    settings.language
                )
            },
            onError = { msg ->
                authViewModel.onExternalProviderError(AuthErrorCode.UNKNOWN, msg, settings.language)
            }
        )
    }

    fun triggerGithubLogin() {
        val activity = context as? Activity
        if (activity == null) {
            authViewModel.onExternalProviderError(AuthErrorCode.PROVIDER_NOT_CONFIGURED, null, settings.language)
            return
        }
        scope.launch {
            authViewModel.signInWithGitHub(activity, settings.language)
        }
    }

    fun performSignOut() {
        authViewModel.clearSensitiveFields()
        authDestination = UnauthenticatedDestination.LOGIN
        authRepository.signOut(credentialManager, scope)
    }

    if (!splashDone) {
        SplashGateScreen(onFinished = { splashDone = true })
        return
    }

    if (!settings.onboardingComplete && currentUser == null) {
        OnboardingScreen(
            onSelectLanguage = { lang -> scope.launch { preferencesRepository.setLanguage(lang) } },
            onContinue = { scope.launch { preferencesRepository.setOnboardingComplete(true) } }
        )
        return
    }

    val user = currentUser
    if (user == null) {
        AnimatedContent(
            targetState = authDestination,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "authScreenNav"
        ) { destination ->
            when (destination) {
                UnauthenticatedDestination.LOGIN -> LoginScreen(
                    uiState = authUiState,
                    authBanners = authBanners,
                    onSelectLanguage = { lang -> scope.launch { preferencesRepository.setLanguage(lang) } },
                    onEmailChanged = authViewModel::onLoginEmailChanged,
                    onPasswordChanged = authViewModel::onLoginPasswordChanged,
                    onTogglePasswordVisibility = authViewModel::onToggleLoginPasswordVisibility,
                    onRememberMeChanged = authViewModel::onRememberMeChanged,
                    onForgotPasswordClick = {
                        authViewModel.clearBanner()
                        authViewModel.prefillForgotEmailFromLogin()
                        authDestination = UnauthenticatedDestination.FORGOT_PASSWORD
                    },
                    onLoginClick = { authViewModel.submitEmailLogin(settings.language) },
                    onGoogleClick = ::triggerGoogleSignIn,
                    onFacebookClick = ::triggerFacebookLogin,
                    onGithubClick = ::triggerGithubLogin,
                    onNavigateToRegister = {
                        authViewModel.clearBanner()
                        authDestination = UnauthenticatedDestination.REGISTER
                    }
                )
                UnauthenticatedDestination.REGISTER -> RegisterScreen(
                    uiState = authUiState,
                    authBanners = authBanners,
                    onBack = {
                        authViewModel.clearBanner()
                        authDestination = UnauthenticatedDestination.LOGIN
                    },
                    onSelectLanguage = { lang -> scope.launch { preferencesRepository.setLanguage(lang) } },
                    onNameChanged = authViewModel::onRegNameChanged,
                    onEmailChanged = authViewModel::onRegEmailChanged,
                    onPhoneChanged = authViewModel::onRegPhoneChanged,
                    onPasswordChanged = authViewModel::onRegPasswordChanged,
                    onConfirmPasswordChanged = authViewModel::onRegConfirmPasswordChanged,
                    onTogglePasswordVisibility = authViewModel::onToggleRegPasswordVisibility,
                    onToggleConfirmPasswordVisibility = authViewModel::onToggleRegConfirmPasswordVisibility,
                    onTermsChanged = authViewModel::onRegTermsChanged,
                    onRegisterClick = { authViewModel.submitEmailRegistration(settings.language) },
                    onGoogleClick = ::triggerGoogleSignIn,
                    onFacebookClick = ::triggerFacebookLogin,
                    onGithubClick = ::triggerGithubLogin,
                    onNavigateToLogin = {
                        authViewModel.clearBanner()
                        authDestination = UnauthenticatedDestination.LOGIN
                    }
                )
                UnauthenticatedDestination.FORGOT_PASSWORD -> ForgotPasswordScreen(
                    uiState = authUiState,
                    onBack = {
                        authViewModel.clearBanner()
                        authDestination = UnauthenticatedDestination.LOGIN
                    },
                    onSelectLanguage = { lang -> scope.launch { preferencesRepository.setLanguage(lang) } },
                    onEmailChanged = authViewModel::onForgotEmailChanged,
                    onSubmitReset = { authViewModel.submitForgotPassword(settings.language) }
                )
            }
        }
        return
    }

    // Email verification gate for Email/Password accounts until verified
    val isPasswordProvider = user.providerData.any { it.providerId == "password" }
    if (isPasswordProvider && !user.isEmailVerified) {
        VerifyEmailScreen(
            email = user.email.orEmpty(),
            uiState = authUiState,
            onSelectLanguage = { lang -> scope.launch { preferencesRepository.setLanguage(lang) } },
            onCheckVerified = { authViewModel.checkVerificationStatus(settings.language) },
            onResendVerification = { authViewModel.resendVerification(settings.language) },
            onSignOut = ::performSignOut
        )
        return
    }

    val uid = user.uid
    androidx.compose.runtime.key(uid) {
        AuthenticatedAppShell(
            currentUserId = uid,
            settings = settings,
            preferencesRepository = preferencesRepository,
            initialDeepLinkSheetCode = initialDeepLinkSheetCode,
            onSignOut = ::performSignOut
        )
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    settings: LocalSettings,
    preferencesRepository: PreferencesRepository,
    initialDeepLinkSheetCode: String?,
    isStudentPreviewMode: Boolean = false,
    studentPreviewLabel: String? = null,
    onExitStudentPreview: (() -> Unit)? = null,
    onSignOut: () -> Unit
) {
    val s = strings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val appViewModel: AppViewModel = viewModel(
        key = "${currentUserId}_${if (isStudentPreviewMode) "preview" else "direct"}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                AppViewModel(
                    repository = QuizRepository(db),
                    functionsRepository = FunctionsRepository(context = app),
                    currentUserId = currentUserId,
                    initialLanguageCode = settings.language.code,
                    isStudentPreviewMode = isStudentPreviewMode
                )
            }
        }
    )

    val profileState by appViewModel.userProfile.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data

    // Automatically request Android 13+ notification permission once when signed in, then register FCM token
    val pushPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch { preferencesRepository.setPushPermissionPrompted(true) }
        if (granted) {
            appViewModel.setFcmOptIn(true)
            scope.launch {
                OnlineQuizMessagingService.syncFcmTokenIfEligible(
                    context = context,
                    userId = currentUserId,
                    language = settings.language.code,
                    forceRetry = true
                )
            }
        }
    }

    LaunchedEffect(currentUserId, settings.pushPermissionPrompted) {
        if (!isStudentPreviewMode) {
            OnlineQuizMessagingService.ensurePushChannel(context)
            val alreadyGranted = OnlineQuizMessagingService.isPushPermissionGranted(context)
            if (alreadyGranted) {
                if (profile?.fcmOptIn == false) appViewModel.setFcmOptIn(true)
                OnlineQuizMessagingService.syncFcmTokenIfEligible(
                    context = context,
                    userId = currentUserId,
                    language = settings.language.code,
                    forceRetry = false
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !settings.pushPermissionPrompted) {
                pushPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    if (profile?.isSuspended == true) {
        AccountBlockedScreen(onSignOut = onSignOut)
        return
    }

    val publicConfig by appViewModel.publicConfig.collectAsStateWithLifecycle()
    val banners by appViewModel.banners.collectAsStateWithLifecycle()
    val subjectsState by appViewModel.subjects.collectAsStateWithLifecycle()
    val categories by appViewModel.categories.collectAsStateWithLifecycle()
    val sheetsState by appViewModel.quizSheets.collectAsStateWithLifecycle()
    val packUnlocks by appViewModel.packUnlocks.collectAsStateWithLifecycle()
    val userSessions by appViewModel.userSessions.collectAsStateWithLifecycle()
    val resultsState by appViewModel.userResults.collectAsStateWithLifecycle()
    val activityState by appViewModel.activityItems.collectAsStateWithLifecycle()
    val notificationsState by appViewModel.userNotifications.collectAsStateWithLifecycle()
    val announcements by appViewModel.globalAnnouncements.collectAsStateWithLifecycle()
    val ticketsState by appViewModel.supportTickets.collectAsStateWithLifecycle()
    val rewardLedgerState by appViewModel.rewardLedger.collectAsStateWithLifecycle()
    val learningPointsAccount by appViewModel.learningPointsAccount.collectAsStateWithLifecycle()
    val learningPointsLedger by appViewModel.learningPointsLedger.collectAsStateWithLifecycle()
    val educationalBenefits by appViewModel.educationalBenefits.collectAsStateWithLifecycle()
    val activeCoupons by appViewModel.activeCoupons.collectAsStateWithLifecycle()
    val isAdmin by appViewModel.isAdmin.collectAsStateWithLifecycle()
    val walletConfig by appViewModel.walletConfig.collectAsStateWithLifecycle()
    val walletAccount by appViewModel.walletAccount.collectAsStateWithLifecycle()
    val walletTransactions by appViewModel.walletTransactions.collectAsStateWithLifecycle()
    val depositRequests by appViewModel.depositRequests.collectAsStateWithLifecycle()
    val withdrawalRequests by appViewModel.withdrawalRequests.collectAsStateWithLifecycle()
    val allBannersAdmin by appViewModel.allBannersAdmin.collectAsStateWithLifecycle()
    val allDepositsAdmin by appViewModel.allDepositsAdmin.collectAsStateWithLifecycle()
    val allWithdrawalsAdmin by appViewModel.allWithdrawalsAdmin.collectAsStateWithLifecycle()
    val autoPaymentRecordsAdmin by appViewModel.autoPaymentRecordsAdmin.collectAsStateWithLifecycle()
    val systemBackupsAdmin by appViewModel.systemBackupsAdmin.collectAsStateWithLifecycle()
    val integrationStatusesAdmin by appViewModel.integrationStatusesAdmin.collectAsStateWithLifecycle()
    val adminGeneratedQuizResult by appViewModel.adminGeneratedQuizResult.collectAsStateWithLifecycle()
    val adminSolvedQuestion by appViewModel.adminSolvedQuestion.collectAsStateWithLifecycle()
    val adminUsers by appViewModel.adminUsers.collectAsStateWithLifecycle()
    val allSubjectsAdmin by appViewModel.allSubjectsAdmin.collectAsStateWithLifecycle()
    val allQuizSheetsAdmin by appViewModel.allQuizSheetsAdmin.collectAsStateWithLifecycle()
    val allSupportTicketsAdmin by appViewModel.allSupportTicketsAdmin.collectAsStateWithLifecycle()
    val pushConfig by appViewModel.pushConfig.collectAsStateWithLifecycle()
    val allNotificationsAdmin by appViewModel.allNotificationsAdmin.collectAsStateWithLifecycle()
    val fcmInstallationsAdmin by appViewModel.fcmInstallationsAdmin.collectAsStateWithLifecycle()
    val allCouponsAdmin by appViewModel.allCouponsAdmin.collectAsStateWithLifecycle()
    val allBenefitsAdmin by appViewModel.allBenefitsAdmin.collectAsStateWithLifecycle()
    val questionReportsAdmin by appViewModel.questionReportsAdmin.collectAsStateWithLifecycle()
    val exportedDataSummary by appViewModel.exportedDataSummary.collectAsStateWithLifecycle()
    val leaderboardState by appViewModel.leaderboardState.collectAsStateWithLifecycle()
    val uploadProgress by appViewModel.uploadProgress.collectAsStateWithLifecycle()
    val actionMessage by appViewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by appViewModel.isBusy.collectAsStateWithLifecycle()

    // Real-time OS Push trigger whenever new unread notifications arrive for the active user
    LaunchedEffect(notificationsState, settings, pushConfig.pushEnabled, isStudentPreviewMode) {
        if (isStudentPreviewMode || !pushConfig.pushEnabled) return@LaunchedEffect
        val list = (notificationsState as? UiState.Success)?.data.orEmpty()
        if (list.isEmpty()) return@LaunchedEffect
        val nowMs = System.currentTimeMillis()
        val recentWindowMs = 15L * 60L * 1000L
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val inQuietHours = settings.quietHoursEnabled && (hour >= 22 || hour < 7)
        if (inQuietHours) return@LaunchedEffect

        list.filter { !it.read && !it.archived }
            .filter { item ->
                val itemMs = item.updatedAt?.toDate()?.time ?: item.createdAt?.toDate()?.time ?: 0L
                itemMs == 0L || (nowMs - itemMs) <= recentWindowMs
            }
            .filter { item ->
                when (item.category) {
                    "exams" -> settings.notifyExams
                    "results" -> settings.notifyResults
                    "support" -> settings.notifySupport
                    else -> settings.notifyAnnouncements
                }
            }
            .forEach { item ->
                val (title, _) = bilingualText(item.titleEn, item.titleBn, settings.language)
                val (body, _) = bilingualText(item.bodyEn, item.bodyBn, settings.language)
                OnlineQuizMessagingService.showSystemPushNotification(
                    context = context,
                    notificationId = item.id,
                    title = title,
                    body = body,
                    category = item.category,
                    deepLink = item.deepLink ?: "notifications",
                    bypassDedup = false
                )
            }
    }

    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val impersonatedStudentUser by appViewModel.impersonatedStudentUser.collectAsStateWithLifecycle()

    LaunchedEffect(isAdmin, impersonatedStudentUser?.uid) {
        dismissFocusAndTextToolbar(focusManager, textToolbar)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        appViewModel.clearActionMessage()
    }

    if (isAdmin && !isStudentPreviewMode) {
        val targetStudent = impersonatedStudentUser
        if (targetStudent != null) {
            BackHandler { appViewModel.exitStudentUserPreview() }
            androidx.compose.runtime.key("student_preview_${targetStudent.uid}") {
                AuthenticatedAppShell(
                    currentUserId = targetStudent.uid,
                    settings = settings,
                    preferencesRepository = preferencesRepository,
                    initialDeepLinkSheetCode = null,
                    isStudentPreviewMode = true,
                    studentPreviewLabel = targetStudent.displayName.ifBlank {
                        targetStudent.email.ifBlank { targetStudent.uid }
                    },
                    onExitStudentPreview = { appViewModel.exitStudentUserPreview() },
                    onSignOut = onSignOut
                )
            }
            return
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { adminPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(adminPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 900.dp).fillMaxSize()) {
                    AdminPanelScreen(
                        publicConfig = publicConfig,
                        walletConfig = walletConfig,
                        deposits = allDepositsAdmin,
                        withdrawals = allWithdrawalsAdmin,
                        autoPayments = autoPaymentRecordsAdmin,
                        banners = allBannersAdmin,
                        backups = systemBackupsAdmin,
                        integrations = integrationStatusesAdmin,
                        generatedQuizResult = adminGeneratedQuizResult,
                        solvedSingleQuestion = adminSolvedQuestion,
                        isBusy = isBusy,
                        onReviewDeposit = appViewModel::reviewDepositAdmin,
                        onReviewWithdrawal = appViewModel::reviewWithdrawalAdmin,
                        onSaveWalletConfig = appViewModel::saveWalletConfigAdmin,
                        onAddAutoPayRecord = appViewModel::addAutoPaymentRecordAdmin,
                        onCreateBanner = appViewModel::uploadBannerAndCreate,
                        onDeleteBanner = appViewModel::deleteBannerAdmin,
                        onGrantAdminByEmail = appViewModel::grantAdminByEmail,
                        onConfigureBackup = appViewModel::configureFirebaseBackup,
                        onRunBackupSync = appViewModel::runFirebaseBackupSyncNow,
                        onTestOrSaveIntegration = appViewModel::testOrSaveIntegrationKey,
                        onRemoveIntegration = appViewModel::removeIntegrationKey,
                        onGenerateAndSolveQuiz = appViewModel::generateAndSolveQuizAdmin,
                        onSolveCustomQuestion = appViewModel::solveCustomQuestionAdmin,
                        onClearAiResults = appViewModel::clearAdminAiResults,
                        users = adminUsers,
                        subjects = allSubjectsAdmin,
                        quizSheets = allQuizSheetsAdmin,
                        supportTickets = allSupportTicketsAdmin,
                        onRefreshUsers = appViewModel::loadAdminUsersAdmin,
                        onGrantOrRevokeAdmin = appViewModel::grantAdminByEmailOrUid,
                        onSetUserBanned = appViewModel::setUserBannedAdmin,
                        onDeleteUser = appViewModel::deleteUserAdmin,
                        onCreateSubject = appViewModel::createSubjectAdmin,
                        onToggleSubjectArchived = appViewModel::toggleSubjectArchivedAdmin,
                        onCreateManualQuiz = appViewModel::createManualQuizAdmin,
                        onToggleQuizStatus = appViewModel::toggleQuizSheetStatusAdmin,
                        onReplySupportTicket = appViewModel::replySupportTicketAdmin,
                        onPublishAnnouncement = appViewModel::publishAnnouncementAdmin,
                        onSavePublicSettings = appViewModel::updateAppPublicConfigAdmin,
                        onLoginAsUser = appViewModel::loginAsStudentUser,
                        onSignOut = onSignOut,
                        notifications = allNotificationsAdmin,
                        fcmInstallations = fcmInstallationsAdmin,
                        pushConfig = pushConfig,
                        coupons = allCouponsAdmin,
                        benefits = allBenefitsAdmin,
                        questionReports = questionReportsAdmin,
                        onPublishOrScheduleNotice = { title, body, category, deepLink, schedMs, aud, targetUid ->
                            appViewModel.publishOrScheduleNoticeAdmin(
                                titleEn = title,
                                bodyEn = body,
                                category = category,
                                deepLink = deepLink,
                                scheduledAtMs = schedMs,
                                targetAudience = aud,
                                targetUserId = targetUid,
                                context = context
                            )
                        },
                        onEditNotice = { id, title, body, category, deepLink, schedMs, forceNow ->
                            appViewModel.editNoticeAdmin(
                                notificationId = id,
                                titleEn = title,
                                bodyEn = body,
                                category = category,
                                deepLink = deepLink,
                                scheduledAtMs = schedMs,
                                forceSendNow = forceNow
                            )
                        },
                        onPushScheduledNow = { notice ->
                            appViewModel.pushScheduledNowAdmin(notice, context)
                        },
                        onDeleteNotice = appViewModel::deleteNoticeAdmin,
                        onDispatchDueNotices = { appViewModel.dispatchDueScheduledNoticesNow(context) },
                        onSavePushConfig = appViewModel::savePushConfigAdmin,
                        onSendTestPush = { appViewModel.sendTestPushNotification(context) },
                        onToggleBannerActive = appViewModel::toggleBannerActiveAdmin,
                        onUpdateBanner = appViewModel::updateBannerAdmin,
                        onCreateCoupon = appViewModel::createCouponAdmin,
                        onToggleCouponActive = appViewModel::toggleCouponActiveAdmin,
                        onDeleteCoupon = appViewModel::deleteCouponAdmin,
                        onCreateBenefit = appViewModel::createBenefitAdmin,
                        onToggleBenefitActive = appViewModel::toggleBenefitActiveAdmin,
                        onDeleteBenefit = appViewModel::deleteBenefitAdmin,
                        onUpdateReportStatus = appViewModel::updateQuestionReportStatusAdmin
                    )
                }
            }
        }
        return
    }

    val maintenanceConfig = publicConfig
    if (maintenanceConfig?.maintenanceMode == true && !isAdmin) {
        Surface(modifier = Modifier.fillMaxSize().testTag("maintenance_mode_screen")) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Text(s.maintenanceModeLabel, style = MaterialTheme.typography.headlineSmall)
                val msg = if (settings.language.code == "bn") {
                    maintenanceConfig.maintenanceMessageBn.ifBlank { maintenanceConfig.maintenanceMessageEn }
                } else {
                    maintenanceConfig.maintenanceMessageEn.ifBlank { maintenanceConfig.maintenanceMessageBn }
                }
                if (msg.isNotBlank()) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = onSignOut) {
                    Text(s.signOutBtn)
                }
            }
        }
        return
    }

    val navController = rememberNavController()
    var exploreSubjectFilter by remember { mutableStateOf<String?>(null) }

    fun openSheetByCode(code: String): Boolean {
        val sheets = (sheetsState as? UiState.Success)?.data.orEmpty()
        val matched = sheets.firstOrNull { it.sheetCode.equals(code.trim(), ignoreCase = true) }
        return if (matched != null) {
            navController.navigate("quiz_detail/${matched.id}")
            true
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Quiz sheet code not found: $code")
            }
            false
        }
    }

    // Deep link handling by sheetCode or notifications
    LaunchedEffect(initialDeepLinkSheetCode, sheetsState) {
        val code = initialDeepLinkSheetCode ?: return@LaunchedEffect
        if (code == "__notifications__") {
            navController.navigate(Routes.NOTIFICATIONS)
            return@LaunchedEffect
        }
        val sheets = (sheetsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val matched = sheets.firstOrNull { it.sheetCode.equals(code, ignoreCase = true) }
        if (matched != null) {
            navController.navigate("quiz_detail/${matched.id}")
        }
    }

    val tabs = listOf(
        BottomTab(Routes.HOME, Icons.Rounded.Home, s.navHome, "tab_home"),
        BottomTab(Routes.EXPLORE, Icons.Rounded.Explore, s.navExplore, "tab_explore"),
        BottomTab(Routes.WALLET, Icons.Rounded.AccountBalanceWallet, s.navWallet, "tab_wallet"),
        BottomTab(Routes.RESULTS, Icons.Rounded.EmojiEvents, s.navResults, "tab_results"),
        BottomTab(Routes.PROFILE, Icons.Rounded.Person, s.navProfile, "tab_profile")
    )

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showPrimaryBar = currentRoute in tabs.map { it.route }

    LaunchedEffect(currentRoute) {
        dismissFocusAndTextToolbar(focusManager, textToolbar)
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun syncPrefsToCloud(updated: LocalSettings) {
        appViewModel.syncPreferences(
            UserPreferencesDoc(
                userId = currentUserId,
                themeId = updated.themeId.id,
                themeMode = updated.themeMode.id,
                language = updated.language.code,
                soundEnabled = updated.soundEnabled,
                hapticsEnabled = updated.hapticsEnabled,
                reduceMotion = updated.reduceMotion,
                textScale = updated.textScale.toDouble(),
                notifyExams = updated.notifyExams,
                notifyResults = updated.notifyResults,
                notifyAnnouncements = updated.notifyAnnouncements,
                notifySupport = updated.notifySupport,
                accentPreset = updated.accentPreset.id,
                quietHoursEnabled = updated.quietHoursEnabled
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showPrimaryBar && !useRail) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = navBackStack?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (isStudentPreviewMode && studentPreviewLabel != null && onExitStudentPreview != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_preview_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${s.studentPortalSessionBanner}: $studentPreviewLabel",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = onExitStudentPreview,
                                modifier = Modifier.testTag("exit_student_preview_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                androidx.compose.foundation.layout.Spacer(Modifier.width(4.dp))
                                Text(s.backToAdminPortalBtn, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                if (showPrimaryBar && useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = navBackStack?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.widthIn(max = 900.dp).fillMaxSize()
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                userProfileState = profileState,
                                publicConfig = publicConfig,
                                banners = banners,
                                subjectsState = subjectsState,
                                sheetsState = sheetsState,
                                resultsState = resultsState,
                                notificationsState = notificationsState,
                                announcements = announcements,
                                activeSessions = userSessions,
                                packUnlocks = packUnlocks,
                                walletBalance = walletAccount.totalBalance,
                                isAdmin = isAdmin,
                                onOpenExplore = { subjId ->
                                    exploreSubjectFilter = subjId
                                    navigateTopTab(Routes.EXPLORE)
                                },
                                onOpenQuizDetail = { sheet -> navController.navigate("quiz_detail/${sheet.id}") },
                                onResumeSession = { session -> navController.navigate("quiz_session/${session.id}") },
                                onOpenResults = { navigateTopTab(Routes.RESULTS) },
                                onOpenActivity = { navController.navigate(Routes.ACTIVITY) },
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                onOpenProfile = { navigateTopTab(Routes.PROFILE) },
                                onOpenSupport = { navController.navigate(Routes.SUPPORT) },
                                onOpenWallet = { navigateTopTab(Routes.WALLET) },
                                onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                                onOpenQrScanner = { navController.navigate(Routes.QR_SCANNER) }
                            )
                        }

                        composable(Routes.EXPLORE) {
                            ExploreScreen(
                                subjectsState = subjectsState,
                                sheetsState = sheetsState,
                                categories = categories,
                                packUnlocks = packUnlocks,
                                initialSubjectId = exploreSubjectFilter,
                                recentSearches = settings.recentSearches,
                                onSaveSearch = { term -> scope.launch { preferencesRepository.addRecentSearch(term) } },
                                onClearSearches = { scope.launch { preferencesRepository.clearRecentSearches() } },
                                onOpenQrScanner = { navController.navigate(Routes.QR_SCANNER) },
                                onSelectQuiz = { sheet -> navController.navigate("quiz_detail/${sheet.id}") },
                                onLookupByCode = { code -> openSheetByCode(code) }
                            )
                        }

                        composable(Routes.QR_SCANNER) {
                            QrScannerScreen(
                                onBack = { navController.popBackStack() },
                                onCodeScanned = { code ->
                                    navController.popBackStack()
                                    openSheetByCode(code)
                                }
                            )
                        }

                        composable(Routes.QUIZ_DETAIL) { entry ->
                            val sheetId = entry.arguments?.getString("sheetId").orEmpty()
                            val sheet = (sheetsState as? UiState.Success)?.data?.firstOrNull { it.id == sheetId }
                            val attempts = (resultsState as? UiState.Success)?.data.orEmpty()
                            if (sheet != null) {
                                QuizDetailScreen(
                                    sheet = sheet,
                                    previousAttempts = attempts,
                                    packUnlocks = packUnlocks,
                                    publicConfig = publicConfig,
                                    learningPointsAccount = learningPointsAccount,
                                    walletBalance = walletAccount.totalBalance,
                                    walletEnabled = walletConfig.walletEnabled && (publicConfig?.walletEnabled != false),
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onStartQuiz = {
                                        appViewModel.startQuizSession(sheet.id, sheet.sheetCode) { created ->
                                            navController.navigate("quiz_session/${created.sessionId}")
                                        }
                                    },
                                    onRedeemCoupon = { code -> appViewModel.redeemCoupon(code) },
                                    onUnlockWithPoints = { targetId ->
                                        appViewModel.redeemLearningBenefit(sheetId = targetId)
                                    },
                                    onUnlockWithWallet = { targetId ->
                                        appViewModel.unlockWithWallet(targetId)
                                    }
                                )
                            }
                        }

                        composable(Routes.QUIZ_SESSION) { entry ->
                            val sessionId = entry.arguments?.getString("sessionId").orEmpty()
                            val sessionVm: QuizSessionViewModel = viewModel(
                                key = "$currentUserId:$sessionId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                        QuizSessionViewModel(
                                            repository = QuizRepository(db),
                                            functionsRepository = FunctionsRepository(context = app),
                                            sessionId = sessionId,
                                            currentUserId = currentUserId
                                        )
                                    }
                                }
                            )
                            QuizSessionScreen(
                                viewModel = sessionVm,
                                onCompleted = { resultId ->
                                    navController.navigate("result_detail/$resultId") {
                                        popUpTo(Routes.HOME)
                                    }
                                },
                                onExit = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.RESULTS) {
                            val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
                            ResultsDashboardScreen(
                                resultsState = resultsState,
                                subjects = subjects,
                                showLeaderboard = publicConfig?.leaderboardEnabled != false,
                                onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                                onOpenResultDetail = { res -> navController.navigate("result_detail/${res.id}") }
                            )
                        }

                        composable(Routes.LEADERBOARD) {
                            val sheets = (sheetsState as? UiState.Success)?.data.orEmpty()
                            LeaderboardScreen(
                                leaderboardState = leaderboardState,
                                sheets = sheets,
                                onBack = { navController.popBackStack() },
                                onLoadLeaderboard = { sheetId -> appViewModel.loadLeaderboard(sheetId) }
                            )
                        }

                        composable(Routes.RESULT_DETAIL) { entry ->
                            val resultId = entry.arguments?.getString("resultId").orEmpty()
                            val result = (resultsState as? UiState.Success)?.data?.firstOrNull { it.id == resultId }
                            if (result != null) {
                                ResultDetailScreen(
                                    result = result,
                                    onBack = { navController.popBackStack() },
                                    onReviewAnswers = { navController.navigate("answer_review/${result.id}") },
                                    onRetake = { navController.navigate("quiz_detail/${result.sheetId}") },
                                    onBackHome = { navigateTopTab(Routes.HOME) }
                                )
                            }
                        }

                        composable(Routes.ANSWER_REVIEW) { entry ->
                            val resultId = entry.arguments?.getString("resultId").orEmpty()
                            val result = (resultsState as? UiState.Success)?.data?.firstOrNull { it.id == resultId }
                            if (result != null) {
                                val reviewsState by remember(resultId) {
                                    appViewModel.observeReviews(resultId)
                                }.collectAsStateWithLifecycle(initialValue = UiState.Loading)

                                AnswerReviewScreen(
                                    result = result,
                                    reviewsState = reviewsState,
                                    onBack = { navController.popBackStack() },
                                    onReportQuestion = { qid, reason ->
                                        appViewModel.reportQuestion(qid, result.sheetId, result.sessionId, reason)
                                    }
                                )
                            }
                        }

                        composable(Routes.ACTIVITY) {
                            ActivityScreen(
                                activityState = activityState,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.NOTIFICATIONS) {
                            NotificationsScreen(
                                notificationsState = notificationsState,
                                onBack = { navController.popBackStack() },
                                onMarkRead = { appViewModel.markNotificationRead(it) },
                                onMarkAllRead = { appViewModel.markAllNotificationsRead(it) },
                                onArchiveNotification = { appViewModel.archiveNotification(it) },
                                onPushPermissionGranted = {
                                    appViewModel.setFcmOptIn(true)
                                    scope.launch {
                                        OnlineQuizMessagingService.syncFcmTokenIfEligible(
                                            context = context,
                                            userId = currentUserId,
                                            language = settings.language.code,
                                            forceRetry = true
                                        )
                                    }
                                },
                                onSendTestPush = {
                                    appViewModel.sendTestPushNotification(context)
                                }
                            )
                        }

                        composable(Routes.WALLET) {
                            val sheets = (sheetsState as? UiState.Success)?.data.orEmpty()
                            WalletScreen(
                                ledgerState = rewardLedgerState,
                                publicConfig = publicConfig,
                                userDisplayName = profile?.effectiveName.orEmpty(),
                                walletConfig = walletConfig,
                                walletAccount = walletAccount,
                                walletTransactions = walletTransactions,
                                depositRequests = depositRequests,
                                withdrawalRequests = withdrawalRequests,
                                learningPointsAccount = learningPointsAccount,
                                learningPointsLedger = learningPointsLedger,
                                educationalBenefits = educationalBenefits,
                                packUnlocks = packUnlocks,
                                activeCoupons = activeCoupons,
                                sheets = sheets,
                                isBusy = isBusy,
                                onBack = { navigateTopTab(Routes.HOME) },
                                onRefreshWallet = { appViewModel.refreshWalletDashboard() },
                                onPlayQuizClick = { navigateTopTab(Routes.EXPLORE) },
                                onRedeemCoupon = { appViewModel.redeemCoupon(it) },
                                onRedeemBenefit = { benefitId -> appViewModel.redeemLearningBenefit(benefitId = benefitId) },
                                onSubmitDeposit = appViewModel::submitDeposit,
                                onSavePayoutPin = appViewModel::saveWithdrawPinAndAccount,
                                onSubmitWithdraw = appViewModel::submitWithdraw
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                userProfileState = profileState,
                                resultsState = resultsState,
                                publicConfig = publicConfig,
                                isAdmin = isAdmin,
                                exportedDataSummary = exportedDataSummary,
                                onDismissExportSummary = appViewModel::clearExportedDataSummary,
                                onUpdateProfile = { name, phone ->
                                    appViewModel.updateProfile(name, phone, settings.language.code)
                                },
                                onUploadAvatar = { ctx, uri -> appViewModel.uploadAvatar(ctx, uri) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenSupport = { navController.navigate(Routes.SUPPORT) },
                                onOpenActivity = { navController.navigate(Routes.ACTIVITY) },
                                onOpenWallet = { navigateTopTab(Routes.WALLET) },
                                onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                                onExportData = { appViewModel.requestDataExport() },
                                onRequestDeleteAccount = { appViewModel.requestAccountDeletion() },
                                onSignOut = onSignOut
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                publicConfig = publicConfig,
                                onBack = { navController.popBackStack() },
                                onSetLanguage = { lang ->
                                    scope.launch { preferencesRepository.setLanguage(lang) }
                                    syncPrefsToCloud(settings.copy(language = lang))
                                },
                                onSetThemeId = { themeId ->
                                    scope.launch { preferencesRepository.setThemeId(themeId) }
                                    syncPrefsToCloud(settings.copy(themeId = themeId))
                                },
                                onSetThemeMode = { mode ->
                                    scope.launch { preferencesRepository.setThemeMode(mode) }
                                    syncPrefsToCloud(settings.copy(themeMode = mode))
                                },
                                onSetAccentPreset = { preset ->
                                    scope.launch { preferencesRepository.setAccentPreset(preset) }
                                    syncPrefsToCloud(settings.copy(accentPreset = preset))
                                },
                                onSetReduceMotion = { rm ->
                                    scope.launch { preferencesRepository.setReduceMotion(rm) }
                                    syncPrefsToCloud(settings.copy(reduceMotion = rm))
                                },
                                onSetSound = { snd ->
                                    scope.launch { preferencesRepository.setSoundEnabled(snd) }
                                    syncPrefsToCloud(settings.copy(soundEnabled = snd))
                                },
                                onSetHaptics = { hap ->
                                    scope.launch { preferencesRepository.setHapticsEnabled(hap) }
                                    syncPrefsToCloud(settings.copy(hapticsEnabled = hap))
                                },
                                onSetTextScale = { scale ->
                                    scope.launch { preferencesRepository.setTextScale(scale) }
                                    syncPrefsToCloud(settings.copy(textScale = scale))
                                },
                                onSetNotifyExams = { en ->
                                    scope.launch { preferencesRepository.setNotifyExams(en) }
                                    syncPrefsToCloud(settings.copy(notifyExams = en))
                                },
                                onSetNotifyResults = { en ->
                                    scope.launch { preferencesRepository.setNotifyResults(en) }
                                    syncPrefsToCloud(settings.copy(notifyResults = en))
                                },
                                onSetNotifyAnnouncements = { en ->
                                    scope.launch { preferencesRepository.setNotifyAnnouncements(en) }
                                    syncPrefsToCloud(settings.copy(notifyAnnouncements = en))
                                },
                                onSetNotifySupport = { en ->
                                    scope.launch { preferencesRepository.setNotifySupport(en) }
                                    syncPrefsToCloud(settings.copy(notifySupport = en))
                                },
                                onSetQuietHours = { en ->
                                    scope.launch { preferencesRepository.setQuietHoursEnabled(en) }
                                    syncPrefsToCloud(settings.copy(quietHoursEnabled = en))
                                },
                                onPushPermissionGranted = {
                                    appViewModel.setFcmOptIn(true)
                                    scope.launch {
                                        OnlineQuizMessagingService.syncFcmTokenIfEligible(
                                            context = context,
                                            userId = currentUserId,
                                            language = settings.language.code,
                                            forceRetry = true
                                        )
                                    }
                                },
                                onSendTestPush = {
                                    appViewModel.sendTestPushNotification(context)
                                }
                            )
                        }

                        composable(Routes.SUPPORT) {
                            SupportTicketsScreen(
                                ticketsState = ticketsState,
                                publicConfig = publicConfig,
                                onBack = { navController.popBackStack() },
                                onCreateTicket = { subj, cat, prio, msg ->
                                    appViewModel.createSupportTicket(subj, cat, prio, msg) { ticketId ->
                                        navController.navigate("support_chat/$ticketId")
                                    }
                                },
                                onOpenTicket = { ticket -> navController.navigate("support_chat/${ticket.id}") }
                            )
                        }

                        composable(Routes.SUPPORT_CHAT) { entry ->
                            val ticketId = entry.arguments?.getString("ticketId").orEmpty()
                            val ticket = (ticketsState as? UiState.Success)?.data?.firstOrNull { it.id == ticketId }
                            if (ticket != null) {
                                val messagesState by remember(ticketId) {
                                    appViewModel.observeTicketMessages(ticketId)
                                }.collectAsStateWithLifecycle(initialValue = UiState.Loading)

                                SupportChatScreen(
                                    ticket = ticket,
                                    messagesState = messagesState,
                                    currentUserId = currentUserId,
                                    isBusy = isBusy,
                                    uploadProgress = uploadProgress,
                                    onBack = { navController.popBackStack() },
                                    onSendMessage = { text, uri ->
                                        appViewModel.sendSupportMessage(context, ticketId, text, uri)
                                    },
                                    onUpdateStatus = { nextStatus ->
                                        appViewModel.updateSupportTicketStatus(ticketId, nextStatus)
                                    }
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
