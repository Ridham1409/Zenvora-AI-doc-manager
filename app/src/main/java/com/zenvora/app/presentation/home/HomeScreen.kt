package com.zenvora.app.presentation.home

import android.app.Activity
import com.zenvora.app.presentation.notification.NotificationsBottomSheet
import com.zenvora.app.core.notification.NotificationCenter
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.rememberSwipeToDismissBoxState
import com.zenvora.app.data.ai.SavedChecklist
import com.zenvora.app.data.ai.SavedChecklistItem
import com.zenvora.app.core.monetization.AdMobInterstitialManager
import com.zenvora.app.data.local.db.dao.FolderWithCount
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.material.icons.filled.AddPhotoAlternate
import coil3.compose.AsyncImage
import com.zenvora.app.core.designsystem.component.FolderThumbnailView

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.zenvora.app.core.ai.AiCreditManager
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.bouncyClick
import com.zenvora.app.data.local.db.entity.DocumentReminderEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.zenvora.app.core.designsystem.component.ZenvoraBrandLogo
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.component.ZenvoraLogoVariant
import com.zenvora.app.core.designsystem.component.ZenvoraUserAvatar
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
import com.zenvora.app.presentation.auth.QuickLoginDialog
import com.zenvora.app.presentation.ai.ZenAiFloatingButton
import com.zenvora.app.presentation.scan.CompleteScannerSheet
import java.util.Calendar

