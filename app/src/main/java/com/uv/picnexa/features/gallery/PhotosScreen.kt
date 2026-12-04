package com.uv.picnexa.features.gallery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uv.picnexa.core.design.PicnexaBrandLogo
import com.uv.picnexa.core.design.PicnexaFilterChip
import com.uv.picnexa.core.design.PicnexaMediaCard
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.data.media.SampleDataProvider

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotosScreen(
    onPhotoClick: (mediaId: String, mediaList: List<String>, initialIndex: Int) -> Unit,
    onSearchClick: () -> Unit,
    onSelectionMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf("All") }
    val gridColumns by remember { mutableIntStateOf(3) }
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedMediaIds = remember { mutableStateListOf<String>() }

    val allMedia = SampleDataProvider.sampleMediaList.filter { !it.isTrash && !it.isVault }

    val filteredMedia = when (selectedFilter) {
        "Photos" -> allMedia.filter { !it.isVideo }
        "Videos" -> allMedia.filter { it.isVideo }
        "Favorites" -> allMedia.filter { it.isFavorite }
        else -> allMedia
    }

    val groupedMedia = filteredMedia.groupBy { it.groupDate }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    // Top Header matching reference design
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Brand Logo: Mountain Icon + PICNEXA text
                        PicnexaBrandLogo()

                        // Right icons: Search + Notification Bell
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onSearchClick) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color(0xFF25251F),
                                    modifier = Modifier.padding(2.dp)
                                )
                            }

                            IconButton(onClick = { }) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsNone,
                                    contentDescription = "Notifications",
                                    tint = Color(0xFF25251F),
                                    modifier = Modifier.padding(2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Filter Chips Bar (All, Photos, Videos, Favorites)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("All", "Photos", "Videos", "Favorites").forEach { filter ->
                            PicnexaFilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = filter
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            // Selection mode bottom toolbar if active
            AnimatedVisibility(visible = isSelectionMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedMediaIds.size} Selected",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brandGold()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { }) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            IconButton(onClick = { }) {
                                Icon(Icons.Default.Favorite, contentDescription = "Favorite", tint = brandGold())
                            }
                            IconButton(onClick = { }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                            IconButton(onClick = {
                                isSelectionMode = false
                                selectedMediaIds.clear()
                            }) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Done", tint = brandGold())
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            groupedMedia.forEach { (dateHeader, items) ->
                item(span = { GridItemSpan(gridColumns) }) {
                    Text(
                        text = dateHeader,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = Color(0xFF25251F),
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp, start = 2.dp)
                    )
                }

                items(items) { media ->
                    val isSelected = selectedMediaIds.contains(media.id)
                    PicnexaMediaCard(
                        media = media,
                        onClick = {
                            val index = filteredMedia.indexOf(media)
                            onPhotoClick(media.id, filteredMedia.map { it.id }, index)
                        },
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        onSelectToggle = {
                            if (isSelected) selectedMediaIds.remove(media.id) else selectedMediaIds.add(media.id)
                        }
                    )
                }
            }
        }
    }
}
