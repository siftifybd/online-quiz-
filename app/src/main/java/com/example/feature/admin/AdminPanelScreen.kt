package com.example.feature.admin

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.EmptyStateView
import com.example.core.common.StatusBadge
import com.example.core.common.dismissFocusAndTextToolbar
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.formatBdtPrice
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.AdminGeneratedQuizResult
import com.example.data.model.AdminManagedUser
import com.example.data.model.AdminSolvedSingleQuestion
import com.example.data.model.AppPublicConfig
import com.example.data.model.AutoPaymentRecord
import com.example.data.model.BannerItem
import com.example.data.model.DepositRequest
import com.example.data.model.EducationalBenefit
import com.example.data.model.FcmInstallationItem
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.IntegrationStatusItem
import com.example.data.model.PublicCouponItem
import com.example.data.model.PushNotificationConfig
import com.example.data.model.QuestionReportItem
import com.example.data.model.QuizSheet
import com.example.data.model.SubjectItem
import com.example.data.model.SupportTicket
import com.example.data.model.SystemBackupItem
import com.example.data.model.WalletConfig
import com.example.data.model.WithdrawalRequest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    publicConfig: AppPublicConfig?,
    walletConfig: WalletConfig,
    deposits: List<DepositRequest>,
    withdrawals: List<WithdrawalRequest>,
    autoPayments: List<AutoPaymentRecord>,
    banners: List<BannerItem>,
    backups: List<SystemBackupItem>,
    integrations: List<IntegrationStatusItem>,
    generatedQuizResult: AdminGeneratedQuizResult? = null,
    solvedSingleQuestion: AdminSolvedSingleQuestion? = null,
    isBusy: Boolean,
    onBack: () -> Unit = {},
    onReviewDeposit: (requestId: String, action: String, note: String) -> Unit,
    onReviewWithdrawal: (requestId: String, action: String, note: String) -> Unit,
    onSaveWalletConfig: (
        walletEnabled: Boolean,
        autoVerifyEnabled: Boolean,
        minDeposit: Double,
        maxDeposit: Double,
        defaultDepositAmount: Double,
        minWithdraw: Double,
        maxWithdraw: Double,
        providerNumbers: Map<String, String>
    ) -> Unit,
    onAddAutoPayRecord: (provider: String, trxId: String, amount: Double, senderNumber: String) -> Unit,
    onCreateBanner: (Context, Uri?, String, String, String, String, Long, () -> Unit) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onGrantAdminByEmail: (email: String, role: String) -> Unit,
    onConfigureBackup: (connected: Boolean, schedule: String) -> Unit,
    onRunBackupSync: () -> Unit,
    onTestOrSaveIntegration: (provider: String, apiKey: String?) -> Unit,
    onRemoveIntegration: (provider: String) -> Unit,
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onSolveCustomQuestion: (
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String
    ) -> Unit = { _, _, _, _, _ -> },
    onClearAiResults: () -> Unit = {},
    users: List<AdminManagedUser> = emptyList(),
    subjects: List<SubjectItem> = emptyList(),
    quizSheets: List<QuizSheet> = emptyList(),
    supportTickets: List<SupportTicket> = emptyList(),
    onRefreshUsers: () -> Unit = {},
    onGrantOrRevokeAdmin: ((emailOrUid: String, role: String, active: Boolean) -> Unit)? = null,
    onSetUserBanned: (uid: String, banned: Boolean) -> Unit = { _, _ -> },
    onDeleteUser: (uid: String) -> Unit = {},
    onCreateSubject: (nameEn: String, nameBn: String, descriptionEn: String, order: Long) -> Unit = { _, _, _, _ -> },
    onToggleSubjectArchived: (subjectId: String, archived: Boolean) -> Unit = { _, _ -> },
    onCreateManualQuiz: (
        subjectId: String,
        titleEn: String,
        titleBn: String,
        difficulty: String,
        accessType: String,
        priceBdt: Double,
        rewardBdt: Double,
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctOption: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onToggleQuizStatus: (sheetId: String, nextStatus: String) -> Unit = { _, _ -> },
    onReplySupportTicket: (ticket: SupportTicket, replyText: String, nextStatus: String) -> Unit = { _, _, _ -> },
    onPublishAnnouncement: (titleEn: String, titleBn: String, bodyEn: String, bodyBn: String) -> Unit = { _, _, _, _ -> },
    onSavePublicSettings: (
        walletEnabled: Boolean,
        sliderEnabled: Boolean,
        leaderboardEnabled: Boolean,
        maintenanceMode: Boolean,
        showWalletShortcut: Boolean
    ) -> Unit = { _, _, _, _, _ -> },
    onLoginAsUser: (AdminManagedUser) -> Unit = {},
    onSignOut: () -> Unit = {},
    notifications: List<GlobalAnnouncement> = emptyList(),
    fcmInstallations: List<FcmInstallationItem> = emptyList(),
    pushConfig: PushNotificationConfig = PushNotificationConfig(),
    coupons: List<PublicCouponItem> = emptyList(),
    benefits: List<EducationalBenefit> = emptyList(),
    questionReports: List<QuestionReportItem> = emptyList(),
    onPublishOrScheduleNotice: (
        titleEn: String,
        bodyEn: String,
        category: String,
        deepLink: String,
        scheduledAtMs: Long,
        targetAudience: String,
        targetUserId: String
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onEditNotice: (
        notificationId: String,
        titleEn: String,
        bodyEn: String,
        category: String,
        deepLink: String,
        scheduledAtMs: Long,
        forceSendNow: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onPushScheduledNow: (GlobalAnnouncement) -> Unit = {},
    onDeleteNotice: (String) -> Unit = {},
    onDispatchDueNotices: () -> Unit = {},
    onSavePushConfig: (webPushVapidKey: String, pushEnabled: Boolean, autoDispatchScheduled: Boolean) -> Unit = { _, _, _ -> },
    onSendTestPush: () -> Unit = {},
    onToggleBannerActive: (bannerId: String, active: Boolean) -> Unit = { _, _ -> },
    onUpdateBanner: (bannerId: String, title: String, subtitle: String, placement: String, order: Long, active: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onCreateCoupon: (code: String, desc: String, benefitType: String, targetSheetId: String, maxUses: Long) -> Unit = { _, _, _, _, _ -> },
    onToggleCouponActive: (couponId: String, active: Boolean) -> Unit = { _, _ -> },
    onDeleteCoupon: (couponId: String) -> Unit = {},
    onCreateBenefit: (title: String, desc: String, pointsCost: Long, targetSheetId: String) -> Unit = { _, _, _, _ -> },
    onToggleBenefitActive: (benefitId: String, active: Boolean) -> Unit = { _, _ -> },
    onDeleteBenefit: (benefitId: String) -> Unit = {},
    onUpdateReportStatus: (reportId: String, nextStatus: String) -> Unit = { _, _ -> }
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    var selectedTab by remember { mutableIntStateOf(-1) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedTab) {
        dismissFocusAndTextToolbar(focusManager, textToolbar)
    }

    val tabs = listOf(
        s.pendingDepositsTab,
        s.pendingWithdrawalsTab,
        s.walletConfigTab,
        s.slidersTabLabel,
        s.adminUsersTab,
        s.backupSyncTab,
        s.geminiAiStudioTab,
        s.adminSubjectsQuizzesTab,
        s.adminSupportNoticesTab,
        s.adminAppSettingsTab,
        s.adminNotificationsTab
    )

    val drawerMenuEntries: List<Triple<Int, String, ImageVector>> = listOf(
        Triple(-1, s.adminOverviewTab, Icons.Rounded.Dashboard),
        Triple(10, s.adminNotificationsTab, Icons.Rounded.NotificationsActive),
        Triple(4, s.adminUsersTab, Icons.Rounded.People),
        Triple(7, s.adminSubjectsQuizzesTab, Icons.Rounded.School),
        Triple(6, s.geminiAiStudioTab, Icons.Rounded.AutoAwesome),
        Triple(0, s.pendingDepositsTab, Icons.Rounded.Payments),
        Triple(1, s.pendingWithdrawalsTab, Icons.Rounded.AccountBalanceWallet),
        Triple(2, s.walletConfigTab, Icons.Rounded.AccountBalanceWallet),
        Triple(3, s.slidersTabLabel, Icons.Rounded.Image),
        Triple(8, s.adminSupportNoticesTab, Icons.Rounded.SupportAgent),
        Triple(5, s.backupSyncTab, Icons.Rounded.Backup),
        Triple(9, s.adminAppSettingsTab, Icons.Rounded.Settings)
    )

    val pendingDepositsCount = remember(deposits) { deposits.count { it.status == "pending" } }
    val pendingWithdrawalsCount = remember(withdrawals) { withdrawals.count { it.status == "pending" } }
    val openTicketsCount = remember(supportTickets) { supportTickets.count { it.status != "resolved" } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 14.dp, horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("${s.adminPortalTitle} ${s.v2BadgeLabel}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(s.adminPortalSubtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    drawerMenuEntries.forEach { (tabIdx, title, icon) ->
                        NavigationDrawerItem(
                            label = { Text(title) },
                            selected = selectedTab == tabIdx,
                            onClick = {
                                selectedTab = tabIdx
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(icon, contentDescription = null) },
                            modifier = Modifier.testTag("admin_drawer_item_$tabIdx")
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text(s.signOutBtn) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                        icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                        modifier = Modifier.testTag("admin_drawer_sign_out_btn")
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(s.adminPortalTitle, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                label = s.v2BadgeLabel,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                dismissFocusAndTextToolbar(focusManager, textToolbar)
                                scope.launch { drawerState.open() }
                            },
                            modifier = Modifier.testTag("admin_drawer_menu_btn")
                        ) {
                            Icon(Icons.Rounded.Menu, contentDescription = s.adminDrawerMenuDesc)
                        }
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = {
                                dismissFocusAndTextToolbar(focusManager, textToolbar)
                                onSignOut()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("admin_sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.signOutBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding)
            ) {
                // Live Admin Overview KPI Strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "kpi_overview") {
                        AdminOverviewChipCard(
                            title = s.adminOverviewTab,
                            value = s.quickManageTitle,
                            highlight = selectedTab == -1,
                            icon = Icons.Rounded.Dashboard,
                            modifier = Modifier.testTag("admin_overview_btn"),
                            onClick = { selectedTab = -1 }
                        )
                    }
                    item(key = "kpi_deposits") {
                        AdminOverviewChipCard(
                            title = s.pendingDepositsTab,
                            value = formatNumberForLanguage(pendingDepositsCount, lang),
                            highlight = pendingDepositsCount > 0,
                            onClick = { selectedTab = 0 }
                        )
                    }
                    item(key = "kpi_withdraws") {
                        AdminOverviewChipCard(
                            title = s.pendingWithdrawalsTab,
                            value = formatNumberForLanguage(pendingWithdrawalsCount, lang),
                            highlight = pendingWithdrawalsCount > 0,
                            onClick = { selectedTab = 1 }
                        )
                    }
                    item(key = "kpi_gemini") {
                        AdminOverviewChipCard(
                            title = s.geminiAiStudioTab,
                            value = "AI Solver",
                            highlight = true,
                            icon = Icons.Rounded.AutoAwesome,
                            modifier = Modifier.testTag("overview_jump_gemini"),
                            onClick = { selectedTab = 6 }
                        )
                    }
                    item(key = "kpi_users") {
                        AdminOverviewChipCard(
                            title = s.adminUsersTab,
                            value = formatNumberForLanguage(users.size, lang),
                            highlight = false,
                            icon = Icons.Rounded.People,
                            onClick = { selectedTab = 4 }
                        )
                    }
                    item(key = "kpi_notifications") {
                        AdminOverviewChipCard(
                            title = s.adminNotificationsTab,
                            value = formatNumberForLanguage(notifications.size, lang),
                            highlight = notifications.any { it.status == "scheduled" },
                            icon = Icons.Rounded.NotificationsActive,
                            modifier = Modifier.testTag("overview_jump_notifications"),
                            onClick = { selectedTab = 10 }
                        )
                    }
                }

                ScrollableTabRow(selectedTabIndex = selectedTab.coerceAtLeast(0)) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label) },
                            modifier = Modifier.testTag("admin_tab_$idx")
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        -1 -> {
                            item {
                                AdminOverviewSection(
                                    deposits = deposits,
                                    withdrawals = withdrawals,
                                    usersCount = users.size,
                                    subjectsCount = subjects.size,
                                    sheetsCount = quizSheets.size,
                                    ticketsOpenCount = openTicketsCount,
                                    isBusy = isBusy,
                                    onJumpToTab = { selectedTab = it },
                                    onReviewDeposit = onReviewDeposit,
                                    onReviewWithdrawal = onReviewWithdrawal
                                )
                            }
                        }

                        0 -> {
                            if (deposits.isEmpty()) {
                                item { EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle) }
                            } else {
                                items(deposits, key = { "ad_dep_${it.id}" }) { dep ->
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text("${dep.provider.uppercase()} • ${formatBdtPrice(dep.amount, lang)}", fontWeight = FontWeight.Bold)
                                                StatusBadge(
                                                    label = dep.status.uppercase(),
                                                    containerColor = if (dep.status == "approved") QuizSemanticColors.Correct.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = if (dep.status == "approved") QuizSemanticColors.Correct else MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                            Text("TrxID: ${dep.trxId} • ${dep.userEmail.ifBlank { dep.userId }}", style = MaterialTheme.typography.bodySmall)
                                            if (dep.status == "pending") {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { onReviewDeposit(dep.id, "approve", "") },
                                                        enabled = !isBusy,
                                                        modifier = Modifier.weight(1f)
                                                    ) { Text(s.approveBtn) }
                                                    OutlinedButton(
                                                        onClick = { onReviewDeposit(dep.id, "reject", "Rejected by Admin") },
                                                        enabled = !isBusy,
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                        modifier = Modifier.weight(1f)
                                                    ) { Text(s.rejectBtn) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (withdrawals.isEmpty()) {
                                item { EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle) }
                            } else {
                                items(withdrawals, key = { "ad_wd_${it.id}" }) { wd ->
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text("${wd.provider.uppercase()} • ${formatBdtPrice(wd.amount, lang)}", fontWeight = FontWeight.Bold)
                                                StatusBadge(
                                                    label = wd.status.uppercase(),
                                                    containerColor = if (wd.status == "approved") QuizSemanticColors.Correct.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = if (wd.status == "approved") QuizSemanticColors.Correct else MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                            Text("To: ${wd.accountNumber.ifBlank { wd.accountMasked }} • ${wd.userEmail.ifBlank { wd.userId }}", style = MaterialTheme.typography.bodySmall)
                                            if (wd.status == "pending") {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { onReviewWithdrawal(wd.id, "approve", "") },
                                                        enabled = !isBusy,
                                                        modifier = Modifier.weight(1f)
                                                    ) { Text(s.approveBtn) }
                                                    OutlinedButton(
                                                        onClick = { onReviewWithdrawal(wd.id, "reject", "Rejected & Refunded") },
                                                        enabled = !isBusy,
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                        modifier = Modifier.weight(1f)
                                                    ) { Text(s.rejectBtn) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            item {
                                WalletAndAutoPayAdminSection(
                                    walletConfig = walletConfig,
                                    autoPayments = autoPayments,
                                    isBusy = isBusy,
                                    onSaveWalletConfig = onSaveWalletConfig,
                                    onAddAutoPayRecord = onAddAutoPayRecord
                                )
                            }
                        }

                        3 -> {
                            item {
                                SlidersAdminSection(
                                    banners = banners,
                                    isBusy = isBusy,
                                    onCreateBanner = onCreateBanner,
                                    onDeleteBanner = onDeleteBanner,
                                    onToggleBannerActive = onToggleBannerActive,
                                    onUpdateBanner = onUpdateBanner
                                )
                            }
                        }

                        4 -> {
                            item {
                                AdminUsersAndRolesSection(
                                    users = users,
                                    isBusy = isBusy,
                                    onRefreshUsers = onRefreshUsers,
                                    onGrantOrRevokeAdmin = { emailOrUid, role, active ->
                                        if (onGrantOrRevokeAdmin != null) {
                                            onGrantOrRevokeAdmin(emailOrUid, role, active)
                                        } else if (active) {
                                            onGrantAdminByEmail(emailOrUid, role)
                                        }
                                    },
                                    onSetUserBanned = onSetUserBanned,
                                    onDeleteUser = onDeleteUser,
                                    onLoginAsUser = onLoginAsUser
                                )
                            }
                        }

                        5 -> {
                            item {
                                BackupAndIntegrationsAdminSection(
                                    backupConnected = publicConfig?.backupConnected == true,
                                    backups = backups,
                                    integrations = integrations,
                                    isBusy = isBusy,
                                    onConfigureBackup = onConfigureBackup,
                                    onRunBackupSync = onRunBackupSync,
                                    onTestOrSaveIntegration = onTestOrSaveIntegration,
                                    onRemoveIntegration = onRemoveIntegration
                                )
                            }
                        }

                        6 -> {
                            item {
                                GeminiAiAdminSection(
                                    integrations = integrations,
                                    generatedResult = generatedQuizResult,
                                    solvedSingle = solvedSingleQuestion,
                                    isBusy = isBusy,
                                    onGenerateAndSolveQuiz = onGenerateAndSolveQuiz,
                                    onSolveCustomQuestion = onSolveCustomQuestion,
                                    onClearAiResults = onClearAiResults
                                )
                            }
                        }

                        7 -> {
                            item {
                                AdminSubjectsAndQuizzesSection(
                                    subjects = subjects,
                                    quizSheets = quizSheets,
                                    coupons = coupons,
                                    benefits = benefits,
                                    isBusy = isBusy,
                                    onCreateSubject = onCreateSubject,
                                    onToggleSubjectArchived = onToggleSubjectArchived,
                                    onCreateManualQuiz = onCreateManualQuiz,
                                    onToggleQuizStatus = onToggleQuizStatus,
                                    onCreateCoupon = onCreateCoupon,
                                    onToggleCouponActive = onToggleCouponActive,
                                    onDeleteCoupon = onDeleteCoupon,
                                    onCreateBenefit = onCreateBenefit,
                                    onToggleBenefitActive = onToggleBenefitActive,
                                    onDeleteBenefit = onDeleteBenefit
                                )
                            }
                        }

                        8 -> {
                            item {
                                AdminSupportAndNoticesSection(
                                    supportTickets = supportTickets,
                                    questionReports = questionReports,
                                    isBusy = isBusy,
                                    onReplyTicket = onReplySupportTicket,
                                    onPublishAnnouncement = onPublishAnnouncement,
                                    onUpdateReportStatus = onUpdateReportStatus,
                                    onJumpToPushCenter = { selectedTab = 10 }
                                )
                            }
                        }

                        9 -> {
                            item {
                                AdminAppSettingsSection(
                                    publicConfig = publicConfig,
                                    isBusy = isBusy,
                                    onSavePublicSettings = onSavePublicSettings
                                )
                            }
                        }

                        10 -> {
                            item {
                                AdminNotificationsCenterSection(
                                    notifications = notifications,
                                    installations = fcmInstallations,
                                    pushConfig = pushConfig,
                                    isBusy = isBusy,
                                    onPublishOrSchedule = onPublishOrScheduleNotice,
                                    onEditNotification = onEditNotice,
                                    onPushScheduledNow = onPushScheduledNow,
                                    onDeleteNotification = onDeleteNotice,
                                    onDispatchDueNow = onDispatchDueNotices,
                                    onSavePushConfig = onSavePushConfig,
                                    onSendTestPush = onSendTestPush
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewChipCard(
    title: String,
    value: String,
    highlight: Boolean,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}
