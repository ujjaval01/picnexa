package com.uv.picnexa.features.viewer

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieClipSpec
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.uv.picnexa.R
import com.uv.picnexa.data.media.LocalGalleryStore
import com.uv.picnexa.data.media.MediaItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val ViewerBgDark = Color(0xFF07050A)
private val AccentPink = Color(0xFFFF4D8D)
private val AccentMagenta = Color(0xFFC2388C)
private val AccentViolet = Color(0xFF8C3BFF)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PhotoViewerScreen(
    mediaId: String,
    mediaList: List<String>,
    initialIndex: Int,
    onClose: () -> Unit,
    onVideoClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val decodedMediaId = remember(mediaId) { Uri.decode(mediaId) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        LocalGalleryStore.ensureInitialized(context)
    }

    val allActiveMedia by LocalGalleryStore.activeMedia.collectAsState()

    val decodedFilterIds = remember(mediaList) {
        mediaList.map { Uri.decode(it) }.toSet()
    }

    val itemsList = remember(allActiveMedia, decodedFilterIds) {
        if (decodedFilterIds.isNotEmpty()) {
            val filtered = allActiveMedia.filter { it.id in decodedFilterIds }
            filtered.ifEmpty { allActiveMedia }
        } else {
            allActiveMedia
        }
    }

    val safeInitialPage = remember(itemsList.isNotEmpty()) {
        val idx = itemsList.indexOfFirst { it.id == decodedMediaId }
            .takeIf { it != -1 } ?: initialIndex
        idx.coerceIn(0, (itemsList.size - 1).coerceAtLeast(0))
    }

    val pagerState = rememberPagerState(
        initialPage = safeInitialPage,
        pageCount = { itemsList.size }
    )
    val filmstripListState = rememberLazyListState()

    var isCurrentPageZoomed by remember { mutableStateOf(false) }
    var isDraggingDown by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }

    // Instant Undo stack (max 2 photos can be undone at a time)
    val undoStack = remember { mutableStateListOf<LocalGalleryStore.TrashedRecord>() }
    val deleteIconBounce = remember { Animatable(1f) }
    val deleteIconShake = remember { Animatable(0f) }
    val undoIconSpin = remember { Animatable(0f) }
    var deleteTriggerNonce by remember { mutableIntStateOf(0) }
    var deleteBurstTrigger by remember { mutableIntStateOf(0) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(deleteBurstTrigger) {
        if (deleteBurstTrigger > 0) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, tween(durationMillis = 520))
        }
    }

    // Keep filmstrip synced when swiping the main photo
    LaunchedEffect(pagerState.currentPage, itemsList.size) {
        isCurrentPageZoomed = false
        if (itemsList.isNotEmpty() && pagerState.currentPage in itemsList.indices) {
            val targetThumb = (pagerState.currentPage - 2).coerceAtLeast(0)
            filmstripListState.animateScrollToItem(targetThumb)
        }
    }

    val currentIndex = pagerState.currentPage.coerceIn(0, (itemsList.size - 1).coerceAtLeast(0))
    val currentMedia = itemsList.getOrNull(currentIndex)

    fun playTrashBounce() {
        coroutineScope.launch {
            deleteIconBounce.snapTo(1f)
            deleteIconBounce.animateTo(1.32f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            deleteIconBounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        coroutineScope.launch {
            deleteIconShake.snapTo(0f)
            deleteIconShake.animateTo(-14f, tween(55))
            deleteIconShake.animateTo(14f, tween(65))
            deleteIconShake.animateTo(-8f, tween(55))
            deleteIconShake.animateTo(0f, tween(55))
        }
    }

    fun triggerTrash(media: MediaItem) {
        val currentPageIdx = pagerState.currentPage
        val record = LocalGalleryStore.moveToTrash(media.id) ?: return
        if (undoStack.size >= 2) {
            undoStack.removeAt(0)
        }
        undoStack.add(record)
        playTrashBounce()
        deleteBurstTrigger++

        val remainingCount = (itemsList.size - 1).coerceAtLeast(0)
        if (remainingCount > 0) {
            val nextPage = currentPageIdx.coerceIn(0, remainingCount - 1)
            coroutineScope.launch {
                pagerState.animateScrollToPage(nextPage)
            }
        } else if (undoStack.isEmpty()) {
            onClose()
        }
    }

    fun triggerUndo() {
        if (undoStack.isEmpty()) return
        val record = undoStack.removeAt(undoStack.lastIndex)
        coroutineScope.launch {
            undoIconSpin.snapTo(0f)
            undoIconSpin.animateTo(-360f, tween(260))
            undoIconSpin.snapTo(0f)
        }
        val restoredIndex = LocalGalleryStore.restoreFromTrash(record)
        coroutineScope.launch {
            delay(16)
            val target = restoredIndex.coerceIn(0, (LocalGalleryStore.activeMedia.value.size - 1).coerceAtLeast(0))
            pagerState.animateScrollToPage(target)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ViewerBgDark)
    ) {
        // Ambient Purple / Magenta Glow Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right soft violet glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AccentViolet.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.95f, size.height * 0.14f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.95f, size.height * 0.14f),
                radius = size.width * 0.65f
            )

            // Bottom-right subtle violet ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AccentViolet.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.96f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.96f),
                radius = size.width * 0.55f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. TOP BAR: Back Arrow | "93 of 404" + Date | Info Icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                if (currentMedia != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${currentIndex + 1} of ${itemsList.size}",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentMedia.groupDate,
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                IconButton(
                    onClick = { if (currentMedia != null) showInfoSheet = true }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Info",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // 2. TOP AREA (Main View): Rounded photo card with pinch-to-zoom, horizontal swipe & swipe-down to trash
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (itemsList.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Moved to Trash",
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        userScrollEnabled = !isCurrentPageZoomed && !isDraggingDown,
                        key = { idx -> itemsList.getOrNull(idx)?.id ?: idx },
                        modifier = Modifier.fillMaxSize()
                    ) { pageIdx ->
                        val pageItem = itemsList.getOrNull(pageIdx) ?: return@HorizontalPager
                        ZoomableSwipeToTrashPhoto(
                            media = pageItem,
                            isCurrentPage = pageIdx == pagerState.currentPage,
                            deleteTriggerNonce = deleteTriggerNonce,
                            onZoomChanged = { zoomed ->
                                if (pageIdx == pagerState.currentPage) {
                                    isCurrentPageZoomed = zoomed
                                }
                            },
                            onDragStateChanged = { dragging ->
                                isDraggingDown = dragging
                            },
                            onSwipeDownTrash = {
                                triggerTrash(pageItem)
                            },
                            onVideoClick = { onVideoClick(pageItem.id) }
                        )
                    }
                }
            }

            // 3. MIDDLE ACTION BAR: Heart | Prominent Pink Trash | Undo, cradled by curved glowing purple arc
            if (currentMedia != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Curved glowing purple arc behind the action buttons
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Subtle radial glow behind center trash button
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AccentMagenta.copy(alpha = 0.28f),
                                    AccentViolet.copy(alpha = 0.10f),
                                    Color.Transparent
                                ),
                                center = Offset(w / 2f, h * 0.56f),
                                radius = w * 0.48f
                            ),
                            center = Offset(w / 2f, h * 0.56f),
                            radius = w * 0.48f
                        )

                        // Curved U-shaped glowing arc cradling the buttons
                        val arcPath = Path().apply {
                            moveTo(-w * 0.05f, h * 0.22f)
                            quadraticTo(
                                w * 0.5f, h * 1.18f,
                                w * 1.05f, h * 0.22f
                            )
                        }

                        // Soft outer glow stroke
                        drawPath(
                            path = arcPath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    AccentViolet.copy(alpha = 0.35f),
                                    AccentMagenta.copy(alpha = 0.45f),
                                    AccentViolet.copy(alpha = 0.35f),
                                    Color.Transparent
                                )
                            ),
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Crisp inner neon line
                        drawPath(
                            path = arcPath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    AccentViolet.copy(alpha = 0.7f),
                                    AccentPink.copy(alpha = 0.75f),
                                    AccentViolet.copy(alpha = 0.7f),
                                    Color.Transparent
                                )
                            ),
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    val heartComposition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.heart_burst))
                    val heartAnimatable = rememberLottieAnimatable()

                    LaunchedEffect(currentMedia.id) {
                        if (currentMedia.isFavorite) {
                            heartAnimatable.snapTo(heartComposition, progress = 0.5f)
                        } else {
                            heartAnimatable.snapTo(heartComposition, progress = 0f)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 40.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Animated Heart / Favorite
                        Surface(
                            onClick = {
                                val nextFav = !currentMedia.isFavorite
                                LocalGalleryStore.toggleFavorite(currentMedia.id)
                                coroutineScope.launch {
                                    if (nextFav && heartComposition != null) {
                                        heartAnimatable.animate(
                                            composition = heartComposition,
                                            iterations = 1,
                                            speed = 2.2f,
                                            clipSpec = LottieClipSpec.Progress(0f, 0.85f)
                                        )
                                    } else {
                                        heartAnimatable.snapTo(heartComposition, progress = 0f)
                                    }
                                }
                            },
                            shape = CircleShape,
                            color = Color(0xFF1F1A29).copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if ((currentMedia.isFavorite || heartAnimatable.isPlaying) && heartComposition != null) {
                                    LottieAnimation(
                                        composition = heartComposition,
                                        progress = { heartAnimatable.progress },
                                        modifier = Modifier.size(54.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        // Center: Prominent Glowing Pink Trash Button with Burst Rays & Success Checkmark
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(94.dp)
                        ) {
                            // Step 4: Radial Pink Burst Rays on Deletion Complete
                            val bp = burstProgress.value
                            if (deleteBurstTrigger > 0 && bp in 0.01f..0.99f) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val rayAlpha = (1f - bp).coerceIn(0f, 1f)
                                    val innerR = 34.dp.toPx() + (bp * 8.dp.toPx())
                                    val outerR = 44.dp.toPx() + (bp * 16.dp.toPx())
                                    val anglesDeg = listOf(-145f, -118f, -90f, -62f, -35f, 35f, 145f)
                                    anglesDeg.forEach { deg ->
                                        val rad = Math.toRadians(deg.toDouble())
                                        val start = Offset(
                                            cx + (kotlin.math.cos(rad) * innerR).toFloat(),
                                            cy + (kotlin.math.sin(rad) * innerR).toFloat()
                                        )
                                        val end = Offset(
                                            cx + (kotlin.math.cos(rad) * outerR).toFloat(),
                                            cy + (kotlin.math.sin(rad) * outerR).toFloat()
                                        )
                                        drawLine(
                                            color = AccentPink.copy(alpha = rayAlpha),
                                            start = start,
                                            end = end,
                                            strokeWidth = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }

                                // Success Checkmark Circle above Pink Trash Button
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .graphicsLayer {
                                            val s = if (bp < 0.3f) (bp / 0.3f) else 1f
                                            scaleX = s
                                            scaleY = s
                                            alpha = (1f - ((bp - 0.55f).coerceAtLeast(0f) / 0.45f)).coerceIn(0f, 1f)
                                            translationY = -12.dp.toPx() - (bp * 8.dp.toPx())
                                        }
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(AccentPink)
                                        .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Deleted",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // Outer halo ring
                            Box(
                                modifier = Modifier
                                    .size(82.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                AccentPink.copy(alpha = 0.32f),
                                                AccentViolet.copy(alpha = 0.12f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = AccentPink.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                            )

                            // Main gradient circle
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                AccentPink,
                                                AccentMagenta
                                            )
                                        )
                                    )
                                    .clickable {
                                        deleteTriggerNonce++
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Move to Trash",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .graphicsLayer {
                                            scaleX = deleteIconBounce.value
                                            scaleY = deleteIconBounce.value
                                            rotationZ = deleteIconShake.value
                                        }
                                )
                            }
                        }

                        // Right: Crisp Visible Instant Undo Button (up to 2 photos)
                        val hasUndo = undoStack.isNotEmpty()
                        Box(contentAlignment = Alignment.TopEnd) {
                            Surface(
                                onClick = { triggerUndo() },
                                shape = CircleShape,
                                color = Color(0xFF1F1A29).copy(alpha = 0.92f),
                                border = BorderStroke(
                                    width = if (hasUndo) 1.5.dp else 1.dp,
                                    color = if (hasUndo) AccentPink.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = "Undo",
                                        tint = if (hasUndo) Color.White else Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier
                                            .size(28.dp)
                                            .graphicsLayer {
                                                rotationZ = undoIconSpin.value
                                            }
                                    )
                                }
                            }

                            if (hasUndo) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(AccentPink)
                                        .border(1.dp, Color.White, CircleShape)
                                ) {
                                    Text(
                                        text = undoStack.size.toString(),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. BOTTOM FILMSTRIP: Scrollable horizontal thumbnail strip synced with main photo
            if (itemsList.isNotEmpty()) {
                LazyRow(
                    state = filmstripListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(
                        items = itemsList,
                        key = { _, item -> item.id }
                    ) { idx, item ->
                        val isSelected = idx == currentIndex
                        Box(
                            modifier = Modifier
                                .size(
                                    width = if (isSelected) 54.dp else 44.dp,
                                    height = if (isSelected) 54.dp else 44.dp
                                )
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = AccentPink,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(idx)
                                    }
                                }
                        ) {
                            val thumbRequest = remember(item.url) {
                                ImageRequest.Builder(context)
                                    .data(item.url)
                                    .size(140, 140)
                                    .allowHardware(true)
                                    .build()
                            }
                            AsyncImage(
                                model = thumbRequest,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = if (isSelected) 1f else 0.6f
                                    }
                            )
                        }
                    }
                }
            }
        }

        // Photo Details & Share Bottom Sheet (triggered by top-right Info icon)
        if (showInfoSheet && currentMedia != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showInfoSheet = false },
                sheetState = sheetState,
                containerColor = Color(0xFF16121D),
                contentColor = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Photo Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AccentPink
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    DetailRow("Name", currentMedia.title)
                    DetailRow("Date", "${currentMedia.groupDate} • ${currentMedia.date}")
                    DetailRow("Location", currentMedia.location)
                    DetailRow("Resolution", currentMedia.resolution)
                    DetailRow("File Size", currentMedia.size)
                    if (currentMedia.tags.isNotEmpty()) {
                        DetailRow("Tags", currentMedia.tags.joinToString(", "))
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = if (currentMedia.url.startsWith("content://")) "image/*" else "text/plain"
                                if (currentMedia.url.startsWith("content://")) {
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(currentMedia.url))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                } else {
                                    putExtra(Intent.EXTRA_TEXT, "${currentMedia.title}\n${currentMedia.url}")
                                }
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share photo"))
                        },
                        border = BorderStroke(1.dp, AccentPink.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Photo")
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    iconScale: Float = 1f
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xFF1F1A29).copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier.size(56.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
    }
}

