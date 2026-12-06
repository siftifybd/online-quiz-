package com.example.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.graphicsLayer
import com.example.core.localization.AppLanguage
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.strings
import com.example.core.theme.AcademicDisplayFont
import com.example.core.theme.LocalReduceMotion
import com.example.data.model.BannerItem
import com.example.data.model.LoginSliderSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class SocialBrand { GOOGLE, FACEBOOK, GITHUB }

object AuthPalette {
    val DeepNavy = Color(0xFF0A0A33)
    val MidnightPurple = Color(0xFF1D1357)
    val RoyalViolet = Color(0xFF4223A2)
    val BrightViolet = Color(0xFF6A31D6)
    val ElectricBlue = Color(0xFF1951C8)
    val GoldAccent = Color(0xFFFFD147)

    val BtnBlueStart = Color(0xFF0A66FF)
    val BtnPurpleEnd = Color(0xFF9326FF)
    val FbBlueStart = Color(0xFF0A69F4)
    val FbVioletEnd = Color(0xFF7D2AF7)

    val SheetWhite = Color(0xFFFFFFFF)
    val InputFill = Color(0xFFF3F4FA)
    val InputBorder = Color(0xFFE4E6F3)
    val InputFocusBorder = Color(0xFF6D28D9)
    val InputErrorBorder = Color(0xFFDC2626)
    val InputIconNavy = Color(0xFF282B76)
    val TitleNavy = Color(0xFF1A1E46)
    val SubtitleDark = Color(0xFF2D3150)
    val MutedPlaceholder = Color(0xFF7A7E99)
    val LinkPurple = Color(0xFF7A2CF3)
    val DividerGray = Color(0xFFE0E2EE)
    val ErrorBg = Color(0xFFFEF2F2)
    val ErrorText = Color(0xFFB91C1C)
    val SuccessBg = Color(0xFFECFDF5)
    val SuccessText = Color(0xFF065F46)

    val WaveLavender = Color(0xFF7B4DFF)
    val WaveBlue = Color(0xFF3E68FF)
    val WaveSoft = Color(0xFFB8A2FF)
}

@Composable
fun AuthLanguageTopToggle(
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    darkHeader: Boolean = true,
    testTagPrefix: String = "auth"
) {
    val currentLang = LocalAppLanguage.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LanguageChipPill(
            label = "বাংলা",
            showGlobe = true,
            showDropdown = true,
            selected = currentLang == AppLanguage.BANGLA,
            darkHeader = darkHeader,
            onClick = { onSelectLanguage(AppLanguage.BANGLA) },
            modifier = Modifier.testTag("${testTagPrefix}_lang_bn")
        )
        LanguageChipPill(
            label = "English",
            showGlobe = false,
            showDropdown = false,
            selected = currentLang == AppLanguage.ENGLISH,
            darkHeader = darkHeader,
            onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
            modifier = Modifier.testTag("${testTagPrefix}_lang_en")
        )
    }
}

