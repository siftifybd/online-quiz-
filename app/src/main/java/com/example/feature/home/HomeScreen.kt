package com.example.feature.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil.compose.AsyncImage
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
import com.example.core.notifications.OnlineQuizMessagingService
import com.example.core.theme.LocalReduceMotion
import com.example.data.model.AppPublicConfig
import com.example.data.model.BannerItem
import com.example.data.model.BrandingConfig
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.NotificationItem
import com.example.data.model.PackUnlockItem
import com.example.data.model.QuizResult
import com.example.data.model.QuizSession
import com.example.data.model.QuizSheet
import com.example.data.model.SubjectItem
import com.example.data.model.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val DEFAULT_HOME_SECTIONS = listOf(
    "subjects",
    "continue_learning",
    "study_progress",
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

@OptIn(ExperimentalMaterial3Api::class)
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
    walletBalance: Double = 0.0,
    isAdmin: Boolean = false,
    onOpenExplore: (subjectId: String?) -> Unit,
    onOpenQuizDetail: (QuizSheet) -> Unit,
    onResumeSession: (QuizSession) -> Unit = {},
    onOpenResults: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenLeaderboard: () -> Unit = {},
    onOpenQrScanner: () -> Unit = {},
    onOpenAdminPortal: () -> Unit = {},
    onPushPermissionGranted: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    branding: BrandingConfig = BrandingConfig(),
    streakDays: Int = 0,
    onOpenMyQuizzes: () -> Unit = {},
    onOpenSavedQuestions: () -> Unit = {},
    onOpenAchievements: () -> Unit = {},
    onOpenContactUs: () -> Unit = {},
    onRefresh: () -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var pushPermGranted by remember {
        mutableStateOf(OnlineQuizMessagingService.isPushPermissionGranted(context))
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val nowGranted = OnlineQuizMessagingService.isPushPermissionGranted(context)
        if (!pushPermGranted && nowGranted) {
            onPushPermissionGranted()
        }
        pushPermGranted = nowGranted
    }
    val homePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pushPermGranted = granted || OnlineQuizMessagingService.isPushPermissionGranted(context)
        if (pushPermGranted) {
            onPushPermissionGranted()
        }
    }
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isCompactHeight = maxHeight < 640.dp
        val headerSpacing = if (isCompactHeight) 6.dp else 8.dp
        val heroHeight = if (isCompactHeight) 104.dp else 130.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // LOCKED HEADER SECTION: Greeting Bar + Hero Slider + 2x2 Quick Actions + Chips + Leaderboard + Subjects Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = if (isCompactHeight) 6.dp else 10.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(headerSpacing)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_drawer_menu_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Menu,
                                contentDescription = s.drawerMenuDesc
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .size(40.dp)
                                .clickable(onClick = onOpenProfile)
                        ) {
                            val photo = profile?.effectivePhoto
                            if (!photo.isNullOrBlank()) {
                                AsyncImage(
                                    model = photo,
                                    contentDescription = profile.effectiveName.ifBlank { s.navProfile },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.greetingHello,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = profile?.effectiveName?.ifBlank { branding.brandName.ifBlank { s.appName } }
                                    ?: branding.brandName.ifBlank { s.appName },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {

                        if (publicConfig?.walletEnabled != false) {
                            Surface(
                                onClick = onOpenWallet,
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_wallet_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = s.navWallet,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = formatBdtPrice(walletBalance, lang),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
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

                if (publicConfig?.sliderEnabled != false) {
                    HomeHeroSlider(
                        banners = banners,
                        onOpenExplore = { onOpenExplore(null) },
                        onOpenWallet = onOpenWallet,
                        onOpenLeaderboard = onOpenLeaderboard,
                        sliderHeight = heroHeight,
                        compact = true
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(headerSpacing)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeActionTileCard(
                            icon = Icons.Rounded.PlayArrow,
                            label = s.quickContinue,
                            subtitle = s.playQuizLabel,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            compact = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_continue"),
                            onClick = {
                                val firstActive = inProgressSessions.firstOrNull()
                                if (firstActive != null) onResumeSession(firstActive)
                                else onOpenExplore(null)
                            }
                        )
                        HomeActionTileCard(
                            icon = Icons.Rounded.Explore,
                            label = s.quickExplore,
                            subtitle = s.subjectsTitle,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            compact = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_explore"),
                            onClick = { onOpenExplore(null) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeActionTileCard(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            label = s.navWallet,
                            subtitle = s.addMoneyBtn,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            compact = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_wallet_tile"),
                            onClick = onOpenWallet
                        )
                        HomeActionTileCard(
                            icon = Icons.Rounded.EmojiEvents,
                            label = s.quickResults,
                            subtitle = s.scoreLabel,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            compact = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_results"),
                            onClick = onOpenResults
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "chip_qr") {
                            AssistChip(
                                onClick = onOpenQrScanner,
                                label = { Text(s.scanQrBtn) },
                                leadingIcon = { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.height(34.dp).testTag("home_scan_qr_btn")
                            )
                        }
                        item(key = "chip_activity") {
                            AssistChip(
                                onClick = onOpenActivity,
                                label = { Text(s.quickActivity) },
                                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.height(34.dp).testTag("quick_activity")
                            )
                        }
                        item(key = "chip_support") {
                            AssistChip(
                                onClick = onOpenSupport,
                                label = { Text(s.supportTitle) },
                                leadingIcon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.height(34.dp).testTag("home_support_quick_chip")
                            )
                        }
                        item(key = "chip_my_quizzes") {
                            AssistChip(
                                onClick = onOpenMyQuizzes,
                                label = { Text(s.myQuizzesTitle) },
                                leadingIcon = { Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.height(34.dp).testTag("home_my_quizzes_chip")
                            )
                        }
                        item(key = "chip_saved") {
                            AssistChip(
                                onClick = onOpenSavedQuestions,
                                label = { Text(s.savedQuestionsTitle) },
                                leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.height(34.dp).testTag("home_saved_questions_chip")
                            )
                        }
                        item(key = "chip_achievements") {
                            AssistChip(
                                onClick = onOpenAchievements,
                                label = {
                                    Text(
                                        if (streakDays > 0) "${s.achievementsTitle} (${formatNumberForLanguage(streakDays, lang)}d)"
                                        else s.achievementsTitle
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.height(34.dp).testTag("home_achievements_chip")
                            )
                        }
                        item(key = "chip_contact") {
                            AssistChip(
                                onClick = onOpenContactUs,
                                label = { Text(s.contactUsTitle) },
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.height(34.dp).testTag("home_contact_chip")
                            )
                        }
                    }
                }

                if (publicConfig?.leaderboardEnabled != false && publicConfig?.showLeaderboardShortcut != false) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLeaderboard)
                            .testTag("home_leaderboard_shortcut"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                    Text(s.leaderboardTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        s.topPerformersSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = s.leaderboardTitle, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            // INDEPENDENT SCROLLING AREA BELOW LEADERBOARD (Subjects Header + Cards & Content)
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    scope.launch {
                        isRefreshing = true
                        onRefresh()
                        delay(450)
                        isRefreshing = false
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                if (!pushPermGranted) {
                    item(key = "home_push_perm_prompt") {
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("home_push_permission_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(s.homeEnablePushTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(s.homeEnablePushSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Button(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            homePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            runCatching {
                                                context.startActivity(OnlineQuizMessagingService.buildNotificationSettingsIntent(context))
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("home_enable_push_btn")
                                ) {
                                    Text(s.enablePushBtn)
                                }
                            }
                        }
                    }
                }
                sectionOrder.forEach { sectionKey ->
                    when (sectionKey) {
                        "continue_learning" -> {
                            if (inProgressSessions.isNotEmpty()) {
                                item(key = "continue_learning_hdr") {
                                    Text(s.continueLearningTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                }
                                items(inProgressSessions.take(3), key = { "resume_${it.id}" }) { session ->
                                    val (sTitle, _) = bilingualText(session.titleEn, session.titleBn, lang)
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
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
                                        shape = RoundedCornerShape(18.dp),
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
                                                            .width(154.dp)
                                                            .clickable { onOpenExplore(subject.id) }
                                                            .testTag("subject_card_${subject.id}"),
                                                        shape = RoundedCornerShape(18.dp),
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
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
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
                                shape = RoundedCornerShape(18.dp),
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
                                shape = RoundedCornerShape(18.dp),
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
                                            if (publicConfig.learningPointsEnabled) s.learningPointsTitle else s.rewardsTitle,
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
                                shape = RoundedCornerShape(18.dp),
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
                            shape = RoundedCornerShape(18.dp),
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
        }
    }
}
