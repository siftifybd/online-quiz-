package com.example.feature.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.common.EmptyStateView
import com.example.core.common.ErrorStateCard
import com.example.core.common.SkeletonCard
import com.example.core.common.StatusBadge
import com.example.core.common.UiState
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.formatBdtPrice
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.core.theme.LocalReduceMotion
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.AppPublicConfig
import com.example.data.model.BannerItem
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.NotificationItem
import com.example.data.model.PackUnlockItem
import com.example.data.model.QuizResult
import com.example.data.model.QuizSession
import com.example.data.model.QuizSheet
import com.example.data.model.SubjectItem
import com.example.data.model.UserProfile
import kotlin.math.roundToInt

private val DEFAULT_HOME_SECTIONS = listOf(
    "hero_slider",
    "quick_actions",
    "continue_learning",
    "study_progress",
    "subjects",
    "daily_challenge",
    "upcoming_exams",
    "paid_packs",
    "featured_quizzes",
    "newly_published",
    "latest_result",
    "rewards_shortcut",
    "announcements",
    "support_footer"
)

@Composable
fun HomeScreen(
    userProfileState: UiState<UserProfile?>,
    publicConfig: AppPublicConfig?,
    banners: List<BannerItem>,
    subjectsState: UiState<List<SubjectItem>>,
    sheetsState: UiState<List<QuizSheet>>,
    resultsState: UiState<List<QuizResult>>,
    notificationsState: UiState<List<NotificationItem>>,
    announcements: List<GlobalAnnouncement>,
    activeSessions: List<QuizSession> = emptyList(),
    packUnlocks: List<PackUnlockItem> = emptyList(),
    onOpenExplore: (subjectId: String?) -> Unit,
    onOpenQuizDetail: (QuizSheet) -> Unit,
    onResumeSession: (QuizSession) -> Unit = {},
    onOpenResults: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenLeaderboard: () -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val reduceMotion = LocalReduceMotion.current
    val profile = (userProfileState as? UiState.Success)?.data
    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val sheets = (sheetsState as? UiState.Success)?.data.orEmpty()
    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val latestResult = results.firstOrNull()
    val inProgressSessions = remember(activeSessions) { activeSessions.filter { it.status == "in_progress" } }
    val unlockedSheetIds = remember(packUnlocks) { packUnlocks.filter { it.active }.map { it.sheetId }.toSet() }

    val sectionOrder = remember(publicConfig?.homeSectionOrder) {
        val configured = publicConfig?.homeSectionOrder?.filter { it in DEFAULT_HOME_SECTIONS }.orEmpty()
        if (configured.isEmpty()) DEFAULT_HOME_SECTIONS
        else configured + DEFAULT_HOME_SECTIONS.filterNot { it in configured }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Top App Bar
        item(key = "top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(44.dp)
                            .clickable(onClick = onOpenProfile)
                    ) {
                        val photo = profile?.effectivePhoto
                        if (!photo.isNullOrBlank()) {
                            AsyncImage(
                                model = photo,
                                contentDescription = profile?.effectiveName ?: s.navProfile,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Column {
                        Text(
                            text = s.greetingHello,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = profile?.effectiveName?.ifBlank { s.appName } ?: s.appName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val badgeScale = if (unreadCount > 0 && !reduceMotion) {
                    val pulse = rememberInfiniteTransition(label = "badgePulse")
                    val animated by pulse.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.15f,
                        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
                        label = "scale"
                    )
                    animated
                } else 1f

                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(modifier = Modifier.scale(badgeScale)) {
                                    Text(formatNumberForLanguage(unreadCount, lang))
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = s.notificationsTitle)
                    }
                }
            }
        }

        sectionOrder.forEach { sectionKey ->
            when (sectionKey) {
                "hero_slider" -> {
                    val sliderVisible = (publicConfig?.sliderEnabled ?: true) && banners.isNotEmpty()
                    if (sliderVisible) {
                        item(key = "hero_slider") {
                            val pagerState = rememberPagerState(pageCount = { banners.size })
                            HorizontalPager(
                                state = pagerState,
                                pageSpacing = 12.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) { page ->
                                val banner = banners[page]
                                val (title, _) = bilingualText(banner.titleEn, banner.titleBn, lang)
                                val (subtitle, _) = bilingualText(banner.subtitleEn, banner.subtitleBn, lang)
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(168.dp)
                                        .clickable { onOpenExplore(null) }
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
                                                        listOf(Color.Transparent, Color(0xCC0B1220))
                                                    )
                                                )
                                                .padding(16.dp),
                                            contentAlignment = Alignment.BottomStart
                                        ) {
                                            Column {
                                                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                                if (subtitle.isNotBlank()) {
                                                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0), maxLines = 2)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "quick_actions" -> {
                    item(key = "quick_actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                icon = Icons.Rounded.PlayArrow,
                                label = s.quickContinue,
                                modifier = Modifier.weight(1f).testTag("quick_continue"),
                                onClick = {
                                    val firstActive = inProgressSessions.firstOrNull()
                                    if (firstActive != null) onResumeSession(firstActive)
                                    else onOpenExplore(null)
                                }
                            )
                            QuickActionTile(
                                icon = Icons.Rounded.Explore,
                                label = s.quickExplore,
                                modifier = Modifier.weight(1f).testTag("quick_explore"),
                                onClick = { onOpenExplore(null) }
                            )
                            QuickActionTile(
                                icon = Icons.Rounded.EmojiEvents,
                                label = s.quickResults,
                                modifier = Modifier.weight(1f).testTag("quick_results"),
                                onClick = onOpenResults
                            )
                            QuickActionTile(
                                icon = Icons.Rounded.History,
                                label = s.quickActivity,
                                modifier = Modifier.weight(1f).testTag("quick_activity"),
                                onClick = onOpenActivity
                            )
                        }
                    }
                    if (publicConfig?.leaderboardEnabled != false && publicConfig?.showLeaderboardShortcut != false) {
                        item(key = "leaderboard_shortcut") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenLeaderboard)
                                    .testTag("home_leaderboard_shortcut"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text(s.leaderboardTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(s.topPerformersSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = s.leaderboardTitle)
                                }
                            }
                        }
                    }
                }

                "continue_learning" -> {
                    if (inProgressSessions.isNotEmpty()) {
                        item(key = "continue_learning_hdr") {
                            Text(s.continueLearningTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        items(inProgressSessions.take(3), key = { "resume_${it.id}" }) { session ->
                            val (sTitle, _) = bilingualText(session.titleEn, session.titleBn, lang)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(sTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${formatNumberForLanguage(session.acceptedCount, lang)} / ${formatNumberForLanguage(session.questionCount, lang)} ${s.questionsLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Button(onClick = { onResumeSession(session) }, modifier = Modifier.testTag("resume_session_${session.id}")) {
                                        Text(s.resumeBtn)
                                    }
                                }
                            }
                        }
                    }
                }

                "study_progress" -> {
                    if (results.isNotEmpty() || unlockedSheetIds.isNotEmpty()) {
                        item(key = "study_progress") {
                            val avgPct = if (results.isEmpty()) 0 else results.map { it.percentage }.average().roundToInt()
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text(s.streakSummaryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${s.completedExams}: ${formatNumberForLanguage(results.size, lang)} • ${s.avgScore}: ${formatNumberForLanguage(avgPct, lang)}%",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (unlockedSheetIds.isNotEmpty()) {
                                        StatusBadge(
                                            label = "${formatNumberForLanguage(unlockedSheetIds.size, lang)} ${s.unlockedBadge}",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "subjects" -> {
                    item(key = "subjects_hdr") {
                        SectionHeader(title = s.subjectsTitle, actionLabel = s.quickExplore, onAction = { onOpenExplore(null) })
                    }
                    item(key = "subjects_row") {
                        when (subjectsState) {
                            is UiState.Loading -> SkeletonCard(heightDp = 96)
                            is UiState.Error -> ErrorStateCard(subjectsState.message, onRetry = { onOpenExplore(null) })
                            is UiState.Success -> {
                                if (subjects.isEmpty()) {
                                    EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle)
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(subjects, key = { it.id }) { subject ->
                                            val (title, fallback) = bilingualText(subject.nameEn, subject.nameBn, lang)
                                            Card(
                                                modifier = Modifier
                                                    .width(150.dp)
                                                    .clickable { onOpenExplore(subject.id) }
                                                    .testTag("subject_card_${subject.id}"),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        modifier = Modifier.size(36.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                Icons.Rounded.School,
                                                                contentDescription = title,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = title,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (fallback != null) {
                                                        Text(
                                                            text = fallback,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

                "daily_challenge" -> {
                    val dailyQuiz = sheets.firstOrNull { it.dailyChallenge && it.status == "published" }
                    if (dailyQuiz != null) {
                        item(key = "daily_challenge") {
                            val (qTitle, _) = bilingualText(dailyQuiz.titleEn, dailyQuiz.titleBn, lang)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            Text(s.dailyChallenge, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                        Text(qTitle, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Button(onClick = { onOpenQuizDetail(dailyQuiz) }, modifier = Modifier.testTag("daily_challenge_btn")) {
                                        Text(s.startQuizBtn)
                                    }
                                }
                            }
                        }
                    }
                }

                "upcoming_exams" -> {
                    val upcoming = sheets.filter { it.status == "scheduled" }
                    if (upcoming.isNotEmpty()) {
                        item(key = "upcoming_hdr") {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(s.upcomingExams, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                        items(upcoming.take(3), key = { "upcoming_${it.id}" }) { sheet ->
                            QuizSheetCard(
                                sheet = sheet,
                                isUnlocked = sheet.id in unlockedSheetIds,
                                onClick = { onOpenQuizDetail(sheet) }
                            )
                        }
                    }
                }

                "paid_packs" -> {
                    val paidPacks = sheets.filter { it.accessType == "paid_pack" }
                    if (paidPacks.isNotEmpty()) {
                        item(key = "paid_packs_hdr") {
                            SectionHeader(title = s.filterPaidPacks, actionLabel = s.quickExplore, onAction = { onOpenExplore(null) })
                        }
                        items(paidPacks.take(4), key = { "paid_${it.id}" }) { sheet ->
                            QuizSheetCard(
                                sheet = sheet,
                                isUnlocked = sheet.id in unlockedSheetIds,
                                onClick = { onOpenQuizDetail(sheet) }
                            )
                        }
                    }
                }

                "featured_quizzes" -> {
                    item(key = "featured_hdr") {
                        SectionHeader(title = s.featuredQuizzes, actionLabel = s.quickExplore, onAction = { onOpenExplore(null) })
                    }
                    when (sheetsState) {
                        is UiState.Loading -> item(key = "featured_loading") { SkeletonCard(heightDp = 112) }
                        is UiState.Error -> item(key = "featured_error") { ErrorStateCard(sheetsState.message, onRetry = { onOpenExplore(null) }) }
                        is UiState.Success -> {
                            val featured = sheets.filter { it.featured }.ifEmpty { sheets.take(5) }
                            if (featured.isEmpty()) {
                                item(key = "featured_empty") {
                                    EmptyStateView(
                                        title = s.emptyTitle,
                                        subtitle = s.emptySubtitle,
                                        actionLabel = s.quickExplore,
                                        onAction = { onOpenExplore(null) }
                                    )
                                }
                            } else {
                                items(featured, key = { "featured_${it.id}" }) { sheet ->
                                    QuizSheetCard(
                                        sheet = sheet,
                                        isUnlocked = sheet.id in unlockedSheetIds,
                                        onClick = { onOpenQuizDetail(sheet) }
                                    )
                                }
                            }
                        }
                    }
                }

                "newly_published" -> {
                    val newest = sheets.filter { it.status == "published" && !it.featured }.take(3)
                    if (newest.isNotEmpty()) {
                        item(key = "newly_published_hdr") {
                            SectionHeader(title = s.newlyPublishedTitle, actionLabel = s.quickExplore, onAction = { onOpenExplore(null) })
                        }
                        items(newest, key = { "newest_${it.id}" }) { sheet ->
                            QuizSheetCard(
                                sheet = sheet,
                                isUnlocked = sheet.id in unlockedSheetIds,
                                onClick = { onOpenQuizDetail(sheet) }
                            )
                        }
                    }
                }

                "latest_result" -> {
                    if (latestResult != null) {
                        item(key = "latest_result") {
                            val (rTitle, _) = bilingualText(latestResult.titleEn, latestResult.titleBn, lang)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenResults),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(s.recentResult, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(rTitle, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${s.scoreLabel}: ${latestResult.score}/${latestResult.totalMarks} (${latestResult.percentage.roundToInt()}%)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = s.navResults)
                                }
                            }
                        }
                    }
                }

                "rewards_shortcut" -> {
                    val showWallet = publicConfig?.rewardsEnabled == true ||
                        publicConfig?.learningPointsEnabled == true ||
                        publicConfig?.showWalletShortcut == true
                    if (showWallet) {
                        item(key = "rewards_shortcut") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenWallet)
                                    .testTag("home_wallet_shortcut"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (publicConfig?.learningPointsEnabled == true) s.learningPointsTitle else s.rewardsTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(s.walletNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                "announcements" -> {
                    if (announcements.isNotEmpty()) {
                        item(key = "announcements_hdr") {
                            Text(s.announcementsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        items(announcements.take(3), key = { "notice_${it.id}" }) { notice ->
                            val (nTitle, _) = bilingualText(notice.titleEn, notice.titleBn, lang)
                            val (nBody, _) = bilingualText(notice.bodyEn, notice.bodyBn, lang)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(nTitle, style = MaterialTheme.typography.titleMedium)
                                        Text(nBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                "support_footer" -> {
                    item(key = "support_footer") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(s.needHelpTitle, style = MaterialTheme.typography.bodyMedium)
                                }
                                OutlinedButton(onClick = onOpenSupport, modifier = Modifier.testTag("home_support_button")) {
                                    Text(s.openSupport)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SectionHeader(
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
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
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
