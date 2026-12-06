package com.example.feature.v8

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.common.EmptyStateView
import com.example.core.common.StatusBadge
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.localizedOptionLabel
import com.example.core.localization.strings
import com.example.data.model.BrandingConfig
import com.example.data.model.LearningPointsAccount
import com.example.data.model.QuizResult
import com.example.data.model.QuizSession
import com.example.data.model.QuizSheet
import com.example.data.model.SavedQuestionItem
import com.example.feature.main.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedQuestionsScreen(
    savedQuestions: List<SavedQuestionItem>,
    onBack: () -> Unit,
    onRemoveSavedQuestion: (String) -> Unit,
    onOpenQuizBySheetId: (String) -> Unit = {},
    onRefresh: () -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var selectedSheetId by remember { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    val sheetOptions = remember(savedQuestions) {
        savedQuestions
            .filter { it.sheetId.isNotBlank() }
            .distinctBy { it.sheetId }
    }

    val filtered = remember(savedQuestions, query, selectedSheetId) {
        val q = query.trim()
        savedQuestions.filter { item ->
            val matchesSheet = selectedSheetId == null || item.sheetId == selectedSheetId
            val matchesQuery = q.isBlank() ||
                item.questionTextEn.contains(q, ignoreCase = true) ||
                item.questionTextBn.contains(q, ignoreCase = true) ||
                item.sheetTitleEn.contains(q, ignoreCase = true) ||
                item.sheetCode.contains(q, ignoreCase = true)
            matchesSheet && matchesQuery
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.savedQuestionsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("saved_questions_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                }
            )
        }
    ) { padding ->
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
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "saved_search") {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(s.searchQuizzesHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_questions_search")
                    )
                }

                if (sheetOptions.isNotEmpty()) {
                    item(key = "saved_filters") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedSheetId == null,
                                    onClick = { selectedSheetId = null },
                                    label = { Text(s.filterAll) }
                                )
                            }
                            items(sheetOptions, key = { it.sheetId }) { opt ->
                                val (title, _) = bilingualText(
                                    opt.sheetTitleEn.ifBlank { opt.sheetCode },
                                    opt.sheetTitleBn,
                                    lang
                                )
                                FilterChip(
                                    selected = selectedSheetId == opt.sheetId,
                                    onClick = { selectedSheetId = opt.sheetId },
                                    label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "saved_empty") {
                        EmptyStateView(
                            title = s.emptyTitle,
                            subtitle = s.emptySubtitle
                        )
                    }
                } else {
                    items(filtered, key = { it.questionId.ifBlank { it.id } }) { item ->
                        val qId = item.questionId.ifBlank { item.id }
                        val (qText, _) = bilingualText(item.questionTextEn, item.questionTextBn, lang)
                        val (sheetTitle, _) = bilingualText(
                            item.sheetTitleEn.ifBlank { item.sheetCode },
                            item.sheetTitleBn,
                            lang
                        )
                        val (explanation, _) = bilingualText(item.explanationEn, item.explanationBn, lang)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_question_card_$qId"),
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
                                    Text(
                                        text = sheetTitle.ifBlank { item.sheetCode },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRemoveSavedQuestion(qId) },
                                        modifier = Modifier.testTag("remove_saved_q_$qId")
                                    ) {
                                        Icon(
                                            Icons.Rounded.BookmarkRemove,
                                            contentDescription = s.removeBookmarkLabel,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Text(
                                    text = qText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (!item.selectedOption.isNullOrBlank()) {
                                        StatusBadge(
                                            label = "${localizedOptionLabel(item.selectedOption, lang)}",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    if (item.correctOption.isNotBlank()) {
                                        StatusBadge(
                                            label = "${s.correctAnswerLabel}: ${localizedOptionLabel(item.correctOption, lang)}",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                if (explanation.isNotBlank()) {
                                    Text(
                                        text = explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (item.sheetId.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = { onOpenQuizBySheetId(item.sheetId) }) {
                                            Text(s.quizDetails)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyQuizzesAndAttemptsScreen(
    inProgressSessions: List<QuizSession>,
    unlockedSheets: List<QuizSheet>,
    results: List<QuizResult>,
    onBack: () -> Unit,
    onResumeSession: (QuizSession) -> Unit,
    onOpenQuizDetail: (QuizSheet) -> Unit,
    onOpenResultDetail: (QuizResult) -> Unit,
    onRefresh: () -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    val activeSessions = remember(inProgressSessions) {
        inProgressSessions.filter { it.status == "in_progress" }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.myQuizzesTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("my_quizzes_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                }
            )
        }
    ) { padding ->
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
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "section_in_progress_hdr") {
                    Text(
                        s.inProgressSessionsSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (activeSessions.isEmpty()) {
                    item(key = "in_progress_empty") {
                        Text(
                            s.emptySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(activeSessions, key = { "sess_${it.id}" }) { session ->
                        val (title, _) = bilingualText(session.titleEn, session.titleBn, lang)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${formatNumberForLanguage(session.acceptedCount, lang)} / ${formatNumberForLanguage(session.questionCount, lang)} ${s.questionsLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Button(
                                    onClick = { onResumeSession(session) },
                                    modifier = Modifier.testTag("my_quizzes_resume_${session.id}")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.resumeBtn)
                                }
                            }
                        }
                    }
                }

                item(key = "section_unlocked_hdr") {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        s.unlockedPacksSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (unlockedSheets.isEmpty()) {
                    item(key = "unlocked_empty") {
                        Text(
                            s.emptySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(unlockedSheets, key = { "unlock_${it.id}" }) { sheet ->
                        val (title, _) = bilingualText(sheet.titleEn, sheet.titleBn, lang)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenQuizDetail(sheet) }
                                .testTag("my_quizzes_unlocked_${sheet.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${sheet.sheetCode} • ${formatNumberForLanguage(sheet.questionCount, lang)} ${s.questionsLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusBadge(
                                    label = s.unlockedBadge,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                item(key = "section_attempts_hdr") {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        s.completedAttemptsSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (results.isEmpty()) {
                    item(key = "attempts_empty") {
                        EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle)
                    }
                } else {
                    items(results, key = { "res_${it.id}" }) { res ->
                        val (title, _) = bilingualText(res.titleEn, res.titleBn, lang)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenResultDetail(res) }
                                .testTag("my_quizzes_result_${res.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${s.scoreLabel}: ${res.score}/${res.totalMarks} (${res.percentage.roundToInt()}%) • ${s.attemptNumberLabel} #${res.attemptNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (res.verificationCode.isNotBlank()) {
                                        Text(
                                            "${s.verificationCodeLabel}: ${res.verificationCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                StatusBadge(
                                    label = if (res.passed) s.passedLabel else s.failedLabel,
                                    containerColor = if (res.passed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (res.passed) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(
    results: List<QuizResult>,
    savedCount: Int,
    unlockCount: Int,
    learningPointsAccount: LearningPointsAccount?,
    onBack: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val streakDays = remember(results) { AppViewModel.computeStreakDays(results) }
    val badges = remember(results, savedCount, unlockCount) {
        AppViewModel.computeAchievements(results, savedCount, unlockCount)
    }
    val unlockedBadgesCount = remember(badges) { badges.count { it.unlocked } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.achievementsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("achievements_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "achievements_summary") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("achievements_streak_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "${formatNumberForLanguage(streakDays, lang)} ${s.streakDaysLabel}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${formatNumberForLanguage(unlockedBadgesCount, lang)} / ${formatNumberForLanguage(badges.size, lang)} ${s.achievementsTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(s.completedExams, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        formatNumberForLanguage(results.size, lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(s.availablePointsLabel, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        formatNumberForLanguage(learningPointsAccount?.availablePoints ?: 0L, lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(badges, key = { it.id }) { badge ->
                val (bTitle, _) = bilingualText(badge.titleEn, badge.titleBn, lang)
                val (bDesc, _) = bilingualText(badge.descriptionEn, badge.descriptionBn, lang)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("achievement_badge_${badge.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (badge.unlocked) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (badge.unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (badge.unlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(bTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(bDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(
                            label = badge.progressLabel,
                            containerColor = if (badge.unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (badge.unlocked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContactUsScreen(
    branding: BrandingConfig,
    onBack: () -> Unit,
    onOpenSupport: () -> Unit
) {
    val s = strings()
    val context = LocalContext.current

    fun openSafeUrl(rawUrl: String) {
        val normalized = rawUrl.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.contactUsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("contact_us_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("contact_branding_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (branding.logoUrl.isNotBlank()) {
                        AsyncImage(
                            model = branding.logoUrl,
                            contentDescription = branding.brandName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                    Text(
                        text = branding.appDisplayName.ifBlank { s.appName },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (branding.organizationName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Business, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(branding.organizationName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (branding.ownerName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("${s.ownerContactLabel}: ${branding.ownerName}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (branding.address.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(branding.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (branding.contactPhone.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${branding.contactPhone.trim()}")))
                                    }
                                }
                                .padding(8.dp)
                                .testTag("contact_phone_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(branding.contactPhone, style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    if (branding.contactEmail.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${branding.contactEmail.trim()}")))
                                    }
                                }
                                .padding(8.dp)
                                .testTag("contact_email_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(branding.contactEmail, style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    if (branding.websiteUrl.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { openSafeUrl(branding.websiteUrl) }
                                .padding(8.dp)
                                .testTag("contact_website_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(branding.websiteUrl, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (branding.termsUrl.isNotBlank()) {
                            OutlinedButton(onClick = { openSafeUrl(branding.termsUrl) }) {
                                Text(s.termsTitle)
                            }
                        }
                        if (branding.privacyUrl.isNotBlank()) {
                            OutlinedButton(onClick = { openSafeUrl(branding.privacyUrl) }) {
                                Text(s.privacyTitle)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onOpenSupport,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("contact_open_support_btn")
            ) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.openSupport)
            }
        }
    }
}
