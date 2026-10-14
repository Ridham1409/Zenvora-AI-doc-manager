package com.zenvora.app.presentation.home

import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.zenvora.app.core.monetization.AdMobInterstitialManager
import com.zenvora.app.data.local.db.dao.FolderWithCount
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.material.icons.filled.AddPhotoAlternate
import coil3.compose.AsyncImage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.component.ZenvoraBrandLogo
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.component.ZenvoraLogoVariant
import com.zenvora.app.core.designsystem.component.DocumentThumbnailView
import com.zenvora.app.core.designsystem.component.ZenvoraSearchField
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ShapeButton
import com.zenvora.app.core.designsystem.theme.ShapeCard
import com.zenvora.app.core.designsystem.theme.ShapeContainer
import com.zenvora.app.core.designsystem.theme.ShapePill
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.util.Formatters
import com.zenvora.app.core.util.PdfThumbnailHelper
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.core.monetization.ZenvoraAdBanner
import com.zenvora.app.presentation.ai.ZenAiChatSheet
import com.zenvora.app.presentation.ai.ZenAiFloatingButton
import com.zenvora.app.presentation.scan.CompleteScannerSheet
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToDocuments: (String?) -> Unit,
    onNavigateToFolder: (String) -> Unit = {},
    onNavigateToDetail: (String) -> Unit,
    onNavigateToReview: () -> Unit = {},
    onOpenPdfViewer: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark

    var showZenAiSheet by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showScannerSheet by remember { mutableStateOf(false) }
    var newFolderCoverUri by remember { mutableStateOf<Uri?>(null) }
    val folderCoverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        newFolderCoverUri = uri
    }

    // Multi-document picker for explicit user import (Section 4)
    val multiDocPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importMultipleDocuments(context, uris) { count ->
                val activity = context as? Activity
                AdMobInterstitialManager.showInterstitialAd(activity)
            }
        }
    }

    // Single document picker fallback
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.importDocument(context, it)
            val activity = context as? Activity
            AdMobInterstitialManager.showInterstitialAd(activity)
        }
    }

    // Folder picker for user-authorized tree import (Section 4)
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        treeUri?.let {
            viewModel.importFromFolderTree(context, it) { count ->
                val activity = context as? Activity
                AdMobInterstitialManager.showInterstitialAd(activity)
            }
        }
    }

    // Dynamic greeting based on current hour
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            // 1. TOP BAR (Real Logo, Search, Lock Status, Avatar)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Real Zenvora Horizontal Wordmark Logo (Enlarged by ~60%+ for crisp legibility)
                    ZenvoraBrandLogo(
                        variant = ZenvoraLogoVariant.HORIZONTAL,
                        modifier = Modifier
                            .height(46.dp)
                            .width(160.dp),
                        contentDescription = "Zenvora"
                    )


                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Offline Badge (Horizontal single line pill)
                        Box(
                            modifier = Modifier
                                .clip(ShapePill)
                                .background(Color(0xFF005C3E).copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF005C3E),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Offline",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFF005C3E),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // User Avatar with Verified Green Badge
                        var photoUrl by remember {
                            mutableStateOf(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.photoUrl)
                        }
                        androidx.compose.runtime.DisposableEffect(Unit) {
                            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                            val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { fbAuth ->
                                photoUrl = fbAuth.currentUser?.photoUrl
                            }
                            auth.addAuthStateListener(listener)
                            onDispose { auth.removeAuthStateListener(listener) }
                        }

                        val effectivePhoto = state.customPhotoUri ?: photoUrl?.toString()
                        val customName = state.customDisplayName

                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(PrimaryAccent, SecondaryAccent)
                                        )
                                    )
                                    .padding(1.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(colors.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (effectivePhoto != null) {
                                        coil3.compose.AsyncImage(
                                            model = effectivePhoto,
                                            contentDescription = "Profile Image",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                        )
                                    } else if (!customName.isNullOrBlank()) {
                                        Text(
                                            text = customName.take(2).uppercase(),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryAccent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = "User Profile",
                                            tint = PrimaryAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            // Verified dot
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFF22C55E))
                                    .border(1.5.dp, colors.canvas, CircleShape)
                            )
                        }
                    }
                }
            }

            // 2. WELCOME & SOVEREIGN OFFLINE TRUST BADGE
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        color = colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Trust Pill: "Works offline · Files stay on your phone"
                    Box(
                        modifier = Modifier
                            .clip(ShapePill)
                            .background(
                                if (colors.isDark) Color(0xFF16253B) else Color(0xFFEAEDFF)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = Color(0xFF007751),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Works offline · Files stay on your phone",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color(0xFF007751)
                            )
                        }
                    }
                }
            }

            // 3. TACTILE SEARCH BAR WITH DIRECT SCANNER GATEWAY
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ZenvoraSearchField(
                        query = state.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        placeholder = "Search documents, text, names…",
                        trailingAction = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Smart Document Scanner Action Trigger
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (colors.isDark) Color(0xFF1F2E4D) else Color(0xFFDBE1FF)
                                        )
                                        .clickable {
                                            showScannerSheet = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DocumentScanner,
                                        contentDescription = "Scan Document",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            // SEARCH RESULTS (when query is active)
            if (state.searchQuery.isNotBlank()) {
                item {
                    Text(
                        text = "Search Results (${state.searchResults.size})",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                if (state.searchResults.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No documents matching \"${state.searchQuery}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                } else {
                    items(state.searchResults, key = { it.id }) { doc ->
                        RecentDocumentRow(
                            document = doc,
                            onClick = {
                                if (doc.mimeType == "application/pdf" || doc.displayName.endsWith(".pdf", ignoreCase = true)) {
                                    onOpenPdfViewer(doc.id)
                                } else {
                                    onNavigateToDetail(doc.id)
                                }
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(doc.id, doc.isFavorite) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
            } else {
                // NORMAL DASHBOARD CONTENT (when not searching)

                // 5. DOCUMENT CATEGORIES (DOMINANT SECTION)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Categories",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                            Text(
                                text = "View All",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = PrimaryAccent,
                                modifier = Modifier.clickable { onNavigateToDocuments(null) }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val displayCategories = remember(state.categoryCounts) {
                            val defaultCategories = listOf(
                                CategoryInfo("identity", "Identity", Icons.Default.Badge, Color(0xFF1E40AF), Color(0xFFEBF5FF), Color(0xFF192A4A)),
                                CategoryInfo("finance", "Finance", Icons.Default.AccountBalance, Color(0xFF065F46), Color(0xFFECFDF5), Color(0xFF133226)),
                                CategoryInfo("education", "Education", Icons.Default.School, Color(0xFF6C2BD9), Color(0xFFF3F0FF), Color(0xFF291B47)),
                                CategoryInfo("certificates", "Certificates", Icons.Default.WorkspacePremium, Color(0xFF115E59), Color(0xFFF0FDFA), Color(0xFF12312E)),
                                CategoryInfo("business", "Business", Icons.Default.BusinessCenter, Color(0xFF9A3412), Color(0xFFFFF7ED), Color(0xFF362014)),
                                CategoryInfo("medical", "Medical", Icons.Default.HealthAndSafety, Color(0xFFDC2626), Color(0xFFFEF2F2), Color(0xFF351515)),
                                CategoryInfo("personal", "Personal", Icons.Default.Person, Color(0xFFD97706), Color(0xFFFFFBEB), Color(0xFF302008)),
                                CategoryInfo("other", "Other", Icons.Default.Folder, Color(0xFF334155), Color(0xFFF1F5F9), Color(0xFF1E2738))
                            )
                            val active = defaultCategories.filter { (state.categoryCounts[it.id] ?: 0) > 0 }
                            if (active.isNotEmpty()) active else defaultCategories.take(4)
                        }

                        displayCategories.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { cat ->
                                    val realCount = state.categoryCounts[cat.id] ?: 0
                                    CategoryGridCard(
                                        category = cat,
                                        count = realCount,
                                        onClick = { onNavigateToDocuments(cat.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 5.5. MY FOLDERS SECTION
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "My Folders",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = colors.textPrimary
                                )
                                if (state.folders.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(ShapePill)
                                            .background(PrimaryAccent.copy(alpha = 0.12f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${state.folders.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            ),
                                            color = PrimaryAccent
                                        )
                                    }
                                }
                            }

                            // "+ New Folder" action button
                            Box(
                                modifier = Modifier
                                    .clip(ShapePill)
                                    .background(PrimaryAccent.copy(alpha = 0.1f))
                                    .clickable { showCreateFolderDialog = true }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "New Folder",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "New Folder",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        color = PrimaryAccent
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (state.folders.isEmpty()) {
                            // Inviting Folder Creation Prompt Card
                            ZenvoraCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showCreateFolderDialog = true },
                                level = ZenvoraElevationLevel.LEVEL_1
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(PrimaryAccent.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CreateNewFolder,
                                            contentDescription = null,
                                            tint = PrimaryAccent,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Organize with Folders",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            ),
                                            color = colors.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Create folders like ID, Bills, or Personal to organize files.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                            color = colors.textSecondary
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Create",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            val folderPairs = remember(state.folders) { state.folders.chunked(2) }
                            folderPairs.forEach { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { folder ->
                                        HomeFolderCard(
                                            folder = folder,
                                            onClick = { onNavigateToFolder(folder.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. UNFILED DOCUMENTS SECTION (Conditional: shown when unfiled exist or temporarily on completion)
                if (state.unfiledDocuments.isNotEmpty() || state.showAllOrganizedBanner) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            if (state.unfiledDocuments.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Unfiled Documents",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp
                                            ),
                                            color = colors.textPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(ShapePill)
                                                .background(Color(0xFFD97706).copy(alpha = 0.12f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "${state.unfiledDocuments.size}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = Color(0xFFD97706)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "View All",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        ),
                                        color = PrimaryAccent,
                                        modifier = Modifier.clickable { onNavigateToDocuments(null) }
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    state.unfiledDocuments.take(5).forEach { doc ->
                                        RecentDocumentRow(
                                            document = doc,
                                            onClick = {
                                                if (doc.mimeType == "application/pdf" || doc.displayName.endsWith(".pdf", ignoreCase = true)) {
                                                    onOpenPdfViewer(doc.id)
                                                } else {
                                                    onNavigateToDetail(doc.id)
                                                }
                                            },
                                            onToggleFavorite = { viewModel.toggleFavorite(doc.id, doc.isFavorite) }
                                        )
                                    }
                                }
                            } else if (state.showAllOrganizedBanner) {
                                // Single-instance dismissible completion card
                                ZenvoraCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    level = ZenvoraElevationLevel.LEVEL_1
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF005C3E).copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color(0xFF005C3E),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "All Documents Organized",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                ),
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = "All unfiled documents have been successfully organized into folders.",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                                color = colors.textSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.dismissAllOrganizedBanner() },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Dismiss",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. BOTTOM ADMOB BANNER (Conservative, non-intrusive)
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    ZenvoraAdBanner(
                        contextTag = "home_bottom",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Complete Multi-Page Document Scanner Sheet
        if (showScannerSheet) {
            CompleteScannerSheet(
                onDismissRequest = { showScannerSheet = false },
                onDocumentSaved = { savedUri ->
                    showScannerSheet = false
                    val path = savedUri.toString()
                    if (path.endsWith(".pdf", ignoreCase = true) || savedUri.path?.endsWith(".pdf", ignoreCase = true) == true) {
                        onOpenPdfViewer(savedUri.toString())
                    }
                },
                availableFolders = state.folders,
                documentImporter = viewModel.documentImporterInstance
            )
        }
        // Create Folder Dialog
        if (showCreateFolderDialog) {
            var folderName by remember { mutableStateOf("") }
            var selectedColor by remember { mutableStateOf("#3B82F6") }
            val colorOptions = listOf("#3B82F6", "#10B981", "#8B5CF6", "#F59E0B", "#EF4444", "#64748B")

            AlertDialog(
                onDismissRequest = {
                    showCreateFolderDialog = false
                    newFolderCoverUri = null
                },
                title = {
                    Text(
                        text = "Create New Folder",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = colors.textPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = folderName,
                            onValueChange = { folderName = it },
                            label = { Text("Folder Name") },
                            placeholder = { Text("e.g. Identity, Medical, Bills") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Cover Photo Picker Button & Preview
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (colors.isDark) colors.surfaceVariant else Color(0xFFF1F5F9))
                                .clickable {
                                    folderCoverPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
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
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    text = "Cover photo selected",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = PrimaryAccent,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "Add cover photo (optional)",
                                    fontSize = 13.sp,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(
                            text = "Select Tag Color",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            colorOptions.forEach { hex ->
                                val parsedColor = try {
                                    Color(android.graphics.Color.parseColor(hex))
                                } catch (_: Exception) {
                                    Color(0xFF3B82F6)
                                }
                                val isSelected = selectedColor == hex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 0.dp,
                                            color = if (isSelected) colors.textPrimary else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColor = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (folderName.isNotBlank()) {
                                viewModel.createFolder(context, folderName, selectedColor, newFolderCoverUri)
                                showCreateFolderDialog = false
                                newFolderCoverUri = null
                                val activity = context as? Activity
                                AdMobInterstitialManager.showInterstitialAd(activity)
                            }
                        },
                        enabled = folderName.isNotBlank()
                    ) {
                        Text(
                            text = "Create",
                            fontWeight = FontWeight.Bold,
                            color = PrimaryAccent
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showCreateFolderDialog = false
                        newFolderCoverUri = null
                    }) {
                        Text(text = "Cancel", color = colors.textSecondary)
                    }
                }
            )
        }
    }
}

/**
 * Compact Home Folder Card with proportional thumbnail, folder tag, and document count.
 */
@Composable
private fun HomeFolderCard(
    folder: FolderWithCount,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenvoraTheme.colors
    val folderColor = remember(folder.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(folder.colorHex))
        } catch (_: Exception) {
            Color(0xFF3B82F6)
        }
    }

    ZenvoraCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        level = ZenvoraElevationLevel.LEVEL_1
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(folderColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (!folder.coverUri.isNullOrBlank()) {
                    AsyncImage(
                        model = folder.coverUri,
                        contentDescription = "Folder Cover",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = folderColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                val docText = if (folder.documentCount == 1) "1 doc" else "${folder.documentCount} docs"
                val subtitleText = if (folder.subfolderCount > 0) {
                    "$docText · ${folder.subfolderCount} sub"
                } else {
                    docText
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}




/**
 * Tactical Quick Stats Card
 */
@Composable
private fun QuickStatCard(
    icon: ImageVector,
    iconColor: Color,
    iconBg: Color,
    count: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenvoraTheme.colors

    ZenvoraCard(
        modifier = modifier,
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconColor,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = count,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = colors.textPrimary
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp
                ),
                color = colors.textSecondary
            )
        }
    }
}

/**
 * Category Grid Card with Count Badge (Dominant 2-Column Grid)
 */
@Composable
private fun CategoryGridCard(
    category: CategoryInfo,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenvoraTheme.colors
    val bg = if (colors.isDark) category.darkBg.copy(alpha = 0.6f) else category.lightBg

    ZenvoraCard(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .border(
                    width = 1.dp,
                    color = if (colors.isDark) colors.border.copy(alpha = 0.4f) else category.accentColor.copy(alpha = 0.18f),
                    shape = ShapeCard
                )
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (colors.isDark) colors.surfaceVariant else Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = category.title,
                            tint = category.accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(ShapePill)
                            .background(category.accentColor.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = category.accentColor
                        )
                    }
                }

                Column {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (count == 1) "1 document" else "$count documents",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp
                        ),
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}



/**
 * Recent Document Row with Thumbnail and Room Favorite Toggle
 */
@Composable
private fun RecentDocumentRow(
    document: DocumentEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors

    val isPdf = document.mimeType.contains("pdf", ignoreCase = true)

    ZenvoraCard(
        modifier = modifier.fillMaxWidth(),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Real Document Thumbnail Preview
                DocumentThumbnailView(
                    document = document,
                    width = 46.dp,
                    height = 54.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Category Pill
                        Box(
                            modifier = Modifier
                                .clip(ShapePill)
                                .background(PrimaryAccent.copy(alpha = 0.12f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = document.categoryId.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = PrimaryAccent
                            )
                        }

                        Text(
                            text = "•",
                            fontSize = 10.sp,
                            color = colors.textSecondary
                        )

                        Text(
                            text = Formatters.formatShortTimestamp(document.createdAt),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = colors.textSecondary
                        )

                        Text(
                            text = "•",
                            fontSize = 10.sp,
                            color = colors.textSecondary
                        )

                        Text(
                            text = Formatters.formatFileSize(document.sizeBytes),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Star Favorite Toggle
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (document.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Favorite",
                    tint = if (document.isFavorite) Color(0xFFF59E0B) else colors.textSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Folded-corner document thumbnail preview matching code.html lines 245-256
 */
@Composable
private fun FoldedCornerDocumentThumbnail(
    categoryColor: Color,
    isPdf: Boolean,
    thumbnailBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    val colors = ZenvoraTheme.colors

    Box(
        modifier = modifier
            .size(width = 46.dp, height = 54.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (colors.isDark) colors.surfaceElevated else Color(0xFFEAEDFF)),
        contentAlignment = Alignment.Center
    ) {
        if (thumbnailBitmap != null) {
            Image(
                bitmap = thumbnailBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Description,
                    contentDescription = null,
                    tint = if (isPdf) Color(0xFFE11D48) else categoryColor,
                    modifier = Modifier.size(16.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(PrimaryAccent.copy(alpha = 0.35f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(PrimaryAccent.copy(alpha = 0.20f))
                    )
                }
            }
        }
    }
}

private data class CategoryInfo(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val lightBg: Color,
    val darkBg: Color
)

/**
 * Review suggestions card shown on Home when unclassified documents exist.
 * Styled with blue gradient left border, auto_awesome icon, and arrow chevron.
 */
@Composable
fun ReviewSuggestionsCard(
    unclassifiedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val titleText = if (unclassifiedCount == 1) {
        "1 document needs your input"
    } else {
        "$unclassifiedCount documents need your input"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF161D33))
            .border(1.dp, Color(0xFF232D48), RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Blue gradient left border
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(68.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2563EB), Color(0xFF38BDF8))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Icon: auto_awesome with radiant background
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF2563EB).copy(alpha = 0.15f))
                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Text(
                            text = titleText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tap to confirm or change their categories",
                            fontSize = 12.sp,
                            color = Color(0xFF8B9CB8)
                        )
                    }
                }

                // Arrow chevron
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open Review",
                    tint = Color(0xFF8B9CB8),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * Banner shown after auto-scan completes: "Found X documents. Y organized automatically, Z need your input."
 */
@Composable
fun ScanSummaryBanner(
    summaryText: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF161D33))
            .border(1.dp, Color(0xFF2563EB).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = summaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Dismiss",
                    tint = Color(0xFF8B9CB8),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Tactile, prominent action card for the Three Primary Actions on Home screen.
 * Fulfills Section 3 & 4 of Zenvora Specification:
 * - Import Documents
 * - Scan Document
 * - Choose Folder
 */
@Composable
private fun PrimaryActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenvoraTheme.colors
    ZenvoraCard(
        modifier = modifier
            .clip(ShapeCard)
            .clickable(onClick = onClick),
        level = ZenvoraElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}


