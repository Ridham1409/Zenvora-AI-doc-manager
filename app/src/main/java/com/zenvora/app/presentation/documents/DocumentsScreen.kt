package com.zenvora.app.presentation.documents

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zenvora.app.core.designsystem.component.CategoryChip
import com.zenvora.app.core.designsystem.component.DocumentCard
import com.zenvora.app.core.designsystem.component.DocumentListItem
import com.zenvora.app.core.designsystem.component.EmptyState
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraSearchField
import com.zenvora.app.core.designsystem.theme.ZenvoraElectricBlue
import com.zenvora.app.core.designsystem.theme.ZenvoraSpacing
import com.zenvora.app.core.designsystem.theme.getCategoryAccentColor
import com.zenvora.app.data.local.db.entity.CategoryEntity

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(
    onNavigateToDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialCategoryId: String? = null,
    viewModel: DocumentsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showSortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(initialCategoryId) {
        if (initialCategoryId != null) {
            viewModel.onSelectCategory(initialCategoryId)
        }
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.importDocument(context, it) }
    }

    ZenvoraBackground {
        Box(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top App Bar
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Documents",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Your private document library • ${state.documents.size} items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    },
                    actions = {
                        // View mode toggle (Grid vs List)
                        IconButton(onClick = viewModel::onToggleViewMode) {
                            Icon(
                                imageVector = if (state.isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                contentDescription = if (state.isGridView) "Switch to list view" else "Switch to grid view",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        // Sort menu anchor
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort options",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        trailingIcon = {
                                            if (state.sortOption == option) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = ZenvoraElectricBlue
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.onSetSortOption(option)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    )
                )

                if (state.isImporting) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = ZenvoraElectricBlue
                    )
                }

                // Search Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZenvoraSpacing.m, vertical = 6.dp)
                ) {
                    ZenvoraSearchField(
                        query = state.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        placeholderText = "Filter by title, type, or OCR...",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Filter Chips Row (All, Starred, + Categories)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ZenvoraSpacing.m, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // "All" Chip
                    item {
                        CategoryChip(
                            title = "All",
                            isSelected = state.selectedCategoryId == null && !state.showOnlyFavorites,
                            onClick = { viewModel.onSelectCategory(null) }
                        )
                    }

                    // "Starred" Chip
                    item {
                        CategoryChip(
                            title = "Starred",
                            icon = Icons.Default.Star,
                            isSelected = state.showOnlyFavorites,
                            accentColor = androidx.compose.ui.graphics.Color(0xFFF59E0B),
                            onClick = viewModel::onToggleFavoritesOnly
                        )
                    }

                    // Category Chips
                    items(state.categories) { category ->
                        val isSelected = state.selectedCategoryId == category.id
                        val categoryColor = getCategoryAccentColor(category.id)
                        CategoryChip(
                            title = category.name,
                            isSelected = isSelected,
                            accentColor = categoryColor,
                            onClick = { viewModel.onSelectCategory(category.id) }
                        )
                    }
                }

                // Main Content (Grid or List)
                when {
                    state.isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ZenvoraElectricBlue)
                        }
                    }

                    state.documents.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f)
                        ) {
                            EmptyState(
                                icon = Icons.AutoMirrored.Filled.ViewList,
                                title = if (state.searchQuery.isNotBlank()) "No Matching Documents" else "No Documents Found",
                                description = if (state.searchQuery.isNotBlank())
                                    "No documents match \"${state.searchQuery}\". Try adjusting your search query or filters."
                                else if (state.showOnlyFavorites)
                                    "You haven't starred any documents yet. Tap the star icon on any document to add it here."
                                else
                                    "No documents in this view. Import files to add them to your private library.",
                                actionLabel = if (state.searchQuery.isBlank() && !state.showOnlyFavorites) "Import Document" else null,
                                onActionClick = { docPickerLauncher.launch(arrayOf("*/*")) }
                            )
                        }
                    }

                    state.isGridView -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = ZenvoraSpacing.m, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f)
                        ) {
                            items(state.documents, key = { it.id }) { document ->
                                val category = state.categories.find { it.id == document.categoryId }
                                DocumentCard(
                                    id = document.id,
                                    title = document.displayName,
                                    mimeType = document.mimeType,
                                    sizeBytes = document.sizeBytes,
                                    categoryName = category?.name ?: document.categoryId,
                                    isFavorite = document.isFavorite,
                                    uriString = document.uriString,
                                    onClick = { onNavigateToDetail(document.id) },
                                    onFavoriteToggle = {
                                        viewModel.toggleFavorite(document.id, document.isFavorite)
                                    }
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = ZenvoraSpacing.m, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f)
                        ) {
                            items(state.documents, key = { it.id }) { document ->
                                val category = state.categories.find { it.id == document.categoryId }
                                DocumentListItem(
                                    id = document.id,
                                    title = document.displayName,
                                    mimeType = document.mimeType,
                                    sizeBytes = document.sizeBytes,
                                    categoryName = category?.name ?: document.categoryId,
                                    createdAt = document.createdAt,
                                    isFavorite = document.isFavorite,
                                    uriString = document.uriString,
                                    onClick = { onNavigateToDetail(document.id) },
                                    onFavoriteToggle = {
                                        viewModel.toggleFavorite(document.id, document.isFavorite)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Floating Action Button
            FloatingActionButton(
                onClick = { docPickerLauncher.launch(arrayOf("*/*")) },
                containerColor = ZenvoraElectricBlue,
                contentColor = androidx.compose.ui.graphics.Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 76.dp, end = 20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Import document",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
