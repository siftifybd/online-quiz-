package com.example.feature.wallet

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.core.localization.formatBdtPrice
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.AppPublicConfig
import com.example.data.model.DepositRequest
import com.example.data.model.EducationalBenefit
import com.example.data.model.LearningPointsAccount
import com.example.data.model.LearningPointsLedgerEntry
import com.example.data.model.PackUnlockItem
import com.example.data.model.PublicCouponItem
import com.example.data.model.QuizSheet
import com.example.data.model.RewardLedgerEntry
import com.example.data.model.WalletAccount
import com.example.data.model.WalletConfig
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.example.data.remote.DepositSubmissionResult
import com.example.data.remote.WithdrawSubmissionResult

enum class WalletSubRoute {
    HOME,
    DASHBOARD,
    ADD_MONEY,
    WITHDRAW
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    ledgerState: UiState<List<RewardLedgerEntry>>,
    publicConfig: AppPublicConfig? = null,
    userDisplayName: String = "",
    walletConfig: WalletConfig = WalletConfig(),
    walletAccount: WalletAccount = WalletAccount(),
    walletTransactions: List<WalletTransaction> = emptyList(),
    depositRequests: List<DepositRequest> = emptyList(),
    withdrawalRequests: List<WithdrawalRequest> = emptyList(),
    learningPointsAccount: LearningPointsAccount? = null,
    learningPointsLedger: List<LearningPointsLedgerEntry> = emptyList(),
    educationalBenefits: List<EducationalBenefit> = emptyList(),
    packUnlocks: List<PackUnlockItem> = emptyList(),
    activeCoupons: List<PublicCouponItem> = emptyList(),
    sheets: List<QuizSheet> = emptyList(),
    isBusy: Boolean,
    onBack: () -> Unit,
    onRefreshWallet: () -> Unit = {},
    onPlayQuizClick: () -> Unit = {},
    onRedeemCoupon: (String) -> Unit,
    onRedeemBenefit: (String) -> Unit = {},
    onSubmitDeposit: (
        provider: String,
        amount: Double,
        trxId: String,
        senderNumber: String,
        onResult: (DepositSubmissionResult) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onSavePayoutPin: (
        provider: String,
        accountNumber: String,
        pin: String,
        currentPin: String,
        onSaved: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onSubmitWithdraw: (
        provider: String,
        accountNumber: String,
        amount: Double,
        pin: String,
        onSubmitted: (WithdrawSubmissionResult) -> Unit
    ) -> Unit = { _, _, _, _, _ -> }
) {
    var subRoute by remember { mutableStateOf(WalletSubRoute.HOME) }

    LaunchedEffect(Unit) {
        onRefreshWallet()
    }

    when (subRoute) {
        WalletSubRoute.DASHBOARD -> WalletDashboardView(
            walletAccount = walletAccount,
            transactions = walletTransactions,
            deposits = depositRequests,
            withdrawals = withdrawalRequests,
            onBack = { subRoute = WalletSubRoute.HOME },
            onStartAddMoney = { subRoute = WalletSubRoute.ADD_MONEY },
            onStartWithdraw = { subRoute = WalletSubRoute.WITHDRAW }
        )

        WalletSubRoute.ADD_MONEY -> AddMoneyFlowView(
            walletConfig = walletConfig,
            isBusy = isBusy,
            onBack = { subRoute = WalletSubRoute.HOME },
            onSubmitDeposit = onSubmitDeposit
        )

        WalletSubRoute.WITHDRAW -> WithdrawFlowView(
            walletAccount = walletAccount,
            walletConfig = walletConfig,
            isBusy = isBusy,
            onBack = { subRoute = WalletSubRoute.HOME },
            onTrackStatus = { subRoute = WalletSubRoute.DASHBOARD },
            onSavePayoutPin = onSavePayoutPin,
            onSubmitWithdraw = onSubmitWithdraw
        )

        WalletSubRoute.HOME -> WalletHomeContent(
            ledgerState = ledgerState,
            publicConfig = publicConfig,
            userDisplayName = userDisplayName,
            walletConfig = walletConfig,
            walletAccount = walletAccount,
            walletTransactions = walletTransactions,
            learningPointsAccount = learningPointsAccount,
            learningPointsLedger = learningPointsLedger,
            educationalBenefits = educationalBenefits,
            packUnlocks = packUnlocks,
            activeCoupons = activeCoupons,
            sheets = sheets,
            isBusy = isBusy,
            onBack = onBack,
            onRefreshWallet = onRefreshWallet,
            onOpenDashboard = { subRoute = WalletSubRoute.DASHBOARD },
            onOpenAddMoney = { subRoute = WalletSubRoute.ADD_MONEY },
            onOpenWithdraw = { subRoute = WalletSubRoute.WITHDRAW },
            onPlayQuizClick = onPlayQuizClick,
            onRedeemCoupon = onRedeemCoupon,
            onRedeemBenefit = onRedeemBenefit
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletHomeContent(
    ledgerState: UiState<List<RewardLedgerEntry>>,
    publicConfig: AppPublicConfig?,
    userDisplayName: String,
    walletConfig: WalletConfig,
    walletAccount: WalletAccount,
    walletTransactions: List<WalletTransaction>,
    learningPointsAccount: LearningPointsAccount?,
    learningPointsLedger: List<LearningPointsLedgerEntry>,
    educationalBenefits: List<EducationalBenefit>,
    packUnlocks: List<PackUnlockItem>,
    activeCoupons: List<PublicCouponItem>,
    sheets: List<QuizSheet>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onRefreshWallet: () -> Unit = {},
    onOpenDashboard: () -> Unit,
    onOpenAddMoney: () -> Unit,
    onOpenWithdraw: () -> Unit,
    onPlayQuizClick: () -> Unit,
    onRedeemCoupon: (String) -> Unit,
    onRedeemBenefit: (String) -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var couponInput by remember { mutableStateOf("") }
    var showCouponsSheet by remember { mutableStateOf(true) }
    var selectedReceipt by remember { mutableStateOf<ReceiptUiModel?>(null) }
    val sheetLookup = remember(sheets) { sheets.associateBy { it.id } }
    val showLearningPoints = publicConfig?.learningPointsEnabled == true || publicConfig?.rewardsEnabled == true
    val showEducationalBenefits = publicConfig?.educationalBenefitsEnabled != false
    val walletActive = walletConfig.walletEnabled && (publicConfig?.walletEnabled != false)

    selectedReceipt?.let { receipt ->
        PaymentReceiptDialog(receipt = receipt, onDismiss = { selectedReceipt = null })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.walletTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.cancel)
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = ledgerState is UiState.Loading,
            onRefresh = onRefreshWallet,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (userDisplayName.isNotBlank()) {
                item {
                    Text(
                        text = "${s.walletHomeHello}, ${userDisplayName.substringBefore(" ")}!",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("wallet_greeting_text")
                    )
                }
            }

            if (walletActive) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDashboard)
                            .testTag("wallet_balance_hero_card"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                )
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.yourWalletBalance,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = s.viewDetailsBtn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            }

                            Text(
                                text = formatBdtPrice(walletAccount.totalBalance, lang),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.testTag("wallet_hero_balance_value")
                            )

                            Text(
                                text = "${s.addMoneyBalanceLabel}: ${formatBdtPrice(walletAccount.addMoneyBalance, lang)}  •  ${s.rewardBalanceLabel}: ${formatBdtPrice(walletAccount.rewardBalance, lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WalletQuickTile(
                            icon = Icons.Rounded.AddCircle,
                            label = s.addMoneyBtn,
                            onClick = onOpenAddMoney,
                            modifier = Modifier.weight(1f).testTag("wallet_add_money_btn")
                        )
                        WalletQuickTile(
                            icon = Icons.Rounded.Payments,
                            label = s.withdrawBtn,
                            onClick = onOpenWithdraw,
                            modifier = Modifier.weight(1f).testTag("wallet_withdraw_btn")
                        )
                        WalletQuickTile(
                            icon = Icons.Rounded.ConfirmationNumber,
                            label = s.couponsQuickBtn,
                            onClick = { showCouponsSheet = !showCouponsSheet },
                            modifier = Modifier.weight(1f).testTag("wallet_coupons_btn")
                        )
                    }
                }

                if (!walletConfig.manualPaymentEnabled && !walletConfig.autoPaymentEnabled) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth().testTag("wallet_payments_coming_soon")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(s.paymentsComingSoonTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(s.paymentsUnavailableNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null)
                            Text(s.walletDisabledNotice, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onPlayQuizClick)
                        .testTag("wallet_play_quiz_cta"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = s.playQuizEarnTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = s.playQuizEarnSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = s.startQuizBtn,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            if (walletActive && walletTransactions.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.recentTransactionsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onOpenDashboard) { Text(s.viewDetailsBtn) }
                    }
                }
                items(walletTransactions.take(4), key = { "home_tx_${it.id}" }) { tx ->
                    val isCredit = tx.direction == "credit"
                    val (title, _) = bilingualText(tx.titleEn.ifBlank { tx.type }, tx.titleBn, lang)
                    val amountColor = if (isCredit) QuizSemanticColors.Correct else MaterialTheme.colorScheme.error
                    val prefix = if (isCredit) "+ " else "- "
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReceipt = ReceiptUiModel.fromTransaction(tx, title) }
                            .testTag("home_tx_${tx.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                val sub = listOf(tx.provider.uppercase(), tx.trxId, tx.receiptId).filter { it.isNotBlank() }.joinToString(" • ")
                                Text(
                                    text = if (sub.isNotBlank()) "$sub • ${s.tapForReceiptHint}" else s.tapForReceiptHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$prefix${formatBdtPrice(tx.amount, lang)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = amountColor
                            )
                        }
                    }
                }
            }

            if (showLearningPoints) {
                val available = learningPointsAccount?.availablePoints ?: 0L
                val earned = learningPointsAccount?.totalEarned ?: 0L
                val redeemed = learningPointsAccount?.totalRedeemed ?: 0L
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("learning_points_summary_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Stars, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(s.learningPointsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                PointMetric(s.availablePointsLabel, formatNumberForLanguage(available, lang))
                                PointMetric(s.totalEarnedLabel, formatNumberForLanguage(earned, lang))
                                PointMetric(s.totalRedeemedLabel, formatNumberForLanguage(redeemed, lang))
                            }
                        }
                    }
                }
            }

            if (showCouponsSheet) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(s.redeemCoupon, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = couponInput,
                                    onValueChange = { couponInput = it.uppercase() },
                                    label = { Text(s.couponCodeHint) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("coupon_code_input")
                                )
                                Button(
                                    onClick = {
                                        if (couponInput.isNotBlank()) {
                                            onRedeemCoupon(couponInput)
                                            couponInput = ""
                                        }
                                    },
                                    enabled = !isBusy && couponInput.isNotBlank(),
                                    modifier = Modifier.testTag("redeem_coupon_button")
                                ) {
                                    Text(s.confirm)
                                }
                            }
                        }
                    }
                }
            }

            if (activeCoupons.isNotEmpty()) {
                item {
                    Text(s.availableCouponsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(activeCoupons, key = { "coupon_${it.id}" }) { coupon ->
                    val (cDesc, _) = bilingualText(coupon.descriptionEn, coupon.descriptionBn, lang)
                    val targetSheet = sheetLookup[coupon.targetSheetId]
                    val alreadyUnlocked = packUnlocks.any { it.sheetId == coupon.targetSheetId && it.active }
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("available_coupon_${coupon.code}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(coupon.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                if (targetSheet != null) {
                                    val (sTitle, _) = bilingualText(targetSheet.titleEn, targetSheet.titleBn, lang)
                                    Text(sTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                if (cDesc.isNotBlank()) {
                                    Text(cDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (alreadyUnlocked) {
                                StatusBadge(
                                    label = s.unlockedBadge,
                                    containerColor = QuizSemanticColors.Correct.copy(alpha = 0.2f),
                                    contentColor = QuizSemanticColors.Correct
                                )
                            } else {
                                Button(
                                    onClick = { onRedeemCoupon(coupon.code) },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("apply_coupon_${coupon.code}")
                                ) {
                                    Text(s.applyCouponBtn)
                                }
                            }
                        }
                    }
                }
            }

            if (packUnlocks.isNotEmpty()) {
                item {
                    Text(s.unlockedBadge, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(packUnlocks.filter { it.active }, key = { "unlock_${it.id}" }) { unlock ->
                    val sheet = sheetLookup[unlock.sheetId]
                    val title = if (sheet != null) bilingualText(sheet.titleEn, sheet.titleBn, lang).first else unlock.sheetId
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = QuizSemanticColors.Correct)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    val valueLabel = if (unlock.priceBdtSnapshot > 0.0) {
                                        "${unlock.source.uppercase()} • ${formatBdtPrice(unlock.priceBdtSnapshot, lang)}"
                                    } else {
                                        unlock.source.uppercase()
                                    }
                                    Text(valueLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            StatusBadge(
                                label = s.unlockedBadge,
                                containerColor = QuizSemanticColors.Correct.copy(alpha = 0.2f),
                                contentColor = QuizSemanticColors.Correct
                            )
                        }
                    }
                }
            }

            if (showLearningPoints && educationalBenefits.isNotEmpty() && showEducationalBenefits) {
                item {
                    Text(s.benefitsCatalogTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                val available = learningPointsAccount?.availablePoints ?: 0L
                items(educationalBenefits, key = { "benefit_${it.id}" }) { benefit ->
                    val (bTitle, _) = bilingualText(benefit.titleEn, benefit.titleBn, lang)
                    val (bDesc, _) = bilingualText(benefit.descriptionEn, benefit.descriptionBn, lang)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(bTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (bDesc.isNotBlank()) {
                                        Text(bDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${formatNumberForLanguage(benefit.pointsCost, lang)} pts", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Button(
                                onClick = { onRedeemBenefit(benefit.id) },
                                enabled = !isBusy && available >= benefit.pointsCost,
                                modifier = Modifier.testTag("redeem_benefit_${benefit.id}")
                            ) {
                                Text(s.redeemBenefitBtn)
                            }
                        }
                    }
                }
            }

            if (learningPointsLedger.isNotEmpty()) {
                item {
                    Text(s.pointsLedgerTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(learningPointsLedger, key = { "lp_${it.id}" }) { entry ->
                    val (reason, _) = bilingualText(entry.reasonEn, entry.reasonBn, lang)
                    val sign = if (entry.pointsDelta >= 0) "+" else ""
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$sign${formatNumberForLanguage(entry.pointsDelta, lang)} pts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (reason.isNotBlank()) {
                                    Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            StatusBadge(
                                label = entry.type.uppercase(),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            when (ledgerState) {
                is UiState.Loading -> item { SkeletonCard(heightDp = 92) }
                is UiState.Error -> item { ErrorStateCard(ledgerState.message, onRetry = onRefreshWallet) }
                is UiState.Success -> {
                    if (ledgerState.data.isEmpty() && walletTransactions.isEmpty() && learningPointsLedger.isEmpty() && packUnlocks.isEmpty()) {
                        item { EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle) }
                    } else if (ledgerState.data.isNotEmpty()) {
                        items(ledgerState.data, key = { it.id }) { entry ->
                            val (note, _) = bilingualText(entry.noteEn, entry.noteBn, lang)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(entry.amountLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (note.isNotBlank()) {
                                                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    StatusBadge(
                                        label = entry.type.uppercase(),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
private fun WalletQuickTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(84.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun PointMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
