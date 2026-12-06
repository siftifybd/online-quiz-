package com.example.feature.results

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.TextUtils
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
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
import com.example.core.localization.localizedOptionLabel
import com.example.core.localization.strings
import com.example.core.theme.LocalReduceMotion
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.AnswerReviewItem
import com.example.data.model.BrandingConfig
import com.example.data.model.QuizResult
import com.example.data.model.SubjectItem
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsDashboardScreen(
    resultsState: UiState<List<QuizResult>>,
    subjects: List<SubjectItem> = emptyList(),
    showLeaderboard: Boolean = true,
    onOpenLeaderboard: () -> Unit = {},
    onOpenResultDetail: (QuizResult) -> Unit,
    onRetry: () -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var query by remember { mutableStateOf("") }
    var passFilter by remember { mutableStateOf("all") }
    var subjectFilter by remember { mutableStateOf<String?>(null) }

    val subjectLookup = remember(subjects) { subjects.associateBy { it.id } }

    PullToRefreshBox(
        isRefreshing = resultsState is UiState.Loading,
        onRefresh = onRetry,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.navResults, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                if (showLeaderboard) {
                    OutlinedButton(
                        onClick = onOpenLeaderboard,
                        modifier = Modifier.testTag("results_leaderboard_button")
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.leaderboardTitle)
                    }
                }
            }
        }

        when (resultsState) {
            is UiState.Loading -> item { SkeletonCard(heightDp = 120) }
            is UiState.Error -> item { ErrorStateCard(resultsState.message, onRetry = onRetry) }
            is UiState.Success -> {
                val results = resultsState.data
                if (results.isEmpty()) {
                    item { EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle) }
                } else {
                    val avg = results.map { it.percentage }.average()
                    val best = results.maxOf { it.percentage }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(s.totalAttempts, formatNumberForLanguage(results.size, lang), Modifier.weight(1f))
                            StatCard(s.avgScore, "${formatNumberForLanguage(avg.roundToInt(), lang)}%", Modifier.weight(1f))
                            StatCard(s.bestScore, "${formatNumberForLanguage(best.roundToInt(), lang)}%", Modifier.weight(1f))
                        }
                    }

                    // Score trend bar chart
                    item {
                        val recent = results.take(7).reversed()
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(s.scoreLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                ) {
                                    val count = recent.size.coerceAtLeast(1)
                                    val barWidth = (size.width / count) * 0.55f
                                    val spacing = size.width / count
                                    recent.forEachIndexed { idx, res ->
                                        val x = idx * spacing + (spacing - barWidth) / 2f
                                        drawRect(
                                            color = trackColor,
                                            topLeft = Offset(x, 0f),
                                            size = Size(barWidth, size.height)
                                        )
                                        val fillH = (res.percentage.toFloat().coerceIn(0f, 100f) / 100f) * size.height
                                        drawRect(
                                            color = primaryColor,
                                            topLeft = Offset(x, size.height - fillH),
                                            size = Size(barWidth, fillH)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Subject Performance Analytics card
                    val groupedSubjects = results.filter { it.subjectId.isNotBlank() }.groupBy { it.subjectId }
                    if (groupedSubjects.isNotEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(s.subjectAnalyticsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    groupedSubjects.entries.take(5).forEach { (subId, list) ->
                                        val sub = subjectLookup[subId]
                                        val subName = if (sub != null) bilingualText(sub.nameEn, sub.nameBn, lang).first else subId
                                        val subAvg = list.map { it.percentage }.average().roundToInt()
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(subName, style = MaterialTheme.typography.bodyMedium)
                                                Text("${formatNumberForLanguage(subAvg, lang)}% (${formatNumberForLanguage(list.size, lang)})", style = MaterialTheme.typography.labelMedium)
                                            }
                                            LinearProgressIndicator(
                                                progress = { (subAvg / 100f).coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth().height(6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Search & Filters
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            placeholder = { Text(s.searchResultsHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("results_search_input")
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = passFilter == "all",
                                    onClick = { passFilter = "all" },
                                    label = { Text(s.filterAll) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = passFilter == "passed",
                                    onClick = { passFilter = if (passFilter == "passed") "all" else "passed" },
                                    label = { Text(s.filterPassed) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = passFilter == "failed",
                                    onClick = { passFilter = if (passFilter == "failed") "all" else "failed" },
                                    label = { Text(s.filterFailed) }
                                )
                            }
                            items(subjects.filter { sItem -> results.any { it.subjectId == sItem.id } }, key = { it.id }) { sub ->
                                val (sName, _) = bilingualText(sub.nameEn, sub.nameBn, lang)
                                FilterChip(
                                    selected = subjectFilter == sub.id,
                                    onClick = { subjectFilter = if (subjectFilter == sub.id) null else sub.id },
                                    label = { Text(sName) }
                                )
                            }
                        }
                    }

                    val filtered = results.filter { res ->
                        val matchesQuery = query.isBlank() ||
                            res.titleEn.contains(query, ignoreCase = true) ||
                            res.titleBn.contains(query, ignoreCase = true) ||
                            res.sheetCode.contains(query, ignoreCase = true)
                        val matchesPass = when (passFilter) {
                            "passed" -> res.passed
                            "failed" -> !res.passed
                            else -> true
                        }
                        val matchesSubject = subjectFilter == null || res.subjectId == subjectFilter
                        matchesQuery && matchesPass && matchesSubject
                    }

                    if (filtered.isEmpty()) {
                        item { EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle) }
                    } else {
                        items(filtered, key = { it.id }) { res ->
                            val (title, _) = bilingualText(res.titleEn, res.titleBn, lang)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenResultDetail(res) }
                                    .testTag("result_card_${res.id}"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${s.correctLabel}: ${res.correctCount} • ${s.incorrectLabel}: ${res.incorrectCount} • ${s.skippedLabel}: ${res.skippedCount}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusBadge(
                                        label = "${res.percentage.roundToInt()}%",
                                        containerColor = if (res.passed) QuizSemanticColors.Correct.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.errorContainer,
                                        contentColor = if (res.passed) QuizSemanticColors.Correct
                                        else MaterialTheme.colorScheme.onErrorContainer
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

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultDetailScreen(
    result: QuizResult,
    branding: BrandingConfig = BrandingConfig(),
    onBack: () -> Unit,
    onReviewAnswers: () -> Unit,
    onRetake: () -> Unit,
    onBackHome: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val (title, _) = bilingualText(result.titleEn, result.titleBn, lang)
    val targetSweep = (result.percentage.toFloat().coerceIn(0f, 100f) / 100f) * 360f
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = tween(if (reduceMotion) 0 else 800),
        label = "scoreRing"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val certCode = result.verificationCode.ifBlank { "${result.sheetCode}-${result.id.take(6).uppercase()}" }
    val brandTitle = branding.brandName.ifBlank { branding.appDisplayName.ifBlank { s.appName } }
    val orgLine = listOf(branding.organizationName, branding.ownerName).filter { it.isNotBlank() }.joinToString(" • ")
    val contactLine = listOf(branding.contactPhone, branding.contactEmail, branding.websiteUrl).filter { it.isNotBlank() }.joinToString(" | ")
    val reportAllowed = result.allowReportDownload

    fun shareCertificateSummary() {
        if (!reportAllowed) return
        val shareText = buildString {
            appendLine("$brandTitle — ${branding.reportHeader.ifBlank { "Verified Result" }}")
            if (orgLine.isNotBlank()) appendLine(orgLine)
            appendLine(title)
            if (result.generatedSheetNumber.isNotBlank()) {
                appendLine("Paper #: ${result.generatedSheetNumber} (${s.attemptNumberLabel} #${result.attemptNumber})")
            } else {
                appendLine("${s.attemptNumberLabel}: #${result.attemptNumber}")
            }
            appendLine("Score: ${result.score}/${result.totalMarks} (${result.percentage.roundToInt()}%)")
            appendLine("Accuracy: ${result.accuracy.roundToInt()}%")
            appendLine("${s.verificationCodeLabel}: $certCode")
            if (contactLine.isNotBlank()) appendLine(contactLine)
            if (branding.reportFooter.isNotBlank()) appendLine(branding.reportFooter)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$title — $brandTitle Result")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, s.shareCertificateBtn))
    }

    fun printCertificateSummary() {
        if (!reportAllowed) return
        val safeBrand = TextUtils.htmlEncode(brandTitle)
        val safeHeader = TextUtils.htmlEncode(branding.reportHeader.ifBlank { "Official Performance Report" })
        val safeOrg = TextUtils.htmlEncode(orgLine)
        val safeContact = TextUtils.htmlEncode(contactLine)
        val safeFooter = TextUtils.htmlEncode(branding.reportFooter.ifBlank { "Verified by $brandTitle" })
        val safeTitle = TextUtils.htmlEncode(title)
        val safeCode = TextUtils.htmlEncode(certCode)
        val safePaperNo = TextUtils.htmlEncode(result.generatedSheetNumber.ifBlank { result.sheetCode })
        val statusText = TextUtils.htmlEncode(if (result.passed) s.passedLabel else s.failedLabel)
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8" />
              <style>
                body { font-family: sans-serif; padding: 32px; color: #0f172a; }
                .card { border: 3px solid #FF873D; border-radius: 14px; padding: 28px; }
                h1 { margin: 0 0 4px; color: #0f172a; font-size: 22px; }
                .org { color: #F45191; font-weight: 700; font-size: 13px; margin-bottom: 6px; }
                .sub { color: #475569; margin-bottom: 16px; }
                .grid { display: table; width: 100%; border-collapse: collapse; margin-top: 16px; }
                .row { display: table-row; }
                .cell { display: table-cell; padding: 8px 0; border-bottom: 1px solid #e2e8f0; }
                .label { color: #64748b; }
                .val { font-weight: 700; text-align: right; }
                .badge { display: inline-block; background: #FFF0E5; color: #C2410C; padding: 4px 10px; border-radius: 999px; font-weight: 700; font-size: 13px; }
                .footer { margin-top: 20px; font-size: 12px; color: #64748b; border-top: 1px dashed #cbd5e1; padding-top: 10px; }
              </style>
            </head>
            <body>
              <div class="card">
                <div class="org">$safeBrand ${if (safeOrg.isNotBlank()) "— $safeOrg" else ""}</div>
                <h1>$safeHeader</h1>
                <div class="sub">$safeTitle</div>
                <span class="badge">$statusText</span>
                <div class="grid">
                  <div class="row"><div class="cell label">Score</div><div class="cell val">${result.score} / ${result.totalMarks} (${result.percentage.roundToInt()}%)</div></div>
                  <div class="row"><div class="cell label">Accuracy</div><div class="cell val">${result.accuracy.roundToInt()}%</div></div>
                  <div class="row"><div class="cell label">Correct / Incorrect / Skipped</div><div class="cell val">${result.correctCount} / ${result.incorrectCount} / ${result.skippedCount}</div></div>
                  <div class="row"><div class="cell label">Time Taken</div><div class="cell val">${result.timeTakenSeconds}s</div></div>
                  <div class="row"><div class="cell label">Attempt / Paper Ref</div><div class="cell val">#${result.attemptNumber} ($safePaperNo)</div></div>
                  <div class="row"><div class="cell label">Verification Code</div><div class="cell val">$safeCode</div></div>
                </div>
                <div class="footer">
                  <div>$safeFooter</div>
                  ${if (safeContact.isNotBlank()) "<div>$safeContact</div>" else ""}
                </div>
              </div>
            </body>
            </html>
        """.trimIndent()
        val webView = WebView(context)
        webView.settings.allowFileAccess = false
        webView.settings.javaScriptEnabled = false
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = webView.createPrintDocumentAdapter("OnlineQuiz_Result_$certCode")
                printManager.print("$brandTitle Result - $certCode", adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.cancel)
                    }
                },
                actions = {
                    IconButton(
                        onClick = ::printCertificateSummary,
                        enabled = reportAllowed,
                        modifier = Modifier.testTag("print_result_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = s.printCertificateBtn)
                    }
                    IconButton(
                        onClick = ::shareCertificateSummary,
                        enabled = reportAllowed,
                        modifier = Modifier.testTag("share_result_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = s.shareCertificateBtn)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(164.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(color = trackColor, startAngle = -90f, sweepAngle = 360f, useCenter = false, style = stroke)
                    drawArc(color = primaryColor, startAngle = -90f, sweepAngle = animatedSweep, useCenter = false, style = stroke)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${result.percentage.roundToInt()}%", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                    Text("${result.score}/${result.totalMarks}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            StatusBadge(
                label = if (result.passed) s.passedLabel else s.failedLabel,
                containerColor = if (result.passed) QuizSemanticColors.Correct.copy(alpha = 0.2f) else MaterialTheme.colorScheme.errorContainer,
                contentColor = if (result.passed) QuizSemanticColors.Correct else MaterialTheme.colorScheme.onErrorContainer
            )

            if (result.rewardEarnedBdt > 0.0) {
                StatusBadge(
                    label = "${s.rewardWonLabel}: ${com.example.core.localization.formatBdtPrice(result.rewardEarnedBdt, lang)}",
                    containerColor = QuizSemanticColors.Correct.copy(alpha = 0.16f),
                    contentColor = QuizSemanticColors.Correct
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(s.correctLabel, formatNumberForLanguage(result.correctCount, lang), Modifier.weight(1f))
                StatCard(s.incorrectLabel, formatNumberForLanguage(result.incorrectCount, lang), Modifier.weight(1f))
                StatCard(s.skippedLabel, formatNumberForLanguage(result.skippedCount, lang), Modifier.weight(1f))
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.accuracyLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${result.accuracy.roundToInt()}%", fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.timeTakenLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${result.timeTakenSeconds}s", fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.attemptNumberLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (result.generatedSheetNumber.isNotBlank()) "#${result.attemptNumber} (${result.generatedSheetNumber})"
                            else "#${result.attemptNumber}",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.verificationCodeLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(certCode, fontWeight = FontWeight.SemiBold)
                    }
                    if (result.rank != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Rank", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("#${result.rank}", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (!reportAllowed) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().testTag("report_download_blocked_notice")
                ) {
                    Text(
                        text = s.reportDownloadBlockedNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (result.certificateEnabled && result.passed) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Verifiable Certificate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Code: $certCode", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(
                            onClick = ::printCertificateSummary,
                            enabled = reportAllowed,
                            modifier = Modifier.testTag("result_print_certificate_btn")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = s.printCertificateBtn)
                        }
                        IconButton(
                            onClick = ::shareCertificateSummary,
                            enabled = reportAllowed,
                            modifier = Modifier.testTag("result_share_certificate_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = s.shareCertificateBtn)
                        }
                    }
                }
            }

            Button(
                onClick = onReviewAnswers,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("review_answers_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.reviewAnswersBtn)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onRetake, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.retakeBtn)
                }
                OutlinedButton(onClick = onBackHome, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.backHomeBtn)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnswerReviewScreen(
    result: QuizResult,
    reviewsState: UiState<List<AnswerReviewItem>>,
    savedQuestionIds: Set<String> = emptySet(),
    onToggleSaveQuestion: (AnswerReviewItem) -> Unit = {},
    aiExplainEnabled: Boolean = false,
    explainingQuestionId: String? = null,
    aiExplanations: Map<String, String> = emptyMap(),
    onExplainWithAi: (AnswerReviewItem) -> Unit = {},
    onBack: () -> Unit,
    onReportQuestion: (questionId: String, reason: String) -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var reportTargetId by remember { mutableStateOf<String?>(null) }

    if (reportTargetId != null) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTargetId = null },
            title = { Text(s.reportQuestionBtn) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(s.ticketSubjectHint) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val qid = reportTargetId!!
                    reportTargetId = null
                    if (reason.trim().length >= 3) onReportQuestion(qid, reason)
                }) { Text(s.sendBtn) }
            },
            dismissButton = {
                TextButton(onClick = { reportTargetId = null }) { Text(s.cancel) }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.reviewAnswersBtn) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.cancel)
                    }
                }
            )
        }
    ) { padding ->
        if (!result.answersReleased) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.LockClock, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text(s.delayedReleaseNotice, style = MaterialTheme.typography.titleMedium)
            }
            return@Scaffold
        }

        when (reviewsState) {
            is UiState.Loading -> Column(modifier = Modifier.padding(padding).padding(16.dp)) { SkeletonCard(heightDp = 160) }
            is UiState.Error -> Column(modifier = Modifier.padding(padding).padding(16.dp)) { ErrorStateCard(reviewsState.message, onRetry = onBack) }
            is UiState.Success -> {
                val items = reviewsState.data
                var wrongOnly by remember { mutableStateOf(false) }
                val displayedItems = remember(items, wrongOnly) {
                    if (wrongOnly) items.filter { it.status != "correct" } else items
                }
                if (items.isEmpty()) {
                    Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                        EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "review_filter_row") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !wrongOnly,
                                    onClick = { wrongOnly = false },
                                    label = { Text("${s.filterAll} (${items.size})") },
                                    modifier = Modifier.testTag("review_filter_all")
                                )
                                FilterChip(
                                    selected = wrongOnly,
                                    onClick = { wrongOnly = true },
                                    label = { Text("${s.wrongOnlyFilterLabel} (${items.count { it.status != "correct" }})") },
                                    modifier = Modifier.testTag("review_filter_wrong")
                                )
                            }
                        }
                        if (displayedItems.isEmpty()) {
                            item(key = "review_empty_filtered") {
                                EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle)
                            }
                        }
                        items(displayedItems, key = { it.questionId }) { item ->
                            val (qText, _) = bilingualText(item.questionTextEn, item.questionTextBn, lang)
                            val (exp, _) = bilingualText(item.explanationEn, item.explanationBn, lang)
                            val badgeColor = when (item.status) {
                                "correct" -> QuizSemanticColors.Correct
                                "incorrect" -> QuizSemanticColors.Incorrect
                                else -> QuizSemanticColors.Skipped
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        StatusBadge(
                                            label = item.status.uppercase(),
                                            containerColor = badgeColor.copy(alpha = 0.2f),
                                            contentColor = badgeColor
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val isSaved = item.questionId in savedQuestionIds
                                            IconButton(
                                                onClick = { onToggleSaveQuestion(item) },
                                                modifier = Modifier.testTag("bookmark_q_${item.questionId}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                    contentDescription = if (isSaved) s.removeBookmarkLabel else s.bookmarkQuestionLabel,
                                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            TextButton(onClick = { reportTargetId = item.questionId }) {
                                                Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(s.reportQuestionBtn)
                                            }
                                        }
                                    }
                                    Text("${item.order}. $qText", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    val selLabel = item.selectedOption?.let { localizedOptionLabel(it, lang) } ?: "—"
                                    val corLabel = localizedOptionLabel(item.correctOption, lang)
                                    Text("Selected: $selLabel  •  Correct: $corLabel  •  Marks: ${item.marksDelta}", style = MaterialTheme.typography.bodyMedium)
                                    if (exp.isNotBlank()) {
                                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                                            Text(exp, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                        }
                                    }
                                    val aiExplanation = aiExplanations[item.questionId]
                                    if (!aiExplanation.isNullOrBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth().testTag("ai_explanation_box_${item.questionId}")
                                        ) {
                                            Text(
                                                aiExplanation,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                    if (aiExplainEnabled) {
                                        val isExplainingThis = explainingQuestionId == item.questionId
                                        OutlinedButton(
                                            onClick = { onExplainWithAi(item) },
                                            enabled = explainingQuestionId == null,
                                            modifier = Modifier.fillMaxWidth().testTag("explain_ai_btn_${item.questionId}")
                                        ) {
                                            if (isExplainingThis) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Spacer(Modifier.width(8.dp))
                                                Text(s.explainingWithAiLabel)
                                            } else {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(s.aiExplainBtn)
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
