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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
    BackHandler(onBack = onBack)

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
                        amountText = "+ ${formatBdtPrice(dep.amount, lang)}",
                        status = dep.status,
                        isCredit = true
                    )
                }
                items(withdrawals.take(4), key = { "wd_${it.id}" }) { wd ->
                    RequestStatusRow(
                        title = "${wd.provider.uppercase()} • ${wd.accountMasked.ifBlank { wd.accountNumber }}",
                        amountText = "- ${formatBdtPrice(wd.amount, lang)}",
                        status = wd.status,
                        isCredit = false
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
                        modifier = Modifier.fillMaxWidth().testTag("wallet_tx_${tx.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                val sub = listOf(tx.provider.uppercase(), tx.trxId).filter { it.isNotBlank() }.joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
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
    amountText: String,
    status: String,
    isCredit: Boolean
) {
    val badgeColor = when (status.lowercase()) {
        "approved", "completed" -> QuizSemanticColors.Correct
        "rejected", "failed" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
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

    var step by remember { mutableIntStateOf(0) } // 0=Select & Amount, 1=Pay & TrxID, 2=Result
    var selectedMethod by remember { mutableStateOf("bkash") }
    var amountInput by remember {
        mutableStateOf(walletConfig.defaultDepositAmount.toLong().toString())
    }
    var trxIdInput by remember { mutableStateOf("") }
    var senderInput by remember { mutableStateOf("") }
    var resultState by remember { mutableStateOf<DepositSubmissionResult?>(null) }

    BackHandler {
        if (step == 1) step = 0 else onBack()
    }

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
            when (step) {
                0 -> {
                    Text(s.choosePaymentMethod, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WalletPaymentBrands.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { brand ->
                                    val selected = selectedMethod == brand.id
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedMethod = brand.id }
                                            .testTag("deposit_method_${brand.id}"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (selected) brand.accent.copy(alpha = 0.14f)
                                            else MaterialTheme.colorScheme.surfaceContainer
                                        ),
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) brand.accent else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(brand.accent),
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
                                                fontWeight = FontWeight.Bold
                                            )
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
                        enabled = parsedAmount >= walletConfig.minDeposit && parsedAmount <= walletConfig.maxDeposit,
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
                    val isVerified = res?.autoVerified == true || res?.status == "approved"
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
                            Text(
                                text = if (isVerified) {
                                    "${formatBdtPrice(res.amount, lang)} ${s.addedToWalletMsg}"
                                } else {
                                    s.depositPendingDesc
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (isVerified) {
                                Text(
                                    text = "${s.newBalanceLabel}: ${formatBdtPrice(res.newBalance, lang)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = QuizSemanticColors.Correct
                                )
                                StatusBadge(
                                    label = s.verifiedByFirebaseLabel,
                                    containerColor = QuizSemanticColors.Correct.copy(alpha = 0.16f),
                                    contentColor = QuizSemanticColors.Correct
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
