package com.uv.picnexa.features.viewer

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Restore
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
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
import com.uv.picnexa.data.media.MediaStorageHelper
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val ViewerBgDark = Color(0xFF07050A)
private val AccentPink = Color(0xFFFF4D8D)
private val AccentMagenta = Color(0xFFC2388C)
private val AccentViolet = Color(0xFF8C3BFF)

private data class ActiveTrashFlightState(
    val media: MediaItem,
    val translationX: Float,
    val translationY: Float,
    val scale: Float,
    val alpha: Float,
    val rotationZ: Float,
    val rotationX: Float
)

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
    val allTrashMedia by LocalGalleryStore.trashMedia.collectAsState()

    val decodedFilterIds = remember(mediaList) {
        mediaList.map { Uri.decode(it) }.toSet()
    }

    // Lock isTrashViewer ONCE on screen creation based on decodedMediaId
    val isTrashViewer = remember(decodedMediaId) {
        val inTrash = LocalGalleryStore.trashMedia.value.any { it.id == decodedMediaId }
        val inActive = LocalGalleryStore.activeMedia.value.any { it.id == decodedMediaId }
        inTrash || (!inActive && LocalGalleryStore.trashMedia.value.isNotEmpty())
    }

    val sourceMedia = if (isTrashViewer) allTrashMedia else allActiveMedia

    val itemsList = remember(sourceMedia, decodedFilterIds) {
        if (decodedFilterIds.isNotEmpty()) {
            val filtered = sourceMedia.filter { it.id in decodedFilterIds }
            filtered.ifEmpty { sourceMedia }
        } else {
            sourceMedia
        }
    }

    LaunchedEffect(itemsList.isEmpty(), isTrashViewer) {
        if (isTrashViewer && itemsList.isEmpty()) {
            onClose()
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
    var deletePulseTrigger by remember { mutableIntStateOf(0) }
    val pulseProgress = remember { Animatable(0f) }

    // Actual layout coordinates (in root space) for magnetic curved drop into the pink Delete button
    var rootTopLeftInRoot by remember { mutableStateOf(Offset.Zero) }
    var photoContainerCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var photoContainerSize by remember { mutableStateOf(IntSize.Zero) }
    var deleteButtonCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var isMagneticThresholdReached by remember { mutableStateOf(false) }
    var activeFlight by remember { mutableStateOf<ActiveTrashFlightState?>(null) }

    LaunchedEffect(deletePulseTrigger) {
        if (deletePulseTrigger > 0) {
            pulseProgress.snapTo(0f)
            pulseProgress.animateTo(1f, tween(durationMillis = 380, easing = FastOutSlowInEasing))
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

    fun playTrashAbsorb() {
        coroutineScope.launch {
            deleteIconBounce.snapTo(1f)
            // Brief inward dip as the photo is absorbed, then gentle spring rebound
            deleteIconBounce.animateTo(0.84f, tween(75))
            deleteIconBounce.animateTo(
                1.18f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
            deleteIconBounce.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        }
        coroutineScope.launch {
            deleteIconShake.snapTo(0f)
            deleteIconShake.animateTo(-7f, tween(60))
            deleteIconShake.animateTo(5f, tween(70))
            deleteIconShake.animateTo(0f, tween(70))
        }
    }

    fun finalizeTrash(media: MediaItem) {
        val currentPageIdx = pagerState.currentPage
        val record = LocalGalleryStore.moveToTrash(media.id) ?: return
        if (undoStack.size >= 2) {
            undoStack.removeAt(0)
        }
        undoStack.add(record)
        isMagneticThresholdReached = false
        playTrashAbsorb()
        deletePulseTrigger++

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

    fun finalizeUndo(record: LocalGalleryStore.TrashedRecord) {
        undoStack.remove(record)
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

    var pendingTrashMedia by remember { mutableStateOf<MediaItem?>(null) }
    var pendingUndoRecord by remember { mutableStateOf<LocalGalleryStore.TrashedRecord?>(null) }

    val trashIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val media = pendingTrashMedia
        pendingTrashMedia = null
        if (MediaStorageHelper.isResultOk(result.resultCode) && media != null) {
            finalizeTrash(media)
        } else {
            isMagneticThresholdReached = false
        }
    }

    val undoIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val record = pendingUndoRecord
        pendingUndoRecord = null
        if (MediaStorageHelper.isResultOk(result.resultCode) && record != null) {
            finalizeUndo(record)
        }
    }

    fun triggerTrash(media: MediaItem) {
        coroutineScope.launch {
            pendingTrashMedia = media
            val immediate = MediaStorageHelper.trashOrRestoreMedia(
                context = context,
                uris = listOf(Uri.parse(media.url)),
                moveToTrash = true,
                intentSenderLauncher = trashIntentLauncher
            )
            if (immediate) {
                pendingTrashMedia = null
                finalizeTrash(media)
            }
        }
    }

    fun triggerUndo() {
        if (undoStack.isEmpty()) return
        val record = undoStack.last()
        coroutineScope.launch {
            pendingUndoRecord = record
            val immediate = MediaStorageHelper.trashOrRestoreMedia(
                context = context,
                uris = listOf(Uri.parse(record.item.url)),
                moveToTrash = false,
                intentSenderLauncher = undoIntentLauncher
            )
            if (immediate) {
                pendingUndoRecord = null
                finalizeUndo(record)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ViewerBgDark)
            .onGloballyPositioned { coords ->
                rootTopLeftInRoot = coords.boundsInRoot().topLeft
            }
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
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        val bounds = coords.boundsInRoot()
                        photoContainerCenterInRoot = bounds.center
                        photoContainerSize = coords.size
                    },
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
                            enableSwipeToTrash = !isTrashViewer,
                            isCurrentPage = pageIdx == pagerState.currentPage,
                            deleteTriggerNonce = deleteTriggerNonce,
                            photoCenterInRoot = photoContainerCenterInRoot,
                            deleteButtonCenterInRoot = deleteButtonCenterInRoot,
                            isHiddenForFlight = activeFlight?.media?.id == pageItem.id,
                            onZoomChanged = { zoomed ->
                                if (pageIdx == pagerState.currentPage) {
                                    isCurrentPageZoomed = zoomed
                                }
                            },
                            onDragStateChanged = { dragging ->
                                isDraggingDown = dragging
                            },
                            onMagneticThresholdChanged = { reached ->
                                isMagneticThresholdReached = reached
                            },
                            onFlightStateChanged = { flight ->
                                activeFlight = flight
                            },
                            onSwipeDownTrash = {
                                triggerTrash(pageItem)
                            },
                            onVideoClick = { onVideoClick(pageItem.id) }
                        )
                    }
                }
            }

            // 3. MIDDLE ACTION BAR: Heart | Prominent Pink Trash | Undo OR Trash Restore / Delete Permanently
            if (currentMedia != null) {
                if (isTrashViewer) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                val itemToRestore = currentMedia
                                coroutineScope.launch {
                                    MediaStorageHelper.trashOrRestoreMedia(
                                        context = context,
                                        uris = listOf(Uri.parse(itemToRestore.url)),
                                        moveToTrash = false,
                                        intentSenderLauncher = undoIntentLauncher
                                    )
                                    LocalGalleryStore.restoreItemsFromTrash(setOf(itemToRestore.id))
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1F1E2C),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restore,
                                    contentDescription = "Restore",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Restore",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                val itemToDelete = currentMedia
                                coroutineScope.launch {
                                    MediaStorageHelper.permanentlyDeleteMedia(
                                        context = context,
                                        uris = listOf(Uri.parse(itemToDelete.url)),
                                        intentSenderLauncher = trashIntentLauncher
                                    )
                                    LocalGalleryStore.deletePermanently(setOf(itemToDelete.id))
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFD6385B),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete Permanently",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Delete Permanently",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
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
                    val deleteComposition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.delete))
                    val undoComposition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.undo))

                    val heartAnimatable = rememberLottieAnimatable()
                    val deleteAnimatable = rememberLottieAnimatable()
                    val undoAnimatable = rememberLottieAnimatable()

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

                        // Center: Prominent Glowing Pink Trash Button with Magnetic Glow & Subtle Radial Pulse
                        val magneticScale by animateFloatAsState(
                            targetValue = if (isMagneticThresholdReached) 1.14f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "magneticScale"
                        )
                        val magneticHaloAlpha by animateFloatAsState(
                            targetValue = if (isMagneticThresholdReached) 0.58f else 0.32f,
                            animationSpec = tween(durationMillis = 160),
                            label = "magneticHaloAlpha"
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(94.dp)
                                .graphicsLayer {
                                    scaleX = magneticScale
                                    scaleY = magneticScale
                                }
                        ) {
                            // Subtle pink radial pulse when photo enters the Delete button center
                            val pp = pulseProgress.value
                            if (deletePulseTrigger > 0 && pp in 0.01f..0.99f) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val radius = 33.dp.toPx() + (pp * 20.dp.toPx())
                                    val pulseAlpha = (1f - pp) * 0.48f
                                    drawCircle(
                                        color = AccentPink.copy(alpha = pulseAlpha),
                                        radius = radius,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                AccentPink.copy(alpha = pulseAlpha * 0.6f),
                                                Color.Transparent
                                            ),
                                            radius = radius
                                        ),
                                        radius = radius
                                    )
                                }
                            }

                            // Outer halo ring (reacts subtly when magnetic threshold is crossed)
                            Box(
                                modifier = Modifier
                                    .size(82.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                AccentPink.copy(alpha = magneticHaloAlpha),
                                                AccentViolet.copy(alpha = 0.14f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .border(
                                        width = if (isMagneticThresholdReached) 1.5.dp else 1.dp,
                                        color = AccentPink.copy(alpha = if (isMagneticThresholdReached) 0.72f else 0.35f),
                                        shape = CircleShape
                                    )
                            )

                            // Main gradient circle (actual layout destination for the flying photo)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(66.dp)
                                    .onGloballyPositioned { coords ->
                                        deleteButtonCenterInRoot = coords.boundsInRoot().center
                                    }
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
                                        coroutineScope.launch {
                                            if (deleteComposition != null) {
                                                deleteAnimatable.animate(
                                                    composition = deleteComposition,
                                                    iterations = 1,
                                                    speed = 1.8f
                                                )
                                            }
                                        }
                                        deleteTriggerNonce++
                                    }
                            ) {
                                if (deleteComposition != null) {
                                    LottieAnimation(
                                        composition = deleteComposition,
                                        progress = { if (deleteAnimatable.isPlaying) deleteAnimatable.progress else 1f },
                                        modifier = Modifier
                                            .size(42.dp)
                                            .graphicsLayer {
                                                scaleX = deleteIconBounce.value
                                                scaleY = deleteIconBounce.value
                                                rotationZ = deleteIconShake.value
                                            }
                                    )
                                } else {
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
                        }

                        // Right: Crisp Visible Instant Undo Button (up to 2 photos)
                        val hasUndo = undoStack.isNotEmpty()
                        Box(contentAlignment = Alignment.TopEnd) {
                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        if (undoComposition != null) {
                                            undoAnimatable.animate(
                                                composition = undoComposition,
                                                iterations = 1,
                                                speed = 2.0f
                                            )
                                        }
                                    }
                                    triggerUndo()
                                },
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
                                    if (undoComposition != null && (hasUndo || undoAnimatable.isPlaying)) {
                                        LottieAnimation(
                                            composition = undoComposition,
                                            progress = { undoAnimatable.progress },
                                            modifier = Modifier.size(40.dp)
                                        )
                                    } else {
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

        // Unclipped Root-Level Flying Photo Overlay (allows smooth entry into the actual Delete button center)
        activeFlight?.let { flight ->
            val containerWidthPx = photoContainerSize.width
            val containerHeightPx = photoContainerSize.height
            if (containerWidthPx > 0 && containerHeightPx > 0) {
                val topLeftX = (photoContainerCenterInRoot.x - rootTopLeftInRoot.x - containerWidthPx / 2f).roundToInt()
                val topLeftY = (photoContainerCenterInRoot.y - rootTopLeftInRoot.y - containerHeightPx / 2f).roundToInt()
                val densityValue = LocalDensity.current.density

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(topLeftX, topLeftY) }
                        .size(
                            width = with(LocalDensity.current) { containerWidthPx.toDp() },
                            height = with(LocalDensity.current) { containerHeightPx.toDp() }
                        )
                        .zIndex(5f)
                ) {
                    Box(
                        modifier = Modifier
                            .wrapContentSize()
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                            .graphicsLayer {
                                scaleX = flight.scale
                                scaleY = flight.scale
                                translationX = flight.translationX
                                translationY = flight.translationY
                                rotationZ = flight.rotationZ
                                rotationX = flight.rotationX
                                cameraDistance = 14f * densityValue
                                alpha = flight.alpha
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = 1.5.dp,
                                color = Color.White.copy(alpha = 0.42f),
                                shape = RoundedCornerShape(18.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = flight.media.url,
                            contentDescription = flight.media.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.wrapContentSize()
                        )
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
    enableSwipeToTrash: Boolean = true,
    isCurrentPage: Boolean,
    deleteTriggerNonce: Int,
    photoCenterInRoot: Offset,
    deleteButtonCenterInRoot: Offset,
    isHiddenForFlight: Boolean,
    onZoomChanged: (Boolean) -> Unit,
    onDragStateChanged: (Boolean) -> Unit,
    onMagneticThresholdChanged: (Boolean) -> Unit,
    onFlightStateChanged: (ActiveTrashFlightState?) -> Unit,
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

    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    var velocityTiltZ by remember { mutableFloatStateOf(0f) }
    var isTrashing by remember { mutableStateOf(false) }

    val trashThresholdPx = with(density) { 125.dp.toPx() }

    suspend fun runCurvedTrashFlight(
        startX: Float,
        startY: Float,
        startScale: Float,
        startRotZ: Float,
        startRotX: Float
    ) {
        val targetX = if (deleteButtonCenterInRoot != Offset.Zero && photoCenterInRoot != Offset.Zero) {
            deleteButtonCenterInRoot.x - photoCenterInRoot.x
        } else {
            0f
        }
        val targetY = if (deleteButtonCenterInRoot != Offset.Zero && photoCenterInRoot != Offset.Zero) {
            deleteButtonCenterInRoot.y - photoCenterInRoot.y
        } else {
            (containerSize.height.takeIf { it > 0 } ?: 1000).toFloat() * 0.65f
        }

        // Subtle curved Bezier arc pulling smoothly toward the Delete button's center
        val arcBiasX = ((startX - targetX) * 0.18f).coerceIn(-120f, 120f)
        val ctrlX = lerp(startX, targetX, 0.42f) + arcBiasX
        val ctrlY = lerp(startY, targetY, 0.22f)

        val flightProgress = Animatable(0f)
        flightProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
        ) {
            val t = value
            val oneMinusT = 1f - t
            val curX = oneMinusT * oneMinusT * startX + 2f * oneMinusT * t * ctrlX + t * t * targetX
            val curY = oneMinusT * oneMinusT * startY + 2f * oneMinusT * t * ctrlY + t * t * targetY

            // Accelerate shrinking as the photo is pulled into the Delete icon
            val shrinkT = t * 0.45f + t * t * 0.55f
            val curScale = lerp(startScale, 0.06f, shrinkT)
            val curRotZ = lerp(startRotZ, startRotZ * 1.35f, t)
            val curRotX = lerp(startRotX, 14f, t)
            // Keep photo solid as it travels, fading smoothly only as it enters the Delete center
            val curAlpha = if (t < 0.72f) 1f else (1f - (t - 0.72f) / 0.28f).coerceIn(0f, 1f)

            onFlightStateChanged(
                ActiveTrashFlightState(
                    media = media,
                    translationX = curX,
                    translationY = curY,
                    scale = curScale,
                    alpha = curAlpha,
                    rotationZ = curRotZ,
                    rotationX = curRotX
                )
            )
        }

        onSwipeDownTrash()
        onFlightStateChanged(null)
        dragX.snapTo(0f)
        dragY.snapTo(0f)
        velocityTiltZ = 0f
        isTrashing = false
    }

    // Trigger curved flight into the Delete button when the center Delete button is tapped directly
    LaunchedEffect(deleteTriggerNonce) {
        if (deleteTriggerNonce > 0 && isCurrentPage && !isTrashing) {
            isTrashing = true
            onMagneticThresholdChanged(true)
            runCurvedTrashFlight(
                startX = 0f,
                startY = 0f,
                startScale = 1f,
                startRotZ = 2.5f,
                startRotX = 4f
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(media.id) {
                detectTapGestures(
                    onDoubleTap = {
                        if (isTrashing) return@detectTapGestures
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
                    if (isTrashing) return@awaitEachGesture

                    val velocityTracker = VelocityTracker()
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
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val dx = change.position.x - change.previousPosition.x
                            val dy = change.position.y - change.previousPosition.y
                            totalDx += dx
                            totalDy += dy

                            if (enableSwipeToTrash && !verticalDragLocked) {
                                if (totalDy > touchSlop && abs(totalDy) > abs(totalDx) * 1.15f) {
                                    verticalDragLocked = true
                                    onDragStateChanged(true)
                                }
                            }

                            if (verticalDragLocked) {
                                change.consume()
                                val nextX = dragX.value + dx * 0.85f
                                val nextY = (dragY.value + dy).coerceAtLeast(0f)
                                val dragRatio = (nextY / trashThresholdPx).coerceIn(0f, 1.4f)
                                val liveScale = (1f - dragRatio * 0.22f).coerceIn(0.72f, 1f)
                                val liveRotZ = ((nextX / 360f) * 8f).coerceIn(-10f, 10f)
                                val liveRotX = (dragRatio * 6f).coerceIn(0f, 8f)
                                val magneticReached = nextY >= trashThresholdPx

                                velocityTiltZ = liveRotZ
                                onMagneticThresholdChanged(magneticReached)
                                onFlightStateChanged(
                                    ActiveTrashFlightState(
                                        media = media,
                                        translationX = nextX,
                                        translationY = nextY,
                                        scale = liveScale,
                                        alpha = 1f,
                                        rotationZ = liveRotZ,
                                        rotationX = liveRotX
                                    )
                                )

                                coroutineScope.launch {
                                    dragX.snapTo(nextX)
                                    dragY.snapTo(nextY)
                                }
                            }
                        }
                    }

                    if (verticalDragLocked) {
                        onDragStateChanged(false)
                        val velocity = velocityTracker.calculateVelocity()
                        val shouldTrash = dragY.value >= trashThresholdPx ||
                            (dragY.value > trashThresholdPx * 0.52f && velocity.y > 950f)

                        if (shouldTrash && !isTrashing) {
                            isTrashing = true
                            onMagneticThresholdChanged(true)
                            val startX = dragX.value
                            val startY = dragY.value
                            val dragRatio = (startY / trashThresholdPx).coerceIn(0f, 1.4f)
                            val startScale = (1f - dragRatio * 0.22f).coerceIn(0.72f, 1f)
                            val velTilt = ((velocity.x / 2400f) * 5f).coerceIn(-6f, 6f)
                            val startRotZ = (velocityTiltZ + velTilt).coerceIn(-14f, 14f)
                            val startRotX = (dragRatio * 6f).coerceIn(0f, 8f)

                            coroutineScope.launch {
                                runCurvedTrashFlight(
                                    startX = startX,
                                    startY = startY,
                                    startScale = startScale,
                                    startRotZ = startRotZ,
                                    startRotX = startRotX
                                )
                            }
                        } else {
                            onMagneticThresholdChanged(false)
                            coroutineScope.launch {
                                val startX = dragX.value
                                val startY = dragY.value
                                val startRotZ = velocityTiltZ
                                val springSpec = spring<Float>(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                                val returnProgress = Animatable(0f)
                                returnProgress.animateTo(1f, springSpec) {
                                    val t = value
                                    val curX = lerp(startX, 0f, t)
                                    val curY = lerp(startY, 0f, t)
                                    val dragRatio = (curY / trashThresholdPx).coerceIn(0f, 1.4f)
                                    val curScale = (1f - dragRatio * 0.22f).coerceIn(0.72f, 1f)
                                    onFlightStateChanged(
                                        ActiveTrashFlightState(
                                            media = media,
                                            translationX = curX,
                                            translationY = curY,
                                            scale = curScale,
                                            alpha = 1f,
                                            rotationZ = lerp(startRotZ, 0f, t),
                                            rotationX = lerp(dragRatio * 6f, 0f, t)
                                        )
                                    )
                                }
                                dragX.snapTo(0f)
                                dragY.snapTo(0f)
                                velocityTiltZ = 0f
                                onFlightStateChanged(null)
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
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
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    translationX = offsetX
                    translationY = offsetY
                    alpha = if (isHiddenForFlight) 0f else 1f
                }
                .clip(RoundedCornerShape(if (isZoomed) 0.dp else 18.dp))
                .then(
                    if (!isZoomed) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = Color.White.copy(alpha = 0.34f),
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

        if (media.isVideo && !isHiddenForFlight) {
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
