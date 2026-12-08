package com.uv.picnexa.core.design

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.uv.picnexa.core.theme.ShapeButton
import com.uv.picnexa.core.theme.brandAmber
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.core.theme.brandSage
import com.uv.picnexa.core.theme.isDarkTheme
import com.uv.picnexa.data.media.AlbumItem
import com.uv.picnexa.data.media.MediaItem
import com.uv.picnexa.data.media.MediaStorageHelper
import kotlinx.coroutines.launch

/**
 * Full-screen Glassmorphic Aurora Mesh Background adapting to Light & Dark themes.
 */
@Composable
fun PicnexaGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val dark = isDarkTheme()
    val baseColor = if (dark) Color(0xFF090810) else Color(0xFFF7F5FB)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (dark) {
                // Dark mode rich aurora glass blobs
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF7C4DFF).copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(w * 0.18f, h * 0.16f),
                        radius = w * 0.75f
                    ),
                    center = Offset(w * 0.18f, h * 0.16f),
                    radius = w * 0.75f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFC2388C).copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.40f),
                        radius = w * 0.70f
                    ),
                    center = Offset(w * 0.88f, h * 0.40f),
                    radius = w * 0.70f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF26A69A).copy(alpha = 0.15f), Color.Transparent),
                        center = Offset(w * 0.30f, h * 0.85f),
                        radius = w * 0.75f
                    ),
                    center = Offset(w * 0.30f, h * 0.85f),
                    radius = w * 0.75f
                )
            } else {
                // Light mode pastel aurora mesh (warm peach, lavender-pink, sky-cyan, soft mint)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE5CC).copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(w * 0.18f, h * 0.12f),
                        radius = w * 0.65f
                    ),
                    center = Offset(w * 0.18f, h * 0.12f),
                    radius = w * 0.65f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF3D4FA).copy(alpha = 0.80f), Color.Transparent),
                        center = Offset(w * 0.48f, h * 0.28f),
                        radius = w * 0.68f
                    ),
                    center = Offset(w * 0.48f, h * 0.28f),
                    radius = w * 0.68f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFCEEFFE).copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.24f),
                        radius = w * 0.62f
                    ),
                    center = Offset(w * 0.88f, h * 0.24f),
                    radius = w * 0.62f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFD8F7EC).copy(alpha = 0.75f), Color.Transparent),
                        center = Offset(w * 0.72f, h * 0.84f),
                        radius = w * 0.70f
                    ),
                    center = Offset(w * 0.72f, h * 0.84f),
                    radius = w * 0.70f
                )
            }
        }
        content()
    }
}

@Composable
fun PicnexaBrandLogo(
    modifier: Modifier = Modifier
) {
    val dark = isDarkTheme()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            val width = size.width
            val height = size.height
            val goldColor = Color(0xFFD2B56F)

            // Sun circle
            drawCircle(
                color = goldColor,
                radius = width * 0.16f,
                center = androidx.compose.ui.geometry.Offset(width * 0.26f, height * 0.28f)
            )

            // Left mountain peak
            val pathSmall = Path().apply {
                moveTo(width * 0.05f, height * 0.88f)
                lineTo(width * 0.42f, height * 0.38f)
                lineTo(width * 0.72f, height * 0.88f)
                close()
            }
            drawPath(pathSmall, color = Color(0xFFC4A45E))

            // Right larger mountain peak
            val pathLarge = Path().apply {
                moveTo(width * 0.32f, height * 0.88f)
                lineTo(width * 0.72f, height * 0.22f)
                lineTo(width * 0.98f, height * 0.88f)
                close()
            }
            drawPath(pathLarge, color = goldColor)
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = "PICNEXA",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                letterSpacing = 0.5.sp
            ),
            color = if (dark) Color.White else Color(0xFF25251F)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PicnexaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                color = brandGold()
            )
        },
        navigationIcon = { navigationIcon?.invoke() },
        actions = { actions?.invoke() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = brandGold()
        ),
        modifier = modifier
    )
}