@Composable
private fun ZoomableSwipeToTrashPhoto(
    media: MediaItem,
    isCurrentPage: Boolean,
    deleteTriggerNonce: Int,
    onZoomChanged: (Boolean) -> Unit,
    onDragStateChanged: (Boolean) -> Unit,
    onSwipeDownTrash: () -> Unit,
    onVideoClick: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val scaleAnim = remember { Animatable(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val dragDownAnim = remember { Animatable(0f) }
    var isTrashing by remember { mutableStateOf(false) }

    // Trigger Step 2 -> Step 3 -> Step 4 shrink & drop animation when center Delete button is tapped
    LaunchedEffect(deleteTriggerNonce) {
        if (deleteTriggerNonce > 0 && isCurrentPage && !isTrashing) {
            isTrashing = true
            val dropTargetY = (containerSize.height.takeIf { it > 0 } ?: 1000).toFloat() * 0.54f
            dragDownAnim.animateTo(
                targetValue = dropTargetY,
                animationSpec = tween(durationMillis = 270)
            )
            onSwipeDownTrash()
            dragDownAnim.snapTo(0f)
            isTrashing = false
        }
    }

    val trashThresholdPx = with(density) { 140.dp.toPx() }
    val dragProgress = (dragDownAnim.value / trashThresholdPx).coerceIn(0f, 1f)
    val pastThreshold = dragDownAnim.value >= trashThresholdPx

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(media.id) {
                detectTapGestures(
                    onDoubleTap = {
                        coroutineScope.launch {
                            if (scaleAnim.value > 1.05f) {
                                offsetX = 0f
                                offsetY = 0f
                                onZoomChanged(false)
                                scaleAnim.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
                            } else {
                                onZoomChanged(true)
                                scaleAnim.animateTo(2.5f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        }
                    }
                )
            }
            .pointerInput(media.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var totalDx = 0f
                    var totalDy = 0f
                    var verticalDragLocked = false
                    var transformLocked = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount == 0) break

                        if (pressedCount > 1 || scaleAnim.value > 1.02f) {
                            transformLocked = true
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroidSize = event.calculateCentroidSize(useCurrent = false)

                            if (zoomChange != 1f || centroidSize > 0f || scaleAnim.value > 1.02f) {
                                val newScale = (scaleAnim.value * zoomChange).coerceIn(1f, 4f)
                                coroutineScope.launch {
                                    scaleAnim.snapTo(newScale)
                                }
                                onZoomChanged(newScale > 1.02f)

                                if (newScale > 1.02f) {
                                    val maxOffsetX = (containerSize.width * (newScale - 1f)) / 2f
                                    val maxOffsetY = (containerSize.height * (newScale - 1f)) / 2f
                                    offsetX = (offsetX + panChange.x).coerceIn(-maxOffsetX, maxOffsetX)
                                    offsetY = (offsetY + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }

                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } else if (!transformLocked && pressedCount == 1) {
                            val change = event.changes.first()
                            val dx = change.position.x - change.previousPosition.x
                            val dy = change.position.y - change.previousPosition.y
                            totalDx += dx
                            totalDy += dy

                            if (!verticalDragLocked) {
                                if (totalDy > touchSlop && abs(totalDy) > abs(totalDx) * 1.25f) {
                                    verticalDragLocked = true
                                    onDragStateChanged(true)
                                }
                            }

                            if (verticalDragLocked) {
                                change.consume()
                                val nextDrag = (dragDownAnim.value + dy).coerceAtLeast(0f)
                                coroutineScope.launch {
                                    dragDownAnim.snapTo(nextDrag)
                                }
                            }
                        }
                    }

                    if (verticalDragLocked) {
                        onDragStateChanged(false)
                        if (dragDownAnim.value >= trashThresholdPx && !isTrashing) {
                            isTrashing = true
                            coroutineScope.launch {
                                val targetExit = (containerSize.height.takeIf { it > 0 } ?: 1000).toFloat() * 0.58f
                                dragDownAnim.animateTo(
                                    targetValue = targetExit,
                                    animationSpec = tween(durationMillis = 220)
                                )
                                onSwipeDownTrash()
                                dragDownAnim.snapTo(0f)
                                isTrashing = false
                            }
                        } else {
                            coroutineScope.launch {
                                dragDownAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Step 2 & 3: Glowing Pink Funnel Beam + Downward Chevrons pointing into Trash Button
        if (dragDownAnim.value > 8f) {
            val funnelAlpha = if (isTrashing) {
                (1f - (dragDownAnim.value / ((containerSize.height.takeIf { it > 0 } ?: 1000).toFloat() * 0.54f))).coerceIn(0.25f, 1f)
            } else {
                (dragProgress * 1.15f).coerceIn(0f, 1f)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val w = size.width
                val h = size.height
                val topHalfWidth = (w * 0.24f) * (1f - (dragProgress * 0.3f))
                val bottomHalfWidth = 22.dp.toPx()

                val funnelPath = Path().apply {
                    moveTo(w / 2f - topHalfWidth, 0f)
                    lineTo(w / 2f + topHalfWidth, 0f)
                    lineTo(w / 2f + bottomHalfWidth, h)
                    lineTo(w / 2f - bottomHalfWidth, h)
                    close()
                }
                drawPath(
                    path = funnelPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            AccentPink.copy(alpha = 0.22f * funnelAlpha),
                            AccentPink.copy(alpha = 0.55f * funnelAlpha)
                        )
                    )
                )

                // Triple downward chevron arrows (vvv) inside the beam
                val chevronSize = 8.dp.toPx()
                for (i in 0..2) {
                    val cy = h * (0.48f + i * 0.14f)
                    val chevronAlpha = ((0.45f + i * 0.25f) * funnelAlpha).coerceIn(0f, 1f)
                    val chevPath = Path().apply {
                        moveTo(w / 2f - chevronSize, cy - chevronSize * 0.5f)
                        lineTo(w / 2f, cy + chevronSize * 0.45f)
                        lineTo(w / 2f + chevronSize, cy - chevronSize * 0.5f)
                    }
                    drawPath(
                        path = chevPath,
                        color = Color.White.copy(alpha = chevronAlpha),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Main High-Resolution Photo inside exact-fit rounded card frame (tilts, glows pink, shrinks & drops into Delete)
        val dropProgress = if (isTrashing) {
            (dragDownAnim.value / ((containerSize.height.takeIf { it > 0 } ?: 1000).toFloat() * 0.54f)).coerceIn(0f, 1f)
        } else {
            dragProgress * 0.35f
        }
        val dragScale = (1f - (dropProgress * 0.88f)).coerceIn(0.10f, 1f)
        val dragAlpha = (1f - (dropProgress * 0.95f)).coerceIn(0f, 1f)
        val tiltAngle = if (isTrashing) 4.5f * (1f - dropProgress) else 4.5f * dragProgress
        val isSwipingOrDropping = dragDownAnim.value > 8f
        val isZoomed = scaleAnim.value > 1.02f

        Box(
            modifier = Modifier
                .then(
                    if (isZoomed) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .wrapContentSize()
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    }
                )
                .graphicsLayer {
                    val effectiveScale = scaleAnim.value * dragScale
                    scaleX = effectiveScale
                    scaleY = effectiveScale
                    translationX = offsetX
                    translationY = offsetY + dragDownAnim.value
                    rotationZ = tiltAngle
                    alpha = dragAlpha
                }
                .clip(RoundedCornerShape(if (isZoomed) 0.dp else 18.dp))
                .then(
                    if (!isZoomed) {
                        Modifier.border(
                            width = if (isSwipingOrDropping) 2.5.dp else 1.5.dp,
                            brush = if (isSwipingOrDropping) {
                                Brush.linearGradient(colors = listOf(Color.White, AccentPink))
                            } else {
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.34f),
                                        Color.White.copy(alpha = 0.34f)
                                    )
                                )
                            },
                            shape = RoundedCornerShape(18.dp)
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = media.url,
                contentDescription = media.title,
                contentScale = ContentScale.Fit,
                modifier = if (isZoomed) Modifier.fillMaxSize() else Modifier.wrapContentSize()
            )
        }

        if (media.isVideo && dragDownAnim.value < 4f) {
            Surface(
                onClick = onVideoClick,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayCircleOutline,
                        contentDescription = "Play Video",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.6f),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
