package com.zenvora.app.presentation.home

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpCenter
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.BuildConfig
import com.zenvora.app.R
import com.zenvora.app.core.designsystem.component.ZenvoraBrandLogo
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.component.ZenvoraLogoVariant
import com.zenvora.app.core.designsystem.component.ZenvoraUserAvatar
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.monetization.AdMobInterstitialManager
import com.zenvora.app.core.util.ReviewPromptManager
import com.zenvora.app.core.util.WebLinkHelper

/**
 * Slide-in Navigation Drawer for Zenvora Home Screen.
 * Strictly adheres to Zenvora's design system, rounded tokens, and exact menu order:
 * 1. Home
 * 2. My Folders
 * 3. My Checklists
 * 4. Import Documents
 * 5. Scan Document
 * 6. Ask with AI
 * 7. Divider
 * 8. Recycle Bin
 * 9. Divider
 * 10. Settings
 * 11. Help & Support
 * 12. Share App
 * 13. Rate Us
 * 14. About Zenvora
 */
@Composable
fun HomeNavigationDrawerContent(
    context: Context,
    onCloseDrawer: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateFolders: () -> Unit,
    onNavigateChecklists: () -> Unit,
    onImportDocuments: () -> Unit,
    onScanDocument: () -> Unit,
    onAskAi: () -> Unit,
    onRecycleBin: () -> Unit,
    onNavigateSettings: () -> Unit,
    onShowAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark
    val scrollState = rememberScrollState()
    val drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)

    val drawerGlassBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xFA0B111E), // ~98% opaque dark obsidian
                Color(0xF50D1526), // ~96% opaque deep indigo navy
                Color(0xF80A0E1A)  // ~97% solid base
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFAF8FAFC), // ~98% opaque crisp frost white
                Color(0xF5EFF6FF), // ~96% opaque luminous ice periwinkle
                Color(0xF8F1F5F9)  // ~97% smooth opaque slate
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(310.dp)
            .shadow(
                elevation = if (isDark) 0.dp else 18.dp,
                shape = drawerShape,
                ambientColor = Color(0x262563EB),
                spotColor = Color(0x1F1D4ED8)
            )
            .clip(drawerShape)
            .background(drawerGlassBrush)
            .then(
                if (isDark) {
                    Modifier.border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(listOf(Color(0x2EFFFFFF), Color(0x0AFFFFFF))),
                        shape = drawerShape
                    )
                } else {
                    Modifier.border(
                        width = 1.4.dp,
                        brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x8094A3B8))),
                        shape = drawerShape
                    )
                }
            )
    ) {
        // Specular top glossy sheen (Light mode only)
        if (!isDark) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(drawerShape)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.45f),
                            0.35f to Color.Transparent,
                            1.0f to Color.Transparent
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(vertical = 12.dp)
        ) {
            // Header: Logo, Close Button, and User Info
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZenvoraBrandLogo(
                    variant = ZenvoraLogoVariant.HORIZONTAL,
                    modifier = Modifier
                        .height(38.dp)
                        .width(160.dp),
                    contentDescription = "Zenvora"
                )

                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0x24FFFFFF) else Color(0x59FFFFFF))
                        .border(1.dp, if (isDark) Color(0x33FFFFFF) else Color(0x80FFFFFF), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Menu",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // User Profile Snippet Card (tactile frosted glass)
            val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            val userName = currentUser?.displayName ?: "Zenvora User"
            val userEmail = currentUser?.email ?: "On-Device Storage Active"
            val userPhoto = currentUser?.photoUrl?.toString()

            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                ZenvoraCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    level = ZenvoraElevationLevel.LEVEL_1,
                    onClick = {
                        onCloseDrawer()
                        onNavigateSettings()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ZenvoraUserAvatar(
                            photoUrl = userPhoto,
                            displayName = userName,
                            email = userEmail,
                            size = 40.dp,
                            showOnlineDot = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 1. Home
            DrawerMenuItem(
                icon = Icons.Default.Home,
                title = "Home",
                isSelected = true,
                onClick = {
                    onCloseDrawer()
                    onNavigateHome()
                }
            )

            // 2. My Folders
            DrawerMenuItem(
                icon = Icons.Default.Folder,
                title = "My Folders",
                onClick = {
                    onCloseDrawer()
                    onNavigateFolders()
                }
            )

            // 3. My Checklists
            DrawerMenuItem(
                icon = Icons.Default.Checklist,
                title = "My Checklists",
                onClick = {
                    onCloseDrawer()
                    onNavigateChecklists()
                }
            )

            // 4. Import Documents
            DrawerMenuItem(
                icon = Icons.Default.UploadFile,
                title = "Import Documents",
                onClick = {
                    onCloseDrawer()
                    onImportDocuments()
                }
            )

            // 5. Scan Document
            DrawerMenuItem(
                icon = Icons.Default.DocumentScanner,
                title = "Scan Document",
                onClick = {
                    onCloseDrawer()
                    onScanDocument()
                }
            )

            // 6. Ask with AI (Official Xpeartz Logo)
            DrawerMenuItem(
                painter = painterResource(id = R.drawable.xpeartz_symbol),
                title = "Ask with AI",
                iconTint = PrimaryAccent,
                onClick = {
                    onCloseDrawer()
                    onAskAi()
                }
            )

            // 7. Divider
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            // 8. Recycle Bin
            DrawerMenuItem(
                icon = Icons.Default.DeleteSweep,
                title = "Recycle Bin",
                onClick = {
                    onCloseDrawer()
                    onRecycleBin()
                }
            )

            // 9. Divider
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            // 10. Settings
            DrawerMenuItem(
                icon = Icons.Default.Tune,
                title = "Settings",
                onClick = {
                    onCloseDrawer()
                    onNavigateSettings()
                }
            )

            // 11. Help & Support
            DrawerMenuItem(
                icon = Icons.AutoMirrored.Filled.HelpCenter,
                title = "Help & Support",
                onClick = {
                    onCloseDrawer()
                    openHelpEmail(context)
                }
            )

            // 12. Refer a Friend & Get +5 Credits
            DrawerMenuItem(
                icon = Icons.Default.Share,
                title = "Refer Friend & Get +5 Credits",
                subtitle = "When your friend uploads first document",
                iconTint = PrimaryAccent,
                onClick = {
                    onCloseDrawer()
                    shareApp(context)
                }
            )

            // 13. Rate Us
            DrawerMenuItem(
                icon = Icons.Default.StarRate,
                title = "Rate Us",
                iconTint = Color(0xFFF59E0B),
                onClick = {
                    onCloseDrawer()
                    rateApp(context)
                }
            )

            // 14. About Zenvora
            DrawerMenuItem(
                icon = Icons.Default.Info,
                title = "About Zenvora",
                onClick = {
                    onCloseDrawer()
                    onShowAbout()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Footer branding
            Text(
                text = "Zenvora v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = colors.textSecondary.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun DrawerMenuItem(
    icon: ImageVector? = null,
    painter: androidx.compose.ui.graphics.painter.Painter? = null,
    title: String,
    subtitle: String? = null,
    isSelected: Boolean = false,
    iconTint: Color? = null,
    onClick: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val effectiveTint = when {
        isSelected -> PrimaryAccent
        iconTint != null -> iconTint
        else -> colors.textSecondary
    }

    val backgroundColor = if (isSelected) PrimaryAccent.copy(alpha = 0.14f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .then(
                if (isSelected) {
                    Modifier.border(1.dp, PrimaryAccent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (painter != null) {
            Icon(
                painter = painter,
                contentDescription = null,
                tint = effectiveTint,
                modifier = Modifier.size(21.dp)
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = effectiveTint,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp
                ),
                color = if (isSelected) PrimaryAccent else colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp
                    ),
                    color = colors.textSecondary
                )
            }
        }
    }
}

/**
 * Triggers native Android system share sheet for sharing the app with the verified Play Store link.
 */
fun shareApp(context: Context) {
    val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: "user"
    val referralUrl = "https://play.google.com/store/apps/details?id=com.xpeartz.zenvora&referrer=utm_source%3Dzenvora%26utm_campaign%3D$uid"
    val shareIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(
            Intent.EXTRA_TEXT,
            "Manage, scan, and chat with your documents using on-device AI on Zenvora!\n\nUse my invite link to install Zenvora and unlock AI Document Chat:\n👉 $referralUrl"
        )
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(shareIntent, "Refer a Friend & Get +5 Credits"))
}

/**
 * Opens the official Zenvora Google Play Store listing directly, falling back to browser if app unavailable.
 */
fun rateApp(context: Context) {
    val activity = AdMobInterstitialManager.findActivity(context)
    if (activity != null) {
        ReviewPromptManager.launchReviewFlow(activity)
    } else {
        ReviewPromptManager.openPlayStore(context)
    }
}

/**
 * Launches the email client for user feedback & bug reporting.
 */
fun openHelpEmail(context: Context) {
    val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:help@xpeartz.com")
        putExtra(
            Intent.EXTRA_SUBJECT,
            "Zenvora Help & Support (v${BuildConfig.VERSION_NAME})"
        )
        putExtra(
            Intent.EXTRA_TEXT,
            "\n\n---\nApp: Zenvora v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})\nAndroid: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})\nDevice: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
        )
    }
    try {
        context.startActivity(Intent.createChooser(emailIntent, "Send Feedback & Support"))
    } catch (_: Exception) {
        Toast.makeText(context, "Contact: help@xpeartz.com", Toast.LENGTH_LONG).show()
    }
}
