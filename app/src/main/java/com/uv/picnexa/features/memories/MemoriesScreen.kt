package com.uv.picnexa.features.memories

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.data.media.DeviceMediaFetcher
import com.uv.picnexa.data.media.MediaItem
import com.uv.picnexa.data.media.SampleDataProvider
import kotlinx.coroutines.delay

data class HighlightSlide(
    val title: String,
    val subtitle: String,
    val photoCount: Int,
    val videoCount: Int,
    val imageUrl: String
)

@Composable
fun MemoriesScreen(
    onMemoryClick: (memoryId: String) -> Unit,
    onTimeCapsuleClick: (capsuleId: String) -> Unit,
    onCalendarClick: () -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedYearFilter by remember { mutableStateOf("All") }
    val yearFilters = listOf("All", "2025", "2024", "2023", "2022")

    var realMediaList by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    LaunchedEffect(Unit) {
        if (DeviceMediaFetcher.hasMediaPermission(context)) {
            realMediaList = DeviceMediaFetcher.fetchDeviceMedia(context)
        }
    }

    val displayMediaList = if (realMediaList.isNotEmpty()) realMediaList else SampleDataProvider.sampleMediaList
    val photoCount = displayMediaList.count { !it.isVideo }
    val videoCount = displayMediaList.count { it.isVideo }
    val coverUrl = displayMediaList.firstOrNull()?.url ?: "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800"

    val slides = remember(displayMediaList) {
        listOf(
            HighlightSlide("This Month", "Your Highlights", photoCount, videoCount, coverUrl),
            HighlightSlide("Recent Memories", "Captured Moments", (photoCount / 2).coerceAtLeast(1), (videoCount / 2).coerceAtLeast(1), displayMediaList.getOrNull(1)?.url ?: coverUrl),
            HighlightSlide("Travel Highlights", "On the Road", (photoCount / 3).coerceAtLeast(1), 1, displayMediaList.getOrNull(2)?.url ?: coverUrl)
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })

    // Dialog & Action States
    var showSlideshowModal by remember { mutableStateOf(false) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }

    var newAlbumName by remember { mutableStateOf("") }
    var lockCapsuleName by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Memories",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = Color(0xFF25251F)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFD2B56F),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(onClick = { }) {
                        Icon(
                            imageVector = Icons.Default.NotificationsNone,
                            contentDescription = "Notifications",
                            tint = Color(0xFF25251F),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Year/Month Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(yearFilters) { year ->
                        val isSelected = year == selectedYearFilter
                        Surface(
                            onClick = { selectedYearFilter = year },
                            shape = CircleShape,
                            color = if (isSelected) Color(0xFFD5B56E) else Color(0xFFF0ECF9),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = year,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (isSelected) Color.White else Color(0xFF25251F)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Highlight Carousel ("This Month" Recap Hero Card)
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                    ) { pageIdx ->
                        val slide = slides[pageIdx]
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { showSlideshowModal = true }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = slide.imageUrl,
                                    contentDescription = slide.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Dark Gradient Overlay
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(0.7f)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                            )
                                        )
                                )

                                // Play Slideshow Button
                                Surface(
                                    onClick = { showSlideshowModal = true },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.45f),
                                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 20.dp)
                                        .size(54.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Play Slideshow",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }

                                // Title & Details at Bottom Left
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(20.dp)
                                ) {
                                    Text(
                                        text = slide.title,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = Color.White
                                    )

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = slide.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("${slide.photoCount} Photos", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text("•", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                                        Spacer(modifier = Modifier.width(12.dp))

                                        Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("${slide.videoCount} Videos", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Carousel Indicators
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(slides.size) { idx ->
                            val isSelected = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(if (isSelected) 8.dp else 6.dp)
                                    .background(
                                        color = if (isSelected) Color(0xFFD5B56E) else Color.LightGray.copy(alpha = 0.6f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            // 3. Key Collections Grid (2 Columns)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MemoryCollectionCard(
                        title = "Year in Review\n2024",
                        imageUrl = displayMediaList.getOrNull(0)?.url ?: "https://images.unsplash.com/photo-1498931299472-f7a63a5a1cfa?w=800",
                        icon = Icons.Default.Image,
                        onClick = { onMemoryClick("year_2024") },
                        modifier = Modifier.weight(1f)
                    )

                    MemoryCollectionCard(
                        title = "Travel\nCollections",
                        imageUrl = displayMediaList.getOrNull(1)?.url ?: "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800",
                        icon = Icons.Default.Place,
                        onClick = onMapClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MemoryCollectionCard(
                        title = "Birthdays",
                        imageUrl = displayMediaList.getOrNull(2)?.url ?: "https://images.unsplash.com/photo-1530103862676-de8c9debad1d?w=800",
                        icon = Icons.Default.Cake,
                        onClick = { onMemoryClick("birthdays") },
                        modifier = Modifier.weight(1f)
                    )

                    MemoryCollectionCard(
                        title = "Time Capsule",
                        subtitle = "Lock memories for the future",
                        imageUrl = displayMediaList.getOrNull(3)?.url ?: "https://images.unsplash.com/photo-1501785888041-af3ef285b470?w=800",
                        icon = Icons.Default.HourglassTop,
                        onClick = { showLockDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Quick Actions Section
            item {
                Surface(
                    color = Color(0xFFF9F7F2),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Quick Actions",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFF25251F)
                            )

                            TextButton(onClick = { }) {
                                Text(
                                    text = "See All",
                                    color = Color(0xFFD5B56E),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            QuickActionButton(
                                label = "Create Album",
                                icon = Icons.Default.Image,
                                containerColor = Color(0xFFEDE7F6),
                                iconColor = Color(0xFFD5B56E),
                                onClick = { showCreateAlbumDialog = true }
                            )

                            QuickActionButton(
                                label = "Make Slideshow",
                                icon = Icons.Default.PlayArrow,
                                containerColor = Color(0xFFFFEBEE),
                                iconColor = Color(0xFFE53935),
                                onClick = { showSlideshowModal = true }
                            )

                            QuickActionButton(
                                label = "Lock Album",
                                icon = Icons.Default.Lock,
                                containerColor = Color(0xFFE8F5E9),
                                iconColor = Color(0xFF2E7D32),
                                onClick = { showLockDialog = true }
                            )

                            QuickActionButton(
                                label = "Share Collection",
                                icon = Icons.Default.Share,
                                containerColor = Color(0xFFFFF3E0),
                                iconColor = Color(0xFFEF6C00),
                                onClick = { showShareDialog = true }
                            )
                        }
                    }
                }
            }
        }

        // Interactive Feature Modals & Dialogs
        if (showSlideshowModal) {
            SlideshowStoryPlayer(
                realMediaList = displayMediaList,
                onClose = { showSlideshowModal = false }
            )
        }

        if (showCreateAlbumDialog) {
            AlertDialog(
                onDismissRequest = { showCreateAlbumDialog = false },
                title = { Text("Create New Album", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Enter a name for your custom memory album:")
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = newAlbumName,
                            onValueChange = { newAlbumName = it },
                            label = { Text("Album Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showCreateAlbumDialog = false }) {
                        Text("Create", color = Color(0xFFD5B56E), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateAlbumDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showLockDialog) {
            AlertDialog(
                onDismissRequest = { showLockDialog = false },
                title = { Text("Lock Time Capsule / Album", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Set a capsule title to lock in the Private Vault for future unlock:")
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = lockCapsuleName,
                            onValueChange = { lockCapsuleName = it },
                            label = { Text("Capsule / Album Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showLockDialog = false }) {
                        Text("Lock & Secure", color = Color(0xFFD5B56E), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLockDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showShareDialog) {
            AlertDialog(
                onDismissRequest = { showShareDialog = false },
                title = { Text("Share Memory Collection", fontWeight = FontWeight.Bold) },
                text = { Text("Generate a shareable video story of your memory highlights to send to friends and family.") },
                confirmButton = {
                    TextButton(onClick = { showShareDialog = false }) {
                        Text("Share Story", color = Color(0xFFD5B56E), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showShareDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

@Composable
fun MemoryCollectionCard(
    title: String,
    imageUrl: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF2EEDF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .height(150.dp)
            .clickable { onClick() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Gradient Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(20.dp)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 20.sp
                    ),
                    color = Color.White
                )

                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun QuickActionButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = label, tint = iconColor, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF25251F)
        )
    }
}

@Composable
fun SlideshowStoryPlayer(
    realMediaList: List<MediaItem>,
    onClose: () -> Unit
) {
    val sampleSlides = if (realMediaList.isNotEmpty()) {
        realMediaList.map { it.url }.take(10)
    } else {
        listOf(
            "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800",
            "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800",
            "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=800",
            "https://images.unsplash.com/photo-1501785888041-af3ef285b470?w=800"
        )
    }

    var currentSlideIdx by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, currentSlideIdx) {
        if (isPlaying) {
            progress = 0f
            while (progress < 1f) {
                delay(50)
                progress += 0.02f
            }
            if (currentSlideIdx < sampleSlides.size - 1) {
                currentSlideIdx++
            } else {
                onClose()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AsyncImage(
            model = sampleSlides[currentSlideIdx],
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Top Story Progress Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 40.dp, start = 16.dp, end = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sampleSlides.forEachIndexed { index, _ ->
                    val itemProgress = when {
                        index < currentSlideIdx -> 1f
                        index == currentSlideIdx -> progress
                        else -> 0f
                    }
                    LinearProgressIndicator(
                        progress = { itemProgress },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Memory Highlights", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }

        // Bottom Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { isPlaying = !isPlaying }) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}
