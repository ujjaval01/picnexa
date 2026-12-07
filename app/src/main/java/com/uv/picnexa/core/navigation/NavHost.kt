package com.uv.picnexa.core.navigation

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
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
import com.uv.picnexa.R
import com.uv.picnexa.core.theme.isDarkTheme
import com.uv.picnexa.features.albums.AlbumDetailScreen
import com.uv.picnexa.features.albums.AlbumsScreen
import com.uv.picnexa.features.albums.AllMoreAlbumsScreen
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
 * Main navigation host with custom bottom navigation bar using vector drawables.
 */

@Composable
fun PicnexaNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = "main_nav_graph",
    onToggleTheme: () -> Unit = {}
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var isPhotosSelectionActive by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        if (currentRoute != NavRoutes.PHOTOS) {
            isPhotosSelectionActive = false
        }
    }

    val showBottomBar = currentRoute in BottomNavItems.ALL.map { it.route } && !isPhotosSelectionActive

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Main Screen Content Container
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(220)) },
            popEnterTransition = { fadeIn(animationSpec = tween(220)) },
            popExitTransition = { fadeOut(animationSpec = tween(220)) },
            modifier = Modifier.fillMaxSize()
        ) {
            navigation(
                startDestination = NavRoutes.PHOTOS,
                route = "main_nav_graph"
            ) {
                // Photos Tab
                composable(NavRoutes.PHOTOS) {
                    PhotosScreen(
                        onPhotoClick = { mediaId, mediaList, index ->
                            val encodedId = Uri.encode(mediaId)
                            navController.navigate("${NavRoutes.PHOTO_VIEWER}/$encodedId")
                        },
                        onSearchClick = { navController.navigate(NavRoutes.SEARCH) },
                        onCalendarClick = { navController.navigate(NavRoutes.CALENDAR) },
                        onSelectionMode = { /* handled internally */ },
                        onSelectionModeChange = { active -> isPhotosSelectionActive = active }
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
                            val encodedVideoId = Uri.encode(videoId)
                            navController.navigate("${NavRoutes.VIDEO_PLAYER}/$encodedVideoId")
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
                            val encodedAlbumId = Uri.encode(albumId)
                            navController.navigate("${NavRoutes.ALBUM_DETAIL}/$encodedAlbumId")
                        },
                        onMoreAlbumsClick = {
                            navController.navigate(NavRoutes.MORE_ALBUMS)
                        },
                        onCreateAlbum = { /* handled internally */ }
                    )
                }

                composable(NavRoutes.MORE_ALBUMS) {
                    AllMoreAlbumsScreen(
                        onBackClick = { navController.popBackStack() },
                        onAlbumClick = { albumId ->
                            val encodedAlbumId = Uri.encode(albumId)
                            navController.navigate("${NavRoutes.ALBUM_DETAIL}/$encodedAlbumId")
                        }
                    )
                }

                composable(
                    route = "${NavRoutes.ALBUM_DETAIL}/{albumId}",
                    arguments = listOf(androidx.navigation.navArgument("albumId") { type = androidx.navigation.NavType.StringType })
                ) { backStackEntry ->
                    val albumId = backStackEntry.arguments?.getString("albumId").orEmpty()
                    AlbumDetailScreen(
                        albumId = albumId,
                        onBackClick = { navController.popBackStack() },
                        onPhotoClick = { mediaId, mediaList, index ->
                            val encodedId = Uri.encode(mediaId)
                            navController.navigate("${NavRoutes.PHOTO_VIEWER}/$encodedId")
                        }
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
                    CalendarScreen(
                        onBackClick = { navController.popBackStack() },
                        onPhotoClick = { mediaId, _, _ ->
                            val encodedId = Uri.encode(mediaId)
                            navController.navigate("${NavRoutes.PHOTO_VIEWER}/$encodedId")
                        },
                        onDayClick = { date ->
                            val encodedDate = Uri.encode(date)
                            navController.navigate("${NavRoutes.CALENDAR_DAY}/$encodedDate")
                        }
                    )
                }

                composable(
                    route = "${NavRoutes.CALENDAR_DAY}/{date}",
                    arguments = listOf(androidx.navigation.navArgument("date") { type = androidx.navigation.NavType.StringType })
                ) { backStackEntry ->
                    val date = backStackEntry.arguments?.getString("date").orEmpty()
                }

                composable(NavRoutes.PHOTO_MAP) {
                    PhotoMapScreen(onClusterClick = { clusterId ->
                        val encodedClusterId = Uri.encode(clusterId)
                        navController.navigate("${NavRoutes.MAP_CLUSTER}/$encodedClusterId")
                    })
                }

                // Settings Tab
                composable(NavRoutes.SETTINGS) {
                    ProfileScreen(
                        onSettingsClick = { },
                        onVaultClick = { navController.navigate(NavRoutes.VAULT) },
                        onStorageClick = { navController.navigate(NavRoutes.STORAGE_DASHBOARD) },
                        onFavoritesClick = { navController.navigate(NavRoutes.FAVORITES) },
                        onTrashClick = { navController.navigate(NavRoutes.TRASH) },
                        onPhotosOnlyClick = { navController.navigate("media_filter/Photos") },
                        onVideosOnlyClick = { navController.navigate("media_filter/Videos") },
                        onBackClick = { navController.popBackStack() },
                        onToggleTheme = onToggleTheme
                    )
                }

                composable(NavRoutes.PROFILE) {
                    ProfileScreen(
                        onSettingsClick = { },
                        onVaultClick = { navController.navigate(NavRoutes.VAULT) },
                        onStorageClick = { navController.navigate(NavRoutes.STORAGE_DASHBOARD) },
                        onFavoritesClick = { navController.navigate(NavRoutes.FAVORITES) },
                        onTrashClick = { navController.navigate(NavRoutes.TRASH) },
                        onPhotosOnlyClick = { navController.navigate("media_filter/Photos") },
                        onVideosOnlyClick = { navController.navigate("media_filter/Videos") },
                        onBackClick = { navController.popBackStack() },
                        onToggleTheme = onToggleTheme
                    )
                }

                composable(
                    route = "media_filter/{filter}",
                    arguments = listOf(androidx.navigation.navArgument("filter") { type = androidx.navigation.NavType.StringType })
                ) { backStackEntry ->
                    val filter = backStackEntry.arguments?.getString("filter") ?: "Photos"
                    PhotosScreen(
                        onPhotoClick = { mediaId, mediaList, index ->
                            val encodedId = Uri.encode(mediaId)
                            navController.navigate("${NavRoutes.PHOTO_VIEWER}/$encodedId")
                        },
                        onSearchClick = { navController.navigate(NavRoutes.SEARCH) },
                        onSelectionMode = { },
                        initialFilter = filter,
                        onBackClick = { navController.popBackStack() }
                    )
                }

                // Vault
                composable(NavRoutes.VAULT) {
                    VaultScreen(onClose = { navController.popBackStack() })
                }

                // Favorites
                composable(NavRoutes.FAVORITES) {
                    FavoritesScreen(onPhotoClick = { mediaId, mediaList, index ->
                        val encodedId = Uri.encode(mediaId)
                        navController.navigate("${NavRoutes.PHOTO_VIEWER}/$encodedId")
                    })
                }

                // Trash
                composable(NavRoutes.TRASH) {
                    TrashScreen(
                        onPhotoClick = { mediaId, mediaList, index ->
                            val encodedId = Uri.encode(mediaId)
                            navController.navigate("${NavRoutes.PHOTO_VIEWER}/$encodedId")
                        },
                        onBackClick = { navController.popBackStack() }
                    )
                }

                // Search
                composable(NavRoutes.SEARCH) {
                    SearchScreen(onResultClick = { mediaId, mediaList, index ->
                        val encodedId = Uri.encode(mediaId)
                        navController.navigate("${NavRoutes.PHOTO_VIEWER}/$encodedId")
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

        // Floating Bottom Navigation Bar (Less transparent, high-contrast visibility)
        if (showBottomBar) {
            val dark = isDarkTheme()
            val glassCapsuleBg = if (dark) Color(0xF21C192B) else Color.White.copy(alpha = 0.93f)
            val glassBorderColor = if (dark) Color.White.copy(alpha = 0.24f) else Color(0xFFD8D4E6)
            val activePillColor = if (dark) Color(0xFF393254) else Color(0xFFEDEAF8)
            val activeTextColor = if (dark) Color.White else Color(0xFF171622)
            val inactiveTextColor = if (dark) Color.White.copy(alpha = 0.88f) else Color(0xFF32303D)

            val navigateToTab: (String) -> Unit = { route ->
                if (currentRoute != route) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Frosted Glass Segmented Capsule Pill for Photos & Albums
                Surface(
                    shape = CircleShape,
                    color = glassCapsuleBg,
                    border = BorderStroke(1.dp, glassBorderColor),
                    shadowElevation = 6.dp,
                    modifier = Modifier.height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(BottomNavItems.PHOTOS, BottomNavItems.ALBUMS).forEach { item ->
                            val selected = currentRoute == item.route
                            val pillColor by animateColorAsState(
                                targetValue = if (selected) activePillColor else Color.Transparent,
                                animationSpec = tween(180),
                                label = "navPillColor"
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (selected) activeTextColor else inactiveTextColor,
                                animationSpec = tween(180),
                                label = "navTextColor"
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(44.dp)
                                    .background(color = pillColor, shape = CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { navigateToTab(item.route) }
                                    )
                                    .padding(horizontal = 20.dp)
                            ) {
                                Text(
                                    text = item.label,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = textColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Right: Standalone Frosted Glass Circular Settings Button
                val settingsSelected = currentRoute == NavRoutes.SETTINGS
                val settingsBg by animateColorAsState(
                    targetValue = if (settingsSelected) activePillColor else glassCapsuleBg,
                    animationSpec = tween(180),
                    label = "settingsBg"
                )
                val settingsTint by animateColorAsState(
                    targetValue = if (settingsSelected) activeTextColor else inactiveTextColor,
                    animationSpec = tween(180),
                    label = "settingsTint"
                )

                Surface(
                    onClick = { navigateToTab(NavRoutes.SETTINGS) },
                    shape = CircleShape,
                    color = settingsBg,
                    border = BorderStroke(1.dp, glassBorderColor),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (settingsSelected) Icons.Filled.Settings else Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = settingsTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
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
    val iconRes: Int? = null,
    val iconVector: ImageVector? = null,
    val selectedIcon: ImageVector? = null
)

object BottomNavItems {
    val PHOTOS = BottomNavItem(
        route = NavRoutes.PHOTOS,
        label = "Photos",
        iconRes = R.drawable.ic_photo,
        iconVector = Icons.Default.PhotoLibrary
    )

    val ALBUMS = BottomNavItem(
        route = NavRoutes.ALBUMS,
        label = "Albums",
        iconRes = R.drawable.ic_albums,
        iconVector = Icons.Default.Collections
    )

    val MEMORIES = BottomNavItem(
        route = NavRoutes.MEMORIES,
        label = "Memories",
        iconRes = R.drawable.ic_memories,
        iconVector = Icons.Default.AutoAwesome
    )

    val SETTINGS = BottomNavItem(
        route = NavRoutes.SETTINGS,
        label = "Settings",
        iconVector = Icons.Default.Settings,
        selectedIcon = Icons.Filled.Settings
    )

    val ALL = listOf(PHOTOS, ALBUMS, SETTINGS)
}
