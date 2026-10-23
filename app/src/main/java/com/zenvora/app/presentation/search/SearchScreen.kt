package com.zenvora.app.presentation.search

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.component.DocumentThumbnailView
import com.zenvora.app.core.designsystem.component.EmptyState
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.component.ZenvoraPillChip
import com.zenvora.app.core.designsystem.component.ZenvoraSearchField
import com.zenvora.app.core.designsystem.theme.DocAccentPdf
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.designsystem.theme.getCategoryAccentColor
import com.zenvora.app.core.monetization.AdMobInterstitialManager
import com.zenvora.app.core.monetization.ZenvoraAdBanner
import com.zenvora.app.core.util.Formatters

@Composable
fun SearchScreen(
    onNavigateToDetail: (String) -> Unit,
    onOpenPdfViewer: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark
    val context = LocalContext.current

    val suggestions = listOf("Passport", "Invoice", "Tax", "ID Card", "Insurance", "Receipt", "Certificate", "Report")

    ZenvoraBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Pinned Search Header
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
                    Column {
                        Text(
                            text = "Search Documents",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Searches filenames, categories and on-device OCR",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.textSecondary
                        )
                    }

                    // Private Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isDark) Color(0xFF132E22) else Color(0xFFDEF7EC)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Private",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0E9F6E)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Input Field
                ZenvoraSearchField(
                    query = state.query,
                    onQueryChange = viewModel::onQueryChanged,
                    placeholder = "Search by name, invoice #, or text…",
                    trailingAction = {
                        if (state.query.isNotBlank()) {
                            IconButton(onClick = viewModel::clearQuery) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    onSearch = {
                        if (state.query.isNotBlank()) {
                            val activity = context as? Activity
                            AdMobInterstitialManager.showInterstitialAd(activity, contextTag = "search_completed")
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Type Filter Chips Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(SearchTypeFilter.entries) { filter ->
                        ZenvoraPillChip(
                            label = filter.label,
                            isSelected = state.selectedTypeFilter == filter,
                            onClick = { viewModel.onSelectTypeFilter(filter) }
                        )
                    }
                }

                // Category Filter Chips Row
                if (state.categories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        item {
                            ZenvoraPillChip(
                                label = "All Categories",
                                isSelected = state.selectedCategoryId == null,
                                onClick = { viewModel.onSelectCategory(null) }
                            )
                        }
                        items(state.categories, key = { it.id }) { cat ->
                            ZenvoraPillChip(
                                label = cat.name,
                                isSelected = state.selectedCategoryId?.equals(cat.id, ignoreCase = true) == true,
                                onClick = {
                                    val newCat = if (state.selectedCategoryId?.equals(cat.id, ignoreCase = true) == true) null else cat.id
                                    viewModel.onSelectCategory(newCat)
                                }
                            )
                        }
                    }
                }
            }

            // Results & Body (Scrollable)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryAccent,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                } else if (state.query.isNotBlank()) {
                    // ACTIVE QUERY RESULTS
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Search Results (${state.results.size})",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                ),
                                color = colors.textPrimary
                            )
                        }
                    }

                    if (state.results.isEmpty()) {
                        item {
                            ZenvoraCard(
                                modifier = Modifier.fillMaxWidth(),
                                level = ZenvoraElevationLevel.LEVEL_1
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FindInPage,
                                        contentDescription = null,
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No matching documents found.",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "No matches for \"${state.query}\" across filenames or OCR text.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(state.results, key = { it.document.id }) { match ->
                            val doc = match.document
                            val isPdf = doc.mimeType == "application/pdf" || doc.displayName.endsWith(".pdf", ignoreCase = true)

                            ZenvoraCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isPdf) {
                                            onOpenPdfViewer(doc.id)
                                        } else {
                                            onNavigateToDetail(doc.id)
                                        }
                                    },
                                level = ZenvoraElevationLevel.LEVEL_1
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Real Document Thumbnail
                                        DocumentThumbnailView(
                                            document = doc,
                                            width = 44.dp,
                                            height = 52.dp
                                        )

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = doc.displayName,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 15.sp
                                                ),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Spacer(modifier = Modifier.height(3.dp))

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                // Category Badge
                                                val catColor = getCategoryAccentColor(doc.categoryId)
                                                Text(
                                                    text = doc.categoryId.replaceFirstChar { it.uppercase() },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = catColor
                                                )

                                                Text(
                                                    text = "•",
                                                    fontSize = 10.sp,
                                                    color = colors.textMuted
                                                )

                                                Text(
                                                    text = Formatters.formatFileSize(doc.sizeBytes),
                                                    fontSize = 11.sp,
                                                    color = colors.textSecondary
                                                )

                                                Text(
                                                    text = "•",
                                                    fontSize = 10.sp,
                                                    color = colors.textMuted
                                                )

                                                Text(
                                                    text = Formatters.formatDate(doc.createdAt),
                                                    fontSize = 11.sp,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { viewModel.toggleFavorite(doc.id, doc.isFavorite) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (doc.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                                                contentDescription = "Favorite",
                                                tint = if (doc.isFavorite) Color(0xFFF59E0B) else colors.textMuted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    // OCR Snippet Context Match
                                    if (match.ocrSnippet != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isDark) Color(0xFF19253B) else Color(0xFFEEF2FF)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "OCR MATCH:",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PrimaryAccent
                                                )
                                                Text(
                                                    text = match.ocrSnippet,
                                                    fontSize = 11.sp,
                                                    color = colors.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // BLANK QUERY: QUICK SUGGESTIONS & RECENT DOCUMENTS
                    item {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                text = "Suggested Searches",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                ),
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(suggestions) { s ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (isDark) Color(0xFF1E283D) else Color(0xFFF0F3F9)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = colors.border,
                                                shape = RoundedCornerShape(50)
                                            )
                                            .clickable { viewModel.onQueryChanged(s) }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = s,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.recentDocuments.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Recently Added Documents",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                ),
                                color = colors.textPrimary
                            )
                        }

                        items(state.recentDocuments, key = { it.id }) { doc ->
                            val isPdf = doc.mimeType == "application/pdf" || doc.displayName.endsWith(".pdf", ignoreCase = true)
                            ZenvoraCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isPdf) onOpenPdfViewer(doc.id) else onNavigateToDetail(doc.id)
                                    },
                                level = ZenvoraElevationLevel.LEVEL_1
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isPdf) DocAccentPdf.copy(alpha = 0.12f)
                                                else PrimaryAccent.copy(alpha = 0.12f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
                                            contentDescription = null,
                                            tint = if (isPdf) DocAccentPdf else PrimaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = doc.displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            ),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${doc.categoryId.replaceFirstChar { it.uppercase() }} • ${Formatters.formatFileSize(doc.sizeBytes)}",
                                            fontSize = 11.sp,
                                            color = colors.textSecondary
                                        )
                                    }

                                    IconButton(
                                        onClick = { viewModel.toggleFavorite(doc.id, doc.isFavorite) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (doc.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                                            contentDescription = "Favorite",
                                            tint = if (doc.isFavorite) Color(0xFFF59E0B) else colors.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    ZenvoraAdBanner(
                        contextTag = "search_screen",
                        modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
                    )
                }
            }
        }
    }
}
