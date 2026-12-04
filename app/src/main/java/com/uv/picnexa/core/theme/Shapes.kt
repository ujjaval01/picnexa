package com.uv.picnexa.core.theme

import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable

/**
 * PICNEXA Shape System
 *
 * Consistent, premium rounded corners across the application.
 * Shared between light and dark themes for brand consistency.
 */

// ========================================================================
// SHAPE TOKENS
// ========================================================================

// Extra Small - Chips, badges, small pills
val ShapeExtraSmall = RoundedCornerShape(8.dp)

// Small - Buttons, input fields, small cards
val ShapeSmall = RoundedCornerShape(12.dp)

// Medium - Standard cards, dialogs, bottom sheets
val ShapeMedium = RoundedCornerShape(16.dp)

// Large - Featured cards, hero sections, full-screen modals
val ShapeLarge = RoundedCornerShape(24.dp)

// Extra Large - Immersive containers, splash, onboarding
val ShapeExtraLarge = RoundedCornerShape(32.dp)

// Circular - Avatars, FAB, circular indicators
val ShapeCircular = RoundedCornerShape(50.dp)

// Pill - Horizontal pills, tabs, segmented controls
val ShapePill = RoundedCornerShape(100.dp)

// ========================================================================
// COMPONENT-SPECIFIC SHAPES
// ========================================================================

// Photo grid items
val ShapePhotoGrid = RoundedCornerShape(12.dp)

// Album cards
val ShapeAlbumCard = RoundedCornerShape(16.dp)

// Media viewer toolbar
val ShapeViewerToolbar = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 0.dp, bottomEnd = 0.dp)

// Bottom navigation
val ShapeBottomNav = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 0.dp, bottomEnd = 0.dp)

// Bottom sheet
val ShapeBottomSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 0.dp, bottomEnd = 0.dp)

// Dialog
val ShapeDialog = RoundedCornerShape(24.dp)

// Chip/Filter
val ShapeChip = RoundedCornerShape(100.dp)

// Button
val ShapeButton = RoundedCornerShape(12.dp)

// FAB
val ShapeFAB = RoundedCornerShape(16.dp)

// Tooltip
val ShapeTooltip = RoundedCornerShape(8.dp)

// ========================================================================
// COMPLETE SHAPES
// ========================================================================

val PicnexaShapes = Shapes(
    extraSmall = ShapeExtraSmall,
    small = ShapeSmall,
    medium = ShapeMedium,
    large = ShapeLarge,
    extraLarge = ShapeExtraLarge,
)

// ========================================================================
// EXTENSION FUNCTIONS
// ========================================================================

@Composable
fun Shape.photoGrid(): Shape = ShapePhotoGrid

@Composable
fun Shape.albumCard(): Shape = ShapeAlbumCard

@Composable
fun Shape.viewerToolbar(): Shape = ShapeViewerToolbar

@Composable
fun Shape.bottomNav(): Shape = ShapeBottomNav

@Composable
fun Shape.bottomSheet(): Shape = ShapeBottomSheet

@Composable
fun Shape.dialog(): Shape = ShapeDialog

@Composable
fun Shape.chip(): Shape = ShapeChip

@Composable
fun Shape.button(): Shape = ShapeButton

@Composable
fun Shape.fab(): Shape = ShapeFAB