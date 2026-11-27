package com.zenvora.app.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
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
        title = "Folders",
        unselectedIcon = Icons.Outlined.Folder,
        selectedIcon = Icons.Filled.Folder
    ) {
        const val routeWithArgs = "documents?categoryId={categoryId}&folderId={folderId}"
        fun createRoute(categoryId: String? = null, folderId: String? = null): String {
            val params = mutableListOf<String>()
            if (!categoryId.isNullOrBlank()) params.add("categoryId=$categoryId")
            if (!folderId.isNullOrBlank()) params.add("folderId=$folderId")
            return if (params.isEmpty()) "documents" else "documents?" + params.joinToString("&")
        }
    }

    data object ZenAi : Screen(
        route = "zen_ai",
        title = "Xpeartz",
        unselectedIcon = Icons.Filled.AutoAwesome,
        selectedIcon = Icons.Filled.AutoAwesome
    )

    data object Search : Screen(
        route = "search",
        title = "Search",
        unselectedIcon = Icons.Outlined.Search,
        selectedIcon = Icons.Filled.Search
    ) {
        const val routeWithArgs = "search?q={q}"
        fun createRoute(query: String? = null) = if (!query.isNullOrBlank()) "search?q=${java.net.URLEncoder.encode(query, "UTF-8")}" else "search"
    }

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

    data object PdfViewer : Screen(
        route = "pdf_viewer/{documentId}",
        title = "PDF Viewer"
    ) {
        fun createRoute(documentId: String) = "pdf_viewer/${java.net.URLEncoder.encode(documentId, "UTF-8")}"
    }

    data object PdfPageGallery : Screen(
        route = "pdf_page_gallery/{documentId}",
        title = "Page Gallery"
    ) {
        fun createRoute(documentId: String) = "pdf_page_gallery/${java.net.URLEncoder.encode(documentId, "UTF-8")}"
    }

    data object PdfEditor : Screen(
        route = "pdf_editor/{documentId}?initialPage={initialPage}",
        title = "PDF Editor"
    ) {
        fun createRoute(documentId: String, initialPage: Int = 0) =
            "pdf_editor/${java.net.URLEncoder.encode(documentId, "UTF-8")}?initialPage=$initialPage"
    }

    data object SmartScanner : Screen(
        route = "smart_scanner?folderId={folderId}",
        title = "Smart Scanner"
    ) {
        fun createRoute(folderId: String? = null) =
            if (folderId != null) "smart_scanner?folderId=${java.net.URLEncoder.encode(folderId, "UTF-8")}"
            else "smart_scanner"
    }

    data object ScanReview : Screen(
        route = "scan_review",
        title = "Review Scan"
    ) {
        fun createRoute() = "scan_review"
    }

    data object ReviewDocuments : Screen(
        route = "review_documents",
        title = "Review Documents"
    )

    data object ScanPermission : Screen(
        route = "scan_permission",
        title = "Scan Permission"
    )

    data object Splash : Screen(
        route = "splash",
        title = "Splash"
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

    data object Notifications : Screen(
        route = "notifications",
        title = "Notifications"
    )

    data object Reminders : Screen(
        route = "reminders",
        title = "My Reminders"
    )

    data object Checklists : Screen(
        route = "checklists",
        title = "My Checklists"
    )

    data object PrivateVault : Screen(
        route = "private_vault",
        title = "Private Vault"
    )

    data object RecycleBin : Screen(
        route = "recycle_bin",
        title = "Recycle Bin"
    )

    companion object {
        val bottomNavItems: List<Screen>
            get() = listOf(Home, Documents, ZenAi, Settings)
    }
}
