package com.example.feature.profile

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.core.common.StatusBadge
import com.example.core.common.UiState
import com.example.core.localization.AppLanguage
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.formatNumberForLanguage
import com.example.core.localization.strings
import com.example.core.notifications.OnlineQuizMessagingService
import com.example.core.theme.AccentPreset
import com.example.core.theme.AppThemeId
import com.example.core.theme.AppThemeMode
import com.example.data.local.LocalSettings
import com.example.data.model.AppPublicConfig
import com.example.data.model.QuizResult
import com.example.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    userProfileState: UiState<UserProfile?>,
    resultsState: UiState<List<QuizResult>>,
    publicConfig: AppPublicConfig?,
    isAdmin: Boolean = false,
    exportedDataSummary: String? = null,
    onDismissExportSummary: () -> Unit = {},
    onSendPasswordReset: (email: String) -> Unit = { email ->
        try {
            FirebaseAuth.getInstance().sendPasswordResetEmail(email)
        } catch (_: Exception) {
        }
    },
    onUpdateProfile: (name: String, phone: String?) -> Unit,
    onUploadAvatar: (Context, Uri) -> Unit = { _, _ -> },
    onOpenSettings: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenLeaderboard: () -> Unit = {},
    onOpenAdminPortal: () -> Unit = {},
    onExportData: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadAvatar(context, uri)
        }
    }
    val profile = (userProfileState as? UiState.Success)?.data
    val results = (resultsState as? UiState.Success)?.data.orEmpty()
    val certCount = results.count { it.certificateEnabled && it.passed }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPasswordResetSentDialog by remember { mutableStateOf(false) }

    val connectedProviders = remember(profile) {
        val fromAuth = try {
            FirebaseAuth.getInstance().currentUser?.providerData
                ?.mapNotNull { info ->
                    when (info.providerId) {
                        "google.com" -> "Google"
                        "facebook.com" -> "Facebook"
                        "github.com" -> "GitHub"
                        "password" -> "Email"
                        else -> null
                    }
                }
                ?.distinct()
                .orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        if (fromAuth.isNotEmpty()) fromAuth
        else listOf(profile?.authProvider?.replaceFirstChar { it.uppercase() } ?: "Email")
    }

    val memberSince = remember(profile?.createdAt) {
        profile?.createdAt?.toDate()?.let { date ->
            SimpleDateFormat("MMM yyyy", Locale.US).format(date)
        } ?: "—"
    }

    if (showEditDialog) {
        var nameInput by remember(profile) { mutableStateOf(profile?.effectiveName.orEmpty()) }
        var phoneInput by remember(profile) { mutableStateOf(profile?.effectivePhone.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(s.editProfile) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(s.displayNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_name_input")
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text(s.phoneLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditDialog = false
                        if (nameInput.isNotBlank()) {
                            onUpdateProfile(nameInput, phoneInput.takeIf { it.isNotBlank() })
                        }
                    },
                    modifier = Modifier.testTag("save_profile_button")
                ) { Text(s.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(s.cancel) }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(s.deleteAccountBtn) },
            text = { Text(s.deleteAccountConfirm) },
            confirmButton = {
                Button(
                    onClick = { showDeleteDialog = false; onRequestDeleteAccount() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(s.cancel) }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(s.aboutLicensesBtn) },
            text = { Text("${s.aboutLicensesBody}\n\nVersion ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})") },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text(s.confirm) }
            }
        )
    }

    if (showPasswordResetSentDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordResetSentDialog = false },
            title = { Text(s.changePasswordBtn) },
            text = { Text(s.changePasswordSentMsg) },
            confirmButton = {
                TextButton(onClick = { showPasswordResetSentDialog = false }) { Text(s.confirm) }
            }
        )
    }

    if (exportedDataSummary != null) {
        AlertDialog(
            onDismissRequest = onDismissExportSummary,
            title = { Text(s.exportDataBtn) },
            text = { Text(exportedDataSummary) },
            confirmButton = {
                Button(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, exportedDataSummary)
                    }
                    try {
                        context.startActivity(Intent.createChooser(shareIntent, s.exportDataBtn))
                    } catch (_: Exception) {
                    }
                }) { Text(s.shareExportBtn) }
            },
            dismissButton = {
                TextButton(onClick = onDismissExportSummary) { Text(s.confirm) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.profileTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                StatusBadge(
                    label = s.v2BadgeLabel,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("profile_avatar_picker")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                val photo = profile?.effectivePhoto
                                if (!photo.isNullOrBlank()) {
                                    AsyncImage(
                                        model = photo,
                                        contentDescription = profile.effectiveName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.PhotoCamera,
                                        contentDescription = s.changeAvatarBtn,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(profile?.effectiveName.orEmpty().ifBlank { "Student" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                if (profile?.emailVerified == true) {
                                    Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${s.completedExams}: ${formatNumberForLanguage(results.size, lang)} • ${s.certificatesEarnedLabel}: ${formatNumberForLanguage(certCount, lang)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                            Icon(Icons.Rounded.Edit, contentDescription = s.editProfile)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${s.memberSinceLabel}: $memberSince", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            connectedProviders.forEach { provider ->
                                StatusBadge(
                                    label = provider,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(8.dp)) {
                    ProfileMenuRow(Icons.Rounded.Settings, s.settingsTitle, onClick = onOpenSettings, testTag = "profile_settings_row")
                    if (publicConfig?.leaderboardEnabled != false) {
                        ProfileMenuRow(Icons.Rounded.EmojiEvents, s.leaderboardTitle, onClick = onOpenLeaderboard, testTag = "profile_leaderboard_row")
                    }
                    ProfileMenuRow(Icons.Rounded.History, s.activityTitle, onClick = onOpenActivity, testTag = "profile_activity_row")
                    ProfileMenuRow(Icons.Rounded.SupportAgent, s.supportTitle, onClick = onOpenSupport, testTag = "profile_support_row")
                    if (publicConfig?.rewardsEnabled == true || publicConfig?.learningPointsEnabled == true || publicConfig?.showWalletShortcut == true) {
                        ProfileMenuRow(
                            Icons.Rounded.AccountBalanceWallet,
                            if (publicConfig.learningPointsEnabled) s.learningPointsTitle else s.walletTitle,
                            onClick = onOpenWallet,
                            testTag = "profile_wallet_row"
                        )
                    }
                    val resetEmail = profile?.email?.takeIf { it.isNotBlank() }
                    if (resetEmail != null) {
                        ProfileMenuRow(
                            Icons.Rounded.LockReset,
                            s.changePasswordBtn,
                            onClick = {
                                onSendPasswordReset(resetEmail)
                                showPasswordResetSentDialog = true
                            },
                            testTag = "profile_password_reset_row"
                        )
                    }
                    ProfileMenuRow(Icons.Rounded.Download, s.exportDataBtn, onClick = onExportData, testTag = "profile_export_row")
                    ProfileMenuRow(Icons.Rounded.Info, s.aboutLicensesBtn, onClick = { showAboutDialog = true }, testTag = "profile_about_row")
                    ProfileMenuRow(Icons.Rounded.DeleteForever, s.deleteAccountBtn, onClick = { showDeleteDialog = true }, testTag = "profile_delete_row")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.signOutBtn)
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${s.appName} ${s.v2BadgeLabel} (${BuildConfig.VERSION_NAME})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: LocalSettings,
    publicConfig: AppPublicConfig?,
    onBack: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeId: (AppThemeId) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit = {},
    onSetReduceMotion: (Boolean) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetTextScale: (Float) -> Unit,
    onSetNotifyExams: (Boolean) -> Unit = {},
    onSetNotifyResults: (Boolean) -> Unit = {},
    onSetNotifyAnnouncements: (Boolean) -> Unit = {},
    onSetNotifySupport: (Boolean) -> Unit = {},
    onSetQuietHours: (Boolean) -> Unit = {},
    onPushPermissionGranted: () -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var infoTitle by remember { mutableStateOf<String?>(null) }
    var infoBody by remember { mutableStateOf<String?>(null) }
    var pushGranted by remember { mutableStateOf(OnlineQuizMessagingService.isPushPermissionGranted(context)) }
    val fcmToken by OnlineQuizMessagingService.fcmTokenFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        OnlineQuizMessagingService.refreshCachedTokenState(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val nowGranted = OnlineQuizMessagingService.isPushPermissionGranted(context)
        if (!pushGranted && nowGranted) {
            onPushPermissionGranted()
        }
        pushGranted = nowGranted
        OnlineQuizMessagingService.refreshCachedTokenState(context)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pushGranted = granted || OnlineQuizMessagingService.isPushPermissionGranted(context)
        if (pushGranted) onPushPermissionGranted()
    }

    val enabledThemes = remember(publicConfig?.enabledThemes) {
        val list = publicConfig?.enabledThemes.orEmpty()
        if (list.isEmpty()) AppThemeId.entries
        else AppThemeId.entries.filter { it.id in list }.ifEmpty { AppThemeId.entries }
    }

    if (infoTitle != null) {
        AlertDialog(
            onDismissRequest = { infoTitle = null },
            title = { Text(infoTitle!!) },
            text = { Text(infoBody.orEmpty()) },
            confirmButton = { TextButton(onClick = { infoTitle = null }) { Text(s.confirm) } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.settingsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.cancel)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Language
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.languageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { option ->
                            FilterChip(
                                selected = lang == option,
                                onClick = { onSetLanguage(option) },
                                label = { Text(option.nativeLabel) },
                                modifier = Modifier.testTag("settings_lang_${option.code}")
                            )
                        }
                    }
                }
            }

            // 5 Selectable Themes + Accent Presets + Mode
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.themeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    val labels = mapOf(
                        AppThemeId.MIDNIGHT_NAVY to "Midnight Navy",
                        AppThemeId.ROYAL_INDIGO to "Royal Indigo",
                        AppThemeId.EMERALD_FOCUS to "Emerald Focus",
                        AppThemeId.LIGHT_ACADEMIC to "Light Academic",
                        AppThemeId.SUNSET_CORAL to s.sunsetCoralTheme,
                        AppThemeId.ORANGE_PINK to s.orangePinkTheme
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        enabledThemes.forEach { themeId ->
                            FilterChip(
                                selected = settings.themeId == themeId,
                                onClick = { onSetThemeId(themeId) },
                                label = { Text(labels[themeId] ?: themeId.id) },
                                modifier = Modifier.testTag("theme_chip_${themeId.id}")
                            )
                        }
                    }

                    Text(s.accentColorTitle, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val accentLabels = mapOf(
                            AccentPreset.DEFAULT to "Default",
                            AccentPreset.AMBER_GOLD to "Amber",
                            AccentPreset.SKY_CYAN to "Sky Cyan",
                            AccentPreset.CORAL_ROSE to "Rose",
                            AccentPreset.EMERALD_MINT to "Emerald"
                        )
                        AccentPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = settings.accentPreset == preset,
                                onClick = { onSetAccentPreset(preset) },
                                label = { Text(accentLabels[preset] ?: preset.id) },
                                modifier = Modifier.testTag("accent_chip_${preset.id}")
                            )
                        }
                    }

                    Text(s.themeModeLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.id.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            }

            // Notification Preferences
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.notifPrefsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    SwitchSettingRow(s.notifExamsLabel, settings.notifyExams, onSetNotifyExams)
                    SwitchSettingRow(s.notifResultsLabel, settings.notifyResults, onSetNotifyResults)
                    SwitchSettingRow(s.notifAnnouncementsLabel, settings.notifyAnnouncements, onSetNotifyAnnouncements)
                    SwitchSettingRow(s.notifSupportLabel, settings.notifySupport, onSetNotifySupport)
                    SwitchSettingRow(s.quietHoursLabel, settings.quietHoursEnabled, onSetQuietHours)
                    Text(
                        "${s.fcmTokenLabel}: ${fcmToken?.take(24)?.plus("…") ?: "Pending"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!pushGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text(s.enablePushBtn)
                            }
                        }
                        if (!fcmToken.isNullOrBlank()) {
                            OutlinedButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("fcm_token", fcmToken))
                                Toast.makeText(context, s.copiedToClipboardMsg, Toast.LENGTH_SHORT).show()
                            }) { Text(s.copyTokenBtn) }
                        }
                        OutlinedButton(onClick = {
                            val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }.getOrDefault("")
                            scope.launch {
                                OnlineQuizMessagingService.getOrFetchFcmToken(context, uid, lang.code, forceRefresh = true)
                            }
                        }) { Text(s.refreshTokenBtn) }
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            } else {
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.openOsNotifSettings)
                    }
                }
            }

            // Accessibility & Feedback
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SwitchSettingRow(s.reduceMotionLabel, settings.reduceMotion, onSetReduceMotion)
                    SwitchSettingRow(s.soundLabel, settings.soundEnabled, onSetSound)
                    SwitchSettingRow(s.hapticsLabel, settings.hapticsEnabled, onSetHaptics)

                    Text("${s.textSizeLabel}: ${(settings.textScale * 100).roundToInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = settings.textScale,
                        onValueChange = onSetTextScale,
                        valueRange = 0.85f..1.35f
                    )
                }
            }

            // Password Reset, Legal & Diagnostics
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val userEmail = remember {
                        try {
                            FirebaseAuth.getInstance().currentUser?.email
                        } catch (_: Exception) {
                            null
                        }
                    }
                    if (!userEmail.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                try {
                                    FirebaseAuth.getInstance().sendPasswordResetEmail(userEmail)
                                    infoTitle = s.changePasswordBtn
                                    infoBody = s.changePasswordSentMsg
                                } catch (e: Exception) {
                                    infoTitle = s.changePasswordBtn
                                    infoBody = e.localizedMessage ?: s.errNetwork
                                }
                            },
                            modifier = Modifier.testTag("settings_change_password_btn")
                        ) {
                            Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.changePasswordBtn)
                        }
                    }
                    TextButton(onClick = {
                        infoTitle = s.faqTitle
                        infoBody = (if (lang == AppLanguage.BANGLA) publicConfig?.faqBn else publicConfig?.faqEn)
                            ?.takeIf { it.isNotBlank() }
                            ?: s.educationalComplianceNote
                    }) { Text(s.faqTitle) }
                    TextButton(onClick = {
                        infoTitle = s.termsTitle
                        infoBody = (if (lang == AppLanguage.BANGLA) publicConfig?.termsBn else publicConfig?.termsEn)
                            ?.takeIf { it.isNotBlank() }
                            ?: s.educationalComplianceNote
                    }) { Text(s.termsTitle) }
                    TextButton(onClick = {
                        infoTitle = s.privacyTitle
                        infoBody = (if (lang == AppLanguage.BANGLA) publicConfig?.privacyBn else publicConfig?.privacyEn)
                            ?.takeIf { it.isNotBlank() }
                            ?: s.educationalComplianceNote
                    }) { Text(s.privacyTitle) }
                    TextButton(onClick = {
                        infoTitle = s.aboutLicensesBtn
                        infoBody = s.aboutLicensesBody
                    }) { Text(s.aboutLicensesBtn) }
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${BuildConfig.APPLICATION_ID}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchSettingRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
