package com.zenvora.app.presentation.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraGlassCard
import com.zenvora.app.core.designsystem.theme.DocAccentPdf
import com.zenvora.app.core.designsystem.theme.StatusError
import com.zenvora.app.core.designsystem.theme.StatusSuccess
import com.zenvora.app.core.designsystem.theme.ZenvoraElectricBlue
import com.zenvora.app.core.designsystem.theme.ZenvoraSpacing
import com.zenvora.app.core.designsystem.theme.getCategoryAccentColor
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.util.DocumentShareManager
import com.zenvora.app.core.util.Formatters
import com.zenvora.app.core.util.PdfThumbnailHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(
    onNavigateBack: () -> Unit,
    onOpenPdfViewer: (String) -> Unit,
    onOpenPdfEditor: (String) -> Unit = {},
    onNavigateToSignIn: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DocumentDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showImageViewer by remember { mutableStateOf(false) }
    var showOcrDialog by remember { mutableStateOf(false) }
    var showExpiryDialog by remember { mutableStateOf(false) }
    var showExpiryGuestDialog by remember { mutableStateOf(false) }

    val doc = state.document

    ZenvoraBackground {
        if (state.isLoading || doc == null) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = ZenvoraElectricBlue,
                    modifier = Modifier.size(36.dp)
                )
            }
        } else {
            val isPdf = doc.mimeType == "application/pdf" || doc.displayName.endsWith(".pdf", ignoreCase = true)
            val isImage = doc.mimeType.startsWith("image/")
            val categoryColor = getCategoryAccentColor(doc.categoryId)

            // Render PDF page 1 thumbnail asynchronously if it is a PDF
            val pdfThumbnailState = produceState<Bitmap?>(initialValue = null, key1 = doc.uriString) {
                if (isPdf) {
                    value = PdfThumbnailHelper.getFirstPageThumbnail(context, doc.uriString, 800)
                }
            }

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top App Bar
                TopAppBar(
                    title = {
                        Text(
                            text = doc.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.toggleFavorite() }) {
                            Icon(
                                imageVector = if (doc.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Favorite",
                                tint = if (doc.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onOpenPdfEditor(doc.id) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Document",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = {
                                DocumentShareManager.shareDocument(
                                    context = context,
                                    uriString = doc.uriString,
                                    mimeType = doc.mimeType,
                                    displayName = doc.displayName
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    )
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = ZenvoraSpacing.m, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // PREVIEW HERO CARD
                    item {
                        ZenvoraGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    if (isPdf) {
                                        onOpenPdfViewer(doc.id)
                                    } else if (isImage) {
                                        showImageViewer = true
                                    } else {
                                        DocumentShareManager.openDocumentWithFallback(
                                            context = context,
                                            uriString = doc.uriString,
                                            mimeType = doc.mimeType,
                                            displayName = doc.displayName,
                                            onInAppPreviewFallback = {
                                                if (isPdf) onOpenPdfViewer(doc.id)
                                            }
                                        )
                                    }
                                },
                            shape = RoundedCornerShape(20.dp),
                            accentBorderColor = categoryColor
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        if (isPdf && pdfThumbnailState.value != null) Color.White
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isPdf && pdfThumbnailState.value != null -> {
                                        Image(
                                            bitmap = pdfThumbnailState.value!!.asImageBitmap(),
                                            contentDescription = "PDF First Page Preview",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                    isImage -> {
                                        AsyncImage(
                                            model = doc.uriString,
                                            contentDescription = doc.displayName,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                    isPdf -> {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Default.PictureAsPdf,
                                                contentDescription = null,
                                                tint = DocAccentPdf,
                                                modifier = Modifier.size(56.dp)
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = doc.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = categoryColor,
                                            modifier = Modifier.size(56.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // PRIMARY ACTION BUTTONS (Open, OCR, Rename)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 1. OPEN Button
                            Button(
                                onClick = {
                                    if (isPdf) {
                                        onOpenPdfViewer(doc.id)
                                    } else if (isImage) {
                                        showImageViewer = true
                                    } else {
                                        DocumentShareManager.openDocumentWithFallback(
                                            context = context,
                                            uriString = doc.uriString,
                                            mimeType = doc.mimeType,
                                            displayName = doc.displayName,
                                            onInAppPreviewFallback = {
                                                if (isPdf) onOpenPdfViewer(doc.id)
                                            }
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ZenvoraElectricBlue),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Open",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // 2. OCR Button (triggers Interstitial Ad + opens OCR dialog)
                            OutlinedButton(
                                onClick = {
                                    com.zenvora.app.core.monetization.AdMobInterstitialManager.showInterstitialAd(
                                        context = context,
                                        contextTag = "ocr_button_click",
                                        force = false
                                    )
                                    showOcrDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TextFields,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "OCR",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // 3. RENAME Button
                            OutlinedButton(
                                onClick = {
                                    renameInput = doc.displayName
                                    showRenameDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Rename",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // METADATA GLASS PANEL
                    item {
                        ZenvoraGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Document Properties",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                DetailInfoRow(label = "Format", value = Formatters.formatMimeType(doc.mimeType))
                                DetailInfoRow(label = "File Size", value = Formatters.formatFileSize(doc.sizeBytes))
                                DetailInfoRow(label = "Date Added", value = Formatters.formatFullDate(doc.createdAt))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Category",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { showCategoryDialog = true }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(categoryColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = doc.categoryId.replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = categoryColor
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Change category",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                DetailInfoRow(
                                    label = "Storage",
                                    value = when {
                                        doc.isDerived -> "Documents/Zenvora"
                                        doc.localCopyPath != null && doc.originalUriString != null -> "Original (SAF) + Secured Copy"
                                        doc.localCopyPath != null -> "Internal Storage (Secured)"
                                        doc.storageType == "INTERNAL" -> "Internal Storage"
                                        else -> "Original Storage (SAF)"
                                    }
                                )
                            }
                        }
                    }


                    // EXPIRY & RENEWAL REMINDER PANEL (100% Offline)
                    item {
                        ZenvoraGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Alarm,
                                            contentDescription = null,
                                            tint = PrimaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Expiry & Renewal Alert",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            val isGuest = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
                                            if (isGuest) {
                                                showExpiryGuestDialog = true
                                            } else {
                                                showExpiryDialog = true
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (state.activeReminders.isEmpty()) "+ Set Reminder" else "+ Add Another",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryAccent
                                        )
                                    }
                                }

                                if (state.activeReminders.isEmpty()) {
                                    Text(
                                        text = "Set 100% offline alerts for Driving License, PUC, Insurance, or Passport renewals (notifies 7d, 3d & on expiry).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    state.activeReminders.forEach { reminder ->
                                        val daysLeft = ((reminder.expiryTimestamp - System.currentTimeMillis()) / (24L * 60L * 60L * 1000L)).toInt()
                                        val statusColor = when {
                                            daysLeft <= 3 -> StatusError
                                            daysLeft <= 15 -> Color(0xFFF59E0B)
                                            else -> StatusSuccess
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(statusColor.copy(alpha = 0.1f))
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${reminder.reminderType.replace("_", " ")} • ${Formatters.formatFullDate(reminder.expiryTimestamp)}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = when {
                                                        daysLeft < 0 -> "Expired ${-daysLeft} day(s) ago"
                                                        daysLeft == 0 -> "Expires today"
                                                        else -> "Expires in $daysLeft day(s)"
                                                    },
                                                    fontSize = 11.sp,
                                                    color = statusColor,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.cancelExpiryReminder(context, reminder.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Cancel reminder",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // DANGER ZONE (Delete)
                    item {
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Remove from Library", color = StatusError)
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }

            // SMART RENAME DIALOG (Zen AI Powered)
            if (showRenameDialog) {
                com.zenvora.app.presentation.ai.SmartRenameDialog(
                    document = doc,
                    onDismissRequest = { showRenameDialog = false },
                    onConfirmRename = { newName ->
                        viewModel.renameTitle(newName)
                        showRenameDialog = false
                    }
                )
            }

            // CATEGORY DIALOG
            if (showCategoryDialog) {
                AlertDialog(
                    onDismissRequest = { showCategoryDialog = false },
                    title = { Text("Select Category") },
                    text = {
                        Column {
                            state.categories.forEach { category ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.updateCategory(category.id)
                                            showCategoryDialog = false
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = doc.categoryId == category.id,
                                        onClick = {
                                            viewModel.updateCategory(category.id)
                                            showCategoryDialog = false
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = category.name,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showCategoryDialog = false }) {
                            Text("Close")
                        }
                    }
                )
            }

            // DELETE DIALOG
            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Remove Document") },
                    text = { Text("Are you sure you want to remove '${doc.displayName}' from Zenvora? The original file on your device remains unchanged.") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteDocument(onDeleted = onNavigateBack)
                                showDeleteDialog = false
                            }
                        ) {
                            Text("Remove", color = StatusError)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // ON-DEMAND OCR TEXT DIALOG
            if (showOcrDialog) {
                AlertDialog(
                    onDismissRequest = {
                        if (!state.isOcrRunning) {
                            showOcrDialog = false
                            viewModel.clearOcrError()
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TextFields,
                                contentDescription = null,
                                tint = ZenvoraElectricBlue,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Extracted OCR Text",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (state.isOcrRunning) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = ZenvoraElectricBlue,
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                    Text(
                                        text = "Extracting text with on-device OCR...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                state.ocrErrorMessage?.let { error ->
                                    Text(
                                        text = error,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusError
                                    )
                                }

                                val text = doc.extractedText
                                if (!text.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 340.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                            .padding(12.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        SelectionContainer {
                                            Text(
                                                text = text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "No text extracted from this document yet.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { viewModel.extractOcr() },
                                            colors = ButtonDefaults.buttonColors(containerColor = ZenvoraElectricBlue),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.TextFields,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Run On-Device OCR", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!doc.extractedText.isNullOrBlank() && !state.isOcrRunning) {
                                TextButton(
                                    onClick = { viewModel.extractOcr() }
                                ) {
                                    Text("Re-run OCR", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                                }
                                TextButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Document Text", doc.extractedText))
                                        Toast.makeText(context, "Text copied to clipboard", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = ZenvoraElectricBlue
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy Text", color = ZenvoraElectricBlue, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showOcrDialog = false
                                viewModel.clearOcrError()
                            },
                            enabled = !state.isOcrRunning
                        ) {
                            Text("Close")
                        }
                    }
                )
            }

            // IN-APP FULL-SCREEN ZOOMABLE IMAGE VIEWER
            if (showImageViewer && isImage) {
                ImageViewerDialog(
                    uriString = doc.uriString,
                    title = doc.displayName,
                    onDismiss = { showImageViewer = false },
                    onEdit = {
                        showImageViewer = false
                        onOpenPdfEditor(doc.id)
                    }
                )
            }

            if (showExpiryDialog) {
                ExpiryReminderDialog(
                    documentTitle = doc.displayName,
                    onDismissRequest = { showExpiryDialog = false },
                    onScheduleReminder = { type, ts ->
                        viewModel.scheduleExpiryReminder(context, type, ts)
                    }
                )
            }

            if (showExpiryGuestDialog) {
                com.zenvora.app.presentation.auth.QuickLoginDialog(
                    title = "Unlock Expiry Reminders",
                    subtitle = "Sign in free with Google or Phone to schedule automated offline renewal reminders for your important documents.",
                    featureIcon = Icons.Default.Alarm,
                    onSignInClick = {
                        showExpiryGuestDialog = false
                        onNavigateToSignIn()
                    },
                    onDismissRequest = { showExpiryGuestDialog = false }
                )
            }
        }
    }
}

@Composable
private fun ImageViewerDialog(
    uriString: String,
    title: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit = {}
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                val maxOffsetX = (size.width * (scale - 1f)) / 2f
                                val maxOffsetY = (size.height * (scale - 1f)) / 2f
                                offset = Offset(
                                    x = (offset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                                    y = (offset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                                )
                            } else {
                                offset = Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = uriString,
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                    contentScale = ContentScale.Fit
                )
            }

            // Top overlay bar with dismiss and reset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Image",
                        tint = Color.White
                    )
                }
                if (scale > 1.05f) {
                    TextButton(onClick = {
                        scale = 1f
                        offset = Offset.Zero
                    }) {
                        Text("Reset", color = ZenvoraElectricBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
