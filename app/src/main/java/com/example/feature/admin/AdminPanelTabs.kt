package com.example.feature.admin

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.common.StatusBadge
import com.example.core.common.dismissFocusAndTextToolbar
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.formatBdtPrice
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.AutoPaymentRecord
import com.example.data.model.BannerItem
import com.example.data.model.IntegrationStatusItem
import com.example.data.model.LoginSliderSettings
import com.example.data.model.SystemBackupItem
import com.example.data.model.WalletConfig

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WalletAndAutoPayAdminSection(
    walletConfig: WalletConfig,
    autoPayments: List<AutoPaymentRecord>,
    isBusy: Boolean,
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
    onSaveWalletConfigExtended: ((
        walletEnabled: Boolean,
        autoVerifyEnabled: Boolean,
        minDeposit: Double,
        maxDeposit: Double,
        defaultDepositAmount: Double,
        minWithdraw: Double,
        maxWithdraw: Double,
        providerNumbers: Map<String, String>,
        depositMode: String,
        methodEnabled: Map<String, Boolean>
    ) -> Unit)? = null,
    onAddAutoPayRecord: (provider: String, trxId: String, amount: Double, senderNumber: String) -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current

    var walletEnabled by remember(walletConfig) { mutableStateOf(walletConfig.walletEnabled) }
    var depositMode by remember(walletConfig) {
        mutableStateOf(
            walletConfig.depositMode.ifBlank {
                if (walletConfig.autoVerifyEnabled) "auto" else "manual"
            }
        )
    }
    var minDep by remember(walletConfig) { mutableStateOf(walletConfig.minDeposit.toLong().toString()) }
    var maxDep by remember(walletConfig) { mutableStateOf(walletConfig.maxDeposit.toLong().toString()) }
    var defDep by remember(walletConfig) { mutableStateOf(walletConfig.defaultDepositAmount.toLong().toString()) }
    var minWd by remember(walletConfig) { mutableStateOf(walletConfig.minWithdraw.toLong().toString()) }
    var maxWd by remember(walletConfig) { mutableStateOf(walletConfig.maxWithdraw.toLong().toString()) }
    var bkashNum by remember(walletConfig) { mutableStateOf(walletConfig.providerNumbers["bkash"].orEmpty()) }
    var nagadNum by remember(walletConfig) { mutableStateOf(walletConfig.providerNumbers["nagad"].orEmpty()) }
    var rocketNum by remember(walletConfig) { mutableStateOf(walletConfig.providerNumbers["rocket"].orEmpty()) }
    var upayNum by remember(walletConfig) { mutableStateOf(walletConfig.providerNumbers["upay"].orEmpty()) }
    var bkashEnabled by remember(walletConfig) { mutableStateOf(walletConfig.methodEnabled["bkash"] != false) }
    var nagadEnabled by remember(walletConfig) { mutableStateOf(walletConfig.methodEnabled["nagad"] != false) }
    var rocketEnabled by remember(walletConfig) { mutableStateOf(walletConfig.methodEnabled["rocket"] != false) }
    var upayEnabled by remember(walletConfig) { mutableStateOf(walletConfig.methodEnabled["upay"] != false) }

    var apProvider by remember { mutableStateOf("bkash") }
    var apTrxId by remember { mutableStateOf("") }
    var apAmount by remember { mutableStateOf("100") }
    var apSender by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.walletConfigTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Wallet Enabled")
                    Switch(checked = walletEnabled, onCheckedChange = { walletEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.depositModeLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    StatusBadge(
                        label = s.gatewayNotConfiguredLabel,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = depositMode == "auto",
                        onClick = { depositMode = "auto" },
                        label = { Text(s.autoModeLabel) },
                        modifier = Modifier.testTag("admin_deposit_mode_auto")
                    )
                    FilterChip(
                        selected = depositMode == "manual",
                        onClick = { depositMode = "manual" },
                        label = { Text(s.manualModeLabel) },
                        modifier = Modifier.testTag("admin_deposit_mode_manual")
                    )
                }
                Text(
                    text = if (depositMode == "auto") s.autoVerifyActiveHint else s.manualVerifyActiveHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = s.gatewayNotConfiguredNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(minDep, { minDep = it }, label = { Text("Min Deposit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(maxDep, { maxDep = it }, label = { Text("Max Deposit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(defDep, { defDep = it }, label = { Text("Default Deposit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(minWd, { minWd = it }, label = { Text("Min Withdraw") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(maxWd, { maxWd = it }, label = { Text("Max Withdraw") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

                Text(s.enabledMethodsLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                listOf(
                    Triple("bkash", "bKash Merchant Number", Pair(bkashNum, bkashEnabled)),
                    Triple("nagad", "Nagad Merchant Number", Pair(nagadNum, nagadEnabled)),
                    Triple("rocket", "Rocket Merchant Number", Pair(rocketNum, rocketEnabled)),
                    Triple("upay", "Upay Merchant Number", Pair(upayNum, upayEnabled))
                ).forEach { (id, label, statePair) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = statePair.first,
                            onValueChange = { next ->
                                when (id) {
                                    "bkash" -> bkashNum = next
                                    "nagad" -> nagadNum = next
                                    "rocket" -> rocketNum = next
                                    else -> upayNum = next
                                }
                            },
                            label = { Text(label) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = statePair.second,
                            onCheckedChange = { checked ->
                                when (id) {
                                    "bkash" -> bkashEnabled = checked
                                    "nagad" -> nagadEnabled = checked
                                    "rocket" -> rocketEnabled = checked
                                    else -> upayEnabled = checked
                                }
                            },
                            modifier = Modifier.testTag("admin_method_switch_$id")
                        )
                    }
                }
                Button(
                    onClick = {
                        val nums = mapOf("bkash" to bkashNum, "nagad" to nagadNum, "rocket" to rocketNum, "upay" to upayNum)
                        val methods = mapOf("bkash" to bkashEnabled, "nagad" to nagadEnabled, "rocket" to rocketEnabled, "upay" to upayEnabled)
                        val auto = depositMode == "auto"
                        if (onSaveWalletConfigExtended != null) {
                            onSaveWalletConfigExtended(
                                walletEnabled,
                                auto,
                                minDep.toDoubleOrNull() ?: 20.0,
                                maxDep.toDoubleOrNull() ?: 50000.0,
                                defDep.toDoubleOrNull() ?: 50.0,
                                minWd.toDoubleOrNull() ?: 100.0,
                                maxWd.toDoubleOrNull() ?: 25000.0,
                                nums,
                                depositMode,
                                methods
                            )
                        } else {
                            onSaveWalletConfig(
                                walletEnabled,
                                auto,
                                minDep.toDoubleOrNull() ?: 20.0,
                                maxDep.toDoubleOrNull() ?: 50000.0,
                                defDep.toDoubleOrNull() ?: 50.0,
                                minWd.toDoubleOrNull() ?: 100.0,
                                maxWd.toDoubleOrNull() ?: 25000.0,
                                nums
                            )
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("admin_save_wallet_cfg_btn")
                ) {
                    Text(s.saveBtn)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.addAutoPayBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("bkash", "nagad", "rocket", "upay").forEach { p ->
                        FilterChip(selected = apProvider == p, onClick = { apProvider = p }, label = { Text(p.uppercase()) })
                    }
                }
                OutlinedTextField(apTrxId, { apTrxId = it.uppercase().trim() }, label = { Text(s.transactionIdLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(apAmount, { apAmount = it }, label = { Text(s.amountLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(apSender, { apSender = it }, label = { Text("Sender Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onAddAutoPayRecord(apProvider, apTrxId, apAmount.toDoubleOrNull() ?: 0.0, apSender)
                        apTrxId = ""
                    },
                    enabled = !isBusy && apTrxId.length >= 4 && (apAmount.toDoubleOrNull() ?: 0.0) > 0.0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.addAutoPayBtn)
                }
            }
        }

        autoPayments.forEach { rec ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("${rec.provider.uppercase()} • ${rec.trxId}", fontWeight = FontWeight.Bold)
                        Text(formatBdtPrice(rec.amount, lang), style = MaterialTheme.typography.bodySmall)
                    }
                    StatusBadge(
                        label = rec.status.uppercase(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SlidersAdminSection(
    banners: List<BannerItem>,
    loginSliderSettings: LoginSliderSettings = LoginSliderSettings(),
    isBusy: Boolean,
    onCreateBanner: (context: Context, imageUri: Uri?, imageUrl: String, title: String, subtitle: String, placement: String, order: Long, onDone: () -> Unit) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onToggleBannerActive: (bannerId: String, active: Boolean) -> Unit = { _, _ -> },
    onUpdateBanner: (bannerId: String, title: String, subtitle: String, placement: String, order: Long, active: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onSaveLoginSliderSettings: (LoginSliderSettings) -> Unit = {}
) {
    val s = strings()
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var imageUrl by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var placement by remember { mutableStateOf("home") }
    var orderInput by remember { mutableStateOf("1") }
    var editingBanner by remember { mutableStateOf<BannerItem?>(null) }

    var lsEnabled by remember(loginSliderSettings) { mutableStateOf(loginSliderSettings.enabled) }
    var lsShowOnLogin by remember(loginSliderSettings) { mutableStateOf(loginSliderSettings.showOnLogin) }
    var lsShowOnRegister by remember(loginSliderSettings) { mutableStateOf(loginSliderSettings.showOnRegister) }
    var lsAutoPlay by remember(loginSliderSettings) { mutableStateOf(loginSliderSettings.autoPlay) }
    var lsInterval by remember(loginSliderSettings) { mutableStateOf(loginSliderSettings.intervalSeconds.toString()) }
    var lsEffect by remember(loginSliderSettings) { mutableStateOf(loginSliderSettings.transitionEffect.ifBlank { "slide" }) }
    var lsSwipe by remember(loginSliderSettings) { mutableStateOf(loginSliderSettings.swipeEnabled) }
    var lsIndicators by remember(loginSliderSettings) { mutableStateOf(loginSliderSettings.showIndicators) }
    var lsLoop by remember(loginSliderSettings) { mutableStateOf(loginSliderSettings.infiniteLoop) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selectedUri = uri
    }

    if (editingBanner != null) {
        val target = editingBanner!!
        var eTitle by remember(target.id) { mutableStateOf(target.titleEn) }
        var eSub by remember(target.id) { mutableStateOf(target.subtitleEn) }
        var ePlacement by remember(target.id) { mutableStateOf(target.placement.ifBlank { "home" }) }
        var eOrder by remember(target.id) { mutableStateOf(target.order.toString()) }
        var eActive by remember(target.id) { mutableStateOf(target.active) }
        AlertDialog(
            onDismissRequest = { editingBanner = null },
            title = { Text(s.editBannerTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(eTitle, { eTitle = it }, label = { Text("Slide Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(eSub, { eSub = it }, label = { Text("Subtitle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = ePlacement == "home", onClick = { ePlacement = "home" }, label = { Text("Home") })
                        FilterChip(selected = ePlacement == "auth", onClick = { ePlacement = "auth" }, label = { Text("Auth") })
                    }
                    OutlinedTextField(
                        eOrder,
                        { eOrder = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Order") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active")
                        Switch(checked = eActive, onCheckedChange = { eActive = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateBanner(target.id, eTitle, eSub, ePlacement, eOrder.toLongOrNull() ?: target.order, eActive)
                        editingBanner = null
                    },
                    enabled = eTitle.isNotBlank()
                ) { Text(s.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { editingBanner = null }) { Text(s.cancel) }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.testTag("login_slider_settings_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.loginSliderSettingsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.enableAuthSliderLabel)
                    Switch(checked = lsEnabled, onCheckedChange = { lsEnabled = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.showOnLoginLabel)
                    Switch(checked = lsShowOnLogin, onCheckedChange = { lsShowOnLogin = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.showOnRegisterLabel)
                    Switch(checked = lsShowOnRegister, onCheckedChange = { lsShowOnRegister = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.autoPlaySliderLabel)
                    Switch(checked = lsAutoPlay, onCheckedChange = { lsAutoPlay = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.swipeEnabledLabel)
                    Switch(checked = lsSwipe, onCheckedChange = { lsSwipe = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.showIndicatorsLabel)
                    Switch(checked = lsIndicators, onCheckedChange = { lsIndicators = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.infiniteLoopLabel)
                    Switch(checked = lsLoop, onCheckedChange = { lsLoop = it })
                }
                Text(s.transitionEffectLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = lsEffect == "slide", onClick = { lsEffect = "slide" }, label = { Text("Slide") })
                    FilterChip(selected = lsEffect == "fade", onClick = { lsEffect = "fade" }, label = { Text("Fade") })
                }
                OutlinedTextField(
                    value = lsInterval,
                    onValueChange = { lsInterval = it.filter(Char::isDigit).take(2) },
                    label = { Text(s.sliderIntervalLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSaveLoginSliderSettings(
                            LoginSliderSettings(
                                enabled = lsEnabled,
                                showOnLogin = lsShowOnLogin,
                                showOnRegister = lsShowOnRegister,
                                autoPlay = lsAutoPlay,
                                intervalSeconds = (lsInterval.toIntOrNull() ?: 5).coerceIn(2, 30),
                                transitionEffect = lsEffect,
                                swipeEnabled = lsSwipe,
                                showIndicators = lsIndicators,
                                infiniteLoop = lsLoop
                            )
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("save_login_slider_settings_btn")
                ) {
                    Text(s.saveBtn)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Image Slider (ImgBB / URL)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(s.placementLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = placement == "home", onClick = { placement = "home" }, label = { Text("Home Slider") })
                    FilterChip(selected = placement == "auth", onClick = { placement = "auth" }, label = { Text("Auth (Login/Reg) Max 3") })
                }
                if (placement == "auth") {
                    Text(s.authSliderMaxWarning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (selectedUri != null) "Image Selected ✓" else "Pick Image (Upload via ImgBB)")
                }
                OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("Or Image URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(title, { title = it }, label = { Text("Slide Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(subtitle, { subtitle = it }, label = { Text("Subtitle (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(orderInput, { orderInput = it }, label = { Text("Display Order") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onCreateBanner(context, selectedUri, imageUrl, title, subtitle, placement, orderInput.toLongOrNull() ?: 0L) {
                            selectedUri = null
                            imageUrl = ""
                            title = ""
                            subtitle = ""
                        }
                    },
                    enabled = !isBusy && (selectedUri != null || imageUrl.isNotBlank()) && title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Publish Slide")
                }
            }
        }

        banners.forEach { b ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (b.imageUrl.isNotBlank()) {
                        AsyncImage(model = b.imageUrl, contentDescription = b.titleEn, modifier = Modifier.size(56.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(b.titleEn.ifBlank { b.titleBn }, fontWeight = FontWeight.Bold)
                        Text("${b.placement.uppercase()} • Order ${b.order}", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = b.active,
                        onCheckedChange = { active -> onToggleBannerActive(b.id, active) },
                        modifier = Modifier.testTag("toggle_banner_${b.id}")
                    )
                    IconButton(
                        onClick = { editingBanner = b },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("edit_banner_${b.id}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = s.editBannerTitle)
                    }
                    IconButton(onClick = { onDeleteBanner(b.id) }, enabled = !isBusy) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BackupAndIntegrationsAdminSection(
    backupConnected: Boolean,
    backups: List<SystemBackupItem>,
    integrations: List<IntegrationStatusItem>,
    isBusy: Boolean,
    onConfigureBackup: (connected: Boolean, schedule: String) -> Unit,
    onRunBackupSync: () -> Unit,
    onTestOrSaveIntegration: (provider: String, apiKey: String?) -> Unit,
    onRemoveIntegration: (provider: String) -> Unit,
    onOpenGeminiLiveSettings: () -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    var geminiKeyInput by remember { mutableStateOf("") }
    var imgbbKeyInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(if (backupConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff, contentDescription = null, tint = if (backupConnected) QuizSemanticColors.Correct else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(s.backupSyncTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    StatusBadge(
                        label = if (backupConnected) "CONNECTED" else "DISCONNECTED",
                        containerColor = if (backupConnected) QuizSemanticColors.Correct.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (backupConnected) QuizSemanticColors.Correct else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (backupConnected) {
                        OutlinedButton(
                            onClick = { onConfigureBackup(false, "manual") },
                            enabled = !isBusy,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) { Text(s.disconnectBackupBtn) }
                    } else {
                        Button(
                            onClick = { onConfigureBackup(true, "daily") },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) { Text(s.connectBackupBtn) }
                    }
                    Button(
                        onClick = onRunBackupSync,
                        enabled = !isBusy && backupConnected,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.syncBackupNowBtn)
                    }
                }
            }
        }

        backups.take(5).forEach { bk ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Backup #${bk.id}", fontWeight = FontWeight.Bold)
                    Text("Users: ${bk.usersCount} • Sheets: ${bk.quizSheetsCount} • Questions: ${bk.questionsCount}", style = MaterialTheme.typography.bodySmall)
                    Text("Wallet Total: ${formatBdtPrice(bk.totalWalletBalanceBdt, lang)} • ${bk.triggeredBy}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        listOf("gemini" to "Gemini AI", "imagebb" to "ImgBB Image Hosting").forEach { (id, title) ->
            val current = integrations.firstOrNull { it.provider == id || it.id == id }
            val inputVal = if (id == "gemini") geminiKeyInput else imgbbKeyInput
            val statusLower = current?.status?.lowercase().orEmpty()
            val signalBg = when (statusLower) {
                "connected" -> QuizSemanticColors.Correct.copy(alpha = 0.16f)
                "error" -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val signalFg = when (statusLower) {
                "connected" -> QuizSemanticColors.Correct
                "error" -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val signalText = when (statusLower) {
                "connected" -> s.connectedSignalLabel.uppercase()
                "error" -> s.disconnectedSignalLabel.uppercase()
                else -> "NOT CONFIGURED"
            }
            Card(
                modifier = Modifier.testTag("integration_card_$id"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp), tint = signalFg)
                            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        StatusBadge(
                            label = signalText,
                            containerColor = signalBg,
                            contentColor = signalFg
                        )
                    }
                    val maskedHint = current?.maskedKeyHint
                    if (!maskedHint.isNullOrBlank()) {
                        Text("Key: $maskedHint", style = MaterialTheme.typography.bodySmall)
                    }
                    if (!current?.modelName.isNullOrBlank() || (current?.latencyMs ?: 0L) > 0L) {
                        val parts = buildList {
                            if (!current?.modelName.isNullOrBlank()) add(current!!.modelName)
                            if ((current?.latencyMs ?: 0L) > 0L) add("${s.latencyLabel}: ${current!!.latencyMs} ms")
                        }
                        Text(parts.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (!current?.lastMessage.isNullOrBlank()) {
                        Text(
                            text = current!!.lastMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (statusLower == "error") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = inputVal,
                        onValueChange = { if (id == "gemini") geminiKeyInput = it else imgbbKeyInput = it },
                        label = { Text("Enter new $title API key (optional to re-test)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                dismissFocusAndTextToolbar(focusManager, textToolbar)
                                onTestOrSaveIntegration(id, inputVal.takeIf { it.isNotBlank() })
                                if (id == "gemini") geminiKeyInput = "" else imgbbKeyInput = ""
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).testTag("test_save_${id}_btn")
                        ) { Text(s.testAndSaveBtn) }
                        OutlinedButton(
                            onClick = { onRemoveIntegration(id) },
                            enabled = !isBusy
                        ) { Text("Remove") }
                    }
                    if (id == "gemini") {
                        OutlinedButton(
                            onClick = onOpenGeminiLiveSettings,
                            modifier = Modifier.fillMaxWidth().testTag("backup_open_gemini_live_btn")
                        ) {
                            Text(s.openGeminiLiveSettingsBtn)
                        }
                    }
                }
            }
        }
    }
}
