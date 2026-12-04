package com.uv.picnexa.core.theme

import androidx.compose.ui.graphics.Color

/**
 * PICNEXA Color System
 *
 * Based on the premium design specification with warm, elegant tones.
 * Both Light and Dark modes share the same brand identity.
 */

// ========================================================================
// LIGHT MODE COLORS
// ========================================================================

// Primary Backgrounds
val LightWarmIvory = Color(0xFFF8F6EF)
val LightSoftCream = Color(0xFFF2EEDF)
val LightPureSurface = Color(0xFFFFFDF7)

// Primary Accents
val LightAntiqueGold = Color(0xFFB89A52)
val LightWarmGold = Color(0xFFD2B56F)

// Secondary Colors
val LightSageGreen = Color(0xFF87A96B)
val LightWalnutBrown = Color(0xFF5A3E2B)
val LightAmberGlow = Color(0xFFD5851F)

// Text Colors
val LightTextPrimary = Color(0xFF25251F)
val LightTextSecondary = Color(0xFF777365)
val LightTextMuted = Color(0xFFA29A88)

// Surface Variants
val LightSurfaceContainer = Color(0xFFEDE8D9)
val LightSurfaceContainerHigh = Color(0xFFE6E0CE)
val LightSurfaceContainerHighest = Color(0xFFDFD9C3)

// Borders & Dividers
val LightOutline = Color(0xFFC9C2B0)
val LightOutlineVariant = Color(0xFFD4CDC7)

// State Colors
val LightError = Color(0xFFBA1A1A)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightSuccess = Color(0xFF2E7D32)
val LightSuccessContainer = Color(0xFFD4F6D8)

// ========================================================================
// DARK MODE COLORS
// ========================================================================

// Primary Backgrounds
val DarkDeepCharcoal = Color(0xFF10110D)
val DarkNearBlack = Color(0xFF171812)
val DarkElevatedSurface = Color(0xFF202118)

// Primary Accents
val DarkAntiqueGold = Color(0xFFC4A45E)
val DarkWarmGold = Color(0xFFD5B56E)

// Secondary Colors
val DarkOlive = Color(0xFF87965A)
val DarkSage = Color(0xFF87A96B)
val DarkTeal = Color(0xFF315B5C)
val DarkWalnutBrown = Color(0xFF5A3E2B)
val DarkAmberGlow = Color(0xFFD5851F)

// Text Colors
val DarkTextPrimary = Color(0xFFF5F0DF)
val DarkTextSecondary = Color(0xFFBDB59F)
val DarkTextMuted = Color(0xFF817B6B)

// Surface Variants
val DarkSurfaceContainer = Color(0xFF2A2B20)
val DarkSurfaceContainerHigh = Color(0xFF333428)
val DarkSurfaceContainerHighest = Color(0xFF3D3E31)

// Borders & Dividers
val DarkOutline = Color(0xFF7A7668)
val DarkOutlineVariant = Color(0xFF5A574D)

// State Colors
val DarkError = Color(0xFFFFB4AB)
val DarkErrorContainer = Color(0xFF93000A)
val DarkSuccess = Color(0xFF81C784)
val DarkSuccessContainer = Color(0xFF1B5E20)

// ========================================================================
// SEMANTIC COLOR TOKENS (Theme-agnostic)
// ========================================================================

/**
 * These tokens map to the appropriate light/dark colors at runtime.
 * Use these in your Composables instead of hardcoded colors.
 */
object PicnexaColors {
    // Primary
    val Primary = "Primary"
    val OnPrimary = "OnPrimary"
    val PrimaryContainer = "PrimaryContainer"
    val OnPrimaryContainer = "OnPrimaryContainer"

    // Secondary
    val Secondary = "Secondary"
    val OnSecondary = "OnSecondary"
    val SecondaryContainer = "SecondaryContainer"
    val OnSecondaryContainer = "OnSecondaryContainer"

    // Tertiary
    val Tertiary = "Tertiary"
    val OnTertiary = "OnTertiary"
    val TertiaryContainer = "TertiaryContainer"
    val OnTertiaryContainer = "OnTertiaryContainer"

    // Surface
    val Surface = "Surface"
    val OnSurface = "OnSurface"
    val SurfaceVariant = "SurfaceVariant"
    val OnSurfaceVariant = "OnSurfaceVariant"
    val SurfaceContainer = "SurfaceContainer"
    val SurfaceContainerHigh = "SurfaceContainerHigh"
    val SurfaceContainerHighest = "SurfaceContainerHighest"

    // Background
    val Background = "Background"
    val OnBackground = "OnBackground"

    // Outline
    val Outline = "Outline"
    val OutlineVariant = "OutlineVariant"

    // State
    val Error = "Error"
    val OnError = "OnError"
    val ErrorContainer = "ErrorContainer"
    val OnErrorContainer = "OnErrorContainer"
    val Success = "Success"
    val OnSuccess = "OnSuccess"
    val SuccessContainer = "SuccessContainer"
    val OnSuccessContainer = "OnSuccessContainer"

    // Brand-specific
    val BrandGold = "BrandGold"
    val BrandGoldContainer = "BrandGoldContainer"
    val BrandSage = "BrandSage"
    val BrandSageContainer = "BrandSageContainer"
    val BrandAmber = "BrandAmber"
    val BrandWalnut = "BrandWalnut"
}