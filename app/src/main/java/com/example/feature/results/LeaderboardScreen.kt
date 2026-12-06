package com.example.feature.results

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.EmptyStateView
import com.example.core.common.ErrorStateCard
import com.example.core.common.SkeletonCard
import com.example.core.common.StatusBadge
import com.example.core.common.UiState
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.data.model.LeaderboardEntry
import com.example.data.model.QuizSheet
import com.example.data.model.SubjectItem
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<LeaderboardEntry>>,
    sheets: List<QuizSheet>,
    subjects: List<SubjectItem> = emptyList(),
    onBack: () -> Unit,
    onLoadLeaderboard: (sheetId: String?) -> Unit,
    onLoadLeaderboardScoped: ((sheetId: String?, scope: String, subjectId: String?) -> Unit)? = null
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var selectedScope by remember { mutableStateOf("global") }
    var selectedSheetId by remember { mutableStateOf<String?>(null) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }

    fun triggerLoad() {
        val sheetArg = if (selectedScope == "sheet" || selectedSheetId != null) selectedSheetId else null
        val subjectArg = if (selectedScope == "subject") selectedSubjectId else null
        if (onLoadLeaderboardScoped != null) {
            onLoadLeaderboardScoped(sheetArg, selectedScope, subjectArg)
        } else {
            onLoadLeaderboard(sheetArg)
        }
    }

    LaunchedEffect(selectedScope, selectedSheetId, selectedSubjectId) {
        triggerLoad()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.leaderboardTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("leaderboard_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.cancel)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { triggerLoad() },
                        modifier = Modifier.testTag("leaderboard_refresh")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = s.retry)
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = leaderboardState is UiState.Loading,
            onRefresh = { triggerLoad() },
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = s.topPerformersSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            item {
                val scopeChoices = listOf(
                    "global" to s.leaderboardScopeGlobal,
                    "weekly" to s.leaderboardScopeWeekly,
                    "monthly" to s.leaderboardScopeMonthly,
                    "subject" to s.leaderboardScopeCategory,
                    "sheet" to s.leaderboardScopeSheet
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(scopeChoices, key = { it.first }) { (scopeId, scopeLabel) ->
                        FilterChip(
                            selected = selectedScope == scopeId,
                            onClick = {
                                selectedScope = scopeId
                                if (scopeId != "sheet") selectedSheetId = null
                                if (scopeId != "subject") selectedSubjectId = null
                            },
                            label = { Text(scopeLabel) },
                            modifier = Modifier.testTag("leaderboard_scope_$scopeId")
                        )
                    }
                }
            }

            if (selectedScope == "subject" && subjects.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subjects, key = { "lb_sub_${it.id}" }) { subject ->
                            val (sName, _) = bilingualText(subject.nameEn, subject.nameBn, lang)
                            FilterChip(
                                selected = selectedSubjectId == subject.id,
                                onClick = { selectedSubjectId = if (selectedSubjectId == subject.id) null else subject.id },
                                label = { Text(sName, maxLines = 1) }
                            )
                        }
                    }
                }
            }

            if ((selectedScope == "sheet" || selectedScope == "global") && sheets.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedSheetId == null,
                                onClick = { selectedSheetId = null },
                                label = { Text(s.allQuizzesFilter) }
                            )
                        }
                        items(sheets.take(15), key = { it.id }) { sheet ->
                            val (title, _) = bilingualText(sheet.titleEn, sheet.titleBn, lang)
                            FilterChip(
                                selected = selectedSheetId == sheet.id,
                                onClick = {
                                    if (selectedSheetId == sheet.id) {
                                        selectedSheetId = null
                                    } else {
                                        selectedScope = "sheet"
                                        selectedSheetId = sheet.id
                                    }
                                },
                                label = { Text(title, maxLines = 1) }
                            )
                        }
                    }
                }
            }

            when (leaderboardState) {
                is UiState.Loading -> {
                    item { SkeletonCard(heightDp = 96) }
                    item { SkeletonCard(heightDp = 96) }
                }
                is UiState.Error -> {
                    item {
                        ErrorStateCard(
                            message = leaderboardState.message,
                            onRetry = { triggerLoad() }
                        )
                    }
                }
                is UiState.Success -> {
                    val entries = leaderboardState.data
                    if (entries.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = s.leaderboardTitle,
                                subtitle = s.leaderboardEmpty
                            )
                        }
                    } else {
                        items(entries, key = { "${it.rank}_${it.maskedName}_${it.isCurrentUser}" }) { entry ->
                            val medalColor = when (entry.rank) {
                                1 -> Color(0xFFFFC107)
                                2 -> Color(0xFFB0BEC5)
                                3 -> Color(0xFFCD7F32)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val containerColor = if (entry.isCurrentUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("leaderboard_row_${entry.rank}"),
                                colors = CardDefaults.cardColors(containerColor = containerColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = medalColor.copy(alpha = if (entry.rank <= 3) 0.28f else 0.7f),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "#${formatNumberForLanguage(entry.rank, lang)}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = entry.maskedName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (entry.isCurrentUser) {
                                                    StatusBadge(
                                                        label = s.youBadge,
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                                    )
                                                }
                                            }
                                            val subtitle = buildString {
                                                append("${s.accuracyLabel}: ${formatNumberForLanguage(entry.avgAccuracy.roundToInt(), lang)}%")
                                                append(" • ")
                                                append("${s.totalAttempts}: ${formatNumberForLanguage(entry.attemptsCount, lang)}")
                                                if (entry.bestTimeSeconds > 0) {
                                                    append(" • ${entry.bestTimeSeconds}s")
                                                }
                                            }
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    StatusBadge(
                                        label = "${formatNumberForLanguage(entry.bestPercentage.roundToInt(), lang)}%",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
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
