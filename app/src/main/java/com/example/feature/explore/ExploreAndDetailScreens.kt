package com.example.feature.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.core.common.EmptyStateView
import com.example.core.common.ErrorStateCard
import com.example.core.common.QuizQrDialog
import com.example.core.common.SkeletonCard
import com.example.core.common.StatusBadge
import com.example.core.common.UiState
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.formatBdtPrice
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.AppPublicConfig
import com.example.data.model.CategoryItem
import com.example.data.model.LearningPointsAccount
import com.example.data.model.PackUnlockItem
import com.example.data.model.QuizResult
import com.example.data.model.QuizSheet
import com.example.data.model.SubjectItem
import com.example.data.model.WalletConfig
import com.example.feature.home.QuizSheetCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    subjectsState: UiState<List<SubjectItem>>,
    sheetsState: UiState<List<QuizSheet>>,
    categories: List<CategoryItem> = emptyList(),
    packUnlocks: List<PackUnlockItem> = emptyList(),
    initialSubjectId: String?,
    recentSearches: List<String> = emptyList(),
    onSaveSearch: (String) -> Unit = {},
    onClearSearches: () -> Unit = {},
    onOpenQrScanner: () -> Unit = {},
    onSelectQuiz: (QuizSheet) -> Unit,
    onLookupByCode: (String) -> Unit,
    onRetry: () -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var selectedSubjectId by remember(initialSubjectId) { mutableStateOf(initialSubjectId) }
    var selectedCategoryId by remember(initialSubjectId) { mutableStateOf<String?>(null) }
    var selectedAccess by remember { mutableStateOf("all") }
    var selectedDifficulty by remember { mutableStateOf("all") }
    var sortBy by remember { mutableStateOf("newest") }
    var showCodeDialog by remember { mutableStateOf(false) }

    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val sheets = (sheetsState as? UiState.Success)?.data.orEmpty()
    val unlockedSheetIds = remember(packUnlocks) { packUnlocks.filter { it.active }.map { it.sheetId }.toSet() }
    val subjectCategories = remember(categories, selectedSubjectId) {
        if (selectedSubjectId == null) emptyList() else categories.filter { it.subjectId == selectedSubjectId }
    }
    val selectedSubject = remember(subjects, selectedSubjectId) {
        subjects.firstOrNull { it.id == selectedSubjectId }
    }

    val filtered = remember(sheets, query, selectedSubjectId, selectedCategoryId, selectedAccess, selectedDifficulty, sortBy) {
        val base = sheets.filter { sheet ->
            val matchesQuery = query.isBlank() ||
                sheet.titleEn.contains(query, ignoreCase = true) ||
                sheet.titleBn.contains(query, ignoreCase = true) ||
                sheet.sheetCode.contains(query, ignoreCase = true)
            val matchesSubject = selectedSubjectId == null || sheet.subjectId == selectedSubjectId
            val matchesCategory = selectedCategoryId == null || sheet.categoryId == selectedCategoryId
            val matchesAccess = selectedAccess == "all" || sheet.accessType == selectedAccess
            val matchesDiff = selectedDifficulty == "all" || sheet.difficulty == selectedDifficulty
            matchesQuery && matchesSubject && matchesCategory && matchesAccess && matchesDiff
        }
        when (sortBy) {
            "questions" -> base.sortedByDescending { it.questionCount }
            "difficulty" -> {
                val order = mapOf("easy" to 0, "medium" to 1, "hard" to 2, "mixed" to 3)
                base.sortedBy { order[it.difficulty] ?: 4 }
            }
            else -> base
        }
    }

    if (showCodeDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCodeDialog = false },
            title = { Text(s.lookupByCode) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase() },
                        label = { Text(s.enterSheetCode) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sheet_code_input")
                    )
                    OutlinedButton(
                        onClick = {
                            showCodeDialog = false
                            onOpenQrScanner()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("dialog_scan_qr_button")
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.scanQrBtn)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCodeDialog = false
                        if (codeInput.isNotBlank()) onLookupByCode(codeInput.trim())
                    }
                ) { Text(s.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showCodeDialog = false }) { Text(s.cancel) }
            }
        )
    }

    PullToRefreshBox(
        isRefreshing = sheetsState is UiState.Loading,
        onRefresh = onRetry,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.navExplore, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenQrScanner,
                        modifier = Modifier.testTag("explore_scan_qr_button")
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.scanQrBtn)
                    }
                    OutlinedButton(
                        onClick = { showCodeDialog = true },
                        modifier = Modifier.testTag("join_by_code_button")
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.lookupByCode)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = {
                            onSaveSearch(query)
                            query = ""
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = s.clearLabel)
                        }
                    }
                },
                placeholder = { Text(s.searchQuizzesHint) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (query.isNotBlank()) onSaveSearch(query.trim())
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                ),
                modifier = Modifier.fillMaxWidth().testTag("explore_search_input")
            )
        }

        if (recentSearches.isNotEmpty() && query.isBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(s.recentSearchesTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = onClearSearches, modifier = Modifier.testTag("clear_recent_searches_btn")) {
                            Text(s.clearLabel)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentSearches, key = { "recent_$it" }) { term ->
                            FilterChip(
                                selected = false,
                                onClick = { query = term },
                                label = { Text(term) }
                            )
                        }
                    }
                }
            }
        }

        // Subject filter chips
        if (subjects.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSubjectId == null,
                            onClick = {
                                selectedSubjectId = null
                                selectedCategoryId = null
                            },
                            label = { Text(s.filterAll) }
                        )
                    }
                    items(subjects, key = { it.id }) { subject ->
                        val (name, _) = bilingualText(subject.nameEn, subject.nameBn, lang)
                        val count = sheets.count { it.subjectId == subject.id }
                        FilterChip(
                            selected = selectedSubjectId == subject.id,
                            onClick = {
                                val next = if (selectedSubjectId == subject.id) null else subject.id
                                selectedSubjectId = next
                                selectedCategoryId = null
                            },
                            label = {
                                Text(
                                    if (count > 0) "$name (${formatNumberForLanguage(count, lang)})" else name
                                )
                            }
                        )
                    }
                }
            }
        }

        // Subject description + category sub-chips when a subject is selected
        if (selectedSubject != null) {
            val (sName, _) = bilingualText(selectedSubject.nameEn, selectedSubject.nameBn, lang)
            val (sDesc, _) = bilingualText(selectedSubject.descriptionEn, selectedSubject.descriptionBn, lang)
            if (sDesc.isNotBlank()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(sName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(sDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (subjectCategories.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategoryId == null,
                                onClick = { selectedCategoryId = null },
                                label = { Text(s.filterAll) }
                            )
                        }
                        items(subjectCategories, key = { it.id }) { cat ->
                            val (catName, _) = bilingualText(cat.nameEn, cat.nameBn, lang)
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id },
                                label = { Text(catName) }
                            )
                        }
                    }
                }
            }
        }

        // Access & Difficulty filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedAccess == "free",
                        onClick = { selectedAccess = if (selectedAccess == "free") "all" else "free" },
                        label = { Text(s.filterFree) },
                        modifier = Modifier.testTag("filter_access_free")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedAccess == "paid_pack",
                        onClick = { selectedAccess = if (selectedAccess == "paid_pack") "all" else "paid_pack" },
                        label = { Text(s.filterPaidPacks) },
                        modifier = Modifier.testTag("filter_access_paid_pack")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedAccess == "approved_access",
                        onClick = { selectedAccess = if (selectedAccess == "approved_access") "all" else "approved_access" },
                        label = { Text(s.filterApproved) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedDifficulty == "easy",
                        onClick = { selectedDifficulty = if (selectedDifficulty == "easy") "all" else "easy" },
                        label = { Text(s.difficultyEasy) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedDifficulty == "medium",
                        onClick = { selectedDifficulty = if (selectedDifficulty == "medium") "all" else "medium" },
                        label = { Text(s.difficultyMedium) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedDifficulty == "hard",
                        onClick = { selectedDifficulty = if (selectedDifficulty == "hard") "all" else "hard" },
                        label = { Text(s.difficultyHard) }
                    )
                }
            }
        }

        // Sort row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = sortBy == "newest",
                        onClick = { sortBy = "newest" },
                        label = { Text(s.sortNewest) }
                    )
                }
                item {
                    FilterChip(
                        selected = sortBy == "questions",
                        onClick = { sortBy = "questions" },
                        label = { Text(s.sortPopular) }
                    )
                }
                item {
                    FilterChip(
                        selected = sortBy == "difficulty",
                        onClick = { sortBy = "difficulty" },
                        label = { Text(s.sortDifficulty) }
                    )
                }
            }
        }

        when (sheetsState) {
            is UiState.Loading -> item { SkeletonCard(heightDp = 112) }
            is UiState.Error -> item { ErrorStateCard(sheetsState.message, onRetry = onRetry) }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item { EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle) }
                } else {
                    items(filtered, key = { it.id }) { sheet ->
                        QuizSheetCard(
                            sheet = sheet,
                            isUnlocked = sheet.id in unlockedSheetIds,
                            onClick = {
                                if (query.isNotBlank()) onSaveSearch(query)
                                onSelectQuiz(sheet)
                            }
                        )
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizDetailScreen(
    sheet: QuizSheet,
    previousAttempts: List<QuizResult>,
    packUnlocks: List<PackUnlockItem> = emptyList(),
    publicConfig: AppPublicConfig? = null,
    learningPointsAccount: LearningPointsAccount? = null,
    walletBalance: Double = 0.0,
    walletEnabled: Boolean = true,
    walletConfig: WalletConfig = WalletConfig(),
    isBusy: Boolean,
    onBack: () -> Unit,
    onStartQuiz: () -> Unit,
    onRedeemCoupon: (String) -> Unit = {},
    onUnlockWithPoints: (String) -> Unit = {},
    onUnlockWithWallet: (String) -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val (title, _) = bilingualText(sheet.titleEn, sheet.titleBn, lang)
    val (desc, _) = bilingualText(sheet.descriptionEn, sheet.descriptionBn, lang)
    val (syllabus, _) = bilingualText(sheet.syllabusEn.orEmpty(), sheet.syllabusBn.orEmpty(), lang)

    var showQr by remember { mutableStateOf(false) }
    var showConfirmStart by remember { mutableStateOf(false) }
    var showGatewayDialog by remember { mutableStateOf(false) }
    var agreeRules by remember { mutableStateOf(false) }
    var couponCode by remember { mutableStateOf("") }

    val attemptsUsed = previousAttempts.count { it.sheetId == sheet.id }
    val isFree = sheet.accessType == "free"
    val isUnlocked = isFree || packUnlocks.any { it.sheetId == sheet.id && it.active }
    val canStart = sheet.status == "published" && attemptsUsed < sheet.attemptLimit && isUnlocked && agreeRules

    if (showQr) {
        QuizQrDialog(title = title, sheetCode = sheet.sheetCode, onDismiss = { showQr = false })
    }

    if (showGatewayDialog) {
        AlertDialog(
            onDismissRequest = { showGatewayDialog = false },
            title = { Text(s.gatewayStatusTitle) },
            text = { Text(s.gatewayStatusBody) },
            confirmButton = {
                TextButton(onClick = { showGatewayDialog = false }) { Text(s.confirm) }
            }
        )
    }

    if (showConfirmStart) {
        AlertDialog(
            onDismissRequest = { showConfirmStart = false },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (sheet.answerPolicy == "lock_on_first_select") s.lockOnFirstSelectDesc
                        else s.editableUntilSubmitDesc
                    )
                    Text(s.networkLossWarning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmStart = false
                        onStartQuiz()
                    },
                    modifier = Modifier.testTag("confirm_start_quiz_button")
                ) { Text(s.startQuizBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmStart = false }) { Text(s.cancel) }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.quizDetails) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.cancel)
                    }
                },
                actions = {
                    IconButton(onClick = { showQr = true }, modifier = Modifier.testTag("detail_qr_button")) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = s.showQrCodeBtn)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(
                    label = sheet.status.uppercase(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                StatusBadge(
                    label = "${s.sheetCodeLabel}: ${sheet.sheetCode}",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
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

            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            if (desc.isNotBlank()) {
                Text(desc, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Paid Pack / Approved Access Unlock Card
            if (!isUnlocked) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth().testTag("paid_pack_unlock_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                Text(s.unlockPackTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            if (sheet.accessType == "paid_pack") {
                                Text(
                                    formatBdtPrice(sheet.priceBdt, lang),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = couponCode,
                                onValueChange = { couponCode = it.uppercase() },
                                label = { Text(s.couponCodeHint) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("pack_coupon_input")
                            )
                            Button(
                                onClick = {
                                    if (couponCode.isNotBlank()) {
                                        onRedeemCoupon(couponCode.trim())
                                        couponCode = ""
                                    }
                                },
                                enabled = !isBusy && couponCode.isNotBlank(),
                                modifier = Modifier.testTag("pack_coupon_apply_btn")
                            ) {
                                Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.unlockWithCoupon)
                            }
                        }

                        val showPointsOption = (publicConfig?.learningPointsEnabled == true || publicConfig?.rewardsEnabled == true) &&
                            sheet.learningPointsCost > 0L
                        if (showPointsOption) {
                            val available = learningPointsAccount?.availablePoints ?: 0L
                            OutlinedButton(
                                onClick = { onUnlockWithPoints(sheet.id) },
                                enabled = !isBusy && available >= sheet.learningPointsCost,
                                modifier = Modifier.fillMaxWidth().testTag("unlock_with_points_btn")
                            ) {
                                Icon(Icons.Rounded.Stars, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${s.unlockWithPoints} (${formatNumberForLanguage(sheet.learningPointsCost, lang)})")
                            }
                        }

                        if (sheet.accessType == "paid_pack") {
                            val paymentChannelsEnabled = walletConfig.manualPaymentEnabled || walletConfig.autoPaymentEnabled
                            if (walletEnabled && paymentChannelsEnabled && sheet.priceBdt > 0.0) {
                                val hasEnough = walletBalance >= sheet.priceBdt
                                Button(
                                    onClick = { onUnlockWithWallet(sheet.id) },
                                    enabled = !isBusy && hasEnough,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pay_with_wallet_btn")
                                ) {
                                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("${s.payWithWalletBtn} (${formatBdtPrice(sheet.priceBdt, lang)})")
                                }
                                Text(
                                    text = if (hasEnough) {
                                        "${s.yourWalletBalance}: ${formatBdtPrice(walletBalance, lang)}"
                                    } else {
                                        "${s.insufficientWalletBalance} (${formatBdtPrice(walletBalance, lang)})"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasEnough) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                )
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().testTag("payments_coming_soon_banner")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = s.paymentsComingSoonTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = s.paymentsUnavailableNotice,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (!isFree) {
                Surface(
                    color = QuizSemanticColors.Correct.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = QuizSemanticColors.Correct)
                        Text(s.unlockedBadge, style = MaterialTheme.typography.titleSmall, color = QuizSemanticColors.Correct, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(s.rulesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    RuleRow(s.questionsLabel, formatNumberForLanguage(sheet.questionCount, lang))
                    RuleRow(s.durationLabel, "${formatNumberForLanguage(sheet.durationSeconds / 60, lang)} min")
                    if (sheet.perQuestionSeconds > 0L) {
                        RuleRow(s.perQuestionTimerLabel, "${formatNumberForLanguage(sheet.perQuestionSeconds, lang)}s")
                    }
                    RuleRow(
                        s.generationModeLabel,
                        if (sheet.generationMode == "personalized" || sheet.generationMode == "unique") s.generationModePersonalized
                        else s.generationModeCommon
                    )
                    RuleRow(s.marksLabel, sheet.marksPerQuestion.toString())
                    RuleRow(s.negativeMarksLabel, sheet.negativeMarks.toString())
                    RuleRow(s.attemptLimitLabel, "$attemptsUsed / ${sheet.attemptLimit}")
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(s.answerPolicyLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(
                            text = if (sheet.answerPolicy == "lock_on_first_select") s.lockOnFirstSelectDesc else s.editableUntilSubmitDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.networkLossWarning, style = MaterialTheme.typography.bodySmall)
                    }
                    if (sheet.secureScreenEnabled) {
                        Text(
                            text = s.screenProtectionDisclosure,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (syllabus.isNotBlank()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Syllabus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(syllabus, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { agreeRules = !agreeRules }
                    .testTag("agree_rules_row")
            ) {
                Checkbox(
                    checked = agreeRules,
                    onCheckedChange = { agreeRules = it },
                    modifier = Modifier.testTag("agree_rules_checkbox")
                )
                Text(s.agreeRulesCheckbox, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { showConfirmStart = true },
                enabled = canStart && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_quiz_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            !isUnlocked -> s.unlockPackBtn
                            sheet.status != "published" -> sheet.status.uppercase()
                            else -> s.startQuizBtn
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
