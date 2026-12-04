package com.uv.picnexa.core.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * PICNEXA Design Tokens
 *
 * Centralized design tokens for consistent spacing, sizing, elevation, and motion.
 * All components should reference these tokens instead of hardcoded values.
 */

// ========================================================================
// SPACING SCALE (4dp base unit)
// ========================================================================

object Spacing {
    val Xxxs = 2.dp   // 0.5x
    val Xxs = 4.dp    // 1x
    val Xs = 8.dp     // 2x
    val Sm = 12.dp    // 3x
    val Md = 16.dp    // 4x
    val Lg = 20.dp    // 5x
    val Xl = 24.dp    // 6x
    val Xxl = 32.dp   // 8x
    val Xxxl = 40.dp  // 10x
    val Xxxxl = 48.dp // 12x
    val Xxxxxl = 64.dp // 16x
}

// ========================================================================
// COMPONENT-SPECIFIC SPACING
// ========================================================================

object ComponentSpacing {
    // Screen margins
    val ScreenHorizontal = Spacing.Lg
    val ScreenVertical = Spacing.Md

    // Grid spacing
    val GridSpacing = Spacing.Xs
    val GridColumnCount = 3

    // Card padding
    val CardPadding = Spacing.Md
    val CardInternalSpacing = Spacing.Sm

    // Toolbar
    val ToolbarHeight = 56.dp
    val ToolbarPadding = Spacing.Md
    val ToolbarItemSpacing = Spacing.Sm

    // Bottom Navigation
    val BottomNavHeight = 72.dp
    val BottomNavItemSpacing = Spacing.Xs

    // Bottom Sheet
    val BottomSheetPeekHeight = 80.dp
    val BottomSheetHandleSize = 36.dp

    // List items
    val ListItemPadding = Spacing.Md
    val ListItemSpacing = Spacing.Xs

    // Chip/Filter
    val ChipHorizontalPadding = Spacing.Md
    val ChipVerticalPadding = Spacing.Xs
    val ChipSpacing = Spacing.Xs

    // Dialog
    val DialogPadding = Spacing.Lg

    // Empty state
    val EmptyStateIconSize = 80.dp
    val EmptyStateSpacing = Spacing.Lg
}

// ========================================================================
// ICON SIZES
// ========================================================================

object IconSize {
    val Xs = 16.dp
    val Sm = 20.dp
    val Md = 24.dp
    val Lg = 28.dp
    val Xl = 32.dp
    val Xxl = 40.dp
    val Xxxl = 48.dp
    val Xxxxl = 56.dp
    val Xxxxxl = 64.dp
}

// ========================================================================
// ELEVATION / SHADOW
// ========================================================================

object Elevation {
    val Level0 = 0.dp
    val Level1 = 1.dp
    val Level2 = 3.dp
    val Level3 = 6.dp
    val Level4 = 8.dp
    val Level5 = 12.dp
    val Level6 = 16.dp
    val Level7 = 24.dp
}

// Component-specific elevations
object ComponentElevation {
    val Card = Elevation.Level1
    val CardHover = Elevation.Level3
    val CardPressed = Elevation.Level2

    val BottomNav = Elevation.Level4
    val BottomSheet = Elevation.Level5
    val Dialog = Elevation.Level6
    val Modal = Elevation.Level7

    val FAB = Elevation.Level3
    val FABPressed = Elevation.Level4

    val Toolbar = Elevation.Level3
    val AppBar = Elevation.Level2

    val Tooltip = Elevation.Level4
    val Snackbar = Elevation.Level4
}

// ========================================================================
// BORDER WIDTHS
// ========================================================================

object BorderWidth {
    val Hairline = 0.5.dp
    val Thin = 1.dp
    val Medium = 2.dp
    val Thick = 3.dp
}

// ========================================================================
// ANIMATION / MOTION TOKENS
// ========================================================================

object Motion {
    // Duration
    val Instant = 0
    val ExtraFast = 100
    val Fast = 150
    val Medium = 250
    val Slow = 350
    val ExtraSlow = 500
    val VerySlow = 700

    // Easing curves (Material 3 standard)
    val EaseInOut = "cubic-bezier(0.4, 0.0, 0.2, 1)"
    val EaseOut = "cubic-bezier(0.0, 0.0, 0.2, 1)"
    val EaseIn = "cubic-bezier(0.4, 0.0, 1, 1)"
    val Sharp = "cubic-bezier(0.4, 0.0, 0.6, 1)"

