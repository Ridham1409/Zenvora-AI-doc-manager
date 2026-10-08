package com.zenvora.app.presentation.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.component.SectionHeader
import com.zenvora.app.core.designsystem.component.ToolCard
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.theme.DocAccentGovernment
import com.zenvora.app.core.designsystem.theme.DocAccentImage
import com.zenvora.app.core.designsystem.theme.DocAccentPdf
import com.zenvora.app.core.designsystem.theme.ZenvoraSpacing
import com.zenvora.app.core.designsystem.theme.ZenvoraTeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(
    onNavigateToCompressor: () -> Unit,
    onNavigateToImageToPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    ZenvoraBackground {
        Column(modifier = modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Document Tools",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Local, fast, and privacy-first utilities",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                )
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = ZenvoraSpacing.m, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // PDF TOOLS
                item {
                    SectionHeader(title = "PDF Utilities")
                    Spacer(modifier = Modifier.height(2.dp))
                }

                item {
                    ToolCard(
                        title = "Image → PDF",
                        description = "Combine photos and scans into a clean multi-page PDF document",
                        icon = Icons.Default.PictureAsPdf,
                        accentColor = DocAccentPdf,
                        onClick = onNavigateToImageToPdf
                    )
                }

                item {
                    ToolCard(
                        title = "Merge PDF Documents",
                        description = "Combine multiple PDF files into one ordered document",
                        icon = Icons.AutoMirrored.Filled.MergeType,
                        accentColor = DocAccentPdf,
                        onClick = onNavigateToImageToPdf
                    )
                }

                item {
                    ToolCard(
                        title = "Split & Extract Pages",
                        description = "Extract selected pages or split PDF into separate files",
                        icon = Icons.AutoMirrored.Filled.CallSplit,
                        accentColor = DocAccentPdf,
                        onClick = onNavigateToImageToPdf
                    )
                }

                item {
                    ToolCard(
                        title = "Rotate PDF Pages",
                        description = "Fix page orientation and rotate skewed documents",
                        icon = Icons.AutoMirrored.Filled.RotateRight,
                        accentColor = DocAccentPdf,
                        onClick = onNavigateToImageToPdf
                    )
                }

                item {
                    ToolCard(
                        title = "PDF → High-Res Images",
                        description = "Extract pages from PDF into separate JPEG or PNG images",
                        icon = Icons.Default.Collections,
                        accentColor = DocAccentPdf,
                        onClick = onNavigateToImageToPdf
                    )
                }

                // IMAGE TOOLS
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionHeader(title = "Image & Compression")
                    Spacer(modifier = Modifier.height(2.dp))
                }

                item {
                    ToolCard(
                        title = "Target KB Compressor",
                        description = "Compress images to exact file sizes (e.g., <50KB, <100KB) with zero quality loss",
                        icon = Icons.Outlined.Compress,
                        accentColor = ZenvoraTeal,
                        onClick = onNavigateToCompressor
                    )
                }

                item {
                    ToolCard(
                        title = "Resize Image Dimensions",
                        description = "Scale pixel width & height while preserving natural aspect ratio",
                        icon = Icons.Default.AspectRatio,
                        accentColor = DocAccentImage,
                        onClick = onNavigateToCompressor
                    )
                }

                // GOVERNMENT PRESETS
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionHeader(title = "Official & Portal Presets")
                    Spacer(modifier = Modifier.height(2.dp))
                }

                item {
                    ToolCard(
                        title = "Government Upload Presets",
                        description = "Pre-configured targets (<20KB, <50KB, <100KB) for passport and portal forms",
                        icon = Icons.Default.AccountBalance,
                        accentColor = DocAccentGovernment,
                        onClick = onNavigateToCompressor
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }
}
