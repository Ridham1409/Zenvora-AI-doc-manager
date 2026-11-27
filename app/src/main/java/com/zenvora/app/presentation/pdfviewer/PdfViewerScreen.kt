package com.zenvora.app.presentation.pdfviewer

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.draw.clipToBounds

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.zenvora.app.R
import com.zenvora.app.presentation.ai.ZenAiChatSheet
import com.zenvora.app.presentation.auth.QuickLoginDialog
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import android.graphics.BitmapFactory
import android.graphics.Matrix
import coil3.compose.AsyncImage
import com.zenvora.app.core.util.DocumentScanProcessor
import com.zenvora.app.core.util.ScanCropPreset
import com.zenvora.app.core.util.ScanFilterMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.component.EmptyState
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.theme.DocAccentPdf
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.util.DocumentShareManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    onNavigateBack: () -> Unit,
    onOpenPdfEditor: (String) -> Unit = {},
    documentId: String? = null,
    modifier: Modifier = Modifier,
    viewModel: PdfViewerViewModel = hiltViewModel()
) {
    androidx.compose.runtime.LaunchedEffect(documentId) {
        documentId?.let { viewModel.loadDocumentWithId(it) }
    }

    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }

    // SAF Document Export Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destinationUri: Uri? ->
        destinationUri?.let { dest ->
            viewModel.exportCurrentDocumentToSaf(context, dest)
        }
    }

    // SAF Document Relink Launcher (for missing or revoked storage URIs)
    val relinkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { newUri: Uri? ->
        newUri?.let { uri ->
            viewModel.relinkDocument(context, uri)
        }
    }

    LaunchedEffect(state.document) {
        if (state.document != null) {
            viewModel.initializeRenderer(context)
        }
    }

    LaunchedEffect(state.operationSuccessMessage) {
        state.operationSuccessMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearSuccessMessage()
        }
    }

    val listState = rememberLazyListState()

    // Observe visible page index
    val visiblePageIndex by remember {
        derivedStateOf {
            val firstVisible = listState.firstVisibleItemIndex
            (firstVisible + 1).coerceAtMost(state.pageCount.coerceAtLeast(1))
        }
    }

    LaunchedEffect(visiblePageIndex) {
        viewModel.onPageVisible(visiblePageIndex)
    }

    // OCR Text Sheet State
    var showOcrSheet by remember { mutableStateOf(false) }

    // Password Prompt State
    var enteredPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Signature, Stamp & Watermark Dialog States
    var showSignatureDialog by remember { mutableStateOf(false) }
    var showSignaturePlacementDialog by remember { mutableStateOf(false) }
    var pendingSignatureBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showStampDialog by remember { mutableStateOf(false) }
    var showWatermarkDialog by remember { mutableStateOf(false) }

    // In-Document Search State
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showZenAiSheet by remember { mutableStateOf(false) }
    var showQuickLoginDialog by remember { mutableStateOf(false) }
    // Automatic background on-device OCR: ensures document text is ready when opening Zen AI Chat
    LaunchedEffect(state.document?.id) {
        val doc = state.document
        if (doc != null && doc.extractedText.isNullOrBlank() && !state.isExtractingOcr) {
            viewModel.extractOcr(context)
        }
    }
    var isTextSelectMode by remember { mutableStateOf(false) }
    var selectedPageForText by remember { mutableStateOf<Int?>(null) }
    var showFullDocumentTextSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showToolsBar by remember { mutableStateOf(false) }

    ZenvoraBackground {
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top App Bar
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = state.document?.displayName ?: "PDF Viewer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (state.pageCount > 0) {
                                Text(
                                    text = "Page $visiblePageIndex of ${state.pageCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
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
                        state.document?.let { doc ->
                            // 1. Sleek "Xpeartz AI" Action Button (Clean transparent background with crisp logo)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val fbUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                                        val isGuest = fbUser == null || fbUser.isAnonymous
                                        if (isGuest) {
                                            showQuickLoginDialog = true
                                        } else {
                                            if (doc.extractedText.isNullOrBlank()) {
                                                viewModel.extractOcr(context)
                                            }
                                            showZenAiSheet = true
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_expert_ai_logo),
                                    contentDescription = "Zen AI",
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Zen AI",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryAccent
                                )
                            }

                            // 2. Proportional Compact Edit PDF Button
                            IconButton(
                                onClick = {
                                    showToolsBar = !showToolsBar
                                    onOpenPdfEditor(doc.id)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit PDF",
                                    tint = if (showToolsBar) PrimaryAccent else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            // 3. Share Button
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
                                    contentDescription = "Share PDF",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            // 4. More Options Dropdown Menu
                            Box {
                                IconButton(onClick = { showMoreMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More Options",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (showToolsBar) "Hide Quick Tools Bar" else "Show Quick Tools Bar") },
                                        leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            showToolsBar = !showToolsBar
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Search in Document") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            showSearchBar = !showSearchBar
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Export to Device") },
                                        leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            exportLauncher.launch(doc.displayName)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (doc.isFavorite) "Remove from Favorites" else "Add to Favorites") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (doc.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                                                contentDescription = null,
                                                tint = if (doc.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onBackground
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            viewModel.toggleFavorite()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Extract / Copy Page Text") },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = PrimaryAccent) },
                                        onClick = {
                                            showMoreMenu = false
                                            selectedPageForText = (visiblePageIndex - 1).coerceAtLeast(0)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("View Extracted Text (OCR)") },
                                        leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            if (doc.extractedText.isNullOrBlank()) {
                                                viewModel.extractOcr(context)
                                            }
                                            showOcrSheet = true
                                        }
                                    )
                                    if (state.pageCount > 0) {
                                        DropdownMenuItem(
                                            text = { Text("Convert PDF to Images") },
                                            leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
                                            onClick = {
                                                showMoreMenu = false
                                                viewModel.convertToImages(context)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    )
                )

                // In-Document Search Panel
                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search text in document...") },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = PrimaryAccent)
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear")
                                            }
                                        }
                                        IconButton(onClick = {
                                            showSearchBar = false
                                            searchQuery = ""
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = "Close search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Search Results Summary
                            val docText = state.document?.extractedText
                            if (searchQuery.isNotBlank()) {
                                if (!docText.isNullOrBlank()) {
                                    val lines = docText.lines().filter { it.contains(searchQuery, ignoreCase = true) }
                                    Text(
                                        text = if (lines.isEmpty()) "No matches found" else "${lines.size} match(es) found",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (lines.isEmpty()) MaterialTheme.colorScheme.error else PrimaryAccent,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                    if (lines.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 140.dp)
                                                .verticalScroll(rememberScrollState())
                                                .padding(top = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            lines.take(5).forEach { matchLine ->
                                                Text(
                                                    text = "• ${matchLine.trim()}",
                                                    fontSize = 12.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (lines.size > 5) {
                                                Text(
                                                    text = "+ ${lines.size - 5} more matches",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "OCR text not extracted yet",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        TextButton(
                                            onClick = { viewModel.extractOcr(context) },
                                            enabled = !state.isExtractingOcr
                                        ) {
                                            if (state.isExtractingOcr) {
                                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                                            } else {
                                                Text("Extract OCR", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Main PDF Content
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    when {
                        state.isLoading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(
                                        color = DocAccentPdf,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Rendering PDF pages...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        state.errorMessage != null && !state.needsPassword -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = PrimaryAccent,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Loading document...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    TextButton(
                                        onClick = { relinkLauncher.launch(arrayOf("application/pdf")) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Tap to reload or choose file")
                                    }
                                }
                            }
                        }

                        state.pageCount > 0 -> {
                            var docScale by remember { mutableFloatStateOf(1f) }
                            var docOffsetX by remember { mutableFloatStateOf(0f) }
                            var docOffsetY by remember { mutableFloatStateOf(0f) }
                            var pivotX by remember { mutableFloatStateOf(0.5f) }
                            var pivotY by remember { mutableFloatStateOf(0.5f) }
                            val coroutineScope = rememberCoroutineScope()
                            var zoomAnimJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds()
                                    .pointerInput(Unit) {
                                        var lastTapTime = 0L
                                        var lastTapPos = Offset.Zero

                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                                            val downTime = System.currentTimeMillis()
                                            val downPos = down.position
                                            var isPanStarted = false
                                            var totalPanX = 0f
                                            var totalPanY = 0f
                                            val touchSlop = viewConfiguration.touchSlop
                                            var isMultiTouch = false

                                            do {
                                                val event = awaitPointerEvent(pass = PointerEventPass.Main)
                                                val pressedChanges = event.changes.filter { it.pressed }
                                                val pressedCount = pressedChanges.size

                                                if (pressedCount >= 2) {
                                                    isMultiTouch = true
                                                    val zoomDelta = event.calculateZoom()
                                                    val panDelta = event.calculatePan()

                                                    if (size.width > 0 && size.height > 0) {
                                                        val cx = pressedChanges.map { it.position.x }.average().toFloat()
                                                        val cy = pressedChanges.map { it.position.y }.average().toFloat()
                                                        if (docScale <= 1.05f) {
                                                            pivotX = (cx / size.width).coerceIn(0.05f, 0.95f)
                                                            pivotY = (cy / size.height).coerceIn(0.05f, 0.95f)
                                                        }
                                                    }

                                                    val newScale = (docScale * zoomDelta).coerceIn(0.35f, 4.5f)
                                                    docScale = newScale

                                                    if (docScale > 1.01f) {
                                                        val maxPanX = (size.width * (docScale - 1f)) / 2f
                                                        val maxPanY = (size.height * (docScale - 1f)) / 2f
                                                        docOffsetX = (docOffsetX + panDelta.x).coerceIn(-maxPanX, maxPanX)
                                                        docOffsetY = (docOffsetY + panDelta.y).coerceIn(-maxPanY, maxPanY)
                                                    } else {
                                                        docOffsetX = 0f
                                                        docOffsetY = 0f
                                                    }

                                                    event.changes.forEach {
                                                        if (it.positionChanged()) {
                                                            it.consume()
                                                        }
                                                    }
                                                } else if (pressedCount == 1 && docScale > 1.05f) {
                                                    val panDelta = event.calculatePan()
                                                    totalPanX += panDelta.x
                                                    totalPanY += panDelta.y
                                                    val panDistance = Math.hypot(totalPanX.toDouble(), totalPanY.toDouble()).toFloat()
                                                    if (!isPanStarted && panDistance > touchSlop) {
                                                        isPanStarted = true
                                                    }
                                                    if (isPanStarted) {
                                                        val maxPanX = (size.width * (docScale - 1f)) / 2f
                                                        val maxPanY = (size.height * (docScale - 1f)) / 2f
                                                        docOffsetX = (docOffsetX + panDelta.x).coerceIn(-maxPanX, maxPanX)
                                                        docOffsetY = (docOffsetY + panDelta.y * 0.7f).coerceIn(-maxPanY, maxPanY)
                                                        event.changes.forEach {
                                                            if (it.positionChanged()) {
                                                                it.consume()
                                                            }
                                                        }
                                                    }
                                                }
                                            } while (event.changes.any { it.pressed })

                                            // Gesture finished (finger lifted)
                                            val upTime = System.currentTimeMillis()
                                            val gestureDuration = upTime - downTime
                                            val panDistance = Math.hypot(totalPanX.toDouble(), totalPanY.toDouble()).toFloat()

                                            // Detect double-tap: only when NOT currently scrolling or flinging, and tap distance is small
                                            val isScrolling = listState.isScrollInProgress
                                            if (!isMultiTouch && !isPanStarted && !isScrolling && gestureDuration < 280L && panDistance < touchSlop * 0.9f) {
                                                val timeSinceLastTap = downTime - lastTapTime
                                                val distSinceLastTap = (downPos - lastTapPos).getDistance()

                                                if (timeSinceLastTap in 50L..380L && distSinceLastTap < 65f) {
                                                    // Double tap triggered
                                                    lastTapTime = 0L
                                                    zoomAnimJob?.cancel()
                                                    zoomAnimJob = coroutineScope.launch {
                                                        val startScale = docScale
                                                        val startOffsetX = docOffsetX
                                                        val startOffsetY = docOffsetY

                                                        if (kotlin.math.abs(docScale - 1f) > 0.08f) {
                                                            // Google Drive style zoom out: interpolate scale and offset back to 1f and centered
                                                            val anim = androidx.compose.animation.core.Animatable(0f)
                                                            anim.animateTo(
                                                                targetValue = 1f,
                                                                animationSpec = androidx.compose.animation.core.tween(
                                                                    durationMillis = 220,
                                                                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                                                                )
                                                            ) {
                                                                val p = value
                                                                docScale = androidx.compose.ui.util.lerp(startScale, 1f, p)
                                                                docOffsetX = androidx.compose.ui.util.lerp(startOffsetX, 0f, p)
                                                                docOffsetY = androidx.compose.ui.util.lerp(startOffsetY, 0f, p)
                                                            }
                                                            docScale = 1f
                                                            docOffsetX = 0f
                                                            docOffsetY = 0f
                                                            pivotX = 0.5f
                                                            pivotY = 0.5f
                                                        } else {
                                                            // Google Drive style zoom in: center pivot on tap location, smoothly scale to 2.4f
                                                            if (size.width > 0 && size.height > 0) {
                                                                pivotX = (downPos.x / size.width).coerceIn(0.05f, 0.95f)
                                                                pivotY = (downPos.y / size.height).coerceIn(0.05f, 0.95f)
                                                            }
                                                            val anim = androidx.compose.animation.core.Animatable(0f)
                                                            anim.animateTo(
                                                                targetValue = 1f,
                                                                animationSpec = androidx.compose.animation.core.tween(
                                                                    durationMillis = 220,
                                                                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                                                                )
                                                            ) {
                                                                val p = value
                                                                docScale = androidx.compose.ui.util.lerp(startScale, 2.4f, p)
                                                                docOffsetX = androidx.compose.ui.util.lerp(startOffsetX, 0f, p)
                                                                docOffsetY = androidx.compose.ui.util.lerp(startOffsetY, 0f, p)
                                                            }
                                                            docScale = 2.4f
                                                        }
                                                    }
                                                } else {
                                                    lastTapTime = downTime
                                                    lastTapPos = downPos
                                                }
                                            } else if (isPanStarted || isMultiTouch || isScrolling) {
                                                lastTapTime = 0L
                                            }

                                            // Snapping when near 1.0; preserve zoom-out (<0.95f) without snapping back
                                            if (docScale in 0.95f..1.05f) {
                                                docScale = 1f
                                                docOffsetX = 0f
                                                docOffsetY = 0f
                                                pivotX = 0.5f
                                                pivotY = 0.5f
                                            } else if (docScale < 0.95f) {
                                                docOffsetX = 0f
                                                docOffsetY = 0f
                                                pivotX = 0.5f
                                                pivotY = 0.5f
                                            }
                                        }
                                    }
                            ) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = docScale
                                            scaleY = docScale
                                            translationX = docOffsetX
                                            translationY = docOffsetY
                                            transformOrigin = TransformOrigin(pivotX, pivotY)
                                        },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(count = state.pageCount, key = { it }) { pageIdx ->
                                        PdfPageCard(
                                            pageIndex = pageIdx,
                                            targetWidthPx = screenWidthPx,
                                            loadPage = viewModel::getPageBitmap,
                                            getPageText = viewModel::getPageText,
                                            isTextSelectMode = isTextSelectMode,
                                            onOpenTextSheet = { selectedPageForText = pageIdx },
                                            onCopyPageText = { text ->
                                                viewModel.copyTextToClipboard(context, text, "Page ${pageIdx + 1} Text")
                                            },
                                            pageNumber = pageIdx + 1,
                                            totalPages = state.pageCount
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating Page Navigation Pill (Center-Bottom)
                    if (state.pageCount > 1 && !state.isLoading) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(50))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Page $visiblePageIndex of ${state.pageCount}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Bottom Action Toolbar (Horizontally scrollable with 11 tools)
                if (showToolsBar && !state.isLoading && state.errorMessage == null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val hasPages = state.pageCount > 0
                            val currentPageIdx = (visiblePageIndex - 1).coerceAtLeast(0)

                            // 1. Crop
                            PdfViewerToolbarButton(
                                icon = Icons.Default.Crop,
                                label = "Crop",
                                enabled = hasPages,
                                onClick = {
                                    state.document?.id?.let { onOpenPdfEditor(it) }
                                }
                            )

                            // 2. Rotate
                            PdfViewerToolbarButton(
                                icon = Icons.Default.RotateRight,
                                label = "Rotate",
                                enabled = hasPages,
                                onClick = {
                                    viewModel.rotatePage(currentPageIdx, context)
                                }
                            )

                            // 3. Filter
                            PdfViewerToolbarButton(
                                icon = Icons.Default.AutoFixHigh,
                                label = "Filter",
                                enabled = hasPages,
                                onClick = {
                                    state.document?.id?.let { onOpenPdfEditor(it) }
                                }
                            )

                            // 4. Adjust
                            PdfViewerToolbarButton(
                                icon = Icons.Default.Tune,
                                label = "Adjust",
                                enabled = hasPages,
                                onClick = {
                                    state.document?.id?.let { onOpenPdfEditor(it) }
                                }
                            )

                            // 5. Annotate
                            PdfViewerToolbarButton(
                                icon = Icons.Default.Edit,
                                label = "Annotate",
                                enabled = hasPages,
                                onClick = {
                                    state.document?.id?.let { onOpenPdfEditor(it) }
                                }
                            )

                            // 6. Signature
                            PdfViewerToolbarButton(
                                icon = Icons.Default.Draw,
                                label = "Signature",
                                enabled = hasPages,
                                onClick = {
                                    val fbUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                                    if (fbUser == null || fbUser.isAnonymous) {
                                        showQuickLoginDialog = true
                                    } else {
                                        showSignatureDialog = true
                                    }
                                }
                            )

                            // 7. Stamp
                            PdfViewerToolbarButton(
                                icon = Icons.Default.Approval,
                                label = "Stamp",
                                enabled = hasPages,
                                onClick = {
                                    val fbUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                                    if (fbUser == null || fbUser.isAnonymous) {
                                        showQuickLoginDialog = true
                                    } else {
                                        showStampDialog = true
                                    }
                                }
                            )

                            // 8. Watermark
                            PdfViewerToolbarButton(
                                icon = Icons.Default.BrandingWatermark,
                                label = "Watermark",
                                enabled = hasPages,
                                onClick = { showWatermarkDialog = true }
                            )

                            // 9. Cutout
                            PdfViewerToolbarButton(
                                icon = Icons.Default.ContentCut,
                                label = "Cutout",
                                enabled = hasPages,
                                onClick = {
                                    state.document?.id?.let { onOpenPdfEditor(it) }
                                }
                            )

                            // 10. Background
                            PdfViewerToolbarButton(
                                icon = Icons.Default.FormatColorFill,
                                label = "Background",
                                enabled = hasPages,
                                onClick = {
                                    state.document?.id?.let { onOpenPdfEditor(it) }
                                }
                            )

                            // 11. Compress
                            PdfViewerToolbarButton(
                                icon = Icons.Default.Compress,
                                label = "Compress",
                                enabled = hasPages,
                                onClick = {
                                    viewModel.compressPdf(context)
                                }
                            )
                        }
                    }
                }
            }

            // 1. Signature Capture Dialog
            if (showSignatureDialog) {
                SignatureCaptureDialog(
                    onDismissRequest = { showSignatureDialog = false },
                    onSaveSignature = { signatureBmp ->
                        pendingSignatureBitmap = signatureBmp
                        showSignatureDialog = false
                        showSignaturePlacementDialog = true
                    }
                )
            }

            // 1b. Interactive Signature Placement Dialog
            if (showSignaturePlacementDialog && pendingSignatureBitmap != null) {
                viewModel.getActiveFile()?.let { file ->
                    val pageIdx = (visiblePageIndex - 1).coerceAtLeast(0)
                    PdfSignaturePlacementDialog(
                        pdfFile = file,
                        targetPageIndices = listOf(pageIdx),
                        initialSignatureBitmap = pendingSignatureBitmap!!,
                        pageEngine = viewModel.pageEngine,
                        onDismissRequest = {
                            showSignaturePlacementDialog = false
                            pendingSignatureBitmap = null
                        },
                        onSignatureApplied = {
                            showSignaturePlacementDialog = false
                            pendingSignatureBitmap = null
                            viewModel.reloadDocument(context)
                            Toast.makeText(context, "Signature applied to PDF", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            // 2. Stamp Dialog
            if (showStampDialog) {
                viewModel.getActiveFile()?.let { file ->
                    val pageIdx = (visiblePageIndex - 1).coerceAtLeast(0)
                    PdfStampDialog(
                        pdfFile = file,
                        currentPageIndex = pageIdx,
                        pageCount = state.pageCount,
                        pageEngine = viewModel.pageEngine,
                        onDismissRequest = { showStampDialog = false },
                        onStampApplied = {
                            showStampDialog = false
                            viewModel.reloadDocument(context)
                            Toast.makeText(context, "Stamp applied to PDF", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            // 3. Watermark Dialog
            if (showWatermarkDialog) {
                viewModel.getActiveFile()?.let { file ->
                    val pageIdx = (visiblePageIndex - 1).coerceAtLeast(0)
                    PdfWatermarkDialog(
                        pdfFile = file,
                        currentPageIndex = pageIdx,
                        pageCount = state.pageCount,
                        pageEngine = viewModel.pageEngine,
                        onDismissRequest = { showWatermarkDialog = false },
                        onWatermarkApplied = {
                            showWatermarkDialog = false
                            viewModel.reloadDocument(context)
                            Toast.makeText(context, "Watermark applied to PDF", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            // Password Prompt Dialog for Encrypted PDFs
            if (state.needsPassword) {
                AlertDialog(
                    onDismissRequest = { /* Modal: require password or back navigation */ },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = PrimaryAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Password Protected PDF",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "This document is encrypted. Enter the password to unlock and view its pages:",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = enteredPassword,
                                onValueChange = { enteredPassword = it },
                                label = { Text("Password") },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                isError = state.passwordError != null,
                                supportingText = state.passwordError?.let {
                                    { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.unlockWithPassword(context, enteredPassword)
                            },
                            enabled = enteredPassword.isNotBlank(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Unlock")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = onNavigateBack) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Extracted OCR Text Modal Bottom Sheet
            if (showOcrSheet && !state.document?.extractedText.isNullOrBlank()) {
                val ocrText = state.document!!.extractedText!!
                val sheetState = rememberModalBottomSheetState()
                ModalBottomSheet(
                    onDismissRequest = { showOcrSheet = false },
                    sheetState = sheetState
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Extracted OCR Text",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Indexed privately on your device",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { viewModel.extractOcr(context) },
                                    enabled = !state.isExtractingOcr
                                ) {
                                    if (state.isExtractingOcr) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = PrimaryAccent)
                                    } else {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Re-scan", fontSize = 12.sp)
                                    }
                                }

                                Button(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Extracted Text", ocrText))
                                        Toast.makeText(context, "Text copied to clipboard", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy", fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(14.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = ocrText,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Converting to Images Progress Dialog
            if (state.isConvertingImages) {
                AlertDialog(
                    onDismissRequest = { /* Modal processing */ },
                    title = {
                        Text(
                            text = "Converting PDF to Images",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryAccent,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Extracting high-resolution page images...",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {}
                )
            }

            // Zen AI Conversational Sheet for This PDF
            if (showZenAiSheet) {
                ZenAiChatSheet(
                    onDismissRequest = { showZenAiSheet = false },
                    onOpenDocument = { /* Already viewing */ },
                    activeDocument = state.document
                )
            }

            if (showQuickLoginDialog) {
                QuickLoginDialog(
                    title = "Unlock Pro PDF & AI Tools",
                    subtitle = "Sign in free with Google or Phone to use Zen AI, digital signatures, and stamps.",
                    featureIcon = Icons.Default.AutoAwesome,
                    onSignInClick = {
                        showQuickLoginDialog = false
                        val intent = android.content.Intent(context, com.zenvora.app.MainActivity::class.java).apply {
                            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra("NAVIGATE_TO", "sign_in")
                        }
                        context.startActivity(intent)
                    },
                    onDismissRequest = { showQuickLoginDialog = false }
                )
            }

            // Page-specific Selectable Text ModalBottomSheet
            if (selectedPageForText != null) {
                val pageIdx = selectedPageForText!!
                val pageNum = pageIdx + 1
                val textState = produceState(initialValue = "Extracting text...", key1 = pageIdx) {
                    value = viewModel.getPageText(pageIdx)
                }

                ModalBottomSheet(
                    onDismissRequest = { selectedPageForText = null }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.75f)
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Page $pageNum Text",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.copyTextToClipboard(context, textState.value, "Page $pageNum Text")
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy All")
                                }
                                IconButton(onClick = { selectedPageForText = null }) {
                                    Icon(Icons.Default.Close, contentDescription = "Close")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "💡 Long press any word to select text, drag handles, or copy.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(12.dp)
                        ) {
                            androidx.compose.foundation.rememberScrollState().let { scrollState ->
                                SelectionContainer(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState)
                                ) {
                                    Text(
                                        text = if (textState.value.isNotBlank()) textState.value else "No readable text detected on this page.",
                                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Converted Images Collection Viewer Bottom Sheet
            if (state.convertedImages.isNotEmpty()) {
                val convertedSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                val scope = rememberCoroutineScope()
                var selectedImageIndex by remember { mutableIntStateOf(0) }
                val safeIndex = selectedImageIndex.coerceIn(0, (state.convertedImages.size - 1).coerceAtLeast(0))
                var selectedIndices by remember(state.convertedImages) { mutableStateOf(state.convertedImages.indices.toSet()) }
                var imageVersionKey by remember { mutableIntStateOf(0) }
                var isExportingPdf by remember { mutableStateOf(false) }

                ModalBottomSheet(
                    onDismissRequest = { viewModel.dismissConvertedImages() },
                    sheetState = convertedSheetState
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .navigationBarsPadding()
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Converted Images (${state.convertedImages.size})",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${selectedIndices.size} selected · Page ${safeIndex + 1} of ${state.convertedImages.size}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        selectedIndices = if (selectedIndices.size == state.convertedImages.size) {
                                            emptySet()
                                        } else {
                                            state.convertedImages.indices.toSet()
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (selectedIndices.size == state.convertedImages.size) "Deselect All" else "Select All",
                                        fontSize = 13.sp,
                                        color = PrimaryAccent
                                    )
                                }
                                IconButton(onClick = { viewModel.dismissConvertedImages() }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Large Preview with Rotate / Edit
                        val currentFile = state.convertedImages.getOrNull(safeIndex)
                        if (currentFile != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                key(imageVersionKey) {
                                    AsyncImage(
                                        model = currentFile,
                                        contentDescription = "Page ${safeIndex + 1} Preview",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        try {
                                            val original = BitmapFactory.decodeFile(currentFile.absolutePath)
                                            if (original != null) {
                                                val matrix = Matrix().apply { postRotate(90f) }
                                                val rotated = Bitmap.createBitmap(original, 0, 0, original.width, original.height, matrix, true)
                                                FileOutputStream(currentFile).use { fos ->
                                                    rotated.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                                                }
                                                original.recycle()
                                                rotated.recycle()
                                                imageVersionKey++
                                                Toast.makeText(context, "Page rotated 90°", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Failed to rotate: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RotateRight,
                                        contentDescription = "Rotate 90 degrees",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Horizontal Thumbnail Strip with Multi-Selection Badges
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(state.convertedImages) { index, file ->
                                val isViewing = index == safeIndex
                                val isChecked = selectedIndices.contains(index)
                                Box(
                                    modifier = Modifier
                                        .size(64.dp, 88.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (isViewing) 2.dp else 1.dp,
                                            color = if (isViewing) PrimaryAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .clickable { selectedImageIndex = index }
                                ) {
                                    key(imageVersionKey) {
                                        AsyncImage(
                                            model = file,
                                            contentDescription = "Page ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    // Selection Checkbox Badge
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(24.dp)
                                            .clickable {
                                                selectedIndices = if (isChecked) {
                                                    selectedIndices - index
                                                } else {
                                                    selectedIndices + index
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = if (isChecked) "Selected" else "Not selected",
                                            tint = if (isChecked) PrimaryAccent else Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Page Number Badge
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.6f))
                                            .padding(vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons: Share Selected & Export Selected as PDF
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val selectedFiles = state.convertedImages.filterIndexed { index, _ -> selectedIndices.contains(index) }
                                    if (selectedFiles.isNotEmpty()) {
                                        DocumentShareManager.shareMultipleDocuments(
                                            context = context,
                                            uriStrings = selectedFiles.map { it.absolutePath },
                                            mimeType = "image/jpeg",
                                            title = "Share ${selectedFiles.size} Page(s)"
                                        )
                                    } else {
                                        Toast.makeText(context, "Please select at least one page", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = selectedIndices.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share (${selectedIndices.size})", fontSize = 13.sp)
                            }

                            Button(
                                onClick = {
                                    val selectedFiles = state.convertedImages.filterIndexed { index, _ -> selectedIndices.contains(index) }
                                    if (selectedFiles.isEmpty()) {
                                        Toast.makeText(context, "Please select at least one page", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    scope.launch(Dispatchers.IO) {
                                        isExportingPdf = true
                                        try {
                                            val sources = selectedFiles.map {
                                                DocumentScanProcessor.ScanPageSource(
                                                    sourceUri = Uri.fromFile(it),
                                                    preset = ScanCropPreset.FULL_FRAME,
                                                    filter = ScanFilterMode.ORIGINAL
                                                )
                                            }
                                            val targetPdf = File(context.cacheDir, "Export_${System.currentTimeMillis()}.pdf")
                                            val res = DocumentScanProcessor.createMultiPagePdfFromPageSources(context, sources, targetPdf)
                                            if (res.isSuccess) {
                                                withContext(Dispatchers.Main) {
                                                    DocumentShareManager.shareDocument(
                                                        context = context,
                                                        uriString = targetPdf.absolutePath,
                                                        mimeType = "application/pdf",
                                                        displayName = "${state.document?.displayName?.substringBeforeLast(".") ?: "document"}_exported.pdf"
                                                    )
                                                }
                                            } else {
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(context, "Export failed: ${res.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        } catch (e: Exception) {
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        } finally {
                                            isExportingPdf = false
                                        }
                                    }
                                },
                                enabled = selectedIndices.isNotEmpty() && !isExportingPdf,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryAccent,
                                    contentColor = Color.White
                                )
                            ) {
                                if (isExportingPdf) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isExportingPdf) "Exporting..." else "Export as PDF", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageCard(
    pageIndex: Int,
    targetWidthPx: Int,
    loadPage: suspend (Int, Int) -> Bitmap?,
    getPageText: suspend (Int) -> String,
    isTextSelectMode: Boolean,
    onOpenTextSheet: () -> Unit,
    onCopyPageText: (String) -> Unit,
    pageNumber: Int,
    totalPages: Int,
    modifier: Modifier = Modifier
) {
    val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = pageIndex) {
        value = loadPage(pageIndex, targetWidthPx)
    }

    val pageTextState = produceState(initialValue = "", key1 = pageIndex) {
        if (isTextSelectMode) {
            value = getPageText(pageIndex)
        }
    }

    val bitmap = bitmapState.value
    val pageAspectRatio = if (bitmap != null && bitmap.height > 0) {
        bitmap.width.toFloat() / bitmap.height.toFloat()
    } else {
        1f / 1.4142f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Page $pageNumber of $totalPages",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(pageAspectRatio)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.FillWidth
            )

            // Selectable Text Layer when Text Selection Mode is active
            if (isTextSelectMode && pageTextState.value.isNotBlank()) {
                Surface(
                    color = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Selectable Text • Page $pageNumber",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryAccent
                                )
                            )
                            Surface(
                                onClick = { onCopyPageText(pageTextState.value) },
                                shape = RoundedCornerShape(16.dp),
                                color = PrimaryAccent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy page text",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Copy All",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrimaryAccent
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        SelectionContainer(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = pageTextState.value,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.Black,
                                    lineHeight = 22.sp
                                )
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(pageAspectRatio),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = "Page $pageNumber",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun SignatureCaptureDialog(
    onDismissRequest: () -> Unit,
    onSaveSignature: (Bitmap) -> Unit
) {
    val paths = remember { mutableStateListOf<List<Offset>>() }
    var currentPath by remember { mutableStateOf<List<Offset>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Draw,
                    contentDescription = null,
                    tint = PrimaryAccent,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Sign Document",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Draw your signature below using your finger or stylus.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFAFAFA))
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    androidx.compose.foundation.Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        currentPath = listOf(offset)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        currentPath = currentPath + change.position
                                    },
                                    onDragEnd = {
                                        if (currentPath.isNotEmpty()) {
                                            paths.add(currentPath)
                                            currentPath = emptyList()
                                        }
                                    },
                                    onDragCancel = {
                                        currentPath = emptyList()
                                    }
                                )
                            }
                    ) {
                        // Guideline for signing
                        val lineY = size.height * 0.75f
                        drawLine(
                            color = Color.LightGray.copy(alpha = 0.6f),
                            start = Offset(20f, lineY),
                            end = Offset(size.width - 20f, lineY),
                            strokeWidth = 2f
                        )

                        // Draw completed paths
                        for (pts in paths) {
                            if (pts.size > 1) {
                                val p = androidx.compose.ui.graphics.Path()
                                p.moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    p.lineTo(pts[i].x, pts[i].y)
                                }
                                drawPath(
                                    path = p,
                                    color = Color.Black,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = 4f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        // Draw active path
                        if (currentPath.size > 1) {
                            val p = androidx.compose.ui.graphics.Path()
                            p.moveTo(currentPath.first().x, currentPath.first().y)
                            for (i in 1 until currentPath.size) {
                                p.lineTo(currentPath[i].x, currentPath[i].y)
                            }
                            drawPath(
                                path = p,
                                color = Color.Black,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 4f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    if (paths.isEmpty() && currentPath.isEmpty()) {
                        Text(
                            text = "Sign here",
                            fontSize = 14.sp,
                            color = Color.Gray.copy(alpha = 0.5f),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            paths.clear()
                            currentPath = emptyList()
                        },
                        enabled = paths.isNotEmpty() || currentPath.isNotEmpty()
                    ) {
                        Text("Clear Signature", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val allStrokes = paths.toList()
                    if (allStrokes.isEmpty()) return@Button
                    val bmp = Bitmap.createBitmap(600, 300, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bmp)
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.BLACK
                        strokeWidth = 6f
                        style = android.graphics.Paint.Style.STROKE
                        strokeCap = android.graphics.Paint.Cap.ROUND
                        strokeJoin = android.graphics.Paint.Join.ROUND
                        isAntiAlias = true
                    }

                    var minX = Float.MAX_VALUE
                    var minY = Float.MAX_VALUE
                    var maxX = Float.MIN_VALUE
                    var maxY = Float.MIN_VALUE
                    for (stroke in allStrokes) {
                        for (pt in stroke) {
                            if (pt.x < minX) minX = pt.x
                            if (pt.y < minY) minY = pt.y
                            if (pt.x > maxX) maxX = pt.x
                            if (pt.y > maxY) maxY = pt.y
                        }
                    }

                    val origW = (maxX - minX).coerceAtLeast(10f)
                    val origH = (maxY - minY).coerceAtLeast(10f)
                    val scale = (500f / origW).coerceAtMost(220f / origH).coerceAtLeast(0.1f)
                    val offsetX = (600f - origW * scale) / 2f - minX * scale
                    val offsetY = (300f - origH * scale) / 2f - minY * scale

                    for (stroke in allStrokes) {
                        if (stroke.size > 1) {
                            val path = android.graphics.Path()
                            path.moveTo(stroke[0].x * scale + offsetX, stroke[0].y * scale + offsetY)
                            for (i in 1 until stroke.size) {
                                path.lineTo(stroke[i].x * scale + offsetX, stroke[i].y * scale + offsetY)
                            }
                            canvas.drawPath(path, paint)
                        }
                    }

                    onSaveSignature(bmp)
                    onDismissRequest()
                },
                enabled = paths.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
            ) {
                Text("Apply Signature")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PdfViewerToolbarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
    }
}
