package com.example.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.dismissFocusAndTextToolbar
import com.example.core.localization.AppLanguage
import com.example.core.localization.strings
import com.example.core.theme.AcademicDisplayFont
import com.example.data.model.BannerItem
import com.example.data.model.LoginSliderSettings

@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onRememberMeChanged: (Boolean) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onLoginClick: () -> Unit,
    onGoogleClick: () -> Unit,
    onFacebookClick: () -> Unit,
    onGithubClick: () -> Unit = {},
    authBanners: List<BannerItem> = emptyList(),
    loginSliderSettings: LoginSliderSettings = LoginSliderSettings(),
    onNavigateToRegister: () -> Unit
) {
    val s = strings()
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val scrollState = rememberScrollState()

    LaunchedEffect(uiState.bannerError, uiState.bannerIsForEmailForm) {
        if (!uiState.bannerError.isNullOrBlank()) {
            if (uiState.bannerIsForEmailForm) {
                scrollState.animateScrollTo(scrollState.maxValue)
            } else {
                scrollState.animateScrollTo(0)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        AuthPalette.DeepNavy,
                        AuthPalette.MidnightPurple,
                        AuthPalette.RoyalViolet,
                        AuthPalette.ElectricBlue
                    )
                )
            )
            .testTag("login_screen")
    ) {
        val isCompactHeight = maxHeight < 680.dp

        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // LOCKED HEADER & SLIDER SECTION (stays pinned at the top while form scrolls)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(
                        horizontal = 20.dp,
                        vertical = if (isCompactHeight) 6.dp else 10.dp
                    )
                    .testTag("login_locked_header"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuthLanguageTopToggle(
                    onSelectLanguage = onSelectLanguage,
                    darkHeader = true,
                    testTagPrefix = "login"
                )

                if (loginSliderSettings.enabled && loginSliderSettings.showOnLogin) {
                    Spacer(Modifier.height(if (isCompactHeight) 6.dp else 8.dp))

                    AuthHeroSlider(
                        banners = authBanners,
                        compact = isCompactHeight,
                        isRegister = false,
                        sliderSettings = loginSliderSettings,
                        modifier = Modifier.testTag("auth_hero_slider")
                    )
                }
            }

            // INDEPENDENTLY SCROLLABLE PREMIUM FORM SHEET
            Surface(
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = AuthPalette.SheetWhite,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .imePadding()
                        .testTag("login_form_scroll"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp, bottom = 2.dp)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(AuthPalette.InputBorder)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = s.signInTitle,
                                fontFamily = AcademicDisplayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isCompactHeight) 18.sp else 20.sp,
                                color = AuthPalette.TitleNavy,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = s.loginHeroSubtitle,
                                fontSize = 12.5.sp,
                                color = AuthPalette.MutedPlaceholder,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (!uiState.bannerIsForEmailForm) {
                            AuthStatusBanner(
                                errorMessage = uiState.bannerError,
                                successMessage = uiState.bannerSuccess
                            )
                        }

                        GoogleFullWidthButton(
                            text = s.continueWithGoogle,
                            isLoading = uiState.activeProvider == ActiveAuthProvider.GOOGLE,
                            enabled = !uiState.isSubmitting,
                            onClick = {
                                dismissFocusAndTextToolbar(focusManager, textToolbar)
                                onGoogleClick()
                            },
                            modifier = Modifier.testTag("login_google_button")
                        )

                        FacebookFullWidthButton(
                            text = s.continueWithFacebook,
                            isLoading = uiState.activeProvider == ActiveAuthProvider.FACEBOOK,
                            enabled = !uiState.isSubmitting,
                            onClick = {
                                dismissFocusAndTextToolbar(focusManager, textToolbar)
                                onFacebookClick()
                            },
                            modifier = Modifier.testTag("login_facebook_button")
                        )

                        GithubFullWidthButton(
                            text = s.continueWithGithub,
                            isLoading = uiState.activeProvider == ActiveAuthProvider.GITHUB,
                            enabled = !uiState.isSubmitting,
                            onClick = {
                                dismissFocusAndTextToolbar(focusManager, textToolbar)
                                onGithubClick()
                            },
                            modifier = Modifier.testTag("login_github_button")
                        )

                        AuthOrDivider(text = s.orDivider)

                        AuthPillTextField(
                            value = uiState.loginEmail,
                            onValueChange = onEmailChanged,
                            placeholder = s.emailAddressHint,
                            leadingIcon = Icons.Rounded.Email,
                            fieldTestTag = "login_email_field",
                            errorText = AuthViewModel.validationErrorMessage(uiState.loginEmailError, s),
                            enabled = !uiState.isSubmitting,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("login_email_input")
                        )

                        AuthPillTextField(
                            value = uiState.loginPassword,
                            onValueChange = onPasswordChanged,
                            placeholder = s.passwordHint,
                            leadingIcon = Icons.Rounded.Lock,
                            fieldTestTag = "login_password_field",
                            errorText = AuthViewModel.validationErrorMessage(uiState.loginPasswordError, s),
                            isPassword = true,
                            passwordVisible = uiState.loginPasswordVisible,
                            onTogglePasswordVisibility = onTogglePasswordVisibility,
                            passwordToggleTag = "login_password_toggle",
                            enabled = !uiState.isSubmitting,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    dismissFocusAndTextToolbar(focusManager, textToolbar)
                                    onLoginClick()
                                }
                            ),
                            modifier = Modifier.testTag("login_password_input")
                        )

                        // Remember Me & Forgot Password Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !uiState.isSubmitting) {
                                        onRememberMeChanged(!uiState.rememberMe)
                                    }
                                    .padding(end = 6.dp)
                                    .testTag("login_remember_me")
                            ) {
                                Checkbox(
                                    checked = uiState.rememberMe,
                                    onCheckedChange = onRememberMeChanged,
                                    enabled = !uiState.isSubmitting,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = AuthPalette.LinkPurple,
                                        uncheckedColor = AuthPalette.MutedPlaceholder,
                                        checkmarkColor = Color.White
                                    ),
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = s.rememberMe,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AuthPalette.TitleNavy
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(
                                        enabled = !uiState.isSubmitting,
                                        role = Role.Button,
                                        onClick = {
                                            dismissFocusAndTextToolbar(focusManager, textToolbar)
                                            onForgotPasswordClick()
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("login_forgot_password_link"),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = s.forgotPasswordLink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AuthPalette.LinkPurple
                                )
                            }
                        }

                        if (uiState.bannerIsForEmailForm) {
                            AuthStatusBanner(
                                errorMessage = uiState.bannerError,
                                successMessage = uiState.bannerSuccess,
                                modifier = Modifier.testTag("login_email_error_banner")
                            )
                        }

                        AuthPrimaryGradientButton(
                            text = s.loginButton,
                            isLoading = uiState.activeProvider == ActiveAuthProvider.EMAIL_LOGIN,
                            enabled = !uiState.isSubmitting,
                            onClick = {
                                dismissFocusAndTextToolbar(focusManager, textToolbar)
                                onLoginClick()
                            },
                            modifier = Modifier.testTag("login_submit_button")
                        )

                        // Footer: Don't have an account? Register Now
                        Row(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .minimumInteractiveComponentSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.dontHaveAccount,
                                fontSize = 13.5.sp,
                                color = AuthPalette.SubtitleDark
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = s.registerNowLink,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AuthPalette.LinkPurple,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(
                                        enabled = !uiState.isSubmitting,
                                        role = Role.Button,
                                        onClick = {
                                            dismissFocusAndTextToolbar(focusManager, textToolbar)
                                            onNavigateToRegister()
                                        }
                                    )
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("login_register_link")
                            )
                        }
                    }

                    AuthBottomWaveDecoration(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    )
                }
            }
        }
    }
}
