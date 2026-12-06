package com.example.feature.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.localization.AppLanguage
import com.example.core.localization.AppStrings
import com.example.core.localization.stringsFor
import com.example.data.remote.AuthErrorCode
import com.example.data.remote.AuthGateway
import com.example.data.remote.AuthOpResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ActiveAuthProvider {
    NONE,
    EMAIL_LOGIN,
    EMAIL_REGISTER,
    GOOGLE,
    FACEBOOK,
    GITHUB,
    PASSWORD_RESET
}

data class AuthUiState(
    // Login form state
    val loginEmail: String = "",
    val loginPassword: String = "",
    val loginPasswordVisible: Boolean = false,
    val rememberMe: Boolean = false,
    val loginEmailError: AuthValidationError? = null,
    val loginPasswordError: AuthValidationError? = null,

    // Registration form state
    val regFullName: String = "",
    val regEmail: String = "",
    val regPhone: String = "",
    val regPassword: String = "",
    val regConfirmPassword: String = "",
    val regPasswordVisible: Boolean = false,
    val regConfirmPasswordVisible: Boolean = false,
    val regTermsAccepted: Boolean = false,
    val regNameError: AuthValidationError? = null,
    val regEmailError: AuthValidationError? = null,
    val regPhoneError: AuthValidationError? = null,
    val regPasswordError: AuthValidationError? = null,
    val regConfirmPasswordError: AuthValidationError? = null,
    val regTermsError: AuthValidationError? = null,

    // Forgot password state
    val forgotEmail: String = "",
    val forgotEmailError: AuthValidationError? = null,
    val forgotResetSent: Boolean = false,

    // Email verification cooldown
    val verificationCooldownSeconds: Int = 0,
    val verificationFeedback: String? = null,
    val isCheckingVerification: Boolean = false,

    // Submission & global error state
    val activeProvider: ActiveAuthProvider = ActiveAuthProvider.NONE,
    val bannerError: String? = null,
    val bannerSuccess: String? = null,
    val bannerIsForEmailForm: Boolean = false
) {
    val isSubmitting: Boolean
        get() = activeProvider != ActiveAuthProvider.NONE

    val passwordStrength: PasswordStrength
        get() = AuthValidator.evaluatePasswordStrength(regPassword)
}

