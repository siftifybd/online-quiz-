package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.data.model.QuestionGenConfig
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminQuestionConfigScreen(
    initialConfig: QuestionGenConfig,
    isBusy: Boolean = false,
    onApply: (QuestionGenConfig) -> Unit,
    onResetDefaults: () -> Unit,
    onBack: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    BackHandler(onBack = onBack)

    var questionCount by remember { mutableIntStateOf(initialConfig.questionCount.coerceIn(1, 10)) }
    var perQuestionTimerEnabled by remember { mutableStateOf(initialConfig.perQuestionTimerEnabled) }
    var perQuestionSeconds by remember { mutableIntStateOf(initialConfig.perQuestionSeconds.coerceIn(5, 300)) }
    var customPerQuestionInput by remember {
        mutableStateOf(
            if (initialConfig.perQuestionSeconds in QuestionGenConfig.TIME_PRESETS_SECONDS) ""
            else initialConfig.perQuestionSeconds.toString()
        )
    }
    var customTotalInput by remember {
        mutableStateOf(initialConfig.totalDurationCustomSeconds?.toString().orEmpty())
    }
    var autoAdvanceTimeout by remember { mutableStateOf(initialConfig.autoAdvanceOnQuestionTimeout) }
    var markTimeoutSkipped by remember { mutableStateOf(initialConfig.markTimeoutUnansweredAsSkipped) }
    var allowBackNav by remember { mutableStateOf(initialConfig.allowQuestionBackNav) }
    var answerPolicy by remember { mutableStateOf(initialConfig.answerPolicy) }
    var randomizeOrder by remember { mutableStateOf(initialConfig.randomizeQuestionOrder) }
    var randomizeOptions by remember { mutableStateOf(initialConfig.randomizeOptions) }
    var difficulty by remember { mutableStateOf(initialConfig.difficulty) }
    var language by remember { mutableStateOf(initialConfig.language) }
    var marksInput by remember { mutableStateOf(initialConfig.marksPerQuestion.toString()) }
    var negMarksInput by remember { mutableStateOf(initialConfig.negativeMarks.toString()) }
    var passPct by remember { mutableDoubleStateOf(initialConfig.passPercentage.coerceIn(1, 100).toDouble()) }
    var delayedResult by remember { mutableStateOf(initialConfig.delayedResultRelease) }
    var certificateEnabled by remember { mutableStateOf(initialConfig.certificateEnabled) }
    var generationMode by remember { mutableStateOf(initialConfig.generationMode) }

    fun loadFrom(cfg: QuestionGenConfig) {
        val norm = cfg.normalized()
        questionCount = norm.questionCount
        perQuestionTimerEnabled = norm.perQuestionTimerEnabled
        perQuestionSeconds = norm.perQuestionSeconds
        customPerQuestionInput = if (norm.perQuestionSeconds in QuestionGenConfig.TIME_PRESETS_SECONDS) ""
        else norm.perQuestionSeconds.toString()
        customTotalInput = norm.totalDurationCustomSeconds?.toString().orEmpty()
        autoAdvanceTimeout = norm.autoAdvanceOnQuestionTimeout
        markTimeoutSkipped = norm.markTimeoutUnansweredAsSkipped
        allowBackNav = norm.allowQuestionBackNav
        answerPolicy = norm.answerPolicy
        randomizeOrder = norm.randomizeQuestionOrder
        randomizeOptions = norm.randomizeOptions
        difficulty = norm.difficulty
        language = norm.language
        marksInput = norm.marksPerQuestion.toString()
        negMarksInput = norm.negativeMarks.toString()
        passPct = norm.passPercentage.toDouble()
        delayedResult = norm.delayedResultRelease
        certificateEnabled = norm.certificateEnabled
        generationMode = norm.generationMode
    }

    LaunchedEffect(initialConfig) {
        loadFrom(initialConfig)
    }

    val customSecParsed = customPerQuestionInput.trim().toIntOrNull()
    val customSecError = perQuestionTimerEnabled && customPerQuestionInput.isNotBlank() &&
        (customSecParsed == null || customSecParsed !in 5..300)
    val effectivePerSec = if (perQuestionTimerEnabled) {
        customSecParsed?.takeIf { it in 5..300 } ?: perQuestionSeconds.coerceIn(5, 300)
    } else {
        0
    }

    val customTotalParsed = customTotalInput.trim().toIntOrNull()
    val customTotalError = customTotalInput.isNotBlank() &&
        (customTotalParsed == null || customTotalParsed !in 5..14400)

    val autoCalculatedSeconds = if (perQuestionTimerEnabled) {
        questionCount * effectivePerSec.toLong()
    } else {
        questionCount * 60L
    }
    val effectiveTotalSeconds = customTotalParsed?.takeIf { it in 5..14400 }?.toLong() ?: autoCalculatedSeconds

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.questionConfigTitle, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("qc_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = s.questionConfigSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Question Count (1..10)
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
                            Text(
                                text = s.questionCountSliderLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            StatusBadge(
                                label = "${formatNumberForLanguage(questionCount, lang)} ${s.questionsLabel}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { if (questionCount > 1) questionCount -= 1 },
                                enabled = questionCount > 1,
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("qc_count_minus")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease question count")
                            }
                            Slider(
                                value = questionCount.toFloat(),
                                onValueChange = { questionCount = it.roundToInt().coerceIn(1, 10) },
                                valueRange = 1f..10f,
                                steps = 8,
                                modifier = Modifier.weight(1f).testTag("qc_count_slider")
                            )
                            FilledTonalIconButton(
                                onClick = { if (questionCount < 10) questionCount += 1 },
                                enabled = questionCount < 10,
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("qc_count_plus")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase question count")
                            }
                        }
                    }
                }

                // Per-question timer + duration
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(s.enablePerQuestionTimerLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = perQuestionTimerEnabled,
                                onCheckedChange = { perQuestionTimerEnabled = it },
                                modifier = Modifier.testTag("qc_per_question_timer_switch")
                            )
                        }

                        if (perQuestionTimerEnabled) {
                            Text(s.perQuestionTimeLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuestionGenConfig.TIME_PRESETS_SECONDS.forEach { preset ->
                                    val selected = customPerQuestionInput.isBlank() && perQuestionSeconds == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            perQuestionSeconds = preset
                                            customPerQuestionInput = ""
                                        },
                                        label = { Text("${preset}s") },
                                        modifier = Modifier.testTag("qc_preset_$preset")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = customPerQuestionInput,
                                onValueChange = { raw ->
                                    val digits = raw.filter(Char::isDigit).take(3)
                                    customPerQuestionInput = digits
                                    digits.toIntOrNull()?.takeIf { it in 5..300 }?.let { perQuestionSeconds = it }
                                },
                                label = { Text(s.customSecondsLabel) },
                                singleLine = true,
                                isError = customSecError,
                                supportingText = if (customSecError) {
                                    { Text("Enter 5 to 300 seconds") }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("qc_custom_seconds_input")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth().testTag("qc_duration_summary_card")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(s.calculatedDurationLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "$questionCount × ${if (perQuestionTimerEnabled) "${effectivePerSec}s" else "60s"} = ${autoCalculatedSeconds}s (Effective: ${effectiveTotalSeconds}s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        OutlinedTextField(
                            value = customTotalInput,
                            onValueChange = { customTotalInput = it.filter(Char::isDigit).take(5) },
                            label = { Text(s.customTotalDurationLabel) },
                            singleLine = true,
                            isError = customTotalError,
                            supportingText = if (customTotalError) {
                                { Text("Enter 5 to 14400 seconds or leave blank") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("qc_custom_total_input")
                        )

                        HorizontalDivider()

                        ConfigSwitchRow(
                            label = s.autoAdvanceTimeoutLabel,
                            checked = autoAdvanceTimeout,
                            onCheckedChange = { autoAdvanceTimeout = it },
                            testTag = "qc_auto_advance_switch"
                        )
                        ConfigSwitchRow(
                            label = s.markTimeoutSkippedLabel,
                            checked = markTimeoutSkipped,
                            onCheckedChange = { markTimeoutSkipped = it },
                            testTag = "qc_timeout_skipped_switch"
                        )
                        ConfigSwitchRow(
                            label = s.allowBackNavConfigLabel,
                            checked = allowBackNav,
                            onCheckedChange = { allowBackNav = it },
                            testTag = "qc_back_nav_switch"
                        )
                    }
                }

                // Randomization, Mode, Difficulty, Language, Answer Policy
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ConfigSwitchRow(
                            label = s.randomizeOrderLabel,
                            checked = randomizeOrder,
                            onCheckedChange = { randomizeOrder = it },
                            testTag = "qc_randomize_order_switch"
                        )
                        ConfigSwitchRow(
                            label = s.randomizeOptionsLabel,
                            checked = randomizeOptions,
                            onCheckedChange = { randomizeOptions = it },
                            testTag = "qc_randomize_options_switch"
                        )

                        HorizontalDivider()

                        Text(s.answerPolicyLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = answerPolicy == "editable_until_submit",
                                onClick = { answerPolicy = "editable_until_submit" },
                                label = { Text("Editable Until Submit") },
                                modifier = Modifier.testTag("qc_policy_editable")
                            )
                            FilterChip(
                                selected = answerPolicy == "lock_on_first_select",
                                onClick = { answerPolicy = "lock_on_first_select" },
                                label = { Text("Lock on First Select") },
                                modifier = Modifier.testTag("qc_policy_lock")
                            )
                        }

                        Text(s.generationModeLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = generationMode == "common_bank_randomized",
                                onClick = { generationMode = "common_bank_randomized" },
                                label = { Text(s.generationModeCommon) },
                                modifier = Modifier.testTag("qc_mode_common")
                            )
                            FilterChip(
                                selected = generationMode == "personalized_bank",
                                onClick = { generationMode = "personalized_bank" },
                                label = { Text(s.generationModePersonalized) },
                                modifier = Modifier.testTag("qc_mode_personalized")
                            )
                        }

                        Text("Difficulty", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("easy" to s.difficultyEasy, "medium" to s.difficultyMedium, "hard" to s.difficultyHard).forEach { (id, lbl) ->
                                FilterChip(selected = difficulty == id, onClick = { difficulty = id }, label = { Text(lbl) })
                            }
                        }

                        Text(s.languageLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("bilingual" to "EN + বাংলা", "en" to "English", "bn" to "বাংলা").forEach { (id, lbl) ->
                                FilterChip(selected = language == id, onClick = { language = id }, label = { Text(lbl) })
                            }
                        }
                    }
                }

                // Grading & Release
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = marksInput,
                                onValueChange = { marksInput = it },
                                label = { Text(s.marksPerQuestionLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("qc_marks_input")
                            )
                            OutlinedTextField(
                                value = negMarksInput,
                                onValueChange = { negMarksInput = it },
                                label = { Text(s.negativeMarksInputLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("qc_negative_marks_input")
                            )
                        }

                        Text("${s.passPercentageLabel}: ${passPct.roundToInt()}%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Slider(
                            value = passPct.toFloat(),
                            onValueChange = { passPct = it.roundToInt().coerceIn(1, 100).toDouble() },
                            valueRange = 10f..100f,
                            modifier = Modifier.fillMaxWidth().testTag("qc_pass_pct_slider")
                        )

                        ConfigSwitchRow(
                            label = s.delayedResultLabel,
                            checked = delayedResult,
                            onCheckedChange = { delayedResult = it },
                            testTag = "qc_delayed_result_switch"
                        )
                        ConfigSwitchRow(
                            label = s.certificateEnabledLabel,
                            checked = certificateEnabled,
                            onCheckedChange = { certificateEnabled = it },
                            testTag = "qc_certificate_switch"
                        )
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            loadFrom(QuestionGenConfig())
                            onResetDefaults()
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("qc_reset_btn")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.resetDefaultsBtn)
                    }
                    Button(
                        onClick = {
                            val built = QuestionGenConfig(
                                questionCount = questionCount.coerceIn(1, 10),
                                perQuestionTimerEnabled = perQuestionTimerEnabled,
                                perQuestionSeconds = effectivePerSec.coerceIn(5, 300),
                                totalDurationCustomSeconds = customTotalParsed?.takeIf { it in 5..14400 },
                                autoAdvanceOnQuestionTimeout = autoAdvanceTimeout,
                                markTimeoutUnansweredAsSkipped = markTimeoutSkipped,
                                allowQuestionBackNav = allowBackNav,
                                answerPolicy = answerPolicy,
                                randomizeQuestionOrder = randomizeOrder,
                                randomizeOptions = randomizeOptions,
                                difficulty = difficulty,
                                language = language,
                                marksPerQuestion = (marksInput.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.5),
                                negativeMarks = (negMarksInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                passPercentage = passPct.roundToInt().coerceIn(1, 100),
                                delayedResultRelease = delayedResult,
                                certificateEnabled = certificateEnabled,
                                generationMode = generationMode
                            ).normalized()
                            onApply(built)
                        },
                        enabled = !isBusy && !customSecError && !customTotalError,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("qc_apply_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.applyConfigBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
