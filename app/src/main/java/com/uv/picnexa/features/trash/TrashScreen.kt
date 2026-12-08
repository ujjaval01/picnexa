package com.uv.picnexa.features.trash

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.uv.picnexa.core.design.PicnexaEmptyState
import com.uv.picnexa.core.theme.isDarkTheme
import com.uv.picnexa.data.media.LocalGalleryStore
import com.uv.picnexa.data.media.MediaItem
import com.uv.picnexa.data.media.MediaStorageHelper
import kotlinx.coroutines.launch

private val TrashPurple = Color(0xFFD5B56E)
private val TrashPurpleDeep = Color(0xFFC49332)
private val TrashCoralStart = Color(0xFFF05574)
private val TrashCoralEnd = Color(0xFFD6385B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    onPhotoClick: (mediaId: String, mediaList: List<String>, initialIndex: Int) -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dark = isDarkTheme()

    LaunchedEffect(Unit) {
        LocalGalleryStore.ensureInitialized(context)
    }

    val trashItems by LocalGalleryStore.trashMedia.collectAsState()
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }
    var showEmptyConfirmDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    var pendingRestoreIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDeleteIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val restoreIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val ids = pendingRestoreIds
        pendingRestoreIds = emptySet()
        if (MediaStorageHelper.isResultOk(result.resultCode) && ids.isNotEmpty()) {
            LocalGalleryStore.restoreItemsFromTrash(ids)
            selectedIds.removeAll(ids)
            if (selectedIds.isEmpty()) isSelectionMode = false
        }
    }

    val deleteIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val ids = pendingDeleteIds
        pendingDeleteIds = emptySet()
        if (MediaStorageHelper.isResultOk(result.resultCode) && ids.isNotEmpty()) {
            LocalGalleryStore.deletePermanently(ids)
            selectedIds.removeAll(ids)
            if (selectedIds.isEmpty()) isSelectionMode = false
        }
    }

    fun performRealRestore(targetIds: Set<String>) {
        if (targetIds.isEmpty()) return
        val uris = trashItems.filter { it.id in targetIds }.map { Uri.parse(it.url) }
        coroutineScope.launch {
            pendingRestoreIds = targetIds
            val immediate = MediaStorageHelper.trashOrRestoreMedia(
                context = context,
                uris = uris,
                moveToTrash = false,
                intentSenderLauncher = restoreIntentLauncher
            )
            if (immediate) {
                pendingRestoreIds = emptySet()
                LocalGalleryStore.restoreItemsFromTrash(targetIds)
                selectedIds.removeAll(targetIds)
                if (selectedIds.isEmpty()) isSelectionMode = false
            }
        }
    }

    fun performRealPermanentDelete(targetIds: Set<String>) {
        if (targetIds.isEmpty()) return
        val uris = trashItems.filter { it.id in targetIds }.map { Uri.parse(it.url) }
        coroutineScope.launch {
            pendingDeleteIds = targetIds
            val immediate = MediaStorageHelper.permanentlyDeleteMedia(
                context = context,
                uris = uris,
                intentSenderLauncher = deleteIntentLauncher
            )
            if (immediate) {
                pendingDeleteIds = emptySet()
                LocalGalleryStore.deletePermanently(targetIds)
                selectedIds.removeAll(targetIds)
                if (selectedIds.isEmpty()) isSelectionMode = false
            }
        }
    }

    val bgColor = if (dark) Color(0xFF0A0910) else Color(0xFFF7F5FB)
    val cardBg = if (dark) Color(0xFF171622).copy(alpha = 0.85f) else Color.White
    val cardBorder = if (dark) Color.White.copy(alpha = 0.12f) else Color(0xFFE8E5F0)
    val textPrimary = if (dark) Color.White else Color(0xFF171622)
    val textSecondary = if (dark) Color.White.copy(alpha = 0.65f) else Color(0xFF5D5B6B)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Subtle ambient purple background glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        TrashPurpleDeep.copy(alpha = if (dark) 0.18f else 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                    radius = size.width * 0.75f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.12f),
                radius = size.width * 0.75f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Requirement 1: Redesigned Top Bar (Back Arrow + Title "Trash" & Subtitle + 3-dots Menu)
            if (isSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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
                                tint = TrashPurple
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${selectedIds.size} Selected",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TrashPurple
                        )
                    }

                    val isAllSelected = selectedIds.size >= trashItems.size && trashItems.isNotEmpty()
                    TextButton(
                        onClick = {
                            if (isAllSelected) {
                                selectedIds.clear()
                                isSelectionMode = false
                            } else {
                                selectedIds.clear()
                                selectedIds.addAll(trashItems.map { it.id })
                            }
                        }
                    ) {
                        Text(
                            text = if (isAllSelected) "Deselect All" else "Select All",
                            fontWeight = FontWeight.Bold,
                            color = TrashPurple,
                            fontSize = 15.sp
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Trash",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = "Recently delete items",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                    }

                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = textPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Restore All") },
                                onClick = {
                                    showMoreMenu = false
                                    performRealRestore(trashItems.map { it.id }.toSet())
                                },
                                enabled = trashItems.isNotEmpty()
                            )
                            DropdownMenuItem(
                                text = { Text("Empty Trash", color = TrashCoralEnd) },
                                onClick = {
                                    showMoreMenu = false
                                    selectedIds.clear()
                                    showEmptyConfirmDialog = true
                                },
                                enabled = trashItems.isNotEmpty()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Requirement 2: Compact "Deleted items are..." Banner Card (No icons inside, compact size)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = "Deleted items are kept for 30 days",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Items can be restored anytime within 30 days or permanently deleted to free up device space.",
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        color = textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Section Header: Items Count & Select Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Trash Items (${trashItems.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                if (trashItems.isNotEmpty()) {
                    Text(
                        text = if (isSelectionMode) "Cancel" else "Select",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TrashPurple,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                isSelectionMode = !isSelectionMode
                                if (!isSelectionMode) selectedIds.clear()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (trashItems.isEmpty()) {
                PicnexaEmptyState(
                    title = "Trash is Empty",
                    description = "Items you delete will be kept here for 30 days before being permanently removed.",
                    icon = Icons.Default.Delete,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                // 4-Column Grid with Pull-to-Refresh
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        coroutineScope.launch {
                            isRefreshing = true
                            LocalGalleryStore.refreshMedia(context)
                            isRefreshing = false
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(trashItems, key = { it.id }) { media ->
                            val isSelected = media.id in selectedIds
                            TrashGridThumbnail(
                                media = media,
                                isSelectionMode = isSelectionMode,
                                isSelected = isSelected,
                                onClick = {
                                    if (isSelectionMode) {
                                        if (isSelected) selectedIds.remove(media.id) else selectedIds.add(media.id)
                                    } else {
                                        // Requirement 3: Click image to open in PhotoViewer with swipe support
                                        val idx = trashItems.indexOf(media)
                                        onPhotoClick(media.id, trashItems.map { it.id }, idx)
                                    }
                                }
                            )
                        }
                    }
                }

                // Bottom Action Buttons: Restore | Delete Permanently
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = {
                            val targetIds = if (selectedIds.isNotEmpty()) {
                                selectedIds.toSet()
                            } else {
                                trashItems.map { it.id }.toSet()
                            }
                            performRealRestore(targetIds)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (dark) Color(0xFF1F1E2C) else Color(0xFFE9E7F2),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedIds.isNotEmpty()) "Restore (${selectedIds.size})" else "Restore All",
                                color = textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(TrashCoralStart, TrashCoralEnd)
                                )
                            )
                            .clickable { showEmptyConfirmDialog = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedIds.isNotEmpty()) "Delete (${selectedIds.size})" else "Empty Trash",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Requirement 4: Privacy Banner Card (Strictly 1 line only with small icon)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = TrashPurple,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Trash items are stored 100% offline on your device.",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showEmptyConfirmDialog) {
            val targetCount = if (selectedIds.isNotEmpty()) selectedIds.size else trashItems.size
            AlertDialog(
                onDismissRequest = { showEmptyConfirmDialog = false },
                title = { Text("Permanently Delete $targetCount Item${if (targetCount == 1) "" else "s"}?") },
                text = { Text("This action cannot be undone. Selected items in your Trash will be removed permanently.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val targetIds = if (selectedIds.isNotEmpty()) {
                                selectedIds.toSet()
                            } else {
                                trashItems.map { it.id }.toSet()
                            }
                            showEmptyConfirmDialog = false
                            performRealPermanentDelete(targetIds)
                        }
                    ) {
                        Text("Delete Permanently", color = TrashCoralEnd, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEmptyConfirmDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun TrashGridThumbnail(
    media: MediaItem,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, TrashPurple, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
    ) {
        val context = LocalContext.current
        val thumbRequest = remember(media.id, media.url) {
            ImageRequest.Builder(context)
                .data(media.url)
                .size(240, 240)
                .memoryCacheKey("thumb_${media.id}")
                .allowHardware(true)
                .crossfade(false)
                .build()
        }
        AsyncImage(
            model = thumbRequest,
            contentDescription = media.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Bottom dark gradient scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
        )

        if (media.isVideo) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (media.duration.isNotEmpty()) {
                Text(
                    text = media.duration,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 5.dp, bottom = 16.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 4.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "${media.retentionDaysLeft}d",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (isSelectionMode) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (isSelected) TrashPurple else Color.White.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(18.dp)
            )
        }
    }
}
