package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.credentials.CredentialManager
import com.example.core.localization.AppLanguage
import com.example.core.localization.BanglaStrings
import com.example.core.localization.EnglishStrings
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.stringsFor
import com.example.core.theme.OnlineQuizTheme
import com.example.data.remote.AuthErrorCode
import com.example.data.remote.AuthGateway
import com.example.data.remote.AuthOpResult
import com.example.feature.auth.ActiveAuthProvider
import com.example.feature.auth.AuthUiState
import com.example.feature.auth.AuthValidationError
import com.example.feature.auth.AuthValidator
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.ForgotPasswordScreen
import com.example.feature.auth.LoginScreen
import com.example.feature.auth.PasswordStrength
import com.example.feature.auth.RegisterScreen
import com.example.feature.auth.VerifyEmailScreen
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeAuthGateway : AuthGateway {
    var nextLoginResult: AuthOpResult<FirebaseUser> =
        AuthOpResult.Failure(AuthErrorCode.WRONG_CREDENTIALS)
    var nextRegisterResult: AuthOpResult<FirebaseUser> =
        AuthOpResult.Failure(AuthErrorCode.EMAIL_ALREADY_IN_USE)
    var nextResetResult: AuthOpResult<Unit> = AuthOpResult.Success(Unit)
    var nextReloadResult: Result<Boolean> = Result.success(false)
    var nextResendResult: Result<Unit> = Result.success(Unit)

    var loginCallCount = 0
    var registerCallCount = 0
    var resetCallCount = 0
    var lastLoginEmail: String? = null
    var lastRegisterEmail: String? = null
    var lastRegisterName: String? = null
    var pendingGate: CompletableDeferred<Unit>? = null

    override val currentUser: FirebaseUser? = null
    override fun observeAuthState(): Flow<FirebaseUser?> = MutableStateFlow(null)

    override suspend fun signInWithEmail(
        email: String,
        password: String,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> {
        loginCallCount++
        lastLoginEmail = email
        pendingGate?.await()
        return nextLoginResult
    }

    override suspend fun registerWithEmail(
        fullName: String,
        email: String,
        phone: String?,
        password: String,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> {
        registerCallCount++
        lastRegisterName = fullName
        lastRegisterEmail = email
        pendingGate?.await()
        return nextRegisterResult
    }

    override suspend fun sendPasswordReset(email: String): AuthOpResult<Unit> {
        resetCallCount++
        return nextResetResult
    }

    override suspend fun signInWithGoogleIdToken(
        idToken: String,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> = AuthOpResult.Failure(AuthErrorCode.UNKNOWN)

    override suspend fun signInWithFacebookToken(
        accessToken: String,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> = AuthOpResult.Failure(AuthErrorCode.UNKNOWN)

    override suspend fun signInWithGitHub(
        activity: android.app.Activity,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> = AuthOpResult.Failure(AuthErrorCode.UNKNOWN)

    override suspend fun reloadCurrentUser(): Result<Boolean> = nextReloadResult

    override suspend fun resendVerificationEmail(): Result<Unit> = nextResendResult

    override fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit
    ) {
        onSignOutComplete()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthValidatorAndViewModelTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setupDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `auth validator checks name, email, optional phone, password strength, and terms`() {
        assertEquals(AuthValidationError.NAME_REQUIRED, AuthValidator.validateFullName("A"))
        assertNull(AuthValidator.validateFullName("Apon Rahman"))

        assertEquals(AuthValidationError.EMAIL_INVALID, AuthValidator.validateEmail("bad-email"))
        assertNull(AuthValidator.validateEmail("student@onlinequiz.edu"))

        assertNull(AuthValidator.validatePhoneOptional(""))
        assertEquals(AuthValidationError.PHONE_INVALID, AuthValidator.validatePhoneOptional("123"))
        assertNull(AuthValidator.validatePhoneOptional("+8801711000000"))

        assertEquals(AuthValidationError.PASSWORD_WEAK, AuthValidator.validatePasswordForRegistration("short1"))
        assertEquals(AuthValidationError.PASSWORD_WEAK, AuthValidator.validatePasswordForRegistration("onlyletters"))
        assertNull(AuthValidator.validatePasswordForRegistration("QuizPass2026"))

        assertEquals(PasswordStrength.EMPTY, AuthValidator.evaluatePasswordStrength(""))
        assertEquals(PasswordStrength.WEAK, AuthValidator.evaluatePasswordStrength("abc123"))
        assertEquals(PasswordStrength.MEDIUM, AuthValidator.evaluatePasswordStrength("quizpass1"))
        assertEquals(PasswordStrength.STRONG, AuthValidator.evaluatePasswordStrength("QuizPass@2026"))

        assertEquals(AuthValidationError.PASSWORD_MISMATCH, AuthValidator.validateConfirmPassword("QuizPass1", "QuizPass2"))
        assertNull(AuthValidator.validateConfirmPassword("QuizPass1", "QuizPass1"))

        assertEquals(AuthValidationError.TERMS_REQUIRED, AuthValidator.validateTermsAccepted(false))
        assertNull(AuthValidator.validateTermsAccepted(true))
    }

    @Test
    fun `registration validates all inputs before calling firebase and maps duplicate email error`() = runTest(testDispatcher) {
        val fakeGateway = FakeAuthGateway()
        val vm = AuthViewModel(fakeGateway)

        // Invalid fields -> should not call gateway
        vm.onRegNameChanged("A")
        vm.onRegEmailChanged("invalid")
        vm.onRegPasswordChanged("weak")
        vm.onRegConfirmPasswordChanged("different")
        vm.onRegTermsChanged(false)
        vm.submitEmailRegistration(AppLanguage.ENGLISH)
        advanceUntilIdle()

        assertEquals(0, fakeGateway.registerCallCount)
        assertEquals(AuthValidationError.NAME_REQUIRED, vm.uiState.value.regNameError)
        assertEquals(AuthValidationError.EMAIL_INVALID, vm.uiState.value.regEmailError)
        assertEquals(AuthValidationError.PASSWORD_WEAK, vm.uiState.value.regPasswordError)
        assertEquals(AuthValidationError.PASSWORD_MISMATCH, vm.uiState.value.regConfirmPasswordError)
        assertEquals(AuthValidationError.TERMS_REQUIRED, vm.uiState.value.regTermsError)

        // Valid fields -> calls gateway and surfaces localized duplicate email error
        vm.onRegNameChanged("Tariq Hasan")
        vm.onRegEmailChanged("tariq@example.com")
        vm.onRegPhoneChanged("+8801711223344")
        vm.onRegPasswordChanged("StrongPass1")
        vm.onRegConfirmPasswordChanged("StrongPass1")
        vm.onRegTermsChanged(true)
        vm.submitEmailRegistration(AppLanguage.BANGLA)
        advanceUntilIdle()

        assertEquals(1, fakeGateway.registerCallCount)
        assertEquals("Tariq Hasan", fakeGateway.lastRegisterName)
        assertEquals("tariq@example.com", fakeGateway.lastRegisterEmail)
        assertEquals(BanglaStrings.errEmailInUse, vm.uiState.value.bannerError)
    }

    @Test
    fun `login prevents duplicate submissions, persists remember me email, and maps auth errors`() = runTest(testDispatcher) {
        val fakeGateway = FakeAuthGateway()
        val gate = CompletableDeferred<Unit>()
        fakeGateway.pendingGate = gate
        var persistedRemember: Boolean? = null
        var persistedEmail: String? = null

        val vm = AuthViewModel(
            authGateway = fakeGateway,
            onPersistRememberMe = { remember, email ->
                persistedRemember = remember
                persistedEmail = email
            }
        )

        vm.onLoginEmailChanged("student@example.com")
        vm.onLoginPasswordChanged("WrongPass1")
        vm.onRememberMeChanged(true)

        // Tap twice while first call is suspended
        vm.submitEmailLogin(AppLanguage.ENGLISH)
        testDispatcher.scheduler.runCurrent()
        assertTrue(vm.uiState.value.isSubmitting)
        assertEquals(ActiveAuthProvider.EMAIL_LOGIN, vm.uiState.value.activeProvider)

        vm.submitEmailLogin(AppLanguage.ENGLISH)
        testDispatcher.scheduler.runCurrent()
        assertEquals(1, fakeGateway.loginCallCount)

        gate.complete(Unit)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSubmitting)
        assertEquals(true, persistedRemember)
        assertEquals("student@example.com", persistedEmail)
        assertEquals(EnglishStrings.errWrongCredentials, vm.uiState.value.bannerError)
        assertTrue(vm.uiState.value.bannerIsForEmailForm)

        vm.onLoginPasswordChanged("NewPass2")
        assertNull(vm.uiState.value.bannerError)
        assertFalse(vm.uiState.value.bannerIsForEmailForm)
    }

    @Test
    fun `forgot password validates email and displays localized confirmation`() = runTest(testDispatcher) {
        val fakeGateway = FakeAuthGateway()
        val vm = AuthViewModel(fakeGateway)

        vm.onForgotEmailChanged("bad")
        vm.submitForgotPassword(AppLanguage.ENGLISH)
        advanceUntilIdle()
        assertEquals(0, fakeGateway.resetCallCount)
        assertEquals(AuthValidationError.EMAIL_INVALID, vm.uiState.value.forgotEmailError)

        vm.onForgotEmailChanged("reset@example.com")
        vm.submitForgotPassword(AppLanguage.BANGLA)
        advanceUntilIdle()
        assertEquals(1, fakeGateway.resetCallCount)
        assertTrue(vm.uiState.value.forgotResetSent)
        assertEquals(BanglaStrings.resetLinkSentMsg, vm.uiState.value.bannerSuccess)
    }

    @Test
    fun `login screen renders reference controls and switches live between English and Bangla`() {
        var currentLang by mutableStateOf(AppLanguage.ENGLISH)
        var registerClicked = false
        var forgotClicked = false

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides currentLang,
                    LocalAppStrings provides stringsFor(currentLang)
                ) {
                    LoginScreen(
                        uiState = AuthUiState(),
                        onSelectLanguage = { currentLang = it },
                        onEmailChanged = {},
                        onPasswordChanged = {},
                        onTogglePasswordVisibility = {},
                        onRememberMeChanged = {},
                        onForgotPasswordClick = { forgotClicked = true },
                        onLoginClick = {},
                        onGoogleClick = {},
                        onFacebookClick = {},
                        onNavigateToRegister = { registerClicked = true }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_locked_header").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.continueWithGoogle).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.continueWithFacebook).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("login_submit_button").performScrollTo().assertIsDisplayed()
        // Slider remains locked & displayed even after scrolling to the bottom of the form sheet
        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()

        // Switch to Bangla via locked top language toggle
        composeRule.onNodeWithTag("login_lang_bn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(AppLanguage.BANGLA, currentLang)
        composeRule.onNodeWithText(BanglaStrings.continueWithGoogle).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(BanglaStrings.forgotPasswordLink).performScrollTo().performClick()
        assertTrue(forgotClicked)

        composeRule.onNodeWithTag("login_register_link").performScrollTo().performClick()
        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()
        assertTrue(registerClicked)
    }

    @Test
    fun `register screen renders all inputs, opens terms dialog, and switches to Bangla`() {
        var currentLang by mutableStateOf(AppLanguage.ENGLISH)
        var backClicked = false

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides currentLang,
                    LocalAppStrings provides stringsFor(currentLang)
                ) {
                    RegisterScreen(
                        uiState = AuthUiState(),
                        onBack = { backClicked = true },
                        onSelectLanguage = { currentLang = it },
                        onNameChanged = {},
                        onEmailChanged = {},
                        onPhoneChanged = {},
                        onPasswordChanged = {},
                        onConfirmPasswordChanged = {},
                        onTogglePasswordVisibility = {},
                        onToggleConfirmPasswordVisibility = {},
                        onTermsChanged = {},
                        onRegisterClick = {},
                        onGoogleClick = {},
                        onFacebookClick = {},
                        onNavigateToLogin = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("register_locked_header").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("register_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("register_email_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("register_phone_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("register_password_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("register_confirm_password_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("register_google_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("register_facebook_button").performScrollTo().assertIsDisplayed()
        // Slider stays locked at top while form sheet scrolls
        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()

        // Open Terms modal
        composeRule.onNodeWithTag("register_terms_link").performScrollTo().performClick()
        composeRule.onNodeWithText(EnglishStrings.termsTitle).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.confirm).performClick()

        // Switch language to Bangla via locked top selector
        composeRule.onNodeWithTag("register_language_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(AppLanguage.BANGLA, currentLang)
        composeRule.onNodeWithText(BanglaStrings.registerButton).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()

        composeRule.onNodeWithTag("register_back_button").assertIsDisplayed().performClick()
        assertTrue(backClicked)
    }

    @Test
    fun `forgot password and verify email screens fire primary actions`() {
        var emailValue by mutableStateOf("")
        var submitResetCount = 0
        var checkVerifyCount = 0
        var resendCount = 0

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides EnglishStrings
                ) {
                    ForgotPasswordScreen(
                        uiState = AuthUiState(forgotEmail = emailValue),
                        onBack = {},
                        onSelectLanguage = {},
                        onEmailChanged = { emailValue = it },
                        onSubmitReset = { submitResetCount++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("forgot_email_field").performTextInput("user@onlinequiz.edu")
        composeRule.onNodeWithTag("forgot_submit_button").performScrollTo().performClick()
        assertEquals("user@onlinequiz.edu", emailValue)
        assertEquals(1, submitResetCount)
    }

    @Test
    fun `verify email screen displays cooldown and triggers verify and resend`() {
        var checkCount = 0
        var resendCount = 0

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides EnglishStrings
                ) {
                    VerifyEmailScreen(
                        email = "student@onlinequiz.edu",
                        uiState = AuthUiState(verificationCooldownSeconds = 0),
                        onSelectLanguage = {},
                        onCheckVerified = { checkCount++ },
                        onResendVerification = { resendCount++ },
                        onSignOut = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("verify_check_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("verify_resend_button").performScrollTo().performClick()
        assertTrue(checkCount >= 1)
        assertEquals(1, resendCount)
    }

    @Test
    fun `login screen renders inline error banner near login button on credential failure`() {
        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides EnglishStrings
                ) {
                    LoginScreen(
                        uiState = AuthUiState(
                            loginEmail = "user@example.com",
                            bannerError = EnglishStrings.errWrongCredentials,
                            bannerIsForEmailForm = true
                        ),
                        onSelectLanguage = {},
                        onEmailChanged = {},
                        onPasswordChanged = {},
                        onTogglePasswordVisibility = {},
                        onRememberMeChanged = {},
                        onForgotPasswordClick = {},
                        onLoginClick = {},
                        onGoogleClick = {},
                        onFacebookClick = {},
                        onNavigateToRegister = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("login_email_error_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.errWrongCredentials).assertIsDisplayed()
    }
}
