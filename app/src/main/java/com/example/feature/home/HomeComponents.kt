package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.common.StatusBadge
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.formatBdtPrice
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.core.theme.LocalReduceMotion
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.BannerItem
import com.example.data.model.QuizSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class HomeFallbackSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val colors: List<Color>,
    val action: () -> Unit
)

@Composable
internal fun HomeHeroSlider(
    banners: List<BannerItem>,
    onOpenExplore: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    modifier: Modifier = Modifier,
    sliderHeight: Dp = 132.dp,
    compact: Boolean = true
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()

    val fallbackSlides = listOf(
        HomeFallbackSlide(
            badge = s.playQuizLabel,
            title = s.tagline,
            subtitle = s.featuredQuizzes,
            icon = Icons.Rounded.PlayCircleFilled,
            colors = listOf(Color(0xFF1E1B5E), Color(0xFF4F2CD9), Color(0xFF2563EB)),
            action = onOpenExplore
        ),
        HomeFallbackSlide(
            badge = s.navWallet,
            title = s.playQuizEarnTitle,
            subtitle = "bKash • Nagad • Rocket • Upay",
            icon = Icons.Rounded.AccountBalanceWallet,
            colors = listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF0D9488)),
            action = onOpenWallet
        ),
        HomeFallbackSlide(
            badge = s.leaderboardTitle,
            title = s.topPerformersSubtitle,
            subtitle = s.navResults,
            icon = Icons.Rounded.EmojiEvents,
            colors = listOf(Color(0xFF312E81), Color(0xFF7C3AED), Color(0xFFDB2777)),
            action = onOpenLeaderboard
        )
    )

    val pageCount = if (banners.isNotEmpty()) banners.size else fallbackSlides.size
    val pagerState = rememberPagerState(pageCount = { pageCount })

    LaunchedEffect(pageCount, reduceMotion) {
        if (pageCount > 1 && !reduceMotion) {
            while (true) {
                delay(4500L)
                val next = (pagerState.currentPage + 1) % pageCount
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_hero_slider"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            if (banners.isNotEmpty()) {
                val banner = banners[page]
                val (title, _) = bilingualText(banner.titleEn, banner.titleBn, lang)
                val (subtitle, _) = bilingualText(banner.subtitleEn, banner.subtitleBn, lang)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(sliderHeight)
                        .clickable(onClick = onOpenExplore)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (banner.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = banner.imageUrl,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_banner),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x18000000), Color(0xD60A0F1F))
                                    )
                                )
                                .padding(18.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFE2E8F0),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val slide = fallbackSlides[page]
                Card(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(sliderHeight)
                        .clickable(onClick = slide.action)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(slide.colors))
                            .padding(if (compact) 14.dp else 18.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .align(Alignment.CenterStart),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.20f)
                            ) {
                                Text(
                                    text = slide.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = slide.title,
                                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .size(if (compact) 48.dp else 64.dp)
                                .align(Alignment.CenterEnd)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = slide.icon,
                                    contentDescription = slide.badge,
                                    tint = Color.White,
                                    modifier = Modifier.size(if (compact) 26.dp else 34.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pageCount > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .width(if (selected) 22.dp else 7.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                            .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeActionTileCard(
    icon: ImageVector,
    label: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 11.dp else 14.dp, vertical = if (compact) 9.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = contentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(if (compact) 34.dp else 40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun QuizSheetCard(
    sheet: QuizSheet,
    isUnlocked: Boolean = false,
    onClick: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val (title, fallback) = bilingualText(sheet.titleEn, sheet.titleBn, lang)
    val (desc, _) = bilingualText(sheet.descriptionEn, sheet.descriptionBn, lang)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("quiz_sheet_card_${sheet.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(
                        label = sheet.status.uppercase(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (sheet.accessType == "paid_pack") {
                        StatusBadge(
                            label = if (isUnlocked) s.unlockedBadge else formatBdtPrice(sheet.priceBdt, lang),
                            containerColor = if (isUnlocked) QuizSemanticColors.Correct.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (isUnlocked) QuizSemanticColors.Correct
                            else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (sheet.rewardBdt > 0.0) {
                        StatusBadge(
                            label = "${s.rewardPrizeLabel} ${formatBdtPrice(sheet.rewardBdt, lang)}",
                            containerColor = QuizSemanticColors.Correct.copy(alpha = 0.16f),
                            contentColor = QuizSemanticColors.Correct
                        )
                    }
                }
                Text(
                    text = "#${sheet.sheetCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            if (fallback != null) {
                Text(fallback, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (desc.isNotBlank()) {
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatNumberForLanguage(sheet.questionCount, lang)} ${s.questionsLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${formatNumberForLanguage(sheet.durationSeconds / 60, lang)}m",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val accessLabel = when {
                    sheet.accessType == "free" -> s.filterFree
                    isUnlocked -> s.unlockedBadge
                    sheet.accessType == "paid_pack" -> "${s.paidPackLabel} • ${formatBdtPrice(sheet.priceBdt, lang)}"
                    else -> s.filterApproved
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isUnlocked && sheet.accessType != "free") {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(14.dp), tint = QuizSemanticColors.Correct)
                    }
                    Text(
                        text = accessLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUnlocked && sheet.accessType != "free") QuizSemanticColors.Correct else MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
}