@Composable
fun PicnexaSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholderText: String = "Search photos, dates, tags...",
    modifier: Modifier = Modifier,
    onSearchClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable { onSearchClick?.invoke() },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = brandGold(),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = query.ifEmpty { placeholderText },
                style = MaterialTheme.typography.bodyMedium,
                color = if (query.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PicnexaFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val dark = isDarkTheme()
    val bgColor = when {
        dark && selected -> Color(0xFFD5B56E)
        dark && !selected -> Color(0xFF231F35).copy(alpha = 0.88f)
        !dark && selected -> Color(0xFFFFF4E0)
        else -> Color.White.copy(alpha = 0.86f)
    }
    val borderColor = when {
        dark && selected -> Color(0xFFD5B56E)
        dark && !selected -> Color.White.copy(alpha = 0.24f)
        !dark && selected -> Color(0xFFD9BE94)
        else -> Color.White
    }
    val textColor = when {
        dark -> Color.White
        else -> Color(0xFF1D1C24)
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.height(36.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PicnexaMediaCard(
    media: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    selectionNumber: Int? = null,
    onSelectToggle: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val imageRequest = remember(media.id, media.url) {
        ImageRequest.Builder(context)
            .data(media.url)
            .size(256, 256)
            .memoryCacheKey("thumb_${media.id}")
            .diskCacheKey("thumb_${media.id}")
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    val dark = isDarkTheme()
    val selectionAccent = Color(0xFFD5B56E)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (dark) Color(0xFF171526).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.65f)
        ),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.dp,
            color = when {
                isSelected -> selectionAccent
                dark -> Color.White.copy(alpha = 0.14f)
                else -> Color.White.copy(alpha = 0.85f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) {
                        onSelectToggle?.invoke()
                    } else {
                        onClick()
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (onLongClick != null) {
                        onLongClick()
                    } else {
                        onSelectToggle?.invoke()
                    }
                }
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageRequest,
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Video Duration Badge
            if (media.isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Video",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = media.duration.ifEmpty { "0:42" },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Favorite Badge
            if (media.isFavorite && !isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Favorite",
                        tint = brandAmber(),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Selection Badge overlay (1, 2, 3... numbered circle)
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (isSelected) selectionAccent.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.12f)
                        )
                ) {
                    if (isSelected) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(24.dp)
                                .background(selectionAccent, CircleShape)
                                .border(1.5.dp, Color.White, CircleShape)
                        ) {
                            Text(
                                text = (selectionNumber ?: 1).toString(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(22.dp)
                                .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                .background(Color.Black.copy(alpha = 0.22f), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PicnexaAlbumCard(
    album: AlbumItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coverRequest = remember(album.id, album.coverUrl) {
        ImageRequest.Builder(context)
            .data(album.coverUrl)
            .size(360, 360)
            .memoryCacheKey("album_${album.id}_${album.coverUrl}")
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    val dark = isDarkTheme()
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (dark) Color(0xFF171526).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.65f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clickable { onClick() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Album Cover Image
            AsyncImage(
                model = coverRequest,
                contentDescription = album.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Dark Gradient Overlay at Bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.65f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // Center Play Icon for Video Album
            if (album.isVideo) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.5f),
                    modifier = Modifier
                        .size(48.dp)
                        .align(Alignment.Center)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // Transparent Album Name & Count directly over Image
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                val formattedCount = String.format("%,d", album.itemCount)
                Text(
                    text = formattedCount,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun PicnexaActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isPrimary: Boolean = true
) {
    Surface(
        onClick = onClick,
        shape = ShapeButton,
        color = if (isPrimary) brandGold() else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (isPrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun PicnexaEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon?.let {
            Surface(
                shape = CircleShape,
                color = brandGold().copy(alpha = 0.15f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = brandGold(),
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (actionText != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(24.dp))
            PicnexaActionButton(
                text = actionText,
                onClick = onActionClick,
                isPrimary = true
            )
        }
    }
}

@Composable
fun PicnexaLoadingState(
    modifier: Modifier = Modifier,
    message: String = "Loading memories..."
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = brandGold(),
            strokeWidth = 3.dp,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun PicnexaStorageChart(
    photosRatio: Float = 0.5f,
    videosRatio: Float = 0.3f,
    vaultRatio: Float = 0.1f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(160.dp),
        contentAlignment = Alignment.Center
    ) {
        val photosColor = brandGold()
        val videosColor = brandSage()
        val vaultColor = brandAmber()
        val remainingColor = MaterialTheme.colorScheme.surfaceVariant

        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 16.dp.toPx()
            val startAngle = -90f

            // Background arc
            drawArc(
                color = remainingColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Photos Arc
            drawArc(
                color = photosColor,
                startAngle = startAngle,
                sweepAngle = photosRatio * 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Videos Arc
            drawArc(
                color = videosColor,
                startAngle = startAngle + (photosRatio * 360f),
                sweepAngle = videosRatio * 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Vault Arc
            drawArc(
                color = vaultColor,
                startAngle = startAngle + ((photosRatio + videosRatio) * 360f),
                sweepAngle = vaultRatio * 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "78.4 GB",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Used of 128 GB",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Reusable Floating Circular Glassmorphic Action Buttons for Multi-Selection (Info, Share, Favorite, Delete, Close)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PicnexaSelectionActionBar(
    selectedItems: List<MediaItem>,
    totalCount: Int,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onToggleFavorite: (List<MediaItem>, Boolean) -> Unit,
    onDeleteSelected: (List<MediaItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dark = isDarkTheme()
    val coroutineScope = rememberCoroutineScope()
    var showInfoSheet by remember { mutableStateOf(false) }
    var pendingDeleteItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    val selectionTrashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val items = pendingDeleteItems
        pendingDeleteItems = emptyList()
        if (MediaStorageHelper.isResultOk(result.resultCode) && items.isNotEmpty()) {
            onDeleteSelected(items)
        }
    }

    val allFavorited = selectedItems.isNotEmpty() && selectedItems.all { it.isFavorite }
    val glassBg = if (dark) Color(0xF51A172B) else Color.White.copy(alpha = 0.95f)
    val glassBorder = if (dark) Color.White.copy(alpha = 0.28f) else Color(0xFFDAD5E8)
    val textPrimary = if (dark) Color.White else Color(0xFF18181A)
    val accentPurple = Color(0xFFD5B56E)

    AnimatedVisibility(
        visible = selectedItems.isNotEmpty(),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FloatingCircleActionButton(
                icon = Icons.Outlined.Info,
                contentDescription = "Info",
                tint = textPrimary,
                bgColor = glassBg,
                borderColor = glassBorder,
                onClick = { showInfoSheet = true }
            )

            FloatingCircleActionButton(
                icon = Icons.Outlined.Share,
                contentDescription = "Share",
                tint = textPrimary,
                bgColor = glassBg,
                borderColor = glassBorder,
                onClick = {
                    val contentUris = selectedItems
                        .mapNotNull { if (it.url.startsWith("content://")) Uri.parse(it.url) else null }
                    val shareIntent = if (contentUris.size > 1) {
                        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = "image/*"
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(contentUris))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    } else if (contentUris.size == 1) {
                        Intent(Intent.ACTION_SEND).apply {
                            type = "image/*"
                            putExtra(Intent.EXTRA_STREAM, contentUris.first())
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    } else {
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                selectedItems.joinToString("\n") { "${it.title}: ${it.url}" }
                            )
                        }
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share ${selectedItems.size} item(s)"))
                }
            )

            FloatingCircleActionButton(
                icon = if (allFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (allFavorited) Color(0xFFFF4D8D) else textPrimary,
                bgColor = glassBg,
                borderColor = glassBorder,
                onClick = { onToggleFavorite(selectedItems, !allFavorited) }
            )

            FloatingCircleActionButton(
                icon = Icons.Outlined.Delete,
                contentDescription = "Delete",
                tint = Color(0xFFF05574),
                bgColor = glassBg,
                borderColor = Color(0xFFF05574).copy(alpha = 0.45f),
                onClick = {
                    val itemsSnapshot = selectedItems.toList()
                    if (itemsSnapshot.isEmpty()) return@FloatingCircleActionButton
                    coroutineScope.launch {
                        pendingDeleteItems = itemsSnapshot
                        val immediate = MediaStorageHelper.trashOrRestoreMedia(
                            context = context,
                            uris = itemsSnapshot.map { Uri.parse(it.url) },
                            moveToTrash = true,
                            intentSenderLauncher = selectionTrashLauncher
                        )
                        if (immediate) {
                            pendingDeleteItems = emptyList()
                            onDeleteSelected(itemsSnapshot)
                        }
                    }
                }
            )

            FloatingCircleActionButton(
                icon = Icons.Default.Close,
                contentDescription = "Close",
                tint = textPrimary,
                bgColor = glassBg,
                borderColor = glassBorder,
                onClick = onClearSelection
            )
        }
    }

    if (showInfoSheet && selectedItems.isNotEmpty()) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            sheetState = sheetState,
            containerColor = if (dark) Color(0xFF161522) else Color.White,
            contentColor = textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (selectedItems.size == 1) "Photo Details" else "${selectedItems.size} Items Selected",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentPurple
                )
                HorizontalDivider(color = textPrimary.copy(alpha = 0.1f))
                if (selectedItems.size == 1) {
                    val item = selectedItems.first()
                    SelectionDetailRow("Name", item.title, textPrimary)
                    SelectionDetailRow("Date", "${item.groupDate} • ${item.date}", textPrimary)
                    SelectionDetailRow("Location", item.location, textPrimary)
                    SelectionDetailRow("Resolution", item.resolution, textPrimary)
                    SelectionDetailRow("File Size", item.size, textPrimary)
                } else {
                    val photosCount = selectedItems.count { !it.isVideo }
                    val videosCount = selectedItems.count { it.isVideo }
                    val locations = selectedItems.map { it.location }.distinct().take(3).joinToString(", ")
                    SelectionDetailRow("Photos", photosCount.toString(), textPrimary)
                    SelectionDetailRow("Videos", videosCount.toString(), textPrimary)
                    SelectionDetailRow("Folders", locations, textPrimary)
                }
            }
        }
    }
}

@Composable
private fun FloatingCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    bgColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 8.dp,
        modifier = Modifier.size(52.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SelectionDetailRow(label: String, value: String, textPrimary: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = textPrimary.copy(alpha = 0.6f),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            color = textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}
