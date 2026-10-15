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

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally

@Composable
fun ZenvoraNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    authPreferenceManager: AuthPreferenceManager? = null,
    scanPreferences: ScanPreferences? = null,
    documentScanManager: DocumentScanManager? = null
) {
    val context = LocalContext.current
    val authManager = authPreferenceManager ?: remember { AuthPreferenceManager(context) }
    val scanPrefs = scanPreferences ?: remember { ScanPreferences(context) }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { (it * 0.12f).toInt() },
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(durationMillis = 280))
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { (-it * 0.12f).toInt() },
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(durationMillis = 220))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { (-it * 0.12f).toInt() },
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(durationMillis = 280))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { (it * 0.12f).toInt() },
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(durationMillis = 220))
        }
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onSplashFinished = {
                    val destination = when {
                        !authManager.isOnboardingDone.value -> Screen.Onboarding.route
                        !authManager.isSignedIn.value -> Screen.SignIn.route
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
                    navController.navigate(Screen.DocumentDetail.createRoute(docId))
                },
                onNavigateToReview = {
                    navController.navigate(Screen.ReviewDocuments.route)
                },
                onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfPageGallery.createRoute(docId))
                },
                onOpenSmartScanner = {
                    navController.navigate(Screen.SmartScanner.createRoute())
                }
            )
        }

        composable(Screen.ZenAi.route) {
            ZenAiScreen(
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(docId))
                },
                onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfPageGallery.createRoute(docId))
                }
            )
        }

        composable(Screen.Search.route) {
            SearchScreen(
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(docId))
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
                    navController.navigate(Screen.DocumentDetail.createRoute(docId))
                },
                onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfPageGallery.createRoute(docId))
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
                    navController.navigate(Screen.PdfPageGallery.createRoute(docId))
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
                onOpenPdfEditor = { docId ->
                    navController.navigate(Screen.PdfEditor.createRoute(docId))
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
                isBiometricEnabled = authManager.isBiometricEnabled.value,
                targetPinLength = authManager.getStoredPinLength()
            )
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
    }
}
