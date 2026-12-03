package com.example.feature.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.core.common.EmptyStateView
import com.example.core.common.ErrorStateCard
import com.example.core.common.SkeletonCard
import com.example.core.common.StatusBadge
import com.example.core.common.UiState
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.bilingualText
import com.example.core.localization.strings
import com.example.core.theme.QuizSemanticColors
import com.example.data.model.ActivityItem
import com.example.data.model.NotificationItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    activityState: UiState<List<ActivityItem>>,
    onBack: () -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("all") }
    val types = listOf("all", "quiz_started", "quiz_submitted", "coupon", "points")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.activityTitle) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(s.searchQuizzesHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(types) { t ->
                        FilterChip(
                            selected = typeFilter == t,
                            onClick = { typeFilter = t },
                            label = { Text(t.replace('_', ' ').replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }

            when (activityState) {
                is UiState.Loading -> item { SkeletonCard(heightDp = 96) }
                is UiState.Error -> item { ErrorStateCard(activityState.message, onRetry = onBack) }
                is UiState.Success -> {
                    val items = activityState.data.filter { item ->
                        val matchesQuery = query.isBlank() ||
                            item.titleEn.contains(query, ignoreCase = true) ||
                            item.titleBn.contains(query, ignoreCase = true)
                        val matchesType = typeFilter == "all" || item.type == typeFilter
                        matchesQuery && matchesType
                    }
                    if (items.isEmpty()) {
                        item { EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle) }
                    } else {
                        items(items, key = { it.id }) { item ->
                            val (title, _) = bilingualText(item.titleEn, item.titleBn, lang)
                            val (sub, _) = bilingualText(item.subtitleEn, item.subtitleBn, lang)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        if (sub.isNotBlank()) {
                                            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    StatusBadge(
                                        label = item.type.replace('_', ' ').uppercase(),
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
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
fun NotificationsScreen(
    notificationsState: UiState<List<NotificationItem>>,
    onBack: (() -> Unit)? = null,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    onArchiveNotification: (String) -> Unit = {},
    onPushPermissionGranted: () -> Unit = {}
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf("all") }

    val osEnabled = remember(context) {
        try {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        } catch (_: Exception) {
            true
        }
    }

    var pushGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pushGranted = granted
        if (granted) {
            onPushPermissionGranted()
        }
    }

    fun openOsNotificationSettings() {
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
    }

    val categories = listOf("all", "exams", "results", "announcements", "learning_benefits", "account", "support")
    val list = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadIds = list.filter { !it.read }.map { it.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backButtonDesc)
                        }
                    }
                    Text(s.notificationsTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    StatusBadge(
                        label = if (pushGranted && osEnabled) "ON" else "OFF",
                        containerColor = if (pushGranted && osEnabled) QuizSemanticColors.Correct.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (pushGranted && osEnabled) QuizSemanticColors.Correct
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (unreadIds.isNotEmpty()) {
                    TextButton(onClick = { onMarkAllRead(unreadIds) }, modifier = Modifier.testTag("mark_all_read_button")) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.markAllRead)
                    }
                }
            }
        }

        if (!pushGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(s.enablePushBanner, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text(s.enablePushBtn)
                            }
                            OutlinedButton(onClick = ::openOsNotificationSettings) {
                                Text(s.openOsNotifSettings)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedButton(
                    onClick = ::openOsNotificationSettings,
                    modifier = Modifier.testTag("open_os_notif_settings_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.openOsNotifSettings)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    val label = if (cat == "learning_benefits") s.learningBenefitsFilter
                    else cat.replaceFirstChar { it.uppercase() }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (notificationsState) {
            is UiState.Loading -> item { SkeletonCard(heightDp = 96) }
            is UiState.Error -> item { ErrorStateCard(notificationsState.message, onRetry = {}) }
            is UiState.Success -> {
                val filtered = list.filter { selectedCategory == "all" || it.category == selectedCategory }
                if (filtered.isEmpty()) {
                    item { EmptyStateView(title = s.emptyTitle, subtitle = s.emptySubtitle) }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        val (title, _) = bilingualText(item.titleEn, item.titleBn, lang)
                        val (body, _) = bilingualText(item.bodyEn, item.bodyBn, lang)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!item.read) onMarkRead(item.id) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (item.read) MaterialTheme.colorScheme.surfaceContainerLow
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (item.read) FontWeight.Normal else FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!item.read) {
                                            StatusBadge(
                                                label = "NEW",
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                        IconButton(
                                            onClick = { onArchiveNotification(item.id) },
                                            modifier = Modifier.testTag("archive_notif_${item.id}")
                                        ) {
                                            Icon(Icons.Rounded.Archive, contentDescription = s.archiveBtn, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
