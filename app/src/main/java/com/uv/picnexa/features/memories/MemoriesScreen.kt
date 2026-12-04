package com.uv.picnexa.features.memories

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.uv.picnexa.core.design.PicnexaActionButton
import com.uv.picnexa.core.design.PicnexaTopBar
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.data.media.SampleDataProvider
import com.uv.picnexa.data.media.TimeCapsuleItem

@Composable
fun MemoriesScreen(
    onMemoryClick: (memoryId: String) -> Unit,
    onTimeCapsuleClick: (capsuleId: String) -> Unit,
    onCalendarClick: () -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val memories = SampleDataProvider.sampleMemories
    val timeCapsules = remember { mutableStateListOf(*SampleDataProvider.sampleTimeCapsules.toTypedArray()) }
    var showCreateCapsuleDialog by remember { mutableStateOf(false) }
    var capsuleTitle by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            PicnexaTopBar(title = "Memories & Time Capsule")
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Quick Navigation shortcuts to Calendar and Map
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onCalendarClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = brandGold())
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Calendar View", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onMapClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, tint = brandGold())
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Photo Map", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            // Featured Memories Section
            item {
                Text(
                    text = "FEATURED MEMORIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = brandGold(),
                    fontWeight = FontWeight.Bold
                )
            }

            items(memories) { memory ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMemoryClick(memory.id) }
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            AsyncImage(
                                model = memory.coverUrl,
                                contentDescription = memory.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )

                            Surface(
                                color = brandGold(),
                                shape = RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 16.dp)
                            ) {
                                Text(
                                    text = memory.tag,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = memory.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = memory.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Time Capsule Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TIME CAPSULES",
                        style = MaterialTheme.typography.labelSmall,
                        color = brandGold(),
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(onClick = { showCreateCapsuleDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = brandGold())
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Capsule", color = brandGold(), fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(timeCapsules) { capsule ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTimeCapsuleClick(capsule.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(64.dp)
                        ) {
                            AsyncImage(
                                model = capsule.coverUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = capsule.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(text = capsule.unlockDate, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "${capsule.photoCount} photos locked", style = MaterialTheme.typography.labelSmall, color = brandGold(), fontWeight = FontWeight.SemiBold)
                        }

                        Icon(
                            imageVector = if (capsule.isLocked) Icons.Default.Lock else Icons.Default.HourglassTop,
                            contentDescription = null,
                            tint = brandGold()
                        )
                    }
                }
            }
        }

        if (showCreateCapsuleDialog) {
            AlertDialog(
                onDismissRequest = { showCreateCapsuleDialog = false },
                title = { Text("Create Time Capsule") },
                text = {
                    Column {
                        Text("Lock memories to unlock on a future date (e.g. New Year 2026, Graduation Day).")
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = capsuleTitle,
                            onValueChange = { capsuleTitle = it },
                            label = { Text("Capsule Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (capsuleTitle.isNotBlank()) {
                                timeCapsules.add(
                                    TimeCapsuleItem(
                                        id = "tc_${System.currentTimeMillis()}",
                                        title = capsuleTitle,
                                        unlockDate = "Locked until Dec 31, 2025",
                                        daysRemaining = 365,
                                        photoCount = 12,
                                        isLocked = true,
                                        coverUrl = "https://picsum.photos/seed/capsule_${capsuleTitle.hashCode()}/600/600"
                                    )
                                )
                                capsuleTitle = ""
                                showCreateCapsuleDialog = false
                            }
                        }
                    ) {
                        Text("Lock Capsule", color = brandGold(), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateCapsuleDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
