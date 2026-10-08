package com.zenvora.app.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val title: String,
    val unselectedIcon: ImageVector = Icons.Outlined.Folder,
    val selectedIcon: ImageVector = Icons.Filled.Folder
) {
    data object Home : Screen(
        route = "home",
        title = "Home",
        unselectedIcon = Icons.Outlined.GridView,
        selectedIcon = Icons.Filled.GridView
    )

    data object Documents : Screen(
        route = "documents",
        title = "Files",
        unselectedIcon = Icons.Outlined.Folder,
        selectedIcon = Icons.Filled.Folder
    ) {
        const val routeWithArgs = "documents?categoryId={categoryId}"
        fun createRoute(categoryId: String? = null) = if (categoryId != null) "documents?categoryId=$categoryId" else "documents"
    }

    data object Tools : Screen(
        route = "tools",
        title = "Tools",
        unselectedIcon = Icons.Outlined.Build,
        selectedIcon = Icons.Filled.Build
    )

    data object Settings : Screen(
        route = "settings",
        title = "Settings",
        unselectedIcon = Icons.Outlined.Tune,
        selectedIcon = Icons.Filled.Tune
    )

    // Sub-destinations
    data object DocumentDetail : Screen(
        route = "document_detail/{documentId}",
        title = "Document Detail"
    ) {
        fun createRoute(documentId: String) = "document_detail/$documentId"
    }

    data object Compressor : Screen(
        route = "tools/compressor",
        title = "Target KB Compressor"
    )

    data object ImageToPdf : Screen(
        route = "tools/image_to_pdf",
        title = "Image to PDF"
    )

    data object PdfViewer : Screen(
        route = "pdf_viewer/{documentId}",
        title = "PDF Viewer"
    ) {
        fun createRoute(documentId: String) = "pdf_viewer/$documentId"
    }

    data object Splash : Screen(
        route = "splash",
        title = "Splash"
    )

    data object GovernmentUpload : Screen(
        route = "tools/govt_upload",
        title = "Government Upload"
    )

    data object CropResize : Screen(
        route = "tools/crop_resize",
        title = "Crop & Resize"
    )

    data object Onboarding : Screen(
        route = "onboarding",
        title = "Welcome"
    )

    data object SignIn : Screen(
        route = "sign_in",
        title = "Sign In"
    )

    data object SignInSuccess : Screen(
        route = "sign_in_success",
        title = "All Set"
    )

    data object SetPassword : Screen(
        route = "set_password",
        title = "App Password"
    )

    data object Unlock : Screen(
        route = "unlock",
        title = "Unlock Zenvora"
    )

    data object EnterMobileNumber : Screen(
        route = "enter_mobile_number",
        title = "Mobile Number"
    )

    data object OtpVerification : Screen(
        route = "otp_verification/{phoneNumber}",
        title = "OTP Verification"
    ) {
        fun createRoute(phoneNumber: String) = "otp_verification/${android.net.Uri.encode(phoneNumber)}"
    }

    companion object {
        val bottomNavItems = listOf(Home, Documents, Tools, Settings)
    }
}

