package com.uv.picnexa.features.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Filter
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.uv.picnexa.core.design.PicnexaActionButton
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.data.media.SampleDataProvider

@Composable
fun PhotoEditorScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sampleImage = SampleDataProvider.sampleMediaList.first()

    var activeTab by remember { mutableStateOf("Filters") } // "Filters", "Crop", "Adjust"
    var selectedFilter by remember { mutableStateOf("Original") }
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0f) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    val filterPresets = listOf("Original", "Gold Glow", "Warm Ivory", "B&W Mono", "Vintage", "Cyber Teal")

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Surface(color = Color.Black) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close", tint = Color.White)
                    }

                    Text(
                        text = "Photo Editor",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { isComparingOriginal = !isComparingOriginal }) {
                            Icon(Icons.Default.Compare, contentDescription = "Compare", tint = if (isComparingOriginal) brandGold() else Color.White)
                        }
                        TextButton(onClick = onClose) {
                            Text("Save", color = brandGold(), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(innerPadding)
        ) {
            // Main Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = sampleImage.url,
                    contentDescription = "Editor Preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(rotationZ = rotationAngle)
                )

                if (isComparingOriginal) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(text = "Original", color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            // Sub-control Panel
            Surface(
                color = Color(0xFF171812),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    when (activeTab) {
                        "Filters" -> {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(filterPresets) { filter ->
                                    val isSelected = filter == selectedFilter
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { selectedFilter = filter }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) brandGold() else Color.Gray)
                                        ) {
                                            AsyncImage(
                                                model = sampleImage.url,
                                                contentDescription = filter,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = filter,
                                            color = if (isSelected) brandGold() else Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }

                        "Crop" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { rotationAngle += 90f }) {
                                    Icon(Icons.Default.RotateRight, contentDescription = "Rotate", tint = Color.White)
                                }
                                IconButton(onClick = { }) {
                                    Icon(Icons.Default.Flip, contentDescription = "Flip", tint = Color.White)
                                }
                                IconButton(onClick = { }) {
                                    Icon(Icons.Default.Crop, contentDescription = "Crop Ratio", tint = Color.White)
                                }
                            }
                        }

                        "Adjust" -> {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Brightness", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(80.dp))
                                    Slider(
                                        value = brightness,
                                        onValueChange = { brightness = it },
                                        valueRange = -1f..1f,
                                        colors = SliderDefaults.colors(thumbColor = brandGold(), activeTrackColor = brandGold()),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Contrast", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(80.dp))
                                    Slider(
                                        value = contrast,
                                        onValueChange = { contrast = it },
                                        valueRange = -1f..1f,
                                        colors = SliderDefaults.colors(thumbColor = brandGold(), activeTrackColor = brandGold()),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Tab Selector Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        EditorTabItem("Filters", Icons.Default.Filter, activeTab == "Filters") { activeTab = "Filters" }
                        EditorTabItem("Crop", Icons.Default.Crop, activeTab == "Crop") { activeTab = "Crop" }
                        EditorTabItem("Adjust", Icons.Default.Tune, activeTab == "Adjust") { activeTab = "Adjust" }
                    }
                }
            }
        }
    }
}

@Composable
fun EditorTabItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (isSelected) brandGold() else Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            color = if (isSelected) brandGold() else Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
