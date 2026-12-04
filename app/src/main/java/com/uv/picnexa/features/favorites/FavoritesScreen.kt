package com.uv.picnexa.features.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uv.picnexa.core.design.PicnexaEmptyState
import com.uv.picnexa.core.design.PicnexaMediaCard
import com.uv.picnexa.core.design.PicnexaTopBar
import com.uv.picnexa.data.media.SampleDataProvider

@Composable
fun FavoritesScreen(
    onPhotoClick: (mediaId: String, mediaList: List<String>, initialIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val favorites = SampleDataProvider.sampleMediaList.filter { it.isFavorite }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            PicnexaTopBar(title = "Favorites")
        }
    ) { innerPadding ->
        if (favorites.isEmpty()) {
            PicnexaEmptyState(
                title = "No Favorites Yet",
                description = "Tap the heart icon on any photo or video to add it to your favorite collection.",
                icon = Icons.Default.Favorite,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(favorites) { media ->
                    PicnexaMediaCard(
                        media = media,
                        onClick = {
                            val index = favorites.indexOf(media)
                            onPhotoClick(media.id, favorites.map { it.id }, index)
                        }
                    )
                }
            }
        }
    }
}
