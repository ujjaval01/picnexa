package com.uv.picnexa.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navigation
import com.uv.picnexa.features.ai.AIToolsScreen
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
 * Main navigation host with bottom navigation bar.
 * Handles all app navigation including deep links.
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
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BottomNavItems.ALL.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = if (selected && item.selectedIcon != null) item.selectedIcon else item.icon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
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

                // AI Tools Tab
                composable(NavRoutes.AI_TOOLS) {
                    AIToolsScreen(
                        onDuplicateFinder = { },
                        onSimilarPhotos = { },
                        onBlurryPhotos = { },
                        onFaceGroups = { },
                        onOCRSearch = { },
                        onPrivacyChecker = { },
                        onPhotoDescriptions = { }
                    )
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
// BOTTOM NAVIGATION ITEMS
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

    val AI_TOOLS = BottomNavItem(
        route = NavRoutes.AI_TOOLS,
        label = "AI Tools",
        icon = Icons.Default.Psychology,
        selectedIcon = Icons.Filled.Psychology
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

    val ALL = listOf(PHOTOS, ALBUMS, AI_TOOLS, MEMORIES, PROFILE)
}
