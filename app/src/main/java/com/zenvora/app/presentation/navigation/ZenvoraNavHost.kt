package com.zenvora.app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.zenvora.app.core.config.AppConfig
import com.zenvora.app.core.util.AuthPreferenceManager
import com.zenvora.app.presentation.auth.onboarding.OnboardingScreen
import com.zenvora.app.presentation.auth.password.SetPasswordScreen
import com.zenvora.app.presentation.auth.phone.EnterMobileNumberScreen
import com.zenvora.app.presentation.auth.phone.OtpVerificationScreen
import com.zenvora.app.presentation.auth.signin.SignInScreen
import com.zenvora.app.presentation.auth.signin.SignInSuccessScreen
import com.zenvora.app.presentation.auth.unlock.UnlockScreen
import com.zenvora.app.presentation.detail.DocumentDetailScreen
import com.zenvora.app.presentation.documents.DocumentsScreen
import com.zenvora.app.presentation.home.HomeScreen
import com.zenvora.app.presentation.notification.NotificationsScreen
import com.zenvora.app.presentation.reminders.RemindersScreen
import com.zenvora.app.presentation.home.PrivateVaultScreen
import com.zenvora.app.data.local.storage.HiddenVaultManager
import com.zenvora.app.presentation.pdfviewer.PdfViewerScreen
import com.zenvora.app.presentation.settings.SettingsScreen
import com.zenvora.app.presentation.splash.SplashScreen
import com.zenvora.app.presentation.search.SearchScreen
import com.zenvora.app.presentation.ai.ZenAiScreen
import com.zenvora.app.presentation.review.ReviewDocumentsScreen
import com.zenvora.app.presentation.scan.ScanPermissionScreen
import com.zenvora.app.presentation.scan.scanner.SmartScannerScreen
import com.zenvora.app.presentation.scan.review.ScanReviewScreen
import com.zenvora.app.presentation.editor.PdfEditorScreen
import com.zenvora.app.data.scan.ScanPreferences
import com.zenvora.app.data.scan.DocumentScanManager

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import com.zenvora.app.presentation.auth.QuickLoginDialog
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

