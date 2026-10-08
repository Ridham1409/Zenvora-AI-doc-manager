package com.zenvora.app.presentation.home

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.component.ZenvoraBrandLogo
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.component.ZenvoraLogoVariant
import com.zenvora.app.core.designsystem.component.ZenvoraSearchField
import com.zenvora.app.core.designsystem.theme.DarkBorderHighlight
import com.zenvora.app.core.designsystem.theme.DarkCanvas
import com.zenvora.app.core.designsystem.theme.DarkSurfaceCard
import com.zenvora.app.core.designsystem.theme.DarkSurfaceElevated
import com.zenvora.app.core.designsystem.theme.LightBorder
import com.zenvora.app.core.designsystem.theme.LightCanvas
import com.zenvora.app.core.designsystem.theme.LightSurfaceCard
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ShapeButton
import com.zenvora.app.core.designsystem.theme.ShapeCard
import com.zenvora.app.core.designsystem.theme.ShapeContainer
import com.zenvora.app.core.designsystem.theme.ShapePill
import com.zenvora.app.core.designsystem.theme.TextPrimaryDark
import com.zenvora.app.core.designsystem.theme.TextPrimaryLight
import com.zenvora.app.core.designsystem.theme.TextSecondaryDark
import com.zenvora.app.core.designsystem.theme.TextSecondaryLight
import com.zenvora.app.core.util.Formatters
import com.zenvora.app.core.util.PdfThumbnailHelper
import com.zenvora.app.data.local.db.entity.DocumentEntity
import java.util.Calendar

