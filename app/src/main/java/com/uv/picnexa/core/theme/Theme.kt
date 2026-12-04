package com.uv.picnexa.core.theme

import android.app.Activity
import android.os.Build
import androidx.annotation.ColorRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource

/**
 * PICNEXA Theme Configuration
 *
 * Implements the premium dual-theme system with:
 * - Light mode: Warm ivory, cream surfaces, antique gold accents
 * - Dark mode: Deep charcoal, near black, warm gold accents
 * - Shared brand identity across both themes
 * - Smooth theme transitions
 * - Dynamic color support on Android 12+
 */

// ========================================================================
// LIGHT COLOR SCHEME
// ========================================================================

private val LightColorScheme = lightColorScheme(
    // Primary - Antique Gold
    primary = LightAntiqueGold,
    onPrimary = Color.White,
    primaryContainer = LightWarmGold,
    onPrimaryContainer = LightWalnutBrown,

    // Secondary - Sage Green
    secondary = LightSageGreen,
    onSecondary = Color.White,
    secondaryContainer = LightSoftCream,
    onSecondaryContainer = LightWalnutBrown,

    // Tertiary - Amber Glow
    tertiary = LightAmberGlow,
    onTertiary = Color.White,
    tertiaryContainer = LightWarmGold,
    onTertiaryContainer = LightWalnutBrown,

    // Error
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightError,

    // Background
    background = LightWarmIvory,
    onBackground = LightTextPrimary,

    // Surface
    surface = LightPureSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSoftCream,
    onSurfaceVariant = LightTextSecondary,

    // Surface Containers
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,

    // Outline
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,

    // Inverse
    inverseSurface = DarkDeepCharcoal,
    inverseOnSurface = DarkTextPrimary,
    inversePrimary = DarkWarmGold,

    // Scrim
    scrim = Color.Black,

    // Surface Tint
    surfaceTint = LightAntiqueGold,
)

// ========================================================================
// DARK COLOR SCHEME
// ========================================================================

private val DarkColorScheme = darkColorScheme(
    // Primary - Warm Gold
    primary = DarkWarmGold,
    onPrimary = DarkDeepCharcoal,
    primaryContainer = DarkAntiqueGold,
    onPrimaryContainer = DarkNearBlack,

    // Secondary - Sage/Olive
    secondary = DarkSage,
    onSecondary = DarkDeepCharcoal,
    secondaryContainer = DarkElevatedSurface,
    onSecondaryContainer = DarkTextPrimary,

    // Tertiary - Amber Glow
    tertiary = DarkAmberGlow,
    onTertiary = DarkDeepCharcoal,
    tertiaryContainer = DarkWalnutBrown,
    onTertiaryContainer = DarkTextPrimary,

    // Error
    error = DarkError,
    onError = DarkDeepCharcoal,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkError,

    // Background
    background = DarkDeepCharcoal,
    onBackground = DarkTextPrimary,

    // Surface
    surface = DarkNearBlack,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkElevatedSurface,
    onSurfaceVariant = DarkTextSecondary,

    // Surface Containers
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,

    // Outline
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,

    // Inverse
    inverseSurface = LightWarmIvory,
    inverseOnSurface = LightTextPrimary,
    inversePrimary = LightAntiqueGold,

    // Scrim
    scrim = Color.Black,

    // Surface Tint
    surfaceTint = DarkWarmGold,
)

// ========================================================================
// THEME COMPOSABLE
// ========================================================================

@Composable
fun PicnexaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val typography = PicnexaTypography
    val shapes = PicnexaShapes

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = shapes,
        content = content
    )
}

// ========================================================================
// THEME HELPER FUNCTIONS
// ========================================================================

/**
 * Helper to get the current theme's brand gold color (primary)
 */
@Composable
fun brandGold(): Color {
    return MaterialTheme.colorScheme.primary
}

/**
 * Helper to get the current theme's brand sage color (secondary)
 */
@Composable
fun brandSage(): Color {
    return MaterialTheme.colorScheme.secondary
}

/**
 * Helper to get the current theme's brand amber color (tertiary)
 */
@Composable
fun brandAmber(): Color {
    return MaterialTheme.colorScheme.tertiary
}

/**
 * Helper to get the current theme's surface color
 */
@Composable
fun surfaceColor(): Color {
    return MaterialTheme.colorScheme.surface
}

/**
 * Helper to get the current theme's background color
 */
@Composable
fun backgroundColor(): Color {
    return MaterialTheme.colorScheme.background
}

/**
 * Helper to check if current theme is dark
 */
@Composable
fun isDarkTheme(): Boolean {
    return isSystemInDarkTheme()
}