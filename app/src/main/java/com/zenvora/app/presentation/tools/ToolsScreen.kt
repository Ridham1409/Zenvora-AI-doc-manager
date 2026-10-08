package com.zenvora.app.presentation.tools

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraPillChip
import com.zenvora.app.core.designsystem.component.ZenvoraSearchField
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.TextPrimaryDark
import com.zenvora.app.core.designsystem.theme.TextPrimaryLight
import com.zenvora.app.core.designsystem.theme.TextSecondaryDark
import com.zenvora.app.core.designsystem.theme.TextSecondaryLight

private data class ToolItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String, // "convert", "organize", "security"
    val icon: ImageVector,
    val gradientColors: List<Color>,
    val badgeText: String,
    val chipTags: List<String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(
    onNavigateToCompressor: () -> Unit,
    onNavigateToImageToPdf: () -> Unit,
    onNavigateToGovtUpload: () -> Unit = onNavigateToCompressor,
    onNavigateToCropResize: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("all") }

    // Launcher for PDF operations (e.g. Merge, Split, PDF to Image)
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            Toast.makeText(context, "${uris.size} PDF files selected. Processing locally...", Toast.LENGTH_SHORT).show()
        }
    }

    val tools = remember {
        listOf(
            ToolItem(
                id = "jpg_to_pdf",
                title = "JPG to PDF",
                description = "Convert single or multiple images into a clean, standard A4 PDF document.",
                category = "convert",
                icon = Icons.Default.Image,
                gradientColors = listOf(PrimaryAccent, SecondaryAccent),
                badgeText = "Instant",
                chipTags = listOf("Multi-select", "Auto Margin")
            ),
            ToolItem(
                id = "govt_upload",
                title = "Government Upload",
                description = "Preset 20KB, 50KB, 100KB, 200KB compression for government & exam portals.",
                category = "security",
                icon = Icons.Default.Compress,
                gradientColors = listOf(Color(0xFF006684), Color(0xFF5FD0FE)),
                badgeText = "Govt Presets",
                chipTags = listOf("20/50/100/200 KB", "Exact Target")
            ),
            ToolItem(
                id = "pdf_to_jpg",
                title = "PDF to JPG",
                description = "Extract pages or convert high-res images from PDF with zero quality loss.",
                category = "convert",
                icon = Icons.Default.PhotoLibrary,
                gradientColors = listOf(Color(0xFF2D5FD8), Color(0xFF68D3FF)),
                badgeText = "300 DPI",
                chipTags = listOf("ZIP Archive", "Batch Export")
            ),
            ToolItem(
                id = "merge_pdf",
                title = "Merge PDF",
                description = "Combine multiple PDF files in custom order with page count pre-calculated.",
                category = "organize",
                icon = Icons.AutoMirrored.Filled.CallMerge,
                gradientColors = listOf(Color(0xFF006684), Color(0xFFBEE9FF)),
                badgeText = "Drag & Drop",
                chipTags = listOf("Reorder Sheets", "Auto Count")
            ),
            ToolItem(
                id = "split_pdf",
                title = "Split PDF",
                description = "Extract pages, split by range, or burst document into individual sheets.",
                category = "organize",
                icon = Icons.AutoMirrored.Filled.CallSplit,
                gradientColors = listOf(Color(0xFF005C3E), Color(0xFF4EDEA3)),
                badgeText = "Range Mode",
                chipTags = listOf("Page Picker", "Custom Ranges")
            ),
            ToolItem(
                id = "compress_pdf",
                title = "Compress PDF",
                description = "Reduce PDF size (Low, Medium, Extreme or Target KB) while keeping text crisp.",
                category = "security",
                icon = Icons.Default.Compress,
                gradientColors = listOf(PrimaryAccent, Color(0xFF2552C7)),
                badgeText = "Up to 85%",
                chipTags = listOf("DPI Presets", "Target KB")
            ),
            ToolItem(
                id = "crop_resize",
                title = "Crop & Straighten",
                description = "Intelligent edge detection, perspective correction, and automatic de-skewing.",
                category = "organize",
                icon = Icons.Default.CropRotate,
                gradientColors = listOf(Color(0xFF006684), PrimaryAccent),
                badgeText = "On-Device AI",
                chipTags = listOf("Corner Pins", "Aspect Ratios")
            )
        )
    }

    val filteredTools = remember(searchQuery, selectedCategory) {
        tools.filter { item ->
            val matchesCategory = selectedCategory == "all" || item.category == selectedCategory
            val matchesSearch = searchQuery.isBlank() ||
                    item.title.contains(searchQuery, ignoreCase = true) ||
                    item.description.contains(searchQuery, ignoreCase = true) ||
                    item.chipTags.any { it.contains(searchQuery, ignoreCase = true) }
            matchesCategory && matchesSearch
        }
    }

    ZenvoraBackground {
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 88.dp) // clearance for bottom nav bar
            ) {
                // Header (matching PDF Studio in pdf_tools_hub_refined_v1)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimaryAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Zenvora",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) TextPrimaryDark else TextPrimaryLight,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "PDF STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryAccent,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Offline",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF10B981)
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Title & Statement
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "PDF Studio & Utilities",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color(0xFF007751),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Works offline • Files stay on your phone",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF007751)
                                )
                            }
                        }
                    }

                    // 100% On-Device Engine Banner Widget
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                            PrimaryAccent.copy(alpha = 0.08f)
                                        )
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF007751)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "100% On-Device Engine",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(0xFF83FFC6))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Active",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF005236)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "No file size limit • Ultra-fast local execution",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Search / Filter Input Bar
                    item {
                        ZenvoraSearchField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholderText = "Search tools (e.g. compress, merge, crop)...",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Category Filter Pills
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryFilterPill(
                                label = "All (${tools.size})",
                                isSelected = selectedCategory == "all",
                                onClick = { selectedCategory = "all" },
                                modifier = Modifier.weight(1f)
                            )
                            CategoryFilterPill(
                                label = "Conversions",
                                isSelected = selectedCategory == "convert",
                                onClick = { selectedCategory = "convert" },
                                modifier = Modifier.weight(1f)
                            )
                            CategoryFilterPill(
                                label = "Page Ops",
                                isSelected = selectedCategory == "organize",
                                onClick = { selectedCategory = "organize" },
                                modifier = Modifier.weight(1f)
                            )
                            CategoryFilterPill(
                                label = "Optimization",
                                isSelected = selectedCategory == "security",
                                onClick = { selectedCategory = "security" },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Tool Cards List
                    items(filteredTools, key = { it.id }) { tool ->
                        ToolCardItem(
                            tool = tool,
                            onClick = {
                                when (tool.id) {
                                    "jpg_to_pdf" -> onNavigateToImageToPdf()
                                    "govt_upload" -> onNavigateToGovtUpload()
                                    "compress_pdf" -> onNavigateToCompressor()
                                    "crop_resize" -> onNavigateToCropResize()
                                    "pdf_to_jpg", "merge_pdf", "split_pdf" -> {
                                        pdfPickerLauncher.launch(arrayOf("application/pdf"))
                                    }
                                    else -> onNavigateToImageToPdf()
                                }
                            }
                        )
                    }

                    // Studio Tip / Delight Card
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(PrimaryAccent)
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TipsAndUpdates,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Need a Quick Scan?",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Use the center '+' button for instant camera capture.",
                                            fontSize = 12.sp,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (isSelected) PrimaryAccent else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ToolCardItem(
    tool: ToolItem,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()

    ZenvoraCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(colors = tool.gradientColors)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(PrimaryAccent.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = tool.badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryAccent
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) TextPrimaryDark else TextPrimaryLight
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = PrimaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) TextSecondaryDark else TextSecondaryLight,
                    lineHeight = 18.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tool.chipTags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = tag,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
