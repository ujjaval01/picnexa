package com.uv.picnexa.features.calendar

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.uv.picnexa.core.design.PicnexaBrandLogo
import com.uv.picnexa.core.design.PicnexaEmptyState
import com.uv.picnexa.core.design.PicnexaGlassBackground
import com.uv.picnexa.core.design.PicnexaMediaCard
import com.uv.picnexa.core.design.PicnexaSelectionActionBar
import com.uv.picnexa.core.theme.isDarkTheme
import com.uv.picnexa.data.media.LocalGalleryStore
import com.uv.picnexa.data.media.MediaItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val CalPurple = Color(0xFF7B4DFF)
private val CalAmber = Color(0xFFE6A119)

private data class DayCell(
    val day: Int,
    val isCurrentMonth: Boolean
)

@Composable
fun CalendarScreen(
    onBackClick: () -> Unit = {},
    onPhotoClick: (mediaId: String, mediaList: List<String>, initialIndex: Int) -> Unit = { _, _, _ -> },
    onDayClick: (date: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dark = isDarkTheme()

    LaunchedEffect(Unit) {
        LocalGalleryStore.ensureInitialized(context)
    }

    val allActiveMedia by LocalGalleryStore.activeMedia.collectAsState()

    // Group all media by (Year, Month, DayOfMonth)
    val mediaByDateKey = remember(allActiveMedia) {
        val cal = Calendar.getInstance()
        allActiveMedia.groupBy { item ->
            cal.timeInMillis = item.dateMillis
            Triple(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }

    // Default to most recent media date (or today if empty)
    val initialCal = remember(allActiveMedia.firstOrNull()?.id) {
        Calendar.getInstance().apply {
            val firstMillis = allActiveMedia.firstOrNull()?.dateMillis
            if (firstMillis != null) timeInMillis = firstMillis
        }
    }

    var currentYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }
    var showMonthDropdown by remember { mutableStateOf(false) }

    val selectedDayMedia = remember(mediaByDateKey, selectedYear, selectedMonth, selectedDay) {
        mediaByDateKey[Triple(selectedYear, selectedMonth, selectedDay)] ?: emptyList()
    }
    val selectedDayIdsList = remember(selectedDayMedia) { selectedDayMedia.map { it.id } }

    // Multi-selection support inside selected date grid
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedMediaIds = remember { mutableStateListOf<String>() }
    val selectedItems = remember(selectedDayMedia, selectedMediaIds.toList()) {
        selectedDayMedia.filter { it.id in selectedMediaIds }
    }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedMediaIds.clear()
    }

    // Build 7-column calendar cells for currentYear / currentMonth (Sunday first)
    val calendarCells = remember(currentYear, currentMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val prevCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        val daysInPrevMonth = prevCal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val cells = mutableListOf<DayCell>()
        for (i in firstDayOfWeek - 1 downTo 0) {
            cells.add(DayCell(daysInPrevMonth - i, isCurrentMonth = false))
        }
        for (d in 1..daysInMonth) {
            cells.add(DayCell(d, isCurrentMonth = true))
        }
        val trailing = (7 - (cells.size % 7)) % 7
        for (d in 1..trailing) {
            cells.add(DayCell(d, isCurrentMonth = false))
        }
        cells
    }

    val monthYearLabel = remember(currentYear, currentMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    val selectedDateFormatted = remember(selectedYear, selectedMonth, selectedDay) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth)
            set(Calendar.DAY_OF_MONTH, selectedDay)
        }
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(cal.time)
    }

    val cardBg = if (dark) Color(0xEB181526) else Color.White.copy(alpha = 0.88f)
    val cardBorder = if (dark) Color.White.copy(alpha = 0.14f) else Color.White
    val textPrimary = if (dark) Color.White else Color(0xFF171622)
    val textSecondary = if (dark) Color.White.copy(alpha = 0.65f) else Color(0xFF5D5B6B)
    val pillBg = if (dark) Color(0xFF28223D) else Color(0xFFF0EBFF)

    PicnexaGlassBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // 1. TOP HEADER BAR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = textPrimary
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(pillBg)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = CalPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Calendar",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = "Browse your photos by date",
                                fontSize = 11.sp,
                                color = textSecondary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (dark) Color(0xFF2A241B) else Color(0xFFFBF1DA),
                        border = BorderStroke(1.dp, Color(0xFFD2B56F).copy(alpha = 0.45f))
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                            PicnexaBrandLogo()
                        }
                    }
                }

                // 2. MONTH CALENDAR CARD
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        // Month Navigation Row (< | December 2026 v | >)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                onClick = {
                                    if (currentMonth == 0) {
                                        currentMonth = 11
                                        currentYear--
                                    } else {
                                        currentMonth--
                                    }
                                },
                                shape = CircleShape,
                                color = pillBg,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous Month",
                                        tint = CalPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Box {
                                Surface(
                                    onClick = { showMonthDropdown = true },
                                    shape = CircleShape,
                                    color = pillBg
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = CalPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = monthYearLabel,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (dark) Color.White else Color(0xFF2B1C63)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = CalPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showMonthDropdown,
                                    onDismissRequest = { showMonthDropdown = false }
                                ) {
                                    val monthsWithMedia = mediaByDateKey.keys
                                        .map { it.first to it.second }
                                        .distinct()
                                        .sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
                                    monthsWithMedia.forEach { (y, m) ->
                                        val label = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(
                                            Calendar.getInstance().apply {
                                                set(Calendar.YEAR, y)
                                                set(Calendar.MONTH, m)
                                                set(Calendar.DAY_OF_MONTH, 1)
                                            }.time
                                        )
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                currentYear = y
                                                currentMonth = m
                                                showMonthDropdown = false
                                            }
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = {
                                    if (currentMonth == 11) {
                                        currentMonth = 0
                                        currentYear++
                                    } else {
                                        currentMonth++
                                    }
                                },
                                shape = CircleShape,
                                color = pillBg,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next Month",
                                        tint = CalPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Weekday Headers (Sun .. Sat)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEachIndexed { idx, dayName ->
                                Text(
                                    text = dayName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (idx == 0) CalPurple else textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // 7-Column Calendar Days Grid
                        val rows = calendarCells.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            rows.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    week.forEach { cell ->
                                        val dayItems = if (cell.isCurrentMonth) {
                                            mediaByDateKey[Triple(currentYear, currentMonth, cell.day)] ?: emptyList()
                                        } else {
                                            emptyList()
                                        }
                                        val isSelected = cell.isCurrentMonth &&
                                            currentYear == selectedYear &&
                                            currentMonth == selectedMonth &&
                                            cell.day == selectedDay

                                        CalendarDayCell(
                                            day = cell.day,
                                            isCurrentMonth = cell.isCurrentMonth,
                                            isSelected = isSelected,
                                            dayItems = dayItems,
                                            dark = dark,
                                            textPrimary = textPrimary,
                                            textSecondary = textSecondary,
                                            onClick = {
                                                if (cell.isCurrentMonth) {
                                                    selectedYear = currentYear
                                                    selectedMonth = currentMonth
                                                    selectedDay = cell.day
                                                    selectedMediaIds.clear()
                                                    isSelectionMode = false
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(0.95f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3. BOTTOM SELECTED DATE CARD (Shows ALL photos/videos for that date — no "Open all photos" button)
                Surface(
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        // Subtle sheet handle
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(textSecondary.copy(alpha = 0.35f))
                                .align(Alignment.CenterHorizontally)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Date Header Row (NO "Open all photos" button)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(pillBg)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = CalPurple,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = selectedDateFormatted,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                val photosCount = selectedDayMedia.count { !it.isVideo }
                                val videosCount = selectedDayMedia.count { it.isVideo }
                                Text(
                                    text = if (selectedDayMedia.isEmpty()) {
                                        "No photos on this date"
                                    } else {
                                        "$photosCount photo${if (photosCount == 1) "" else "s"} • $videosCount video${if (videosCount == 1) "" else "s"}"
                                    },
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (selectedDayMedia.isEmpty()) {
                            PicnexaEmptyState(
                                title = "No Media",
                                description = "Select a highlighted date above to view photos from that day.",
                                icon = Icons.Default.PhotoLibrary,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(bottom = 84.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = selectedDayMedia,
                                    key = { it.id }
                                ) { media ->
                                    val selectionIdx = selectedMediaIds.indexOf(media.id)
                                    val isSelected = selectionIdx >= 0
                                    PicnexaMediaCard(
                                        media = media,
                                        onClick = {
                                            val index = selectedDayMedia.indexOf(media)
                                            onPhotoClick(media.id, selectedDayIdsList, index)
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

            PicnexaSelectionActionBar(
                selectedItems = selectedItems,
                totalCount = selectedDayMedia.size,
                onSelectAll = {
                    if (selectedMediaIds.size == selectedDayMedia.size) {
                        selectedMediaIds.clear()
                        isSelectionMode = false
                    } else {
                        selectedMediaIds.clear()
                        selectedMediaIds.addAll(selectedDayIdsList)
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
                    .padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    isCurrentMonth: Boolean,
    isSelected: Boolean,
    dayItems: List<MediaItem>,
    dark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val firstItem = dayItems.firstOrNull()
    val hasPhotos = dayItems.any { !it.isVideo }
    val hasVideos = dayItems.any { it.isVideo }

    val cellBg = when {
        isSelected -> CalPurple
        !isCurrentMonth -> Color.Transparent
        dayItems.isNotEmpty() -> if (dark) Color(0xFF221E36) else Color(0xFFF6F4FC)
        else -> if (dark) Color.White.copy(alpha = 0.04f) else Color(0xFFF9F8FC)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(cellBg)
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, Color(0xFFB388FF), RoundedCornerShape(10.dp))
                } else {
                    Modifier
                }
            )
            .clickable(enabled = isCurrentMonth, onClick = onClick)
            .padding(3.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = day.toString(),
                fontSize = 11.sp,
                fontWeight = if (isSelected || dayItems.isNotEmpty()) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isSelected -> Color.White
                    !isCurrentMonth -> textSecondary.copy(alpha = 0.4f)
                    else -> textPrimary
                }
            )

            if (firstItem != null) {
                val thumbReq = remember(firstItem.id, firstItem.url) {
                    ImageRequest.Builder(context)
                        .data(firstItem.url)
                        .size(96, 96)
                        .memoryCacheKey("cal_${firstItem.id}")
                        .allowHardware(true)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = thumbReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else if (hasPhotos || hasVideos) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    if (hasPhotos) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else CalPurple)
                        )
                    }
                    if (hasVideos) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(CalAmber)
                        )
                    }
                }
            }
        }
    }
}
