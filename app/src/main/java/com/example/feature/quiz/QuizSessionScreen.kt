package com.example.feature.quiz

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.common.ErrorStateCard
import com.example.core.common.SkeletonCard
import com.example.core.common.StatusBadge
import com.example.core.common.UiState
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.localizedOptionLabel
import com.example.core.localization.strings
import com.example.core.theme.AcademicMonoFont
import com.example.core.theme.QuizSemanticColors

@Composable
private fun rememberNetworkStatus(context: Context): Boolean {
    var isOnline by remember { mutableStateOf(true) }
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm != null) {
            try {
                val active = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
                isOnline = active?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ?: false
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        isOnline = true
                    }

                    override fun onLost(network: Network) {
                        isOnline = false
                    }
                }
                cm.registerDefaultNetworkCallback(callback)
                onDispose {
                    try {
                        cm.unregisterNetworkCallback(callback)
                    } catch (_: Exception) {
                    }
                }
            } catch (_: Exception) {
                isOnline = true
                onDispose { }
            }
        } else {
            onDispose { }
        }
    }
    return isOnline
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuizSessionScreen(
    viewModel: QuizSessionViewModel,
    onCompleted: (resultId: String) -> Unit,
    onExit: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isOnline = rememberNetworkStatus(context)

    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val responses by viewModel.responses.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentIndex.collectAsStateWithLifecycle()
    val remainingSeconds by viewModel.remainingSeconds.collectAsStateWithLifecycle()
    val perQuestionRemainingSeconds by viewModel.perQuestionRemainingSeconds.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val savingQuestionId by viewModel.savingQuestionId.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val submittedResult by viewModel.submittedResult.collectAsStateWithLifecycle()

    val activeSession = (sessionState as? UiState.Success)?.data
    val secureScreenEnabled = activeSession?.secureScreenEnabled ?: true

    // Enforce FLAG_SECURE based on session policy across lifecycle resume states
    DisposableEffect(lifecycleOwner, context, secureScreenEnabled) {
        val window = (context as? Activity)?.window
        if (secureScreenEnabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (secureScreenEnabled) {
                    window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var pendingLockOption by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentIndex) {
        pendingLockOption = null
    }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    LaunchedEffect(submittedResult) {
        val result = submittedResult ?: return@LaunchedEffect
        onCompleted(result.resultId)
    }

    BackHandler { showExitConfirm = true }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text(s.exitExamTitle) },
            text = { Text(s.exitExamBody) },
            confirmButton = {
                Button(onClick = { showExitConfirm = false; onExit() }) { Text(s.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text(s.cancel) }
            }
        )
    }

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text(s.confirmSubmitTitle) },
            text = { Text(s.confirmSubmitBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        viewModel.submitExam()
                    },
                    modifier = Modifier.testTag("confirm_submit_exam_button")
                ) { Text(s.submitQuizBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text(s.cancel) }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            val session = (sessionState as? UiState.Success)?.data
            val title = if (session != null) bilingualText(session.titleEn, session.titleBn, lang).first else s.appName
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = { showExitConfirm = true }, modifier = Modifier.testTag("exam_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = s.cancel)
                    }
                },
                actions = {
                    if (remainingSeconds != null) {
                        val secs = remainingSeconds ?: 0L
                        val min = secs / 60
                        val rem = secs % 60
                        val timeText = "%02d:%02d".format(min, rem)
                        Surface(
                            color = if (secs <= 60L) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = s.durationLabel, modifier = Modifier.size(16.dp))
                                Text(timeText, fontFamily = AcademicMonoFont, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        when (val state = sessionState) {
            is UiState.Loading -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkeletonCard(heightDp = 120)
                SkeletonCard(heightDp = 240)
            }
            is UiState.Error -> Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                ErrorStateCard(state.message, onRetry = onExit)
            }
            is UiState.Success -> {
                val session = state.data
                if (session == null || session.questions.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                        ErrorStateCard("Session unavailable or empty", onRetry = onExit)
                    }
                    return@Scaffold
                }

                val questions = session.questions
                val safeIndex = currentIndex.coerceIn(0, questions.lastIndex)
                val question = questions[safeIndex]
                val responseMap = remember(responses) { responses.associateBy { it.questionId } }
                val currentResponse = responseMap[question.questionId]
                val isLockMode = session.answerPolicy == "lock_on_first_select"
                val isQuestionLocked = isLockMode && currentResponse?.locked == true
                val allowBackNav = session.allowQuestionBackNav
                val watermarkLabel = remember(session.id, session.userId, session.generatedSheetNumber, session.sheetCode, session.attemptNumber) {
                    val uidTail = session.userId.takeLast(6).ifBlank { "USER" }
                    val sheetRef = session.generatedSheetNumber.ifBlank { session.sheetCode }
                    "UID:$uidTail • $sheetRef • Att#${session.attemptNumber}"
                }

                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    if (!isOnline) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().testTag("exam_offline_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                                Text(
                                    text = s.offlineBanner,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (session.pauseOnNetworkLoss || !allowBackNav || perQuestionRemainingSeconds != null) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            perQuestionRemainingSeconds?.let { qSec ->
                                StatusBadge(
                                    label = "${s.perQuestionTimerLabel}: ${formatNumberForLanguage(qSec, lang)}s",
                                    containerColor = if (qSec <= 5L) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = if (qSec <= 5L) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (!allowBackNav) {
                                StatusBadge(
                                    label = s.backwardNavDisabledNotice,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            if (session.pauseOnNetworkLoss) {
                                StatusBadge(
                                    label = "Pause-on-network-loss",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (safeIndex + 1).toFloat() / questions.size.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    )

                    // Question Palette
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        itemsIndexed(questions) { idx, q ->
                            val answered = responseMap.containsKey(q.questionId)
                            val active = idx == safeIndex
                            val jumpAllowed = allowBackNav || idx >= safeIndex
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    active -> MaterialTheme.colorScheme.primary
                                    answered -> QuizSemanticColors.Locked.copy(alpha = 0.25f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable(enabled = jumpAllowed) {
                                        viewModel.jumpToQuestion(idx, questions.size, allowBackNav = allowBackNav)
                                    }
                                    .testTag("palette_q_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = formatNumberForLanguage(idx + 1, lang),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Question Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatNumberForLanguage(safeIndex + 1, lang)} / ${formatNumberForLanguage(questions.size, lang)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (isQuestionLocked) Icons.Rounded.Lock else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isQuestionLocked) QuizSemanticColors.Locked else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isQuestionLocked) s.answerLockedNotice
                                    else if (isLockMode) s.answerPolicyLabel
                                    else s.answerEditableNotice,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val (qText, fallback) = bilingualText(question.questionTextEn, question.questionTextBn, lang)
                        Text(qText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (fallback != null) {
                            Text(fallback, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }

                        if (!question.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = question.imageUrl,
                                contentDescription = qText,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                        }

                        val options = listOf(
                            "A" to bilingualText(question.optionAEn, question.optionABn, lang).first,
                            "B" to bilingualText(question.optionBEn, question.optionBBn, lang).first,
                            "C" to bilingualText(question.optionCEn, question.optionCBn, lang).first,
                            "D" to bilingualText(question.optionDEn, question.optionDBn, lang).first
                        )

                        options.forEach { (key, label) ->
                            val isSelected = currentResponse?.selectedOption == key
                            val isPendingLock = isLockMode && !isQuestionLocked && pendingLockOption == key
                            val isHighlighted = isSelected || isPendingLock
                            val isSavingThis = savingQuestionId == question.questionId
                            val timeExpired = (remainingSeconds ?: 1L) <= 0L || (perQuestionRemainingSeconds ?: 1L) <= 0L
                            val displayKey = localizedOptionLabel(key, lang)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = !isQuestionLocked && !isSubmitting && savingQuestionId == null && !timeExpired) {
                                        if (isLockMode) {
                                            pendingLockOption = key
                                        } else {
                                            viewModel.selectOption(
                                                questionId = question.questionId,
                                                option = key,
                                                answerPolicy = session.answerPolicy,
                                                existingResponse = currentResponse
                                            )
                                        }
                                    }
                                    .testTag("option_${key}_button"),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isHighlighted) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer
                                ),
                                border = BorderStroke(
                                    width = if (isHighlighted) 2.dp else 1.dp,
                                    color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = displayKey,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isHighlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected && isQuestionLocked) {
                                        Icon(Icons.Rounded.Lock, contentDescription = s.answerLockedNotice, tint = MaterialTheme.colorScheme.primary)
                                    } else if (isSavingThis && isSelected) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    }
                                }
                            }
                        }

                        if (isLockMode && !isQuestionLocked && pendingLockOption != null) {
                            val chosenKey = pendingLockOption!!
                            Button(
                                onClick = {
                                    pendingLockOption = null
                                    viewModel.selectOption(
                                        questionId = question.questionId,
                                        option = chosenKey,
                                        answerPolicy = session.answerPolicy,
                                        existingResponse = currentResponse
                                    )
                                },
                                enabled = !isSubmitting && savingQuestionId == null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("confirm_lock_option_btn")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${s.confirmLockActionBtn} (${localizedOptionLabel(chosenKey, lang)})")
                            }
                        }
                    }

                    // Bottom Navigation & Submit
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.jumpToQuestion(safeIndex - 1, questions.size, allowBackNav = allowBackNav) },
                            enabled = allowBackNav && safeIndex > 0,
                            modifier = Modifier.weight(1f).testTag("prev_question_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                        if (safeIndex < questions.lastIndex) {
                            Button(
                                onClick = { viewModel.jumpToQuestion(safeIndex + 1, questions.size, allowBackNav = allowBackNav) },
                                modifier = Modifier.weight(2f).testTag("next_question_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                        } else {
                            Button(
                                onClick = { showSubmitConfirm = true },
                                enabled = !isSubmitting,
                                modifier = Modifier.weight(2f).testTag("submit_exam_button")
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Text(s.submitQuizBtn)
                                }
                            }
                        }
                    }
                    }

                    if (session.watermarkEnabled) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.08f)
                                .testTag("exam_dynamic_watermark"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(80.dp)
                            ) {
                                repeat(3) {
                                    Text(
                                        text = watermarkLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.rotate(-22f)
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