    // Spring configurations
    val SpringStiffnessLow = 200.0
    val SpringStiffnessMedium = 400.0
    val SpringStiffnessHigh = 600.0
    val SpringDampingRatioLow = 0.8
    val SpringDampingRatioMedium = 0.9
    val SpringDampingRatioHigh = 1.0
}

// Component-specific motion
object ComponentMotion {
    // Navigation
    val NavTransitionDuration = Motion.Medium
    val NavTransitionEasing = Motion.EaseInOut

    // Bottom Navigation
    val BottomNavItemAnimation = Motion.Fast
    val BottomNavIndicatorAnimation = Motion.Medium

    // Grid Items
    val GridItemEntrance = Motion.Medium
    val GridItemExit = Motion.Fast
    val GridItemStaggerDelay = 30

    // Viewer
    val ViewerEntrance = Motion.Medium
    val ViewerExit = Motion.Fast
    val ViewerSwipeTransition = Motion.Medium
    val ViewerZoomAnimation = Motion.Fast

    // Toolbar
    val ToolbarShowHide = Motion.Medium
    val ToolbarItemAnimation = Motion.Fast

    // Selection
    val SelectionCheckAnimation = Motion.ExtraFast
    val SelectionCounterAnimation = Motion.Fast

    // Favorite/Heart
    val HeartAnimation = Motion.Medium
    val HeartSpringStiffness = Motion.SpringStiffnessMedium
    val HeartSpringDamping = Motion.SpringDampingRatioMedium

    // Trash Swipe
    val TrashSwipeAnimation = Motion.Medium
    val TrashUndoAnimation = Motion.Slow

    // Bottom Sheet
    val BottomSheetExpand = Motion.Medium
    val BottomSheetCollapse = Motion.Fast

    // Theme Transition
    val ThemeTransition = Motion.Slow

    // Loading
    val ShimmerAnimation = 1500
    val SkeletonFadeIn = Motion.Medium
}

// ========================================================================
// Z-INDEX LAYERS
// ========================================================================

object ZIndex {
    val Background = 0
    val Content = 10
    val Card = 20
    val StickyHeader = 30
    val Toolbar = 40
    val BottomNav = 50
    val FloatingButton = 60
    val BottomSheet = 100
    val Modal = 200
    val Dialog = 300
    val Toast = 400
    val Tooltip = 500
    val Loading = 1000
}

// ========================================================================
// BREAKPOINTS (for adaptive layouts)
// ========================================================================

object Breakpoints {
    val Compact = 600.dp    // Phones
    val Medium = 840.dp     // Large phones / small tablets
    val Expanded = 1200.dp  // Tablets / desktop
    val Large = 1600.dp     // Large desktop
}

// ========================================================================
// IMAGE SIZES
// ========================================================================

object ImageSize {
    // Thumbnail sizes for grid
    val ThumbnailSmall = 120.dp
    val ThumbnailMedium = 180.dp
    val ThumbnailLarge = 240.dp

    // Preview sizes
    val PreviewSmall = 300.dp
    val PreviewMedium = 600.dp
    val PreviewLarge = 1200.dp

    // Full screen
    val FullScreen = 0.dp // Match parent

    // Aspect ratios
    val AspectRatioSquare = 1.0f
    val AspectRatioPortrait = 4.0f / 3.0f
    val AspectRatioLandscape = 3.0f / 4.0f
    val AspectRatioVideo = 16.0f / 9.0f
}

// ========================================================================
// TOUCH TARGETS
// ========================================================================

object TouchTarget {
    val Minimum = 48.dp
    val Comfortable = 56.dp
    val Large = 64.dp
}

// ========================================================================
// TEXT SCALE LIMITS (accessibility)
// ========================================================================

object TextScale {
    val Min = 0.85f
    val Max = 1.3f
}

// ========================================================================
// CONTENT ALPHA (for disabled/muted states)
// ========================================================================

object ContentAlpha {
    val High = 0.87f
    val Medium = 0.60f
    val Low = 0.38f
    val Disabled = 0.38f
    val InverseHigh = 1.0f
    val InverseMedium = 0.70f
    val InverseLow = 0.50f
}