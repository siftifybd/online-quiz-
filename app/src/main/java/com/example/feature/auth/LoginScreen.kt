package com.example.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.AppLanguage
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.strings
import com.example.core.theme.AcademicDisplayFont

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
    onNavigateToRegister: () -> Unit
) {
    val s = strings()
    val currentLang = LocalAppLanguage.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthPalette.SheetWhite)
            .testTag("login_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        // Upper cosmic purple/blue hero backdrop extending seamlessly behind status bar and rounded top corners
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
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
        )
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Header Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuthLanguageTopToggle(
                    onSelectLanguage = onSelectLanguage,
                    darkHeader = true,
                    testTagPrefix = "login"
                )

                Spacer(Modifier.height(4.dp))

                LoginHeroIllustration()

                Spacer(Modifier.height(4.dp))

                // "Online Quiz" Two-Tone Branding
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                            append(s.brandOnline)
                            append(" ")
                        }
                        withStyle(SpanStyle(color = AuthPalette.GoldAccent, fontWeight = FontWeight.ExtraBold)) {
                            append(s.brandQuiz)
                        }
                    },
                    fontFamily = AcademicDisplayFont,
                    fontSize = 31.sp,
                    lineHeight = 36.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                // "Learn • Practice • Earn"
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold)) {
                            append(s.mottoLearn)
                            append("  •  ")
                        }
                        withStyle(SpanStyle(color = AuthPalette.GoldAccent, fontWeight = FontWeight.Bold)) {
                            append(s.mottoPractice)
                        }
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold)) {
                            append("  •  ")
                            append(s.mottoEarn)
                        }
                    },
                    fontFamily = AcademicDisplayFont,
                    fontSize = 14.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = s.loginHeroSubtitle,
                    color = Color(0xFFE6E9FF),
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(Modifier.height(6.dp))

                // 3-dot indicator matching reference mockup
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.40f))
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.40f))
                    )
                }

                Spacer(Modifier.height(6.dp))
            }

            // Rounded White Form Container + Bottom Wave Decoration
            Surface(
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = AuthPalette.SheetWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AuthStatusBanner(
                            errorMessage = uiState.bannerError,
                            successMessage = uiState.bannerSuccess
                        )

                        GoogleFullWidthButton(
                            text = s.continueWithGoogle,
                            isLoading = uiState.activeProvider == ActiveAuthProvider.GOOGLE,
                            enabled = !uiState.isSubmitting,
                            onClick = onGoogleClick,
                            modifier = Modifier.testTag("login_google_button")
                        )

                        FacebookFullWidthButton(
                            text = s.continueWithFacebook,
                            isLoading = uiState.activeProvider == ActiveAuthProvider.FACEBOOK,
                            enabled = !uiState.isSubmitting,
                            onClick = onFacebookClick,
                            modifier = Modifier.testTag("login_facebook_button")
                        )

                        AuthOrDivider(text = s.orDivider)

                        AuthPillTextField(
                            value = uiState.loginEmail,
                            onValueChange = onEmailChanged,
                            placeholder = s.emailAddressHint,
                            leadingIcon = Icons.Rounded.Email,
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
                                    focusManager.clearFocus()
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
                                        onClick = onForgotPasswordClick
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

                        AuthPrimaryGradientButton(
                            text = s.loginButton,
                            isLoading = uiState.activeProvider == ActiveAuthProvider.EMAIL_LOGIN,
                            enabled = !uiState.isSubmitting,
                            onClick = {
                                focusManager.clearFocus()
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
                                        onClick = onNavigateToRegister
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