import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.AspectRatio
import com.zenvora.app.core.util.DocumentActionHelper
import com.zenvora.app.core.util.DocumentFormat
import com.zenvora.app.core.util.DocumentFormatConverter
import com.zenvora.app.core.util.DocumentShareManager
import com.zenvora.app.presentation.documents.ShareFormatDialog
import com.zenvora.app.presentation.documents.ConvertToDialog
import com.zenvora.app.presentation.tools.DocumentResizeBottomSheet
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.zenvora.app.core.designsystem.component.ConfettiCelebration
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onNavigateToDocuments: (String?) -> Unit,
    onNavigateToFolder: (String) -> Unit = {},
    onNavigateToDetail: (String) -> Unit,
    onNavigateToReview: () -> Unit = {},
    onOpenPdfViewer: (String) -> Unit = {},
    onOpenSmartScanner: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onOpenChecklists: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenRecycleBin: () -> Unit = {},
    onOpenHiddenVault: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    isGuestMode: Boolean = false,
    onNavigateToSignIn: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val savedChecklists by viewModel.savedChecklists.collectAsState()
    val pinnedReminders by viewModel.pinnedReminders.collectAsState()
    val dismissedUnfiledIds by viewModel.dismissedUnfiledDocIds.collectAsState()
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark

    var showZenAiSheet by remember { mutableStateOf(false) }
    var showQuickLoginDialog by remember { mutableStateOf(false) }
    var quickLoginTitle by remember { mutableStateOf("Login to Unlock") }
    var quickLoginSubtitle by remember { mutableStateOf("Create a free account in seconds to unlock full features.") }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showDefaultPdfDialog by remember { mutableStateOf(com.zenvora.app.core.telemetry.UserTelemetryManager.shouldShowDailyDefaultPdfPrompt(context)) }
    val unreadNotifsCount by NotificationCenter.unreadCount.collectAsState()
    var showConfettiCelebration by remember { mutableStateOf(false) }
    val refPrefs = remember { context.getSharedPreferences("zenvora_referral_prefs", android.content.Context.MODE_PRIVATE) }
    val referredByCode = remember { refPrefs.getString("referred_by_code", null) }
    val referredByName = remember { refPrefs.getString("referred_by_name", null) ?: "Ridham" }
    val hasShownReferredWelcome = remember { refPrefs.getBoolean("has_shown_referred_welcome", false) }
    val currentAuthUid = remember { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid }

    var showReferredByWelcomeDialog by remember {
        mutableStateOf(!referredByCode.isNullOrBlank() && referredByCode != currentAuthUid && !hasShownReferredWelcome)
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { 
        NotificationCenter.initialize(context)
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener { doc ->
                    if (doc != null && doc.getBoolean("hasUnseenReferralReward") == true) {
                        android.widget.Toast.makeText(context, "🎉 Your friend uploaded their first document! +5 Free AI Credits Granted! 🎁", android.widget.Toast.LENGTH_LONG).show()
                        showConfettiCelebration = true
                        doc.reference.update("hasUnseenReferralReward", false)
                    }
                }
        }
    }
    var isSearchActive by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showScannerSheet by remember { mutableStateOf(false) }
    var newFolderCoverUri by remember { mutableStateOf<Uri?>(null) }
    var documentToMove by remember { mutableStateOf<DocumentEntity?>(null) }
        var docToShareFormat by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToConvert by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToResize by remember { mutableStateOf<DocumentEntity?>(null) }
    var documentToRename by remember { mutableStateOf<DocumentEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    val pinnedChecklists = remember(savedChecklists) {
        savedChecklists.filter { it.isPinnedToHome }
    }
    val visibleUnfiledDocs = remember(state.unfiledDocuments, dismissedUnfiledIds) {
        state.unfiledDocuments.filterNot { dismissedUnfiledIds.contains(it.id) }
    }

    BackHandler(enabled = isSearchActive || state.searchQuery.isNotBlank()) {
        isSearchActive = false
        viewModel.onSearchQueryChanged("")
    }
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
                AdMobInterstitialManager.showInterstitialAd(activity, contextTag = "document_imported")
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
            AdMobInterstitialManager.showInterstitialAd(activity, contextTag = "document_imported")
        }
    }

    // Folder picker for user-authorized tree import (Section 4)
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        treeUri?.let {
            viewModel.importFromFolderTree(context, it) { count ->
                val activity = context as? Activity
                AdMobInterstitialManager.showInterstitialAd(activity, contextTag = "document_imported")
            }
        }
    }

    val scope = rememberCoroutineScope()

    // Dynamic greeting based on current hour
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    ZenvoraBackground(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // 1. PINNED FIXED TOP HEADER (Seamless Transparent Header)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Transparent)
                    .statusBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    // Left Group: Circular Frosted Hamburger Menu Button + Shifted Brand Logo
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 3D Liquid Frosted Glass Button for Menu (Zero white border in Dark Mode)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow(
                                    elevation = if (isDark) 4.dp else 6.dp,
                                    shape = CircleShape,
                                    ambientColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0x202563EB),
                                    spotColor = if (isDark) Color.Black.copy(alpha = 0.6f) else Color(0x180F172A)
                                )
                                .clip(CircleShape)
                                .background(
                                    if (isDark) {
                                        Brush.verticalGradient(listOf(Color(0x66162238), Color(0x4D0E1729)))
                                    } else {
                                        Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x38FFFFFF)))
                                    }
                                )
                                .then(
                                    if (isDark) {
                                        Modifier
                                    } else {
                                        Modifier.border(
                                            width = 1.2.dp,
                                            brush = Brush.verticalGradient(listOf(Color(0xE6FFFFFF), Color(0x66FFFFFF))),
                                            shape = CircleShape
                                        )
                                    }
                                )
                                .clickable(onClick = onOpenDrawer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!isDark) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.White.copy(alpha = 0.60f),
                                                0.40f to Color.Transparent
                                            )
                                        )
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Navigation Menu",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Real Zenvora Horizontal Wordmark Logo (Tap & Long-Press opens Secret Private Vault)
                        val haptic = LocalHapticFeedback.current
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .combinedClickable(
                                    onClick = { /* normal tap */ },
                                    onLongClick = {
                                        if (com.zenvora.app.core.util.HapticPreferenceManager.globalHapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        if (isGuestMode) {
                                            quickLoginTitle = "Unlock Secret Vault"
                                            quickLoginSubtitle = "The Secret Vault encrypts your private files with biometric lock. Sign in free to protect your confidential files."
                                            showQuickLoginDialog = true
                                        } else {
                                            onOpenHiddenVault()
                                        }
                                    }
                                )
                        ) {
                            ZenvoraBrandLogo(
                                variant = ZenvoraLogoVariant.HORIZONTAL,
                                modifier = Modifier
                                    .height(42.dp)
                                    .width(148.dp),
                                contentDescription = "Zenvora"
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. Notification Bell Button (Towards the Center / Logo - Unclipped Outer Box)
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .shadow(
                                        elevation = if (isDark) 4.dp else 6.dp,
                                        shape = CircleShape,
                                        ambientColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0x202563EB),
                                        spotColor = if (isDark) Color.Black.copy(alpha = 0.6f) else Color(0x180F172A)
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        if (isDark) {
                                            Brush.verticalGradient(listOf(Color(0x66162238), Color(0x4D0E1729)))
                                        } else {
                                            Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x38FFFFFF)))
                                        }
                                    )
                                    .then(
                                        if (isDark) {
                                            Modifier
                                        } else {
                                            Modifier.border(
                                                width = 1.2.dp,
                                                brush = Brush.verticalGradient(listOf(Color(0xE6FFFFFF), Color(0x66FFFFFF))),
                                                shape = CircleShape
                                            )
                                        }
                                    )
                                    .clickable { onNavigateToNotifications() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(id = com.zenvora.app.R.drawable.ic_notification_bell),
                                    contentDescription = "Notifications",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Solid Red Notification Badge (Unclipped, Crisp, Never Cut Off)
                            if (unreadNotifsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 6.dp, y = (-5).dp)
                                        .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                        .border(1.5.dp, if (isDark) Color(0xFF0F172A) else Color.White, CircleShape)
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unreadNotifsCount > 9) "9+" else unreadNotifsCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 12.sp
                                    )
                                }
                            }
                        }

                        // 2. Search Button (Closest to the right edge / corner)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow(
                                    elevation = if (isDark) 4.dp else 6.dp,
                                    shape = CircleShape,
                                    ambientColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0x202563EB),
                                    spotColor = if (isDark) Color.Black.copy(alpha = 0.6f) else Color(0x180F172A)
                                )
                                .clip(CircleShape)
                                .background(
                                    if (isDark) {
                                        Brush.verticalGradient(listOf(Color(0x66162238), Color(0x4D0E1729)))
                                    } else {
                                        Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x38FFFFFF)))
                                    }
                                )
                                .then(
                                    if (isDark) {
                                        Modifier
                                    } else {
                                        Modifier.border(
                                            width = 1.2.dp,
                                            brush = Brush.verticalGradient(listOf(Color(0xE6FFFFFF), Color(0x66FFFFFF))),
                                            shape = CircleShape
                                        )
                                    }
                                )
                                .clickable { isSearchActive = !isSearchActive },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!isDark) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.White.copy(alpha = 0.60f),
                                                0.40f to Color.Transparent
                                            )
                                        )
                                    )
                            }
                            Icon(
                                imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = if (isSearchActive) "Close Search" else "Search Documents",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Guest Mode Soft Banner
                if (isGuestMode) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clickable { onNavigateToSignIn() },
                        shape = RoundedCornerShape(16.dp),
                        color = PrimaryAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                                        .background(PrimaryAccent.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Guest Mode Active",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Tap to sign in & unlock Xpeartz AI, Vault & Compressor",
                                        fontSize = 11.5.sp,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20))
                                    .background(PrimaryAccent)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Sign In",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // SEARCH BAR (Fixed directly under top bar buttons when active or query present)
                if (isSearchActive || state.searchQuery.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        ZenvoraSearchField(
                            query = state.searchQuery,
                            onQueryChange = viewModel::onSearchQueryChanged,
                            placeholder = "Search documents, text, names…",
                            trailingAction = {
                                IconButton(
                                    onClick = {
                                        viewModel.onSearchQueryChanged("")
                                        isSearchActive = false
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close Search",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        // 2. SCROLLABLE CONTENT (Categories, checklists, folders, documents, stats)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {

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
                                                 onNavigateToDetail(doc.id)
                                             },
                                             onToggleFavorite = { viewModel.toggleFavorite(doc.id, doc.isFavorite) },
                                             onPreviewPdf = {
                                                 if (onOpenPdfViewer != null) onOpenPdfViewer(doc.id) else onNavigateToDetail(doc.id)
                                             },
                                             onShare = { docToShareFormat = doc },
                                             onConvert = { docToConvert = doc },
                                             onSendEmail = {
                                                 DocumentActionHelper.sendEmail(context, doc.uriString, doc.mimeType, doc.displayName)
                                             },
                                             onPrint = {
                                                 DocumentActionHelper.printDocument(context, doc.uriString, doc.displayName)
                                             },
                                             onSaveToGallery = {
                                                 scope.launch {
                                                     DocumentActionHelper.saveToGallery(context, doc.uriString, doc.displayName)
                                                 }
                                             },
                                             onSaveToStorage = {
                                                 scope.launch {
                                                     DocumentActionHelper.saveToStorage(context, doc.uriString, doc.displayName, doc.mimeType)
                                                 }
                                             },
                                             onResize = {
                                                 if (isGuestMode) {
                                                     quickLoginTitle = "Unlock Document Compressor"
                                                     quickLoginSubtitle = "Precision target-KB compression requires a free account."
                                                     showQuickLoginDialog = true
                                                 } else {
                                                     docToResize = doc
                                                 }
                                             },
                                             onMoveToFolder = { documentToMove = doc },
                                             onRename = {
                                                 documentToRename = doc
                                                 renameText = doc.displayName
                                             },
                                             onEdit = { onNavigateToDetail(doc.id) },
                                             onHide = {
                                                 viewModel.hideDocument(doc)
                                                 Toast.makeText(context, "Hidden in Private Vault", Toast.LENGTH_SHORT).show()
                                             },
                                             onDelete = {
                                                 viewModel.moveToRecycleBin(doc)
                                                 Toast.makeText(context, "Moved to Recycle Bin", Toast.LENGTH_SHORT).show()
                                             }
                                         )
                    }
                }
            } else {
                // NORMAL DASHBOARD CONTENT (when not searching)

                // AI Credits Quest & Progress Card
                item {
                    AiCreditQuestCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        onOpenDefaultPdfDialog = { showDefaultPdfDialog = true }
                    )
                }

                // Default PDF prompt handled via modal popup DefaultPdfViewerDialog below

                // 1. COLLAPSIBLE UNIFIED HOME CHECKLISTS & REMINDERS HUB (Locked for Guest Mode)
                val visiblePinnedChecklists = if (isGuestMode) emptyList() else pinnedChecklists
                val visiblePinnedReminders = if (isGuestMode) emptyList() else pinnedReminders
                val hasPinnedChecklists = visiblePinnedChecklists.isNotEmpty()
                val hasPinnedReminders = visiblePinnedReminders.isNotEmpty()
                if (hasPinnedChecklists || hasPinnedReminders) {
                    item {
                        var selectedTrackTab by rememberSaveable { mutableIntStateOf(0) }
                        var isHubExpanded by rememberSaveable { mutableStateOf(false) }
                        val effectiveTab = when {
                            hasPinnedChecklists && hasPinnedReminders -> selectedTrackTab
                            hasPinnedChecklists -> 0
                            else -> 1
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            if (hasPinnedChecklists && hasPinnedReminders) {
                                // Both Pinned Checklists & Pinned Reminders exist -> Collapsible Toggle Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isDark) Color(0x33FFFFFF) else Color(0xFFEAF1FC),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isDark) Color(0x38FFFFFF) else Color(0x283B82F6)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(
                                                "Checklists (${visiblePinnedChecklists.size})" to Icons.Default.Checklist,
                                                "Reminders (${visiblePinnedReminders.size})" to Icons.Default.Alarm
                                            ).forEachIndexed { idx, (label, icon) ->
                                                val isSelected = isHubExpanded && effectiveTab == idx
                                                Surface(
                                                    shape = RoundedCornerShape(11.dp),
                                                    color = if (isSelected) PrimaryAccent else Color.Transparent,
                                                    modifier = Modifier.bouncyClick(scaleDown = 0.96f) {
                                                        if (isHubExpanded && selectedTrackTab == idx) {
                                                            isHubExpanded = false
                                                        } else {
                                                            selectedTrackTab = idx
                                                            isHubExpanded = true
                                                        }
                                                    }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = icon,
                                                            contentDescription = null,
                                                            tint = if (isSelected) Color.White else colors.textSecondary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = label,
                                                            fontSize = 12.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSelected) Color.White else colors.textSecondary
                                                        )
                                                    }
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .bouncyClick { isHubExpanded = !isHubExpanded },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isHubExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = if (isHubExpanded) "Collapse" else "Expand",
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    TextButton(
                                        onClick = {
                                            if (effectiveTab == 0) onOpenChecklists() else onOpenReminders()
                                        }
                                    ) {
                                        Text(
                                            text = "View All",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = PrimaryAccent
                                        )
                                    }
                                }
                            } else if (hasPinnedChecklists) {
                                // Only Pinned Checklists exist -> Single Collapsible Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .bouncyClick(scaleDown = 0.98f) { isHubExpanded = !isHubExpanded }
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Checklist,
                                            contentDescription = null,
                                            tint = PrimaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Pinned Checklists",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp
                                            ),
                                            color = colors.textPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(ShapePill)
                                                .background(PrimaryAccent.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "${visiblePinnedChecklists.size}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = PrimaryAccent
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isHubExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    TextButton(onClick = onOpenChecklists) {
                                        Text(
                                            text = "View All",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = PrimaryAccent
                                        )
                                    }
                                }
                            } else {
                                // Only Pinned Reminders exist -> Single Collapsible Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .bouncyClick(scaleDown = 0.98f) { isHubExpanded = !isHubExpanded }
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Alarm,
                                            contentDescription = null,
                                            tint = PrimaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Pinned Reminders",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp
                                            ),
                                            color = colors.textPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(ShapePill)
                                                .background(PrimaryAccent.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "${visiblePinnedReminders.size}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = PrimaryAccent
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isHubExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    TextButton(onClick = onOpenReminders) {
                                        Text(
                                            text = "View All",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = PrimaryAccent
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isHubExpanded) {
                                Column(modifier = Modifier.padding(top = 8.dp)) {
                                    AnimatedContent(
                                        targetState = effectiveTab,
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "homeTrackSwitch"
                                    ) { tab ->
                                        if (tab == 0) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                visiblePinnedChecklists.forEach { checklist ->
                                                    SwipeToUnpinContainer(
                                                        onUnpin = { viewModel.dismissChecklistFromHome(checklist.id) }
                                                    ) {
                                                        SavedChecklistHomeCard(
                                                            checklist = checklist,
                                                            onToggleExpand = {
                                                                viewModel.setChecklistExpanded(checklist.id, !checklist.isExpanded)
                                                            },
                                                            onDelete = {
                                                                viewModel.dismissChecklistFromHome(checklist.id)
                                                            },
                                                            onToggleItem = { itemIndex ->
                                                                val wasAllCheckedBefore = checklist.items.isNotEmpty() && checklist.items.all { it.isPresent }
                                                                viewModel.toggleChecklistItem(checklist.id, itemIndex)

                                                                val activity = context as? Activity
                                                                AdMobInterstitialManager.showInterstitialAd(activity, contextTag = "checklist_item_toggled")

                                                                val willBeComplete = !wasAllCheckedBefore && checklist.items.mapIndexed { idx, itm ->
                                                                    if (idx == itemIndex) !itm.isPresent else itm.isPresent
                                                                }.all { it }

                                                                if (willBeComplete) {
                                                                    showConfettiCelebration = true
                                                                }
                                                            },
                                                            onNavigateToDetail = onNavigateToDetail,
                                                            onOpenPdfViewer = onOpenPdfViewer
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                visiblePinnedReminders.take(5).forEach { rem ->
                                                    SwipeToUnpinContainer(
                                                        onUnpin = { viewModel.unpinReminderFromHome(rem.id) }
                                                    ) {
                                                        HomeReminderCompactCard(
                                                            reminder = rem,
                                                            onClick = {
                                                                if (!rem.documentId.isNullOrBlank()) {
                                                                    onNavigateToDetail(rem.documentId)
                                                                } else {
                                                                    onOpenReminders()
                                                                }
                                                            }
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
                }

                // 2. MY FOLDERS SECTION (FIRST PRIORITY)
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "My Folders",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    ),
                                    color = colors.textPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(PrimaryAccent.copy(alpha = 0.16f))
                                        .padding(horizontal = 9.dp, vertical = 2.5.dp)
                                ) {
                                    Text(
                                        text = "${state.folders.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        color = PrimaryAccent
                                    )
                                }
                            }

                            // "+ New Folder" 3D Liquid Frosted Glass Pill Button (Zero white border in Dark Mode)
                            Box(
                                modifier = Modifier
                                    .shadow(
                                        elevation = if (isDark) 4.dp else 6.dp,
                                        shape = ShapePill,
                                        ambientColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0x282563EB),
                                        spotColor = if (isDark) Color.Black.copy(alpha = 0.6f) else Color(0x1F0F172A)
                                    )
                                    .clip(ShapePill)
                                    .background(
                                        if (isDark) {
                                            Brush.verticalGradient(listOf(Color(0x66162238), Color(0x4D0E1729)))
                                        } else {
                                            Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xCCFFFFFF)))
                                        }
                                    )
                                    .then(
                                        if (isDark) {
                                            Modifier
                                        } else {
                                            Modifier.border(
                                                width = 1.2.dp,
                                                brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x60FFFFFF))),
                                                shape = ShapePill
                                            )
                                        }
                                    )
                                    .clickable { showCreateFolderDialog = true }
                                    .padding(horizontal = 14.dp, vertical = 6.5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "New Folder",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "New Folder",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        ),
                                        color = PrimaryAccent
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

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

                // 3. DOCUMENT CATEGORIES SECTION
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
                            Text(
                                text = "Categories",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                ),
                                color = colors.textPrimary
                            )

                            // "View All >" Frosted Glass Pill (matching demo mockup)
                            Box(
                                modifier = Modifier
                                    .clip(ShapePill)
                                    .background(if (isDark) Color(0x331E293B) else Color(0x4DFFFFFF))
                                    .then(
                                        if (isDark) Modifier
                                        else Modifier.border(1.dp, Color(0x99FFFFFF), ShapePill)
                                    )
                                    .clickable { onNavigateToDocuments(null) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "View All",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        ),
                                        color = PrimaryAccent
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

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
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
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

                // 6. UNFILED DOCUMENTS SECTION (Conditional: shown when non-unpinned unfiled exist or temporarily on completion)
                if (visibleUnfiledDocs.isNotEmpty() || state.showAllOrganizedBanner) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            if (visibleUnfiledDocs.isNotEmpty()) {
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
                                                text = "${visibleUnfiledDocs.size}",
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
                                    visibleUnfiledDocs.take(5).forEach { doc ->
                                        SwipeToUnpinContainer(
                                            onUnpin = { viewModel.unpinUnfiledDocFromHome(doc.id) }
                                        ) {
                                            RecentDocumentRow(
                                                document = doc,
                                                onClick = {
                                                    onNavigateToDetail(doc.id)
                                                },
                                                onToggleFavorite = { viewModel.toggleFavorite(doc.id, doc.isFavorite) },
                                                onPreviewPdf = {
                                                    if (onOpenPdfViewer != null) onOpenPdfViewer(doc.id) else onNavigateToDetail(doc.id)
                                                },
                                                onShare = { docToShareFormat = doc },
                                                onConvert = { docToConvert = doc },
                                                onSendEmail = {
                                                    DocumentActionHelper.sendEmail(context, doc.uriString, doc.mimeType, doc.displayName)
                                                },
                                                onPrint = {
                                                    DocumentActionHelper.printDocument(context, doc.uriString, doc.displayName)
                                                },
                                                onSaveToGallery = {
                                                    scope.launch {
                                                        DocumentActionHelper.saveToGallery(context, doc.uriString, doc.displayName)
                                                    }
                                                },
                                                onSaveToStorage = {
                                                    scope.launch {
                                                        DocumentActionHelper.saveToStorage(context, doc.uriString, doc.displayName, doc.mimeType)
                                                    }
                                                },
                                                onResize = {
                                                    if (isGuestMode) {
                                                        quickLoginTitle = "Unlock Document Compressor"
                                                        quickLoginSubtitle = "Precision target-KB compression requires a free account."
                                                        showQuickLoginDialog = true
                                                    } else {
                                                        docToResize = doc
                                                    }
                                                },
                                                onMoveToFolder = { documentToMove = doc },
                                                onRename = {
                                                    documentToRename = doc
                                                    renameText = doc.displayName
                                                },
                                                onEdit = { onNavigateToDetail(doc.id) },
                                                onHide = {
                                                    viewModel.hideDocument(doc)
                                                    Toast.makeText(context, "Hidden in Private Vault", Toast.LENGTH_SHORT).show()
                                                },
                                                onDelete = {
                                                    viewModel.moveToRecycleBin(doc)
                                                    Toast.makeText(context, "Moved to Recycle Bin", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        }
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
    }


        // Default PDF Viewer Onboarding Dialog
        if (showDefaultPdfDialog) {
            DefaultPdfViewerDialog(
                context = context,
                onDismiss = { showDefaultPdfDialog = false }
            )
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
                                AdMobInterstitialManager.showInterstitialAd(activity, contextTag = "folder_created")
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

        // Move to Folder Dialog
        if (documentToMove != null) {
            val doc = documentToMove!!
            var showNewFolderInput by remember { mutableStateOf(false) }
            var newFolderName by remember { mutableStateOf("") }

            AlertDialog(
                onDismissRequest = { documentToMove = null },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Move to Folder",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Choose destination for: ",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )

                        if (!showNewFolderInput) {
                            Button(
                                onClick = { showNewFolderInput = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent.copy(alpha = 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreateNewFolder,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "+ Create New Folder",
                                    color = PrimaryAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = newFolderName,
                                    onValueChange = { newFolderName = it },
                                    label = { Text("New Folder Name") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                Button(
                                    onClick = {
                                        if (newFolderName.isNotBlank()) {
                                            viewModel.createFolderAndMoveDocument(newFolderName, doc.id)
                                            documentToMove = null
                                        }
                                    },
                                    enabled = newFolderName.isNotBlank()
                                ) {
                                    Text("Move")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Existing Folders:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )

                        if (state.folders.isEmpty()) {
                            Text(
                                text = "No folders created yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        } else {
                            state.folders.forEach { folder ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.moveDocumentToFolder(doc.id, folder.id)
                                            documentToMove = null
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Folder,
                                                contentDescription = null,
                                                tint = try {
                                                    Color(android.graphics.Color.parseColor(folder.colorHex.ifBlank { "#3B82F6" }))
                                                } catch (_: Exception) {
                                                    PrimaryAccent
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = folder.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.textPrimary
                                            )
                                        }
                                        Text(
                                            text = " items",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { documentToMove = null }) {
                        Text(text = "Cancel", color = colors.textSecondary)
                    }
                }
            )
        }

        ConfettiCelebration(
            isActive = showConfettiCelebration,
            onFinished = { showConfettiCelebration = false }
        )

        // Rename Document Dialog (triggered from 3-dot options menu)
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

        if (showQuickLoginDialog) {
            QuickLoginDialog(
                title = quickLoginTitle,
                subtitle = quickLoginSubtitle,
                onSignInClick = {
                    showQuickLoginDialog = false
                    onNavigateToSignIn()
                },
                onDismissRequest = { showQuickLoginDialog = false }
            )
        }

        if (docToResize != null) {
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
                        viewModel.importDocument(context, Uri.fromFile(compressedFile))
                        docToResize = null
                        Toast.makeText(context, "Document successfully resized & saved!", Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                Toast.makeText(context, "Cannot read file for resizing", Toast.LENGTH_SHORT).show()
                docToResize = null
            }
        }

        if (documentToRename != null) {
            AlertDialog(
                onDismissRequest = { documentToRename = null },
                title = {
                    Text(
                        text = "Rename Document",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                },
                text = {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text("Document Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = documentToRename
                            if (target != null && renameText.isNotBlank()) {
                                viewModel.renameDocument(target.id, renameText.trim())
                            }
                            documentToRename = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Save", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { documentToRename = null }) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                },
                containerColor = colors.surface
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
    val isDark = colors.isDark

    ZenvoraCard(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp),
        shape = RoundedCornerShape(22.dp),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .shadow(
                        elevation = if (isDark) 0.dp else 3.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = Color(0x1F2563EB),
                        spotColor = Color(0x140F172A)
                    )
                    .clip(RoundedCornerShape(12.dp))
            ) {
                FolderThumbnailView(
                    folderName = folder.name,
                    colorHex = folder.colorHex,
                    coverUri = folder.coverUri,
                    size = 40.dp
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                val docText = if (folder.documentCount == 1) "1 doc" else "${folder.documentCount} docs"
                val subtitleText = if (folder.subfolderCount > 0) {
                    "$docText • ${folder.subfolderCount} sub"
                } else {
                    docText
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    ),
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
    val isDark = colors.isDark

    ZenvoraCard(
        modifier = modifier
            .fillMaxWidth()
            .height(108.dp),
        shape = RoundedCornerShape(26.dp),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Frosted Icon Container (matching demo mockup)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(
                            elevation = if (isDark) 2.dp else 3.dp,
                            shape = CircleShape,
                            ambientColor = if (isDark) Color.Black.copy(alpha = 0.4f) else Color(0x141E40AF),
                            spotColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0x0F0F172A)
                        )
                        .clip(CircleShape)
                        .background(
                            if (isDark) category.accentColor.copy(alpha = 0.18f)
                            else Color(0x73FFFFFF)
                        )
                        .then(
                            if (isDark) Modifier
                            else Modifier.border(
                                width = 1.dp,
                                color = Color(0xB3FFFFFF),
                                shape = CircleShape
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = category.title,
                        tint = category.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Frosted Pill Count Badge (matching demo mockup)
                Box(
                    modifier = Modifier
                        .clip(ShapePill)
                        .background(
                            if (isDark) category.accentColor.copy(alpha = 0.20f)
                            else Color(0x40FFFFFF)
                        )
                        .then(
                            if (isDark) Modifier
                            else Modifier.border(
                                width = 1.dp,
                                color = Color(0x80FFFFFF),
                                shape = ShapePill
                            )
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = if (isDark) Color.White else category.accentColor
                    )
                }
            }

            Column {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = if (count == 1) "1 document" else "$count documents",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}



/**
 * Recent Document Row with Thumbnail, Star Favorite, and Dropdown Options Menu
 */
@Composable
private fun RecentDocumentRow(
    document: DocumentEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPreviewPdf: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onConvert: (() -> Unit)? = null,
    onSendEmail: (() -> Unit)? = null,
    onPrint: (() -> Unit)? = null,
    onSaveToGallery: (() -> Unit)? = null,
    onSaveToStorage: (() -> Unit)? = null,
    onResize: (() -> Unit)? = null,
    onMoveToFolder: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors
    var showMenu by remember { mutableStateOf(false) }

    val isPdf = document.mimeType.contains("pdf", ignoreCase = true)

    ZenvoraCard(
        modifier = modifier.fillMaxWidth(),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Real Document Thumbnail Preview
                DocumentThumbnailView(
                    document = document,
                    width = 38.dp,
                    height = 44.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Category Pill
                        Box(
                            modifier = Modifier
                                .clip(ShapePill)
                                .background(PrimaryAccent.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = document.categoryId.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp
                                ),
                                color = PrimaryAccent
                            )
                        }

                        // File Size & Date
                        Text(
                            text = "${Formatters.formatFileSize(document.sizeBytes)} • ${Formatters.formatShortTimestamp(document.createdAt)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp
                            ),
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Right side: Star favorite + 3-dot dropdown menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // 1. Star Favorite Toggle
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (document.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (document.isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (document.isFavorite) Color(0xFFF59E0B) else colors.textSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 2. Three Vertical Dots (⋮) with full rich DropdownMenu
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Document Options",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(colors.surface)
                    ) {
                        DropdownMenuItem(
                            text = { Text("PDF Preview", fontSize = 13.sp, color = colors.textPrimary) },
                            leadingIcon = {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showMenu = false
                                if (onPreviewPdf != null) onPreviewPdf() else onClick()
                            }
                        )
                        if (onShare != null) {
                            DropdownMenuItem(
                                text = { Text("Share", fontSize = 13.sp, color = colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onShare()
                                }
                            )
                        }

                        if (onPrint != null) {
                            DropdownMenuItem(
                                text = { Text("Print", fontSize = 13.sp, color = colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.Print, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onPrint()
                                }
                            )
                        }
                        if (onSaveToGallery != null) {
                            DropdownMenuItem(
                                text = { Text("Save to Gallery", fontSize = 13.sp, color = colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onSaveToGallery()
                                }
                            )
                        }
                        if (onSaveToStorage != null) {
                            DropdownMenuItem(
                                text = { Text("Save to storage", fontSize = 13.sp, color = colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.Download, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onSaveToStorage()
                                }
                            )
                        }
                        if (onResize != null) {
                            DropdownMenuItem(
                                text = { Text("Resize / Compress", fontSize = 13.sp, color = colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.AspectRatio, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onResize()
                                }
                            )
                        }
                        if (onRename != null) {
                            DropdownMenuItem(
                                text = { Text("Rename", fontSize = 13.sp, color = colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onRename()
                                }
                            )
                        }
                        if (onMoveToFolder != null) {
                            DropdownMenuItem(
                                text = { Text("Move to Folder", fontSize = 13.sp, color = colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onMoveToFolder()
                                }
                            )
                        }
                        if (onHide != null) {
                            DropdownMenuItem(
                                text = { Text("Hide in Private Vault", fontSize = 13.sp, color = colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onHide()
                                }
                            )
                        }
                        if (onDelete != null) {
                            DropdownMenuItem(
                                text = { Text("Move to Recycle Bin", fontSize = 13.sp, color = Color(0xFFEF4444)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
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



@Composable
fun SavedChecklistHomeCard(
    checklist: SavedChecklist,
    onOpenPdfViewer: (String) -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onDelete: () -> Unit,
    onToggleExpand: () -> Unit = {},
    onToggleItem: (Int) -> Unit = {}
) {
    val colors = ZenvoraTheme.colors
    val expanded = checklist.isExpanded
    val totalCount = checklist.items.size
    val attachedCount = checklist.items.count { it.isPresent }
    val progress = if (totalCount > 0) attachedCount.toFloat() / totalCount else 0f
    val isComplete = attachedCount == totalCount && totalCount > 0

    ZenvoraCard(
        modifier = Modifier.fillMaxWidth(),
        level = ZenvoraElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .bouncyClick(scaleDown = 0.98f, onClick = onToggleExpand)
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isComplete) Color(0xFF005C3E).copy(alpha = 0.12f)
                                else PrimaryAccent.copy(alpha = 0.12f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isComplete) Icons.Default.Check else Icons.Default.Description,
                            contentDescription = null,
                            tint = if (isComplete) Color(0xFF005C3E) else PrimaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = checklist.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isComplete) "All documents ready ($totalCount of $totalCount)" else "$attachedCount of $totalCount documents ready",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = if (isComplete) Color(0xFF005C3E) else colors.textSecondary
                        )
                    }

                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Delete checklist",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Progress bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isComplete) Color(0xFF005C3E) else PrimaryAccent,
                trackColor = if (colors.isDark) Color(0xFF1E2738) else Color(0xFFE2E8F0)
            )

            // Expanded view of items - Clean interactive to-do checklist
            if (expanded) {
                Spacer(modifier = Modifier.height(4.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    checklist.items.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (item.isPresent) {
                                        if (colors.isDark) Color(0xFF0F2A1D) else Color(0xFFECFDF5)
                                    } else {
                                        if (colors.isDark) Color(0xFF1B2438) else Color(0xFFF8FAFC)
                                    }
                                )
                                .clickable { onToggleItem(index) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (item.isPresent) Color(0xFF005C3E) else Color.Transparent)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (item.isPresent) Color(0xFF005C3E) else colors.textSecondary.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(5.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.isPresent) {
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
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (item.isPresent) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 13.sp
                                ),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToUnpinContainer(
    onUnpin: () -> Unit,
    content: @Composable () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onUnpin()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFEF4444).copy(alpha = 0.16f))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Unpin",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEF4444)
                    )
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Swipe to unpin",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        content = { content() }
    )
}

@Composable
private fun HomeReminderCompactCard(
    reminder: DocumentReminderEntity,
    onClick: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val daysRemaining = ((reminder.expiryTimestamp - System.currentTimeMillis()) / (1000L * 60 * 60 * 24)).toInt()
    val urgencyColor = when {
        daysRemaining < 0 -> Color(0xFFEF4444)
        daysRemaining <= 7 -> Color(0xFFF59E0B)
        daysRemaining <= 30 -> Color(0xFF3B82F6)
        else -> Color(0xFF10B981)
    }
    val urgencyLabel = when {
        daysRemaining < 0 -> "Expired ${-daysRemaining}d ago"
        daysRemaining == 0 -> "Expires today"
        daysRemaining == 1 -> "Tomorrow"
        else -> "In $daysRemaining days"
    }
    val dateStr = remember(reminder.expiryTimestamp) {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(reminder.expiryTimestamp))
    }

    ZenvoraCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        level = ZenvoraElevationLevel.LEVEL_1
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(urgencyColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = urgencyColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.documentTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${reminder.reminderType} • Expires $dateStr",
                    fontSize = 11.5.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = urgencyColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = urgencyLabel,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = urgencyColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
