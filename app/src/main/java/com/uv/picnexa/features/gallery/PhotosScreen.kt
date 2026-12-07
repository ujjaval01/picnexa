package com.uv.picnexa.features.gallery

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.uv.picnexa.core.design.PicnexaActionButton
import com.uv.picnexa.core.design.PicnexaBrandLogo
import com.uv.picnexa.core.design.PicnexaEmptyState
import com.uv.picnexa.core.design.PicnexaFilterChip
import com.uv.picnexa.core.design.PicnexaGlassBackground
import com.uv.picnexa.core.design.PicnexaMediaCard
import com.uv.picnexa.core.design.PicnexaSelectionActionBar
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.core.theme.isDarkTheme
import com.uv.picnexa.data.media.DeviceMediaFetcher
import com.uv.picnexa.data.media.LocalGalleryStore
import com.uv.picnexa.data.media.MediaStorageHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PhotosScreen(
    onPhotoClick: (mediaId: String, mediaList: List<String>, initialIndex: Int) -> Unit,
    onSearchClick: () -> Unit,
    onSelectionMode: () -> Unit,
    onCalendarClick: () -> Unit = {},
    initialFilter: String = "All",
    onBackClick: (() -> Unit)? = null,
    onSelectionModeChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var selectedFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var gridColumns by remember { mutableIntStateOf(3) }
    var sortOption by remember { mutableStateOf("Newest") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var newAlbumName by remember { mutableStateOf("") }
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedMediaIds = remember { mutableStateListOf<String>() }

    var hasPermission by remember { mutableStateOf(DeviceMediaFetcher.hasMediaPermission(context)) }
    var hasInstantDeleteAccess by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.R || MediaStorageHelper.hasSilentManageMediaAccess(context)
        )
    }
    var dismissInstantDeleteBanner by remember { mutableStateOf(false) }
    var manualPermissionClick by remember { mutableStateOf(false) }
    var permissionLaunchTimeMs by remember { mutableLongStateOf(0L) }
    val allMedia by LocalGalleryStore.activeMedia.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowHasPerm = DeviceMediaFetcher.hasMediaPermission(context)
                if (nowHasPerm && !hasPermission) {
                    LocalGalleryStore.ensureInitialized(context, forceRefresh = true)
                }
                hasPermission = nowHasPerm
                hasInstantDeleteAccess = Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
                    MediaStorageHelper.hasSilentManageMediaAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val elapsed = System.currentTimeMillis() - permissionLaunchTimeMs
        val granted = DeviceMediaFetcher.hasMediaPermission(context)
        hasPermission = granted
        LocalGalleryStore.ensureInitialized(context, forceRefresh = granted)

        if (!granted && manualPermissionClick && elapsed < 650L) {
            // Android suppressed the runtime dialog ("Don't ask again") -> open App Settings directly
            manualPermissionClick = false
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return@rememberLauncherForActivityResult
        }
        manualPermissionClick = false

        if (granted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            !MediaStorageHelper.hasSilentManageMediaAccess(context)
        ) {
            val prefs = context.getSharedPreferences("picnexa_prefs", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("asked_manage_media_once", false)) {
                prefs.edit().putBoolean("asked_manage_media_once", true).apply()
                MediaStorageHelper.openInstantDeletePermissionSettings(context)
            }
        }
    }

    LaunchedEffect(Unit) {
        LocalGalleryStore.ensureInitialized(context)
        if (!hasPermission) {
            val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                arrayOf(
                    android.Manifest.permission.READ_MEDIA_IMAGES,
                    android.Manifest.permission.READ_MEDIA_VIDEO
                )
            } else {
                arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            permissionLauncher.launch(permissionsToRequest)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            !MediaStorageHelper.hasSilentManageMediaAccess(context)
        ) {
            val prefs = context.getSharedPreferences("picnexa_prefs", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("asked_manage_media_once", false)) {
                prefs.edit().putBoolean("asked_manage_media_once", true).apply()
                MediaStorageHelper.openInstantDeletePermissionSettings(context)
            }
        }
    }

    val filteredMedia = remember(allMedia, selectedFilter, sortOption) {
        val base = when (selectedFilter) {
            "Photos" -> allMedia.filter { !it.isVideo }
            "Videos" -> allMedia.filter { it.isVideo }
            "Favorites" -> allMedia.filter { it.isFavorite }
            else -> allMedia
        }
        when (sortOption) {
            "Oldest" -> base.reversed()
            "Name" -> base.sortedBy { it.title.lowercase() }
            "Size" -> base.sortedByDescending {
                it.size.substringBefore(" ").toDoubleOrNull() ?: 0.0
            }
            else -> base // "Newest" (already sorted newest first)
        }
    }

    val mediaIdToIndex = remember(filteredMedia) {
        filteredMedia.withIndex().associate { (idx, item) -> item.id to idx }
    }
    val mediaIdList = remember(filteredMedia) {
        filteredMedia.map { it.id }
    }
    val groupedMedia = remember(filteredMedia) {
        filteredMedia.groupBy { it.groupDate }
    }
    val selectedItems = remember(filteredMedia, selectedMediaIds.toList()) {
        filteredMedia.filter { it.id in selectedMediaIds }
    }

    LaunchedEffect(isSelectionMode, selectedMediaIds.size) {
        onSelectionModeChange(isSelectionMode && selectedMediaIds.isNotEmpty())
    }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedMediaIds.clear()
    }

    PicnexaGlassBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Surface(
                    color = Color.Transparent,
                    tonalElevation = 0.dp
                ) {
                if (onBackClick != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "$initialFilter (${filteredMedia.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else if (isSelectionMode) {
                    // Selection Mode Header Bar: Calendar, Sort, and More 3-dots are INVISIBLE!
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
                                selectedMediaIds.clear()
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel Selection",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${selectedMediaIds.size} Selected",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = brandGold()
                            )
                        }

                        // Select All / Deselect All Toggle Button
                        val isAllSelected = selectedMediaIds.size >= filteredMedia.size && filteredMedia.isNotEmpty()
                        androidx.compose.material3.TextButton(
                            onClick = {
                                if (isAllSelected) {
                                    selectedMediaIds.clear()
                                } else {
                                    selectedMediaIds.clear()
                                    selectedMediaIds.addAll(filteredMedia.map { it.id })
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
                    Column(
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(top = 0.dp)
                    ) {
                        // Header Bar (Reduced top space + Calendar, Sort & Filter, More ⋮)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PicnexaBrandLogo()

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // 1. Calendar
                                IconButton(onClick = onCalendarClick) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = "Calendar View",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }

                                // 2. Sort & Filter
                                Box {
                                    IconButton(onClick = { showSortMenu = true }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = "Sort & Filter",
                                            tint = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false }
                                    ) {
                                        listOf(
                                            "Newest" to "Date (Newest First)",
                                            "Oldest" to "Date (Oldest First)",
                                            "Name" to "Name (A–Z)",
                                            "Size" to "Size (Largest First)"
                                        ).forEach { (key, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                trailingIcon = {
                                                    if (sortOption == key) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    sortOption = key
                                                    showSortMenu = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // 3. More (⋮): Grid Layout, Select Photos, Create Album
                                Box {
                                    IconButton(onClick = { showMoreMenu = true }) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "More Options",
                                            tint = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showMoreMenu,
                                        onDismissRequest = { showMoreMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Grid Layout (${gridColumns}x)") },
                                            leadingIcon = {
                                                Icon(Icons.Default.GridView, contentDescription = null)
                                            },
                                            onClick = {
                                                gridColumns = when (gridColumns) {
                                                    3 -> 4
                                                    4 -> 2
                                                    else -> 3
                                                }
                                                showMoreMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Select Photos") },
                                            leadingIcon = {
                                                Icon(Icons.Default.SelectAll, contentDescription = null)
                                            },
                                            onClick = {
                                                isSelectionMode = true
                                                showMoreMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Create Album") },
                                            leadingIcon = {
                                                Icon(Icons.Default.CreateNewFolder, contentDescription = null)
                                            },
                                            onClick = {
                                                showMoreMenu = false
                                                showCreateAlbumDialog = true
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Responsive Filter Chips Bar (never truncates Favorites on small screens)
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            lazyRowItems(listOf("All", "Photos", "Videos", "Favorites")) { filter ->
                                PicnexaFilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = filter
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = { }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            if (!hasPermission) {
                val dark = isDarkTheme()
                val accentPurple = Color(0xFF8C5CFF)
                val accentPink = Color(0xFFFF4D8D)
                val cardBg = if (dark) Color(0xCC171425) else Color.White.copy(alpha = 0.72f)
                val titleColor = if (dark) Color.White else Color(0xFF161520)
                val subColor = if (dark) Color.White.copy(alpha = 0.70f) else Color(0xFF5A5868)

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 26.dp)
                        .padding(bottom = 84.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = cardBg,
                        border = BorderStroke(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    if (dark) Color.White.copy(alpha = 0.22f) else Color.White,
                                    accentPurple.copy(alpha = 0.45f),
                                    accentPink.copy(alpha = 0.40f)
                                )
                            )
                        ),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                accentPurple.copy(alpha = 0.18f),
                                                accentPink.copy(alpha = 0.22f)
                                            )
                                        )
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = accentPurple,
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Text(
                                text = "Permission Required",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Allow storage access to view, organize, and manage your photos & videos.",
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = subColor,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(26.dp))

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(accentPurple, accentPink)
                                        )
                                    )
                                    .clickable {
                                        manualPermissionClick = true
                                        permissionLaunchTimeMs = System.currentTimeMillis()
                                        val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            arrayOf(
                                                android.Manifest.permission.READ_MEDIA_IMAGES,
                                                android.Manifest.permission.READ_MEDIA_VIDEO
                                            )
                                        } else {
                                            arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                                        }
                                        permissionLauncher.launch(permissionsToRequest)
                                    }
                            ) {
                                Text(
                                    text = "Allow Permission",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            } else {
                if (!hasInstantDeleteAccess && !dismissInstantDeleteBanner && onBackClick == null) {
                val dark = isDarkTheme()
                val accentPurple = Color(0xFF8C5CFF)
                val accentPink = Color(0xFFFF4D8D)
                val cardBg = if (dark) Color(0xCC181526) else Color.White.copy(alpha = 0.78f)
                val titleColor = if (dark) Color.White else Color(0xFF171622)
                val subColor = if (dark) Color.White.copy(alpha = 0.65f) else Color(0xFF5D5B6B)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                accentPurple.copy(alpha = 0.55f),
                                accentPink.copy(alpha = 0.45f)
                            )
                        )
                    ),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            accentPurple.copy(alpha = 0.25f),
                                            accentPink.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = accentPink,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Instant Delete",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                            Text(
                                text = "Allow once to delete photos without popups",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = subColor
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(accentPurple, accentPink)
                                    )
                                )
                                .clickable { MediaStorageHelper.openInstantDeletePermissionSettings(context) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Allow",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = { dismissInstantDeleteBanner = true },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = subColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    coroutineScope.launch {
                        isRefreshing = true
                        LocalGalleryStore.refreshMedia(context)
                        isRefreshing = false
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
            if (filteredMedia.isEmpty()) {
                PicnexaEmptyState(
                    title = "No Photos Found",
                    description = "No media files were found on your device.",
                    icon = Icons.Default.PhotoLibrary,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    contentPadding = PaddingValues(
                        start = 3.dp,
                        end = 3.dp,
                        top = 0.dp,
                        bottom = 90.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    groupedMedia.forEach { (dateHeader, items) ->
                        item(
                            key = "header_$dateHeader",
                            contentType = "header",
                            span = { GridItemSpan(gridColumns) }
                        ) {
                            Text(
                                text = dateHeader,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp, start = 2.dp)
                            )
                        }

                        items(
                            items = items,
                            key = { it.id },
                            contentType = { if (it.isVideo) "video" else "image" }
                        ) { media ->
                            val selectionIdx = selectedMediaIds.indexOf(media.id)
                            val isSelected = selectionIdx >= 0
                            PicnexaMediaCard(
                                media = media,
                                onClick = {
                                    val index = mediaIdToIndex[media.id] ?: 0
                                    onPhotoClick(media.id, mediaIdList, index)
                                },
                                isSelectionMode = isSelectionMode,
                                isSelected = isSelected,
                                selectionNumber = if (isSelected) selectionIdx + 1 else null,
                                onSelectToggle = {
                                    if (isSelected) {
                                        selectedMediaIds.remove(media.id)
                                        if (selectedMediaIds.isEmpty()) isSelectionMode = false
                                    } else {
                                        selectedMediaIds.add(media.id)
                                    }
                                },
                                onLongClick = {
                                    isSelectionMode = true
                                    if (!isSelected) selectedMediaIds.add(media.id)
                                }
                            )
                        }
                    }
                }
            }
            }
            }
        }
        }

        PicnexaSelectionActionBar(
            selectedItems = selectedItems,
            totalCount = filteredMedia.size,
            onSelectAll = {
                if (selectedMediaIds.size == filteredMedia.size) {
                    selectedMediaIds.clear()
                    isSelectionMode = false
                } else {
                    selectedMediaIds.clear()
                    selectedMediaIds.addAll(filteredMedia.map { it.id })
                }
            },
            onClearSelection = {
                selectedMediaIds.clear()
                isSelectionMode = false
            },
            onToggleFavorite = { itemsToFav, fav ->
                LocalGalleryStore.setFavoriteForIds(itemsToFav.map { it.id }.toSet(), fav)
            },
            onDeleteSelected = { itemsToDelete ->
                LocalGalleryStore.moveMultipleToTrash(itemsToDelete.map { it.id }.toSet())
                selectedMediaIds.clear()
                isSelectionMode = false
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        )

        if (showCreateAlbumDialog) {
            AlertDialog(
                onDismissRequest = { showCreateAlbumDialog = false },
                title = { Text("Create New Album") },
                text = {
                    OutlinedTextField(
                        value = newAlbumName,
                        onValueChange = { newAlbumName = it },
                        label = { Text("Album Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            newAlbumName = ""
                            showCreateAlbumDialog = false
                            isSelectionMode = true
                        }
                    ) {
                        Text("Create", color = brandGold(), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateAlbumDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
        }
    }
}
