package com.uv.picnexa.features.albums

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.uv.picnexa.core.design.PicnexaAlbumCard
import com.uv.picnexa.core.design.PicnexaEmptyState
import com.uv.picnexa.core.design.PicnexaGlassBackground
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.data.media.AlbumItem
import com.uv.picnexa.data.media.DeviceMediaFetcher
import com.uv.picnexa.data.media.LocalGalleryStore
import kotlinx.coroutines.launch
import java.util.Locale

enum class AlbumSortType {
    MOST_ITEMS,
    NAME_ASC,
    NAME_DESC
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AlbumsScreen(
    onAlbumClick: (albumId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        LocalGalleryStore.ensureInitialized(context)
    }
    val activeMedia by LocalGalleryStore.activeMedia.collectAsState()

    var sortType by remember { mutableStateOf(AlbumSortType.MOST_ITEMS) }
    var showSortMenu by remember { mutableStateOf(false) }

    val allAlbums = remember(activeMedia) {
        if (activeMedia.isNotEmpty()) {
            activeMedia
                .groupBy { it.location }
                .mapNotNull { (bucketName, items) ->
                    val first = items.firstOrNull() ?: return@mapNotNull null
                    AlbumItem(
                        id = bucketName,
                        title = bucketName,
                        coverUrl = first.url,
                        itemCount = items.size,
                        type = bucketName.lowercase(Locale.getDefault()),
                        isVideo = items.any { it.isVideo }
                    )
                }
        } else {
            emptyList()
        }
    }

    val displayAlbums = remember(allAlbums, sortType) {
        when (sortType) {
            AlbumSortType.MOST_ITEMS -> allAlbums.sortedByDescending { it.itemCount }
            AlbumSortType.NAME_ASC -> allAlbums.sortedBy { it.title.lowercase(Locale.getDefault()) }
            AlbumSortType.NAME_DESC -> allAlbums.sortedByDescending { it.title.lowercase(Locale.getDefault()) }
        }
    }

    // Selection Mode States
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedAlbumIds = remember { mutableStateListOf<String>() }

    // Dialog States
    var showInfoDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    PicnexaGlassBackground(modifier = modifier) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Surface(
                    color = Color.Transparent,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (isSelectionMode) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    isSelectionMode = false
                                    selectedAlbumIds.clear()
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cancel Selection",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                Spacer(modifier = Modifier.padding(4.dp))
                                Text(
                                    text = "${selectedAlbumIds.size} Selected",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = brandGold()
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Select All / Deselect All
                                val isAllSelected = selectedAlbumIds.size >= displayAlbums.size && displayAlbums.isNotEmpty()
                                TextButton(
                                    onClick = {
                                        if (isAllSelected) {
                                            selectedAlbumIds.clear()
                                        } else {
                                            selectedAlbumIds.clear()
                                            selectedAlbumIds.addAll(displayAlbums.map { it.id })
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (isAllSelected) "Deselect All" else "Select All",
                                        fontWeight = FontWeight.Bold,
                                        color = brandGold(),
                                        fontSize = 14.sp
                                    )
                                }

                                // Info Action
                                IconButton(onClick = { showInfoDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Album Info",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                // Share Action
                                IconButton(onClick = { }) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share Album",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                // Delete Action
                                IconButton(onClick = { showDeleteConfirmDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Album",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Albums",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            // Top Bar Right Icon: Sort Button
                            Box {
                                IconButton(onClick = { showSortMenu = true }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = "Sort Albums",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Most Items") },
                                        onClick = {
                                            sortType = AlbumSortType.MOST_ITEMS
                                            showSortMenu = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Name (A-Z)") },
                                        onClick = {
                                            sortType = AlbumSortType.NAME_ASC
                                            showSortMenu = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Name (Z-A)") },
                                        onClick = {
                                            sortType = AlbumSortType.NAME_DESC
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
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
                if (displayAlbums.isEmpty()) {
                    PicnexaEmptyState(
                        title = if (!DeviceMediaFetcher.hasMediaPermission(context)) "Permission Required" else "No Albums Yet",
                        description = if (!DeviceMediaFetcher.hasMediaPermission(context)) {
                            "Allow media storage permission to view and manage your albums."
                        } else {
                            "No photo or video albums found on your device."
                        },
                        icon = Icons.Default.PhotoLibrary,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // ALL Albums in 2-column (2*2) Grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 90.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(displayAlbums) { album ->
                            val isSelected = selectedAlbumIds.contains(album.id)
                            Box(
                                modifier = Modifier.combinedClickable(
                                    onClick = {
                                        if (isSelectionMode) {
                                            if (isSelected) selectedAlbumIds.remove(album.id) else selectedAlbumIds.add(album.id)
                                        } else {
                                            onAlbumClick(album.id)
                                        }
                                    },
                                    onLongClick = {
                                        isSelectionMode = true
                                        if (!isSelected) selectedAlbumIds.add(album.id)
                                    }
                                )
                            ) {
                                PicnexaAlbumCard(
                                    album = album,
                                    onClick = {
                                        if (isSelectionMode) {
                                            if (isSelected) selectedAlbumIds.remove(album.id) else selectedAlbumIds.add(album.id)
                                        } else {
                                            onAlbumClick(album.id)
                                        }
                                    }
                                )

                                if (isSelectionMode && isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = brandGold(),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(12.dp)
                                            .size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Info Dialog
            if (showInfoDialog && selectedAlbumIds.isNotEmpty()) {
                val sampleSelectedAlbum = displayAlbums.find { it.id == selectedAlbumIds.first() }
                AlertDialog(
                    onDismissRequest = { showInfoDialog = false },
                    title = { Text("Album Information", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Title: ${sampleSelectedAlbum?.title ?: "Album"}")
                            Text("Item Count: ${sampleSelectedAlbum?.itemCount ?: 0} items")
                            Text("Type: ${sampleSelectedAlbum?.type?.uppercase(Locale.getDefault()) ?: "ALBUM"}")
                            Text("Storage Location: /storage/emulated/0/DCIM/${sampleSelectedAlbum?.title ?: ""}")
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showInfoDialog = false }) {
                            Text("OK", color = brandGold(), fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // Delete Confirm Dialog
            if (showDeleteConfirmDialog && selectedAlbumIds.isNotEmpty()) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirmDialog = false },
                    title = { Text("Delete Selected Albums?") },
                    text = { Text("Are you sure you want to remove ${selectedAlbumIds.size} selected album(s)?") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                selectedAlbumIds.clear()
                                isSelectionMode = false
                                showDeleteConfirmDialog = false
                            }
                        ) {
                            Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirmDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}
