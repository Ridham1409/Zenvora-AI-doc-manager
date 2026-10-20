package com.zenvora.app.presentation.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import com.zenvora.app.core.monetization.ZenvoraAdBanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
    viewModel: ZenAiViewModel = hiltViewModel(),
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val state by viewModel.uiState.collectAsState()
    val colors = ZenvoraTheme.colors
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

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

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xFF0F1523) else Color(0xFFF8FAFC),
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(PrimaryAccent, SecondaryAccent))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Zen AI",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Zen AI",
                                fontSize = 17.sp,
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
                            text = "Find & organize documents instantly",
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = viewModel::clearChat,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Clear Chat",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Non-intrusive Zen AI Ad Banner (with contextTag)
            ZenvoraAdBanner(
                contextTag = "zen_ai_banner",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // Message Stream
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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

            // Suggested Query Chips
            if (state.suggestedQueries.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.suggestedQueries) { query ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (colors.isDark) Color(0xFF1B2438) else Color(0xFFEDF2F7))
                                .border(1.dp, colors.border, RoundedCornerShape(50))
                                .clickable {
                                    keyboardController?.hide()
                                    viewModel.sendMessage(query)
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
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = viewModel::onInputChanged,
                    placeholder = {
                        Text(
                            text = "Ask Zen AI (e.g., 'Find my licence')…",
                            fontSize = 13.sp,
                            color = colors.textSecondary.copy(alpha = 0.7f)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryAccent,
                        unfocusedBorderColor = colors.border,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface
                    ),
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        keyboardController?.hide()
                        viewModel.sendMessage()
                    })
                )

                Box(
                    modifier = Modifier
                        .size(46.dp)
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
                            viewModel.sendMessage()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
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
    onOpenDocument: (DocumentEntity) -> Unit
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
                    text = "Zen AI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryAccent
                )
            }

            Text(
                text = displayedText,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = colors.textPrimary
            )

            // Matched Documents Cards with subtle fade-in animation
            if (message.matchedDocuments.isNotEmpty()) {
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
internal fun ZenAiDocumentCard(
    matched: ZenAiMatchedDoc,
    onClick: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val doc = matched.document
    val categoryColor = getCategoryAccentColor(doc.categoryId)

    ZenvoraCard(
        modifier = Modifier.fillMaxWidth(),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Real Document Thumbnail
            DocumentThumbnailView(
                document = doc,
                width = 44.dp,
                height = 52.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.displayName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Match reason rationale
                Text(
                    text = matched.matchReason,
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // OCR snippet context if present
                if (!matched.ocrSnippet.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Snippet: \"${matched.ocrSnippet}\"",
                        fontSize = 10.sp,
                        color = PrimaryAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(categoryColor.copy(alpha = 0.12f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = doc.categoryId.replaceFirstChar { it.uppercase() },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = categoryColor
                        )
                    }

                    Text(
                        text = "•",
                        fontSize = 9.sp,
                        color = colors.textMuted
                    )

                    Text(
                        text = Formatters.formatFileSize(doc.sizeBytes),
                        fontSize = 10.sp,
                        color = colors.textSecondary
                    )
                }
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
