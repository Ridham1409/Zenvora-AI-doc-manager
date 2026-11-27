package com.zenvora.app.presentation.ai

import com.zenvora.app.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zenvora.app.core.ai.ChecklistProposal
import com.zenvora.app.core.monetization.ZenvoraAdBanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.res.painterResource
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.component.DocumentThumbnailView
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.designsystem.theme.getCategoryAccentColor
import com.zenvora.app.core.util.Formatters
import com.zenvora.app.data.ai.ZenAiMatchedDoc
import com.zenvora.app.data.local.db.entity.DocumentEntity

/**
 * Zen AI Conversational Document Assistant Bottom Sheet.
 * Provides on-device natural language document retrieval, interactive result cards,
 * suggested query chips, and zero-cloud privacy.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZenAiChatSheet(
    onDismissRequest: () -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit,
    modifier: Modifier = Modifier,
    activeDocument: DocumentEntity? = null,
    viewModel: ZenAiViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val colors = ZenvoraTheme.colors
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val isOnline = remember(context) {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val net = cm?.activeNetwork
            val caps = cm?.getNetworkCapabilities(net)
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        } catch (_: Exception) { true }
    }

    // Preload rewarded video ad so credit refill is instant
    LaunchedEffect(Unit) {
        com.zenvora.app.core.monetization.AdMobRewardedManager.preloadAd(context)
    }

    // Scroll to bottom on new message
    LaunchedEffect(state.messages.size) {
        if (state.messages.size > 1) {
            try {
                listState.animateScrollToItem(state.messages.size - 1)
            } catch (_: Exception) {
                // Safeguard against scroll animation race conditions
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxSheetHeight = (LocalConfiguration.current.screenHeightDp * 0.85f).dp

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xFF0F1523) else Color(0xFFF8FAFC),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_expert_ai_logo),
                        contentDescription = "Zen AI",
                        modifier = Modifier.size(28.dp)
                    )

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Zen AI",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            // Privacy Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF0E9F6E).copy(alpha = 0.15f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = Color(0xFF0E9F6E),
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "On-Device",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0E9F6E)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (activeDocument != null) "Scoping to: ${activeDocument.displayName}" else "Find & organize documents instantly",
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Sleek Compact Credit Pill (e.g. "✨ 3")
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (state.remainingCredits > 0)
                                    PrimaryAccent.copy(alpha = 0.12f)
                                else
                                    Color(0xFFEF4444).copy(alpha = 0.15f)
                            )
                            .border(
                                1.dp,
                                if (state.remainingCredits > 0) PrimaryAccent.copy(alpha = 0.4f) else Color(0xFFEF4444).copy(alpha = 0.5f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.openCreditDialog() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (state.remainingCredits > 0) PrimaryAccent else Color(0xFFEF4444),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${state.remainingCredits}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.remainingCredits > 0) PrimaryAccent else Color(0xFFEF4444)
                        )
                    }

                    if (state.messages.isNotEmpty()) {
                        IconButton(
                            onClick = viewModel::clearChat,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Clear Chat",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!isOnline) {
                Surface(
                    color = Color(0xFF0E9F6E).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFF0E9F6E).copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "🛡️ Offline Mode: On-Device Local OCR active. Your documents are processed privately with zero cloud dependency.",
                        fontSize = 11.sp,
                        color = Color(0xFF0E9F6E),
                        fontWeight = FontWeight.Medium,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Message Stream or Compact Empty State
            if (state.messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_expert_ai_logo),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (activeDocument != null) "Ask anything about this document" else "How can Zen AI help today?",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (activeDocument != null)
                                "Ask for a quick summary, key dates, registration numbers, or specific terms."
                            else
                                "Search documents by content, find expiry dates, or organize your paperwork 100% privately.",
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(state.messages, key = { index, message -> "${message.id}_$index" }) { _, message ->
                        if (message.isUser) {
                            UserMessageBubble(text = message.text)
                        } else {
                            BotMessageItem(
                                message = message,
                                onOpenDocument = onOpenDocument
                            )
                        }
                    }

                    if (state.isProcessing) {
                        item {
                            ThinkingBubble(statusText = state.processingStatus ?: "Searching documents…")
                        }
                    }
                }
            }

            // Suggested Query Chips
            val activeSuggestions = if (activeDocument != null && state.messages.isEmpty()) {
                listOf(
                    "Summarize this document",
                    "Important dates & expiry",
                    "Document ID & reference numbers"
                )
            } else {
                state.suggestedQueries
            }

            if (activeSuggestions.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(activeSuggestions) { query ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (colors.isDark) Color(0xFF1B2438) else Color(0xFFEDF2F7))
                                .border(1.dp, colors.border, RoundedCornerShape(50))
                                .clickable {
                                    keyboardController?.hide()
                                    viewModel.sendMessage(query, activeDocument)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = query,
                                fontSize = 12.sp,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Composer Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = viewModel::onInputChanged,
                    placeholder = {
                        Text(
                            text = "Ask Zen AI...",
                            fontSize = 13.sp,
                            color = colors.textSecondary.copy(alpha = 0.7f)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryAccent,
                        unfocusedBorderColor = colors.border,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface
                    ),
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        keyboardController?.hide()
                        viewModel.sendMessage(documentContext = activeDocument)
                    })
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.inputText.isNotBlank() && !state.isProcessing) {
                                Brush.linearGradient(listOf(PrimaryAccent, SecondaryAccent))
                            } else {
                                Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.3f), Color.Gray.copy(alpha = 0.3f)))
                            }
                        )
                        .clickable(enabled = state.inputText.isNotBlank() && !state.isProcessing) {
                            keyboardController?.hide()
                            viewModel.sendMessage(documentContext = activeDocument)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Subtle AI Disclaimer
            Text(
                text = "Zen AI can make mistakes. Please verify important official requirements.",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = colors.textSecondary.copy(alpha = 0.55f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (state.showCreditDialog) {
            AiCreditRefillDialog(
                onDismissRequest = viewModel::dismissCreditDialog
            )
        }
    }
}

@Composable
internal fun UserMessageBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                .background(Brush.linearGradient(listOf(PrimaryAccent, SecondaryAccent)))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = text,
                color = Color.White,
                fontSize = 13.5.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
internal fun BotMessageItem(
    message: ZenChatMessage,
    onOpenDocument: (DocumentEntity) -> Unit,
    onConfirmFolderCopy: (ChecklistProposal) -> Unit = {},
    onSaveChecklistToHub: (ChecklistProposal) -> Unit = {},
    onSelectClarification: (String) -> Unit = {},
    onAddDocument: (() -> Unit)? = null
) {
    val colors = ZenvoraTheme.colors

    val displayedText by produceState(initialValue = message.text, key1 = message.id) {
        try {
            val fullText = message.text
            val ageMs = System.currentTimeMillis() - message.timestamp
            if (ageMs > 4000L || fullText.length <= 15) {
                value = fullText
            } else {
                val step = (fullText.length / 25).coerceAtLeast(1)
                var currentLength = 0
                while (currentLength < fullText.length) {
                    currentLength = (currentLength + step).coerceAtMost(fullText.length)
                    value = fullText.substring(0, currentLength)
                    kotlinx.coroutines.delay(16)
                }
                value = fullText
            }
        } catch (_: Exception) {
            value = message.text
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                .background(if (colors.isDark) Color(0xFF151C2C) else Color(0xFFEFF3F8))
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = PrimaryAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Xpeartz",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryAccent
                )
            }

            val formattedMarkdown = remember(displayedText, colors.textPrimary) {
                formatAiMarkdown(displayedText, colors.textPrimary)
            }

            Text(
                text = formattedMarkdown,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = colors.textPrimary
            )

            // Visual Interactive Checklist Proposal (Without redundant document cards below)
            if (message.checklistProposal != null) {
                ChecklistCardView(
                    proposal = message.checklistProposal,
                    onOpenDocument = onOpenDocument,
                    onConfirmFolderCopy = onConfirmFolderCopy,
                    onSaveToHub = onSaveChecklistToHub,
                    onAddDocument = onAddDocument
                )
            }

            // Actionable Add Document button when document is missing (and not already shown in checklist)
            val isMissingDoc = message.checklistProposal == null && (
                    message.text.contains("couldn't find", ignoreCase = true) ||
                    message.text.contains("મળ્યું નથી") ||
                    message.text.contains("maliyu nathi", ignoreCase = true) ||
                    message.text.contains("नहीं मिला") ||
                    message.text.contains("not found", ignoreCase = true)
            )

            if (isMissingDoc && onAddDocument != null) {
                Button(
                    onClick = onAddDocument,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add Document from Here",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Slim Matched Documents Cards (Only when not a checklist, to avoid redundancy)
            if (message.checklistProposal == null && message.matchedDocuments.isNotEmpty()) {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(androidx.compose.animation.core.tween(durationMillis = 350))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        message.matchedDocuments.forEach { matched ->
                            ZenAiDocumentCard(
                                matched = matched,
                                onClick = { onOpenDocument(matched.document) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChecklistCardView(
    proposal: ChecklistProposal,
    onOpenDocument: (DocumentEntity) -> Unit,
    onConfirmFolderCopy: (ChecklistProposal) -> Unit,
    onSaveToHub: (ChecklistProposal) -> Unit,
    onAddDocument: (() -> Unit)?
) {
    val colors = ZenvoraTheme.colors
    var isSavedToHub by remember { mutableStateOf(false) }

    // Interactive user checkbox toggle state
    val checkedStates = remember(proposal) {
        mutableStateListOf<Boolean>().apply {
            addAll(proposal.items.map { it.isPresentInLibrary })
        }
    }
    val readyCount = checkedStates.count { it }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (colors.isDark) Color(0xFF1E293B) else Color.White,
        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📋",
                    fontSize = 18.sp
                )
                Column {
                    Text(
                        text = proposal.title.ifBlank { proposal.purpose },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "$readyCount of ${proposal.items.size} documents ready",
                        fontSize = 11.sp,
                        color = if (readyCount == proposal.items.size) Color(0xFF10B981) else colors.textSecondary
                    )
                }
            }

            // Items - Interactive To-Do List
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                proposal.items.forEachIndexed { index, item ->
                    val isChecked = checkedStates.getOrElse(index) { false }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isChecked) {
                            if (colors.isDark) Color(0xFF0F2A1D) else Color(0xFFECFDF5)
                        } else {
                            if (colors.isDark) Color(0xFF1F2937) else Color(0xFFF8FAFC)
                        },
                        border = BorderStroke(
                            0.5.dp,
                            if (isChecked) Color(0xFF10B981).copy(alpha = 0.4f) else colors.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (index in checkedStates.indices) {
                                    checkedStates[index] = !checkedStates[index]
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (isChecked) Color(0xFF10B981) else Color.Transparent)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isChecked) Color(0xFF10B981) else colors.textSecondary.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(5.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChecked) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Text(
                                text = item.name,
                                fontSize = 12.sp,
                                fontWeight = if (isChecked) FontWeight.Medium else FontWeight.Normal,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Action Button
            Button(
                onClick = {
                    isSavedToHub = true
                    val updatedItems = proposal.items.mapIndexed { idx, itm ->
                        itm.copy(isPresentInLibrary = checkedStates.getOrElse(idx) { false })
                    }
                    onSaveToHub(proposal.copy(items = updatedItems))
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSavedToHub) Color(0xFF10B981) else PrimaryAccent
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isSavedToHub) "✓ Saved to Home" else "📌 Save to Your Checklists",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
internal fun ZenAiDocumentCard(
    matched: ZenAiMatchedDoc,
    onClick: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val doc = matched.document
    val isPdf = doc.mimeType.contains("pdf", ignoreCase = true) || doc.displayName.endsWith(".pdf", ignoreCase = true)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (colors.isDark) Color(0xFF1E293B) else Color.White,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isPdf) PrimaryAccent.copy(alpha = 0.15f) else Color(0xFF8B5CF6).copy(alpha = 0.15f)
                ) {
                    Text(
                        text = if (isPdf) "PDF" else "IMG",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPdf) PrimaryAccent else Color(0xFF8B5CF6),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = doc.displayName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Default.OpenInNew,
                contentDescription = "Open Document",
                tint = PrimaryAccent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun ThinkingBubble(statusText: String) {
    val colors = ZenvoraTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (colors.isDark) Color(0xFF151C2C) else Color(0xFFEFF3F8))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = PrimaryAccent,
                strokeWidth = 2.dp
            )
            AnimatedContent(
                targetState = statusText,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "ThinkingStatusTransition"
            ) { targetStatus ->
                Text(
                    text = targetStatus,
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }
    }
}

/**
 * Parses markdown formatting (bold **text**, bullet points, headings) into a styled
 * AnnotatedString without exposing unparsed asterisks, hashes, or messy markdown artifacts.
 */
