package com.example.feature.admin

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.common.StatusBadge
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.BrandingConfig
import com.example.data.model.DiagnosticCheckItem
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.QuizResult
import com.example.feature.main.AppViewModel

@Composable
internal fun AdminBrandingAndFlagsSection(
    brandingConfig: BrandingConfig,
    featureFlagsConfig: FeatureFlagsConfig,
    isBusy: Boolean,
    onSaveBrandingConfig: (BrandingConfig) -> Unit,
    onSaveFeatureFlags: (FeatureFlagsConfig) -> Unit
) {
    val s = strings()

    var appDisplayName by remember { mutableStateOf(brandingConfig.appDisplayName) }
    var brandName by remember { mutableStateOf(brandingConfig.brandName) }
    var organizationName by remember { mutableStateOf(brandingConfig.organizationName) }
    var ownerName by remember { mutableStateOf(brandingConfig.ownerName) }
    var logoUrl by remember { mutableStateOf(brandingConfig.logoUrl) }
    var address by remember { mutableStateOf(brandingConfig.address) }
    var contactPhone by remember { mutableStateOf(brandingConfig.contactPhone) }
    var contactEmail by remember { mutableStateOf(brandingConfig.contactEmail) }
    var websiteUrl by remember { mutableStateOf(brandingConfig.websiteUrl) }
    var supportUrl by remember { mutableStateOf(brandingConfig.supportUrl) }
    var termsUrl by remember { mutableStateOf(brandingConfig.termsUrl) }
    var privacyUrl by remember { mutableStateOf(brandingConfig.privacyUrl) }
    var reportHeader by remember { mutableStateOf(brandingConfig.reportHeader) }
    var reportFooter by remember { mutableStateOf(brandingConfig.reportFooter) }

    LaunchedEffect(brandingConfig) {
        appDisplayName = brandingConfig.appDisplayName
        brandName = brandingConfig.brandName
        organizationName = brandingConfig.organizationName
        ownerName = brandingConfig.ownerName
        logoUrl = brandingConfig.logoUrl
        address = brandingConfig.address
        contactPhone = brandingConfig.contactPhone
        contactEmail = brandingConfig.contactEmail
        websiteUrl = brandingConfig.websiteUrl
        supportUrl = brandingConfig.supportUrl
        termsUrl = brandingConfig.termsUrl
        privacyUrl = brandingConfig.privacyUrl
        reportHeader = brandingConfig.reportHeader
        reportFooter = brandingConfig.reportFooter
    }

    var walletEnabled by remember { mutableStateOf(featureFlagsConfig.walletEnabled) }
    var manualPaymentEnabled by remember { mutableStateOf(featureFlagsConfig.manualPaymentEnabled) }
    var autoPaymentEnabled by remember { mutableStateOf(featureFlagsConfig.autoPaymentEnabled) }
    var aiEnabled by remember { mutableStateOf(featureFlagsConfig.aiEnabled) }
    var leaderboardEnabled by remember { mutableStateOf(featureFlagsConfig.leaderboardEnabled) }
    var rewardsEnabled by remember { mutableStateOf(featureFlagsConfig.rewardsEnabled) }
    var savedQuestionsEnabled by remember { mutableStateOf(featureFlagsConfig.savedQuestionsEnabled) }
    var achievementsEnabled by remember { mutableStateOf(featureFlagsConfig.achievementsEnabled) }
    var slidersEnabled by remember { mutableStateOf(featureFlagsConfig.slidersEnabled) }
    var maintenanceMode by remember { mutableStateOf(featureFlagsConfig.maintenanceMode) }
    var requirePhoneOnRegister by remember { mutableStateOf(featureFlagsConfig.requirePhoneOnRegister) }
    var screenProtectionDefault by remember { mutableStateOf(featureFlagsConfig.screenProtectionDefault) }
    var watermarkDefault by remember { mutableStateOf(featureFlagsConfig.watermarkDefault) }
    var reportDownloadDefault by remember { mutableStateOf(featureFlagsConfig.reportDownloadDefault) }
    var forceUpdate by remember { mutableStateOf(featureFlagsConfig.forceUpdate) }
    var minVersionCode by remember { mutableStateOf(featureFlagsConfig.minVersionCode.toString()) }
    var latestVersionCode by remember { mutableStateOf(featureFlagsConfig.latestVersionCode.toString()) }
    var updateMessageEn by remember { mutableStateOf(featureFlagsConfig.updateMessageEn) }
    var updateUrl by remember { mutableStateOf(featureFlagsConfig.updateUrl) }

    LaunchedEffect(featureFlagsConfig) {
        walletEnabled = featureFlagsConfig.walletEnabled
        manualPaymentEnabled = featureFlagsConfig.manualPaymentEnabled
        autoPaymentEnabled = featureFlagsConfig.autoPaymentEnabled
        aiEnabled = featureFlagsConfig.aiEnabled
        leaderboardEnabled = featureFlagsConfig.leaderboardEnabled
        rewardsEnabled = featureFlagsConfig.rewardsEnabled
        savedQuestionsEnabled = featureFlagsConfig.savedQuestionsEnabled
        achievementsEnabled = featureFlagsConfig.achievementsEnabled
        slidersEnabled = featureFlagsConfig.slidersEnabled
        maintenanceMode = featureFlagsConfig.maintenanceMode
        requirePhoneOnRegister = featureFlagsConfig.requirePhoneOnRegister
        screenProtectionDefault = featureFlagsConfig.screenProtectionDefault
        watermarkDefault = featureFlagsConfig.watermarkDefault
        reportDownloadDefault = featureFlagsConfig.reportDownloadDefault
        forceUpdate = featureFlagsConfig.forceUpdate
        minVersionCode = featureFlagsConfig.minVersionCode.toString()
        latestVersionCode = featureFlagsConfig.latestVersionCode.toString()
        updateMessageEn = featureFlagsConfig.updateMessageEn
        updateUrl = featureFlagsConfig.updateUrl
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Branding & Contact Identity
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.BrandingWatermark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.brandingSettingsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = brandName,
                    onValueChange = { brandName = it },
                    label = { Text("Brand Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_brand_name_input")
                )
                OutlinedTextField(
                    value = appDisplayName,
                    onValueChange = { appDisplayName = it },
                    label = { Text("App Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = organizationName,
                        onValueChange = { organizationName = it },
                        label = { Text(s.organizationNameLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text(s.ownerContactLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = logoUrl,
                    onValueChange = { logoUrl = it },
                    label = { Text("Logo URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text("Phone") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = contactEmail,
                        onValueChange = { contactEmail = it },
                        label = { Text("Email") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = websiteUrl,
                        onValueChange = { websiteUrl = it },
                        label = { Text(s.websiteLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = supportUrl,
                        onValueChange = { supportUrl = it },
                        label = { Text("Support URL") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = termsUrl,
                        onValueChange = { termsUrl = it },
                        label = { Text("Terms URL") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = privacyUrl,
                        onValueChange = { privacyUrl = it },
                        label = { Text("Privacy URL") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = reportHeader,
                    onValueChange = { reportHeader = it },
                    label = { Text("PDF Report Header") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reportFooter,
                    onValueChange = { reportFooter = it },
                    label = { Text("PDF Report Footer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSaveBrandingConfig(
                            brandingConfig.copy(
                                appDisplayName = appDisplayName.trim(),
                                brandName = brandName.trim(),
                                logoUrl = logoUrl.trim(),
                                ownerName = ownerName.trim(),
                                organizationName = organizationName.trim(),
                                address = address.trim(),
                                contactPhone = contactPhone.trim(),
                                contactEmail = contactEmail.trim(),
                                websiteUrl = websiteUrl.trim(),
                                supportUrl = supportUrl.trim(),
                                termsUrl = termsUrl.trim(),
                                privacyUrl = privacyUrl.trim(),
                                reportHeader = reportHeader.trim(),
                                reportFooter = reportFooter.trim()
                            )
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("admin_save_branding_btn")
                ) {
                    Text(s.saveBtn)
                }
            }
        }

        // 2. Feature Flags, Payments & Version Update Policy
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.featureFlagsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                FlagSwitchRow("Wallet Enabled", walletEnabled) { walletEnabled = it }
                FlagSwitchRow("Manual Payments (bKash/Nagad/Rocket/Upay)", manualPaymentEnabled) { manualPaymentEnabled = it }
                FlagSwitchRow("Auto Payments Verification", autoPaymentEnabled) { autoPaymentEnabled = it }
                FlagSwitchRow("Gemini AI Features", aiEnabled) { aiEnabled = it }
                FlagSwitchRow(s.leaderboardEnabledLabel, leaderboardEnabled) { leaderboardEnabled = it }
                FlagSwitchRow("Rewards & Learning Points", rewardsEnabled) { rewardsEnabled = it }
                FlagSwitchRow(s.savedQuestionsTitle, savedQuestionsEnabled) { savedQuestionsEnabled = it }
                FlagSwitchRow(s.achievementsTitle, achievementsEnabled) { achievementsEnabled = it }
                FlagSwitchRow(s.sliderEnabledLabel, slidersEnabled) { slidersEnabled = it }
                FlagSwitchRow(s.maintenanceModeLabel, maintenanceMode) { maintenanceMode = it }
                FlagSwitchRow(
                    label = "Require Phone on Registration",
                    checked = requirePhoneOnRegister,
                    testTag = "admin_flag_require_phone",
                    onCheckedChange = { requirePhoneOnRegister = it }
                )
                FlagSwitchRow(s.screenProtectionActiveNote, screenProtectionDefault) { screenProtectionDefault = it }
                FlagSwitchRow(s.dynamicWatermarkLabel, watermarkDefault) { watermarkDefault = it }
                FlagSwitchRow("Default Report Download Enabled", reportDownloadDefault) { reportDownloadDefault = it }

                HorizontalDivider()
                Text("Version Update Gate", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minVersionCode,
                        onValueChange = { minVersionCode = it },
                        label = { Text("Min Version Code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = latestVersionCode,
                        onValueChange = { latestVersionCode = it },
                        label = { Text("Latest Version Code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlagSwitchRow("Force Update When Below Min Version", forceUpdate) { forceUpdate = it }
                OutlinedTextField(
                    value = updateMessageEn,
                    onValueChange = { updateMessageEn = it },
                    label = { Text("Update Message") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = updateUrl,
                    onValueChange = { updateUrl = it },
                    label = { Text("Update Store / APK URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSaveFeatureFlags(
                            featureFlagsConfig.copy(
                                walletEnabled = walletEnabled,
                                manualPaymentEnabled = manualPaymentEnabled,
                                autoPaymentEnabled = autoPaymentEnabled,
                                aiEnabled = aiEnabled,
                                leaderboardEnabled = leaderboardEnabled,
                                rewardsEnabled = rewardsEnabled,
                                savedQuestionsEnabled = savedQuestionsEnabled,
                                achievementsEnabled = achievementsEnabled,
                                slidersEnabled = slidersEnabled,
                                maintenanceMode = maintenanceMode,
                                requirePhoneOnRegister = requirePhoneOnRegister,
                                screenProtectionDefault = screenProtectionDefault,
                                watermarkDefault = watermarkDefault,
                                reportDownloadDefault = reportDownloadDefault,
                                forceUpdate = forceUpdate,
                                minVersionCode = minVersionCode.toLongOrNull() ?: 1L,
                                latestVersionCode = latestVersionCode.toLongOrNull() ?: 1L,
                                updateMessageEn = updateMessageEn.trim(),
                                updateUrl = updateUrl.trim()
                            )
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("admin_save_flags_btn")
                ) {
                    Text(s.saveBtn)
                }
            }
        }
    }
}

@Composable
internal fun AdminReportsAndDiagnosticsSection(
    allResults: List<QuizResult>,
    brandingConfig: BrandingConfig,
    diagnosticsChecks: List<DiagnosticCheckItem>,
    isBusy: Boolean,
    onRunDiagnostics: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    val passedCount = remember(allResults) { allResults.count { it.passed } }
    val suspendedCount = remember(allResults) { allResults.count { it.leaderboardSuspended } }
    val avgPercentage = remember(allResults) {
        if (allResults.isEmpty()) 0.0 else allResults.sumOf { it.percentage } / allResults.size
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Results CSV & Print Export
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.adminReportsDiagnosticsTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Text(
                    "Results: ${allResults.size} • Passed: $passedCount • Avg: ${"%.1f".format(avgPercentage)}% • Suspended: $suspendedCount",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val csv = AppViewModel.buildResultsCsvReport(allResults)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, "${brandingConfig.brandName} Results Report")
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, s.exportCsvReportBtn))
                            }
                        },
                        enabled = allResults.isNotEmpty(),
                        modifier = Modifier.weight(1f).testTag("admin_export_csv_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.exportCsvReportBtn)
                    }

                    OutlinedButton(
                        onClick = { printAdminResultsSummary(context, brandingConfig, allResults) },
                        enabled = allResults.isNotEmpty(),
                        modifier = Modifier.weight(1f).testTag("admin_print_summary_btn")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.printCertificateBtn)
                    }
                }
            }
        }

        // 2. Data Health & Diagnostics
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.diagnosticsHealthTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onRunDiagnostics,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("admin_run_diagnostics_btn")
                ) {
                    Text(s.runDiagnosticsBtn)
                }

                if (diagnosticsChecks.isNotEmpty()) {
                    HorizontalDivider()
                    diagnosticsChecks.forEach { chk ->
                        val ok = chk.status.equals("ok", true) || chk.status.equals("healthy", true)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (lang.code == "bn") chk.titleBn.ifBlank { chk.titleEn } else chk.titleEn,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    chk.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                label = chk.status.uppercase(),
                                containerColor = if (ok) QuizSemanticColors.Correct.copy(alpha = 0.16f) else MaterialTheme.colorScheme.errorContainer,
                                contentColor = if (ok) QuizSemanticColors.Correct else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlagSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

private fun printAdminResultsSummary(
    context: Context,
    branding: BrandingConfig,
    results: List<QuizResult>
) {
    val rowsHtml = results.take(80).joinToString("") { r ->
        val safeTitle = r.titleEn.replace("<", "&lt;").replace(">", "&gt;")
        "<tr><td>$safeTitle</td><td>${r.sheetCode}</td><td>${r.score}/${r.totalMarks} (${"%.1f".format(r.percentage)}%)</td><td>${r.verificationCode}</td></tr>"
    }
    val html = """
        <html><body style="font-family:sans-serif;padding:24px;">
        <h2>${branding.reportHeader.ifBlank { branding.brandName }}</h2>
        <p>${branding.organizationName} • Total Results: ${results.size}</p>
        <table border="1" cellspacing="0" cellpadding="6" style="width:100%;border-collapse:collapse;">
        <tr><th>Quiz</th><th>Code</th><th>Score</th><th>Verify</th></tr>
        $rowsHtml
        </table>
        <p style="margin-top:20px;font-size:12px;color:#555;">${branding.reportFooter}</p>
        </body></html>
    """.trimIndent()
    runCatching {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                pm.print(
                    "${branding.brandName} Results Summary",
                    view.createPrintDocumentAdapter("admin_results_summary"),
                    PrintAttributes.Builder().build()
                )
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
