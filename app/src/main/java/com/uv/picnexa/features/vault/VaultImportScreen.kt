package com.uv.picnexa.features.vault

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.uv.picnexa.R
import com.uv.picnexa.data.media.LocalGalleryStore
import com.uv.picnexa.data.media.MediaItem
import com.uv.picnexa.data.media.MediaStorageHelper
import com.uv.picnexa.domain.vault.model.VaultImportCandidate
import kotlinx.coroutines.launch

@Composable
fun VaultImportScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = rememberVaultPalette()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        LocalGalleryStore.ensureInitialized(context)
    }

    val galleryMedia by LocalGalleryStore.activeMedia.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val initialDestId by viewModel.importDestinationFolderId.collectAsState()
    val importProgress by viewModel.importProgress.collectAsState()
    val pendingOriginalDeleteUris by viewModel.pendingOriginalDeleteUris.collectAsState()

    var selectedDestinationId by remember(initialDestId) { mutableStateOf(initialDestId) }
    var showDestMenu by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("All") }
    val selectedIds = remember { mutableStateListOf<String>() }

    val filteredGallery = remember(galleryMedia, filter) {
        galleryMedia.filter { item ->
            val isContentUri = item.url.startsWith("content://")
            when (filter) {
                "Photos" -> isContentUri && !item.isVideo
                "Videos" -> isContentUri && item.isVideo
                else -> isContentUri
            }
        }
    }

    // Scoped Storage original file deletion launcher (only invoked after encryption verification & user confirmation)
    val deleteOriginalsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.setSuppressBackgroundLock(false)
        if (MediaStorageHelper.isResultOk(result.resultCode)) {
            val uris = pendingOriginalDeleteUris.toSet()
            val deletedGalleryIds = galleryMedia.filter { it.url in uris }.map { it.id }.toSet()
            if (deletedGalleryIds.isNotEmpty()) {
                LocalGalleryStore.deletePermanently(deletedGalleryIds)
            }
            coroutineScope.launch {
                LocalGalleryStore.refreshMedia(context)
            }
        }
        viewModel.dismissOriginalDeletePrompt()
    }

    // System visual media picker fallback (works even if full gallery permission wasn't granted)
    val systemPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris: List<Uri> ->
        viewModel.setSuppressBackgroundLock(false)
        if (uris.isNotEmpty()) {
            val resolver = context.contentResolver
            val candidates = uris.mapIndexed { idx, uri ->
                val mime = resolver.getType(uri) ?: "image/jpeg"
                val isVid = mime.startsWith("video/")
                VaultImportCandidate(
                    sourceUri = uri.toString(),
                    displayName = if (isVid) "Video_${idx + 1}.mp4" else "Photo_${idx + 1}.jpg",
                    mimeType = mime,
                    isVideo = isVid
                )
            }
            viewModel.startImport(candidates, selectedDestinationId)
        }
    }

    val destinationLabel = remember(selectedDestinationId, folders) {
        if (selectedDestinationId == null) {
            context.getString(R.string.vault_import_auto_route)
        } else {
            folders.firstOrNull { it.id == selectedDestinationId }?.name
                ?: context.getString(R.string.vault_import_auto_route)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = palette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.vault_import_title),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${selectedIds.size} selected",
                            fontSize = 12.sp,
                            color = palette.accent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                TextButton(
                    onClick = {
                        viewModel.setSuppressBackgroundLock(true)
                        systemPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Picker", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }

            // Destination Selector Card
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Surface(
                    onClick = { showDestMenu = true },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardBg,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = palette.gold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.vault_import_destination),
                                    fontSize = 11.sp,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = destinationLabel,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = "Change",
                            color = palette.accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                DropdownMenu(
                    expanded = showDestMenu,
                    onDismissRequest = { showDestMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.vault_import_auto_route)) },
                        onClick = {
                            selectedDestinationId = null
                            showDestMenu = false
                        }
                    )
                    folders.forEach { folder ->
                        DropdownMenuItem(
                            text = { Text(folder.name) },
                            onClick = {
                                selectedDestinationId = folder.id
                                showDestMenu = false
                            }
                        )
                    }
                }
            }

            // Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("All", "Photos", "Videos")) { label ->
                    FilterChip(
                        selected = filter == label,
                        onClick = { filter = label },
                        label = { Text(label) }
                    )
                }
            }

            if (filteredGallery.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No gallery media available",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Grant media permission in Photos or use the System Picker button above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredGallery, key = { it.id }) { item ->
                        val isSelected = item.id in selectedIds
                        GalleryImportTile(
                            item = item,
                            isSelected = isSelected,
                            palette = palette,
                            onClick = {
                                if (isSelected) selectedIds.remove(item.id)
                                else selectedIds.add(item.id)
                            }
                        )
                    }
                }
            }
        }

        // Import Action Footer
        if (selectedIds.isNotEmpty() && importProgress == null) {
            Surface(
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.cardBorder),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = {
                            val selectedMedia = filteredGallery.filter { it.id in selectedIds }
                            val candidates = selectedMedia.map { media ->
                                VaultImportCandidate(
                                    sourceUri = media.url,
                                    displayName = media.title,
                                    mimeType = if (media.isVideo) "video/mp4" else "image/jpeg",
                                    isVideo = media.isVideo
                                )
                            }
                            viewModel.startImport(candidates, selectedDestinationId)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = "Encrypt & Import (${selectedIds.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Encryption Progress Dialog
    importProgress?.let { progress ->
        AlertDialog(
            onDismissRequest = { /* non-dismissible during active encryption */ },
            title = { Text("Encrypting Media", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(
                            R.string.vault_import_progress,
                            progress.currentIndex,
                            progress.totalCount
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = progress.currentFileName,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { progress.currentFileProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.cancelImport() }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Post-Import Verified Original File Deletion Offer
    if (pendingOriginalDeleteUris.isNotEmpty() && importProgress == null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissOriginalDeletePrompt() },
            title = {
                Text(
                    text = stringResource(R.string.vault_import_delete_originals_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.vault_import_delete_originals_body,
                        pendingOriginalDeleteUris.size
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uris = pendingOriginalDeleteUris.map { Uri.parse(it) }
                        coroutineScope.launch {
                            viewModel.setSuppressBackgroundLock(true)
                            val immediate = MediaStorageHelper.permanentlyDeleteMedia(
                                context = context,
                                uris = uris,
                                intentSenderLauncher = deleteOriginalsLauncher
                            )
                            if (immediate) {
                                viewModel.setSuppressBackgroundLock(false)
                                val uriStrings = pendingOriginalDeleteUris.toSet()
                                val deletedIds = galleryMedia.filter { it.url in uriStrings }.map { it.id }.toSet()
                                if (deletedIds.isNotEmpty()) {
                                    LocalGalleryStore.deletePermanently(deletedIds)
                                }
                                LocalGalleryStore.refreshMedia(context)
                                viewModel.dismissOriginalDeletePrompt()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) {
                    Text(stringResource(R.string.vault_delete_originals), color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { viewModel.dismissOriginalDeletePrompt() }) {
                    Text(stringResource(R.string.vault_keep_originals))
                }
            }
        )
    }
}

@Composable
private fun GalleryImportTile(
    item: MediaItem,
    isSelected: Boolean,
    palette: VaultPalette,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val request = remember(item.id, item.url) {
        ImageRequest.Builder(context)
            .data(item.url)
            .size(256, 256)
            .apply {
                if (item.isVideo) {
                    decoderFactory(VideoFrameDecoder.Factory())
                }
            }
            .build()
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) palette.accent else palette.cardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = request,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (item.isVideo) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    if (item.duration.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(item.duration, color = Color.White, fontSize = 10.sp)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isSelected) palette.accent else Color.Black.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
