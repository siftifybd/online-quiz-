package com.example.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.common.EmptyStateView
import com.example.core.common.StatusBadge
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.AdminQuestionItem
import com.example.data.model.CategoryItem
import com.example.data.model.QuizAssignmentRecord
import com.example.data.model.QuizResult
import com.example.data.model.QuizSession
import com.example.data.model.QuizSheet
import com.example.feature.main.AppViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminCategoriesAndBankSection(
    categories: List<CategoryItem>,
    quizSheets: List<QuizSheet>,
    bankQuestions: List<AdminQuestionItem>,
    isBusy: Boolean,
    onSaveCategory: (
        categoryId: String?,
        nameEn: String,
        nameBn: String,
        descriptionEn: String,
        descriptionBn: String,
        iconName: String,
        order: Long,
        archived: Boolean
    ) -> Unit,
    onLoadBankQuestions: (bankId: String) -> Unit,
    onSaveQuestion: (AdminQuestionItem, QuizSheet?) -> Unit,
    onBulkImportCsv: (QuizSheet, String) -> Unit
) {
    val s = strings()

    // Category form state
    var editingCatId by remember { mutableStateOf<String?>(null) }
    var catNameEn by remember { mutableStateOf("") }
    var catNameBn by remember { mutableStateOf("") }
    var catDescEn by remember { mutableStateOf("") }
    var catDescBn by remember { mutableStateOf("") }
    var catOrder by remember { mutableStateOf("1") }
    var catArchived by remember { mutableStateOf(false) }

    // Question bank state
    var selectedSheetId by remember { mutableStateOf(quizSheets.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(quizSheets) {
        if ((selectedSheetId.isBlank() || quizSheets.none { it.id == selectedSheetId }) && quizSheets.isNotEmpty()) {
            selectedSheetId = quizSheets.first().id
        }
    }
    val selectedSheet = remember(quizSheets, selectedSheetId) {
        quizSheets.firstOrNull { it.id == selectedSheetId } ?: quizSheets.firstOrNull()
    }
    LaunchedEffect(selectedSheet?.id, selectedSheet?.bankId) {
        val bankId = selectedSheet?.bankId.orEmpty()
        if (bankId.isNotBlank()) {
            onLoadBankQuestions(bankId)
        }
    }

    var editingQId by remember { mutableStateOf("") }
    var qTextEn by remember { mutableStateOf("") }
    var qTextBn by remember { mutableStateOf("") }
    var optAEn by remember { mutableStateOf("") }
    var optBEn by remember { mutableStateOf("") }
    var optCEn by remember { mutableStateOf("") }
    var optDEn by remember { mutableStateOf("") }
    var optABn by remember { mutableStateOf("") }
    var optBBn by remember { mutableStateOf("") }
    var optCBn by remember { mutableStateOf("") }
    var optDBn by remember { mutableStateOf("") }
    var expEn by remember { mutableStateOf("") }
    var expBn by remember { mutableStateOf("") }
    var correctOpt by remember { mutableStateOf("A") }
    var difficulty by remember { mutableStateOf("medium") }
    var marksInput by remember { mutableStateOf("1.0") }
    var negMarksInput by remember { mutableStateOf("0.0") }
    var qualityFlag by remember { mutableStateOf("") }
    var reviewComment by remember { mutableStateOf("") }

    // CSV import state
    var csvText by remember { mutableStateOf("") }
    val parsedPreviewCount = remember(csvText) { AppViewModel.parseCsvQuestions(csvText).size }

    fun resetQuestionEditor() {
        editingQId = ""
        qTextEn = ""
        qTextBn = ""
        optAEn = ""
        optBEn = ""
        optCEn = ""
        optDEn = ""
        optABn = ""
        optBBn = ""
        optCBn = ""
        optDBn = ""
        expEn = ""
        expBn = ""
        correctOpt = "A"
        difficulty = "medium"
        marksInput = "1.0"
        negMarksInput = "0.0"
        qualityFlag = ""
        reviewComment = ""
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Category CRUD
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "${s.adminCategoriesBankTab} (${categories.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = catNameEn,
                    onValueChange = { catNameEn = it },
                    label = { Text("Category Name (EN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_category_name_input")
                )
                OutlinedTextField(
                    value = catNameBn,
                    onValueChange = { catNameBn = it },
                    label = { Text("Category Name (BN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = catDescEn,
                    onValueChange = { catDescEn = it },
                    label = { Text("Description (EN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = catOrder,
                        onValueChange = { catOrder = it },
                        label = { Text("Order") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text("Archived", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = catArchived, onCheckedChange = { catArchived = it })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSaveCategory(
                                editingCatId,
                                catNameEn,
                                catNameBn.ifBlank { catNameEn },
                                catDescEn,
                                catDescBn.ifBlank { catDescEn },
                                "category",
                                catOrder.toLongOrNull() ?: 1L,
                                catArchived
                            )
                            editingCatId = null
                            catNameEn = ""
                            catNameBn = ""
                            catDescEn = ""
                            catDescBn = ""
                        },
                        enabled = !isBusy && catNameEn.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("admin_save_category_btn")
                    ) {
                        Text(if (editingCatId == null) "Save Category" else "Update Category")
                    }
                    if (editingCatId != null) {
                        OutlinedButton(
                            onClick = {
                                editingCatId = null
                                catNameEn = ""
                                catNameBn = ""
                                catDescEn = ""
                                catDescBn = ""
                                catArchived = false
                            }
                        ) {
                            Text(s.cancel)
                        }
                    }
                }

                if (categories.isNotEmpty()) {
                    HorizontalDivider()
                    categories.forEach { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${cat.nameEn}${if (cat.nameBn.isNotBlank()) " / ${cat.nameBn}" else ""}",
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Order ${cat.order}${if (cat.archived) " • ARCHIVED" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingCatId = cat.id
                                    catNameEn = cat.nameEn
                                    catNameBn = cat.nameBn
                                    catDescEn = cat.descriptionEn
                                    catDescBn = cat.descriptionBn
                                    catOrder = cat.order.toString()
                                    catArchived = cat.archived
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit category")
                            }
                        }
                    }
                }
            }
        }

        // 2. Question Bank Editor + CSV Bulk Import
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "Question Bank Editor (${bankQuestions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (quizSheets.isEmpty()) {
                    EmptyStateView(s.emptyTitle, "Create a Quiz Sheet first to manage its question bank.")
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quizSheets.forEach { sheet ->
                            FilterChip(
                                selected = selectedSheet?.id == sheet.id,
                                onClick = {
                                    selectedSheetId = sheet.id
                                    resetQuestionEditor()
                                    if (sheet.bankId.isNotBlank()) onLoadBankQuestions(sheet.bankId)
                                },
                                label = { Text("${sheet.titleEn.take(22)} (${sheet.sheetCode})") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = qTextEn,
                        onValueChange = { qTextEn = it },
                        label = { Text("Question Prompt (EN)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_bank_q_input")
                    )
                    OutlinedTextField(
                        value = qTextBn,
                        onValueChange = { qTextBn = it },
                        label = { Text("Question Prompt (BN)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(optAEn, { optAEn = it }, label = { Text("Option A (EN)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(optBEn, { optBEn = it }, label = { Text("Option B (EN)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(optCEn, { optCEn = it }, label = { Text("Option C (EN)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(optDEn, { optDEn = it }, label = { Text("Option D (EN)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(optABn, { optABn = it }, label = { Text("Option A (BN)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(optBBn, { optBBn = it }, label = { Text("Option B (BN)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(optCBn, { optCBn = it }, label = { Text("Option C (BN)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(optDBn, { optDBn = it }, label = { Text("Option D (BN)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A", "B", "C", "D").forEach { opt ->
                            FilterChip(
                                selected = correctOpt == opt,
                                onClick = { correctOpt = opt },
                                label = { Text("Ans: $opt") }
                            )
                        }
                        listOf("easy", "medium", "hard").forEach { diff ->
                            FilterChip(
                                selected = difficulty == diff,
                                onClick = { difficulty = diff },
                                label = { Text(diff.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = marksInput,
                            onValueChange = { marksInput = it },
                            label = { Text("Marks") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = negMarksInput,
                            onValueChange = { negMarksInput = it },
                            label = { Text("Negative") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = expEn,
                        onValueChange = { expEn = it },
                        label = { Text("Explanation (EN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = expBn,
                        onValueChange = { expBn = it },
                        label = { Text("Explanation (BN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qualityFlag,
                            onValueChange = { qualityFlag = it },
                            label = { Text("Quality Flag") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reviewComment,
                            onValueChange = { reviewComment = it },
                            label = { Text("Review Note") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val targetSheet = selectedSheet ?: return@Button
                                onSaveQuestion(
                                    AdminQuestionItem(
                                        id = editingQId,
                                        subjectId = targetSheet.subjectId,
                                        bankId = targetSheet.bankId,
                                        questionTextEn = qTextEn.trim(),
                                        questionTextBn = qTextBn.trim().ifBlank { qTextEn.trim() },
                                        optionAEn = optAEn.trim(),
                                        optionBEn = optBEn.trim(),
                                        optionCEn = optCEn.trim(),
                                        optionDEn = optDEn.trim(),
                                        optionABn = optABn.trim().ifBlank { optAEn.trim() },
                                        optionBBn = optBBn.trim().ifBlank { optBEn.trim() },
                                        optionCBn = optCBn.trim().ifBlank { optCEn.trim() },
                                        optionDBn = optDBn.trim().ifBlank { optDEn.trim() },
                                        explanationEn = expEn.trim(),
                                        explanationBn = expBn.trim().ifBlank { expEn.trim() },
                                        correctOption = correctOpt,
                                        difficulty = difficulty,
                                        marks = marksInput.toDoubleOrNull() ?: 1.0,
                                        negativeMarks = negMarksInput.toDoubleOrNull() ?: 0.0,
                                        qualityFlag = qualityFlag.trim(),
                                        reviewComment = reviewComment.trim(),
                                        status = "approved"
                                    ),
                                    targetSheet
                                )
                                resetQuestionEditor()
                            },
                            enabled = !isBusy && selectedSheet != null && qTextEn.isNotBlank() && optAEn.isNotBlank() && optBEn.isNotBlank(),
                            modifier = Modifier.weight(1f).testTag("admin_save_bank_question_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (editingQId.isBlank()) "Save Question" else "Update Question")
                        }
                        if (editingQId.isNotBlank()) {
                            OutlinedButton(onClick = { resetQuestionEditor() }) {
                                Text(s.cancel)
                            }
                        }
                    }

                    if (bankQuestions.isNotEmpty()) {
                        HorizontalDivider()
                        bankQuestions.take(25).forEach { q ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(q.questionTextEn, fontWeight = FontWeight.Medium, maxLines = 2)
                                    Text(
                                        "Ans: ${q.correctOption} • ${q.difficulty.uppercase()} • ${q.status}${if (q.qualityFlag.isNotBlank()) " • ${q.qualityFlag}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingQId = q.id
                                        qTextEn = q.questionTextEn
                                        qTextBn = q.questionTextBn
                                        optAEn = q.optionAEn
                                        optBEn = q.optionBEn
                                        optCEn = q.optionCEn
                                        optDEn = q.optionDEn
                                        optABn = q.optionABn
                                        optBBn = q.optionBBn
                                        optCBn = q.optionCBn
                                        optDBn = q.optionDBn
                                        expEn = q.explanationEn
                                        expBn = q.explanationBn
                                        correctOpt = q.correctOption.ifBlank { "A" }
                                        difficulty = q.difficulty.ifBlank { "medium" }
                                        marksInput = q.marks.toString()
                                        negMarksInput = q.negativeMarks.toString()
                                        qualityFlag = q.qualityFlag
                                        reviewComment = q.reviewComment
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit question")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. CSV Bulk Import
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.csvBulkImportTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Format: Question,OptionA,OptionB,OptionC,OptionD,Correct(A-D),Explanation,Difficulty",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it },
                    label = { Text("Paste CSV rows") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("admin_csv_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Parsed valid rows: $parsedPreviewCount",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (parsedPreviewCount > 0) QuizSemanticColors.Correct else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            val target = selectedSheet ?: return@Button
                            onBulkImportCsv(target, csvText)
                            csvText = ""
                        },
                        enabled = !isBusy && selectedSheet != null && parsedPreviewCount > 0,
                        modifier = Modifier.testTag("admin_csv_import_btn")
                    ) {
                        Text(s.importCsvBtn)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminLookupAndModerationSection(
    quizSheets: List<QuizSheet>,
    allResults: List<QuizResult>,
    allAssignments: List<QuizAssignmentRecord>,
    activeSessions: List<QuizSession>,
    isBusy: Boolean,
    onModerateResult: (resultId: String, suspended: Boolean, reason: String) -> Unit,
    onUpdateSheetExamRules: (
        sheetId: String,
        perQuestionSeconds: Long,
        autoAdvanceOnQuestionTimeout: Boolean,
        allowQuestionBackNav: Boolean,
        secureScreenEnabled: Boolean,
        watermarkEnabled: Boolean,
        allowReportDownload: Boolean,
        generationMode: String
    ) -> Unit
) {
    val s = strings()
    var lookupInput by remember { mutableStateOf("") }
    var submittedQuery by remember { mutableStateOf("") }
    var moderationReason by remember { mutableStateOf("Admin review") }

    // Per-sheet exam rule editor
    var ruleSheetId by remember { mutableStateOf(quizSheets.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(quizSheets) {
        if ((ruleSheetId.isBlank() || quizSheets.none { it.id == ruleSheetId }) && quizSheets.isNotEmpty()) {
            ruleSheetId = quizSheets.first().id
        }
    }
    val ruleSheet = remember(quizSheets, ruleSheetId) {
        quizSheets.firstOrNull { it.id == ruleSheetId } ?: quizSheets.firstOrNull()
    }
    var perQSec by remember(ruleSheet?.id) { mutableStateOf((ruleSheet?.perQuestionSeconds ?: 0L).toString()) }
    var autoAdvance by remember(ruleSheet?.id) { mutableStateOf(ruleSheet?.autoAdvanceOnQuestionTimeout ?: true) }
    var allowBackNav by remember(ruleSheet?.id) { mutableStateOf(ruleSheet?.allowQuestionBackNav ?: true) }
    var secureScreen by remember(ruleSheet?.id) { mutableStateOf(ruleSheet?.secureScreenEnabled ?: true) }
    var watermark by remember(ruleSheet?.id) { mutableStateOf(ruleSheet?.watermarkEnabled ?: true) }
    var allowReport by remember(ruleSheet?.id) { mutableStateOf(ruleSheet?.allowReportDownload ?: true) }
    var genMode by remember(ruleSheet?.id) { mutableStateOf(ruleSheet?.generationMode ?: "common") }

    val q = submittedQuery.trim()
    val matchedSheets = remember(quizSheets, q) {
        if (q.isBlank()) emptyList()
        else quizSheets.filter {
            it.sheetCode.contains(q, true) || it.id.contains(q, true) || it.titleEn.contains(q, true)
        }
    }
    val matchedAssignments = remember(allAssignments, q) {
        if (q.isBlank()) emptyList()
        else allAssignments.filter {
            it.generatedSheetNumber.contains(q, true) ||
                it.sheetCode.contains(q, true) ||
                it.userId.contains(q, true) ||
                it.sessionId.contains(q, true) ||
                it.id.contains(q, true)
        }
    }
    val matchedSessions = remember(activeSessions, q) {
        if (q.isBlank()) emptyList()
        else activeSessions.filter {
            it.id.contains(q, true) ||
                it.userId.contains(q, true) ||
                it.sheetCode.contains(q, true) ||
                it.generatedSheetNumber.contains(q, true)
        }
    }
    val visibleResults = remember(allResults, q) {
        if (q.isBlank()) {
            allResults.sortedByDescending { it.percentage }.take(25)
        } else {
            allResults.filter {
                it.id.contains(q, true) ||
                    it.verificationCode.contains(q, true) ||
                    it.generatedSheetNumber.contains(q, true) ||
                    it.userId.contains(q, true) ||
                    it.sheetCode.contains(q, true)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Exact ID / Sheet Code Lookup
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.adminLookupModerationTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = lookupInput,
                    onValueChange = { lookupInput = it },
                    label = { Text(s.lookupByCodeOrIdHint) },
                    singleLine = true,
                    trailingIcon = {
                        if (lookupInput.isNotEmpty()) {
                            IconButton(onClick = { lookupInput = ""; submittedQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = s.clearLabel)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_lookup_input")
                )
                Button(
                    onClick = { submittedQuery = lookupInput.trim() },
                    modifier = Modifier.fillMaxWidth().testTag("admin_lookup_btn")
                ) {
                    Text(s.searchLookupBtn)
                }

                if (q.isNotBlank()) {
                    Text(
                        "Matches: ${matchedSheets.size} sheets • ${matchedAssignments.size} assignments • ${matchedSessions.size} sessions • ${visibleResults.size} results",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    matchedSheets.take(5).forEach { sh ->
                        Text(
                            "Sheet ${sh.sheetCode}: ${sh.titleEn} (${sh.generationMode})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    matchedAssignments.take(5).forEach { asg ->
                        Text(
                            "Paper #${asg.generatedSheetNumber} • Sheet ${asg.sheetCode} • UID ${asg.userId} • Attempt ${asg.attemptNumber}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    matchedSessions.take(5).forEach { ses ->
                        Text(
                            "Session ${ses.id} • Sheet ${ses.sheetCode} • ${ses.status} • UID ${ses.userId}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // 2. Leaderboard Moderation
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Leaderboard Result Moderation (${visibleResults.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = moderationReason,
                    onValueChange = { moderationReason = it },
                    label = { Text("Moderation Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (visibleResults.isEmpty()) {
                    Text("No results match the current filter.", style = MaterialTheme.typography.bodySmall)
                } else {
                    visibleResults.take(20).forEach { r ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            border = if (r.leaderboardSuspended) BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)) else null
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${r.titleEn} (${"%.1f".format(r.percentage)}%)", fontWeight = FontWeight.Bold)
                                        Text(
                                            "UID: ${r.userId.take(12)} • ${s.verificationCodeLabel}: ${r.verificationCode.ifBlank { r.id.take(8) }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusBadge(
                                        label = if (r.leaderboardSuspended) "SUSPENDED" else "VISIBLE",
                                        containerColor = if (r.leaderboardSuspended) MaterialTheme.colorScheme.errorContainer else QuizSemanticColors.Correct.copy(alpha = 0.16f),
                                        contentColor = if (r.leaderboardSuspended) MaterialTheme.colorScheme.onErrorContainer else QuizSemanticColors.Correct
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onModerateResult(r.id, !r.leaderboardSuspended, moderationReason) },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("admin_moderate_result_${r.id}")
                                ) {
                                    Text(if (r.leaderboardSuspended) s.restoreLeaderboardBtn else s.suspendLeaderboardBtn)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Per-Sheet Exam Rules & Protection
        if (quizSheets.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Per-Sheet Exam Rules & Security", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quizSheets.forEach { sheet ->
                            FilterChip(
                                selected = ruleSheet?.id == sheet.id,
                                onClick = { ruleSheetId = sheet.id },
                                label = { Text("${sheet.titleEn.take(20)} (${sheet.sheetCode})") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = perQSec,
                        onValueChange = { perQSec = it },
                        label = { Text("${s.perQuestionTimerLabel} (0 = full quiz timer)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = genMode == "common",
                            onClick = { genMode = "common" },
                            label = { Text(s.generationModeCommon) }
                        )
                        FilterChip(
                            selected = genMode == "personalized",
                            onClick = { genMode = "personalized" },
                            label = { Text(s.generationModePersonalized) }
                        )
                    }

                    RuleSwitchRow("Auto-advance on question timeout", autoAdvance) { autoAdvance = it }
                    RuleSwitchRow("Allow backward question navigation", allowBackNav) { allowBackNav = it }
                    RuleSwitchRow(s.screenProtectionActiveNote, secureScreen) { secureScreen = it }
                    RuleSwitchRow(s.dynamicWatermarkLabel, watermark) { watermark = it }
                    RuleSwitchRow("Allow student report/PDF download", allowReport) { allowReport = it }

                    Button(
                        onClick = {
                            val target = ruleSheet ?: return@Button
                            onUpdateSheetExamRules(
                                target.id,
                                perQSec.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                                autoAdvance,
                                allowBackNav,
                                secureScreen,
                                watermark,
                                allowReport,
                                genMode
                            )
                        },
                        enabled = !isBusy && ruleSheet != null,
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_sheet_rules_btn")
                    ) {
                        Text("Save Sheet Exam Rules")
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