@Composable
fun ZenvoraNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    authPreferenceManager: AuthPreferenceManager? = null,
    scanPreferences: ScanPreferences? = null,
    documentScanManager: DocumentScanManager? = null,
    hiddenVaultManager: HiddenVaultManager? = null,
    onOpenDrawer: () -> Unit = {},
    onOpenChecklists: () -> Unit = {},
    onOpenRecycleBin: () -> Unit = {},
    onOpenHiddenVault: () -> Unit = {}
) {
    val context = LocalContext.current
    val authManager = authPreferenceManager ?: remember { AuthPreferenceManager(context) }
    val scanPrefs = scanPreferences ?: remember { ScanPreferences(context) }

    val getTabOrder: (String?) -> Int? = { route ->
        when {
            route == Screen.Home.route -> 0
            route?.startsWith("documents") == true -> 1
            route == Screen.ZenAi.route -> 2
            route == Screen.Settings.route -> 3
            else -> null
        }
    }

    val initialDestination = remember {
        when {
            !authManager.isOnboardingDone.value -> Screen.Onboarding.route
            !authManager.isSignedIn.value && !authManager.isGuestMode.value -> Screen.SignIn.route
            authManager.isAppLockEnabled.value && authManager.isPinSet.value -> Screen.Unlock.route
            else -> Screen.Home.route
        }
    }

    NavHost(
        navController = navController,
        startDestination = initialDestination,
        modifier = modifier,
        enterTransition = {
            val fromTab = getTabOrder(initialState.destination.route)
            val toTab = getTabOrder(targetState.destination.route)
            when {
                // Switching between bottom tabs: Natural horizontal slide based on tab order
                fromTab != null && toTab != null -> {
                    if (toTab > fromTab) {
                        slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(durationMillis = 200))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it },
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(durationMillis = 200))
                    }
                }
                // Opening Plus / Scanner Screen: Smooth slide-up from bottom
                targetState.destination.route?.startsWith("smart_scanner") == true -> {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 200))
                }
                // Forward navigation into sub-destinations (Detail, Viewer, etc.): Slide in from right
                else -> {
                    slideInHorizontally(
                        initialOffsetX = { (it * 0.90f).toInt() },
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 200))
                }
            }
        },
        exitTransition = {
            val fromTab = getTabOrder(initialState.destination.route)
            val toTab = getTabOrder(targetState.destination.route)
            when {
                // Switching between bottom tabs: Current tab slides away
                fromTab != null && toTab != null -> {
                    if (toTab > fromTab) {
                        slideOutHorizontally(
                            targetOffsetX = { -it },
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(durationMillis = 200))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(durationMillis = 200))
                    }
                }
                // Navigating to scanner: underlying screen stays steady under the slide-up
                targetState.destination.route?.startsWith("smart_scanner") == true -> {
                    fadeOut(animationSpec = tween(durationMillis = 200))
                }
                // Navigating forward to sub-destination: current screen subtly pushes left (parallax)
                else -> {
                    slideOutHorizontally(
                        targetOffsetX = { (-it * 0.25f).toInt() },
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 200))
                }
            }
        },
        popEnterTransition = {
            val fromTab = getTabOrder(initialState.destination.route)
            val toTab = getTabOrder(targetState.destination.route)
            when {
                // Popping between bottom tabs
                fromTab != null && toTab != null -> {
                    if (toTab > fromTab) {
                        slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(durationMillis = 200))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it },
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(durationMillis = 200))
                    }
                }
                // Returning from scanner
                initialState.destination.route?.startsWith("smart_scanner") == true -> {
                    fadeIn(animationSpec = tween(durationMillis = 220))
                }
                // Returning back from sub-destination: previous screen smoothly returns from left parallax
                else -> {
                    slideInHorizontally(
                        initialOffsetX = { (-it * 0.25f).toInt() },
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 200))
                }
            }
        },
        popExitTransition = {
            val fromTab = getTabOrder(initialState.destination.route)
            val toTab = getTabOrder(targetState.destination.route)
            when {
                // Popping between bottom tabs
                fromTab != null && toTab != null -> {
                    if (toTab > fromTab) {
                        slideOutHorizontally(
                            targetOffsetX = { -it },
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(durationMillis = 200))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(durationMillis = 200))
                    }
                }
                // Dismissing scanner: slides down to bottom
                initialState.destination.route?.startsWith("smart_scanner") == true -> {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 180))
                }
                // Top screen smoothly slides back out to the right (natural reverse animation)
                else -> {
                    slideOutHorizontally(
                        targetOffsetX = { (it * 0.90f).toInt() },
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 200))
                }
            }
        }
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onSplashFinished = {
                    val destination = when {
                        !authManager.isOnboardingDone.value -> Screen.Onboarding.route
                        !authManager.isSignedIn.value && !authManager.isGuestMode.value -> Screen.SignIn.route
                        authManager.isAppLockEnabled.value && authManager.isPinSet.value -> Screen.Unlock.route
                        else -> Screen.Home.route
                    }
                    navController.navigate(destination) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToDocuments = { categoryId ->
                    navController.navigate(Screen.Documents.createRoute(categoryId = categoryId))
                },
                onNavigateToFolder = { folderId ->
                    navController.navigate(Screen.Documents.createRoute(folderId = folderId))
                },
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.PdfPageGallery.createRoute(docId))
                },
                onNavigateToReview = {
                    navController.navigate(Screen.ReviewDocuments.route)
                },
                onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfViewer.createRoute(docId))
                },
                onOpenSmartScanner = {
                    navController.navigate(Screen.SmartScanner.createRoute())
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onOpenDrawer = onOpenDrawer,
                onOpenChecklists = onOpenChecklists,
                onOpenReminders = {
                    navController.navigate(Screen.Reminders.route)
                },
                onOpenRecycleBin = onOpenRecycleBin,
                onOpenHiddenVault = onOpenHiddenVault,
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                isGuestMode = authPreferenceManager?.isGuestMode?.value == true,
                onNavigateToSignIn = {
                    navController.navigate(Screen.SignIn.route)
                }
            )
        }

        composable(Screen.Notifications.route) {
            NotificationsScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenReminders = {
                    val isGuest = authManager.isGuestMode.value || com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
                    if (!isGuest) {
                        navController.navigate(Screen.Reminders.route)
                    }
                },
                onOpenChecklists = {
                    val isGuest = authManager.isGuestMode.value || com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
                    if (!isGuest) {
                        navController.navigate(Screen.Checklists.route)
                    }
                }
            )
        }

        composable(Screen.ZenAi.route) {
            val isGuest = authManager.isGuestMode.value || com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
            if (isGuest) {
                var showGuestLogin by remember { mutableStateOf(true) }
                if (showGuestLogin) {
                    QuickLoginDialog(
                        title = "Unlock Xpeartz AI",
                        subtitle = "Sign in free with Google or Phone to analyze documents, extract text, and ask instant questions.",
                        featureIcon = Icons.Default.AutoAwesome,
                        onSignInClick = {
                            showGuestLogin = false
                            navController.popBackStack()
                            navController.navigate(Screen.SignIn.route)
                        },
                        onDismissRequest = {
                            showGuestLogin = false
                            navController.popBackStack()
                        }
                    )
                }
            } else {
                ZenAiScreen(
                    onNavigateToDetail = { docId ->
                        navController.navigate(Screen.PdfPageGallery.createRoute(docId))
                    },
                    onOpenPdfViewer = { docId ->
                        navController.navigate(Screen.PdfViewer.createRoute(docId))
                    },
                    onLaunchScanner = {
                        navController.navigate(Screen.SmartScanner.route)
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }

        composable(Screen.Search.route) {
            SearchScreen(
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.PdfPageGallery.createRoute(docId))
                },
                onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfPageGallery.createRoute(docId))
                }
            )
        }

        composable(
            route = Screen.Documents.routeWithArgs,
            arguments = listOf(
                navArgument("categoryId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("folderId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getString("categoryId")
            val folderId = backStackEntry.arguments?.getString("folderId")
            DocumentsScreen(
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.PdfPageGallery.createRoute(docId))
                },
                onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfViewer.createRoute(docId))
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                },
                initialCategoryId = categoryId,
                initialFolderId = folderId
            )
        }


        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateToAuth = {
                    navController.navigate(Screen.SignIn.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToSetPassword = {
                    navController.navigate(Screen.SetPassword.route)
                },
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                },
                onStartTour = {
                    com.zenvora.app.core.util.OnboardingTourManager.startTourManually()
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Screen.DocumentDetail.route,
            arguments = listOf(
                navArgument("documentId") {
                    type = NavType.StringType
                }
            )
        ) {
            DocumentDetailScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfViewer.createRoute(docId))
                },
                onOpenPdfEditor = { docId ->
                    navController.navigate(Screen.PdfEditor.createRoute(docId, 0))
                },
                onNavigateToSignIn = {
                    navController.navigate(Screen.SignIn.route)
                }
            )
        }

        composable(
            route = Screen.PdfPageGallery.route,
            arguments = listOf(
                navArgument("documentId") {
                    type = NavType.StringType
                }
            )
        ) {
            com.zenvora.app.presentation.gallery.PdfPageGalleryScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenFullViewer = { docId ->
                    navController.navigate(Screen.PdfViewer.createRoute(docId))
                },
                onOpenPdfEditor = { docId, pageIndex ->
                    navController.navigate(Screen.PdfEditor.createRoute(docId, pageIndex))
                },
                onNavigateToSignIn = {
                    navController.navigate(Screen.SignIn.route)
                }
            )
        }

        composable(
            route = Screen.PdfViewer.route,
            arguments = listOf(
                navArgument("documentId") {
                    type = NavType.StringType
                }
            )
        ) {
            PdfViewerScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenPdfEditor = { docId ->
                    navController.navigate(Screen.PdfEditor.createRoute(docId))
                }
            )
        }

        composable(Screen.SmartScanner.route) {
            SmartScannerScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToReview = {
                    navController.navigate(Screen.ScanReview.createRoute())
                }
            )
        }

        composable(Screen.ScanReview.route) {
            ScanReviewScreen(
                onNavigateBackToScanner = { navController.popBackStack() },
                onSaveCompleted = { docId ->
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                    }
                },
                onDiscardSession = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.PdfEditor.route,
            arguments = listOf(
                navArgument("documentId") {
                    type = NavType.StringType
                },
                navArgument("initialPage") {
                    type = NavType.IntType
                    defaultValue = 0
                }
            )
        ) {
            PdfEditorScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSaveSuccess = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.ReviewDocuments.route) {
            ReviewDocumentsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinishOnboarding = {
                    authManager.setOnboardingDone(true)
                    navController.navigate(Screen.SignIn.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.SignIn.route) {
            SignInScreen(
                onSignInSuccess = {
                    authManager.setSignedIn(true)
                    navController.navigate(Screen.SignInSuccess.route) {
                        popUpTo(Screen.SignIn.route) { inclusive = true }
                    }
                },
                onContinueAsGuest = {
                    authManager.setGuestMode(true)
                    com.zenvora.app.core.telemetry.UserTelemetryManager.ensureGuestSessionSynced(context)
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.SignIn.route) { inclusive = true }
                    }
                },
                onNavigateToPhoneAuth = {
                    navController.navigate(Screen.EnterMobileNumber.route)
                },
                enablePhoneAuth = true
            )
        }

        composable(Screen.EnterMobileNumber.route) {
            EnterMobileNumberScreen(
                onNavigateBack = { navController.popBackStack() },
                onSendOtp = { phoneNumber ->
                    navController.navigate(Screen.OtpVerification.createRoute(phoneNumber))
                },
                onContinueAsGuest = {
                    authManager.setGuestMode(true)
                    com.zenvora.app.core.telemetry.UserTelemetryManager.ensureGuestSessionSynced(context)
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.SignIn.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.OtpVerification.route,
            arguments = listOf(
                navArgument("phoneNumber") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val phoneNumber = backStackEntry.arguments?.getString("phoneNumber") ?: ""
            OtpVerificationScreen(
                phoneNumber = phoneNumber,
                onNavigateBack = { navController.popBackStack() },
                onVerifySuccess = {
                    authManager.setSignedIn(true)
                    navController.navigate(Screen.SignInSuccess.route) {
                        popUpTo(Screen.SignIn.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.SignInSuccess.route) {
            SignInSuccessScreen(
                onContinueToSetPassword = {
                    navController.navigate(Screen.SetPassword.route) {
                        popUpTo(Screen.SignInSuccess.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.SetPassword.route) {
            SetPasswordScreen(
                onPasswordSet = { pin, biometric ->
                    authManager.savePin(pin)
                    authManager.setBiometricEnabled(biometric)
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.SetPassword.route) { inclusive = true }
                    }
                },
                onSkip = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.SetPassword.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Unlock.route) {
            UnlockScreen(
                onUnlockSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Unlock.route) { inclusive = true }
                    }
                },
                onVerifyPin = { authManager.verifyPin(it) },
                onResetPinWithGoogle = {
                    navController.navigate(Screen.SetPassword.route) {
                        popUpTo(Screen.Unlock.route) { inclusive = true }
                    }
                },
                onForgotPassword = {
                    navController.navigate(Screen.SignIn.route)
                },
                isBiometricEnabled = authManager.isBiometricEnabled.value,
                targetPinLength = authManager.getStoredPinLength()
            )
        }

        composable(Screen.PrivateVault.route) {
            val vaultManager = hiddenVaultManager
            if (vaultManager != null) {
                PrivateVaultScreen(
                    authPreferenceManager = authManager,
                    hiddenVaultManager = vaultManager,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfViewer.createRoute(docId))
                }
                )
            }
        }

        composable(Screen.ScanPermission.route) {
            ScanPermissionScreen(
                scanPreferences = scanPrefs,
                documentScanManager = documentScanManager,
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.ScanPermission.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Reminders.route) {
            val isGuest = authManager.isGuestMode.value || com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
            if (isGuest) {
                var showGuestLogin by remember { mutableStateOf(true) }
                if (showGuestLogin) {
                    QuickLoginDialog(
                        title = "Unlock Smart Reminders",
                        subtitle = "Sign in free with Google or Phone to set document expiry reminders and AI renewal scans.",
                        featureIcon = Icons.Default.AutoAwesome,
                        onSignInClick = {
                            showGuestLogin = false
                            navController.popBackStack()
                            navController.navigate(Screen.SignIn.route)
                        },
                        onDismissRequest = {
                            showGuestLogin = false
                            navController.popBackStack()
                        }
                    )
                }
            } else {
                RemindersScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenDocument = { docId ->
                        navController.navigate(Screen.DocumentDetail.createRoute(docId))
                    }
                )
            }
        }

        composable(Screen.Checklists.route) {
            val isGuest = authManager.isGuestMode.value || com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null
            if (isGuest) {
                var showGuestLogin by remember { mutableStateOf(true) }
                if (showGuestLogin) {
                    QuickLoginDialog(
                        title = "Unlock My Checklists",
                        subtitle = "Sign in free with Google or Phone to create checklists and detect missing documents.",
                        featureIcon = Icons.Default.AutoAwesome,
                        onSignInClick = {
                            showGuestLogin = false
                            navController.popBackStack()
                            navController.navigate(Screen.SignIn.route)
                        },
                        onDismissRequest = {
                            showGuestLogin = false
                            navController.popBackStack()
                        }
                    )
                }
            } else {
                com.zenvora.app.presentation.checklists.ChecklistsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenDocument = { docId ->
                        navController.navigate(Screen.DocumentDetail.createRoute(docId))
                    }
                )
            }
        }

        composable(Screen.RecycleBin.route) {
            com.zenvora.app.presentation.recyclebin.RecycleBinScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
