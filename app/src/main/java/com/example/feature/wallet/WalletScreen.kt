package com.example.feature.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.data.model.EducationalBenefit
import com.example.data.model.LearningPointsAccount
import com.example.data.model.LearningPointsLedgerEntry
import com.example.data.model.PackUnlockItem
import com.example.data.model.PublicCouponItem
import com.example.data.model.QuizSheet
import com.example.data.model.RewardLedgerEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    ledgerState: UiState<List<RewardLedgerEntry>>,
    publicConfig: AppPublicConfig? = null,
    learningPointsAccount: LearningPointsAccount? = null,
    learningPointsLedger: List<LearningPointsLedgerEntry> = emptyList(),
    educationalBenefits: List<EducationalBenefit> = emptyList(),
    packUnlocks: List<PackUnlockItem> = emptyList(),
    activeCoupons: List<PublicCouponItem> = emptyList(),
    sheets: List<QuizSheet> = emptyList(),
    isBusy: Boolean,
    onBack: () -> Unit,
    onRedeemCoupon: (String) -> Unit,
    onRedeemBenefit: (String) -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var couponInput by remember { mutableStateOf("") }
    val sheetLookup = remember(sheets) { sheets.associateBy { it.id } }
    val showLearningPoints = publicConfig?.learningPointsEnabled == true || publicConfig?.rewardsEnabled == true

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (publicConfig?.learningPointsEnabled == true) s.learningPointsTitle else s.walletTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.cancel)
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
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(
                            label = s.learningPointsNotCashBadge,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text(s.walletNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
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
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

            // Unlocked Paid Educational Packs (৳)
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

            // Non-cash Educational Benefits Catalog
            if (showLearningPoints && educationalBenefits.isNotEmpty() && (publicConfig?.educationalBenefitsEnabled != false)) {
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

            // Learning Points Ledger History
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
                is UiState.Error -> item { ErrorStateCard(ledgerState.message, onRetry = onBack) }
                is UiState.Success -> {
                    if (ledgerState.data.isEmpty() && learningPointsLedger.isEmpty() && packUnlocks.isEmpty()) {
                        item { EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle) }
                    } else {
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

@Composable
private fun PointMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
