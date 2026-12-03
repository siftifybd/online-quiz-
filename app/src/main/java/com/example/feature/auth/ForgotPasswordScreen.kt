package com.example.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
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

@Composable
fun ForgotPasswordScreen(
    uiState: AuthUiState,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onEmailChanged: (String) -> Unit,
    onSubmitReset: () -> Unit
) {
    val s = strings()
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current

    BackHandler {
        dismissFocusAndTextToolbar(focusManager, textToolbar)
        onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthPalette.SheetWhite)
            .testTag("forgot_password_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            AuthPalette.DeepNavy,
                            AuthPalette.MidnightPurple,
                            AuthPalette.RoyalViolet
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                AuthPalette.DeepNavy,
                                AuthPalette.MidnightPurple,
                                AuthPalette.RoyalViolet
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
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
                            .testTag("forgot_back_button")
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
                    SingleLanguagePillSelector(onToggleLanguage = onSelectLanguage)
                }

                Spacer(Modifier.height(22.dp))

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.size(86.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LockReset,
                            contentDescription = null,
                            tint = AuthPalette.GoldAccent,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = s.forgotPasswordTitle,
                    fontFamily = AcademicDisplayFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = s.forgotPasswordSubtitle,
                    color = Color(0xFFE6E9FF),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(24.dp))
            }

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
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AuthStatusBanner(
                            errorMessage = uiState.bannerError,
                            successMessage = uiState.bannerSuccess
                        )

                        AuthPillTextField(
                            value = uiState.forgotEmail,
                            onValueChange = onEmailChanged,
                            placeholder = s.emailAddressHint,
                            leadingIcon = Icons.Rounded.Email,
                            fieldTestTag = "forgot_email_field",
                            errorText = AuthViewModel.validationErrorMessage(uiState.forgotEmailError, s),
                            enabled = !uiState.isSubmitting,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    dismissFocusAndTextToolbar(focusManager, textToolbar)
                                    onSubmitReset()
                                }
                            ),
                            modifier = Modifier.testTag("forgot_email_input")
                        )

                        AuthPrimaryGradientButton(
                            text = s.sendResetLinkBtn,
                            isLoading = uiState.activeProvider == ActiveAuthProvider.PASSWORD_RESET,
                            enabled = !uiState.isSubmitting,
                            onClick = {
                                dismissFocusAndTextToolbar(focusManager, textToolbar)
                                onSubmitReset()
                            },
                            modifier = Modifier.testTag("forgot_submit_button")
                        )

                        TextButton(
                            onClick = {
                                dismissFocusAndTextToolbar(focusManager, textToolbar)
                                onBack()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("forgot_return_login_button")
                        ) {
                            Text(
                                text = s.backToLoginBtn,
                                color = AuthPalette.LinkPurple,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(36.dp))
                    AuthBottomWaveDecoration(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    )
                }
            }
        }
    }
}
