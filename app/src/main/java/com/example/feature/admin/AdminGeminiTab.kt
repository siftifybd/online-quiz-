package com.example.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.common.StatusBadge
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.heightIn
import com.example.data.model.AdminGeneratedQuizResult
import com.example.data.model.AdminSolvedSingleQuestion
import com.example.data.model.AiSettingsConfig
import com.example.data.model.IntegrationStatusItem
import com.example.data.model.QuestionGenConfig
import com.example.data.remote.GeminiDiagnosticsSnapshot
import com.example.data.remote.GeminiLiveConnectionState
import com.example.data.remote.GeminiModelCatalog

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GeminiAiAdminSection(
    integrations: List<IntegrationStatusItem>,
    generatedResult: AdminGeneratedQuizResult?,
    solvedSingle: AdminSolvedSingleQuestion?,
    isBusy: Boolean,
    onGenerateAndSolveQuiz: (
        topic: String,
        subjectTitle: String,
        difficulty: String,
        language: String,
        questionCount: Int,
        accessType: String,
        priceBdt: Double,
        rewardBdt: Double,
        publishNow: Boolean
    ) -> Unit,
    onSolveCustomQuestion: (
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String
    ) -> Unit,
    onClearAiResults: () -> Unit,
    aiSettingsConfig: AiSettingsConfig = AiSettingsConfig(),
    onSaveAiSettings: (AiSettingsConfig) -> Unit = {},
    questionGenConfig: QuestionGenConfig = QuestionGenConfig(),
    geminiDiagnostics: GeminiDiagnosticsSnapshot = GeminiDiagnosticsSnapshot(),
    onOpenQuestionConfig: () -> Unit = {},
    onOpenGeminiLiveSettings: () -> Unit = {}
) {
    val s = strings()
    val geminiStatus = integrations.firstOrNull { it.provider == "gemini" || it.id == "gemini" }

    var topic by remember { mutableStateOf("") }
    var subjectTitle by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf(questionGenConfig.difficulty.ifBlank { aiSettingsConfig.defaultDifficulty.ifBlank { "medium" } }) }
    var languageMode by remember { mutableStateOf(questionGenConfig.language.ifBlank { aiSettingsConfig.defaultLanguage.ifBlank { "bilingual" } }) }
    var count by remember { mutableIntStateOf(questionGenConfig.questionCount.coerceIn(1, 10)) }
    var accessType by remember { mutableStateOf("free") }
    var priceInput by remember { mutableStateOf("50") }
    var rewardInput by remember { mutableStateOf("20") }
    var publishNow by remember { mutableStateOf(true) }

    var cfgEnabled by remember { mutableStateOf(aiSettingsConfig.aiEnabled) }
    var cfgModel by remember { mutableStateOf(aiSettingsConfig.defaultModel) }
    var cfgDifficulty by remember { mutableStateOf(aiSettingsConfig.defaultDifficulty) }
    var cfgLanguage by remember { mutableStateOf(aiSettingsConfig.defaultLanguage) }
    var cfgMarks by remember { mutableStateOf(aiSettingsConfig.defaultMarks.toString()) }
    var cfgPromptPrefix by remember { mutableStateOf(aiSettingsConfig.customPromptPrefix) }
    var cfgRequireExplanations by remember { mutableStateOf(aiSettingsConfig.requireExplanations) }

    LaunchedEffect(questionGenConfig) {
        count = questionGenConfig.questionCount.coerceIn(1, 10)
        difficulty = questionGenConfig.difficulty
        languageMode = questionGenConfig.language
    }

    LaunchedEffect(aiSettingsConfig) {
        cfgEnabled = aiSettingsConfig.aiEnabled
        cfgModel = aiSettingsConfig.defaultModel
        cfgDifficulty = aiSettingsConfig.defaultDifficulty
        cfgLanguage = aiSettingsConfig.defaultLanguage
        cfgMarks = aiSettingsConfig.defaultMarks.toString()
        cfgPromptPrefix = aiSettingsConfig.customPromptPrefix
        cfgRequireExplanations = aiSettingsConfig.requireExplanations
    }

    var singleQuestion by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Dedicated Navigation Bar for Question Configuration & Gemini Live & AI Settings
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenQuestionConfig,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("open_question_config_btn")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.openQuestionConfigBtn, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onOpenGeminiLiveSettings,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("open_gemini_live_settings_btn")
                    ) {
                        Icon(Icons.Rounded.Cable, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.openGeminiLiveSettingsBtn, fontWeight = FontWeight.SemiBold)
                    }
                }
                val perQLabel = if (questionGenConfig.perQuestionTimerEnabled) {
                    "${questionGenConfig.effectivePerQuestionSeconds()}s/Q"
                } else {
                    "No per-Q timer"
                }
                Text(
                    text = "Active Config: ${questionGenConfig.questionCount} Qs • $perQLabel • Total ${questionGenConfig.effectiveTotalExamSeconds()}s • ${questionGenConfig.answerPolicy} • ${questionGenConfig.generationMode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Section 1: Quiz Generator & Auto-Solver
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.geminiAiStudioTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    val liveConnected = geminiDiagnostics.liveState == GeminiLiveConnectionState.CONNECTED ||
                        geminiStatus?.status == "connected"
                    StatusBadge(
                        label = if (geminiDiagnostics.liveState != GeminiLiveConnectionState.NOT_CONFIGURED) {
                            geminiDiagnostics.liveState.name
                        } else {
                            (geminiStatus?.status ?: "not_configured").uppercase()
                        },
                        containerColor = if (liveConnected) QuizSemanticColors.Correct.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (liveConnected) QuizSemanticColors.Correct else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                Text(s.adminAiStudioSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text(s.quizTopicHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_ai_topic_input")
                )

                OutlinedTextField(
                    value = subjectTitle,
                    onValueChange = { subjectTitle = it },
                    label = { Text("${s.subjectsTitle} (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_ai_subject_input")
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("easy" to s.difficultyEasy, "medium" to s.difficultyMedium, "hard" to s.difficultyHard).forEach { (id, label) ->
                        FilterChip(selected = difficulty == id, onClick = { difficulty = id }, label = { Text(label) })
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("bilingual" to "EN + বাংলা", "en" to "English", "bn" to "বাংলা").forEach { (id, label) ->
                        FilterChip(selected = languageMode == id, onClick = { languageMode = id }, label = { Text(label) })
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val quickCounts = (listOf(1, 3, 5, 10, questionGenConfig.questionCount.coerceIn(1, 10))).distinct().sorted()
                    quickCounts.forEach { cnt ->
                        FilterChip(
                            selected = count == cnt,
                            onClick = { count = cnt },
                            label = { Text("$cnt ${s.questionsLabel}") }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = accessType == "free",
                        onClick = { accessType = "free" },
                        label = { Text(s.filterFree) }
                    )
                    FilterChip(
                        selected = accessType == "paid_pack",
                        onClick = { accessType = "paid_pack" },
                        label = { Text(s.paidPackLabel) }
                    )
                }

                if (accessType == "paid_pack") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceInput,
                            onValueChange = { priceInput = it },
                            label = { Text("Price (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rewardInput,
                            onValueChange = { rewardInput = it },
                            label = { Text("${s.rewardPrizeLabel} (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.publishQuizNowLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = publishNow, onCheckedChange = { publishNow = it })
                }

                Button(
                    onClick = {
                        onGenerateAndSolveQuiz(
                            topic,
                            subjectTitle,
                            difficulty,
                            languageMode,
                            count,
                            accessType,
                            priceInput.toDoubleOrNull() ?: 0.0,
                            rewardInput.toDoubleOrNull() ?: 0.0,
                            publishNow
                        )
                    },
                    enabled = !isBusy && topic.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_ai_generate_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.generateAndSolveBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Generated & Auto-Solved Output Card
        if (generatedResult != null) {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, QuizSemanticColors.Correct.copy(alpha = 0.4f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth().testTag("admin_ai_generated_result_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.solvedResultTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = QuizSemanticColors.Correct)
                            Text(
                                "${generatedResult.title} • ${generatedResult.sheetCode} (${generatedResult.status.uppercase()})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onClearAiResults) {
                            Icon(Icons.Rounded.Close, contentDescription = s.clearLabel)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${generatedResult.questionCount} ${s.solvedQuestionsReadyLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(
                            label = if (generatedResult.transport.contains("WebSocket", ignoreCase = true)) {
                                s.wsTransportLabel
                            } else {
                                generatedResult.transport
                            },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    generatedResult.solvedQuestions.forEach { item ->
                        HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Q${item.number}. ${item.questionTextEn}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(6.dp))
                                StatusBadge(
                                    label = "${s.correctLabel}: ${item.correctOption}",
                                    containerColor = QuizSemanticColors.Correct.copy(alpha = 0.18f),
                                    contentColor = QuizSemanticColors.Correct
                                )
                            }
                            if (item.questionTextBn.isNotBlank()) {
                                Text(item.questionTextBn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "A) ${item.optionAEn}  •  B) ${item.optionBEn}\nC) ${item.optionCEn}  •  D) ${item.optionDEn}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (item.explanationEn.isNotBlank()) {
                                Text(
                                    "${s.explanationLabel}: ${item.explanationEn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (item.explanationBn.isNotBlank()) {
                                Text(
                                    item.explanationBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Custom Question Auto-Solver
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.solveCustomQuestionBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = singleQuestion,
                    onValueChange = { singleQuestion = it },
                    label = { Text(s.questionInputHint) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("admin_ai_solve_question_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(optA, { optA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(optB, { optB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(optC, { optC = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(optD, { optD = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                OutlinedButton(
                    onClick = { onSolveCustomQuestion(singleQuestion, optA, optB, optC, optD) },
                    enabled = !isBusy && singleQuestion.trim().length >= 5,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_ai_solve_single_btn")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.solveCustomQuestionBtn, fontWeight = FontWeight.Bold)
                }

                if (solvedSingle != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = QuizSemanticColors.Correct.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, QuizSemanticColors.Correct.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth().testTag("admin_ai_solved_single_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    StatusBadge(
                                        label = "${s.correctAnswerLabel}: ${solvedSingle.correctOption}",
                                        containerColor = QuizSemanticColors.Correct,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                    if (solvedSingle.answerText.isNotBlank()) {
                                        Text(solvedSingle.answerText, fontWeight = FontWeight.Bold)
                                    }
                                }
                                StatusBadge(
                                    label = if (solvedSingle.transport.contains("WebSocket", ignoreCase = true)) {
                                        s.wsTransportLabel
                                    } else {
                                        solvedSingle.transport
                                    },
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (solvedSingle.explanationEn.isNotBlank()) {
                                Text(solvedSingle.explanationEn, style = MaterialTheme.typography.bodySmall)
                            }
                            if (solvedSingle.explanationBn.isNotBlank()) {
                                Text(solvedSingle.explanationBn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Section 3: AI Controls & Default Settings
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AI Settings & Generation Policy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Gemini AI Features", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = cfgEnabled, onCheckedChange = { cfgEnabled = it })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (GeminiModelCatalog.LIVE_WEBSOCKET_MODELS.take(1) + GeminiModelCatalog.REST_MODELS).distinct().forEach { model ->
                        FilterChip(
                            selected = cfgModel == model,
                            onClick = { cfgModel = model },
                            label = { Text(model) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("easy", "medium", "hard").forEach { diff ->
                        FilterChip(
                            selected = cfgDifficulty == diff,
                            onClick = { cfgDifficulty = diff },
                            label = { Text("Default: $diff") }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("bilingual", "en", "bn").forEach { langId ->
                        FilterChip(
                            selected = cfgLanguage == langId,
                            onClick = { cfgLanguage = langId },
                            label = { Text("Lang: $langId") }
                        )
                    }
                }
                OutlinedTextField(
                    value = cfgMarks,
                    onValueChange = { cfgMarks = it },
                    label = { Text("Default Marks per Question") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cfgPromptPrefix,
                    onValueChange = { cfgPromptPrefix = it },
                    label = { Text("Custom System Prompt Prefix") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Require Explanations", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = cfgRequireExplanations, onCheckedChange = { cfgRequireExplanations = it })
                }
                Button(
                    onClick = {
                        onSaveAiSettings(
                            aiSettingsConfig.copy(
                                aiEnabled = cfgEnabled,
                                defaultModel = cfgModel,
                                customPromptPrefix = cfgPromptPrefix.trim(),
                                defaultDifficulty = cfgDifficulty,
                                defaultLanguage = cfgLanguage,
                                defaultMarks = cfgMarks.toDoubleOrNull() ?: 1.0,
                                requireExplanations = cfgRequireExplanations
                            )
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("admin_save_ai_settings_btn")
                ) {
                    Text(s.saveBtn)
                }
            }
        }
    }
}
