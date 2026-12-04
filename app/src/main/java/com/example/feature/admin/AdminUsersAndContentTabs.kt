package com.example.feature.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.EmptyStateView
import com.example.core.common.StatusBadge
import com.example.core.common.dismissFocusAndTextToolbar
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.formatBdtPrice
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.AdminManagedUser
import com.example.data.model.AppPublicConfig
import com.example.data.model.DepositRequest
import com.example.data.model.EducationalBenefit
import com.example.data.model.PublicCouponItem
import com.example.data.model.QuestionReportItem
import com.example.data.model.QuizSheet
import com.example.data.model.SubjectItem
import com.example.data.model.SupportTicket
import com.example.data.model.WithdrawalRequest
import com.example.data.remote.RealtimeDatabaseManager

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminOverviewSection(
    deposits: List<DepositRequest>,
    withdrawals: List<WithdrawalRequest>,
    usersCount: Int,
    subjectsCount: Int,
    sheetsCount: Int,
    ticketsOpenCount: Int,
    isBusy: Boolean,
    onJumpToTab: (Int) -> Unit,
    onReviewDeposit: (String, String, String) -> Unit,
    onReviewWithdrawal: (String, String, String) -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val pendingDeposits = remember(deposits) { deposits.filter { it.status == "pending" } }
    val pendingWithdrawals = remember(withdrawals) { withdrawals.filter { it.status == "pending" } }

    Column(
        modifier = Modifier.testTag("admin_overview_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(s.quickManageTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

        val quickActions = listOf(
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

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(quickActions, key = { "qa_${it.first}" }) { (tabIndex, label, icon) ->
                Card(
                    modifier = Modifier
                        .clickable { onJumpToTab(tabIndex) }
                        .testTag("admin_quick_action_$tabIndex"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (pendingDeposits.isNotEmpty()) {
            Text("${s.pendingDepositsTab} (${pendingDeposits.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            pendingDeposits.take(3).forEach { dep ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${dep.provider.uppercase()} • ${formatBdtPrice(dep.amount, lang)}", fontWeight = FontWeight.Bold)
                        Text("TrxID: ${dep.trxId} • ${dep.userEmail.ifBlank { dep.userId }}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onReviewDeposit(dep.id, "approve", "") }, enabled = !isBusy, modifier = Modifier.weight(1f)) { Text(s.approveBtn) }
                            OutlinedButton(onClick = { onReviewDeposit(dep.id, "reject", "Rejected") }, enabled = !isBusy, modifier = Modifier.weight(1f)) { Text(s.rejectBtn) }
                        }
                    }
                }
            }
        }

        if (pendingWithdrawals.isNotEmpty()) {
            Text("${s.pendingWithdrawalsTab} (${pendingWithdrawals.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            pendingWithdrawals.take(3).forEach { wd ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${wd.provider.uppercase()} • ${formatBdtPrice(wd.amount, lang)} • ${wd.accountNumber.ifBlank { wd.accountMasked }}", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onReviewWithdrawal(wd.id, "approve", "") }, enabled = !isBusy, modifier = Modifier.weight(1f)) { Text(s.approveBtn) }
                            OutlinedButton(onClick = { onReviewWithdrawal(wd.id, "reject", "Rejected") }, enabled = !isBusy, modifier = Modifier.weight(1f)) { Text(s.rejectBtn) }
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${s.adminUsersTab}: ${formatNumberForLanguage(usersCount, lang)}", style = MaterialTheme.typography.labelSmall)
                Text("${s.subjectsTitle}: ${formatNumberForLanguage(subjectsCount, lang)}", style = MaterialTheme.typography.labelSmall)
                Text("${s.questionsLabel}: ${formatNumberForLanguage(sheetsCount, lang)}", style = MaterialTheme.typography.labelSmall)
                Text("${s.supportTitle}: ${formatNumberForLanguage(ticketsOpenCount, lang)}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminUsersAndRolesSection(
    users: List<AdminManagedUser>,
    isBusy: Boolean,
    onRefreshUsers: () -> Unit,
    onGrantOrRevokeAdmin: (emailOrUid: String, role: String, active: Boolean) -> Unit,
    onSetUserBanned: (uid: String, banned: Boolean) -> Unit,
    onDeleteUser: (uid: String) -> Unit,
    onLoginAsUser: (AdminManagedUser) -> Unit = {}
) {
    val s = strings()
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    var emailOrUidInput by remember { mutableStateOf("") }
    var roleInput by remember { mutableStateOf("admin") }
    var searchQuery by remember { mutableStateOf("") }
    var pendingDeleteUser by remember { mutableStateOf<AdminManagedUser?>(null) }

    if (pendingDeleteUser != null) {
        val target = pendingDeleteUser!!
        AlertDialog(
            onDismissRequest = { pendingDeleteUser = null },
            title = { Text(s.deleteUserBtn) },
            text = { Text("${target.email.ifBlank { target.uid }}\n${s.deleteAccountConfirm}") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteUser = null
                        onDeleteUser(target.uid)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteUser = null }) { Text(s.cancel) }
            }
        )
    }

    val filteredUsers = remember(users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter {
            it.email.lowercase().contains(q) ||
                it.displayName.lowercase().contains(q) ||
                it.uid.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.grantAdminByUidLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = emailOrUidInput,
                    onValueChange = { emailOrUidInput = it.trim() },
                    label = { Text(s.grantAdminEmailOrUidHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_grant_email_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("admin", "super_admin", "quiz_editor").forEach { role ->
                        FilterChip(selected = roleInput == role, onClick = { roleInput = role }, label = { Text(role) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            dismissFocusAndTextToolbar(focusManager, textToolbar)
                            onGrantOrRevokeAdmin(emailOrUidInput, roleInput, true)
                            emailOrUidInput = ""
                        },
                        enabled = !isBusy && emailOrUidInput.length >= 5,
                        modifier = Modifier.weight(1f).testTag("admin_grant_submit_btn")
                    ) {
                        Text(s.grantAdminBtn)
                    }
                    OutlinedButton(
                        onClick = {
                            dismissFocusAndTextToolbar(focusManager, textToolbar)
                            onGrantOrRevokeAdmin(emailOrUidInput, "user", false)
                            emailOrUidInput = ""
                        },
                        enabled = !isBusy && emailOrUidInput.length >= 5,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Revoke")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(s.searchUsersHint) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("admin_search_users_input")
            )
            IconButton(onClick = onRefreshUsers, enabled = !isBusy) {
                Icon(Icons.Rounded.Refresh, contentDescription = s.retry)
            }
        }

        if (filteredUsers.isEmpty()) {
            EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle)
        } else {
            filteredUsers.forEach { user ->
                val isBanned = user.disabled || user.status == "suspended"
                val isStaff = user.role in setOf("admin", "super_admin", "quiz_editor") ||
                    RealtimeDatabaseManager.isBootstrapAdminUid(user.uid) ||
                    user.email.equals("mdaponww2025@gmail.com", ignoreCase = true)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName.ifBlank { user.email.ifBlank { user.uid } }, fontWeight = FontWeight.Bold)
                                Text("${user.email} • ${user.uid}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StatusBadge(
                                label = if (isBanned) s.userBannedBadge else user.role.uppercase(),
                                containerColor = if (isBanned) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (isBanned) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (!isStaff) {
                            Button(
                                onClick = { onLoginAsUser(user) },
                                enabled = !isBusy && !isBanned,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_user_login_${user.uid}")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.studentLoginBtn)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onSetUserBanned(user.uid, !isBanned) },
                                enabled = !isBusy && !isStaff,
                                modifier = Modifier.weight(1f).testTag("ban_user_${user.uid}")
                            ) {
                                Icon(if (isBanned) Icons.Rounded.CheckCircle else Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isBanned) s.unbanUserBtn else s.banUserBtn)
                            }
                            OutlinedButton(
                                onClick = { pendingDeleteUser = user },
                                enabled = !isBusy && !isStaff,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).testTag("delete_user_${user.uid}")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.deleteUserBtn)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminSubjectsAndQuizzesSection(
    subjects: List<SubjectItem>,
    quizSheets: List<QuizSheet>,
    coupons: List<PublicCouponItem> = emptyList(),
    benefits: List<EducationalBenefit> = emptyList(),
    isBusy: Boolean,
    onCreateSubject: (nameEn: String, nameBn: String, descriptionEn: String, order: Long) -> Unit,
    onToggleSubjectArchived: (subjectId: String, archived: Boolean) -> Unit,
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
    ) -> Unit,
    onToggleQuizStatus: (sheetId: String, nextStatus: String) -> Unit,
    onCreateCoupon: (code: String, desc: String, benefitType: String, targetSheetId: String, maxUses: Long) -> Unit = { _, _, _, _, _ -> },
    onToggleCouponActive: (couponId: String, active: Boolean) -> Unit = { _, _ -> },
    onDeleteCoupon: (couponId: String) -> Unit = {},
    onCreateBenefit: (title: String, desc: String, pointsCost: Long, targetSheetId: String) -> Unit = { _, _, _, _ -> },
    onToggleBenefitActive: (benefitId: String, active: Boolean) -> Unit = { _, _ -> },
    onDeleteBenefit: (benefitId: String) -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var subNameEn by remember { mutableStateOf("") }
    var subNameBn by remember { mutableStateOf("") }
    var subDesc by remember { mutableStateOf("") }

    var couponCode by remember { mutableStateOf("") }
    var couponDesc by remember { mutableStateOf("") }
    var couponMaxUses by remember { mutableStateOf("50") }
    var couponTargetSheetId by remember { mutableStateOf("") }

    var benefitTitle by remember { mutableStateOf("") }
    var benefitDesc by remember { mutableStateOf("") }
    var benefitCost by remember { mutableStateOf("100") }
    var benefitTargetSheetId by remember { mutableStateOf("") }

    var selectedSubjectId by remember(subjects) { mutableStateOf(subjects.firstOrNull()?.id.orEmpty()) }
    var qTitleEn by remember { mutableStateOf("") }
    var qTitleBn by remember { mutableStateOf("") }
    var qDifficulty by remember { mutableStateOf("medium") }
    var qAccess by remember { mutableStateOf("free") }
    var qPrice by remember { mutableStateOf("0") }
    var qReward by remember { mutableStateOf("0") }
    var qPrompt by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctOpt by remember { mutableStateOf("A") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.createSubjectTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(subNameEn, { subNameEn = it }, label = { Text("Subject Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(subNameBn, { subNameBn = it }, label = { Text("Subject Name (Bangla)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(subDesc, { subDesc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onCreateSubject(subNameEn, subNameBn, subDesc, (subjects.size + 1).toLong())
                        subNameEn = ""
                        subNameBn = ""
                        subDesc = ""
                    },
                    enabled = !isBusy && subNameEn.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_create_subject_btn")
                ) { Text(s.createSubjectTitle) }
            }
        }

        subjects.forEach { subject ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(subject.nameEn.ifBlank { subject.nameBn }, fontWeight = FontWeight.Bold)
                        Text(if (subject.archived) "Archived" else "Active", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = !subject.archived, onCheckedChange = { active -> onToggleSubjectArchived(subject.id, !active) })
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.createQuizTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.filterNot { it.archived }.forEach { sub ->
                        FilterChip(
                            selected = selectedSubjectId == sub.id,
                            onClick = { selectedSubjectId = sub.id },
                            label = { Text(sub.nameEn.ifBlank { sub.id }) }
                        )
                    }
                }
                OutlinedTextField(qTitleEn, { qTitleEn = it }, label = { Text("Quiz Title (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(qTitleBn, { qTitleBn = it }, label = { Text("Quiz Title (Bangla)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("easy", "medium", "hard").forEach { d ->
                        FilterChip(selected = qDifficulty == d, onClick = { qDifficulty = d }, label = { Text(d.uppercase()) })
                    }
                    listOf("free", "paid_pack").forEach { a ->
                        FilterChip(selected = qAccess == a, onClick = { qAccess = a }, label = { Text(a) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qPrice, { qPrice = it }, label = { Text("Price ৳") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(qReward, { qReward = it }, label = { Text("Reward ৳") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(qPrompt, { qPrompt = it }, label = { Text("Initial MCQ Question") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(optA, { optA = it }, label = { Text("A") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(optB, { optB = it }, label = { Text("B") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(optC, { optC = it }, label = { Text("C") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(optD, { optD = it }, label = { Text("D") }, modifier = Modifier.weight(1f))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A", "B", "C", "D").forEach { ans ->
                        FilterChip(selected = correctOpt == ans, onClick = { correctOpt = ans }, label = { Text("Answer $ans") })
                    }
                }
                Button(
                    onClick = {
                        onCreateManualQuiz(
                            selectedSubjectId, qTitleEn, qTitleBn, qDifficulty, qAccess,
                            qPrice.toDoubleOrNull() ?: 0.0, qReward.toDoubleOrNull() ?: 0.0,
                            qPrompt, optA, optB, optC, optD, correctOpt
                        )
                        qTitleEn = ""; qTitleBn = ""; qPrompt = ""; optA = ""; optB = ""; optC = ""; optD = ""
                    },
                    enabled = !isBusy && selectedSubjectId.isNotBlank() && qTitleEn.isNotBlank() && qPrompt.isNotBlank() && optA.isNotBlank() && optB.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_create_quiz_btn")
                ) { Text(s.createQuizTitle) }
            }
        }

        quizSheets.take(15).forEach { sheet ->
            val published = sheet.status == "published"
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sheet.titleEn.ifBlank { sheet.titleBn }, fontWeight = FontWeight.Bold)
                        Text("#${sheet.sheetCode} • ${sheet.status} • ${formatBdtPrice(sheet.priceBdt, lang)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = published, onCheckedChange = { en -> onToggleQuizStatus(sheet.id, if (en) "published" else "closed") })
                }
            }
        }

        // Coupons Management
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.couponsAdminTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = couponCode,
                    onValueChange = { couponCode = it.uppercase() },
                    label = { Text("Coupon Code (e.g. STUDY50)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_coupon_code_input")
                )
                OutlinedTextField(
                    value = couponDesc,
                    onValueChange = { couponDesc = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = couponMaxUses,
                        onValueChange = { couponMaxUses = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Max Uses") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = couponTargetSheetId,
                        onValueChange = { couponTargetSheetId = it.trim() },
                        label = { Text("Sheet ID (Optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        onCreateCoupon(
                            couponCode,
                            couponDesc,
                            "pack_unlock",
                            couponTargetSheetId,
                            couponMaxUses.toLongOrNull() ?: 50L
                        )
                        couponCode = ""
                        couponDesc = ""
                    },
                    enabled = !isBusy && couponCode.trim().length >= 3,
                    modifier = Modifier.fillMaxWidth().testTag("admin_create_coupon_btn")
                ) { Text("Create Coupon") }
            }
        }

        coupons.forEach { cp ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cp.code, fontWeight = FontWeight.Bold)
                        Text("${cp.descriptionEn.ifBlank { cp.benefitType }} • ${cp.usedCount}/${cp.maxUses}", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = cp.active, onCheckedChange = { onToggleCouponActive(cp.id, it) })
                    IconButton(onClick = { onDeleteCoupon(cp.id) }, enabled = !isBusy) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Educational Benefits Management
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.benefitsAdminTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(benefitTitle, { benefitTitle = it }, label = { Text("Benefit Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(benefitDesc, { benefitDesc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = benefitCost,
                        onValueChange = { benefitCost = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Points Cost") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(benefitTargetSheetId, { benefitTargetSheetId = it.trim() }, label = { Text("Sheet ID (Optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onCreateBenefit(benefitTitle, benefitDesc, benefitCost.toLongOrNull() ?: 100L, benefitTargetSheetId)
                        benefitTitle = ""
                        benefitDesc = ""
                    },
                    enabled = !isBusy && benefitTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_create_benefit_btn")
                ) { Text("Add Learning Benefit") }
            }
        }

        benefits.forEach { ben ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ben.titleEn, fontWeight = FontWeight.Bold)
                        Text("${ben.pointsCost} pts • ${ben.descriptionEn}", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = ben.active, onCheckedChange = { onToggleBenefitActive(ben.id, it) })
                    IconButton(onClick = { onDeleteBenefit(ben.id) }, enabled = !isBusy) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminSupportAndNoticesSection(
    supportTickets: List<SupportTicket>,
    questionReports: List<QuestionReportItem> = emptyList(),
    isBusy: Boolean,
    onReplyTicket: (ticket: SupportTicket, replyText: String, nextStatus: String) -> Unit,
    onPublishAnnouncement: (titleEn: String, titleBn: String, bodyEn: String, bodyBn: String) -> Unit,
    onUpdateReportStatus: (reportId: String, nextStatus: String) -> Unit = { _, _ -> },
    onJumpToPushCenter: () -> Unit = {}
) {
    val s = strings()
    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.publishNoticeBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onJumpToPushCenter) {
                        Text(s.pushScheduleTitle)
                    }
                }
                OutlinedTextField(noticeTitle, { noticeTitle = it }, label = { Text("Announcement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(noticeBody, { noticeBody = it }, label = { Text("Announcement Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onPublishAnnouncement(noticeTitle, noticeTitle, noticeBody, noticeBody)
                        noticeTitle = ""
                        noticeBody = ""
                    },
                    enabled = !isBusy && noticeTitle.isNotBlank() && noticeBody.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_publish_notice_btn")
                ) { Text(s.publishNoticeBtn) }
            }
        }

        if (questionReports.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text("${s.questionReportsTitle} (${questionReports.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            questionReports.forEach { report ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Q#${report.questionId.take(10)} • Sheet ${report.sheetId.take(8)}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusBadge(
                                label = report.status.uppercase(),
                                containerColor = if (report.status == "resolved") QuizSemanticColors.Correct.copy(alpha = 0.16f) else MaterialTheme.colorScheme.errorContainer,
                                contentColor = if (report.status == "resolved") QuizSemanticColors.Correct else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(report.reason, style = MaterialTheme.typography.bodySmall)
                        if (report.status != "resolved") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onUpdateReportStatus(report.id, "reviewed") },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f)
                                ) { Text(s.markReviewedBtn) }
                                Button(
                                    onClick = { onUpdateReportStatus(report.id, "resolved") },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("resolve_report_${report.id}")
                                ) { Text(s.markResolvedBtn) }
                            }
                        }
                    }
                }
            }
        }

        if (supportTickets.isEmpty()) {
            EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle)
        } else {
            supportTickets.forEach { ticket ->
                var replyText by remember(ticket.id) { mutableStateOf("") }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(ticket.subject, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusBadge(
                                label = ticket.status.uppercase(),
                                containerColor = if (ticket.status == "resolved") QuizSemanticColors.Correct.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (ticket.status == "resolved") QuizSemanticColors.Correct else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (ticket.lastMessagePreview.isNotBlank()) {
                            Text(ticket.lastMessagePreview, style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            label = { Text(s.messageHint) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onReplyTicket(ticket, replyText, "in_progress")
                                    replyText = ""
                                },
                                enabled = !isBusy && replyText.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text(s.sendAdminReplyBtn) }
                            OutlinedButton(
                                onClick = {
                                    val next = if (ticket.status == "resolved") "open" else "resolved"
                                    onReplyTicket(ticket, replyText.ifBlank { "Status updated to $next" }, next)
                                    replyText = ""
                                },
                                enabled = !isBusy
                            ) {
                                Text(if (ticket.status == "resolved") s.reopenTicketBtn else s.closeTicketBtn)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminAppSettingsSection(
    publicConfig: AppPublicConfig?,
    isBusy: Boolean,
    onSavePublicSettings: (
        walletEnabled: Boolean,
        sliderEnabled: Boolean,
        leaderboardEnabled: Boolean,
        maintenanceMode: Boolean,
        showWalletShortcut: Boolean
    ) -> Unit
) {
    val s = strings()
    var walletEnabled by remember(publicConfig) { mutableStateOf(publicConfig?.walletEnabled ?: true) }
    var sliderEnabled by remember(publicConfig) { mutableStateOf(publicConfig?.sliderEnabled ?: true) }
    var leaderboardEnabled by remember(publicConfig) { mutableStateOf(publicConfig?.leaderboardEnabled ?: true) }
    var maintenanceMode by remember(publicConfig) { mutableStateOf(publicConfig?.maintenanceMode ?: false) }
    var showWalletShortcut by remember(publicConfig) { mutableStateOf(publicConfig?.showWalletShortcut ?: true) }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(s.adminAppSettingsTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            AdminToggleRow(s.navWallet, walletEnabled) { walletEnabled = it }
            AdminToggleRow(s.sliderEnabledLabel, sliderEnabled) { sliderEnabled = it }
            AdminToggleRow(s.leaderboardEnabledLabel, leaderboardEnabled) { leaderboardEnabled = it }
            AdminToggleRow("Wallet Shortcut Card", showWalletShortcut) { showWalletShortcut = it }
            AdminToggleRow(s.maintenanceModeLabel, maintenanceMode) { maintenanceMode = it }
            Button(
                onClick = {
                    onSavePublicSettings(walletEnabled, sliderEnabled, leaderboardEnabled, maintenanceMode, showWalletShortcut)
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().testTag("admin_save_app_settings_btn")
            ) {
                Text(s.saveBtn)
            }
        }
    }
}

@Composable
private fun AdminToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
