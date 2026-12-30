package com.logix.transit.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Calm, high-contrast daylight commuter palette (WCAG AAA >= 7:1 primary ink)
 * designed for outdoor Indian sunlight on budget LCD screens. Zero Material purple.
 */
object TransitColors {
    val Teal = Color(0xFF0F766E)
    val TealDark = Color(0xFF115E59)
    val TealTint = Color(0xFFE6F4F1)
    val TealContainer = Color(0xFFD5EFEA)

    val Canvas = Color(0xFFF4F6F8)
    val Surface = Color(0xFFF4F6F8)
    val Card = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFEDF1F5)

    val Ink = Color(0xFF111318)
    val Muted = Color(0xFF475467)
    val Subtle = Color(0xFF667085)
    val Border = Color(0xFFD0D7DE)
    val BorderStrong = Color(0xFF98A2B3)

    val Walk = Color(0xFF1D4ED8)
    val WalkTint = Color(0xFFEFF6FF)
    val Auto = Color(0xFFB45309)
    val AutoTint = Color(0xFFFEF3C7)
    val Origin = Color(0xFF0B7A43)
    val Dest = Color(0xFFB42318)
    val Warn = Color(0xFFFEF3C7)
    val WarnInk = Color(0xFF92400E)
    val AlertBg = Color(0xFFFEE4E2)
}

private val Scheme = lightColorScheme(
    primary = TransitColors.Teal,
    onPrimary = Color.White,
    primaryContainer = TransitColors.TealContainer,
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = TransitColors.Ink,
    onSecondary = Color.White,
    secondaryContainer = TransitColors.TealTint,
    onSecondaryContainer = TransitColors.TealDark,
    tertiary = TransitColors.Walk,
    onTertiary = Color.White,
    tertiaryContainer = TransitColors.WalkTint,
    onTertiaryContainer = TransitColors.Walk,
    background = TransitColors.Canvas,
    onBackground = TransitColors.Ink,
    surface = TransitColors.Card,
    onSurface = TransitColors.Ink,
    surfaceVariant = TransitColors.SurfaceSubtle,
    onSurfaceVariant = TransitColors.Muted,
    surfaceContainerLowest = TransitColors.Card,
    surfaceContainerLow = TransitColors.Canvas,
    surfaceContainer = TransitColors.SurfaceSubtle,
    surfaceContainerHigh = Color(0xFFE4E9EF),
    surfaceContainerHighest = Color(0xFFDCE3EB),
    outline = TransitColors.BorderStrong,
    outlineVariant = TransitColors.Border,
    error = TransitColors.Dest,
    onError = Color.White,
    errorContainer = TransitColors.AlertBg,
    onErrorContainer = TransitColors.Dest
)

private val DevanagariPlatform = PlatformTextStyle(includeFontPadding = true)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = DevanagariPlatform
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp,
        platformStyle = DevanagariPlatform
    ),
    titleSmall = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
        platformStyle = DevanagariPlatform
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
        platformStyle = DevanagariPlatform
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    )
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun LogixTransitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, shapes = AppShapes, content = content)
}
