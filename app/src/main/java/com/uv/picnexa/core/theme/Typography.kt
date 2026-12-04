package com.uv.picnexa.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable

/**
 * PICNEXA Typography System
 *
 * Premium, elegant typography with:
 * - Custom font families for brand identity
 * - Consistent scaling across light/dark themes
 * - Optimal readability for gallery interfaces
 * - Distinctive display styles for hero moments
 */

// ========================================================================
// FONT FAMILIES
// ========================================================================

// Using system fonts for now - can be replaced with custom fonts
val PicnexaFontFamily = FontFamily.Default
val PicnexaFontFamilySerif = FontFamily.Serif
val PicnexaFontFamilyMonospace = FontFamily.Monospace

// Custom font loading (when custom fonts are added)
// val PicnexaDisplayFont = FontFamily(Font(R.font.picnexa_display_regular))
// val PicnexaDisplayFontBold = FontFamily(Font(R.font.picnexa_display_bold))
// val PicnexaBodyFont = FontFamily(Font(R.font.picnexa_body_regular))
// val PicnexaBodyFontMedium = FontFamily(Font(R.font.picnexa_body_medium))

// ========================================================================
// TEXT STYLES
// ========================================================================

// Display Styles - For hero moments, splash, onboarding
val DisplayLarge = TextStyle(
    fontFamily = PicnexaFontFamilySerif,
    fontWeight = FontWeight.Bold,
    fontSize = 57.sp,
    lineHeight = 64.sp,
    letterSpacing = -0.25.sp,
)

val DisplayMedium = TextStyle(
    fontFamily = PicnexaFontFamilySerif,
    fontWeight = FontWeight.Bold,
    fontSize = 45.sp,
    lineHeight = 52.sp,
    letterSpacing = 0.sp,
)

val DisplaySmall = TextStyle(
    fontFamily = PicnexaFontFamilySerif,
    fontWeight = FontWeight.Bold,
    fontSize = 36.sp,
    lineHeight = 44.sp,
    letterSpacing = 0.sp,
)

// Headline Styles - For screen titles, section headers
val HeadlineLarge = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 40.sp,
    letterSpacing = 0.sp,
)

val HeadlineMedium = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 36.sp,
    letterSpacing = 0.sp,
)

val HeadlineSmall = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 24.sp,
    lineHeight = 32.sp,
    letterSpacing = 0.sp,
)

// Title Styles - For cards, dialogs, components
val TitleLarge = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.sp,
)

val TitleMedium = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.15.sp,
)

val TitleSmall = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.1.sp,
)

// Label Styles - For buttons, chips, small UI elements
val LabelLarge = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.1.sp,
)

val LabelMedium = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.5.sp,
)

val LabelSmall = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.5.sp,
)

// Body Styles - For main content, descriptions
val BodyLarge = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.5.sp,
)

val BodyMedium = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.25.sp,
)

val BodySmall = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.4.sp,
)

// ========================================================================
// PICNEXA CUSTOM STYLES
// ========================================================================

// Brand logo/title style
val BrandTitle = TextStyle(
    fontFamily = PicnexaFontFamilySerif,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 36.sp,
    letterSpacing = -0.5.sp,
)

// Album/Collection title
val AlbumTitle = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.1.sp,
)

// Media info (date, size, resolution)
val MediaInfo = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.2.sp,
)

// Toolbar/action button labels
val ActionLabel = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.5.sp,
)

// Chip/Filter text
val ChipText = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.3.sp,
)

// Empty state message
val EmptyStateTitle = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.1.sp,
)

val EmptyStateBody = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.3.sp,
)

// Search/Filter hint
val SearchHint = TextStyle(
    fontFamily = PicnexaFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.5.sp,
)

// ========================================================================
// COMPLETE TYPOGRAPHY
// ========================================================================

val PicnexaTypography = Typography(
    // Display
    displayLarge = DisplayLarge,
    displayMedium = DisplayMedium,
    displaySmall = DisplaySmall,

    // Headline
    headlineLarge = HeadlineLarge,
    headlineMedium = HeadlineMedium,
    headlineSmall = HeadlineSmall,

    // Title
    titleLarge = TitleLarge,
    titleMedium = TitleMedium,
    titleSmall = TitleSmall,

    // Label
    labelLarge = LabelLarge,
    labelMedium = LabelMedium,
    labelSmall = LabelSmall,

    // Body
    bodyLarge = BodyLarge,
    bodyMedium = BodyMedium,
    bodySmall = BodySmall,
)

// ========================================================================
// EXTENSION FUNCTIONS FOR EASY ACCESS
// ========================================================================

@Composable
fun TextStyle.brandTitle(): TextStyle = this.merge(BrandTitle)

@Composable
fun TextStyle.albumTitle(): TextStyle = this.merge(AlbumTitle)

@Composable
fun TextStyle.mediaInfo(): TextStyle = this.merge(MediaInfo)

@Composable
fun TextStyle.actionLabel(): TextStyle = this.merge(ActionLabel)

@Composable
fun TextStyle.chipText(): TextStyle = this.merge(ChipText)

@Composable
fun TextStyle.emptyStateTitle(): TextStyle = this.merge(EmptyStateTitle)

@Composable
fun TextStyle.emptyStateBody(): TextStyle = this.merge(EmptyStateBody)

@Composable
fun TextStyle.searchHint(): TextStyle = this.merge(SearchHint)