class AuthViewModel(
    private val authGateway: AuthGateway,
    private val onPersistRememberMe: suspend (remember: Boolean, email: String) -> Unit = { _, _ -> },
    initialSavedEmail: String = "",
    initialRememberMe: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            loginEmail = if (initialRememberMe) initialSavedEmail else "",
            rememberMe = initialRememberMe,
            forgotEmail = if (initialRememberMe) initialSavedEmail else ""
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun syncRememberedEmail(remember: Boolean, savedEmail: String) {
        _uiState.update { state ->
            if (state.loginEmail.isBlank() && remember && savedEmail.isNotBlank()) {
                state.copy(
                    loginEmail = savedEmail,
                    forgotEmail = state.forgotEmail.ifBlank { savedEmail },
                    rememberMe = true
                )
            } else {
                state
            }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerError = null, bannerSuccess = null, bannerIsForEmailForm = false) }
    }

    fun clearSensitiveFields() {
        _uiState.update {
            it.copy(
                loginPassword = "",
                regPassword = "",
                regConfirmPassword = "",
                bannerError = null,
                bannerSuccess = null,
                bannerIsForEmailForm = false,
                activeProvider = ActiveAuthProvider.NONE
            )
        }
    }

    // --- Login Field Updaters ---

    fun onLoginEmailChanged(value: String) {
        _uiState.update {
            it.copy(loginEmail = value, loginEmailError = null, bannerError = null, bannerIsForEmailForm = false)
        }
    }

    fun onLoginPasswordChanged(value: String) {
        _uiState.update {
            it.copy(loginPassword = value, loginPasswordError = null, bannerError = null, bannerIsForEmailForm = false)
        }
    }

    fun onToggleLoginPasswordVisibility() {
        _uiState.update { it.copy(loginPasswordVisible = !it.loginPasswordVisible) }
    }

    fun onRememberMeChanged(checked: Boolean) {
        _uiState.update { it.copy(rememberMe = checked) }
    }

    // --- Registration Field Updaters ---

    fun onRegNameChanged(value: String) {
        _uiState.update { it.copy(regFullName = value, regNameError = null, bannerError = null) }
    }

    fun onRegEmailChanged(value: String) {
        _uiState.update { it.copy(regEmail = value, regEmailError = null, bannerError = null) }
    }

    fun onRegPhoneChanged(value: String) {
        _uiState.update { it.copy(regPhone = value, regPhoneError = null, bannerError = null) }
    }

    fun onRegPasswordChanged(value: String) {
        _uiState.update {
            it.copy(
                regPassword = value,
                regPasswordError = null,
                regConfirmPasswordError = if (it.regConfirmPassword.isNotEmpty() && it.regConfirmPassword == value) null else it.regConfirmPasswordError,
                bannerError = null
            )
        }
    }

    fun onRegConfirmPasswordChanged(value: String) {
        _uiState.update {
            it.copy(regConfirmPassword = value, regConfirmPasswordError = null, bannerError = null)
        }
    }

    fun onToggleRegPasswordVisibility() {
        _uiState.update { it.copy(regPasswordVisible = !it.regPasswordVisible) }
    }

    fun onToggleRegConfirmPasswordVisibility() {
        _uiState.update { it.copy(regConfirmPasswordVisible = !it.regConfirmPasswordVisible) }
    }

    fun onRegTermsChanged(checked: Boolean) {
        _uiState.update { it.copy(regTermsAccepted = checked, regTermsError = null, bannerError = null) }
    }

    // --- Forgot Password Field Updaters ---

    fun onForgotEmailChanged(value: String) {
        _uiState.update {
            it.copy(forgotEmail = value, forgotEmailError = null, forgotResetSent = false, bannerError = null, bannerSuccess = null)
        }
    }

    fun prefillForgotEmailFromLogin() {
        val current = _uiState.value.loginEmail.trim()
        if (current.isNotBlank()) {
            _uiState.update { it.copy(forgotEmail = current, forgotEmailError = null, forgotResetSent = false) }
        }
    }

    // --- Auth Actions ---

    fun submitEmailLogin(language: AppLanguage, onSuccess: () -> Unit = {}) {
        val snapshot = _uiState.value
        if (snapshot.isSubmitting) return

        val emailErr = AuthValidator.validateEmail(snapshot.loginEmail)
        val passErr = AuthValidator.validatePasswordForLogin(snapshot.loginPassword)
        if (emailErr != null || passErr != null) {
            _uiState.update {
                it.copy(
                    loginEmailError = emailErr,
                    loginPasswordError = passErr,
                    bannerError = null
                )
            }
            return
        }

        val strings = stringsFor(language)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeProvider = ActiveAuthProvider.EMAIL_LOGIN,
                    bannerError = null,
                    bannerIsForEmailForm = false
                )
            }
            onPersistRememberMe(snapshot.rememberMe, snapshot.loginEmail.trim())

            when (val res = authGateway.signInWithEmail(snapshot.loginEmail.trim(), snapshot.loginPassword, language.code)) {
                is AuthOpResult.Success -> {
                    _uiState.update {
                        it.copy(
                            activeProvider = ActiveAuthProvider.NONE,
                            loginPassword = "",
                            bannerError = null,
                            bannerIsForEmailForm = false
                        )
                    }
                    onSuccess()
                }
                is AuthOpResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            activeProvider = ActiveAuthProvider.NONE,
                            bannerError = mapAuthError(res.code, res.rawMessage, strings),
                            bannerIsForEmailForm = true
                        )
                    }
                }
            }
        }
    }

    fun submitEmailRegistration(
        language: AppLanguage,
        requirePhone: Boolean = false,
        onRegistered: () -> Unit = {}
    ) {
        val snapshot = _uiState.value
        if (snapshot.isSubmitting) return

        val nameErr = AuthValidator.validateFullName(snapshot.regFullName)
        val emailErr = AuthValidator.validateEmail(snapshot.regEmail)
        val phoneErr = AuthValidator.validatePhone(snapshot.regPhone, required = requirePhone)
        val passErr = AuthValidator.validatePasswordForRegistration(snapshot.regPassword)
        val confirmErr = AuthValidator.validateConfirmPassword(snapshot.regPassword, snapshot.regConfirmPassword)
        val termsErr = AuthValidator.validateTermsAccepted(snapshot.regTermsAccepted)

        if (listOf(nameErr, emailErr, phoneErr, passErr, confirmErr, termsErr).any { it != null }) {
            _uiState.update {
                it.copy(
                    regNameError = nameErr,
                    regEmailError = emailErr,
                    regPhoneError = phoneErr,
                    regPasswordError = passErr,
                    regConfirmPasswordError = confirmErr,
                    regTermsError = termsErr,
                    bannerError = null
                )
            }
            return
        }

        val strings = stringsFor(language)
        viewModelScope.launch {
            _uiState.update { it.copy(activeProvider = ActiveAuthProvider.EMAIL_REGISTER, bannerError = null) }
            val res = authGateway.registerWithEmail(
                fullName = snapshot.regFullName.trim(),
                email = snapshot.regEmail.trim(),
                phone = snapshot.regPhone.trim().takeIf { it.isNotEmpty() },
                password = snapshot.regPassword,
                preferredLanguage = language.code
            )
            when (res) {
                is AuthOpResult.Success -> {
                    _uiState.update {
                        it.copy(
                            activeProvider = ActiveAuthProvider.NONE,
                            regPassword = "",
                            regConfirmPassword = "",
                            verificationCooldownSeconds = 45,
                            verificationFeedback = strings.verificationSentMsg
                        )
                    }
                    startCooldownTimer()
                    onRegistered()
                }
                is AuthOpResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            activeProvider = ActiveAuthProvider.NONE,
                            bannerError = mapAuthError(res.code, res.rawMessage, strings)
                        )
                    }
                }
            }
        }
    }

    fun submitForgotPassword(language: AppLanguage) {
        val snapshot = _uiState.value
        if (snapshot.isSubmitting) return

        val emailErr = AuthValidator.validateEmail(snapshot.forgotEmail)
        if (emailErr != null) {
            _uiState.update { it.copy(forgotEmailError = emailErr, bannerError = null) }
            return
        }

        val strings = stringsFor(language)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeProvider = ActiveAuthProvider.PASSWORD_RESET,
                    bannerError = null,
                    bannerSuccess = null
                )
            }
            when (val res = authGateway.sendPasswordReset(snapshot.forgotEmail.trim())) {
                is AuthOpResult.Success -> {
                    _uiState.update {
                        it.copy(
                            activeProvider = ActiveAuthProvider.NONE,
                            forgotResetSent = true,
                            bannerSuccess = strings.resetLinkSentMsg
                        )
                    }
                }
                is AuthOpResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            activeProvider = ActiveAuthProvider.NONE,
                            forgotResetSent = false,
                            bannerError = mapAuthError(res.code, res.rawMessage, strings)
                        )
                    }
                }
            }
        }
    }

    fun setExternalProviderLoading(provider: ActiveAuthProvider) {
        _uiState.update { it.copy(activeProvider = provider, bannerError = null, bannerIsForEmailForm = false) }
    }

    fun onExternalProviderError(code: AuthErrorCode, rawMessage: String?, language: AppLanguage) {
        val strings = stringsFor(language)
        _uiState.update {
            it.copy(
                activeProvider = ActiveAuthProvider.NONE,
                bannerError = mapAuthError(code, rawMessage, strings),
                bannerIsForEmailForm = false
            )
        }
    }

    fun onExternalProviderCancelled() {
        _uiState.update { it.copy(activeProvider = ActiveAuthProvider.NONE) }
    }

    fun onFacebookAccessTokenReceived(
        token: String,
        language: AppLanguage,
        onSuccess: () -> Unit = {}
    ) {
        val strings = stringsFor(language)
        viewModelScope.launch {
            _uiState.update { it.copy(activeProvider = ActiveAuthProvider.FACEBOOK, bannerError = null) }
            when (val res = authGateway.signInWithFacebookToken(token, language.code)) {
                is AuthOpResult.Success -> {
                    _uiState.update { it.copy(activeProvider = ActiveAuthProvider.NONE) }
                    onSuccess()
                }
                is AuthOpResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            activeProvider = ActiveAuthProvider.NONE,
                            bannerError = mapAuthError(res.code, res.rawMessage, strings)
                        )
                    }
                }
            }
        }
    }

    fun signInWithGitHub(
        activity: Activity,
        language: AppLanguage,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmitting) return
        val strings = stringsFor(language)
        viewModelScope.launch {
            _uiState.update { it.copy(activeProvider = ActiveAuthProvider.GITHUB, bannerError = null) }
            when (val res = authGateway.signInWithGitHub(activity, language.code)) {
                is AuthOpResult.Success -> {
                    _uiState.update { it.copy(activeProvider = ActiveAuthProvider.NONE) }
                    onSuccess()
                }
                is AuthOpResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            activeProvider = ActiveAuthProvider.NONE,
                            bannerError = if (res.code == AuthErrorCode.CANCELLED) null else mapAuthError(res.code, res.rawMessage, strings)
                        )
                    }
                }
            }
        }
    }

    fun checkVerificationStatus(language: AppLanguage, onVerified: () -> Unit = {}) {
        if (_uiState.value.isCheckingVerification) return
        val strings = stringsFor(language)
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingVerification = true) }
            val verified = authGateway.reloadCurrentUser().getOrDefault(false)
            _uiState.update {
                it.copy(
                    isCheckingVerification = false,
                    verificationFeedback = if (verified) null else strings.verificationNotYetMsg
                )
            }
            if (verified) onVerified()
        }
    }

    fun resendVerification(language: AppLanguage) {
        if (_uiState.value.verificationCooldownSeconds > 0) return
        val strings = stringsFor(language)
        viewModelScope.launch {
            val res = authGateway.resendVerificationEmail()
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        verificationCooldownSeconds = 45,
                        verificationFeedback = strings.verificationSentMsg
                    )
                }
                startCooldownTimer()
            } else {
                _uiState.update {
                    it.copy(
                        verificationFeedback = res.exceptionOrNull()?.localizedMessage ?: strings.errNetwork
                    )
                }
            }
        }
    }

    private fun startCooldownTimer() {
        viewModelScope.launch {
            while (_uiState.value.verificationCooldownSeconds > 0) {
                delay(1000L)
                _uiState.update { state ->
                    if (state.verificationCooldownSeconds > 0) {
                        state.copy(verificationCooldownSeconds = state.verificationCooldownSeconds - 1)
                    } else {
                        state
                    }
                }
            }
        }
    }

    companion object {
        fun validationErrorMessage(error: AuthValidationError?, strings: AppStrings): String? = when (error) {
            AuthValidationError.NAME_REQUIRED -> strings.errNameRequired
            AuthValidationError.EMAIL_INVALID -> strings.errEmailInvalid
            AuthValidationError.PHONE_INVALID -> strings.errPhoneInvalid
            AuthValidationError.PHONE_REQUIRED -> strings.phoneRequiredError
            AuthValidationError.PASSWORD_WEAK -> strings.errPasswordWeak
            AuthValidationError.PASSWORD_MISMATCH -> strings.errPasswordMismatch
            AuthValidationError.TERMS_REQUIRED -> strings.errTermsRequired
            null -> null
        }

        fun mapAuthError(code: AuthErrorCode, rawMessage: String?, strings: AppStrings): String = when (code) {
            AuthErrorCode.INVALID_EMAIL -> strings.errEmailInvalid
            AuthErrorCode.WRONG_CREDENTIALS -> strings.errWrongCredentials
            AuthErrorCode.USER_DISABLED -> strings.errUserDisabled
            AuthErrorCode.EMAIL_ALREADY_IN_USE -> strings.errEmailInUse
            AuthErrorCode.WEAK_PASSWORD -> strings.errPasswordWeak
            AuthErrorCode.TOO_MANY_REQUESTS -> strings.errTooManyRequests
            AuthErrorCode.NETWORK_ERROR -> strings.errNetwork
            AuthErrorCode.PROVIDER_NOT_CONFIGURED -> strings.errProviderNotConfigured
            AuthErrorCode.FACEBOOK_NOT_CONFIGURED -> strings.errFacebookNotConfigured
            AuthErrorCode.CANCELLED -> ""
            AuthErrorCode.UNKNOWN -> rawMessage?.takeIf { it.isNotBlank() } ?: strings.errNetwork
        }
    }
}