@Composable
fun SingleLanguagePillSelector(
    onToggleLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "register_language_toggle"
) {
    val currentLang = LocalAppLanguage.current
    Surface(
        onClick = {
            onToggleLanguage(
                if (currentLang == AppLanguage.ENGLISH) AppLanguage.BANGLA else AppLanguage.ENGLISH
            )
        },
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = AuthPalette.InputIconNavy,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = currentLang.nativeLabel,
                fontFamily = AcademicDisplayFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = AuthPalette.TitleNavy
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = AuthPalette.TitleNavy,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun LanguageChipPill(
    label: String,
    showGlobe: Boolean,
    showDropdown: Boolean,
    selected: Boolean,
    darkHeader: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            selected && darkHeader -> Color.White.copy(alpha = 0.22f)
            !selected && darkHeader -> Color(0xFF15124A).copy(alpha = 0.65f)
            selected -> AuthPalette.LinkPurple.copy(alpha = 0.14f)
            else -> Color.White
        },
        animationSpec = tween(200),
        label = "langBg"
    )
    val borderColor = if (selected) {
        if (darkHeader) Color.White.copy(alpha = 0.72f) else AuthPalette.LinkPurple
    } else {
        if (darkHeader) Color.White.copy(alpha = 0.32f) else AuthPalette.InputBorder
    }
    val textColor = if (darkHeader) Color.White else AuthPalette.TitleNavy

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showGlobe) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                fontFamily = AcademicDisplayFont,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp,
                color = textColor
            )
            if (showDropdown) {
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun AuthGoogleIcon(modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.2f
        val inset = strokeWidth / 2f
        val arcSize = Size(w - strokeWidth, h - strokeWidth)
        val topLeft = Offset(inset, inset)

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -155f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 40f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(w * 0.50f, h * 0.50f),
            end = Offset(w * 0.92f, h * 0.50f),
            strokeWidth = strokeWidth * 0.95f,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
fun AuthFacebookBadgeIcon(
    circleColor: Color,
    letterColor: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(circleColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "f",
            color = letterColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            lineHeight = 16.sp
        )
    }
}

@Composable
fun GoogleFullWidthButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "googleScale"
    )

    Surface(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFFF6F6FC),
        border = BorderStroke(1.dp, AuthPalette.InputBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .scale(scale)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = AuthPalette.InputIconNavy
                )
            } else {
                AuthGoogleIcon(Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = text,
                    fontFamily = AcademicDisplayFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = AuthPalette.TitleNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FacebookFullWidthButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "fbScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .scale(scale)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(AuthPalette.FbBlueStart, AuthPalette.FbVioletEnd)
                )
            )
            .clickable(
                enabled = enabled && !isLoading,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                AuthFacebookBadgeIcon(
                    circleColor = Color.White,
                    letterColor = AuthPalette.FbBlueStart,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = text,
                    fontFamily = AcademicDisplayFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GithubFullWidthButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF1B1F2A),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = text,
                    fontFamily = AcademicDisplayFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AuthCompactSocialButton(
    label: String,
    brand: SocialBrand,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(24.dp),
        color = if (brand == SocialBrand.GITHUB) Color(0xFF1F2430) else Color(0xFFFDFDFF),
        border = if (brand == SocialBrand.GITHUB) null else BorderStroke(1.dp, AuthPalette.InputBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .height(48.dp)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = if (brand == SocialBrand.GITHUB) Color.White else AuthPalette.InputIconNavy
                )
            } else {
                when (brand) {
                    SocialBrand.GOOGLE -> AuthGoogleIcon(Modifier.size(18.dp))
                    SocialBrand.FACEBOOK -> AuthFacebookBadgeIcon(
                        circleColor = Color(0xFF1877F2),
                        letterColor = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    SocialBrand.GITHUB -> Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    fontFamily = AcademicDisplayFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = if (brand == SocialBrand.GITHUB) Color.White else AuthPalette.TitleNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AuthHeroSlider(
    banners: List<BannerItem>,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    isRegister: Boolean = false,
    sliderSettings: LoginSliderSettings = LoginSliderSettings()
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val remoteSlides = remember(banners) { banners.take(3) }
    val pageCount = if (remoteSlides.isEmpty()) 3 else remoteSlides.size
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val cardHeight = when {
        isRegister && compact -> 114.dp
        isRegister -> 134.dp
        compact -> 144.dp
        else -> 178.dp
    }
    val intervalMs = sliderSettings.intervalSeconds.coerceIn(2, 15) * 1000L

    LaunchedEffect(
        pageCount,
        reduceMotion,
        sliderSettings.autoPlay,
        intervalMs,
        sliderSettings.infiniteLoop,
        sliderSettings.transitionEffect
    ) {
        if (pageCount > 1 && sliderSettings.autoPlay && !reduceMotion) {
            while (true) {
                delay(intervalMs)
                val current = pagerState.currentPage
                val next = if (current + 1 < pageCount) {
                    current + 1
                } else if (sliderSettings.infiniteLoop) {
                    0
                } else {
                    break
                }
                pagerState.animateScrollToPage(
                    page = next,
                    animationSpec = tween(durationMillis = if (sliderSettings.transitionEffect == "fade") 550 else 420)
                )
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.09f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = sliderSettings.swipeEnabled,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val fadeAlpha = if (sliderSettings.transitionEffect == "fade") {
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    (1f - abs(pageOffset)).coerceIn(0.1f, 1f)
                } else {
                    1f
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = fadeAlpha }
                ) {
                if (remoteSlides.isNotEmpty()) {
                    val item = remoteSlides[page]
                    val title = bilingualText(item.titleEn, item.titleBn, lang).first
                    val sub = bilingualText(item.subtitleEn, item.subtitleBn, lang).first
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (item.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.08f),
                                                AuthPalette.DeepNavy.copy(alpha = 0.82f)
                                            )
                                        )
                                    )
                            )
                        } else {
                            LoginHeroIllustration(
                                illustrationHeight = cardHeight,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                AuthPalette.DeepNavy.copy(alpha = 0.65f)
                                            )
                                        )
                                    )
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = title.ifBlank { "${s.brandOnline} ${s.brandQuiz}" },
                                fontFamily = AcademicDisplayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (compact || isRegister) 17.sp else 20.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    color = Color(0xFFE6E9FF),
                                    fontSize = if (compact || isRegister) 11.5.sp else 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    when (page) {
                        0 -> if (isRegister) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AuthPalette.GoldAccent.copy(alpha = 0.20f),
                                    border = BorderStroke(1.dp, AuthPalette.GoldAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier.size(if (compact) 56.dp else 64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = AuthPalette.GoldAccent,
                                            modifier = Modifier.size(if (compact) 30.dp else 34.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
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
                                        fontSize = if (compact) 21.sp else 24.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${s.joinQuizRevolutionPrefix} ${s.joinQuizRevolutionHighlight}",
                                        color = Color(0xFFE6E9FF),
                                        fontSize = 12.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "${s.mottoLearn} • ${s.mottoPractice} • ${s.mottoEarn}",
                                            color = AuthPalette.GoldAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                LoginHeroIllustration(
                                    illustrationHeight = if (compact) 68.dp else 88.dp
                                )
                                Spacer(Modifier.height(4.dp))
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
                                    fontSize = if (compact) 21.sp else 25.sp,
                                    lineHeight = if (compact) 24.sp else 28.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(2.dp))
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
                                    fontSize = if (compact) 12.sp else 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        1 -> Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AuthPalette.GoldAccent.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, AuthPalette.GoldAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.size(if (compact || isRegister) 54.dp else 66.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = AuthPalette.GoldAccent,
                                        modifier = Modifier.size(if (compact || isRegister) 28.dp else 36.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${s.featuredQuizzes} & ${s.leaderboardTitle}",
                                    fontFamily = AcademicDisplayFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (compact || isRegister) 17.sp else 20.sp,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = s.topPerformersSubtitle,
                                    color = Color(0xFFE6E9FF),
                                    fontSize = if (compact || isRegister) 12.sp else 13.sp,
                                    lineHeight = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        else -> Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF10B981).copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, Color(0xFF6EE7B7).copy(alpha = 0.45f)),
                                modifier = Modifier.size(if (compact || isRegister) 54.dp else 66.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = Color(0xFF6EE7B7),
                                        modifier = Modifier.size(if (compact || isRegister) 28.dp else 36.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${s.navWallet} & ${s.playQuizEarnTitle}",
                                    fontFamily = AcademicDisplayFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (compact || isRegister) 17.sp else 20.sp,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "bKash • Nagad • Rocket • Upay  •  ${s.verifiedByFirebaseLabel}",
                                    color = Color(0xFFE6E9FF),
                                    fontSize = if (compact || isRegister) 12.sp else 13.sp,
                                    lineHeight = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                }
            }
        }

        if (sliderSettings.showIndicators && pageCount > 1) {
            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .width(if (selected) 22.dp else 7.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (selected) AuthPalette.GoldAccent else Color.White.copy(alpha = 0.40f))
                            .clickable(enabled = sliderSettings.swipeEnabled) {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                    )
                }
            }
        }
    }
}

@Composable
fun AuthPrimaryGradientButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "primaryBtnScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .scale(scale)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(AuthPalette.BtnBlueStart, AuthPalette.BtnPurpleEnd)
                ),
                alpha = if (enabled) 1f else 0.6f
            )
            .clickable(
                enabled = enabled && !isLoading,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = Color.White
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text,
                    fontFamily = AcademicDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White
                )
                Spacer(Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AuthPillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    fieldTestTag: String? = null,
    errorText: String? = null,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    passwordToggleTag: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true
) {
    val s = strings()
    val borderColor = when {
        errorText != null -> AuthPalette.InputErrorBorder
        else -> AuthPalette.InputBorder
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AuthPalette.InputFill,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = if (isPassword) 4.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = AuthPalette.InputIconNavy,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = AuthPalette.MutedPlaceholder,
                            fontSize = 14.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                            fontSize = 15.sp,
                            color = AuthPalette.TitleNavy
                        ),
                        cursorBrush = SolidColor(AuthPalette.LinkPurple),
                        visualTransformation = if (isPassword && !passwordVisible) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .let { mod -> if (fieldTestTag != null) mod.testTag(fieldTestTag) else mod }
                    )
                }
                if (isPassword && onTogglePasswordVisibility != null) {
                    IconButton(
                        onClick = onTogglePasswordVisibility,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .let { mod ->
                                if (passwordToggleTag != null) mod.testTag(passwordToggleTag) else mod
                            }
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (passwordVisible) s.hidePasswordDesc else s.showPasswordDesc,
                            tint = AuthPalette.TitleNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = errorText != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = errorText.orEmpty(),
                color = AuthPalette.ErrorText,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 14.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun AuthOrDivider(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = AuthPalette.DividerGray
        )
        Text(
            text = text,
            fontFamily = AcademicDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            color = AuthPalette.SubtitleDark,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = AuthPalette.DividerGray
        )
    }
}

