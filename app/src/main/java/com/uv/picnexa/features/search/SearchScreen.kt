package com.uv.picnexa.features.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uv.picnexa.core.design.PicnexaEmptyState
import com.uv.picnexa.core.design.PicnexaFilterChip
import com.uv.picnexa.core.design.PicnexaMediaCard
import com.uv.picnexa.core.design.PicnexaSearchBar
import com.uv.picnexa.core.design.PicnexaTopBar
import com.uv.picnexa.core.theme.brandGold
import com.uv.picnexa.data.media.SampleDataProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onResultClick: (mediaId: String, mediaList: List<String>, initialIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val suggestedTags = listOf("Sunset", "Dog", "Beach", "Mountain", "Coffee", "Birthday", "Receipts")
    val recentSearches = listOf("Golden Gate Bridge", "San Francisco", "Birthday Party")

    val searchResults = if (query.isBlank()) {
        emptyList()
    } else {
        SampleDataProvider.sampleMediaList.filter { media ->
            media.title.contains(query, ignoreCase = true) ||
            media.location.contains(query, ignoreCase = true) ||
            media.tags.any { it.contains(query, ignoreCase = true) } ||
            media.ocrText.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            PicnexaTopBar(title = "Smart Search")
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            PicnexaSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholderText = "Try 'Dog', 'Beach', 'Sunset', 'Receipt'..."
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (query.isBlank()) {
                // Recent Searches Section
                Text(
                    text = "Recent Searches",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brandGold()
                )
                Spacer(modifier = Modifier.height(8.dp))
                recentSearches.forEach { searchItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { query = searchItem }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = searchItem,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Suggested Categories Chips
                Text(
                    text = "Suggested Categories",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brandGold()
                )
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestedTags.forEach { tag ->
                        PicnexaFilterChip(
                            selected = false,
                            onClick = { query = tag },
                            label = tag
                        )
                    }
                }
            } else {
                // Search Results Grid
                if (searchResults.isEmpty()) {
                    PicnexaEmptyState(
                        title = "No Matches Found",
                        description = "We couldn't find any photos matching '$query'. Try searching for 'dog', 'sunset', or 'beach'.",
                        icon = Icons.Default.SearchOff,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "Found ${searchResults.size} results for '$query'",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(searchResults) { media ->
                            PicnexaMediaCard(
                                media = media,
                                onClick = {
                                    val index = searchResults.indexOf(media)
                                    onResultClick(media.id, searchResults.map { it.id }, index)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
