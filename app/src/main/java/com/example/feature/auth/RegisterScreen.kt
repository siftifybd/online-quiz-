package com.example.feature.auth

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.dismissFocusAndTextToolbar
import com.example.core.localization.AppLanguage
import com.example.core.localization.strings
import com.example.core.theme.AcademicDisplayFont
import com.example.data.model.BannerItem
import com.example.data.model.LoginSliderSettings

@Composable
fun RegisterScreen(
    uiState: AuthUiState,
    authBanners: List<BannerItem> = emptyList(),
    loginSliderSettings: LoginSliderSettings = LoginSliderSettings(),
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onNameChanged: (String) -> Unit,
    onEmailChanged: (String) -> Unit,
    onPhoneChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onConfirmPasswordChanged: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmPasswordVisibility: () -> Unit,
    onTermsChanged: (Boolean) -> Unit,
    onRegisterClick: () -> Unit,
    onGoogleClick: () -> Unit,
    onFacebookClick: () -> Unit,
    onGithubClick: () -> Unit = {},
    onNavigateToLogin: () -> Unit,
    requirePhone: Boolean = false
) {
    val s = strings()
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val scrollState = rememberScrollState()
    var legalDialogTitle by remember { mutableStateOf<String?>(null) }
    var legalDialogBody by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.bannerError) {
        if (!uiState.bannerError.isNullOrBlank()) {
            scrollState.animateScrollTo(0)
        }
    }

    BackHandler {
        dismissFocusAndTextToolbar(focusManager, textToolbar)
        onBack()
    }

    if (legalDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { legalDialogTitle = null },
            title = { Text(legalDialogTitle.orEmpty(), fontWeight = FontWeight.Bold) },
            text = { Text(legalDialogBody.orEmpty(), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { legalDialogTitle = null }) {
                    Text(s.confirm)
                }
            }
        )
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
            .testTag("register_screen")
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
                    .testTag("register_locked_header"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(40.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("register_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = s.backButtonDesc,
                                tint = AuthPalette.TitleNavy,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    SingleLanguagePillSelector(
                        onToggleLanguage = onSelectLanguage,
                        testTag = "register_language_toggle"
                    )
                }

                if (loginSliderSettings.enabled && loginSliderSettings.showOnRegister) {
                    Spacer(Modifier.height(if (isCompactHeight) 6.dp else 8.dp))

                    AuthHeroSlider(
                        banners = authBanners,
                        compact = isCompactHeight,
                        isRegister = true,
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
                        .testTag("register_form_scroll"),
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
                // "Create Account" Two-Tone Heading
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = AuthPalette.TitleNavy, fontWeight = FontWeight.ExtraBold)) {
                            append(s.createAccountPrefix)
                            append(" ")
                        }
                        withStyle(SpanStyle(color = AuthPalette.RoyalViolet, fontWeight = FontWeight.ExtraBold)) {
                            append(s.createAccountSuffix)
                        }
                    },
                    fontFamily = AcademicDisplayFont,
                    fontSize = 27.sp,
                    lineHeight = 32.sp,
                    textAlign = TextAlign.Center
                )

                // "Join the Quiz Revolution!"
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = AuthPalette.SubtitleDark, fontWeight = FontWeight.Medium)) {
                            append(s.joinQuizRevolutionPrefix)
                            append(" ")
                        }
                        withStyle(SpanStyle(color = AuthPalette.LinkPurple, fontWeight = FontWeight.Bold)) {
                            append(s.joinQuizRevolutionHighlight)
                        }
                    },
                    fontFamily = AcademicDisplayFont,
                    fontSize = 14.5.sp,
                    textAlign = TextAlign.Center
                )

                AuthStatusBanner(
                    errorMessage = uiState.bannerError,
                    successMessage = uiState.bannerSuccess
                )

                AuthPillTextField(
                    value = uiState.regFullName,
                    onValueChange = onNameChanged,
                    placeholder = s.fullNameHint,
                    leadingIcon = Icons.Rounded.Person,
                    errorText = AuthViewModel.validationErrorMessage(uiState.regNameError, s),
                    enabled = !uiState.isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.testTag("register_name_input")
                )

                AuthPillTextField(
                    value = uiState.regEmail,
                    onValueChange = onEmailChanged,
                    placeholder = s.emailAddressHint,
                    leadingIcon = Icons.Rounded.Email,
                    errorText = AuthViewModel.validationErrorMessage(uiState.regEmailError, s),
                    enabled = !uiState.isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.testTag("register_email_input")
                )

                AuthPillTextField(
                    value = uiState.regPhone,
                    onValueChange = onPhoneChanged,
                    placeholder = if (requirePhone) "${s.phoneOptionalHint.substringBefore("(").trim()} *" else s.phoneOptionalHint,
                    leadingIcon = Icons.Rounded.Phone,
                    errorText = AuthViewModel.validationErrorMessage(uiState.regPhoneError, s),
                    enabled = !uiState.isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.testTag("register_phone_input")
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    AuthPillTextField(
                        value = uiState.regPassword,
                        onValueChange = onPasswordChanged,
                        placeholder = s.passwordHint,
                        leadingIcon = Icons.Rounded.Lock,
                        errorText = AuthViewModel.validationErrorMessage(uiState.regPasswordError, s),
                        isPassword = true,
                        passwordVisible = uiState.regPasswordVisible,
                        onTogglePasswordVisibility = onTogglePasswordVisibility,
                        passwordToggleTag = "register_password_toggle",
                        enabled = !uiState.isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.testTag("register_password_input")
                    )
                    PasswordStrengthMeter(strength = uiState.passwordStrength)
                }

                AuthPillTextField(
                    value = uiState.regConfirmPassword,
                    onValueChange = onConfirmPasswordChanged,
                    placeholder = s.confirmPasswordHint,
                    leadingIcon = Icons.Rounded.Lock,
                    errorText = AuthViewModel.validationErrorMessage(uiState.regConfirmPasswordError, s),
                    isPassword = true,
                    passwordVisible = uiState.regConfirmPasswordVisible,
                    onTogglePasswordVisibility = onToggleConfirmPasswordVisibility,
                    passwordToggleTag = "register_confirm_password_toggle",
                    enabled = !uiState.isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            dismissFocusAndTextToolbar(focusManager, textToolbar)
                            onRegisterClick()
                        }
                    ),
                    modifier = Modifier.testTag("register_confirm_password_input")
                )

                Spacer(Modifier.height(2.dp))

                AuthPrimaryGradientButton(
                    text = s.registerButton,
                    isLoading = uiState.activeProvider == ActiveAuthProvider.EMAIL_REGISTER,
                    enabled = !uiState.isSubmitting,
                    onClick = {
                        dismissFocusAndTextToolbar(focusManager, textToolbar)
                        onRegisterClick()
                    },
                    modifier = Modifier.testTag("register_submit_button")
                )

                AuthOrDivider(
                    text = s.orRegisterWith,
                    modifier = Modifier.padding(vertical = 2.dp)
                )

                // Side-by-side Google, Facebook & GitHub buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuthCompactSocialButton(
                        label = s.googleShort,
                        brand = SocialBrand.GOOGLE,
                        isLoading = uiState.activeProvider == ActiveAuthProvider.GOOGLE,
                        enabled = !uiState.isSubmitting,
                        onClick = {
                            dismissFocusAndTextToolbar(focusManager, textToolbar)
                            onGoogleClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("register_google_button")
                    )
                    AuthCompactSocialButton(
                        label = s.facebookShort,
                        brand = SocialBrand.FACEBOOK,
                        isLoading = uiState.activeProvider == ActiveAuthProvider.FACEBOOK,
                        enabled = !uiState.isSubmitting,
                        onClick = {
                            dismissFocusAndTextToolbar(focusManager, textToolbar)
                            onFacebookClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("register_facebook_button")
                    )
                    AuthCompactSocialButton(
                        label = s.githubShort,
                        brand = SocialBrand.GITHUB,
                        isLoading = uiState.activeProvider == ActiveAuthProvider.GITHUB,
                        enabled = !uiState.isSubmitting,
                        onClick = {
                            dismissFocusAndTextToolbar(focusManager, textToolbar)
                            onGithubClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("register_github_button")
                    )
                }

                // Terms & Conditions + Privacy Policy Checkbox Row
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = uiState.regTermsAccepted,
                            onCheckedChange = onTermsChanged,
                            enabled = !uiState.isSubmitting,
                            colors = CheckboxDefaults.colors(
                                checkedColor = AuthPalette.LinkPurple,
                                uncheckedColor = AuthPalette.MutedPlaceholder,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("register_terms_checkbox")
                        )
                        Spacer(Modifier.width(4.dp))
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${s.agreePrefix} ",
                                fontSize = 12.5.sp,
                                color = AuthPalette.SubtitleDark
                            )
                            Text(
                                text = s.termsAndConditions,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AuthPalette.LinkPurple,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable {
                                        legalDialogTitle = s.termsTitle
                                        legalDialogBody = s.termsDialogBody
                                    }
                                    .testTag("register_terms_link")
                            )
                            Text(
                                text = " ${s.andConjunction} ",
                                fontSize = 12.5.sp,
                                color = AuthPalette.SubtitleDark
                            )
                            Text(
                                text = s.privacyPolicyLink,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AuthPalette.LinkPurple,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable {
                                        legalDialogTitle = s.privacyTitle
                                        legalDialogBody = s.privacyDialogBody
                                    }
                                    .testTag("register_privacy_link")
                            )
                        }
                    }
                    if (uiState.regTermsError != null) {
                        Text(
                            text = AuthViewModel.validationErrorMessage(uiState.regTermsError, s).orEmpty(),
                            color = AuthPalette.ErrorText,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 14.dp, top = 2.dp)
                        )
                    }
                }

                // Footer: Already have an account? Login
                Row(
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.alreadyHaveAccount,
                        fontSize = 13.5.sp,
                        color = AuthPalette.SubtitleDark
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = s.loginLink,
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
                                    onNavigateToLogin()
                                }
                            )
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("register_login_link")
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
