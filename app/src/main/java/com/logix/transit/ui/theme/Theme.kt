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
 * High-contrast daylight commuter design system featuring Logix Transit's own
 * signature Teal, Mint-Emerald, and Deep Slate-Obsidian identity. Inspired by
 * clean card-first logistics and mobility UX layouts, engineered for outdoor
 * Indian sunlight (WCAG AAA ink on light surfaces, crisp white/mint-teal on
 * obsidian) and Devanagari legibility. Zero Material purple.
 */
object TransitColors {
    val Teal = Color(0xFF0F766E)
    val TealDark = Color(0xFF115E59)
    val TealTint = Color(0xFFE6F4F1)
    val TealContainer = Color(0xFFD5EFEA)

    val Obsidian = Color(0xFF0F172A)
    val OlaLime = Color(0xFF2DD4BF)
    val OlaLimeSoft = Color(0xFFCCFBF1)
    val OlaGreen = Color(0xFF0D9488)
    val OlaGreenTint = Color(0xFFE6F7F5)
    val OlaAmber = Color(0xFFD97706)
    val CardElevated = Color(0xFFFFFFFF)
    val ChipBg = Color(0xFFF1F5F9)

    val Canvas = Color(0xFFF8FAFC)
    val Surface = Color(0xFFF8FAFC)
    val Card = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFF1F5F9)

    val Ink = Color(0xFF111318)
    val Muted = Color(0xFF475467)
    val Subtle = Color(0xFF667085)
    val Border = Color(0xFFE2E8F0)
    val BorderStrong = Color(0xFFCBD5E1)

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
    secondary = TransitColors.Obsidian,
    onSecondary = Color.White,
    secondaryContainer = TransitColors.TealTint,
    onSecondaryContainer = TransitColors.TealDark,
    tertiary = TransitColors.Walk,
    onTertiary = Color.White,
    tertiaryContainer = TransitColors.WalkTint,
    onTertiaryContainer = TransitColors.Walk,
    background = TransitColors.Canvas,
    onBackground = TransitColors.Ink,
    surface = TransitColors.CardElevated,
    onSurface = TransitColors.Ink,
    surfaceVariant = TransitColors.ChipBg,
    onSurfaceVariant = TransitColors.Muted,
    surfaceContainerLowest = TransitColors.CardElevated,
    surfaceContainerLow = TransitColors.Canvas,
    surfaceContainer = TransitColors.ChipBg,
    surfaceContainerHigh = Color(0xFFEAEFF5),
    surfaceContainerHighest = TransitColors.Border,
    outline = TransitColors.BorderStrong,
    outlineVariant = TransitColors.Border,
    error = TransitColors.Dest,
    onError = Color.White,
    errorContainer = TransitColors.AlertBg,
    onErrorContainer = TransitColors.Dest
)

private val DevanagariPlatform = PlatformTextStyle(includeFontPadding = true)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        lineHeight = 38.sp,
        letterSpacing = (-0.9).sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 30.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 21.sp,
        letterSpacing = (-0.15).sp,
        platformStyle = DevanagariPlatform
    ),
    titleSmall = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 18.sp,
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
        fontWeight = FontWeight.Normal,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 19.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 15.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariPlatform
    )
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LogixTransitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, shapes = AppShapes, content = content)
}
