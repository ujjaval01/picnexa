package com.uv.picnexa.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navigation
import com.uv.picnexa.features.albums.AlbumsScreen
import com.uv.picnexa.features.calendar.CalendarScreen
import com.uv.picnexa.features.editor.PhotoEditorScreen
import com.uv.picnexa.features.favorites.FavoritesScreen
import com.uv.picnexa.features.gallery.PhotosScreen
import com.uv.picnexa.features.map.PhotoMapScreen
import com.uv.picnexa.features.memories.MemoriesScreen
import com.uv.picnexa.features.search.SearchScreen
import com.uv.picnexa.features.settings.ProfileScreen
import com.uv.picnexa.features.storage.StorageDashboardScreen
import com.uv.picnexa.features.trash.TrashScreen
import com.uv.picnexa.features.vault.VaultScreen
import com.uv.picnexa.features.videos.VideoPlayerScreen
import com.uv.picnexa.features.viewer.PhotoViewerScreen

/**
 * PICNEXA Navigation Host
 *
 * Main navigation host with 4 bottom navigation tabs: Photos, Albums, Memories, Profile.
 */

@Composable
fun PicnexaNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = "main_nav_graph"
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in BottomNavItems.ALL.map { it.route }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    color = Color(0xFFF8F6EF),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomNavItems.ALL.forEach { item ->
                            val selected = currentRoute == item.route
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                            ) {
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(Color(0xFFD2B56F), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.selectedIcon ?: item.icon,
                                            contentDescription = item.label,
                                            tint = Color(0xFF25251F),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier.size(44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                            tint = Color(0xFF5A554A),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = item.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color(0xFF25251F) else Color(0xFF5A554A)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            navigation(
                startDestination = NavRoutes.PHOTOS,
                route = "main_nav_graph"
            ) {
                // Photos Tab
                composable(NavRoutes.PHOTOS) {
                    PhotosScreen(
                        onPhotoClick = { mediaId, mediaList, index ->
                            navController.navigate("${NavRoutes.PHOTO_VIEWER}/$mediaId")
                        },
                        onSearchClick = { navController.navigate(NavRoutes.SEARCH) },
                        onSelectionMode = { /* handled internally */ }
                    )
                }

                composable(
                    route = "${NavRoutes.PHOTO_VIEWER}/{mediaId}",
                    arguments = listOf(
                        androidx.navigation.navArgument("mediaId") { type = androidx.navigation.NavType.StringType }
                    )
                ) { backStackEntry ->
                    val mediaId = backStackEntry.arguments?.getString("mediaId").orEmpty()
                    PhotoViewerScreen(
                        mediaId = mediaId,
                        mediaList = emptyList(),
                        initialIndex = 0,
                        onClose = { navController.popBackStack() },
                        onVideoClick = { videoId ->
                            navController.navigate("${NavRoutes.VIDEO_PLAYER}/$videoId")
                        }
                    )
                }

                composable(NavRoutes.SELECTION_MODE) {
                }

                composable(NavRoutes.PHOTO_EDITOR) {
                    PhotoEditorScreen(onClose = { navController.popBackStack() })
                }

                // Albums Tab
                composable(NavRoutes.ALBUMS) {
                    AlbumsScreen(
                        onAlbumClick = { albumId ->
                            navController.navigate("${NavRoutes.ALBUM_DETAIL}/$albumId")
                        },
                        onCreateAlbum = { /* handled internally */ }
                    )
                }

                composable(
                    route = "${NavRoutes.ALBUM_DETAIL}/{albumId}",
                    arguments = listOf(androidx.navigation.navArgument("albumId") { type = androidx.navigation.NavType.StringType })
                ) { backStackEntry ->
                    val albumId = backStackEntry.arguments?.getString("albumId").orEmpty()
                }

                // Memories Tab
                composable(NavRoutes.MEMORIES) {
                    MemoriesScreen(
                        onMemoryClick = { },
                        onTimeCapsuleClick = { },
                        onCalendarClick = { navController.navigate(NavRoutes.CALENDAR) },
                        onMapClick = { navController.navigate(NavRoutes.PHOTO_MAP) }
                    )
                }

                composable(NavRoutes.CALENDAR) {
                    CalendarScreen(onDayClick = { date ->
                        navController.navigate("${NavRoutes.CALENDAR_DAY}/$date")
                    })
                }

                composable(
                    route = "${NavRoutes.CALENDAR_DAY}/{date}",
                    arguments = listOf(androidx.navigation.navArgument("date") { type = androidx.navigation.NavType.StringType })
                ) { backStackEntry ->
                    val date = backStackEntry.arguments?.getString("date").orEmpty()
                }

                composable(NavRoutes.PHOTO_MAP) {
                    PhotoMapScreen(onClusterClick = { clusterId ->
                        navController.navigate("${NavRoutes.MAP_CLUSTER}/$clusterId")
                    })
                }

                // Profile/Settings Tab
                composable(NavRoutes.PROFILE) {
                    ProfileScreen(
                        onSettingsClick = { navController.navigate(NavRoutes.SETTINGS) },
                        onVaultClick = { navController.navigate(NavRoutes.VAULT) },
                        onStorageClick = { navController.navigate(NavRoutes.STORAGE_DASHBOARD) },
                        onFavoritesClick = { navController.navigate(NavRoutes.FAVORITES) },
                        onTrashClick = { navController.navigate(NavRoutes.TRASH) }
                    )
                }

                composable(NavRoutes.SETTINGS) {
                }

                // Vault
                composable(NavRoutes.VAULT) {
                    VaultScreen(onClose = { navController.popBackStack() })
                }

                // Favorites
                composable(NavRoutes.FAVORITES) {
                    FavoritesScreen(onPhotoClick = { mediaId, mediaList, index ->
                        navController.navigate("${NavRoutes.PHOTO_VIEWER}/$mediaId")
                    })
                }

                // Trash
                composable(NavRoutes.TRASH) {
                    TrashScreen(onPhotoClick = { mediaId, mediaList, index ->
                        navController.navigate("${NavRoutes.PHOTO_VIEWER}/$mediaId")
                    })
                }

                // Search
                composable(NavRoutes.SEARCH) {
                    SearchScreen(onResultClick = { mediaId, mediaList, index ->
                        navController.navigate("${NavRoutes.PHOTO_VIEWER}/$mediaId")
                    })
                }

                // Storage
                composable(NavRoutes.STORAGE_DASHBOARD) {
                    StorageDashboardScreen()
                }

                // Video Player
                composable(
                    route = "${NavRoutes.VIDEO_PLAYER}/{mediaId}",
                    arguments = listOf(androidx.navigation.navArgument("mediaId") { type = androidx.navigation.NavType.StringType })
                ) { backStackEntry ->
                    val mediaId = backStackEntry.arguments?.getString("mediaId").orEmpty()
                    VideoPlayerScreen(mediaId = mediaId, onClose = { navController.popBackStack() })
                }
            }
        }
    }
}

// ========================================================================
// BOTTOM NAVIGATION ITEMS (4 TABS)
// ========================================================================

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector? = null
)

object BottomNavItems {
    val PHOTOS = BottomNavItem(
        route = NavRoutes.PHOTOS,
        label = "Photos",
        icon = Icons.Default.PhotoLibrary,
        selectedIcon = Icons.Filled.PhotoLibrary
    )

    val ALBUMS = BottomNavItem(
        route = NavRoutes.ALBUMS,
        label = "Albums",
        icon = Icons.Default.Collections,
        selectedIcon = Icons.Filled.Collections
    )

    val MEMORIES = BottomNavItem(
        route = NavRoutes.MEMORIES,
        label = "Memories",
        icon = Icons.Default.AutoAwesome,
        selectedIcon = Icons.Filled.AutoAwesome
    )

    val PROFILE = BottomNavItem(
        route = NavRoutes.PROFILE,
        label = "Profile",
        icon = Icons.Default.Person,
        selectedIcon = Icons.Filled.Person
    )

    val ALL = listOf(PHOTOS, ALBUMS, MEMORIES, PROFILE)
}
