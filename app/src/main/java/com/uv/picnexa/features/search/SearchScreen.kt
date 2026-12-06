package com.uv.picnexa.features.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uv.picnexa.core.design.PicnexaEmptyState
import com.uv.picnexa.core.design.PicnexaFilterChip
import com.uv.picnexa.core.design.PicnexaGlassBackground
import com.uv.picnexa.core.design.PicnexaMediaCard
import com.uv.picnexa.core.design.PicnexaSearchBar
import com.uv.picnexa.core.design.PicnexaSelectionActionBar
import com.uv.picnexa.core.design.PicnexaTopBar
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.data.media.LocalGalleryStore

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onResultClick: (mediaId: String, mediaList: List<String>, initialIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        LocalGalleryStore.ensureInitialized(context)
    }
    val allActiveMedia by LocalGalleryStore.activeMedia.collectAsState()

    var query by remember { mutableStateOf("") }
    val suggestedTags = listOf("Sunset", "Dog", "Beach", "Mountain", "Coffee", "Birthday", "Receipts")
    val recentSearches = listOf("Golden Gate Bridge", "San Francisco", "Birthday Party")

    val searchResults = if (query.isBlank()) {
        emptyList()
    } else {
        allActiveMedia.filter { media ->
            media.title.contains(query, ignoreCase = true) ||
            media.location.contains(query, ignoreCase = true) ||
            media.tags.any { it.contains(query, ignoreCase = true) } ||
            media.ocrText.contains(query, ignoreCase = true)
        }
    }

    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }
    val selectedItems = remember(searchResults, selectedIds.toList()) {
        searchResults.filter { it.id in selectedIds }
    }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedIds.clear()
    }

    PicnexaGlassBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                PicnexaTopBar(title = "Smart Search")
            }
        ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            PicnexaSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholderText = "Try 'Dog', 'Beach', 'Sunset', 'Receipt'..."
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (query.isBlank()) {
                // Recent Searches Section
                Text(
                    text = "Recent Searches",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brandGold()
                )
                Spacer(modifier = Modifier.height(8.dp))
                recentSearches.forEach { searchItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { query = searchItem }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = searchItem,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Suggested Categories Chips
                Text(
                    text = "Suggested Categories",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brandGold()
                )
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestedTags.forEach { tag ->
                        PicnexaFilterChip(
                            selected = false,
                            onClick = { query = tag },
                            label = tag
                        )
                    }
                }
            } else {
                // Search Results Grid
                if (searchResults.isEmpty()) {
                    PicnexaEmptyState(
                        title = "No Matches Found",
                        description = "We couldn't find any photos matching '$query'. Try searching for 'dog', 'sunset', or 'beach'.",
                        icon = Icons.Default.SearchOff,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "Found ${searchResults.size} results for '$query'",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(searchResults) { media ->
                            val selectionIdx = selectedIds.indexOf(media.id)
                            val isSelected = selectionIdx >= 0
                            PicnexaMediaCard(
                                media = media,
                                onClick = {
                                    val index = searchResults.indexOf(media)
                                    onResultClick(media.id, searchResults.map { it.id }, index)
                                },
                                isSelectionMode = isSelectionMode,
                                isSelected = isSelected,
                                selectionNumber = if (isSelected) selectionIdx + 1 else null,
                                onSelectToggle = {
                                    if (isSelected) {
                                        selectedIds.remove(media.id)
                                        if (selectedIds.isEmpty()) isSelectionMode = false
                                    } else {
                                        selectedIds.add(media.id)
                                    }
                                },
                                onLongClick = {
                                    isSelectionMode = true
                                    if (!isSelected) selectedIds.add(media.id)
                                }
                            )
                        }
                    }
                }
            }
        }
        }

        PicnexaSelectionActionBar(
            selectedItems = selectedItems,
            totalCount = searchResults.size,
            onSelectAll = {
                if (selectedIds.size == searchResults.size) {
                    selectedIds.clear()
                    isSelectionMode = false
                } else {
                    selectedIds.clear()
                    selectedIds.addAll(searchResults.map { it.id })
                }
            },
            onClearSelection = {
                selectedIds.clear()
                isSelectionMode = false
            },
            onToggleFavorite = { itemsToFav, fav ->
                LocalGalleryStore.setFavoriteForIds(itemsToFav.map { it.id }.toSet(), fav)
            },
            onDeleteSelected = { itemsToDelete ->
                LocalGalleryStore.moveMultipleToTrash(itemsToDelete.map { it.id }.toSet())
                selectedIds.clear()
                isSelectionMode = false
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
        }
    }
}
