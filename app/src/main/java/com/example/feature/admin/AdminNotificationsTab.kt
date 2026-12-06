package com.example.feature.admin

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.EmptyStateView
import com.example.core.common.StatusBadge
import com.example.core.common.dismissFocusAndTextToolbar
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.strings
import com.example.core.notifications.OnlineQuizMessagingService
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.FcmInstallationItem
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.PushNotificationConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminNotificationsCenterSection(
    notifications: List<GlobalAnnouncement>,
    installations: List<FcmInstallationItem>,
    pushConfig: PushNotificationConfig,
    isBusy: Boolean,
    onPublishOrSchedule: (
        titleEn: String,
        bodyEn: String,
        category: String,
        deepLink: String,
        scheduledAtMs: Long,
        targetAudience: String,
        targetUserId: String
    ) -> Unit,
    onEditNotification: (
        notificationId: String,
        titleEn: String,
        bodyEn: String,
        category: String,
        deepLink: String,
        scheduledAtMs: Long,
        forceSendNow: Boolean,
        targetAudience: String,
        targetUserId: String
    ) -> Unit,
    onPushScheduledNow: (GlobalAnnouncement) -> Unit,
    onResendNotice: (GlobalAnnouncement) -> Unit = {},
    onDeleteNotification: (String) -> Unit,
    onDispatchDueNow: () -> Unit,
    onSavePushConfig: (webPushVapidKey: String, pushEnabled: Boolean, autoDispatchScheduled: Boolean) -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current

    var pushPermGranted by remember {
        mutableStateOf(OnlineQuizMessagingService.isPushPermissionGranted(context))
    }
    val fcmToken by OnlineQuizMessagingService.fcmTokenFlow.collectAsStateWithLifecycle()
    val pushStatusMsg by OnlineQuizMessagingService.lastPushStatusFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        OnlineQuizMessagingService.refreshCachedTokenState(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val nowGranted = OnlineQuizMessagingService.isPushPermissionGranted(context)
        if (!pushPermGranted && nowGranted) {
            val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }.getOrDefault("")
            scope.launch {
                OnlineQuizMessagingService.syncFcmTokenIfEligible(context, uid, lang.code, forceRetry = true)
            }
        }
        pushPermGranted = nowGranted
        OnlineQuizMessagingService.refreshCachedTokenState(context)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pushPermGranted = granted || OnlineQuizMessagingService.isPushPermissionGranted(context)
        if (pushPermGranted) {
            val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }.getOrDefault("")
            scope.launch {
                OnlineQuizMessagingService.syncFcmTokenIfEligible(context, uid, lang.code, forceRetry = true)
            }
        }
    }

    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("announcements") }
    var deepLinkInput by remember { mutableStateOf("") }
    var targetAudience by remember { mutableStateOf("all") }
    var targetUserInput by remember { mutableStateOf("") }
    var isScheduledMode by remember { mutableStateOf(false) }
    var scheduleMinutesOffset by remember { mutableStateOf("5") }
    var filterStatus by remember { mutableStateOf("all") }

    var vapidInput by remember(pushConfig.webPushVapidKey) {
        mutableStateOf(
            pushConfig.webPushVapidKey.ifBlank {
                OnlineQuizMessagingService.getWebPushVapidKey(context)
            }
        )
    }
    var pushEnabledSwitch by remember(pushConfig.pushEnabled) { mutableStateOf(pushConfig.pushEnabled) }
    var autoDispatchSwitch by remember(pushConfig.autoDispatchScheduled) {
        mutableStateOf(pushConfig.autoDispatchScheduled)
    }

    var editingNotice by remember { mutableStateOf<GlobalAnnouncement?>(null) }
    var pendingDeleteNotice by remember { mutableStateOf<GlobalAnnouncement?>(null) }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }
    val categories = listOf("announcements", "exams", "results", "learning_benefits", "account", "support")

    if (editingNotice != null) {
        val target = editingNotice!!
        var editTitle by remember(target.id) { mutableStateOf(target.titleEn) }
        var editBody by remember(target.id) { mutableStateOf(target.bodyEn) }
        var editCategory by remember(target.id) { mutableStateOf(target.category.ifBlank { "announcements" }) }
        var editDeepLink by remember(target.id) { mutableStateOf(target.deepLink.orEmpty()) }
        var editAudience by remember(target.id) { mutableStateOf(target.targetAudience.ifBlank { "all" }) }
        var editTargetUser by remember(target.id) { mutableStateOf(target.targetUserId.orEmpty()) }
        var editDelayMins by remember(target.id) {
            val remainingMin = if (target.scheduledAtMs > System.currentTimeMillis()) {
                ((target.scheduledAtMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
            } else 0L
            mutableStateOf(if (remainingMin > 0L) remainingMin.toString() else "")
        }

        AlertDialog(
            onDismissRequest = { editingNotice = null },
            title = { Text(s.editNoticeTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_notice_title_input")
                    )
                    OutlinedTextField(
                        value = editBody,
                        onValueChange = { editBody = it },
                        label = { Text("Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("edit_notice_body_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = editAudience == "all",
                            onClick = { editAudience = "all" },
                            label = { Text(s.targetAllUsersLabel) }
                        )
                        FilterChip(
                            selected = editAudience == "user",
                            onClick = { editAudience = "user" },
                            label = { Text(s.targetSpecificUserLabel) }
                        )
                    }
                    if (editAudience == "user") {
                        OutlinedTextField(
                            value = editTargetUser,
                            onValueChange = { editTargetUser = it },
                            label = { Text(s.targetUidOrEmailHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = editCategory == cat,
                                onClick = { editCategory = cat },
                                label = { Text(cat.replace('_', ' ')) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = editDeepLink,
                        onValueChange = { editDeepLink = it },
                        label = { Text("Deep Link / Sheet Code (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDelayMins,
                        onValueChange = { editDelayMins = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Reschedule in minutes (blank = keep/send now)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val mins = editDelayMins.toLongOrNull() ?: 0L
                        val schedMs = if (mins > 0L) {
                            System.currentTimeMillis() + mins * 60_000L
                        } else {
                            0L
                        }
                        val sendNow = target.status == "scheduled" && mins <= 0L
                        onEditNotification(
                            target.id,
                            editTitle,
                            editBody,
                            editCategory,
                            editDeepLink,
                            schedMs,
                            sendNow,
                            editAudience,
                            editTargetUser
                        )
                        editingNotice = null
                    },
                    enabled = editTitle.isNotBlank() && editBody.isNotBlank() &&
                        (editAudience != "user" || editTargetUser.isNotBlank()),
                    modifier = Modifier.testTag("save_edit_notice_btn")
                ) {
                    Text(s.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNotice = null }) { Text(s.cancel) }
            }
        )
    }

    if (pendingDeleteNotice != null) {
        val target = pendingDeleteNotice!!
        AlertDialog(
            onDismissRequest = { pendingDeleteNotice = null },
            title = { Text(s.deleteNoticeBtn) },
            text = { Text("${target.titleEn}\n${target.bodyEn}") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNotification(target.id)
                        pendingDeleteNotice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_notice_btn")
                ) {
                    Text(s.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNotice = null }) { Text(s.cancel) }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Compose & Push / Schedule Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.pushScheduleTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Push Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_push_title_input")
                )
                OutlinedTextField(
                    value = bodyInput,
                    onValueChange = { bodyInput = it },
                    label = { Text("Push Notification Message") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("admin_push_body_input")
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.replace('_', ' ').replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                OutlinedTextField(
                    value = deepLinkInput,
                    onValueChange = { deepLinkInput = it },
                    label = { Text("Optional Deep Link / Sheet Code (e.g. onlinequiz://quiz/ABC)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(s.targetAudienceLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = targetAudience == "all",
                        onClick = { targetAudience = "all" },
                        label = { Text(s.targetAllUsersLabel) },
                        modifier = Modifier.testTag("target_all_chip")
                    )
                    FilterChip(
                        selected = targetAudience == "user",
                        onClick = { targetAudience = "user" },
                        label = { Text(s.targetSpecificUserLabel) },
                        modifier = Modifier.testTag("target_user_chip")
                    )
                }
                if (targetAudience == "user") {
                    OutlinedTextField(
                        value = targetUserInput,
                        onValueChange = { targetUserInput = it },
                        label = { Text(s.targetUidOrEmailHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("target_user_input")
                    )
                }

                HorizontalDivider()

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isScheduledMode,
                        onClick = { isScheduledMode = false },
                        label = { Text(s.sendNowLabel) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("mode_send_now_chip")
                    )
                    FilterChip(
                        selected = isScheduledMode,
                        onClick = { isScheduledMode = true },
                        label = { Text(s.scheduleForLaterLabel) },
                        leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("mode_schedule_chip")
                    )
                }

                if (isScheduledMode) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1" to "+1 min", "5" to "+5 min", "15" to "+15 min", "60" to "+1 hr").forEach { (mins, label) ->
                            FilterChip(
                                selected = scheduleMinutesOffset == mins,
                                onClick = { scheduleMinutesOffset = mins },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = scheduleMinutesOffset,
                        onValueChange = { scheduleMinutesOffset = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Deliver after (minutes from now)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("schedule_minutes_input")
                    )
                }

                Button(
                    onClick = {
                        dismissFocusAndTextToolbar(focusManager, textToolbar)
                        val delayMins = scheduleMinutesOffset.toLongOrNull() ?: 5L
                        val scheduledMs = if (isScheduledMode && delayMins > 0L) {
                            System.currentTimeMillis() + delayMins * 60_000L
                        } else {
                            0L
                        }
                        onPublishOrSchedule(
                            titleInput,
                            bodyInput,
                            category,
                            deepLinkInput,
                            scheduledMs,
                            targetAudience,
                            targetUserInput
                        )
                        titleInput = ""
                        bodyInput = ""
                        deepLinkInput = ""
                    },
                    enabled = !isBusy && titleInput.isNotBlank() && bodyInput.isNotBlank() &&
                        (targetAudience != "user" || targetUserInput.isNotBlank()),
                    modifier = Modifier.fillMaxWidth().testTag("admin_publish_notice_btn")
                ) {
                    Icon(
                        if (isScheduledMode) Icons.Rounded.Schedule else Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isScheduledMode) s.scheduleForLaterLabel else s.publishNoticeBtn)
                }
            }
        }

        // 2. Firebase FCM Token, Android Permission & Web Push VAPID Certificate Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.registeredDevicesLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    StatusBadge(
                        label = "${installations.size} FCM",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (pushPermGranted) s.pushPermissionGrantedLabel else s.pushPermissionDeniedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (pushPermGranted) QuizSemanticColors.Correct else MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    if (!pushPermGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.testTag("admin_request_push_perm_btn")
                        ) { Text(s.enablePushBtn) }
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(OnlineQuizMessagingService.buildNotificationSettingsIntent(context))
                            }
                        },
                        modifier = Modifier.testTag("admin_open_os_notif_settings_btn")
                    ) { Text(s.openNotificationSettingsBtn) }
                }

                val currentTokenText = fcmToken ?: installations.firstOrNull()?.token.orEmpty()
                Text(
                    "${s.fcmTokenLabel}: ${if (currentTokenText.isNotBlank()) currentTokenText.take(28) + "…" else "Fetching / Tap Refresh"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!pushStatusMsg.isNullOrBlank()) {
                    Text(pushStatusMsg!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (currentTokenText.isNotBlank()) {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("fcm_token", currentTokenText))
                                Toast.makeText(context, s.copiedToClipboardMsg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = currentTokenText.isNotBlank(),
                        modifier = Modifier.testTag("admin_copy_fcm_btn")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.copyTokenBtn)
                    }
                    OutlinedButton(
                        onClick = {
                            val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }.getOrDefault("")
                            scope.launch {
                                OnlineQuizMessagingService.getOrFetchFcmToken(context, uid, "en", forceRefresh = true)
                            }
                        },
                        modifier = Modifier.testTag("admin_refresh_fcm_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.refreshTokenBtn)
                    }
                }

                HorizontalDivider()

                OutlinedTextField(
                    value = vapidInput,
                    onValueChange = { vapidInput = it.trim() },
                    label = { Text(s.webPushVapidLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_vapid_input")
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.enablePushBtn, modifier = Modifier.weight(1f))
                    Switch(checked = pushEnabledSwitch, onCheckedChange = { pushEnabledSwitch = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.pushAutoDispatchLabel, modifier = Modifier.weight(1f))
                    Switch(checked = autoDispatchSwitch, onCheckedChange = { autoDispatchSwitch = it })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSavePushConfig(vapidInput, pushEnabledSwitch, autoDispatchSwitch) },
                        enabled = !isBusy && vapidInput.length >= 20,
                        modifier = Modifier.weight(1f).testTag("admin_save_push_cfg_btn")
                    ) {
                        Text(s.saveBtn)
                    }
                    OutlinedButton(
                        onClick = onDispatchDueNow,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).testTag("admin_dispatch_due_btn")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.pushNowBtn)
                    }
                }

                if (installations.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        "${s.registeredDevicesLabel} (${installations.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    installations.take(6).forEach { inst ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${inst.platform.uppercase()} • ${inst.userId.take(10)}… • ${inst.token.take(14)}…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = inst.language.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 3. Sent & Scheduled Notifications Management List
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all" to s.filterAll, "scheduled" to s.pushScheduledBadge, "sent" to s.pushSentBadge).forEach { (key, label) ->
                FilterChip(
                    selected = filterStatus == key,
                    onClick = { filterStatus = key },
                    label = { Text(label) }
                )
            }
        }

        val displayed = remember(notifications, filterStatus) {
            when (filterStatus) {
                "scheduled" -> notifications.filter { it.status == "scheduled" }
                "sent" -> notifications.filter { it.status == "sent" }
                else -> notifications
            }
        }

        if (displayed.isEmpty()) {
            EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle)
        } else {
            displayed.forEach { notice ->
                val isScheduled = notice.status == "scheduled"
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.testTag("admin_notice_card_${notice.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(notice.titleEn.ifBlank { notice.titleBn }, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusBadge(
                                label = if (isScheduled) s.pushScheduledBadge else s.pushSentBadge,
                                containerColor = if (isScheduled) MaterialTheme.colorScheme.tertiaryContainer else QuizSemanticColors.Correct.copy(alpha = 0.16f),
                                contentColor = if (isScheduled) MaterialTheme.colorScheme.onTertiaryContainer else QuizSemanticColors.Correct
                            )
                        }
                        Text(notice.bodyEn.ifBlank { notice.bodyBn }, style = MaterialTheme.typography.bodySmall)
                        val meta = buildString {
                            append(notice.category.uppercase())
                            val safeTargetUid = notice.targetUserId.orEmpty()
                            if (notice.targetAudience == "user" && safeTargetUid.isNotBlank()) {
                                append(" • User ${safeTargetUid.take(8)}")
                            } else {
                                append(" • All")
                            }
                            if (isScheduled && notice.scheduledAtMs > 0L) {
                                append(" • Scheduled: ${dateFormatter.format(Date(notice.scheduledAtMs))}")
                            } else if (notice.deliveredCount > 0) {
                                append(" • Delivered: ${notice.deliveredCount}")
                            }
                        }
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isScheduled) {
                                Button(
                                    onClick = { onPushScheduledNow(notice) },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("push_now_${notice.id}")
                                ) {
                                    Text(s.pushNowBtn)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onResendNotice(notice) },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("resend_push_${notice.id}")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.resendPushBtn)
                                }
                            }
                            OutlinedButton(
                                onClick = { editingNotice = notice },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("edit_notice_${notice.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.editNoticeTitle.substringBefore(" "))
                            }
                            IconButton(
                                onClick = { pendingDeleteNotice = notice },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("delete_notice_${notice.id}")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = s.deleteNoticeBtn, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