@Composable
fun HomeScreen(
    onNavigateToDocuments: (String?) -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToCompressor: () -> Unit,
    onNavigateToImageToPdf: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()

    // File Picker for direct import action
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.importDocument(context, it) }
    }

    // Selected Target KB Preset for Hero Resize Card
    var selectedPresetKb by remember { mutableIntStateOf(50) }

    // Dynamic greeting based on current hour
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) DarkCanvas else LightCanvas)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // 1. TOP BAR (Real Logo, Search, Lock Status, Avatar)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Real Zenvora Horizontal Wordmark Logo
                    ZenvoraBrandLogo(
                        variant = ZenvoraLogoVariant.HORIZONTAL,
                        modifier = Modifier.height(28.dp),
                        contentDescription = "Zenvora"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Offline Lock Status Button
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF005C3E).copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Offline Lock",
                                tint = Color(0xFF005C3E),
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        // User Avatar with Verified Green Badge
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(PrimaryAccent, SecondaryAccent)
                                        )
                                    )
                                    .padding(1.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(if (isDark) DarkSurfaceCard else LightSurfaceCard),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = "User Profile",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            // Verified dot
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFF22C55E))
                                    .border(1.5.dp, if (isDark) DarkCanvas else LightCanvas, CircleShape)
                            )
                        }
                    }
                }
            }

            // 2. WELCOME & SOVEREIGN OFFLINE TRUST BADGE
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$greeting, Ridham",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp
                            ),
                            color = if (isDark) TextPrimaryDark else TextPrimaryLight
                        )
                        Text(
                            text = "👋",
                            fontSize = 22.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Trust Pill: "Works offline · Files stay on your phone"
                    Box(
                        modifier = Modifier
                            .clip(ShapePill)
                            .background(
                                if (isDark) Color(0xFF16253B) else Color(0xFFEAEDFF)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = Color(0xFF007751),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Works offline · Files stay on your phone",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color(0xFF007751)
                            )
                        }
                    }
                }
            }

            // 3. TACTILE SEARCH BAR WITH DIRECT SCANNER GATEWAY
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ZenvoraSearchField(
                        query = state.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        placeholder = "Search documents, text, names…",
                        trailingAction = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Smart Document Scanner Action Trigger
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDark) Color(0xFF1F2E4D) else Color(0xFFDBE1FF)
                                        )
                                        .clickable {
                                            docPickerLauncher.launch(arrayOf("*/*"))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DocumentScanner,
                                        contentDescription = "Scan Document",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            // SEARCH RESULTS (when query is active)
            if (state.searchQuery.isNotBlank()) {
                item {
                    Text(
                        text = "Search Results (${state.searchResults.size})",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        color = if (isDark) TextPrimaryDark else TextPrimaryLight,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                if (state.searchResults.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No documents matching \"${state.searchQuery}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDark) TextSecondaryDark else TextSecondaryLight
                            )
                        }
                    }
                } else {
                    items(state.searchResults, key = { it.id }) { doc ->
                        RecentDocumentRow(
                            document = doc,
                            onClick = { onNavigateToDetail(doc.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(doc.id, doc.isFavorite) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
            } else {
                // NORMAL DASHBOARD CONTENT (when not searching)

                // 4. HERO FEATURE HIGHLIGHT CARD: PRECISION KB RESIZE TOOL
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        HeroResizeCard(
                            selectedPresetKb = selectedPresetKb,
                            onSelectPresetKb = { selectedPresetKb = it },
                            onStartNowClick = onNavigateToCompressor
                        )
                    }
                }

                // 5. TACTILE QUICK STATS ROW (3 COLUMNS)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Docs Count
                        QuickStatCard(
                            icon = Icons.Default.Description,
                            iconColor = PrimaryAccent,
                            iconBg = if (isDark) Color(0xFF1E2B45) else Color(0xFFEAEDFF),
                            count = state.totalCount.toString(),
                            label = "Docs",
                            onClick = { onNavigateToDocuments(null) },
                            modifier = Modifier.weight(1f)
                        )

                        // Favorites Count
                        QuickStatCard(
                            icon = Icons.Default.Star,
                            iconColor = Color(0xFFD97706),
                            iconBg = if (isDark) Color(0xFF382A14) else Color(0xFFFFF2DE),
                            count = state.favoriteDocuments.size.toString(),
                            label = "Favorites",
                            onClick = { onNavigateToDocuments(null) },
                            modifier = Modifier.weight(1f)
                        )

                        // Recent Count
                        QuickStatCard(
                            icon = Icons.Default.History,
                            iconColor = Color(0xFF006684),
                            iconBg = if (isDark) Color(0xFF152A36) else Color(0xFFE2E7FF),
                            count = state.recentDocuments.size.toString(),
                            label = "Recent",
                            onClick = { onNavigateToDocuments(null) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 6. ESSENTIAL UTILITY TOOLS GRID (2x3 Compact Bento)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Quick Utility Tools",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                ),
                                color = if (isDark) TextPrimaryDark else TextPrimaryLight
                            )
                            Text(
                                text = "FAST ACTIONS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                color = PrimaryAccent
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Row 1: JPG -> PDF & PDF -> JPG
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UtilityToolTile(
                                title = "JPG → PDF",
                                subtitle = "Combine album",
                                icon = Icons.Default.PictureAsPdf,
                                iconColor = PrimaryAccent,
                                iconBg = if (isDark) Color(0xFF1F2D4D) else Color(0xFFDBE1FF),
                                onClick = onNavigateToImageToPdf,
                                modifier = Modifier.weight(1f)
                            )
                            UtilityToolTile(
                                title = "PDF → JPG",
                                subtitle = "Extract pages",
                                icon = Icons.Default.Image,
                                iconColor = Color(0xFF0288D1),
                                iconBg = if (isDark) Color(0xFF122C3D) else Color(0xFFE0F7FE),
                                onClick = { onNavigateToDocuments("pdf") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Row 2: Compress KB & Resize & Crop
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UtilityToolTile(
                                title = "Compress KB",
                                subtitle = "Reduce 90%",
                                icon = Icons.Outlined.Compress,
                                iconColor = Color(0xFF0E9F6E),
                                iconBg = if (isDark) Color(0xFF133226) else Color(0xFFDEF7EC),
                                onClick = onNavigateToCompressor,
                                modifier = Modifier.weight(1f)
                            )
                            UtilityToolTile(
                                title = "Resize & Crop",
                                subtitle = "Custom bounds",
                                icon = Icons.Default.Crop,
                                iconColor = Color(0xFFE02424),
                                iconBg = if (isDark) Color(0xFF381A1A) else Color(0xFFFDE8E8),
                                onClick = onNavigateToCompressor,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Row 3: Merge PDF & Split PDF
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UtilityToolTile(
                                title = "Merge PDF",
                                subtitle = "Join multiple",
                                icon = Icons.AutoMirrored.Filled.CallMerge,
                                iconColor = Color(0xFF6C2BD9),
                                iconBg = if (isDark) Color(0xFF291B47) else Color(0xFFEDEBFE),
                                onClick = onNavigateToImageToPdf,
                                modifier = Modifier.weight(1f)
                            )
                            UtilityToolTile(
                                title = "Split PDF",
                                subtitle = "Extract range",
                                icon = Icons.AutoMirrored.Filled.CallSplit,
                                iconColor = Color(0xFFD03801),
                                iconBg = if (isDark) Color(0xFF382014) else Color(0xFFFEECDC),
                                onClick = { onNavigateToDocuments("pdf") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 7. CATEGORY CAROUSEL WITH REAL COUNT BADGES
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Categories",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                ),
                                color = if (isDark) TextPrimaryDark else TextPrimaryLight
                            )
                            Text(
                                text = "Manage",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = PrimaryAccent,
                                modifier = Modifier.clickable { onNavigateToDocuments(null) }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val defaultCategories = listOf(
                                CategoryInfo("education", "Education", Icons.Default.School, Color(0xFF6C2BD9), Color(0xFFF3F0FF), Color(0xFF291B47)),
                                CategoryInfo("identity", "Identity", Icons.Default.Badge, Color(0xFF1E40AF), Color(0xFFEBF5FF), Color(0xFF192A4A)),
                                CategoryInfo("finance", "Finance", Icons.Default.AccountBalance, Color(0xFF065F46), Color(0xFFECFDF5), Color(0xFF133226)),
                                CategoryInfo("business", "Business", Icons.Default.BusinessCenter, Color(0xFF9A3412), Color(0xFFFFF7ED), Color(0xFF362014)),
                                CategoryInfo("certificates", "Certificates", Icons.Default.WorkspacePremium, Color(0xFF115E59), Color(0xFFF0FDFA), Color(0xFF12312E)),
                                CategoryInfo("other", "Other", Icons.Default.Folder, Color(0xFF334155), Color(0xFFF1F5F9), Color(0xFF1E2738))
                            )

                            items(defaultCategories, key = { it.id }) { cat ->
                                val realCount = state.categoryCounts[cat.id] ?: 0
                                CategoryCarouselCard(
                                    category = cat,
                                    count = realCount,
                                    onClick = { onNavigateToDocuments(cat.id) }
                                )
                            }
                        }
                    }
                }

                // 8. RECENT DOCUMENTS FILE LIST
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Documents",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                ),
                                color = if (isDark) TextPrimaryDark else TextPrimaryLight
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.clickable { onNavigateToDocuments(null) }
                            ) {
                                Text(
                                    text = "View All",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = PrimaryAccent
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "View All",
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (state.recentDocuments.isEmpty()) {
                            // Empty State Card adhering to Zenvora tactile aesthetic
                            ZenvoraCard(
                                modifier = Modifier.fillMaxWidth(),
                                level = ZenvoraElevationLevel.LEVEL_1
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isDark) Color(0xFF1F2B45) else Color(0xFFEAEDFF)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = PrimaryAccent,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        text = "No documents yet",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        ),
                                        color = if (isDark) TextPrimaryDark else TextPrimaryLight
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = "Your files never leave your phone. Import or scan your first file.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                        color = if (isDark) TextSecondaryDark else TextSecondaryLight
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Box(
                                        modifier = Modifier
                                            .clip(ShapePill)
                                            .background(PrimaryAccent)
                                            .clickable { docPickerLauncher.launch(arrayOf("*/*")) }
                                            .padding(horizontal = 20.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "Import Document",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.recentDocuments.forEach { doc ->
                                    RecentDocumentRow(
                                        document = doc,
                                        onClick = { onNavigateToDetail(doc.id) },
                                        onToggleFavorite = { viewModel.toggleFavorite(doc.id, doc.isFavorite) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hero Feature Highlight Card: Precision KB Resize Tool
 */
@Composable
private fun HeroResizeCard(
    selectedPresetKb: Int,
    onSelectPresetKb: (Int) -> Unit,
    onStartNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFF2D5FD8), Color(0xFF2A75E6), Color(0xFF4FC3F0))
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = ShapeContainer,
                ambientColor = PrimaryAccent.copy(alpha = 0.28f),
                spotColor = SecondaryAccent.copy(alpha = 0.22f)
            )
            .clip(ShapeContainer)
            .background(gradient)
            .padding(18.dp)
    ) {
        Column {
            // Header: 100% Offline Pill & Aspect Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(ShapePill)
                        .background(Color.White.copy(alpha = 0.20f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "100% OFFLINE PROCESSING",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.5.sp
                            ),
                            color = Color.White
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Outlined.AspectRatio,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title & Subtitle
            Text(
                text = "Resize Photo to Exact KB",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    lineHeight = 28.sp
                ),
                color = Color.White
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = "Perfect for government portals, exam uploads & visa forms.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                color = Color.White.copy(alpha = 0.88f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Target Size Interactive Preset Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(20, 50, 100, 200)
                presets.forEach { kb ->
                    val isSelected = selectedPresetKb == kb
                    Box(
                        modifier = Modifier
                            .clip(ShapePill)
                            .background(
                                if (isSelected) Color.White else Color.White.copy(alpha = 0.18f)
                            )
                            .clickable { onSelectPresetKb(kb) }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$kb KB",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            ),
                            color = if (isSelected) PrimaryAccent else Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Conversion Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(ShapePill)
                        .background(Color.White)
                        .clickable(onClick = onStartNowClick)
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Start Now",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = PrimaryAccent
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Zero Server Uploads",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

/**
 * Tactical Quick Stats Card
 */
@Composable
private fun QuickStatCard(
    icon: ImageVector,
    iconColor: Color,
    iconBg: Color,
    count: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    ZenvoraCard(
        modifier = modifier,
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconColor,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = count,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = if (isDark) TextPrimaryDark else TextPrimaryLight
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp
                ),
                color = if (isDark) TextSecondaryDark else TextSecondaryLight
            )
        }
    }
}

/**
 * Utility Tool Tile for 2x3 Compact Bento
 */
@Composable
private fun UtilityToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    ZenvoraCard(
        modifier = modifier,
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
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
                        fontSize = 13.sp
                    ),
                    color = if (isDark) TextPrimaryDark else TextPrimaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = if (isDark) TextSecondaryDark else TextSecondaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Category Carousel Card with Count Badge
 */
@Composable
private fun CategoryCarouselCard(
    category: CategoryInfo,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val bg = if (isDark) category.darkBg else category.lightBg

    Box(
        modifier = modifier
            .width(124.dp)
            .clip(ShapeCard)
            .background(bg)
            .border(
                width = 1.dp,
                color = if (isDark) DarkBorderHighlight else category.accentColor.copy(alpha = 0.15f),
                shape = ShapeCard
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isDark) DarkSurfaceCard else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = category.title,
                        tint = category.accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(ShapePill)
                        .background(category.accentColor.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = category.accentColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = category.title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                color = if (isDark) TextPrimaryDark else category.accentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Recent Document Row with Thumbnail and Room Favorite Toggle
 */
@Composable
private fun RecentDocumentRow(
    document: DocumentEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()

    // Render real page 1 PDF thumbnail asynchronously
    val isPdf = document.mimeType.contains("pdf", ignoreCase = true)
    val thumbnailState = produceState<Bitmap?>(initialValue = null, key1 = document.uriString) {
        if (isPdf) {
            value = PdfThumbnailHelper.getFirstPageThumbnail(context, document.uriString, targetWidth = 120)
        }
    }

    ZenvoraCard(
        modifier = modifier.fillMaxWidth(),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Folded Corner Document Thumbnail Preview
                FoldedCornerDocumentThumbnail(
                    categoryColor = PrimaryAccent,
                    isPdf = isPdf,
                    thumbnailBitmap = thumbnailState.value
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = if (isDark) TextPrimaryDark else TextPrimaryLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Category Pill
                        Box(
                            modifier = Modifier
                                .clip(ShapePill)
                                .background(PrimaryAccent.copy(alpha = 0.12f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = document.categoryId.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = PrimaryAccent
                            )
                        }

                        Text(
                            text = "•",
                            fontSize = 10.sp,
                            color = if (isDark) TextSecondaryDark else TextSecondaryLight
                        )

                        Text(
                            text = Formatters.formatShortTimestamp(document.createdAt),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = if (isDark) TextSecondaryDark else TextSecondaryLight
                        )

                        Text(
                            text = "•",
                            fontSize = 10.sp,
                            color = if (isDark) TextSecondaryDark else TextSecondaryLight
                        )

                        Text(
                            text = Formatters.formatFileSize(document.sizeBytes),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = if (isDark) TextSecondaryDark else TextSecondaryLight
                        )
                    }
                }
            }

            // Star Favorite Toggle
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (document.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Favorite",
                    tint = if (document.isFavorite) Color(0xFFF59E0B) else (if (isDark) TextSecondaryDark else TextSecondaryLight),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Folded-corner document thumbnail preview matching code.html lines 245-256
 */
@Composable
private fun FoldedCornerDocumentThumbnail(
    categoryColor: Color,
    isPdf: Boolean,
    thumbnailBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    Box(
        modifier = modifier
            .size(width = 46.dp, height = 54.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isDark) DarkSurfaceElevated else Color(0xFFEAEDFF)),
        contentAlignment = Alignment.Center
    ) {
        if (thumbnailBitmap != null) {
            Image(
                bitmap = thumbnailBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Description,
                    contentDescription = null,
                    tint = if (isPdf) Color(0xFFE11D48) else categoryColor,
                    modifier = Modifier.size(16.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(PrimaryAccent.copy(alpha = 0.35f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(PrimaryAccent.copy(alpha = 0.20f))
                    )
                }
            }
        }
    }
}

private data class CategoryInfo(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val lightBg: Color,
    val darkBg: Color
)
