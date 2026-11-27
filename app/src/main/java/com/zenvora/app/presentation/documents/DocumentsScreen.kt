package com.zenvora.app.presentation.documents

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.zenvora.app.core.monetization.AdMobInterstitialManager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Transform
import com.zenvora.app.core.util.DocumentFormat
import com.zenvora.app.core.util.DocumentFormatConverter
import com.zenvora.app.presentation.navigation.AppBottomBarController
import com.zenvora.app.core.util.DocumentActionHelper
import com.zenvora.app.presentation.tools.DocumentResizeBottomSheet
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.Surface
import com.zenvora.app.core.monetization.ZenvoraAdBanner
import com.zenvora.app.presentation.collage.CollageEditorSheet
import com.zenvora.app.presentation.share.ShareExportSheet
import coil3.compose.AsyncImage
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.component.DocumentThumbnailView
import com.zenvora.app.core.designsystem.component.FolderThumbnailView
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.zenvora.app.core.designsystem.component.bouncyClick
import com.zenvora.app.core.designsystem.component.FolderThumbnailHelper
import com.zenvora.app.core.designsystem.component.EmptyState
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraPillChip
import com.zenvora.app.core.designsystem.component.ZenvoraSearchField
import com.zenvora.app.core.designsystem.component.ZenvoraUserAvatar
import com.zenvora.app.core.designsystem.theme.RoyalBlue
import com.zenvora.app.core.designsystem.theme.SkyCyan
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.designsystem.theme.getCategoryAccentColor
import com.zenvora.app.core.util.DocumentShareManager
import com.zenvora.app.core.util.Formatters
import com.zenvora.app.data.local.db.dao.FolderWithCount
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.FolderEntity
import com.zenvora.app.presentation.ai.SmartRenameDialog
import com.zenvora.app.presentation.ai.ZenAiChatSheet
import com.zenvora.app.presentation.ai.ZenAiFloatingButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(
    onNavigateToDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialCategoryId: String? = null,
    initialFolderId: String? = null,
    onOpenPdfViewer: ((String) -> Unit)? = null,
    onNavigateToSettings: (() -> Unit)? = null,
    onNavigateBack: (() -> Unit)? = null,
    viewModel: DocumentsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var docToResize by remember { mutableStateOf<DocumentEntity?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }

    // Dialog states for item actions
        var docToShareFormat by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToConvert by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToRename by remember { mutableStateOf<DocumentEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var docToDelete by remember { mutableStateOf<DocumentEntity?>(null) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }

    // Folder and Zen AI states
    var showZenAiSheet by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var folderToRename by remember { mutableStateOf<FolderWithCount?>(null) }
    var folderToDelete by remember { mutableStateOf<FolderWithCount?>(null) }
    var showBulkFolderDeleteDialog by remember { mutableStateOf(false) }
    var showMoveToFolderDialog by remember { mutableStateOf(false) }
    var showMoveFoldersDialog by remember { mutableStateOf(false) }
    var folderToMove by remember { mutableStateOf<FolderWithCount?>(null) }
    var docsToMove by remember { mutableStateOf<List<String>>(emptyList()) }

    // Collage, Share, and Cover states
    var showCollageEditor by remember { mutableStateOf(false) }
    var showShareExportSheet by remember { mutableStateOf(false) }
    var showMoreSelectionMenu by remember { mutableStateOf(false) }
    var folderToPickCoverFor by remember { mutableStateOf<String?>(null) }
    var newFolderCoverUri by remember { mutableStateOf<Uri?>(null) }

    val folderCoverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { pickedUri ->
            val folderId = folderToPickCoverFor
            if (folderId != null) {
                viewModel.updateFolderCover(context, folderId, pickedUri)
                folderToPickCoverFor = null
            } else {
                newFolderCoverUri = pickedUri
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.userFeedbackMessage) {
        state.userFeedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserFeedbackMessage()
        }
    }

    var appliedInitialCategory by rememberSaveable { mutableStateOf(false) }
    var appliedInitialFolder by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(initialCategoryId) {
        if (initialCategoryId != null && !appliedInitialCategory) {
            appliedInitialCategory = true
            viewModel.onSelectCategory(initialCategoryId)
            viewModel.selectFolder(null)
            viewModel.selectTab(DocumentTab.ALL)
        }
    }

    LaunchedEffect(initialFolderId) {
        if (initialFolderId != null && !appliedInitialFolder) {
            appliedInitialFolder = true
            viewModel.selectFolder(initialFolderId)
        }
    }

    val haptic = LocalHapticFeedback.current
    val handleHierarchicalBack = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when {
            state.selectedFolderId != null -> {
                val parentId = state.currentFolder?.parentFolderId
                if (parentId != null) {
                    viewModel.selectFolder(parentId)
                } else if (initialFolderId != null && state.selectedFolderId == initialFolderId && onNavigateBack != null) {
                    onNavigateBack()
                } else {
                    val activity = context as? Activity
                    AdMobInterstitialManager.showInterstitialAd(activity, contextTag = "folder_exit")
                    viewModel.selectFolder(null)
                }
            }
            state.selectedCategoryId != null -> {
                if (initialCategoryId != null && state.selectedCategoryId == initialCategoryId && onNavigateBack != null) {
                    onNavigateBack()
                } else {
                    viewModel.onSelectCategory(null)
                }
            }
            else -> onNavigateBack?.invoke()
        }
    }

    BackHandler(enabled = state.isSelectionMode || state.isFolderSelectionMode) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (state.isSelectionMode) {
            viewModel.exitSelectionMode()
        }
        if (state.isFolderSelectionMode) {
            viewModel.clearFolderSelection()
        }
    }

    LaunchedEffect(state.isSelectionMode, state.isFolderSelectionMode) {
        AppBottomBarController.setSelectionActive(state.isSelectionMode || state.isFolderSelectionMode)
    }
    DisposableEffect(Unit) {
        onDispose {
            AppBottomBarController.setSelectionActive(false)
        }
    }

    BackHandler(enabled = (state.selectedFolderId != null || state.selectedCategoryId != null) && !state.isSelectionMode && !state.isFolderSelectionMode) {
        handleHierarchicalBack()
    }


    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            if (uris.size == 1) {
                viewModel.importDocument(context, uris.first())
            } else {
                viewModel.importDocuments(context, uris)
            }
            val activity = context as? Activity
            AdMobInterstitialManager.showInterstitialAd(activity, contextTag = "document_imported")
        }
    }


    ZenvoraBackground {
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = 680.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar: Switches between Folder Selection, Document Selection, and Normal Pinned Header
                if (state.isFolderSelectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = viewModel::clearFolderSelection,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Exit folder selection mode",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${state.selectedFolderIds.size} Folders Selected",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { showMoveFoldersDialog = true },
                                enabled = state.selectedFolderIds.isNotEmpty() && !state.isDeleting,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DriveFileMove,
                                    contentDescription = "Move selected folders",
                                    tint = if (state.selectedFolderIds.isNotEmpty()) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }

                            IconButton(
                                onClick = { showBulkFolderDeleteDialog = true },
                                enabled = state.selectedFolderIds.isNotEmpty() && !state.isDeleting,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete selected folders",
                                    tint = if (state.selectedFolderIds.isNotEmpty()) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                } else if (state.isSelectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = viewModel::exitSelectionMode,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Exit selection mode",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${state.selectedDocumentIds.size} Selected",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val allSelected = state.documents.isNotEmpty() && state.selectedDocumentIds.size == state.documents.size
                            IconButton(
                                onClick = {
                                    if (allSelected) {
                                        viewModel.clearSelection()
                                    } else {
                                        viewModel.selectAll(state.documents.map { it.id })
                                    }
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SelectAll,
                                    contentDescription = if (allSelected) "Deselect all" else "Select all",
                                    tint = if (allSelected) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    docsToMove = state.selectedDocumentIds.toList()
                                    showMoveToFolderDialog = true
                                },
                                enabled = state.selectedDocumentIds.isNotEmpty() && !state.isDeleting,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DriveFileMove,
                                    contentDescription = "Move to folder",
                                    tint = if (state.selectedDocumentIds.isNotEmpty()) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }

                            IconButton(
                                onClick = { showBulkDeleteDialog = true },
                                enabled = state.selectedDocumentIds.isNotEmpty() && !state.isDeleting,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete selected",
                                    tint = if (state.selectedDocumentIds.isNotEmpty()) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            IconButton(
                                onClick = { handleHierarchicalBack() },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = state.currentFolder?.name ?: "Documents",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { showSearchBar = !showSearchBar },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search documents",
                                    tint = if (showSearchBar || state.searchQuery.isNotBlank()) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { docPickerLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Import document",
                                    tint = RoyalBlue
                                )
                            }
                        }
                    }
                }

                if (state.isImporting || state.isDeleting) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = RoyalBlue
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Expandable Search Bar
                    item {
                        AnimatedVisibility(
                            visible = showSearchBar || state.searchQuery.isNotBlank(),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp)
                            ) {
                                ZenvoraSearchField(
                                    query = state.searchQuery,
                                    onQueryChange = viewModel::onSearchQueryChanged,
                                    placeholder = "Search documents by name or OCR text...",
                                    onClear = { viewModel.onSearchQueryChanged("") }
                                )
                            }
                        }
                    }

                    // 3. Segmented Navigation Pills (All, Folders, Favorites, Recent)
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SegmentTabButton(
                                    title = "Folders (${state.rootFolders.size})",
                                    isSelected = state.selectedTab == DocumentTab.FOLDERS,
                                    icon = Icons.Default.Folder,
                                    onClick = {
                                        viewModel.onSelectCategory(null)
                                        viewModel.selectTab(DocumentTab.FOLDERS)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                SegmentTabButton(
                                    title = "Favorites (${state.favoritesCount})",
                                    isSelected = state.selectedTab == DocumentTab.FAVORITES,
                                    icon = Icons.Default.Star,
                                    onClick = { viewModel.selectTab(DocumentTab.FAVORITES) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Active Category Filter Header (when a category is selected from Home or chips)
                    if (state.selectedCategoryId != null) {
                        val activeCategory = state.categories.find { it.id.equals(state.selectedCategoryId, ignoreCase = true) }
                        val categoryName = activeCategory?.name ?: state.selectedCategoryId?.replaceFirstChar { it.uppercase() } ?: "Category"
                        val categoryColor = getCategoryAccentColor(state.selectedCategoryId)
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = categoryColor.copy(alpha = 0.12f)),
                                border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(categoryColor.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                                contentDescription = null,
                                                tint = categoryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "Category: $categoryName",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${state.documents.size} document${if (state.documents.size != 1) "s" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.onSelectCategory(null) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear category filter",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Folder Navigation / Category Filter Row
                    if (state.selectedTab == DocumentTab.FOLDERS && state.selectedFolderId == null && state.selectedCategoryId == null) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Your Folders",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(
                                    onClick = { showCreateFolderDialog = true }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CreateNewFolder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = RoyalBlue
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "New Folder",
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalBlue,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        if (state.rootFolders.isNotEmpty()) {
                            items(state.rootFolders, key = { it.id }) { folderWithCount ->
                                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                                    FolderCard(
                                        folderWithCount = folderWithCount,
                                        isSelectionMode = state.isFolderSelectionMode,
                                        isSelected = state.selectedFolderIds.contains(folderWithCount.id),
                                        onClick = {
                                            if (state.isFolderSelectionMode) {
                                                viewModel.toggleFolderSelection(folderWithCount.id)
                                            } else {
                                                viewModel.selectFolder(folderWithCount.id)
                                            }
                                        },
                                        onLongClick = {
                                            viewModel.toggleFolderSelection(folderWithCount.id)
                                        },
                                        onToggleSelect = {
                                            viewModel.toggleFolderSelection(folderWithCount.id)
                                        },
                                        onRenameClick = { folderToRename = folderWithCount },
                                        onMoveClick = { folderToMove = folderWithCount },
                                        onDeleteClick = { folderToDelete = folderWithCount },
                                        onPickCoverClick = {
                                            folderToPickCoverFor = folderWithCount.id
                                            folderCoverPickerLauncher.launch(
                                                androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // Unfiled Documents (Documents not in any folder)
                        if (state.unfiledDocuments.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FolderOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Unfiled Documents (${state.unfiledDocuments.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "Root Library",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            itemsIndexed(state.unfiledDocuments, key = { _, it -> "unfiled_${it.id}" }) { index, document ->
                                if (index > 0 && index % 4 == 0) {
                                    ZenvoraAdBanner(
                                        contextTag = "documents_feed",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 6.dp)
                                    )
                                }
                                val category = state.categories.find { it.id == document.categoryId }
                                val isPdf = document.mimeType == "application/pdf" || document.displayName.endsWith(".pdf", ignoreCase = true)
                                val isSelected = state.selectedDocumentIds.contains(document.id)

                                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                                    RefinedDocumentCard(
                                        document = document,
                                        categoryName = category?.name ?: document.categoryId,
                                        categoryColor = getCategoryAccentColor(document.categoryId),
                                        isSelectionMode = state.isSelectionMode,
                                        isSelected = isSelected,
                                        onCardClick = {
                                            if (state.isSelectionMode) {
                                                viewModel.toggleSelection(document.id)
                                            } else {
                                                onNavigateToDetail(document.id)
                                            }
                                        },
                                        onLongClick = {
                                            if (!state.isSelectionMode) {
                                                viewModel.enterSelectionMode(document.id)
                                            } else {
                                                viewModel.toggleSelection(document.id)
                                            }
                                        },
                                        onToggleSelection = { viewModel.toggleSelection(document.id) },
                                        onFavoriteClick = { viewModel.toggleFavorite(document.id, document.isFavorite) },
                                        onOpenClick = {
                                            if (isPdf && onOpenPdfViewer != null) {
                                                onOpenPdfViewer(document.id)
                                            } else {
                                                DocumentShareManager.openDocumentWithFallback(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    mimeType = document.mimeType,
                                                    displayName = document.displayName,
                                                    onInAppPreviewFallback = {
                                                        if (isPdf && onOpenPdfViewer != null) onOpenPdfViewer(document.id)
                                                    }
                                                )
                                            }
                                        },
                                        onPreviewPdfClick = {
                                            if (onOpenPdfViewer != null) {
                                                onOpenPdfViewer(document.id)
                                            } else {
                                                DocumentShareManager.openDocumentWithFallback(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    mimeType = document.mimeType,
                                                    displayName = document.displayName
                                                )
                                            }
                                        },
                                        onSendEmailClick = {
                                            DocumentActionHelper.sendEmail(
                                                context = context,
                                                uriString = document.uriString,
                                                mimeType = document.mimeType,
                                                displayName = document.displayName
                                            )
                                        },
                                        onPrintClick = {
                                            DocumentActionHelper.printDocument(
                                                context = context,
                                                uriString = document.uriString,
                                                displayName = document.displayName
                                            )
                                        },
                                        onSaveToGalleryClick = {
                                            scope.launch {
                                                DocumentActionHelper.saveToGallery(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    displayName = document.displayName
                                                )
                                            }
                                        },
                                        onSaveToStorageClick = {
                                            scope.launch {
                                                DocumentActionHelper.saveToStorage(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    displayName = document.displayName,
                                                    mimeType = document.mimeType
                                                )
                                            }
                                        },
                                        onResizeClick = {
                                            docToResize = document
                                        },
                                        onShareClick = {
                                            docToShareFormat = document
                                        },
                                        onConvertClick = {
                                            docToConvert = document
                                        },
                                        onRenameClick = {
                                            docToRename = document
                                            renameInput = document.displayName
                                        },
                                        onDeleteClick = {
                                            docToDelete = document
                                        },
                                        onMoveToFolderClick = {
                                            docsToMove = listOf(document.id)
                                            showMoveToFolderDialog = true
                                        },
                                        onHideClick = {
                                            viewModel.hideDocument(document)
                                            Toast.makeText(context, "Hidden in Private Vault", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                        }
                    } else if (state.selectedTab == DocumentTab.FOLDERS && state.selectedFolderId != null) {
                        val activeFolder = state.folders.find { it.id == state.selectedFolderId }
                        // 1. Breadcrumbs Row
                        item {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            val activity = context as? Activity
                                            AdMobInterstitialManager.showInterstitialAd(activity, contextTag = "folder_exit")
                                            viewModel.selectFolder(null)
                                        }
                                    ) {
                                        Text(
                                            text = "Folders",
                                            color = RoyalBlue,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                items(state.folderBreadcrumbs) { crumb ->
                                    val isCurrent = crumb.id == state.selectedFolderId
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = if (!isCurrent) Modifier.clickable { viewModel.selectFolder(crumb.id) } else Modifier
                                    ) {
                                        Text(
                                            text = crumb.name,
                                            color = if (isCurrent) MaterialTheme.colorScheme.onSurface else RoyalBlue,
                                            fontSize = 13.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (!isCurrent) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Folder Header Card with Cover and Actions
                        item {
                            ZenvoraCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.selectFolder(activeFolder?.parentFolderId)
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = "Back",
                                                    tint = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            FolderThumbnailView(
                                                folderName = activeFolder?.name ?: "Folder",
                                                colorHex = activeFolder?.colorHex,
                                                coverUri = activeFolder?.coverUri,
                                                size = 40.dp
                                            )

                                            Column {
                                                Text(
                                                    text = activeFolder?.name ?: "Folder",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 16.sp
                                                )
                                                val docCount = activeFolder?.documentCount ?: state.documents.size
                                                val docText = if (docCount == 1) "1 document" else "$docCount documents"
                                                val subText = if (state.currentSubfolders.isNotEmpty()) "$docText · ${state.currentSubfolders.size} subfolders" else docText
                                                Text(
                                                    text = subText,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(
                                                onClick = {
                                                    folderToPickCoverFor = activeFolder?.id
                                                    folderCoverPickerLauncher.launch(
                                                        androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AddPhotoAlternate,
                                                    contentDescription = "Change Cover",
                                                    tint = RoyalBlue,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = { showCreateFolderDialog = true },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CreateNewFolder,
                                                    contentDescription = "Add Subfolder",
                                                    tint = RoyalBlue,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Inside Folder Ad Banner
                        item {
                            ZenvoraAdBanner(
                                contextTag = "folder_view_top",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp)
                            )
                        }

                        // 3. Subfolders Section (if any exist)
                        if (state.currentSubfolders.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Subfolders (${state.currentSubfolders.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                                )
                            }

                            items(state.currentSubfolders, key = { it.id }) { sub ->
                                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                    FolderCard(
                                        folderWithCount = sub,
                                        isSelectionMode = state.isFolderSelectionMode,
                                        isSelected = state.selectedFolderIds.contains(sub.id),
                                        onClick = {
                                            if (state.isFolderSelectionMode) {
                                                viewModel.toggleFolderSelection(sub.id)
                                            } else {
                                                viewModel.selectFolder(sub.id)
                                            }
                                        },
                                        onLongClick = {
                                            viewModel.toggleFolderSelection(sub.id)
                                        },
                                        onToggleSelect = {
                                            viewModel.toggleFolderSelection(sub.id)
                                        },
                                        onRenameClick = { folderToRename = sub },
                                        onMoveClick = { folderToMove = sub },
                                        onDeleteClick = { folderToDelete = sub },
                                        onPickCoverClick = {
                                            folderToPickCoverFor = sub.id
                                            folderCoverPickerLauncher.launch(
                                                androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        // Category Chips Row (Horizontal Scroll)
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    ZenvoraPillChip(
                                        label = "All Categories",
                                        isSelected = state.selectedCategoryId == null,
                                        onClick = { viewModel.onSelectCategory(null) }
                                    )
                                }

                                items(state.categories) { category ->
                                    val isSelected = state.selectedCategoryId == category.id
                                    ZenvoraPillChip(
                                        label = category.name,
                                        isSelected = isSelected,
                                        accentColor = getCategoryAccentColor(category.id),
                                        onClick = { viewModel.onSelectCategory(category.id) }
                                    )
                                }
                            }
                        }
                    }

                    // 5. Sub-header Bar: Sort by + View Mode toggle (when viewing documents)
                    if (state.selectedTab != DocumentTab.FOLDERS || state.selectedFolderId != null || state.selectedCategoryId != null) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { showSortMenu = true }
                                            .padding(vertical = 4.dp, horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = "Sort: ",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = state.sortOption.label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .padding(start = 2.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false }
                                    ) {
                                        SortOption.entries.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(option.label, fontSize = 13.sp) },
                                                trailingIcon = {
                                                    if (state.sortOption == option) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = RoyalBlue
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    viewModel.onSetSortOption(option)
                                                    showSortMenu = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // View Mode Toggle (List / Grid)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { if (state.isGridView) viewModel.onToggleViewMode() },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (!state.isGridView) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ViewList,
                                            contentDescription = "List view",
                                            tint = if (!state.isGridView) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { if (!state.isGridView) viewModel.onToggleViewMode() },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (state.isGridView) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GridView,
                                            contentDescription = "Grid view",
                                            tint = if (state.isGridView) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 6. Documents Content List/Grid Items
                        when {
                            state.isLoading -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = RoyalBlue)
                                    }
                                }
                            }

                            state.documents.isEmpty() -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 20.dp)
                                    ) {
                                        EmptyState(
                                            icon = if (state.selectedCategoryId != null) Icons.AutoMirrored.Filled.Sort
                                            else if (state.selectedTab == DocumentTab.FOLDERS) Icons.Default.FolderOpen
                                            else Icons.AutoMirrored.Filled.ViewList,
                                            title = if (state.selectedCategoryId != null) {
                                                val catName = state.categories.find { it.id.equals(state.selectedCategoryId, ignoreCase = true) }?.name ?: state.selectedCategoryId?.replaceFirstChar { it.uppercase() } ?: "Category"
                                                "No documents in $catName"
                                            } else if (state.selectedTab == DocumentTab.FOLDERS)
                                                "No documents here yet."
                                            else if (state.searchQuery.isNotBlank())
                                                "No matching documents found."
                                            else
                                                "Add your first document.",
                                            description = if (state.selectedCategoryId != null) {
                                                val catName = state.categories.find { it.id.equals(state.selectedCategoryId, ignoreCase = true) }?.name ?: state.selectedCategoryId?.replaceFirstChar { it.uppercase() } ?: "Category"
                                                "Documents categorized as $catName will appear here. You can import documents or clear this filter."
                                            } else if (state.selectedTab == DocumentTab.FOLDERS)
                                                "Move documents into this folder from the document menu or selection toolbar."
                                            else if (state.searchQuery.isNotBlank())
                                                "No documents match \"${state.searchQuery}\". Try another keyword."
                                            else if (state.selectedTab == DocumentTab.FAVORITES)
                                                "You haven't starred any documents yet. Star items to access them quickly."
                                            else
                                                "Import or scan documents to keep them securely on your device.",
                                            actionLabel = if (state.selectedCategoryId != null)
                                                "Clear Filter"
                                            else if (state.selectedTab == DocumentTab.FOLDERS)
                                                "Back to Folders"
                                            else if (state.searchQuery.isBlank() && state.selectedTab != DocumentTab.FAVORITES)
                                                "Import Document"
                                            else null,
                                            onActionClick = {
                                                if (state.selectedCategoryId != null) {
                                                    viewModel.onSelectCategory(null)
                                                } else if (state.selectedTab == DocumentTab.FOLDERS) {
                                                    viewModel.selectFolder(null)
                                                } else {
                                                    docPickerLauncher.launch(arrayOf("*/*"))
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                        state.isGridView -> {
                            val chunkedDocs = state.documents.chunked(2)
                            items(chunkedDocs, key = { row -> row.first().id }) { rowDocs ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowDocs.forEach { document ->
                                        val category = state.categories.find { it.id == document.categoryId }
                                        val isSelected = state.selectedDocumentIds.contains(document.id)
                                        GridDocumentItem(
                                            document = document,
                                            categoryName = category?.name ?: document.categoryId,
                                            isSelectionMode = state.isSelectionMode,
                                            isSelected = isSelected,
                                            onClick = {
                                                if (state.isSelectionMode) {
                                                    viewModel.toggleSelection(document.id)
                                                } else {
                                                    onNavigateToDetail(document.id)
                                                }
                                            },
                                            onLongClick = {
                                                if (!state.isSelectionMode) {
                                                    viewModel.enterSelectionMode(document.id)
                                                } else {
                                                    viewModel.toggleSelection(document.id)
                                                }
                                            },
                                            onToggleFavorite = { viewModel.toggleFavorite(document.id, document.isFavorite) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowDocs.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        else -> {
                            itemsIndexed(state.documents, key = { _, it -> it.id }) { index, document ->
                                if (index > 0 && index % 4 == 0) {
                                    ZenvoraAdBanner(
                                        contextTag = "folder_documents_feed",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 6.dp)
                                    )
                                }
                                val category = state.categories.find { it.id == document.categoryId }
                                val isPdf = document.mimeType == "application/pdf" || document.displayName.endsWith(".pdf", ignoreCase = true)
                                val isSelected = state.selectedDocumentIds.contains(document.id)

                                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                    if (!state.isSelectionMode) {
                                        val dismissState = rememberSwipeToDismissBoxState(
                                            confirmValueChange = { dismissValue ->
                                                when (dismissValue) {
                                                    SwipeToDismissBoxValue.EndToStart -> {
                                                        docToDelete = document
                                                        false // Prompt user for explicit confirmation
                                                    }
                                                    SwipeToDismissBoxValue.StartToEnd -> {
                                                        docsToMove = listOf(document.id)
                                                        showMoveToFolderDialog = true
                                                        false // Prompt user for destination folder selection
                                                    }
                                                    else -> false
                                                }
                                            }
                                        )

                                        SwipeToDismissBox(
                                            state = dismissState,
                                            enableDismissFromStartToEnd = true,
                                            enableDismissFromEndToStart = true,
                                            backgroundContent = {
                                                val direction = dismissState.dismissDirection
                                                val progress = runCatching { dismissState.progress }.getOrDefault(0f)
                                                val isSwiping = progress > 0.05f && (
                                                    dismissState.targetValue != SwipeToDismissBoxValue.Settled ||
                                                    dismissState.currentValue != SwipeToDismissBoxValue.Settled
                                                )

                                                if (isSwiping && direction == SwipeToDismissBoxValue.EndToStart) {
                                                    // Right-to-Left: Delete Action
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(com.zenvora.app.core.designsystem.theme.ShapeCard)
                                                            .background(Color(0xFFEF4444))
                                                            .padding(horizontal = 20.dp),
                                                        contentAlignment = Alignment.CenterEnd
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "Delete",
                                                                color = Color.White,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.sp
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = "Delete document",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                } else if (isSwiping && direction == SwipeToDismissBoxValue.StartToEnd) {
                                                    // Left-to-Right: Move Action
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(com.zenvora.app.core.designsystem.theme.ShapeCard)
                                                            .background(RoyalBlue)
                                                            .padding(horizontal = 20.dp),
                                                        contentAlignment = Alignment.CenterStart
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.DriveFileMove,
                                                                contentDescription = "Move document",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                            Text(
                                                                text = "Move",
                                                                color = Color.White,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.sp
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    // Stationary: Transparent background eliminates red corner artifacts
                                                    Box(modifier = Modifier.fillMaxSize().background(Color.Transparent))
                                                }
                                            },
                                            content = {
                                                RefinedDocumentCard(
                                                    document = document,
                                                    categoryName = category?.name ?: document.categoryId,
                                                    categoryColor = getCategoryAccentColor(document.categoryId),
                                                    isSelectionMode = false,
                                                    isSelected = false,
                                                    onCardClick = { onNavigateToDetail(document.id) },
                                                    onLongClick = { viewModel.enterSelectionMode(document.id) },
                                                    onToggleSelection = { viewModel.toggleSelection(document.id) },
                                                    onFavoriteClick = { viewModel.toggleFavorite(document.id, document.isFavorite) },
                                                    onOpenClick = {
                                                        if (isPdf && onOpenPdfViewer != null) {
                                                            onOpenPdfViewer(document.id)
                                                        } else {
                                                            DocumentShareManager.openDocumentWithFallback(
                                                                context = context,
                                                                uriString = document.uriString,
                                                                mimeType = document.mimeType,
                                                                displayName = document.displayName,
                                                                onInAppPreviewFallback = {
                                                                    if (isPdf && onOpenPdfViewer != null) onOpenPdfViewer(document.id)
                                                                }
                                                            )
                                                        }
                                                    },
                                                    onPreviewPdfClick = {
                                            if (onOpenPdfViewer != null) {
                                                onOpenPdfViewer(document.id)
                                            } else {
                                                DocumentShareManager.openDocumentWithFallback(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    mimeType = document.mimeType,
                                                    displayName = document.displayName
                                                )
                                            }
                                        },
                                        onSendEmailClick = {
                                            DocumentActionHelper.sendEmail(
                                                context = context,
                                                uriString = document.uriString,
                                                mimeType = document.mimeType,
                                                displayName = document.displayName
                                            )
                                        },
                                        onPrintClick = {
                                            DocumentActionHelper.printDocument(
                                                context = context,
                                                uriString = document.uriString,
                                                displayName = document.displayName
                                            )
                                        },
                                        onSaveToGalleryClick = {
                                            scope.launch {
                                                DocumentActionHelper.saveToGallery(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    displayName = document.displayName
                                                )
                                            }
                                        },
                                        onSaveToStorageClick = {
                                            scope.launch {
                                                DocumentActionHelper.saveToStorage(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    displayName = document.displayName,
                                                    mimeType = document.mimeType
                                                )
                                            }
                                        },
                                        onResizeClick = {
                                            docToResize = document
                                        },
                                        onShareClick = {
                                            docToShareFormat = document
                                        },
                                        onConvertClick = {
                                            docToConvert = document
                                        },
                                                    onRenameClick = {
                                                        docToRename = document
                                                        renameInput = document.displayName
                                                    },
                                                    onDeleteClick = {
                                                        docToDelete = document
                                                    },
                                                    onMoveToFolderClick = {
                                                        docsToMove = listOf(document.id)
                                                        showMoveToFolderDialog = true
                                                    },
                                                    onHideClick = {
                                                        viewModel.hideDocument(document)
                                                        Toast.makeText(context, "Hidden in Private Vault", Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        )
                                    } else {
                                        RefinedDocumentCard(
                                            document = document,
                                            categoryName = category?.name ?: document.categoryId,
                                            categoryColor = getCategoryAccentColor(document.categoryId),
                                            isSelectionMode = true,
                                            isSelected = isSelected,
                                            onCardClick = { viewModel.toggleSelection(document.id) },
                                            onLongClick = { viewModel.toggleSelection(document.id) },
                                            onToggleSelection = { viewModel.toggleSelection(document.id) },
                                            onFavoriteClick = { viewModel.toggleFavorite(document.id, document.isFavorite) },
                                            onOpenClick = {},
                                            onPreviewPdfClick = {
                                            if (onOpenPdfViewer != null) {
                                                onOpenPdfViewer(document.id)
                                            } else {
                                                DocumentShareManager.openDocumentWithFallback(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    mimeType = document.mimeType,
                                                    displayName = document.displayName
                                                )
                                            }
                                        },
                                        onSendEmailClick = {
                                            DocumentActionHelper.sendEmail(
                                                context = context,
                                                uriString = document.uriString,
                                                mimeType = document.mimeType,
                                                displayName = document.displayName
                                            )
                                        },
                                        onPrintClick = {
                                            DocumentActionHelper.printDocument(
                                                context = context,
                                                uriString = document.uriString,
                                                displayName = document.displayName
                                            )
                                        },
                                        onSaveToGalleryClick = {
                                            scope.launch {
                                                DocumentActionHelper.saveToGallery(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    displayName = document.displayName
                                                )
                                            }
                                        },
                                        onSaveToStorageClick = {
                                            scope.launch {
                                                DocumentActionHelper.saveToStorage(
                                                    context = context,
                                                    uriString = document.uriString,
                                                    displayName = document.displayName,
                                                    mimeType = document.mimeType
                                                )
                                            }
                                        },
                                        onResizeClick = {
                                            docToResize = document
                                        },
                                        onShareClick = {},
                                            onRenameClick = {},
                                            onDeleteClick = {}
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }



        // Snackbar Host for import, duplicate & deletion feedback
        // Snackbar Host lifted above BottomBar & Banner dock for clear visibility
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 120.dp)
        )
        // Smart Auto-Rename Dialog with AI Suggestion
        if (docToRename != null) {
            SmartRenameDialog(
                document = docToRename!!,
                onDismissRequest = { docToRename = null },
                onConfirmRename = { newName ->
                    viewModel.renameDocument(docToRename!!.id, newName)
                }
            )
        }

        // Single Document Delete Dialog
        if (docToDelete != null) {
            AlertDialog(
                onDismissRequest = { if (!state.isDeleting) docToDelete = null },
                title = { Text("Delete Document?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to remove \"${docToDelete!!.displayName}\" from your Zenvora library? Original files on your device will remain intact.",
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = !state.isDeleting,
                        onClick = {
                            val target = docToDelete
                            if (target != null) {
                                viewModel.deleteDocument(target.id)
                            }
                            docToDelete = null
                        }
                    ) {
                        if (state.isDeleting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFFEF4444))
                        } else {
                            Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !state.isDeleting,
                        onClick = { docToDelete = null }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Bulk Delete Dialog
        if (showBulkDeleteDialog) {
            val count = state.selectedDocumentIds.size
            AlertDialog(
                onDismissRequest = { if (!state.isDeleting) showBulkDeleteDialog = false },
                title = { Text("Delete Selected Documents?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to remove the selected $count ${if (count == 1) "document" else "documents"} from your Zenvora library? Original files on your device will remain intact.",
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = !state.isDeleting && count > 0,
                        onClick = {
                            viewModel.deleteSelectedDocuments()
                            showBulkDeleteDialog = false
                        }
                    ) {
                        if (state.isDeleting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFFEF4444))
                        } else {
                            Text("Delete All", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !state.isDeleting,
                        onClick = { showBulkDeleteDialog = false }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Create Folder Dialog
        if (showCreateFolderDialog) {
            var newFolderName by remember { mutableStateOf("") }
            var selectedColor by remember { mutableStateOf("#2563EB") }
            val colorOptions = listOf("#2563EB", "#059669", "#D97706", "#DC2626", "#7C3AED", "#0284C7", "#E11D48")

            AlertDialog(
                onDismissRequest = {
                    showCreateFolderDialog = false
                    newFolderCoverUri = null
                },
                title = {
                    Text(
                        if (state.selectedFolderId != null) "Create Subfolder" else "Create New Folder",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Create a custom logical folder to organize documents. Documents stay safe in your library and on your device.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text("Folder Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Cover Photo Picker Button & Preview
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable {
                                    folderToPickCoverFor = null
                                    folderCoverPickerLauncher.launch(
                                        androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (newFolderCoverUri != null) {
                                AsyncImage(
                                    model = newFolderCoverUri,
                                    contentDescription = "Cover preview",
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                Text(
                                    text = "Cover photo selected",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = RoyalBlue,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "Add cover photo (optional)",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(
                            "Accent color:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            colorOptions.forEach { hex ->
                                val color = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { RoyalBlue }
                                val isSelectedColor = selectedColor == hex
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .clickable { selectedColor = hex }
                                        .then(
                                            if (isSelectedColor) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelectedColor) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = newFolderName.isNotBlank(),
                        onClick = {
                            viewModel.createFolder(
                                context = context,
                                name = newFolderName,
                                colorHex = selectedColor,
                                parentFolderId = state.selectedFolderId,
                                coverUri = newFolderCoverUri
                            )
                            showCreateFolderDialog = false
                            newFolderCoverUri = null
                            AdMobInterstitialManager.showInterstitialAd(context, contextTag = "folder_created")
                        }
                    ) {
                        Text("Create", color = RoyalBlue, fontWeight = FontWeight.Bold)
                    }

                },
                dismissButton = {
                    TextButton(onClick = {
                        showCreateFolderDialog = false
                        newFolderCoverUri = null
                    }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Rename Folder Dialog
        if (folderToRename != null) {
            var updatedName by remember(folderToRename) { mutableStateOf(folderToRename!!.name) }
            AlertDialog(
                onDismissRequest = { folderToRename = null },
                title = { Text("Rename Folder", fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = updatedName,
                        onValueChange = { updatedName = it },
                        label = { Text("Folder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = updatedName.isNotBlank(),
                        onClick = {
                            folderToRename?.let { viewModel.renameFolder(it.id, updatedName) }
                            folderToRename = null
                        }
                    ) {
                        Text("Rename", color = RoyalBlue, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { folderToRename = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Single Folder Dialog
        if (folderToDelete != null) {
            AlertDialog(
                onDismissRequest = { folderToDelete = null },
                title = { Text("Delete Folder?", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Are you sure you want to delete folder \"${folderToDelete!!.name}\"?",
                            fontSize = 14.sp
                        )
                        Text(
                            "Choose what to do with the documents inside:",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TextButton(
                            onClick = {
                                folderToDelete?.let { viewModel.deleteFolder(it.id, it.name, preserveDocumentsToUnfiled = true) }
                                folderToDelete = null
                            }
                        ) {
                            Text("Keep Documents (Move to Unfiled)", color = RoyalBlue, fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = {
                                folderToDelete?.let { viewModel.deleteFolder(it.id, it.name, preserveDocumentsToUnfiled = false) }
                                folderToDelete = null
                            }
                        ) {
                            Text("Delete Folder & All Documents", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = { folderToDelete = null }
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            )
        }

        // Delete Bulk Folders Dialog
        if (showBulkFolderDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showBulkFolderDeleteDialog = false },
                title = { Text("Delete ${state.selectedFolderIds.size} Folders?", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Are you sure you want to delete ${state.selectedFolderIds.size} selected folders?",
                            fontSize = 14.sp
                        )
                        Text(
                            "Choose how you want to handle documents inside these folders:",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TextButton(
                            onClick = {
                                viewModel.deleteSelectedFolders(preserveDocumentsToUnfiled = true)
                                showBulkFolderDeleteDialog = false
                            }
                        ) {
                            Text("Keep Documents (Move to Unfiled)", color = RoyalBlue, fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = {
                                viewModel.deleteSelectedFolders(preserveDocumentsToUnfiled = false)
                                showBulkFolderDeleteDialog = false
                            }
                        ) {
                            Text("Delete Folders & Documents", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = { showBulkFolderDeleteDialog = false }
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            )
        }

        // Move Documents to Folder Dialog (Hierarchical Drill-Down Picker)
        if (showMoveToFolderDialog) {
            HierarchicalFolderPickerDialog(
                title = "Move to Folder",
                subtitle = "Select destination folder for ${if (docsToMove.size == 1) "this document" else "${docsToMove.size} documents"}:",
                folders = state.folders,
                onDismissRequest = {
                    showMoveToFolderDialog = false
                    docsToMove = emptyList()
                },
                onSelectDestination = { targetFolderId, targetFolderName ->
                    viewModel.moveDocumentsToFolder(docsToMove, targetFolderId, targetFolderName)
                    showMoveToFolderDialog = false
                    docsToMove = emptyList()
                    AdMobInterstitialManager.showInterstitialAd(context, contextTag = "documents_moved")
                }
            )
        }

        // Move Multiple Folders Dialog (Hierarchical Drill-Down Picker with Cycle Prevention)
        if (showMoveFoldersDialog) {
            HierarchicalFolderPickerDialog(
                title = "Move Folders",
                subtitle = "Select destination folder for ${state.selectedFolderIds.size} selected folder(s):",
                folders = state.folders,
                excludedFolderIds = state.selectedFolderIds,
                onDismissRequest = { showMoveFoldersDialog = false },
                onSelectDestination = { targetParentFolderId, targetParentFolderName ->
                    viewModel.moveSelectedFoldersToParent(targetParentFolderId, targetParentFolderName)
                    showMoveFoldersDialog = false
                    AdMobInterstitialManager.showInterstitialAd(context, contextTag = "folders_moved")
                }
            )
        }

        // Move Single Folder Dialog (Hierarchical Drill-Down Picker with Cycle Prevention)
        if (folderToMove != null) {
            HierarchicalFolderPickerDialog(
                title = "Move Folder",
                subtitle = "Select destination folder for \"${folderToMove!!.name}\":",
                folders = state.folders,
                excludedFolderIds = setOf(folderToMove!!.id),
                onDismissRequest = { folderToMove = null },
                onSelectDestination = { targetParentFolderId, targetParentFolderName ->
                    val target = folderToMove
                    if (target != null) {
                        viewModel.moveSingleFolderToParent(target.id, targetParentFolderId, targetParentFolderName)
                    }
                    folderToMove = null
                    AdMobInterstitialManager.showInterstitialAd(context, contextTag = "folders_moved")
                }
            )
        }

        // Zen AI Conversational Document Assistant
        if (showZenAiSheet) {
            ZenAiChatSheet(
                onDismissRequest = { showZenAiSheet = false },
                onOpenDocument = { doc ->
                    showZenAiSheet = false
                    if (doc.mimeType == "application/pdf" || doc.displayName.endsWith(".pdf", ignoreCase = true)) {
                        if (onOpenPdfViewer != null) {
                            onOpenPdfViewer(doc.id)
                        } else {
                            onNavigateToDetail(doc.id)
                        }
                    } else {
                        onNavigateToDetail(doc.id)
                    }
                }
            )
        }
        // Multi-Document Selection Mode Bottom Action Bar (Screenshot 1: Delete, Move, Copy, Collage, Share, More)
        if (state.isSelectionMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectionBottomBarItem(
                        icon = Icons.Default.Delete,
                        label = "Delete",
                        tint = Color(0xFFEF4444),
                        onClick = { showBulkDeleteDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    SelectionBottomBarItem(
                        icon = Icons.Default.DriveFileMove,
                        label = "Move",
                        tint = RoyalBlue,
                        onClick = {
                            docsToMove = state.selectedDocumentIds.toList()
                            showMoveToFolderDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SelectionBottomBarItem(
                        icon = Icons.Default.ContentCopy,
                        label = "Copy",
                        tint = RoyalBlue,
                        onClick = { viewModel.duplicateSelectedDocuments(context) },
                        modifier = Modifier.weight(1f)
                    )
                    SelectionBottomBarItem(
                        icon = Icons.Default.GridView,
                        label = "Collage",
                        tint = RoyalBlue,
                        onClick = { showCollageEditor = true },
                        modifier = Modifier.weight(1f)
                    )
                    SelectionBottomBarItem(
                        icon = Icons.Default.Share,
                        label = "Share",
                        tint = RoyalBlue,
                        onClick = { showShareExportSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        SelectionBottomBarItem(
                            icon = Icons.Default.MoreHoriz,
                            label = "More",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showMoreSelectionMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = showMoreSelectionMenu,
                            onDismissRequest = { showMoreSelectionMenu = false }
                        ) {
                            val allSelected = state.documents.isNotEmpty() && state.selectedDocumentIds.size == state.documents.size
                            DropdownMenuItem(
                                text = { Text(if (allSelected) "Deselect All" else "Select All") },
                                onClick = {
                                    showMoreSelectionMenu = false
                                    if (allSelected) viewModel.clearSelection() else viewModel.selectAll(state.documents.map { it.id })
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Remove from Folder") },
                                onClick = {
                                    showMoreSelectionMenu = false
                                    viewModel.moveDocumentsToFolder(state.selectedDocumentIds.toList(), null)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Dedicated Collage / Markup Editor Sheet
        if (showCollageEditor) {
            val selectedDocs = state.documents.filter { it.id in state.selectedDocumentIds }
            CollageEditorSheet(
                documents = selectedDocs,
                onDismiss = { showCollageEditor = false },
                onSaveSuccess = { file, mimeType ->
                    viewModel.registerNewDocument(file, mimeType, file.name)
                    showCollageEditor = false
                    viewModel.clearSelection()
                }
            )
        }

        // Dedicated Share & Export Sheet
        if (showShareExportSheet) {
            val selectedDocs = state.documents.filter { it.id in state.selectedDocumentIds }
            ShareExportSheet(
                documents = selectedDocs,
                onDismiss = { showShareExportSheet = false }
            )
        }

        // Dedicated Document Resize / Target Size Compressor Sheet
            if (docToShareFormat != null) {
        ShareFormatDialog(
            document = docToShareFormat!!,
            onDismiss = { docToShareFormat = null },
            onSelectFormat = { format ->
                val doc = docToShareFormat ?: return@ShareFormatDialog
                docToShareFormat = null
                scope.launch {
                    val file = DocumentFormatConverter.prepareShareFile(context, doc, format)
                    if (file != null) {
                        DocumentShareManager.shareDocument(
                            context = context,
                            uriString = file.absolutePath,
                            mimeType = format.mimeType,
                            displayName = file.name
                        )
                    } else {
                        Toast.makeText(context, "Could not prepare file for sharing", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    if (docToConvert != null) {
        val fbUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        val isGuest = fbUser == null || fbUser.isAnonymous
        if (isGuest) {
            com.zenvora.app.presentation.auth.QuickLoginDialog(
                title = "Unlock Document Converter",
                subtitle = "Sign in free with Google or Phone to convert documents between PDF, JPG, and PNG.",
                onSignInClick = {
                    docToConvert = null
                    context.startActivity(android.content.Intent(context, com.zenvora.app.MainActivity::class.java).apply {
                        flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("NAVIGATE_TO", "sign_in")
                    })
                },
                onDismissRequest = { docToConvert = null }
            )
        } else {
        ConvertToDialog(
            document = docToConvert!!,
            onDismiss = { docToConvert = null },
            onSelectFormat = { format ->
                val doc = docToConvert ?: return@ConvertToDialog
                docToConvert = null
                scope.launch {
                    Toast.makeText(context, "Converting document to ${format.extension.uppercase()}...", Toast.LENGTH_SHORT).show()
                    val result = DocumentFormatConverter.convertAndSaveInSameFolder(
                        context = context,
                        document = doc,
                        targetFormat = format,
                        documentImporter = viewModel.documentImporterInstance
                    )
                    when (result) {
                        is com.zenvora.app.data.local.storage.ImportResult.Success -> {
                            Toast.makeText(context, "✓ Converted and saved in same folder!", Toast.LENGTH_LONG).show()
                        }
                        is com.zenvora.app.data.local.storage.ImportResult.Error -> {
                            Toast.makeText(context, "Conversion failed: ${result.message}", Toast.LENGTH_LONG).show()
                        }
                        else -> {}
                    }
                }
            }
        )
        }
    }

    if (docToResize != null) {
            val fbUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            val isGuest = fbUser == null || fbUser.isAnonymous
            if (isGuest) {
                com.zenvora.app.presentation.auth.QuickLoginDialog(
                    title = "Unlock Target Compressor",
                    subtitle = "Sign in free with Google or Phone to compress & resize documents to exact KB limits.",
                    onSignInClick = {
                        docToResize = null
                        context.startActivity(android.content.Intent(context, com.zenvora.app.MainActivity::class.java).apply {
                            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra("NAVIGATE_TO", "sign_in")
                        })
                    },
                    onDismissRequest = { docToResize = null }
                )
            } else {
            val targetDoc = docToResize!!
            val resolvedFile = remember(targetDoc.id) {
                DocumentActionHelper.resolveLocalFile(context, targetDoc.uriString, targetDoc.displayName)
            }
            if (resolvedFile != null && resolvedFile.exists()) {
                DocumentResizeBottomSheet(
                    file = resolvedFile,
                    displayName = targetDoc.displayName,
                    onDismissRequest = { docToResize = null },
                    onSaveToLibrary = { compressedFile ->
                        viewModel.registerNewDocument(compressedFile, targetDoc.mimeType, compressedFile.name)
                        docToResize = null
                    }
                )
            } else {
                Toast.makeText(context, "Cannot read file for resizing", Toast.LENGTH_SHORT).show()
                docToResize = null
            }
            }
        }
    }
}
}

@Composable
private fun SelectionBottomBarItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderCard(
    folderWithCount: FolderWithCount,
    onClick: () -> Unit,
    onRenameClick: () -> Unit,
    onMoveClick: () -> Unit = {},
    onDeleteClick: () -> Unit,
    onPickCoverClick: () -> Unit = {},
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val colors = com.zenvora.app.core.designsystem.theme.ZenvoraTheme.colors
    val folderColor = try {
        Color(android.graphics.Color.parseColor(folderWithCount.colorHex))
    } catch (e: Exception) {
        RoyalBlue
    }

    ZenvoraCard(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isSelected) Modifier.border(2.dp, RoyalBlue, com.zenvora.app.core.designsystem.theme.ShapeCard)
                else Modifier
            )
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) onToggleSelect() else onClick()
                },
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FolderThumbnailView(
                folderName = folderWithCount.name,
                colorHex = folderWithCount.colorHex,
                coverUri = folderWithCount.coverUri,
                size = 42.dp,
                shape = RoundedCornerShape(10.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folderWithCount.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val docText = if (folderWithCount.documentCount == 1) "1 document" else "${folderWithCount.documentCount} documents"
                val subtitleText = if (folderWithCount.subfolderCount > 0) {
                    "$docText • ${folderWithCount.subfolderCount} subfolders"
                } else {
                    docText
                }
                Text(
                    text = subtitleText,
                    fontSize = 11.5.sp,
                    color = colors.textSecondary
                )
            }

            if (isSelectionMode) {
                IconButton(
                    onClick = onToggleSelect,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = if (isSelected) "Selected" else "Not selected",
                        tint = if (isSelected) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Folder options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Rename", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showMenu = false
                                onRenameClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Move Folder", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showMenu = false
                                onMoveClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Set Cover Photo", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showMenu = false
                                onPickCoverClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Folder", fontSize = 13.sp, color = Color(0xFFEF4444)) },
                            leadingIcon = {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showMenu = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentTabButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RefinedDocumentCard(
    document: DocumentEntity,
    categoryName: String,
    categoryColor: Color,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onCardClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleSelection: () -> Unit = {},
    onFavoriteClick: () -> Unit,
    onOpenClick: () -> Unit,
    onPreviewPdfClick: (() -> Unit)? = null,
    onSendEmailClick: (() -> Unit)? = null,
    onPrintClick: (() -> Unit)? = null,
    onSaveToGalleryClick: (() -> Unit)? = null,
    onSaveToStorageClick: (() -> Unit)? = null,
    onResizeClick: (() -> Unit)? = null,
    onShareClick: () -> Unit,
    onConvertClick: (() -> Unit)? = null,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onMoveToFolderClick: (() -> Unit)? = null,
    onHideClick: (() -> Unit)? = null
) {
    var showMenu by remember { mutableStateOf(false) }
    val isPdf = document.mimeType == "application/pdf" || document.displayName.endsWith(".pdf", ignoreCase = true)
    val colors = ZenvoraTheme.colors

    ZenvoraCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, RoyalBlue, RoundedCornerShape(16.dp))
                } else Modifier
            )
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) {
                        onToggleSelection()
                    } else {
                        onCardClick()
                    }
                },
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Real Document Thumbnail Preview
            DocumentThumbnailView(
                document = document,
                width = 38.dp,
                height = 44.dp
            )

            // Title and Star or Selection Indicator
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = document.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    if (isSelectionMode) {
                        IconButton(
                            onClick = onToggleSelection,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                contentDescription = if (isSelected) "Selected" else "Not selected",
                                tint = if (isSelected) RoyalBlue else colors.textSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onFavoriteClick,
                                modifier = Modifier.size(34.dp)
                            ) {
                                val starScale by animateFloatAsState(
                                    targetValue = if (document.isFavorite) 1.2f else 1f,
                                    label = "star_scale"
                                )
                                Icon(
                                    imageVector = if (document.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (document.isFavorite) Color(0xFFF59E0B) else colors.textSecondary.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .size(19.dp)
                                        .scale(starScale)
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More actions",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("PDF Preview", fontSize = 13.sp) },
                                        leadingIcon = {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMenu = false
                                            if (onPreviewPdfClick != null) onPreviewPdfClick() else onOpenClick()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share", fontSize = 13.sp) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMenu = false
                                            onShareClick()
                                        }
                                    )

                                    if (onPrintClick != null) {
                                        DropdownMenuItem(
                                            text = { Text("Print", fontSize = 13.sp) },
                                            leadingIcon = {
                                                Icon(Icons.Default.Print, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showMenu = false
                                                onPrintClick()
                                            }
                                        )
                                    }
                                    if (onSaveToGalleryClick != null) {
                                        DropdownMenuItem(
                                            text = { Text("Save to Gallery", fontSize = 13.sp) },
                                            leadingIcon = {
                                                Icon(Icons.Default.Image, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showMenu = false
                                                onSaveToGalleryClick()
                                            }
                                        )
                                    }
                                    if (onSaveToStorageClick != null) {
                                        DropdownMenuItem(
                                            text = { Text("Save to storage", fontSize = 13.sp) },
                                            leadingIcon = {
                                                Icon(Icons.Default.Download, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showMenu = false
                                                onSaveToStorageClick()
                                            }
                                        )
                                    }
                                    if (onResizeClick != null) {
                                        DropdownMenuItem(
                                            text = { Text("Resize / Compress", fontSize = 13.sp) },
                                            leadingIcon = {
                                                Icon(Icons.Default.AspectRatio, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showMenu = false
                                                onResizeClick()
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Rename", fontSize = 13.sp) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMenu = false
                                            onRenameClick()
                                        }
                                    )
                                    if (onMoveToFolderClick != null) {
                                        DropdownMenuItem(
                                            text = { Text("Move to Folder", fontSize = 13.sp) },
                                            leadingIcon = {
                                                Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showMenu = false
                                                onMoveToFolderClick()
                                            }
                                        )
                                    }
                                    if (onHideClick != null) {
                                        DropdownMenuItem(
                                            text = { Text("Hide in Private Vault", fontSize = 13.sp) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Lock,
                                                    contentDescription = null,
                                                    tint = RoyalBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                onHideClick()
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Delete", fontSize = 13.sp, color = Color(0xFFEF4444)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMenu = false
                                            onDeleteClick()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                val categoryColor = getCategoryAccentColor(document.categoryId)
                val categoryName = document.categoryId.replaceFirstChar { it.uppercase() }

                Spacer(modifier = Modifier.height(2.dp))

                // Metadata Row (Category pill + Single-line Date • Size without wrapping)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(categoryColor.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = categoryName,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = categoryColor,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${Formatters.formatShortTimestamp(document.createdAt)} • ${Formatters.formatFileSize(document.sizeBytes)}",
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridDocumentItem(
    document: DocumentEntity,
    categoryName: String,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPdf = document.mimeType == "application/pdf" || document.displayName.endsWith(".pdf", ignoreCase = true)
    val colors = ZenvoraTheme.colors

    ZenvoraCard(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, RoyalBlue, RoundedCornerShape(12.dp))
                } else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                DocumentThumbnailView(
                    document = document,
                    width = 180.dp,
                    height = 100.dp,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxSize()
                )

                if (isSelectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = if (isSelected) "Selected" else "Not selected",
                        tint = if (isSelected) RoyalBlue else colors.textSecondary.copy(alpha = 0.5f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(20.dp)
                    )
                } else {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (document.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (document.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = document.displayName,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = categoryName,
                    fontSize = 11.sp,
                    color = RoyalBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formatters.formatFileSize(document.sizeBytes),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HierarchicalFolderPickerDialog(
    title: String,
    subtitle: String,
    folders: List<FolderWithCount>,
    excludedFolderIds: Set<String> = emptySet(),
    onDismissRequest: () -> Unit,
    onSelectDestination: (folderId: String?, folderName: String?) -> Unit
) {
    var currentParentId by remember { mutableStateOf<String?>(null) }

    // Compute cycle-prevented set of excluded folder IDs (selected folders + all their descendants)
    val invalidFolderIds = remember(folders, excludedFolderIds) {
        if (excludedFolderIds.isEmpty()) return@remember emptySet<String>()
        val result = excludedFolderIds.toMutableSet()
        var added = true
        while (added) {
            added = false
            for (f in folders) {
                if (f.parentFolderId != null && result.contains(f.parentFolderId) && !result.contains(f.id)) {
                    result.add(f.id)
                    added = true
                }
            }
        }
        result
    }

    val currentParentFolder = remember(folders, currentParentId) {
        currentParentId?.let { id -> folders.find { it.id == id } }
    }

    // Visible subfolders under currentParentId that are not in invalidFolderIds
    val visibleFolders = remember(folders, currentParentId, invalidFolderIds) {
        folders.filter { f ->
            f.parentFolderId == currentParentId && !invalidFolderIds.contains(f.id)
        }
    }

    // Compute breadcrumb chain from root to current parent
    val breadcrumbTrail = remember(folders, currentParentId) {
        val trail = mutableListOf<FolderWithCount>()
        var curr = currentParentFolder
        while (curr != null) {
            trail.add(0, curr)
            val pId = curr.parentFolderId
            curr = pId?.let { pid -> folders.find { it.id == pid } }
        }
        trail
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Breadcrumb & Back bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentParentId != null) {
                        IconButton(
                            onClick = {
                                currentParentId = currentParentFolder?.parentFolderId
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Text(
                        text = if (breadcrumbTrail.isEmpty()) "Home (Root)" else "Home (Root) > " + breadcrumbTrail.joinToString(" > ") { it.name },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Quick return to Home (Root) level when drilled down
                if (currentParentId != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                currentParentId = null
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Home (Root)",
                            tint = RoyalBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Home (Root)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RoyalBlue
                            )
                            Text(
                                text = "Move outside parent to top level",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                }

                // List of subfolders at this level
                if (visibleFolders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (currentParentId == null) "No folders created yet" else "No subfolders in this folder",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(visibleFolders, key = { it.id }) { folder ->
                            val fColor = try {
                                Color(android.graphics.Color.parseColor(folder.colorHex))
                            } catch (_: Exception) {
                                RoyalBlue
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        currentParentId = folder.id
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = FolderThumbnailHelper.resolveDefaultFolderIcon(folder.name),
                                    contentDescription = null,
                                    tint = fColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val countInfo = if (folder.subfolderCount > 0) {
                                        "${folder.documentCount} docs • ${folder.subfolderCount} subfolders"
                                    } else {
                                        "${folder.documentCount} docs"
                                    }
                                    Text(
                                        text = countInfo,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open folder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val destName = if (currentParentId == null) "Home (Root)" else (currentParentFolder?.name ?: "Folder")
                    onSelectDestination(currentParentId, destName)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalBlue,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Move Here", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}