internal fun formatAiMarkdown(text: String, baseColor: androidx.compose.ui.graphics.Color): AnnotatedString {
    return buildAnnotatedString {
        val lines = text.split("\n")
        lines.forEachIndexed { lineIdx, line ->
            var currentLine = line.trimEnd()
            val isHeading = currentLine.startsWith("#")
            if (isHeading) {
                currentLine = currentLine.trimStart('#').trimStart()
            }
            val isBullet = currentLine.startsWith("* ") || currentLine.startsWith("- ")
            if (isBullet) {
                currentLine = "• " + currentLine.substring(2).trimStart()
            }

            var cursor = 0
            val boldRegex = Regex("\\*\\*(.*?)\\*\\*")
            val matches = boldRegex.findAll(currentLine)

            for (match in matches) {
                val matchStart = match.range.first
                val matchEnd = match.range.last + 1
                val innerText = match.groupValues[1]

                if (matchStart > cursor) {
                    val plain = currentLine.substring(cursor, matchStart)
                    if (isHeading) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor)) {
                            append(plain)
                        }
                    } else {
                        append(plain)
                    }
                }

                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor)) {
                    append(innerText)
                }

                cursor = matchEnd
            }

            if (cursor < currentLine.length) {
                val remaining = currentLine.substring(cursor)
                if (isHeading) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor)) {
                        append(remaining)
                    }
                } else {
                    append(remaining)
                }
            }

            if (lineIdx < lines.lastIndex) {
                append("\n")
            }
        }
    }
}
