package com.uv.picnexa.features.favorites

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uv.picnexa.core.design.PicnexaEmptyState
import com.uv.picnexa.core.design.PicnexaGlassBackground
import com.uv.picnexa.core.design.PicnexaMediaCard
import com.uv.picnexa.core.design.PicnexaSelectionActionBar
import com.uv.picnexa.core.design.PicnexaTopBar
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.data.media.LocalGalleryStore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onPhotoClick: (mediaId: String, mediaList: List<String>, initialIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        LocalGalleryStore.ensureInitialized(context)
    }
    val activeMedia by LocalGalleryStore.activeMedia.collectAsState()
    val favorites = activeMedia.filter { it.isFavorite }

    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }
    val selectedItems = remember(favorites, selectedIds.toList()) {
        favorites.filter { it.id in selectedIds }
    }

    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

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
                if (isSelectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                isSelectionMode = false
                                selectedIds.clear()
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel Selection",
                                    tint = brandGold()
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${selectedIds.size} Selected",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = brandGold()
                            )
                        }

                        // Select All / Deselect All Toggle Button
                        val isAllSelected = selectedIds.size >= favorites.size && favorites.isNotEmpty()
                        TextButton(
                            onClick = {
                                if (isAllSelected) {
                                    selectedIds.clear()
                                    isSelectionMode = false
                                } else {
                                    selectedIds.clear()
                                    selectedIds.addAll(favorites.map { it.id })
                                }
                            }
                        ) {
                            Text(
                                text = if (isAllSelected) "Deselect All" else "Select All",
                                fontWeight = FontWeight.Bold,
                                color = brandGold(),
                                fontSize = 15.sp
                            )
                        }
                    }
                } else {
                    PicnexaTopBar(title = "Favorites")
                }
            }
        ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                coroutineScope.launch {
                    isRefreshing = true
                    LocalGalleryStore.refreshMedia(context)
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
        if (favorites.isEmpty()) {
            PicnexaEmptyState(
                title = "No Favorites Yet",
                description = "Tap the heart icon on any photo or video to add it to your favorite collection.",
                icon = Icons.Default.Favorite,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(
                    start = 3.dp,
                    end = 3.dp,
                    top = 8.dp,
                    bottom = 96.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(favorites) { media ->
                    val selectionIdx = selectedIds.indexOf(media.id)
                    val isSelected = selectionIdx >= 0
                    PicnexaMediaCard(
                        media = media,
                        onClick = {
                            val index = favorites.indexOf(media)
                            onPhotoClick(media.id, favorites.map { it.id }, index)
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

        PicnexaSelectionActionBar(
            selectedItems = selectedItems,
            totalCount = favorites.size,
            onSelectAll = {
                if (selectedIds.size == favorites.size) {
                    selectedIds.clear()
                    isSelectionMode = false
                } else {
                    selectedIds.clear()
                    selectedIds.addAll(favorites.map { it.id })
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
