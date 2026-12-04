package com.uv.picnexa.features.storage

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uv.picnexa.core.design.PicnexaActionButton
import com.uv.picnexa.core.design.PicnexaStorageChart
import com.uv.picnexa.core.design.PicnexaTopBar
import com.uv.picnexa.core.theme.brandAmber
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.core.theme.brandSage
import com.uv.picnexa.data.media.SampleDataProvider

@Composable
fun StorageDashboardScreen(
    modifier: Modifier = Modifier
) {
    val stats = SampleDataProvider.sampleStorage
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            PicnexaTopBar(title = "Storage Intelligence")
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Storage Chart Overview Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PicnexaStorageChart(
                        photosRatio = 0.42f,
                        videosRatio = 0.28f,
                        vaultRatio = 0.08f
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        StorageLegendItem("Photos", "${stats.photosGb} GB", brandGold())
                        StorageLegendItem("Videos", "${stats.videosGb} GB", brandSage())
                        StorageLegendItem("Vault", "${stats.vaultGb} GB", brandAmber())
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "CLEANUP RECOMMENDATIONS",
                style = MaterialTheme.typography.labelSmall,
                color = brandGold(),
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Cleanup Option Cards
            StorageCleanupCard(
                title = "Duplicate Photos",
                subtitle = "${stats.duplicateCount} identical copies • Save 2.4 GB",
                icon = Icons.Default.CopyAll,
                onClick = { }
            )

            StorageCleanupCard(
                title = "Blurred & Out-of-Focus",
                subtitle = "${stats.blurryCount} blurry images • Save 1.1 GB",
                icon = Icons.Default.ImageSearch,
                onClick = { }
            )

            StorageCleanupCard(
                title = "Large Video Files",
                subtitle = "${stats.largeFilesCount} videos over 100MB • Save 8.9 GB",
                icon = Icons.Default.HighQuality,
                onClick = { }
            )

            StorageCleanupCard(
                title = "Recycle Bin",
                subtitle = "${stats.trashGb} GB in deleted items",
                icon = Icons.Default.Delete,
                onClick = { }
            )

            Spacer(modifier = Modifier.height(16.dp))

            PicnexaActionButton(
                text = "Clean Recoverable Storage (${stats.recoverableGb} GB)",
                onClick = { },
                icon = Icons.Default.CleaningServices,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun StorageLegendItem(
    label: String,
    value: String,
    color: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun StorageCleanupCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = brandGold().copy(alpha = 0.15f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, tint = brandGold(), modifier = Modifier.size(22.dp))
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
