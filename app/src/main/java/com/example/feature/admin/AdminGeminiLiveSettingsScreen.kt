package com.example.feature.admin

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.common.StatusBadge
import com.example.core.common.dismissFocusAndTextToolbar
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.remote.GeminiDiagnosticsSnapshot
import com.example.data.remote.GeminiLiveConnectionState
import com.example.data.remote.GeminiLiveErrorCategory
import com.example.data.remote.GeminiModelCatalog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminGeminiLiveSettingsScreen(
    diagnostics: GeminiDiagnosticsSnapshot,
    isBusy: Boolean = false,
    onSaveAndValidateKey: (apiKey: String?, restModel: String, liveModel: String, onSuccessClear: () -> Unit) -> Unit,
    onClearKey: () -> Unit,
    onSaveModels: (restModel: String, liveModel: String) -> Unit,
    onConnectLiveWs: () -> Unit,
    onDisconnectLiveWs: () -> Unit,
    onRunWsPingCheck: () -> Unit,
    onRunTextTest: () -> Unit,
    onReconnectLiveWs: () -> Unit,
    onDiagnosticsCopied: () -> Unit = {},
    onBack: () -> Unit
) {
    val s = strings()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current

    BackHandler(onBack = onBack)

    var apiKeyInput by remember { mutableStateOf("") }
    var restModelInput by remember { mutableStateOf(diagnostics.restModel) }
    var liveModelInput by remember { mutableStateOf(diagnostics.liveModel) }
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(diagnostics.restModel, diagnostics.liveModel) {
        if (restModelInput.isBlank()) restModelInput = diagnostics.restModel
        if (liveModelInput.isBlank()) liveModelInput = diagnostics.liveModel
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(s.confirmClearKeyTitle) },
            text = { Text(s.confirmClearKeyBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        apiKeyInput = ""
                        onClearKey()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("gemini_live_confirm_clear_btn")
                ) {
                    Text(s.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(s.cancel) }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.geminiLiveSettingsTitle, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("gemini_live_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = s.geminiLiveSettingsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // 1. Integration Overview Card (REST API vs Live WebSocket states cleanly separated)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth().testTag("gemini_live_overview_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.liveWsStatusLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            val (wsBg, wsFg) = when (diagnostics.liveState) {
                                GeminiLiveConnectionState.CONNECTED -> QuizSemanticColors.Correct.copy(alpha = 0.16f) to QuizSemanticColors.Correct
                                GeminiLiveConnectionState.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                                GeminiLiveConnectionState.CONNECTING,
                                GeminiLiveConnectionState.WAITING_SETUP,
                                GeminiLiveConnectionState.TESTING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            StatusBadge(label = diagnostics.liveState.name, containerColor = wsBg, contentColor = wsFg)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.restApiStatusLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            val restLower = diagnostics.restStatus.lowercase()
                            val (rBg, rFg) = when (restLower) {
                                "connected" -> QuizSemanticColors.Correct.copy(alpha = 0.16f) to QuizSemanticColors.Correct
                                "error" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                                "testing" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            StatusBadge(label = diagnostics.restStatus.uppercase(), containerColor = rBg, contentColor = rFg)
                        }

                        HorizontalDivider()

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricPill(
                                label = "Key",
                                value = if (diagnostics.hasKeyConfigured) diagnostics.maskedKeyHint.ifBlank { "Configured" } else "Not Configured"
                            )
                            MetricPill(
                                label = s.handshakeRttLabel,
                                value = if (diagnostics.wsHandshakeRttMs > 0L) "${diagnostics.wsHandshakeRttMs} ms" else "—"
                            )
                            MetricPill(
                                label = s.geminiTextRttLabel,
                                value = if (diagnostics.geminiTextRttMs > 0L) "${diagnostics.geminiTextRttMs} ms" else "—"
                            )
                            MetricPill(
                                label = "REST ${s.latencyLabel}",
                                value = if (diagnostics.restLatencyMs > 0L) "${diagnostics.restLatencyMs} ms" else "—"
                            )
                        }

                        if (diagnostics.errorCategory != GeminiLiveErrorCategory.NONE || diagnostics.safeErrorMessage.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = diagnostics.errorCategory.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    if (diagnostics.safeErrorMessage.isNotBlank()) {
                                        Text(
                                            text = diagnostics.safeErrorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (diagnostics.lastTextTestPreview.isNotBlank()) {
                            Text(
                                text = "Text Test Output: ${diagnostics.lastTextTestPreview}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 2. API Key Management Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Gemini API Key (Android Keystore)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text("Enter Gemini API Key (never stored in Firestore)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("gemini_live_api_key_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    dismissFocusAndTextToolbar(focusManager, textToolbar)
                                    onSaveAndValidateKey(
                                        apiKeyInput.trim().takeIf { it.isNotBlank() },
                                        restModelInput.trim(),
                                        liveModelInput.trim()
                                    ) { apiKeyInput = "" }
                                },
                                enabled = !isBusy && (apiKeyInput.isNotBlank() || diagnostics.hasKeyConfigured),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gemini_live_save_validate_btn")
                            ) {
                                Text(s.saveAndValidateKeyBtn, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { showClearDialog = true },
                                enabled = !isBusy && diagnostics.hasKeyConfigured,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gemini_live_clear_key_btn")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.clearKeyBtn)
                            }

                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                                        )
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gemini_live_get_key_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.getGeminiKeyBtn)
                            }
                        }
                    }
                }

                // 3. Model Selection Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(s.liveModelLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GeminiModelCatalog.LIVE_WEBSOCKET_MODELS.forEach { m ->
                                FilterChip(
                                    selected = liveModelInput == m,
                                    onClick = { liveModelInput = m },
                                    label = { Text(m) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = liveModelInput,
                            onValueChange = { liveModelInput = it },
                            label = { Text(s.liveModelLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("gemini_live_model_input")
                        )

                        Text(s.restModelLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GeminiModelCatalog.REST_MODELS.forEach { m ->
                                FilterChip(
                                    selected = restModelInput == m,
                                    onClick = { restModelInput = m },
                                    label = { Text(m) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = restModelInput,
                            onValueChange = { restModelInput = it },
                            label = { Text(s.restModelLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("gemini_rest_model_input")
                        )

                        Button(
                            onClick = { onSaveModels(restModelInput.trim(), liveModelInput.trim()) },
                            enabled = !isBusy && restModelInput.isNotBlank() && liveModelInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gemini_live_save_models_btn")
                        ) {
                            Text(s.saveBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 4. Live WebSocket Controls Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Cable, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("WebSocket & Diagnostics Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onConnectLiveWs,
                                enabled = !isBusy && diagnostics.hasKeyConfigured,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gemini_live_connect_btn")
                            ) {
                                Icon(Icons.Rounded.Cable, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.wsConnectBtn)
                            }
                            OutlinedButton(
                                onClick = onDisconnectLiveWs,
                                enabled = !isBusy && diagnostics.liveState == GeminiLiveConnectionState.CONNECTED,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gemini_live_disconnect_btn")
                            ) {
                                Icon(Icons.Rounded.PowerOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.wsDisconnectBtn)
                            }
                            OutlinedButton(
                                onClick = onRunWsPingCheck,
                                enabled = !isBusy && diagnostics.hasKeyConfigured,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gemini_live_ping_btn")
                            ) {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.wsPingCheckBtn)
                            }
                            Button(
                                onClick = onRunTextTest,
                                enabled = !isBusy && diagnostics.hasKeyConfigured,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gemini_live_text_test_btn")
                            ) {
                                Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.wsTextTestBtn)
                            }
                            OutlinedButton(
                                onClick = onReconnectLiveWs,
                                enabled = !isBusy && diagnostics.hasKeyConfigured,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gemini_live_reconnect_btn")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.wsReconnectBtn)
                            }
                        }
                    }
                }

                // 5. Sanitized Diagnostics Panel
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier.fillMaxWidth().testTag("gemini_live_diagnostics_panel")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.diagnosticsPanelTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(diagnostics.toSanitizedReport()))
                                    onDiagnosticsCopied()
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gemini_live_copy_diagnostics_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.copyDiagnosticsBtn)
                            }
                        }
                        Text(
                            text = diagnostics.toSanitizedReport(),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
    }
}
