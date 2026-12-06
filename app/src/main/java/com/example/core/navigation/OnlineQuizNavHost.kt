package com.example.core.navigation

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.core.common.NetworkMonitor
import com.example.core.common.NoInternetBlockingScreen
import com.example.core.common.UiState
import com.example.core.common.dismissFocusAndTextToolbar
import com.example.core.common.rememberIsOnline
import com.example.core.localization.AppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.strings
import com.example.core.notifications.OnlineQuizMessagingService
import com.example.core.theme.AppThemeId
import com.example.core.theme.AppThemeMode
import com.example.data.local.LocalSettings
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppPublicConfig
import com.example.data.model.BrandingConfig
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.LoginSliderSettings
import com.example.data.model.PushNotificationConfig
import com.example.data.model.SavedQuestionItem
import com.example.data.model.UserPreferencesDoc
import com.example.data.model.UserProfile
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
import com.example.feature.v8.AchievementsScreen
import com.example.feature.v8.ContactUsScreen
import com.example.feature.v8.MyQuizzesAndAttemptsScreen
import com.example.feature.v8.SavedQuestionsScreen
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
    const val MY_QUIZZES = "my_quizzes"
    const val SAVED_QUESTIONS = "saved_questions"
    const val ACHIEVEMENTS = "achievements"
    const val CONTACT_US = "contact_us"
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
        QuizRepository(com.example.data.remote.FirestoreProvider.get(context))
    }
    val networkMonitor = remember(context) { NetworkMonitor(context) }
    val isOnline by rememberIsOnline(networkMonitor).collectAsStateWithLifecycle()
    val authBanners by remember(authSliderRepo) {
        authSliderRepo.observeAuthBanners()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val loginSliderSettings by remember(authSliderRepo) {
        authSliderRepo.observeLoginSliderSettings()
    }.collectAsStateWithLifecycle(initialValue = LoginSliderSettings())
    val preAuthFeatureFlags by remember(authSliderRepo) {
        authSliderRepo.observeFeatureFlagsConfig()
    }.collectAsStateWithLifecycle(initialValue = FeatureFlagsConfig())

    LaunchedEffect(splashDone, isOnline) {
        if (isOnline && splashDone && !autoSignInAttempted && currentUser == null) {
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

    if (!isOnline) {
        NoInternetBlockingScreen(
            onRetry = { networkMonitor.refreshNow() },
            onOpenInternetSettings = {
                runCatching { context.startActivity(NetworkMonitor.buildInternetSettingsIntent()) }
            }
        )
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
                    loginSliderSettings = loginSliderSettings,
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
                    loginSliderSettings = loginSliderSettings,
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
                    onRegisterClick = {
                        authViewModel.submitEmailRegistration(
                            settings.language,
                            requirePhone = preAuthFeatureFlags.requirePhoneOnRegister
                        )
                    },
                    onGoogleClick = ::triggerGoogleSignIn,
                    onFacebookClick = ::triggerFacebookLogin,
                    onGithubClick = ::triggerGithubLogin,
                    onNavigateToLogin = {
                        authViewModel.clearBanner()
                        authDestination = UnauthenticatedDestination.LOGIN
                    },
                    requirePhone = preAuthFeatureFlags.requirePhoneOnRegister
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

@OptIn(ExperimentalLayoutApi::class)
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
                val db = com.example.data.remote.FirestoreProvider.get(app)
                AppViewModel(
                    repository = QuizRepository(db),
                    functionsRepository = FunctionsRepository(context = app),
                    currentUserId = currentUserId,
                    initialLanguageCode = settings.language.code,
                    isStudentPreviewMode = isStudentPreviewMode,
                    geminiLiveManager = com.example.data.remote.GeminiLiveManager(context = app)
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
    val loginSliderSettings by appViewModel.loginSliderSettings.collectAsStateWithLifecycle()
    val pushConfig by appViewModel.pushConfig.collectAsStateWithLifecycle()
    val brandingConfig by appViewModel.brandingConfig.collectAsStateWithLifecycle()
    val featureFlagsConfig by appViewModel.featureFlagsConfig.collectAsStateWithLifecycle()
    val isAdmin by appViewModel.isAdmin.collectAsStateWithLifecycle()
    val actionMessage by appViewModel.actionMessage.collectAsStateWithLifecycle()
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
        } else {
            AdminAuthenticatedShell(
                appViewModel = appViewModel,
                publicConfig = publicConfig,
                loginSliderSettings = loginSliderSettings,
                pushConfig = pushConfig,
                brandingConfig = brandingConfig,
                featureFlagsConfig = featureFlagsConfig,
                snackbarHostState = snackbarHostState,
                onSignOut = onSignOut
            )
        }
    } else {
        StudentAuthenticatedShell(
            appViewModel = appViewModel,
            currentUserId = currentUserId,
            settings = settings,
            preferencesRepository = preferencesRepository,
            initialDeepLinkSheetCode = initialDeepLinkSheetCode,
            isStudentPreviewMode = isStudentPreviewMode,
            studentPreviewLabel = studentPreviewLabel,
            onExitStudentPreview = onExitStudentPreview,
            profileState = profileState,
            profile = profile,
            isAdmin = isAdmin,
            publicConfig = publicConfig,
            pushConfig = pushConfig,
            brandingConfig = brandingConfig,
            featureFlagsConfig = featureFlagsConfig,
            snackbarHostState = snackbarHostState,
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun AdminAuthenticatedShell(
    appViewModel: AppViewModel,
    publicConfig: AppPublicConfig?,
    loginSliderSettings: LoginSliderSettings,
    pushConfig: PushNotificationConfig,
    brandingConfig: BrandingConfig,
    featureFlagsConfig: FeatureFlagsConfig,
    snackbarHostState: SnackbarHostState,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val walletConfig by appViewModel.walletConfig.collectAsStateWithLifecycle()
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
    val allNotificationsAdmin by appViewModel.allNotificationsAdmin.collectAsStateWithLifecycle()
    val fcmInstallationsAdmin by appViewModel.fcmInstallationsAdmin.collectAsStateWithLifecycle()
    val allCouponsAdmin by appViewModel.allCouponsAdmin.collectAsStateWithLifecycle()
    val allBenefitsAdmin by appViewModel.allBenefitsAdmin.collectAsStateWithLifecycle()
    val questionReportsAdmin by appViewModel.questionReportsAdmin.collectAsStateWithLifecycle()
    val draftQuestionsAdmin by appViewModel.draftQuestionsAdmin.collectAsStateWithLifecycle()
    val allSessionsAdmin by appViewModel.allSessionsAdmin.collectAsStateWithLifecycle()
    val unpublishedResultsAdmin by appViewModel.unpublishedResultsAdmin.collectAsStateWithLifecycle()
    val auditLogsAdmin by appViewModel.auditLogsAdmin.collectAsStateWithLifecycle()
    val aiSettingsConfig by appViewModel.aiSettingsConfig.collectAsStateWithLifecycle()
    val allCategoriesAdmin by appViewModel.allCategoriesAdmin.collectAsStateWithLifecycle()
    val allResultsAdmin by appViewModel.allResultsAdmin.collectAsStateWithLifecycle()
    val allAssignmentsAdmin by appViewModel.allAssignmentsAdmin.collectAsStateWithLifecycle()
    val loadedBankQuestions by appViewModel.loadedBankQuestions.collectAsStateWithLifecycle()
    val diagnosticsChecks by appViewModel.diagnosticsChecks.collectAsStateWithLifecycle()
    val geminiDiagnostics by appViewModel.geminiDiagnostics.collectAsStateWithLifecycle()
    val questionGenConfig by appViewModel.questionGenConfig.collectAsStateWithLifecycle()
    val isBusy by appViewModel.isBusy.collectAsStateWithLifecycle()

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
                    onEditNotice = { id, title, body, category, deepLink, schedMs, forceNow, aud, targetUid ->
                        appViewModel.editNoticeAdmin(
                            notificationId = id,
                            titleEn = title,
                            bodyEn = body,
                            category = category,
                            deepLink = deepLink,
                            scheduledAtMs = schedMs,
                            forceSendNow = forceNow,
                            targetAudience = aud,
                            targetUserId = targetUid,
                            resendPush = forceNow,
                            context = context
                        )
                    },
                    onPushScheduledNow = { notice ->
                        appViewModel.pushScheduledNowAdmin(notice, context)
                    },
                    onResendNotice = { notice ->
                        appViewModel.resendNoticeAdmin(notice, context)
                    },
                    onDeleteNotice = appViewModel::deleteNoticeAdmin,
                    onDispatchDueNotices = { appViewModel.dispatchDueScheduledNoticesNow(context) },
                    onSavePushConfig = appViewModel::savePushConfigAdmin,
                    onToggleBannerActive = appViewModel::toggleBannerActiveAdmin,
                    onUpdateBanner = appViewModel::updateBannerAdmin,
                    loginSliderSettings = loginSliderSettings,
                    onSaveLoginSliderSettings = appViewModel::saveLoginSliderSettingsAdmin,
                    onSaveWalletConfigExtended = appViewModel::saveWalletConfigAdmin,
                    onCreateCoupon = appViewModel::createCouponAdmin,
                    onToggleCouponActive = appViewModel::toggleCouponActiveAdmin,
                    onDeleteCoupon = appViewModel::deleteCouponAdmin,
                    onCreateBenefit = appViewModel::createBenefitAdmin,
                    onToggleBenefitActive = appViewModel::toggleBenefitActiveAdmin,
                    onDeleteBenefit = appViewModel::deleteBenefitAdmin,
                    onUpdateReportStatus = appViewModel::updateQuestionReportStatusAdmin,
                    onAddQuestionToSheet = appViewModel::addQuestionToSheetAdmin,
                    onUpdateQuizSheet = appViewModel::updateQuizSheetAdmin,
                    onDeleteQuizSheet = appViewModel::deleteQuizSheetAdmin,
                    draftQuestions = draftQuestionsAdmin,
                    pendingResults = unpublishedResultsAdmin,
                    activeSessions = allSessionsAdmin,
                    auditLogs = auditLogsAdmin,
                    onReviewDraftQuestion = appViewModel::reviewDraftQuestionAdmin,
                    onPublishResult = appViewModel::publishResultAdmin,
                    onFinalizeSession = appViewModel::finalizeExpiredSessionAdmin,
                    categories = allCategoriesAdmin,
                    allResults = allResultsAdmin,
                    allAssignments = allAssignmentsAdmin,
                    bankQuestions = loadedBankQuestions,
                    brandingConfig = brandingConfig,
                    featureFlagsConfig = featureFlagsConfig,
                    aiSettingsConfig = aiSettingsConfig,
                    diagnosticsChecks = diagnosticsChecks,
                    onSaveCategory = appViewModel::saveCategoryAdmin,
                    onLoadBankQuestions = appViewModel::loadQuestionsForBankAdmin,
                    onSaveQuestion = appViewModel::saveQuestionAdmin,
                    onBulkImportCsv = appViewModel::bulkImportCsvQuestionsAdmin,
                    onUpdateSheetExamRules = appViewModel::updateQuizSheetExamRulesAdmin,
                    onSaveBrandingConfig = appViewModel::saveBrandingConfigAdmin,
                    onSaveFeatureFlags = appViewModel::saveFeatureFlagsConfigAdmin,
                    onSaveAiSettings = appViewModel::saveAiSettingsAdmin,
                    onModerateResult = appViewModel::moderateLeaderboardResultAdmin,
                    onRunDiagnostics = appViewModel::runDiagnosticsCheckAdmin,
                    geminiDiagnostics = geminiDiagnostics,
                    questionGenConfig = questionGenConfig,
                    onApplyQuestionConfig = appViewModel::updateQuestionGenConfig,
                    onResetQuestionConfig = appViewModel::resetQuestionGenConfig,
                    onSaveAndValidateGeminiKey = appViewModel::saveAndValidateGeminiKey,
                    onClearGeminiKey = appViewModel::clearGeminiKey,
                    onSaveGeminiModels = appViewModel::saveGeminiModels,
                    onConnectGeminiLive = appViewModel::connectGeminiLive,
                    onDisconnectGeminiLive = appViewModel::disconnectGeminiLive,
                    onRunGeminiWsPingCheck = appViewModel::runGeminiWsPingCheck,
                    onRunGeminiTextTest = appViewModel::runGeminiTextTest,
                    onReconnectGeminiLive = appViewModel::reconnectGeminiLive,
                    onDiagnosticsCopied = appViewModel::notifyDiagnosticsCopied
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentAuthenticatedShell(
    appViewModel: AppViewModel,
    currentUserId: String,
    settings: LocalSettings,
    preferencesRepository: PreferencesRepository,
    initialDeepLinkSheetCode: String?,
    isStudentPreviewMode: Boolean,
    studentPreviewLabel: String?,
    onExitStudentPreview: (() -> Unit)?,
    profileState: UiState<UserProfile?>,
    profile: UserProfile?,
    isAdmin: Boolean,
    publicConfig: AppPublicConfig?,
    pushConfig: PushNotificationConfig,
    brandingConfig: BrandingConfig,
    featureFlagsConfig: FeatureFlagsConfig,
    snackbarHostState: SnackbarHostState,
    onSignOut: () -> Unit
) {
    val s = strings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current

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
    val walletConfig by appViewModel.walletConfig.collectAsStateWithLifecycle()
    val walletAccount by appViewModel.walletAccount.collectAsStateWithLifecycle()
    val walletTransactions by appViewModel.walletTransactions.collectAsStateWithLifecycle()
    val depositRequests by appViewModel.depositRequests.collectAsStateWithLifecycle()
    val withdrawalRequests by appViewModel.withdrawalRequests.collectAsStateWithLifecycle()
    val exportedDataSummary by appViewModel.exportedDataSummary.collectAsStateWithLifecycle()
    val leaderboardState by appViewModel.leaderboardState.collectAsStateWithLifecycle()
    val aiSettingsConfig by appViewModel.aiSettingsConfig.collectAsStateWithLifecycle()
    val savedQuestions by appViewModel.savedQuestions.collectAsStateWithLifecycle()
    val aiReviewExplanations by appViewModel.aiReviewExplanations.collectAsStateWithLifecycle()
    val explainingQuestionId by appViewModel.explainingQuestionId.collectAsStateWithLifecycle()
    val uploadProgress by appViewModel.uploadProgress.collectAsStateWithLifecycle()
    val isBusy by appViewModel.isBusy.collectAsStateWithLifecycle()

    val sessionStartMs = remember(currentUserId) { System.currentTimeMillis() }
    var activeInAppAlert by remember { mutableStateOf<com.example.core.notifications.InAppPushAlert?>(null) }

    LaunchedEffect(Unit) {
        OnlineQuizMessagingService.inAppPushAlerts.collect { alert ->
            activeInAppAlert = alert
        }
    }

    // Real-time RTDB push event stream for instant delivery across app + tray
    LaunchedEffect(currentUserId, settings, pushConfig.pushEnabled, isStudentPreviewMode) {
        if (isStudentPreviewMode || !pushConfig.pushEnabled) return@LaunchedEffect
        com.example.data.remote.RealtimeDatabaseManager.observePushEvents().collect { events ->
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val inQuietHours = settings.quietHoursEnabled && (hour >= 22 || hour < 7)
            if (inQuietHours) return@collect

            events.filter { ev ->
                ev.noticeId.isNotBlank() &&
                    ev.pushedAtMs >= (sessionStartMs - 60_000L) &&
                    (ev.targetAudience != "user" || ev.targetUserId == currentUserId)
            }.filter { ev ->
                when (ev.category) {
                    "exams" -> settings.notifyExams
                    "results" -> settings.notifyResults
                    "support" -> settings.notifySupport
                    else -> settings.notifyAnnouncements
                }
            }.forEach { ev ->
                val title = if (settings.language.code == "bn") ev.titleBn.ifBlank { ev.title } else ev.title.ifBlank { ev.titleBn }
                val body = if (settings.language.code == "bn") ev.bodyBn.ifBlank { ev.body } else ev.body.ifBlank { ev.bodyBn }
                val ver = if (ev.versionMs > 0L) ev.versionMs else ev.pushedAtMs
                OnlineQuizMessagingService.showSystemPushNotification(
                    context = context,
                    notificationId = ev.noticeId,
                    title = title,
                    body = body,
                    category = ev.category,
                    deepLink = ev.deepLink.ifBlank { "notifications" },
                    bypassDedup = false,
                    dedupKey = "${ev.noticeId}_rtdb_${ver}_${ev.pushedAtMs}"
                )
            }
        }
    }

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
                val itemMs = maxOf(item.versionMs, item.updatedAt?.toDate()?.time ?: item.createdAt?.toDate()?.time ?: 0L)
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
                val verMs = maxOf(item.versionMs, item.updatedAt?.toDate()?.time ?: 0L)
                OnlineQuizMessagingService.showSystemPushNotification(
                    context = context,
                    notificationId = item.id,
                    title = title,
                    body = body,
                    category = item.category,
                    deepLink = item.deepLink ?: "notifications",
                    bypassDedup = false,
                    dedupKey = "${item.id}_${verMs}"
                )
            }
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

    var dismissedUpdateVersion by remember { mutableStateOf(0L) }
    val currentAppVersion = BuildConfig.VERSION_CODE.toLong()
    val requiresForcedUpdate = !isAdmin && (
        currentAppVersion < featureFlagsConfig.minVersionCode ||
            (featureFlagsConfig.forceUpdate && currentAppVersion < featureFlagsConfig.latestVersionCode)
        )
    val hasOptionalUpdate = !requiresForcedUpdate &&
        currentAppVersion < featureFlagsConfig.latestVersionCode &&
        dismissedUpdateVersion < featureFlagsConfig.latestVersionCode

    if (requiresForcedUpdate || hasOptionalUpdate) {
        val updateMsg = if (settings.language == AppLanguage.BANGLA) {
            featureFlagsConfig.updateMessageBn.ifBlank { featureFlagsConfig.updateMessageEn }
        } else {
            featureFlagsConfig.updateMessageEn.ifBlank { featureFlagsConfig.updateMessageBn }
        }
        AlertDialog(
            onDismissRequest = {
                if (!requiresForcedUpdate) {
                    dismissedUpdateVersion = featureFlagsConfig.latestVersionCode
                }
            },
            title = {
                Text(if (requiresForcedUpdate) s.forceUpdateTitle else s.updateAvailableTitle)
            },
            text = {
                Text(
                    updateMsg.ifBlank {
                        "Version ${featureFlagsConfig.latestVersionCode} is available (${brandingConfig.appDisplayName})."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val url = featureFlagsConfig.updateUrl.trim()
                        if (url.isNotBlank()) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        } else if (!requiresForcedUpdate) {
                            dismissedUpdateVersion = featureFlagsConfig.latestVersionCode
                        }
                    },
                    modifier = Modifier.testTag("version_update_now_btn")
                ) {
                    Text(s.updateNowBtn)
                }
            },
            dismissButton = {
                if (!requiresForcedUpdate) {
                    TextButton(
                        onClick = { dismissedUpdateVersion = featureFlagsConfig.latestVersionCode },
                        modifier = Modifier.testTag("version_update_later_btn")
                    ) {
                        Text(s.laterBtn)
                    }
                }
            }
        )
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showDrawerSignOutDialog by remember { mutableStateOf(false) }

    if (showDrawerSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showDrawerSignOutDialog = false },
            title = { Text(s.signOutBtn) },
            text = { Text("${profile?.effectiveName.orEmpty()} (${profile?.email.orEmpty()})") },
            confirmButton = {
                Button(
                    onClick = {
                        showDrawerSignOutDialog = false
                        scope.launch { drawerState.close() }
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_drawer_sign_out_btn")
                ) { Text(s.signOutBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showDrawerSignOutDialog = false }) { Text(s.cancel) }
            }
        )
    }

    val currentResultsList = (resultsState as? UiState.Success)?.data.orEmpty()
    val streakDays = remember(currentResultsList) { AppViewModel.computeStreakDays(currentResultsList) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showPrimaryBar,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .testTag("user_navigation_drawer")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    // Brand & User Profile Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (brandingConfig.logoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = brandingConfig.logoUrl,
                                    contentDescription = brandingConfig.brandName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.effectiveName?.ifBlank { brandingConfig.appDisplayName }
                                        ?: brandingConfig.appDisplayName.ifBlank { s.appName },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = profile?.email.orEmpty().ifBlank { brandingConfig.organizationName },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("user_uid", currentUserId))
                                Toast.makeText(context, s.copyUidMsg, Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.testTag("drawer_copy_uid_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "UID: ${currentUserId.take(14)}…",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Icon(Icons.Rounded.ContentCopy, contentDescription = s.copyUidMsg, modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    fun navigateFromDrawer(route: String, topTab: Boolean = false) {
                        scope.launch { drawerState.close() }
                        if (topTab) navigateTopTab(route) else navController.navigate(route)
                    }

                    NavigationDrawerItem(
                        label = { Text(s.navHome) },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                        selected = currentRoute == Routes.HOME,
                        onClick = { navigateFromDrawer(Routes.HOME, topTab = true) }
                    )
                    NavigationDrawerItem(
                        label = { Text(s.navExplore) },
                        icon = { Icon(Icons.Rounded.Explore, contentDescription = null) },
                        selected = currentRoute == Routes.EXPLORE,
                        onClick = { navigateFromDrawer(Routes.EXPLORE, topTab = true) }
                    )
                    NavigationDrawerItem(
                        label = { Text(s.myQuizzesTitle) },
                        icon = { Icon(Icons.Rounded.Quiz, contentDescription = null) },
                        selected = currentRoute == Routes.MY_QUIZZES,
                        onClick = { navigateFromDrawer(Routes.MY_QUIZZES) },
                        modifier = Modifier.testTag("drawer_my_quizzes_item")
                    )
                    if (featureFlagsConfig.savedQuestionsEnabled) {
                        NavigationDrawerItem(
                            label = { Text(s.savedQuestionsTitle) },
                            icon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
                            selected = currentRoute == Routes.SAVED_QUESTIONS,
                            onClick = { navigateFromDrawer(Routes.SAVED_QUESTIONS) },
                            modifier = Modifier.testTag("drawer_saved_questions_item")
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text(s.navResults) },
                        icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null) },
                        selected = currentRoute == Routes.RESULTS,
                        onClick = { navigateFromDrawer(Routes.RESULTS, topTab = true) }
                    )
                    if (publicConfig?.leaderboardEnabled != false && featureFlagsConfig.leaderboardEnabled) {
                        NavigationDrawerItem(
                            label = { Text(s.leaderboardTitle) },
                            icon = { Icon(Icons.Rounded.Leaderboard, contentDescription = null) },
                            selected = currentRoute == Routes.LEADERBOARD,
                            onClick = { navigateFromDrawer(Routes.LEADERBOARD) }
                        )
                    }
                    if (featureFlagsConfig.achievementsEnabled) {
                        NavigationDrawerItem(
                            label = { Text(s.achievementsTitle) },
                            icon = { Icon(Icons.Rounded.WorkspacePremium, contentDescription = null) },
                            selected = currentRoute == Routes.ACHIEVEMENTS,
                            onClick = { navigateFromDrawer(Routes.ACHIEVEMENTS) },
                            modifier = Modifier.testTag("drawer_achievements_item")
                        )
                    }
                    if (publicConfig?.walletEnabled != false && featureFlagsConfig.walletEnabled) {
                        NavigationDrawerItem(
                            label = { Text(s.navWallet) },
                            icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                            selected = currentRoute == Routes.WALLET,
                            onClick = { navigateFromDrawer(Routes.WALLET, topTab = true) }
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text(s.activityTitle) },
                        icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                        selected = currentRoute == Routes.ACTIVITY,
                        onClick = { navigateFromDrawer(Routes.ACTIVITY) }
                    )
                    NavigationDrawerItem(
                        label = { Text(s.notificationsTitle) },
                        icon = { Icon(Icons.Rounded.Notifications, contentDescription = null) },
                        selected = currentRoute == Routes.NOTIFICATIONS,
                        onClick = { navigateFromDrawer(Routes.NOTIFICATIONS) }
                    )
                    NavigationDrawerItem(
                        label = { Text(s.supportTitle) },
                        icon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null) },
                        selected = currentRoute == Routes.SUPPORT,
                        onClick = { navigateFromDrawer(Routes.SUPPORT) }
                    )
                    NavigationDrawerItem(
                        label = { Text(s.contactUsTitle) },
                        icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        selected = currentRoute == Routes.CONTACT_US,
                        onClick = { navigateFromDrawer(Routes.CONTACT_US) },
                        modifier = Modifier.testTag("drawer_contact_us_item")
                    )
                    NavigationDrawerItem(
                        label = { Text(s.navProfile) },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        selected = currentRoute == Routes.PROFILE,
                        onClick = { navigateFromDrawer(Routes.PROFILE, topTab = true) }
                    )
                    NavigationDrawerItem(
                        label = { Text(s.settingsTitle) },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        selected = currentRoute == Routes.SETTINGS,
                        onClick = { navigateFromDrawer(Routes.SETTINGS) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    // Quick Language & Theme Controls inside Drawer
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { langOpt ->
                                FilterChip(
                                    selected = settings.language == langOpt,
                                    onClick = {
                                        scope.launch { preferencesRepository.setLanguage(langOpt) }
                                        syncPrefsToCloud(settings.copy(language = langOpt))
                                    },
                                    label = { Text(langOpt.nativeLabel) }
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.themeMode == AppThemeMode.LIGHT,
                                onClick = {
                                    scope.launch { preferencesRepository.setThemeMode(AppThemeMode.LIGHT) }
                                    syncPrefsToCloud(settings.copy(themeMode = AppThemeMode.LIGHT))
                                },
                                label = { Text("Light") }
                            )
                            FilterChip(
                                selected = settings.themeMode == AppThemeMode.DARK,
                                onClick = {
                                    scope.launch { preferencesRepository.setThemeMode(AppThemeMode.DARK) }
                                    syncPrefsToCloud(settings.copy(themeMode = AppThemeMode.DARK))
                                },
                                label = { Text("Dark") }
                            )
                            FilterChip(
                                selected = settings.themeId == AppThemeId.ORANGE_PINK,
                                onClick = {
                                    scope.launch { preferencesRepository.setThemeId(AppThemeId.ORANGE_PINK) }
                                    syncPrefsToCloud(settings.copy(themeId = AppThemeId.ORANGE_PINK))
                                },
                                label = { Text(s.orangePinkTheme) }
                            )
                        }
                        OutlinedButton(
                            onClick = { showDrawerSignOutDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.signOutBtn)
                        }
                    }
                }
            }
        }
    ) {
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
                val liveAlert = activeInAppAlert
                if (liveAlert != null) {
                    androidx.compose.material3.Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("in_app_push_banner"),
                        colors = androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${s.livePushAlertBadge}: ${liveAlert.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = liveAlert.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    val link = liveAlert.deepLink
                                    activeInAppAlert = null
                                    if (link.isNotBlank() && link != "notifications") {
                                        val code = link.substringAfterLast("/")
                                        if (!openSheetByCode(code)) {
                                            navController.navigate(Routes.NOTIFICATIONS)
                                        }
                                    } else {
                                        navController.navigate(Routes.NOTIFICATIONS)
                                    }
                                },
                                modifier = Modifier.testTag("in_app_push_open_btn")
                            ) {
                                Text(s.openBtn)
                            }
                            androidx.compose.material3.TextButton(
                                onClick = { activeInAppAlert = null },
                                modifier = Modifier.testTag("in_app_push_dismiss_btn")
                            ) {
                                Text(s.dismissBtn)
                            }
                        }
                    }
                }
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
                                onOpenQrScanner = { navController.navigate(Routes.QR_SCANNER) },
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
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                branding = brandingConfig,
                                streakDays = streakDays,
                                onOpenMyQuizzes = { navController.navigate(Routes.MY_QUIZZES) },
                                onOpenSavedQuestions = { navController.navigate(Routes.SAVED_QUESTIONS) },
                                onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                                onOpenContactUs = { navController.navigate(Routes.CONTACT_US) },
                                onRefresh = { appViewModel.refreshStreams() }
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
                                onLookupByCode = { code -> openSheetByCode(code) },
                                onRetry = { appViewModel.refreshStreams() }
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
                                    walletEnabled = walletConfig.walletEnabled &&
                                        (publicConfig?.walletEnabled != false) &&
                                        featureFlagsConfig.walletEnabled,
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
                                    },
                                    walletConfig = walletConfig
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
                                        val db = com.example.data.remote.FirestoreProvider.get(app)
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
                                showLeaderboard = publicConfig?.leaderboardEnabled != false && featureFlagsConfig.leaderboardEnabled,
                                onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                                onOpenResultDetail = { res -> navController.navigate("result_detail/${res.id}") },
                                onRetry = { appViewModel.refreshStreams() }
                            )
                        }

                        composable(Routes.LEADERBOARD) {
                            val sheets = (sheetsState as? UiState.Success)?.data.orEmpty()
                            val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
                            LeaderboardScreen(
                                leaderboardState = leaderboardState,
                                sheets = sheets,
                                onBack = { navController.popBackStack() },
                                onLoadLeaderboard = { sheetId -> appViewModel.loadLeaderboard(sheetId) },
                                subjects = subjects,
                                onLoadLeaderboardScoped = { sheetId, scopeArg, subjId ->
                                    appViewModel.loadLeaderboard(sheetId, scopeArg, subjId)
                                }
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
                                    onBackHome = { navigateTopTab(Routes.HOME) },
                                    branding = brandingConfig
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
                                val savedIds = remember(savedQuestions) {
                                    savedQuestions.map { it.questionId.ifBlank { it.id } }.toSet()
                                }

                                AnswerReviewScreen(
                                    result = result,
                                    reviewsState = reviewsState,
                                    onBack = { navController.popBackStack() },
                                    onReportQuestion = { qid, reason ->
                                        appViewModel.reportQuestion(qid, result.sheetId, result.sessionId, reason)
                                    },
                                    savedQuestionIds = savedIds,
                                    onToggleSaveQuestion = { reviewItem ->
                                        val currentlySaved = reviewItem.questionId in savedIds
                                        appViewModel.toggleSavedQuestion(
                                            item = SavedQuestionItem(
                                                id = reviewItem.questionId,
                                                userId = currentUserId,
                                                questionId = reviewItem.questionId,
                                                resultId = result.id,
                                                sheetId = result.sheetId,
                                                sheetCode = result.sheetCode,
                                                sheetTitleEn = result.titleEn,
                                                sheetTitleBn = result.titleBn,
                                                questionTextEn = reviewItem.questionTextEn,
                                                questionTextBn = reviewItem.questionTextBn,
                                                selectedOption = reviewItem.selectedOption,
                                                correctOption = reviewItem.correctOption,
                                                explanationEn = reviewItem.explanationEn,
                                                explanationBn = reviewItem.explanationBn
                                            ),
                                            currentlySaved = currentlySaved
                                        )
                                    },
                                    aiExplainEnabled = featureFlagsConfig.aiEnabled && aiSettingsConfig.aiEnabled,
                                    explainingQuestionId = explainingQuestionId,
                                    aiExplanations = aiReviewExplanations,
                                    onExplainWithAi = { reviewItem ->
                                        val (qText, _) = bilingualText(
                                            reviewItem.questionTextEn,
                                            reviewItem.questionTextBn,
                                            settings.language
                                        )
                                        val (expText, _) = bilingualText(
                                            reviewItem.explanationEn,
                                            reviewItem.explanationBn,
                                            settings.language
                                        )
                                        appViewModel.askReviewQuestionAiExplanation(
                                            questionId = reviewItem.questionId,
                                            questionText = qText,
                                            selectedOption = reviewItem.selectedOption,
                                            correctOption = reviewItem.correctOption,
                                            existingExplanation = expText,
                                            languageCode = settings.language.code
                                        )
                                    }
                                )
                            }
                        }

                        composable(Routes.MY_QUIZZES) {
                            val sheetsList = (sheetsState as? UiState.Success)?.data.orEmpty()
                            val unlockedIds = remember(packUnlocks) {
                                packUnlocks.filter { it.active }.map { it.sheetId }.toSet()
                            }
                            val unlockedSheets = remember(sheetsList, unlockedIds) {
                                sheetsList.filter { it.id in unlockedIds }
                            }
                            MyQuizzesAndAttemptsScreen(
                                inProgressSessions = userSessions,
                                unlockedSheets = unlockedSheets,
                                results = currentResultsList,
                                onBack = { navController.popBackStack() },
                                onResumeSession = { session -> navController.navigate("quiz_session/${session.id}") },
                                onOpenQuizDetail = { sheet -> navController.navigate("quiz_detail/${sheet.id}") },
                                onOpenResultDetail = { res -> navController.navigate("result_detail/${res.id}") },
                                onRefresh = { appViewModel.refreshStreams() }
                            )
                        }

                        composable(Routes.SAVED_QUESTIONS) {
                            SavedQuestionsScreen(
                                savedQuestions = savedQuestions,
                                onBack = { navController.popBackStack() },
                                onRemoveSavedQuestion = { qId -> appViewModel.removeSavedQuestion(qId) },
                                onOpenQuizBySheetId = { sheetId -> navController.navigate("quiz_detail/$sheetId") },
                                onRefresh = { appViewModel.refreshStreams() }
                            )
                        }

                        composable(Routes.ACHIEVEMENTS) {
                            AchievementsScreen(
                                results = currentResultsList,
                                savedCount = savedQuestions.size,
                                unlockCount = packUnlocks.count { it.active },
                                learningPointsAccount = learningPointsAccount,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.CONTACT_US) {
                            ContactUsScreen(
                                branding = brandingConfig,
                                onBack = { navController.popBackStack() },
                                onOpenSupport = { navController.navigate(Routes.SUPPORT) }
                            )
                        }

                        composable(Routes.ACTIVITY) {
                            ActivityScreen(
                                activityState = activityState,
                                onBack = { navController.popBackStack() },
                                onRetry = { appViewModel.refreshStreams() }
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
                                onRetry = { appViewModel.refreshStreams() }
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
                                onRefreshWallet = { appViewModel.refreshStreams() },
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
}
