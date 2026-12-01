package com.example.feature.auth

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.core.localization.AppLanguage
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.core.theme.AcademicDisplayFont
import com.example.core.theme.LocalReduceMotion
import kotlinx.coroutines.delay

@Composable
fun SplashGateScreen(
    onFinished: () -> Unit
) {
    val s = strings()
    val reduceMotion = LocalReduceMotion.current
    val scale = remember { Animatable(if (reduceMotion) 1f else 0.82f) }
    val alpha = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            scale.animateTo(1f, tween(420))
            alpha.animateTo(1f, tween(320))
            delay(550)
        } else {
            delay(180)
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        AuthPalette.DeepNavy,
                        AuthPalette.MidnightPurple,
                        AuthPalette.RoyalViolet
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
                .padding(24.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.size(116.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(72.dp)) {
                        val w = size.width
                        val h = size.height
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(
                                    AuthPalette.GoldAccent.copy(alpha = 0.34f),
                                    Color.Transparent
                                )
                            ),
                            radius = w * 0.45f,
                            center = Offset(w * 0.5f, h * 0.28f)
                        )
                        val leftPage = Path().apply {
                            moveTo(w * 0.5f, h * 0.80f)
                            lineTo(w * 0.14f, h * 0.72f)
                            lineTo(w * 0.14f, h * 0.44f)
                            quadraticTo(w * 0.32f, h * 0.38f, w * 0.5f, h * 0.48f)
                            close()
                        }
                        val rightPage = Path().apply {
                            moveTo(w * 0.5f, h * 0.80f)
                            lineTo(w * 0.86f, h * 0.72f)
                            lineTo(w * 0.86f, h * 0.44f)
                            quadraticTo(w * 0.68f, h * 0.38f, w * 0.5f, h * 0.48f)
                            close()
                        }
                        drawPath(leftPage, color = Color.White.copy(alpha = 0.94f))
                        drawPath(rightPage, color = Color(0xFFE0E7FF))
                        drawPath(
                            leftPage,
                            color = AuthPalette.DeepNavy,
                            style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            rightPage,
                            color = AuthPalette.DeepNavy,
                            style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        val qPath = Path().apply {
                            moveTo(w * 0.42f, h * 0.22f)
                            cubicTo(w * 0.42f, h * 0.08f, w * 0.60f, h * 0.08f, w * 0.58f, h * 0.22f)
                            cubicTo(w * 0.57f, h * 0.28f, w * 0.50f, h * 0.29f, w * 0.50f, h * 0.35f)
                        }
                        drawPath(
                            qPath,
                            color = AuthPalette.GoldAccent,
                            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawCircle(
                            color = AuthPalette.GoldAccent,
                            radius = 3.8f,
                            center = Offset(w * 0.50f, h * 0.42f)
                        )
                    }
                }
            }
            Text(
                text = s.appName,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = s.tagline,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFE0E4FF),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    onSelectLanguage: (AppLanguage) -> Unit,
    onContinue: () -> Unit
) {
    val s = strings()
    val currentLang = LocalAppLanguage.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_onboarding_study),
                    contentDescription = s.welcomeTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(MaterialTheme.shapes.large),
                    contentScale = ContentScale.Crop
                )

                Text(
                    text = s.welcomeTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = s.welcomeSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = s.chooseLanguage,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = currentLang == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    label = { Text(lang.nativeLabel) },
                                    leadingIcon = {
                                        if (currentLang == lang) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("lang_chip_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = s.educationalComplianceNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("onboarding_continue_button")
                ) {
                    Text(s.continueBtn)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
fun VerifyEmailScreen(
    email: String,
    uiState: AuthUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onCheckVerified: () -> Unit,
    onResendVerification: () -> Unit,
    onSignOut: () -> Unit
) {
    val s = strings()
    val currentLang = LocalAppLanguage.current
    val context = LocalContext.current

    // Refresh Firebase verification state automatically when user returns from their email app
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onCheckVerified()
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(8000L)
            onCheckVerified()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthPalette.SheetWhite)
            .testTag("verify_email_screen"),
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
                .verticalScroll(rememberScrollState()),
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
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuthLanguageTopToggle(
                    onSelectLanguage = onSelectLanguage,
                    darkHeader = true,
                    testTagPrefix = "verify"
                )
                Spacer(Modifier.height(22.dp))
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.size(88.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MarkEmailRead,
                            contentDescription = null,
                            tint = AuthPalette.GoldAccent,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = s.verifyEmailTitle,
                    fontFamily = AcademicDisplayFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 25.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${s.verifyEmailBody}\n$email",
                    color = Color(0xFFE6E9FF),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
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
                            .padding(horizontal = 24.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!uiState.verificationFeedback.isNullOrBlank()) {
                            AuthStatusBanner(
                                errorMessage = null,
                                successMessage = uiState.verificationFeedback
                            )
                        }

                        AuthPrimaryGradientButton(
                            text = s.iHaveVerified,
                            isLoading = uiState.isCheckingVerification,
                            enabled = !uiState.isCheckingVerification,
                            onClick = onCheckVerified,
                            modifier = Modifier.testTag("verify_check_button")
                        )

                        OutlinedButton(
                            onClick = onResendVerification,
                            enabled = uiState.verificationCooldownSeconds == 0,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("verify_resend_button")
                        ) {
                            val label = if (uiState.verificationCooldownSeconds > 0) {
                                "${s.resendVerification} (${formatNumberForLanguage(uiState.verificationCooldownSeconds, currentLang)}s)"
                            } else {
                                s.resendVerification
                            }
                            Text(label, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_EMAIL)
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("verify_open_email_button")
                        ) {
                            Text(s.openEmailApp, fontWeight = FontWeight.SemiBold)
                        }

                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("verify_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.changeEmailSignOut, color = AuthPalette.LinkPurple, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    AuthBottomWaveDecoration(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    )
                }
            }
        }
    }
}

@Composable
fun AccountBlockedScreen(onSignOut: () -> Unit) {
    val s = strings()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Block,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(64.dp)
            )
            Text(s.accountBlockedTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(
                text = s.accountBlockedBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("blocked_sign_out_button")
            ) {
                Text(s.signOutBtn)
            }
        }
    }
}