@Composable
fun AuthStatusBanner(
    errorMessage: String?,
    successMessage: String? = null,
    modifier: Modifier = Modifier
) {
    val activeText = errorMessage ?: successMessage
    val isError = errorMessage != null
    AnimatedVisibility(visible = !activeText.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
        Surface(
            color = if (isError) AuthPalette.ErrorBg else AuthPalette.SuccessBg,
            border = BorderStroke(
                1.dp,
                if (isError) AuthPalette.ErrorText.copy(alpha = 0.25f) else AuthPalette.SuccessText.copy(alpha = 0.25f)
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = activeText.orEmpty(),
                color = if (isError) AuthPalette.ErrorText else AuthPalette.SuccessText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun AuthBottomWaveDecoration(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        val w = size.width
        val h = size.height

        // Soft lavender wave
        val path1 = Path().apply {
            moveTo(0f, h * 0.45f)
            cubicTo(w * 0.24f, h * 0.05f, w * 0.48f, h * 0.85f, w * 0.78f, h * 0.28f)
            quadraticTo(w * 0.90f, h * 0.08f, w, h * 0.35f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = path1,
            brush = Brush.horizontalGradient(
                listOf(
                    AuthPalette.WaveSoft.copy(alpha = 0.55f),
                    AuthPalette.WaveLavender.copy(alpha = 0.65f),
                    AuthPalette.WaveBlue.copy(alpha = 0.50f)
                )
            )
        )

        // Foreground vibrant violet-blue wave
        val path2 = Path().apply {
            moveTo(0f, h * 0.68f)
            cubicTo(w * 0.25f, h * 0.95f, w * 0.58f, h * 0.18f, w, h * 0.62f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = path2,
            brush = Brush.horizontalGradient(
                listOf(
                    AuthPalette.BtnBlueStart.copy(alpha = 0.75f),
                    AuthPalette.BtnPurpleEnd.copy(alpha = 0.80f),
                    AuthPalette.RoyalViolet.copy(alpha = 0.85f)
                )
            )
        )
    }
}

@Composable
fun PasswordStrengthMeter(
    strength: PasswordStrength,
    modifier: Modifier = Modifier
) {
    val s = strings()
    if (strength == PasswordStrength.EMPTY) return
    val (fraction, color, label) = when (strength) {
        PasswordStrength.WEAK -> Triple(0.33f, Color(0xFFEF4444), s.passwordStrengthWeak)
        PasswordStrength.MEDIUM -> Triple(0.68f, Color(0xFFF59E0B), s.passwordStrengthMedium)
        PasswordStrength.STRONG -> Triple(1.0f, Color(0xFF10B981), s.passwordStrengthStrong)
        PasswordStrength.EMPTY -> Triple(0f, Color.Transparent, "")
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(AuthPalette.InputBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}
