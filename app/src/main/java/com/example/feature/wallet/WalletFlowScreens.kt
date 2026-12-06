package com.example.feature.wallet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.common.EmptyStateView
import com.example.core.common.StatusBadge
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.formatBdtPrice
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.DepositRequest
import com.example.data.model.WalletAccount
import com.example.data.model.WalletConfig
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.example.data.remote.DepositSubmissionResult
import com.example.data.remote.WithdrawSubmissionResult
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

internal data class PaymentBrand(
    val id: String,
    val label: String,
    val accent: Color
)

internal val WalletPaymentBrands = listOf(
    PaymentBrand("bkash", "bKash", Color(0xFFE2136E)),
    PaymentBrand("nagad", "Nagad", Color(0xFFF6921E)),
    PaymentBrand("rocket", "Rocket", Color(0xFF8C3494)),
    PaymentBrand("upay", "Upay", Color(0xFF0072BC))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WalletDashboardView(
    walletAccount: WalletAccount,
    transactions: List<WalletTransaction>,
    deposits: List<DepositRequest>,
    withdrawals: List<WithdrawalRequest>,
    onBack: () -> Unit,
    onStartAddMoney: () -> Unit,
    onStartWithdraw: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var selectedReceipt by remember { mutableStateOf<ReceiptUiModel?>(null) }
    BackHandler(onBack = onBack)

    selectedReceipt?.let { receipt ->
        PaymentReceiptDialog(receipt = receipt, onDismiss = { selectedReceipt = null })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.walletDashboardTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_dashboard_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("wallet_dashboard_balance_card"),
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
                                        MaterialTheme.colorScheme.tertiary
                                    )
                                )
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.availableBalanceLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                            )
                            if (walletAccount.verified) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = QuizSemanticColors.Correct.copy(alpha = 0.25f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = s.verifiedBadgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = formatBdtPrice(walletAccount.totalBalance, lang),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = s.addMoneyBalanceLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = formatBdtPrice(walletAccount.addMoneyBalance, lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = s.rewardBalanceLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = formatBdtPrice(walletAccount.rewardBalance, lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onStartAddMoney,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_add_money_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.addMoneyBtn, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onStartWithdraw,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_withdraw_btn"),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.withdrawBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (deposits.isNotEmpty() || withdrawals.isNotEmpty()) {
                item {
                    Text(s.withdrawalStatusTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(deposits.take(4), key = { "dep_${it.id}" }) { dep ->
                    RequestStatusRow(
                        title = "${dep.provider.uppercase()} • ${dep.trxId}",
                        subtitle = s.tapForReceiptHint,
                        amountText = "+ ${formatBdtPrice(dep.amount, lang)}",
                        status = dep.status,
                        isCredit = true,
                        modifier = Modifier.testTag("dashboard_dep_${dep.id}"),
                        onClick = { selectedReceipt = ReceiptUiModel.fromDeposit(dep, s.addMoneyBtn) }
                    )
                }
                items(withdrawals.take(4), key = { "wd_${it.id}" }) { wd ->
                    RequestStatusRow(
                        title = "${wd.provider.uppercase()} • ${wd.accountMasked.ifBlank { wd.accountNumber }}",
                        subtitle = s.tapForReceiptHint,
                        amountText = "- ${formatBdtPrice(wd.amount, lang)}",
                        status = wd.status,
                        isCredit = false,
                        modifier = Modifier.testTag("dashboard_wd_${wd.id}"),
                        onClick = { selectedReceipt = ReceiptUiModel.fromWithdrawal(wd, s.withdrawBtn) }
                    )
                }
            }

            item {
                Text(s.recentTransactionsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (transactions.isEmpty()) {
                item {
                    EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle)
                }
            } else {
                items(transactions, key = { "tx_${it.id}" }) { tx ->
                    val isCredit = tx.direction == "credit"
                    val (title, _) = bilingualText(tx.titleEn.ifBlank { tx.type }, tx.titleBn, lang)
                    val amountColor = if (isCredit) QuizSemanticColors.Correct else MaterialTheme.colorScheme.error
                    val prefix = if (isCredit) "+ " else "- "
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReceipt = ReceiptUiModel.fromTransaction(tx, title) }
                            .testTag("wallet_tx_${tx.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
        }
    }
}

@Composable
private fun RequestStatusRow(
    title: String,
    subtitle: String,
    amountText: String,
    status: String,
    isCredit: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val badgeColor = when (status.lowercase()) {
        "approved", "completed" -> QuizSemanticColors.Correct
        "rejected", "failed" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCredit) QuizSemanticColors.Correct else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(
                label = status.uppercase(),
                containerColor = badgeColor.copy(alpha = 0.18f),
                contentColor = badgeColor
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AddMoneyFlowView(
    walletConfig: WalletConfig,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitDeposit: (
        provider: String,
        amount: Double,
        trxId: String,
        senderNumber: String,
        onResult: (DepositSubmissionResult) -> Unit
    ) -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val enabledMethodIds = remember(walletConfig.methodEnabled) {
        WalletPaymentBrands.map { it.id }.filter { walletConfig.methodEnabled[it] != false }
    }
    var step by remember { mutableIntStateOf(0) } // 0=Select & Amount, 1=Pay & TrxID, 2=Result
    var selectedMethod by remember(enabledMethodIds) {
        mutableStateOf(enabledMethodIds.firstOrNull() ?: "bkash")
    }
    var amountInput by remember {
        mutableStateOf(walletConfig.defaultDepositAmount.toLong().toString())
    }
    var trxIdInput by remember { mutableStateOf("") }
    var senderInput by remember { mutableStateOf("") }
    var resultState by remember { mutableStateOf<DepositSubmissionResult?>(null) }

    BackHandler {
        if (step == 1) step = 0 else onBack()
    }

    val manualEnabled = walletConfig.manualPaymentEnabled
    val autoEnabled = walletConfig.autoPaymentEnabled
    val anyPaymentEnabled = manualEnabled || autoEnabled
    val isAutoVerifyMode = autoEnabled && (
        (walletConfig.depositMode.lowercase() != "manual" && walletConfig.autoVerifyEnabled) || !manualEnabled
    )
    val isSelectedMethodEnabled = walletConfig.methodEnabled[selectedMethod] != false
    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val merchantNumber = walletConfig.providerNumbers[selectedMethod]
        ?: walletConfig.providerNumbers["bkash"].orEmpty()
    val quickAmounts = walletConfig.quickDepositAmounts.ifEmpty { listOf(50.0, 100.0, 200.0, 500.0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (step == 1) s.paymentTitle else s.addMoneyBtn) },
                navigationIcon = {
                    IconButton(
                        onClick = { if (step == 1) step = 0 else onBack() },
                        modifier = Modifier.testTag("add_money_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!anyPaymentEnabled) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_money_coming_soon_card")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadge(
                            label = s.paymentsComingSoonTitle,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = s.paymentsUnavailableNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                return@Scaffold
            }

            when (step) {
                0 -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isAutoVerifyMode) QuizSemanticColors.Correct.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.secondaryContainer
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("deposit_mode_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(s.depositModeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isAutoVerifyMode) s.autoVerifyActiveHint else s.manualVerifyActiveHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusBadge(
                                label = if (isAutoVerifyMode) s.autoModeLabel else s.manualModeLabel,
                                containerColor = if (isAutoVerifyMode) QuizSemanticColors.Correct else MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        }
                    }

                    Text(
                        text = s.gatewayNotConfiguredNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("deposit_gateway_honesty_notice")
                    )

                    Text(s.choosePaymentMethod, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WalletPaymentBrands.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { brand ->
                                    val methodEnabled = walletConfig.methodEnabled[brand.id] != false
                                    val selected = selectedMethod == brand.id
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(enabled = methodEnabled) { selectedMethod = brand.id }
                                            .testTag("deposit_method_${brand.id}"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = when {
                                                !methodEnabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                                selected -> brand.accent.copy(alpha = 0.14f)
                                                else -> MaterialTheme.colorScheme.surfaceContainer
                                            }
                                        ),
                                        border = BorderStroke(
                                            width = if (selected && methodEnabled) 2.dp else 1.dp,
                                            color = if (selected && methodEnabled) brand.accent else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(if (methodEnabled) brand.accent else MaterialTheme.colorScheme.outline),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = brand.label.take(1),
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(
                                                    text = brand.label,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (methodEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (!methodEnabled) {
                                                Text(
                                                    text = s.methodDisabledMsg,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(s.enterAmountLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickAmounts.forEach { amt ->
                            val clean = amt.toLong().toString()
                            FilterChip(
                                selected = amountInput == clean,
                                onClick = { amountInput = clean },
                                label = { Text(formatBdtPrice(amt, lang)) },
                                modifier = Modifier.testTag("quick_deposit_$clean")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { next ->
                            if (next.all { it.isDigit() || it == '.' }) amountInput = next
                        },
                        label = { Text(s.enterCustomAmountHint) },
                        prefix = { Text("৳ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("deposit_amount_input")
                    )

                    Text(
                        text = "Min: ${formatBdtPrice(walletConfig.minDeposit, lang)} • Max: ${formatBdtPrice(walletConfig.maxDeposit, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = { step = 1 },
                        enabled = isSelectedMethodEnabled && parsedAmount >= walletConfig.minDeposit && parsedAmount <= walletConfig.maxDeposit,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("proceed_to_pay_btn")
                    ) {
                        Text(s.proceedToPayBtn, fontWeight = FontWeight.Bold)
                    }
                }

                1 -> {
                    val brand = WalletPaymentBrands.firstOrNull { it.id == selectedMethod } ?: WalletPaymentBrands.first()
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "${s.sendMoneyToLabel} (${brand.label})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = merchantNumber.ifBlank { "Contact Admin" },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(merchantNumber))
                                        scope.launch { snackbarHostState.showSnackbar(s.copiedToClipboardMsg) }
                                    },
                                    modifier = Modifier.testTag("copy_merchant_number_btn")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.copyNumberBtn)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(s.amountLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = formatBdtPrice(parsedAmount, lang),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(parsedAmount.toLong().toString()))
                                        scope.launch { snackbarHostState.showSnackbar(s.copiedToClipboardMsg) }
                                    },
                                    modifier = Modifier.testTag("copy_deposit_amount_btn")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.copyAmountBtn)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = trxIdInput,
                            onValueChange = { trxIdInput = it.uppercase().trim() },
                            label = { Text(s.transactionIdLabel) },
                            placeholder = { Text(s.trxIdHint) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("deposit_trxid_input")
                        )
                        OutlinedButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                if (pasted.isNotEmpty()) trxIdInput = pasted.uppercase()
                            },
                            modifier = Modifier.height(54.dp).testTag("paste_trxid_btn")
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.pasteBtn)
                        }
                    }

                    OutlinedTextField(
                        value = senderInput,
                        onValueChange = { senderInput = it },
                        label = { Text("${s.phoneOptionalHint} (Sender)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = s.autoVerifyHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            onSubmitDeposit(selectedMethod, parsedAmount, trxIdInput, senderInput) { res ->
                                resultState = res
                                step = 2
                            }
                        },
                        enabled = !isBusy && trxIdInput.length >= 4,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("verify_payment_btn")
                    ) {
                        Text(if (isBusy) s.loading else s.verifyPaymentBtn, fontWeight = FontWeight.Bold)
                    }
                }

                2 -> {
                    val res = resultState
                    val isVerified = res?.autoVerified == true && res.status == "approved"
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("deposit_result_card"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isVerified) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                tint = if (isVerified) QuizSemanticColors.Correct else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = if (isVerified) s.paymentSuccessTitle else s.depositPendingTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            val confirmedRes = res
                            Text(
                                text = if (isVerified && confirmedRes != null) {
                                    "${formatBdtPrice(confirmedRes.amount, lang)} ${s.addedToWalletMsg}"
                                } else {
                                    s.depositPendingDesc
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            val receipt = confirmedRes?.receiptId.orEmpty()
                            if (receipt.isNotBlank()) {
                                Text(
                                    text = "${s.receiptIdLabel}: $receipt",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (isVerified && confirmedRes != null) {
                                Text(
                                    text = "${s.newBalanceLabel}: ${formatBdtPrice(confirmedRes.newBalance, lang)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = QuizSemanticColors.Correct
                                )
                                StatusBadge(
                                    label = s.verifiedByFirebaseLabel,
                                    containerColor = QuizSemanticColors.Correct.copy(alpha = 0.16f),
                                    contentColor = QuizSemanticColors.Correct
                                )
                            } else {
                                StatusBadge(
                                    label = s.manualModeLabel,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("deposit_done_back_btn")
                            ) {
                                Text(s.backToWalletBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WithdrawFlowView(
    walletAccount: WalletAccount,
    walletConfig: WalletConfig,
    isBusy: Boolean,
    onBack: () -> Unit,
    onTrackStatus: () -> Unit,
    onSavePayoutPin: (provider: String, accountNumber: String, pin: String, currentPin: String, onSaved: () -> Unit) -> Unit,
    onSubmitWithdraw: (provider: String, accountNumber: String, amount: Double, pin: String, onSubmitted: (WithdrawSubmissionResult) -> Unit) -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var step by remember { mutableIntStateOf(0) } // 0=Amount+Method+Saved Card/PIN, 1=Confirm, 2=Submitted
    var amountInput by remember {
        mutableStateOf(walletConfig.minWithdraw.toLong().toString())
    }
    var selectedMethod by remember(walletAccount.savedMethod) {
        mutableStateOf(walletAccount.savedMethod.ifBlank { "bkash" })
    }
    var accountInput by remember(walletAccount.savedAccountNumber) {
        mutableStateOf(walletAccount.savedAccountNumber)
    }
    var pinInput by remember { mutableStateOf("") }
    var currentPinInput by remember { mutableStateOf("") }
    var showPinSetup by remember { mutableStateOf(!walletAccount.hasWithdrawPin || walletAccount.savedAccountNumber.isBlank()) }
    var newPinInput by remember { mutableStateOf("") }
    var submittedResult by remember { mutableStateOf<WithdrawSubmissionResult?>(null) }

    BackHandler {
        if (step == 1) step = 0 else onBack()
    }

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val isAmountValid = parsedAmount >= walletConfig.minWithdraw &&
        parsedAmount <= walletConfig.maxWithdraw &&
        parsedAmount <= walletAccount.totalBalance

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (step) {
                            1 -> s.confirmWithdrawalTitle
                            2 -> s.withdrawalStatusTitle
                            else -> s.withdrawMoneyTitle
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (step == 1) step = 0 else onBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (step) {
                0 -> {
                    // Saved Payout Method Credit-Card Preview + PIN Setup/Update
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF1F2749), Color(0xFF392B74))
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = Color.White)
                                    Text(s.savedPayoutMethodTitle, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { showPinSetup = !showPinSetup }) {
                                    Text(if (showPinSetup) s.cancel else s.editProfile, color = Color.White)
                                }
                            }
                            Text(
                                text = if (walletAccount.savedAccountMasked.isNotBlank()) {
                                    "${walletAccount.savedMethod.uppercase()} • ${walletAccount.savedAccountMasked}"
                                } else {
                                    accountInput.ifBlank { "No payout account saved" }
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (walletAccount.hasWithdrawPin) "PIN Configured ✓" else "4–6 digit PIN required",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    if (showPinSetup) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = accountInput,
                                    onValueChange = { accountInput = it },
                                    label = { Text(s.accountNumberLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("payout_account_input")
                                )
                                if (walletAccount.hasWithdrawPin) {
                                    OutlinedTextField(
                                        value = currentPinInput,
                                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) currentPinInput = it },
                                        label = { Text(s.currentPinLabel) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                OutlinedTextField(
                                    value = newPinInput,
                                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPinInput = it },
                                    label = { Text(s.withdrawPinLabel) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("payout_pin_input")
                                )
                                Button(
                                    onClick = {
                                        onSavePayoutPin(selectedMethod, accountInput, newPinInput, currentPinInput) {
                                            showPinSetup = false
                                            pinInput = newPinInput
                                            newPinInput = ""
                                            currentPinInput = ""
                                        }
                                    },
                                    enabled = !isBusy && accountInput.length >= 10 && newPinInput.length in 4..6,
                                    modifier = Modifier.fillMaxWidth().testTag("save_payout_pin_btn")
                                ) {
                                    Text(s.savePayoutPinBtn)
                                }
                            }
                        }
                    }

                    Text(s.enterAmountLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { next -> if (next.all { it.isDigit() || it == '.' }) amountInput = next },
                        label = { Text(s.enterCustomAmountHint) },
                        prefix = { Text("৳ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
                    )
                    Text(
                        text = "${s.minimumWithdrawLabel}: ${formatBdtPrice(walletConfig.minWithdraw, lang)} • ${s.availableBalanceLabel}: ${formatBdtPrice(walletAccount.totalBalance, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(s.selectMethodTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WalletPaymentBrands.forEach { brand ->
                            val selected = selectedMethod == brand.id
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedMethod = brand.id }
                                    .testTag("withdraw_method_${brand.id}"),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) brand.accent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(brand.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    StatusBadge(
                                        label = s.instantBadge,
                                        containerColor = QuizSemanticColors.Correct.copy(alpha = 0.16f),
                                        contentColor = QuizSemanticColors.Correct
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { step = 1 },
                        enabled = isAmountValid && accountInput.length >= 10 && walletAccount.hasWithdrawPin,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("withdraw_next_btn")
                    ) {
                        Text(s.nextBtn, fontWeight = FontWeight.Bold)
                    }
                }

                1 -> {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SummaryRow(s.methodLabel, selectedMethod.uppercase())
                            SummaryRow(s.amountLabel, formatBdtPrice(parsedAmount, lang))
                            SummaryRow(s.accountLabel, accountInput)
                        }
                    }

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text(s.withdrawPinLabel) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_confirm_pin_input")
                    )

                    Text(
                        text = s.withdrawProcessingNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            onSubmitWithdraw(selectedMethod, accountInput, parsedAmount, pinInput) { res ->
                                submittedResult = res
                                step = 2
                            }
                        },
                        enabled = !isBusy && pinInput.length in 4..6,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_withdraw_btn")
                    ) {
                        Text(if (isBusy) s.loading else s.confirmRequestBtn, fontWeight = FontWeight.Bold)
                    }
                }

                2 -> {
                    val res = submittedResult
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_submitted_card"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = s.requestSubmittedTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = s.requestSubmittedDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (res != null) {
                                Text(
                                    text = "${formatBdtPrice(res.amount, lang)} • ${res.accountMasked}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onTrackStatus,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(s.trackStatusBtn)
                                }
                                Button(
                                    onClick = onBack,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(s.backToWalletBtn)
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
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}

data class ReceiptUiModel(
    val receiptId: String,
    val title: String,
    val provider: String,
    val amount: Double,
    val trxId: String,
    val merchantNumber: String,
    val senderNumber: String,
    val modeAtSubmission: String,
    val verificationSource: String,
    val status: String,
    val adminNote: String,
    val timestampText: String,
    val isCredit: Boolean = true
) {
    companion object {
        private val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)

        private fun formatVerificationSourceLabel(raw: String, autoFallback: Boolean): String {
            return when (raw.trim().lowercase()) {
                "auto_pay", "rtdb_manual_match", "db_record_match" -> "DB Record Match (Admin Verified)"
                "manual_admin", "manual_review" -> "Manual Admin Verification"
                "payout" -> "Manual Payout"
                "" -> if (autoFallback) "DB Record Match (Admin Verified)" else "Manual Admin Verification"
                else -> raw
            }
        }

        fun fromDeposit(dep: DepositRequest, defaultTitle: String): ReceiptUiModel {
            val timeStr = dep.createdAt?.toDate()?.let { fmt.format(it) }.orEmpty()
            return ReceiptUiModel(
                receiptId = dep.receiptId.ifBlank { "RCP-${dep.id.take(8).uppercase()}" },
                title = defaultTitle,
                provider = dep.provider,
                amount = dep.amount,
                trxId = dep.trxId,
                merchantNumber = dep.merchantNumber,
                senderNumber = dep.senderNumber,
                modeAtSubmission = dep.modeAtSubmission.ifBlank { if (dep.autoVerified) "auto" else "manual" },
                verificationSource = formatVerificationSourceLabel(dep.verificationSource, dep.autoVerified),
                status = dep.status,
                adminNote = dep.adminNote.orEmpty(),
                timestampText = timeStr,
                isCredit = true
            )
        }

        fun fromWithdrawal(wd: WithdrawalRequest, defaultTitle: String): ReceiptUiModel {
            val timeStr = wd.createdAt?.toDate()?.let { fmt.format(it) }.orEmpty()
            return ReceiptUiModel(
                receiptId = "WD-${wd.id.take(8).uppercase()}",
                title = defaultTitle,
                provider = wd.provider,
                amount = wd.amount,
                trxId = "",
                merchantNumber = wd.accountNumber.ifBlank { wd.accountMasked },
                senderNumber = wd.userEmail.ifBlank { wd.userId },
                modeAtSubmission = "manual",
                verificationSource = "Manual Payout",
                status = wd.status,
                adminNote = wd.adminNote.orEmpty(),
                timestampText = timeStr,
                isCredit = false
            )
        }

        fun fromTransaction(tx: WalletTransaction, title: String): ReceiptUiModel {
            val timeStr = tx.createdAt?.toDate()?.let { fmt.format(it) }.orEmpty()
            return ReceiptUiModel(
                receiptId = tx.receiptId.ifBlank { "TX-${tx.id.take(8).uppercase()}" },
                title = title,
                provider = tx.provider,
                amount = tx.amount,
                trxId = tx.trxId,
                merchantNumber = tx.merchantNumber,
                senderNumber = tx.senderNumber,
                modeAtSubmission = tx.modeAtSubmission,
                verificationSource = formatVerificationSourceLabel(tx.verificationSource, tx.modeAtSubmission == "auto"),
                status = tx.status,
                adminNote = tx.adminNote,
                timestampText = timeStr,
                isCredit = tx.direction == "credit"
            )
        }
    }
}

@Composable
fun PaymentReceiptDialog(
    receipt: ReceiptUiModel,
    onDismiss: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("payment_receipt_dialog"),
        title = { Text(s.receiptDetailTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(receipt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${if (receipt.isCredit) "+ " else "- "}${formatBdtPrice(receipt.amount, lang)}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (receipt.isCredit) QuizSemanticColors.Correct else MaterialTheme.colorScheme.error
                )
                HorizontalDivider()
                ReceiptLine(s.receiptIdLabel, receipt.receiptId)
                if (receipt.provider.isNotBlank()) ReceiptLine(s.methodLabel, receipt.provider.uppercase())
                if (receipt.trxId.isNotBlank()) ReceiptLine(s.transactionIdLabel, receipt.trxId)
                if (receipt.merchantNumber.isNotBlank()) ReceiptLine(s.merchantAccountLabel, receipt.merchantNumber)
                if (receipt.senderNumber.isNotBlank()) ReceiptLine(s.senderNumberLabel, receipt.senderNumber)
                if (receipt.modeAtSubmission.isNotBlank()) ReceiptLine(s.verificationModeLabel, receipt.modeAtSubmission.uppercase())
                if (receipt.verificationSource.isNotBlank()) ReceiptLine(s.verificationSourceLabel, receipt.verificationSource)
                ReceiptLine("Status", receipt.status.uppercase())
                if (receipt.adminNote.isNotBlank()) ReceiptLine(s.adminNoteLabel, receipt.adminNote)
                if (receipt.timestampText.isNotBlank()) ReceiptLine("Time", receipt.timestampText)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("receipt_dialog_confirm_btn")
            ) { Text(s.confirm) }
        },
        dismissButton = {
            val copyValue = receipt.trxId.ifBlank { receipt.receiptId }
            OutlinedButton(onClick = {
                clipboard.setText(AnnotatedString(copyValue))
                Toast.makeText(context, s.copiedToClipboardMsg, Toast.LENGTH_SHORT).show()
            }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (receipt.trxId.isNotBlank()) s.transactionIdLabel else s.receiptIdLabel)
            }
        }
    )
}

@Composable
private fun ReceiptLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}
