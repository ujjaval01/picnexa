package com.uv.picnexa.core.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import androidx.navigation.navArgument

/**
 * PICNEXA Navigation Graph
 *
 * Defines all navigation routes for the application.
 */

// ========================================================================
// ROUTE CONSTANTS
// ========================================================================

object NavRoutes {
    // Main tabs (4 Tabs: Photos, Albums, Memories, Profile)
    const val PHOTOS = "photos"
    const val ALBUMS = "albums"
    const val MEMORIES = "memories"
    const val PROFILE = "profile"

    // Photos feature
    const val PHOTOS_GRID = "photos_grid"
    const val PHOTO_VIEWER = "photo_viewer"
    const val PHOTO_DETAILS = "photo_details"
    const val PHOTO_EDITOR = "photo_editor"
    const val SELECTION_MODE = "selection_mode"

    // Albums feature
    const val ALBUMS_LIST = "albums_list"
    const val ALBUM_DETAIL = "album_detail"
    const val MORE_ALBUMS = "more_albums"
    const val CREATE_ALBUM = "create_album"
    const val ALBUM_SETTINGS = "album_settings"

    // Viewer feature
    const val FULLSCREEN_VIEWER = "fullscreen_viewer"
    const val VIDEO_PLAYER = "video_player"

    // Favorites
    const val FAVORITES = "favorites"

    // Trash
    const val TRASH = "trash"

    // Vault
    const val VAULT = "vault"
    const val VAULT_AUTH = "vault_auth"
    const val VAULT_IMPORT = "vault_import"

    // Search
    const val SEARCH = "search"
    const val SEARCH_RESULTS = "search_results"

    // Storage
    const val STORAGE_DASHBOARD = "storage_dashboard"
    const val LARGE_FILES = "large_files"
    const val CLEANUP_PREVIEW = "cleanup_preview"

    // Calendar & Map
    const val CALENDAR = "calendar"
    const val CALENDAR_DAY = "calendar_day"
    const val PHOTO_MAP = "photo_map"
    const val MAP_CLUSTER = "map_cluster"

    // Memories
    const val MEMORIES_LIST = "memories_list"
    const val MEMORY_DETAIL = "memory_detail"
    const val TIME_CAPSULE = "time_capsule"
    const val CREATE_TIME_CAPSULE = "create_time_capsule"

    // Settings
    const val SETTINGS = "settings"
    const val THEME_SETTINGS = "theme_settings"
    const val STORAGE_SETTINGS = "storage_settings"
    const val PRIVACY_SETTINGS = "privacy_settings"
    const val ABOUT = "about"

    // Onboarding
    const val ONBOARDING = "onboarding"
    const val PERMISSIONS_ONBOARDING = "permissions_onboarding"
    const val SPLASH = "splash"
}

// ========================================================================
// ROUTE PATTERNS WITH ARGUMENTS
// ========================================================================

object NavRoutesWithArgs {
    const val PHOTO_VIEWER = "photo_viewer/{mediaId}"
    const val ALBUM_DETAIL = "album_detail/{albumId}"
    const val CALENDAR_DAY = "calendar_day/{date}"
    const val MEMORY_DETAIL = "memory_detail/{memoryId}"
    const val TIME_CAPSULE = "time_capsule/{capsuleId}"
    const val VIDEO_PLAYER = "video_player/{mediaId}"
    const val MAP_CLUSTER = "map_cluster/{clusterId}"
}

// ========================================================================
// NAVIGATION GRAPH BUILDER
// ========================================================================

fun NavGraphBuilder.picnexaNavGraph(
    onNavigateToPhotoViewer: (mediaId: String, mediaList: List<String>, initialIndex: Int) -> Unit,
    onNavigateToAlbumDetail: (albumId: String) -> Unit,
    onNavigateToVideoPlayer: (mediaId: String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToVault: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToMap: () -> Unit,
    onNavigateToMemories: () -> Unit,
    onNavigateToStorage: () -> Unit,
) {
    // Main Navigation Graph with Bottom Navigation
    navigation(
        startDestination = NavRoutes.PHOTOS,
        route = "main_nav_graph"
    ) {
        // Photos Tab
        composable(NavRoutes.PHOTOS) {
        }

        composable(
            route = NavRoutesWithArgs.PHOTO_VIEWER,
            arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
        ) { backStackEntry ->
            val mediaId = backStackEntry.arguments?.getString("mediaId").orEmpty()
        }

        composable(NavRoutes.SELECTION_MODE) {
        }

        composable(NavRoutes.PHOTO_EDITOR) {
        }

        // Albums Tab
        composable(NavRoutes.ALBUMS) {
        }

        composable(
            route = NavRoutesWithArgs.ALBUM_DETAIL,
            arguments = listOf(navArgument("albumId") { type = NavType.StringType })
        ) { backStackEntry ->
            val albumId = backStackEntry.arguments?.getString("albumId").orEmpty()
        }

        composable(NavRoutes.CREATE_ALBUM) {
        }

        // Memories Tab
        composable(NavRoutes.MEMORIES) {
        }

        composable(
            route = NavRoutesWithArgs.MEMORY_DETAIL,
            arguments = listOf(navArgument("memoryId") { type = NavType.StringType })
        ) { backStackEntry ->
            val memoryId = backStackEntry.arguments?.getString("memoryId").orEmpty()
        }

        composable(
            route = NavRoutesWithArgs.TIME_CAPSULE,
            arguments = listOf(navArgument("capsuleId") { type = NavType.StringType })
        ) { backStackEntry ->
            val capsuleId = backStackEntry.arguments?.getString("capsuleId").orEmpty()
        }

        composable(NavRoutes.CREATE_TIME_CAPSULE) {
        }

        composable(NavRoutes.CALENDAR) {
        }

        composable(
            route = NavRoutesWithArgs.CALENDAR_DAY,
            arguments = listOf(navArgument("date") { type = NavType.StringType })
        ) { backStackEntry ->
            val date = backStackEntry.arguments?.getString("date").orEmpty()
        }

        composable(NavRoutes.PHOTO_MAP) {
        }

        composable(
            route = NavRoutesWithArgs.MAP_CLUSTER,
            arguments = listOf(navArgument("clusterId") { type = NavType.StringType })
        ) { backStackEntry ->
            val clusterId = backStackEntry.arguments?.getString("clusterId").orEmpty()
        }

        // Profile/Settings Tab
        composable(NavRoutes.PROFILE) {
        }

        composable(NavRoutes.SETTINGS) {
        }

        composable(NavRoutes.THEME_SETTINGS) {
        }

        composable(NavRoutes.STORAGE_SETTINGS) {
        }

        composable(NavRoutes.PRIVACY_SETTINGS) {
        }

        composable(NavRoutes.ABOUT) {
        }

        // Vault
        composable(NavRoutes.VAULT) {
        }

        composable(NavRoutes.VAULT_AUTH) {
        }

        composable(NavRoutes.VAULT_IMPORT) {
        }

        // Favorites
        composable(NavRoutes.FAVORITES) {
        }

        // Trash
        composable(NavRoutes.TRASH) {
        }

        // Search
        composable(NavRoutes.SEARCH) {
        }

        // Storage
        composable(NavRoutes.STORAGE_DASHBOARD) {
        }

        composable(NavRoutes.LARGE_FILES) {
        }

        composable(NavRoutes.CLEANUP_PREVIEW) {
        }

        // Video Player
        composable(
            route = NavRoutesWithArgs.VIDEO_PLAYER,
            arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
        ) { backStackEntry ->
            val mediaId = backStackEntry.arguments?.getString("mediaId").orEmpty()
        }
    }
}
