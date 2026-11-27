package com.zenvora.app
import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.auth.FirebaseAuth

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.theme.AppThemeMode
import com.zenvora.app.core.designsystem.theme.ThemeManager
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.data.local.storage.DocumentImporter
import com.zenvora.app.presentation.home.AddDocumentActionSheet
import com.zenvora.app.presentation.auth.QuickLoginDialog
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.zenvora.app.presentation.home.HomeNavigationDrawerContent
import com.zenvora.app.core.designsystem.component.LocalHazeState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.zenvora.app.presentation.home.AboutZenvoraDialog
import com.zenvora.app.presentation.home.RecycleBinDialog
import com.zenvora.app.data.local.storage.RecycleBinManager
import com.zenvora.app.data.ai.SavedChecklistManager
import com.zenvora.app.data.local.storage.DocumentStorageManager
import com.zenvora.app.presentation.navigation.AppBottomBarController
import com.zenvora.app.presentation.navigation.Screen
import com.zenvora.app.presentation.navigation.ZenvoraBottomBar
import com.zenvora.app.presentation.navigation.ZenvoraNavHost
import com.zenvora.app.core.monetization.AdMobInterstitialManager
import com.zenvora.app.core.monetization.AppOpenAdManager
import com.zenvora.app.core.monetization.ZenvoraAdBanner
import com.zenvora.app.core.util.AppUpdateHelper
import com.zenvora.app.core.util.OnboardingTourManager
import com.zenvora.app.core.util.ReviewPromptManager
import com.zenvora.app.presentation.tour.OnboardingTourOverlay
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val _incomingDocId = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    @Inject
    lateinit var themeManager: ThemeManager

    @Inject
    lateinit var hapticPreferenceManager: com.zenvora.app.core.util.HapticPreferenceManager

    @Inject
    lateinit var documentImporter: DocumentImporter

    @Inject
    lateinit var documentStorageManager: DocumentStorageManager

    @Inject
    lateinit var authPreferenceManager: com.zenvora.app.core.util.AuthPreferenceManager

    @Inject
    lateinit var scanPreferences: com.zenvora.app.data.scan.ScanPreferences

    @Inject
    lateinit var documentScanManager: com.zenvora.app.data.scan.DocumentScanManager

    @Inject
    lateinit var recycleBinManager: RecycleBinManager

    @Inject
    lateinit var savedChecklistManager: SavedChecklistManager

    @Inject
    lateinit var hiddenVaultManager: com.zenvora.app.data.local.storage.HiddenVaultManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Track app launch for smart review prompts & check for Google Play updates
        ReviewPromptManager.recordLaunch(this)
        AppUpdateHelper.checkForUpdate(this)
        com.zenvora.app.core.telemetry.UserTelemetryManager.syncUserSession(this)
        if (authPreferenceManager.isGuestMode.value && FirebaseAuth.getInstance().currentUser == null) {
            com.zenvora.app.core.telemetry.UserTelemetryManager.ensureGuestSessionSynced(this)
        }
        com.zenvora.app.core.util.DynamicIconManager.resetToDefault(this)

        // Capture incoming referral parameters if opened via invite link or deep link
        val refParam = intent?.data?.getQueryParameter("ref")
            ?: intent?.data?.getQueryParameter("code")
            ?: intent?.getStringExtra("ref")
            ?: intent?.getStringExtra("code")
        if (!refParam.isNullOrBlank()) {
            val refPrefs = getSharedPreferences("zenvora_referral_prefs", Context.MODE_PRIVATE)
            if (!refPrefs.contains("referred_by_code")) {
                refPrefs.edit().putString("referred_by_code", refParam).apply()
                com.zenvora.app.core.telemetry.UserTelemetryManager.logUserAction("REFERRAL_ATTRIBUTED", "User opened app via referral invite code: $refParam")
            }
        }

        // Query Google Play Install Referrer API for users installing from Google Play Store referral links
        com.zenvora.app.core.util.InstallReferrerHelper.checkAndRecordInstallReferrer(this)

        // Handle push notification target action & capture background payload
        handleNotificationIntent(intent)
        com.zenvora.app.core.notification.NotificationCenter.syncFromCloud(this)

        if (BuildConfig.DEBUG && intent?.getBooleanExtra("TRIGGER_TEST_CRASH", false) == true) {
            throw RuntimeException("Test Crash for Firebase Crashlytics")
        }

        // Background reconciliation for existing documents lacking a durable local copy
        lifecycleScope.launch(Dispatchers.IO) {
            documentStorageManager.reconcilePersistedStorage()
        }

        setContent {
            val themeMode by themeManager.themeMode.collectAsState()
            val isDark = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            ZenvoraTheme(darkTheme = isDark) {
                // Persistent Liquid Glass background behind the entire app to completely eliminate transition flashes
                ZenvoraBackground(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                val incomingDocId by _incomingDocId.collectAsState()
                androidx.compose.runtime.LaunchedEffect(incomingDocId) {
                    incomingDocId?.let { docId ->
                        if (intent?.getStringExtra("navigate_to") == "pdf_editor") {
                            navController.navigate(Screen.PdfEditor.createRoute(docId)) {
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate(Screen.PdfViewer.createRoute(docId)) {
                                launchSingleTop = true
                            }
                        }
                        _incomingDocId.value = null
                    }
                }
                val scope = rememberCoroutineScope()
                val context = LocalContext.current
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val isDrawerSwipeEnabled = (currentRoute == Screen.Home.route)

                var showAddSheet by remember { mutableStateOf(false) }
                var showAboutDialog by remember { mutableStateOf(false) }
                var showQuickLoginDialog by remember { mutableStateOf(false) }
                var quickLoginTitle by remember { mutableStateOf("Login to Unlock") }
                var quickLoginSubtitle by remember { mutableStateOf("Create a free account in seconds to unlock full features.") }
                val isGuestMode by authPreferenceManager.isGuestMode.collectAsState()

                // Automatically close drawer if user navigates away from Home screen
                androidx.compose.runtime.LaunchedEffect(currentRoute) {
                    if (currentRoute != Screen.Home.route && drawerState.isOpen) {
                        drawerState.close()
                    }
                }

                // Auto-sync FCM Token and request Android 13+ Notification permission
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { _ -> }

                androidx.compose.runtime.LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val token = task.result
                            val userId = FirebaseAuth.getInstance().currentUser?.uid
                            if (!userId.isNullOrBlank() && !token.isNullOrBlank()) {
                                FirebaseFirestore.getInstance()
                                    .collection("users")
                                    .document(userId)
                                    .set(mapOf("fcmToken" to token), SetOptions.merge())
                            }
                        }
                    }
                }
                // Automatically trigger first-time onboarding tour when landing on Home screen
                androidx.compose.runtime.LaunchedEffect(currentRoute) {
                    if (currentRoute == Screen.Home.route) {
                        OnboardingTourManager.startTourIfFirstTime(context)
                    }
                }

                val hazeState = remember { HazeState() }
                val isHapticActive by hapticPreferenceManager.isHapticEnabled.collectAsState()
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalHazeState provides hazeState,
                    com.zenvora.app.core.designsystem.component.LocalHapticEnabled provides isHapticActive
                ) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = isDrawerSwipeEnabled,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = Color.Transparent,
                            drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            HomeNavigationDrawerContent(
                                context = context,
                                onCloseDrawer = {
                                    scope.launch { drawerState.close() }
                                },
                                onNavigateHome = {
                                    scope.launch { drawerState.close() }
                                    if (currentRoute != Screen.Unlock.route && currentRoute != Screen.Home.route) {
                                        navController.navigate(Screen.Home.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                onNavigateFolders = {
                                    navController.navigate(Screen.Documents.createRoute())
                                },
                                onNavigateChecklists = {
                                    scope.launch { drawerState.close() }
                                    if (isGuestMode) {
                                        quickLoginTitle = "Unlock My Checklists"
                                        quickLoginSubtitle = "Sign in free with Google or Phone to build checklists and scan missing docs."
                                        showQuickLoginDialog = true
                                    } else {
                                        navController.navigate(Screen.Checklists.route)
                                    }
                                },
                                onNavigateReminders = {
                                    scope.launch { drawerState.close() }
                                    if (isGuestMode) {
                                        quickLoginTitle = "Unlock Smart Reminders"
                                        quickLoginSubtitle = "Sign in free with Google or Phone to track expiry dates and get alerts."
                                        showQuickLoginDialog = true
                                    } else {
                                        navController.navigate(Screen.Reminders.route)
                                    }
                                },
                                onImportDocuments = {
                                    showAddSheet = true
                                },
                                onScanDocument = {
                                    navController.navigate(Screen.SmartScanner.createRoute())
                                },
                                onAskAi = {
                                    scope.launch { drawerState.close() }
                                    if (isGuestMode) {
                                        quickLoginTitle = "Unlock Xpeartz AI"
                                        quickLoginSubtitle = "Sign in free with Google or Phone to analyze documents and ask questions."
                                        showQuickLoginDialog = true
                                    } else {
                                        navController.navigate(Screen.ZenAi.route)
                                    }
                                },
                                onRecycleBin = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate(Screen.RecycleBin.route)
                                },
                                onNavigateSettings = {
                                    navController.navigate(Screen.Settings.route)
                                },
                                onShowAbout = {
                                    showAboutDialog = true
                                }
                            )
                        }
                    }
                ) {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route
                    val isTopLevelDestination = Screen.bottomNavItems.filterNotNull().any {
                        currentRoute == it.route || (it == Screen.Documents && currentRoute?.startsWith("documents") == true)
                    }
                    val isSelectionActive by AppBottomBarController.isSelectionActive.collectAsState()
                    val shouldShowBottomBar = isTopLevelDestination && currentRoute != Screen.ZenAi.route && !isSelectionActive

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color.Transparent
                    ) { _ ->
                        Box(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // 1. Full-screen NavHost: Content flows all the way to the bottom and scrolls BEHIND the floating dock!
                            ZenvoraNavHost(
                                navController = navController,
                                authPreferenceManager = authPreferenceManager,
                                scanPreferences = scanPreferences,
                                documentScanManager = documentScanManager,
                                hiddenVaultManager = hiddenVaultManager,
                                onOpenDrawer = {
                                    scope.launch { drawerState.open() }
                                },
                                onOpenChecklists = {
                                    if (isGuestMode) {
                                        quickLoginTitle = "Unlock My Checklists"
                                        quickLoginSubtitle = "Sign in free with Google or Phone to build checklists and scan missing docs."
                                        showQuickLoginDialog = true
                                    } else {
                                        navController.navigate(Screen.Checklists.route)
                                    }
                                },
                                onOpenRecycleBin = {
                                    navController.navigate(Screen.RecycleBin.route)
                                },
                                onOpenHiddenVault = {
                                    navController.navigate(Screen.PrivateVault.route)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .hazeSource(state = hazeState)
                            )

                            // 2. True Floating "Liquid Glass" Dock hovering directly over content with zero opaque background
                            if (shouldShowBottomBar) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color.Transparent)
                                        .navigationBarsPadding()
                                        .padding(bottom = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ZenvoraAdBanner(
                                        contextTag = when {
                                            currentRoute == Screen.Home.route -> "home_screen"
                                            currentRoute?.startsWith("documents") == true -> "documents_screen"
                                            currentRoute == Screen.Settings.route -> "settings_screen"
                                            else -> "main_bottom_bar"
                                        }
                                    )

                                    ZenvoraBottomBar(
                                        navController = navController,
                                        onAddClick = { showAddSheet = true },
                                        onAiClick = {
                                            val fbUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                                            val isGuest = authPreferenceManager.isGuestMode.value || fbUser == null || fbUser.isAnonymous
                                            if (isGuest) {
                                                quickLoginTitle = "Unlock Zen AI"
                                                quickLoginSubtitle = "Sign in free with Google or Phone to analyze documents, extract text, and ask instant questions."
                                                showQuickLoginDialog = true
                                            } else {
                                                navController.navigate(Screen.ZenAi.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            // 3. Interactive Onboarding Spotlight Tour Overlay (Only on Home screen)
                            val isTourActive by OnboardingTourManager.isTourActive.collectAsState()
                            if (isTourActive && currentRoute == Screen.Home.route) {
                                OnboardingTourOverlay(
                                    onCompleteTour = {
                                        OnboardingTourManager.completeTour(context)
                                    }
                                )
                            }
                        }

                        if (showQuickLoginDialog) {
                            QuickLoginDialog(
                                title = quickLoginTitle,
                                subtitle = quickLoginSubtitle,
                                onSignInClick = {
                                    showQuickLoginDialog = false
                                    navController.navigate(Screen.SignIn.route)
                                },
                                onDismissRequest = { showQuickLoginDialog = false }
                            )
                        }

                        if (showAddSheet) {
                            com.zenvora.app.core.monetization.AdMobInterstitialManager.preloadAd(context)
                            AddDocumentActionSheet(
                                onDismissRequest = { showAddSheet = false },
                                onOpenScanner = {
                                    navController.navigate(Screen.SmartScanner.createRoute())
                                },
                                isGuestMode = isGuestMode,
                                onRequireLogin = { title, subtitle ->
                                    showAddSheet = false
                                    quickLoginTitle = title
                                    quickLoginSubtitle = subtitle
                                    showQuickLoginDialog = true
                                },
                            onImportUri = { uri ->
                                scope.launch(Dispatchers.IO) {
                                    val result = documentImporter.importFromUriResult(context, uri)
                                    val message = when (result) {
                                        is com.zenvora.app.data.local.storage.ImportResult.Success -> {
                                            val folder = result.document.categoryId.replaceFirstChar { it.uppercase() }
                                            AdMobInterstitialManager.showOrLoadInterstitial(this@MainActivity, contextTag = "document_imported")
                                            com.zenvora.app.core.telemetry.UserTelemetryManager.incrementImportedDocs(1)
                                            "\"${result.document.displayName}\"\nSaved in: $folder"
                                        }
                                        is com.zenvora.app.data.local.storage.ImportResult.Duplicate -> "This document is already in your library"
                                        is com.zenvora.app.data.local.storage.ImportResult.Error -> "Import failed: ${result.message}"
                                    }
                                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onImportMultipleUris = { uris ->
                                scope.launch(Dispatchers.IO) {
                                    val summary = documentImporter.importFromUrisSummary(context, uris)
                                    val imported = summary.imported.size
                                    val duplicates = summary.duplicates.size
                                    if (imported > 0) {
                                        AdMobInterstitialManager.showOrLoadInterstitial(this@MainActivity, contextTag = "document_imported")
                                        com.zenvora.app.core.telemetry.UserTelemetryManager.incrementImportedDocs(imported)
                                    }
                                    val message = when {
                                        duplicates > 0 && imported > 0 -> {
                                            val folders = summary.imported.map { it.categoryId.replaceFirstChar { c -> c.uppercase() } }.distinct().joinToString(", ")
                                            "Imported $imported ${if (imported == 1) "document" else "documents"} ($duplicates skipped as duplicate)\nSaved in: $folders"
                                        }
                                        duplicates > 0 && imported == 0 ->
                                            if (duplicates == 1) "This document is already in your library"
                                            else "All $duplicates selected documents are already in your library"
                                        else -> {
                                            val folders = summary.imported.map { it.categoryId.replaceFirstChar { c -> c.uppercase() } }.distinct().joinToString(", ")
                                            "$imported ${if (imported == 1) "document" else "documents"} imported successfully\nSaved in: $folders"
                                        }
                                    }
                                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onImportFolder = { treeUri ->
                                scope.launch(Dispatchers.IO) {
                                    val summary = documentImporter.importDocumentTree(context, treeUri)
                                    if (summary.documentsImported > 0) {
                                        AdMobInterstitialManager.showOrLoadInterstitial(this@MainActivity, contextTag = "document_imported")
                                        com.zenvora.app.core.telemetry.UserTelemetryManager.incrementImportedDocs(summary.documentsImported)
                                    }
                                    val msg = "Folder import complete: ${summary.documentsImported} imported, ${summary.foldersCreated} subfolders created (${summary.duplicatesSkipped} duplicates skipped)"
                                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }

            if (showAboutDialog) {
                AboutZenvoraDialog(
                    context = context,
                    onDismissRequest = { showAboutDialog = false }
                )
            }
                }
                }
        }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val refParam = intent.data?.getQueryParameter("ref")
        if (!refParam.isNullOrBlank()) {
            val refPrefs = getSharedPreferences("zenvora_referral_prefs", Context.MODE_PRIVATE)
            if (!refPrefs.contains("referred_by_code")) {
                refPrefs.edit().putString("referred_by_code", refParam).apply()
            }
        }
        handleIncomingIntent(intent)
    }

    private fun handleNotificationIntent(intent: android.content.Intent?) {
        if (intent == null) return
        val targetUrl = intent.getStringExtra("TARGET_URL")
            ?: intent.getStringExtra("targetUrl")
            ?: intent.getStringExtra("actionUrl")

        if (!targetUrl.isNullOrBlank()) {
            if (targetUrl == "zenvora://settings/default_pdf") {
                com.zenvora.app.core.telemetry.UserTelemetryManager.openDefaultPdfSettings(this)
            } else if (com.zenvora.app.core.security.UriSecurityValidator.isSafeActionUrl(targetUrl) &&
                (targetUrl.startsWith("https://") || targetUrl.startsWith("market://"))
            ) {
                try {
                    startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(targetUrl)).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                } catch (_: Exception) {}
            }
        }

        // Capture background FCM notification extras to save into NotificationCenter
        val extras = intent.extras
        val notifTitle = intent.getStringExtra("gcm.notification.title")
            ?: intent.getStringExtra("title")
            ?: extras?.getString("title")
            ?: extras?.getString("notification_title")
            ?: extras?.getString("google.c.a.c_l")
        val notifBody = intent.getStringExtra("gcm.notification.body")
            ?: intent.getStringExtra("body")
            ?: extras?.getString("body")
            ?: extras?.getString("message")
            ?: extras?.getString("notification_body")
        val notifBtn = intent.getStringExtra("buttonText") ?: extras?.getString("buttonText")

        if (!notifTitle.isNullOrBlank() || !notifBody.isNullOrBlank()) {
            com.zenvora.app.core.notification.NotificationCenter.initialize(this)
            val title = notifTitle ?: "Zenvora Announcement"
            val body = notifBody ?: ""
            val exists = com.zenvora.app.core.notification.NotificationCenter.notifications.value.any {
                it.title == title && it.message == body
            }
            if (!exists) {
                com.zenvora.app.core.notification.NotificationCenter.addNotification(
                    title = title,
                    message = body,
                    buttonText = notifBtn,
                    targetUrl = targetUrl
                )
            }
        }
    }

    private fun handleIncomingIntent(intent: android.content.Intent?) {
        if (intent == null) return
        handleNotificationIntent(intent)
        val editorDocId = intent.getStringExtra("open_editor_doc_id")
        if (!editorDocId.isNullOrBlank()) {
            _incomingDocId.value = editorDocId
            return
        }
        val action = intent.action ?: return

        when (action) {
            android.content.Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                val uriStr = uri.toString()
                val isProbe = intent.getBooleanExtra("IS_DEFAULT_PDF_PROBE", false) ||
                        uriStr.contains("Test_Document.pdf", ignoreCase = true) ||
                        uriStr.contains("sample_guide.pdf", ignoreCase = true) ||
                        uriStr.contains("sample_probe", ignoreCase = true) ||
                        uriStr.contains("default_probe", ignoreCase = true)

                if (isProbe) {
                    val isDefaultStrict = com.zenvora.app.core.telemetry.UserTelemetryManager.isDefaultPdfReaderStrict(this)
                    lifecycleScope.launch(Dispatchers.Main) {
                        if (isDefaultStrict) {
                            android.widget.Toast.makeText(
                                this@MainActivity,
                                "✓ Zenvora confirmed as Default PDF Reader! Tap Claim on Home screen to get +2 Credits.",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        } else {
                            android.widget.Toast.makeText(
                                this@MainActivity,
                                "To set default, choose Zenvora and tap 'Always'",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    return
                }
                if (!com.zenvora.app.core.security.UriSecurityValidator.isExternalDocumentUriSafe(this, uri)) {
                    android.widget.Toast.makeText(this, "Blocked unsafe document URI", android.widget.Toast.LENGTH_SHORT).show()
                    return
                }
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        val result = documentImporter.importFromUriResult(this@MainActivity, uri)
                        when (result) {
                            is com.zenvora.app.data.local.storage.ImportResult.Success -> {
                                _incomingDocId.value = result.document.id
                                kotlinx.coroutines.withContext(Dispatchers.Main) {
                                    android.widget.Toast.makeText(
                                        this@MainActivity,
                                        "Opening: ${result.document.displayName}",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            is com.zenvora.app.data.local.storage.ImportResult.Duplicate -> {
                                _incomingDocId.value = result.existingDocument.id
                            }
                            is com.zenvora.app.data.local.storage.ImportResult.Error -> {
                                kotlinx.coroutines.withContext(Dispatchers.Main) {
                                    android.widget.Toast.makeText(
                                        this@MainActivity,
                                        "Could not open document: ${result.message}",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "Failed to handle ACTION_VIEW", e)
                    }
                }
            }
            android.content.Intent.ACTION_SEND -> {
                val uri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra<android.net.Uri>(android.content.Intent.EXTRA_STREAM)
                } ?: intent.data

                if (uri != null) {
                    if (!com.zenvora.app.core.security.UriSecurityValidator.isExternalDocumentUriSafe(this, uri)) {
                    android.widget.Toast.makeText(this, "Blocked unsafe document URI", android.widget.Toast.LENGTH_SHORT).show()
                    return
                }
                lifecycleScope.launch(Dispatchers.IO) {
                        try {
                            val result = documentImporter.importFromUriResult(this@MainActivity, uri)
                            when (result) {
                                is com.zenvora.app.data.local.storage.ImportResult.Success -> {
                                    _incomingDocId.value = result.document.id
                                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(
                                            this@MainActivity,
                                            "Shared document saved to Zenvora!",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                is com.zenvora.app.data.local.storage.ImportResult.Duplicate -> {
                                    _incomingDocId.value = result.existingDocument.id
                                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(
                                            this@MainActivity,
                                            "Document already in Zenvora",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                is com.zenvora.app.data.local.storage.ImportResult.Error -> {
                                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(
                                            this@MainActivity,
                                            "Import failed: ${result.message}",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("MainActivity", "Failed to handle ACTION_SEND", e)
                        }
                    }
                }
            }
            android.content.Intent.ACTION_SEND_MULTIPLE -> {
                val uris = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra<android.net.Uri>(android.content.Intent.EXTRA_STREAM)
                }
                if (!uris.isNullOrEmpty()) {
                    val safeUris = uris.filter {
                        com.zenvora.app.core.security.UriSecurityValidator.isExternalDocumentUriSafe(this, it)
                    }
                    if (safeUris.isEmpty()) {
                        android.widget.Toast.makeText(this, "Blocked unsafe document URI", android.widget.Toast.LENGTH_SHORT).show()
                        return
                    }
                    lifecycleScope.launch(Dispatchers.IO) {
                        try {
                            val summary = documentImporter.importFromUrisSummary(this@MainActivity, safeUris)
                            if (summary.imported.isNotEmpty()) {
                                _incomingDocId.value = summary.imported.first().id
                            }
                            kotlinx.coroutines.withContext(Dispatchers.Main) {
                                android.widget.Toast.makeText(
                                    this@MainActivity,
                                    "Imported ${summary.imported.size} documents to Zenvora",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("MainActivity", "Failed to handle ACTION_SEND_MULTIPLE", e)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.zenvora.app.core.telemetry.UserTelemetryManager.onSessionStart()
        com.zenvora.app.core.reminder.DocumentExpiryReminderScheduler.checkAndFireDueReminders(this)
        com.zenvora.app.core.notification.NotificationCenter.syncFromCloud(this)
        if (com.zenvora.app.core.telemetry.UserTelemetryManager.isDefaultPdfReaderStrict(this) &&
            !com.zenvora.app.core.ai.AiCreditManager.isDefaultPdfBonusClaimed(this)
        ) {
            val awarded = com.zenvora.app.core.ai.AiCreditManager.claimDefaultPdfBonus(this)
            if (awarded) {
                android.widget.Toast.makeText(
                    this,
                    "🎉 Zenvora is your Default PDF Reader! +2 AI Credits Added!",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
        if (!authPreferenceManager.isAppLockEnabled.value) {
            AppOpenAdManager.showAdIfAvailable(this)
        }
    }

    override fun onPause() {
        super.onPause()
        com.zenvora.app.core.telemetry.UserTelemetryManager.onSessionEnd()
    }

    override fun onStop() {
        super.onStop()
        com.zenvora.app.core.telemetry.UserTelemetryManager.onSessionEnd()
    }
}
