package com.example.feature.support

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.common.EmptyStateView
import com.example.core.common.ErrorStateCard
import com.example.core.common.SkeletonCard
import com.example.core.common.StatusBadge
import com.example.core.common.UiState
import com.example.core.localization.AppLanguage
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.strings
import com.example.data.model.AppPublicConfig
import com.example.data.model.SupportMessage
import com.example.data.model.SupportTicket

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SupportTicketsScreen(
    ticketsState: UiState<List<SupportTicket>>,
    publicConfig: AppPublicConfig? = null,
    onBack: () -> Unit,
    onCreateTicket: (subject: String, category: String, priority: String, message: String) -> Unit,
    onOpenTicket: (SupportTicket) -> Unit
) {
    val s = strings()
    val lang = LocalAppLanguage.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var faqExpanded by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("general") }
        var priority by remember { mutableStateOf("normal") }
        val categories = listOf("general", "exam_issue", "paid_pack", "account", "bug_report")
        val priorities = listOf("low", "normal", "high")

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(s.newTicketBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text(s.ticketSubjectHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_ticket_subject")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.replace('_', ' ')) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        priorities.forEach { prio ->
                            FilterChip(
                                selected = priority == prio,
                                onClick = { priority = prio },
                                label = { Text(prio.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text(s.messageHint) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("new_ticket_message")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.trim().length >= 2 && message.trim().isNotEmpty()) {
                            showCreateDialog = false
                            onCreateTicket(subject, category, priority, message)
                        }
                    },
                    modifier = Modifier.testTag("create_ticket_submit_button")
                ) { Text(s.sendBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(s.cancel) }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.supportTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.cancel)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("new_support_ticket_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = s.newTicketBtn)
            }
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
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { faqExpanded = !faqExpanded },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.faqTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Icon(
                                if (faqExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = s.faqTitle
                            )
                        }
                        if (faqExpanded) {
                            val faqBody = (if (lang == AppLanguage.BANGLA) publicConfig?.faqBn else publicConfig?.faqEn)
                                ?.takeIf { it.isNotBlank() }
                                ?: "${s.educationalComplianceNote}\n\n${s.gatewayStatusBody}"
                            Text(faqBody, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            when (ticketsState) {
                is UiState.Loading -> item { SkeletonCard(heightDp = 96) }
                is UiState.Error -> item { ErrorStateCard(ticketsState.message, onRetry = onBack) }
                is UiState.Success -> {
                    if (ticketsState.data.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = s.emptyTitle,
                                subtitle = s.emptySubtitle,
                                actionLabel = s.newTicketBtn,
                                onAction = { showCreateDialog = true }
                            )
                        }
                    } else {
                        items(ticketsState.data, key = { it.id }) { ticket ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenTicket(ticket) }
                                    .testTag("ticket_card_${ticket.id}"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(ticket.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        StatusBadge(
                                            label = ticket.status.uppercase(),
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        "${ticket.category.replace('_', ' ')} • ${ticket.priority.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(ticket.lastMessagePreview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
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
fun SupportChatScreen(
    ticket: SupportTicket,
    messagesState: UiState<List<SupportMessage>>,
    currentUserId: String,
    isBusy: Boolean,
    uploadProgress: Float? = null,
    onBack: () -> Unit,
    onSendMessage: (text: String, attachmentUri: Uri?) -> Unit,
    onUpdateStatus: (String) -> Unit = {}
) {
    val s = strings()
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Photo Picker & OpenDocument for PDFs per Google Play Policy
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedUri = uri
    }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pickedUri = uri
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ticket.subject, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.cancel)
                    }
                },
                actions = {
                    val isResolved = ticket.status == "resolved" || ticket.status == "closed"
                    TextButton(
                        onClick = { onUpdateStatus(if (isResolved) "open" else "resolved") },
                        modifier = Modifier.testTag("toggle_ticket_status_btn")
                    ) {
                        Icon(
                            if (isResolved) Icons.Rounded.Refresh else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isResolved) s.reopenTicketBtn else s.closeTicketBtn)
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
        ) {
            if (uploadProgress != null) {
                LinearProgressIndicator(
                    progress = { uploadProgress },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (messagesState) {
                    is UiState.Loading -> item { SkeletonCard(heightDp = 80) }
                    is UiState.Error -> item { ErrorStateCard(messagesState.message, onRetry = onBack) }
                    is UiState.Success -> {
                        items(messagesState.data, key = { it.id }) { msg ->
                            val isMine = msg.senderId == currentUserId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(0.82f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                        if (!msg.attachmentUrl.isNullOrBlank()) {
                                            val isPdf = msg.attachmentName?.endsWith(".pdf", ignoreCase = true) == true
                                            if (isPdf) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = MaterialTheme.shapes.small,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            try {
                                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(msg.attachmentUrl)))
                                                            } catch (_: Exception) {
                                                            }
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                        Text(msg.attachmentName ?: "Document.pdf", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                            } else {
                                                AsyncImage(
                                                    model = msg.attachmentUrl,
                                                    contentDescription = msg.attachmentName ?: "Attachment",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxWidth().height(140.dp).clip(MaterialTheme.shapes.small)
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

            Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (pickedUri != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Attachment selected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            TextButton(onClick = { pickedUri = null }) { Text(s.cancel) }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.testTag("attach_image_button")
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = s.attachFileBtn)
                        }
                        IconButton(
                            onClick = {
                                documentPicker.launch(arrayOf("application/pdf", "image/*"))
                            },
                            modifier = Modifier.testTag("attach_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = s.attachPdfOrImageBtn)
                        }
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text(s.messageHint) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("support_message_input")
                        )
                        IconButton(
                            onClick = {
                                val textToSend = input.trim().ifBlank { if (pickedUri != null) "Attachment" else "" }
                                if (textToSend.isNotEmpty() && !isBusy) {
                                    val uri = pickedUri
                                    input = ""
                                    pickedUri = null
                                    onSendMessage(textToSend, uri)
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("send_support_message_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = s.sendBtn, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
