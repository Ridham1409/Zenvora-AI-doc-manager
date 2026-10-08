package com.zenvora.app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.zenvora.app.presentation.detail.DocumentDetailScreen
import com.zenvora.app.presentation.documents.DocumentsScreen
import com.zenvora.app.presentation.home.HomeScreen
import com.zenvora.app.presentation.pdfviewer.PdfViewerScreen
import com.zenvora.app.presentation.settings.SettingsScreen
import com.zenvora.app.presentation.splash.SplashScreen
import com.zenvora.app.presentation.tools.ToolsScreen
import com.zenvora.app.presentation.tools.compressor.CompressorScreen
import com.zenvora.app.presentation.tools.imagetopdf.ImageToPdfScreen

@Composable
fun ZenvoraNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onSplashFinished = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToDocuments = { categoryId ->
                    navController.navigate(Screen.Documents.createRoute(categoryId))
                },
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(docId))
                },
                onNavigateToCompressor = {
                    navController.navigate(Screen.Compressor.route)
                },
                onNavigateToImageToPdf = {
                    navController.navigate(Screen.ImageToPdf.route)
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
                }
            )
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getString("categoryId")
            DocumentsScreen(
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(docId))
                },
                onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfViewer.createRoute(docId))
                },
                initialCategoryId = categoryId
            )

        }

        composable(Screen.Tools.route) {
            ToolsScreen(
                onNavigateToCompressor = {
                    navController.navigate(Screen.Compressor.route)
                },
                onNavigateToImageToPdf = {
                    navController.navigate(Screen.ImageToPdf.route)
                },
                onNavigateToGovtUpload = {
                    navController.navigate(Screen.GovernmentUpload.route)
                },
                onNavigateToCropResize = {
                    navController.navigate(Screen.CropResize.route)
                }
            )
        }

        composable(Screen.GovernmentUpload.route) {
            CompressorScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(docId))
                }
            )
        }

        composable(Screen.CropResize.route) {
            com.zenvora.app.presentation.tools.CropResizeScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen()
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
                }
            )
        }

        composable(Screen.Compressor.route) {
            CompressorScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(docId))
                }
            )
        }

        composable(Screen.ImageToPdf.route) {
            ImageToPdfScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToDetail = { docId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(docId))
                },
                onOpenPdfViewer = { docId ->
                    navController.navigate(Screen.PdfViewer.createRoute(docId))
                }
            )
        }
    }
}
