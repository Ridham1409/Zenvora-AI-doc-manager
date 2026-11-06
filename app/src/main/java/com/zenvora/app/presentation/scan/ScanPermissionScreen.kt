package com.zenvora.app.presentation.scan

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zenvora.app.core.designsystem.component.ZenvoraGradientButton
import com.zenvora.app.core.designsystem.theme.RoyalBlue
import com.zenvora.app.core.designsystem.theme.SkyCyan
import com.zenvora.app.data.scan.DocumentScanManager
import com.zenvora.app.data.scan.ScanPreferences
import kotlinx.coroutines.launch

/**
 * ScanPermissionScreen — shown once after first login, before Home.
 * Dark background #0E1424, blue gradient buttons, permission explanation cards,
 * "Allow & Scan" and "Skip for now" actions.
 */
@Composable
fun ScanPermissionScreen(
    scanPreferences: ScanPreferences,
    onNavigateToHome: () -> Unit,
    modifier: Modifier = Modifier,
    documentScanManager: DocumentScanManager? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var filesPermissionGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                true // On Android 13+, app accesses public storage via SAF/media stores or scoped directories
            } else {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    var imagesPermissionGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                true // On Android 13+, Photo Picker and SAF provide zero-permission photo selection per Google Play policy
            } else {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            imagesPermissionGranted = true
            filesPermissionGranted = true
        } else {
            val granted = permissions[Manifest.permission.READ_EXTERNAL_STORAGE] == true
            filesPermissionGranted = granted
            imagesPermissionGranted = granted
        }

        // Start scan immediately on Dispatchers.IO and navigate to Home
        scope.launch {
            documentScanManager?.scanDocuments()
        }
        onNavigateToHome()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1424))
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icon: folder_open Material Symbol
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                RoyalBlue.copy(alpha = 0.25f),
                                Color(0xFF161D33)
                            )
                        )
                    )
                    .border(1.5.dp, RoyalBlue.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = SkyCyan,
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Title
            Text(
                text = "Find your documents",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Subtitle
            Text(
                text = "Zenvora will scan your Downloads and Documents folders to organize your files. Nothing is uploaded anywhere.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = Color(0xFF8B9CB8),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(36.dp))

            // Card 1: Files & Documents
            PermissionItemCard(
                icon = Icons.Default.Description,
                title = "Files & Documents",
                reason = "To find PDFs and images",
                isGranted = filesPermissionGranted,
                accentColor = RoyalBlue
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Card 2: Photos & Images
            PermissionItemCard(
                icon = Icons.Default.Image,
                title = "Photos & Images",
                reason = "To find image documents",
                isGranted = imagesPermissionGranted,
                accentColor = SkyCyan
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Primary gradient button "Allow & Scan"
            ZenvoraGradientButton(
                text = "Allow & Scan",
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        // On Android 13+, Photo Picker is permissionless; start document scan immediately
                        scope.launch {
                            documentScanManager?.scanDocuments()
                        }
                        onNavigateToHome()
                    } else {
                        permissionLauncher.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Text link "Skip for now"
            Text(
                text = "Skip for now",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF8B9CB8),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        scanPreferences.setSkipScan(true)
                        onNavigateToHome()
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    title: String,
    reason: String,
    isGranted: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF161D33))
            .border(1.dp, Color(0xFF232D48), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.12f))
                        .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = reason,
                        fontSize = 12.sp,
                        color = Color(0xFF8B9CB8)
                    )
                }
            }

            // Status chip
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isGranted) Color(0xFF007751).copy(alpha = 0.18f)
                        else RoyalBlue.copy(alpha = 0.15f)
                    )
                    .border(
                        0.8.dp,
                        if (isGranted) Color(0xFF007751).copy(alpha = 0.4f)
                        else RoyalBlue.copy(alpha = 0.35f),
                        RoundedCornerShape(50)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isGranted) "Granted" else "Required",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGranted) Color(0xFF10B981) else SkyCyan
                )
            }
        }
    }
}
