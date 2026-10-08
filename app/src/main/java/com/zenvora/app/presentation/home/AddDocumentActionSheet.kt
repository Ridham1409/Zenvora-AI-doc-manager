package com.zenvora.app.presentation.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.theme.DarkCanvas
import com.zenvora.app.core.designsystem.theme.DarkSurfaceElevated
import com.zenvora.app.core.designsystem.theme.LightCanvas
import com.zenvora.app.core.designsystem.theme.LightSurfaceCard
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ShapeCard
import com.zenvora.app.core.designsystem.theme.TextPrimaryDark
import com.zenvora.app.core.designsystem.theme.TextPrimaryLight
import com.zenvora.app.core.designsystem.theme.TextSecondaryDark
import com.zenvora.app.core.designsystem.theme.TextSecondaryLight

/**
 * Add Document Action Sheet opened by Center "+" FAB:
 * Offers:
 * 1. Scan (Document Scanner)
 * 2. Import from Storage (System File Picker)
 * 3. Import from Gallery (Photo Picker)
 * 4. Photo to Exact KB (Target KB Compressor)
 * 5. Images to PDF
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDocumentActionSheet(
    onDismissRequest: () -> Unit,
    onImportUri: (Uri) -> Unit,
    onNavigateToCompressor: () -> Unit,
    onNavigateToImageToPdf: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = isSystemInDarkTheme()

    // File Pickers
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            onImportUri(it)
            onDismissRequest()
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            onImportUri(it)
            onDismissRequest()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = if (isDark) DarkSurfaceElevated else LightSurfaceCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Add Document",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        color = if (isDark) TextPrimaryDark else TextPrimaryLight
                    )
                    Text(
                        text = "Your files never leave your phone",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = if (isDark) TextSecondaryDark else TextSecondaryLight
                    )
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = if (isDark) TextSecondaryDark else TextSecondaryLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Items
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 1. Scan Document
                AddActionRow(
                    title = "Scan Document",
                    subtitle = "Capture pages with camera",
                    icon = Icons.Outlined.DocumentScanner,
                    iconColor = PrimaryAccent,
                    iconBg = if (isDark) Color(0xFF1F2D4D) else Color(0xFFDBE1FF),
                    onClick = {
                        // Open file picker or camera scanner
                        docPickerLauncher.launch(arrayOf("*/*"))
                    }
                )

                // 2. Import from Storage
                AddActionRow(
                    title = "Import from Storage",
                    subtitle = "Browse PDFs and files",
                    icon = Icons.Default.FileUpload,
                    iconColor = Color(0xFF006684),
                    iconBg = if (isDark) Color(0xFF142B38) else Color(0xFFE0F7FE),
                    onClick = {
                        docPickerLauncher.launch(arrayOf("*/*"))
                    }
                )

                // 3. Import from Gallery
                AddActionRow(
                    title = "Import from Gallery",
                    subtitle = "Pick receipts, IDs, and photos",
                    icon = Icons.Default.Image,
                    iconColor = Color(0xFF8B5CF6),
                    iconBg = if (isDark) Color(0xFF291B47) else Color(0xFFF3F0FF),
                    onClick = {
                        galleryPickerLauncher.launch("image/*")
                    }
                )

                // 4. Photo to Exact KB
                AddActionRow(
                    title = "Photo to Exact KB",
                    subtitle = "Government & exam portal compress",
                    icon = Icons.Outlined.Compress,
                    iconColor = Color(0xFF0E9F6E),
                    iconBg = if (isDark) Color(0xFF133226) else Color(0xFFDEF7EC),
                    onClick = {
                        onDismissRequest()
                        onNavigateToCompressor()
                    }
                )

                // 5. Images to PDF
                AddActionRow(
                    title = "Images to PDF",
                    subtitle = "Merge photos into single document",
                    icon = Icons.Default.PictureAsPdf,
                    iconColor = Color(0xFFE11D48),
                    iconBg = if (isDark) Color(0xFF38151E) else Color(0xFFFFE4E6),
                    onClick = {
                        onDismissRequest()
                        onNavigateToImageToPdf()
                    }
                )
            }
        }
    }
}

@Composable
private fun AddActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    iconBg: Color,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()

    ZenvoraCard(
        modifier = Modifier.fillMaxWidth(),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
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
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = if (isDark) TextPrimaryDark else TextPrimaryLight
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = if (isDark) TextSecondaryDark else TextSecondaryLight
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = if (isDark) TextSecondaryDark else TextSecondaryLight,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
