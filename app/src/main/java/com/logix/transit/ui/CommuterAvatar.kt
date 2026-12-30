package com.logix.transit.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logix.transit.ui.theme.TransitColors

// Hoisted palette constants — zero allocations during drawing.
private val RingGradientColors = listOf(
    TransitColors.OlaLime,
    TransitColors.Teal,
    TransitColors.Obsidian
)
private val BackdropGradientColors = listOf(
    Color(0xFF070D1A),
    TransitColors.Obsidian,
    Color(0xFF0E3B3C)
)
private val AuroraGlowColors = listOf(
    Color(0x702DD4BF),
    Color(0x280F766E),
    Color.Transparent
)
private val JacketGradientColors = listOf(
    Color(0xFF1E293B),
    Color(0xFF0B1120)
)
private val ScarfGradientColors = listOf(
    Color(0xFF14B8A6),
    TransitColors.Teal,
    TransitColors.TealDark
)
private val FaceGradientColors = listOf(
    Color(0xFFF6C6A0),
    Color(0xFFE7A97E)
)
private val HairGradientColors = listOf(
    Color(0xFF1E293B),
    TransitColors.Obsidian
)
private val OnlineGlowColors = listOf(
    Color(0x6610B981),
    Color.Transparent
)

private val EarSkinColor = Color(0xFFE5A87D)
private val NeckSkinColor = Color(0xFFD69469)
private val ChinShadowColor = Color(0x387C3F23)
private val JacketRimColor = Color(0x4D2DD4BF)
private val JacketSeamColor = Color(0xFF334155)
private val ScarfHighlightColor = Color(0xCC2DD4BF)
private val HairSheenColor = Color(0x662DD4BF)
private val LensFillColor = Color(0xFF0B1120)
private val LensRimColor = Color(0xFF334155)
private val LensGlintPrimary = Color(0xD92DD4BF)
private val LensGlintSecondary = Color(0x73FFFFFF)
private val SmileColor = Color(0xFF8C4E32)
private val AuroraRimColor = Color(0x522DD4BF)
private val InnerGlassRimColor = Color(0x2EFFFFFF)
private val OnlineDotSpecColor = Color(0xB3A7F3D0)

/**
 * Custom illustrated geometric commuter portrait avatar engineered for Logix Transit's
 * Obsidian + Porcelain + Emerald-Teal flagship identity.
 *
 * Uses [drawWithCache] to pre-build all paths and gradient brushes whenever layout size
 * changes, ensuring zero per-frame allocations at 120fps over live maps and satellite imagery.
 */
@Composable
fun CommuterAvatar(
    name: String,
    size: Dp = 44.dp,
    showOnlineDot: Boolean = true,
    modifier: Modifier = Modifier
) {
    val label = if (name.isNotBlank()) "$name profile avatar" else "Commuter profile avatar"

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = label }
            .drawWithCache {
                val minSide = minOf(this.size.width, this.size.height)
                if (minSide <= 0f) {
                    return@drawWithCache onDrawBehind {}
                }

                val cx = this.size.width * 0.5f
                val cy = this.size.height * 0.5f
                val r = minSide * 0.5f

                // Outer luminous gradient ring + crisp 1.5dp white separator ring
                val outerRingWidth = (minSide * 0.058f).coerceAtLeast(2f)
                val whiteRingWidth = 1.5.dp.toPx()
                val rWhite = (r - outerRingWidth).coerceAtLeast(1f)
                val u = (rWhite - whiteRingWidth).coerceAtLeast(1f) // Portrait interior radius

                val outerRingBrush = Brush.linearGradient(
                    colors = RingGradientColors,
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                )

                val backdropBrush = Brush.linearGradient(
                    colors = BackdropGradientColors,
                    start = Offset(cx - u, cy - u),
                    end = Offset(cx + u, cy + u)
                )

                val auroraCenter = Offset(cx + u * 0.28f, cy - u * 0.34f)
                val auroraBrush = Brush.radialGradient(
                    colors = AuroraGlowColors,
                    center = auroraCenter,
                    radius = (u * 0.96f).coerceAtLeast(1f)
                )

                val jacketBrush = Brush.linearGradient(
                    colors = JacketGradientColors,
                    start = Offset(cx, cy + u * 0.36f),
                    end = Offset(cx, cy + u * 1.04f)
                )

                val scarfBrush = Brush.linearGradient(
                    colors = ScarfGradientColors,
                    start = Offset(cx - u * 0.35f, cy + u * 0.30f),
                    end = Offset(cx + u * 0.35f, cy + u * 0.62f)
                )

                val faceBrush = Brush.linearGradient(
                    colors = FaceGradientColors,
                    start = Offset(cx + u * 0.24f, cy - u * 0.36f),
                    end = Offset(cx - u * 0.28f, cy + u * 0.24f)
                )

                val hairBrush = Brush.linearGradient(
                    colors = HairGradientColors,
                    start = Offset(cx + u * 0.12f, cy - u * 0.60f),
                    end = Offset(cx - u * 0.18f, cy - u * 0.12f)
                )

                // Circular clip for portrait interior
                val innerClipPath = Path().apply {
                    addOval(Rect(cx - u, cy - u, cx + u, cy + u))
                }

                // Sleek structured tech-jacket shoulders
                val jacketPath = Path().apply {
                    moveTo(cx - u * 0.98f, cy + u * 1.06f)
                    cubicTo(
                        cx - u * 0.92f, cy + u * 0.72f,
                        cx - u * 0.78f, cy + u * 0.55f,
                        cx - u * 0.62f, cy + u * 0.50f
                    )
                    cubicTo(
                        cx - u * 0.48f, cy + u * 0.44f,
                        cx - u * 0.36f, cy + u * 0.40f,
                        cx - u * 0.26f, cy + u * 0.38f
                    )
                    lineTo(cx + u * 0.26f, cy + u * 0.38f)
                    cubicTo(
                        cx + u * 0.36f, cy + u * 0.40f,
                        cx + u * 0.48f, cy + u * 0.44f,
                        cx + u * 0.62f, cy + u * 0.50f
                    )
                    cubicTo(
                        cx + u * 0.78f, cy + u * 0.55f,
                        cx + u * 0.92f, cy + u * 0.72f,
                        cx + u * 0.98f, cy + u * 1.06f
                    )
                    close()
                }

                // Subtle rim light hugging the jacket shoulders
                val jacketRimPath = Path().apply {
                    moveTo(cx - u * 0.84f, cy + u * 0.69f)
                    cubicTo(
                        cx - u * 0.74f, cy + u * 0.56f,
                        cx - u * 0.64f, cy + u * 0.50f,
                        cx - u * 0.28f, cy + u * 0.39f
                    )
                    moveTo(cx + u * 0.28f, cy + u * 0.39f)
                    cubicTo(
                        cx + u * 0.64f, cy + u * 0.50f,
                        cx + u * 0.74f, cy + u * 0.56f,
                        cx + u * 0.84f, cy + u * 0.69f
                    )
                }

                // Tailored lapel V-cut accent
                val lapelPath = Path().apply {
                    moveTo(cx - u * 0.28f, cy + u * 0.43f)
                    lineTo(cx, cy + u * 0.78f)
                    lineTo(cx + u * 0.28f, cy + u * 0.43f)
                }

                // Draped signature emerald-teal commuter scarf / collar wrap
                val scarfPath = Path().apply {
                    moveTo(cx - u * 0.24f, cy + u * 0.28f)
                    cubicTo(
                        cx - u * 0.32f, cy + u * 0.31f,
                        cx - u * 0.36f, cy + u * 0.38f,
                        cx - u * 0.34f, cy + u * 0.45f
                    )
                    cubicTo(
                        cx - u * 0.17f, cy + u * 0.63f,
                        cx + u * 0.17f, cy + u * 0.63f,
                        cx + u * 0.34f, cy + u * 0.45f
                    )
                    cubicTo(
                        cx + u * 0.36f, cy + u * 0.38f,
                        cx + u * 0.32f, cy + u * 0.31f,
                        cx + u * 0.24f, cy + u * 0.28f
                    )
                    cubicTo(
                        cx + u * 0.12f, cy + u * 0.36f,
                        cx - u * 0.12f, cy + u * 0.36f,
                        cx - u * 0.24f, cy + u * 0.28f
                    )
                    close()
                }

                // Asymmetrical folded scarf end for modern editorial silhouette
                val scarfTailPath = Path().apply {
                    moveTo(cx + u * 0.05f, cy + u * 0.51f)
                    lineTo(cx + u * 0.25f, cy + u * 0.47f)
                    lineTo(cx + u * 0.29f, cy + u * 0.80f)
                    lineTo(cx + u * 0.09f, cy + u * 0.82f)
                    close()
                }

                // Luminous mint-teal crease highlight along scarf drape
                val scarfHighlightPath = Path().apply {
                    moveTo(cx - u * 0.25f, cy + u * 0.44f)
                    cubicTo(
                        cx - u * 0.10f, cy + u * 0.55f,
                        cx + u * 0.10f, cy + u * 0.55f,
                        cx + u * 0.25f, cy + u * 0.44f
                    )
                }

                // Sculpted stylized geometric head
                val headPath = Path().apply {
                    moveTo(cx, cy - u * 0.45f)
                    cubicTo(
                        cx + u * 0.20f, cy - u * 0.45f,
                        cx + u * 0.33f, cy - u * 0.32f,
                        cx + u * 0.32f, cy - u * 0.14f
                    )
                    cubicTo(
                        cx + u * 0.31f, cy + u * 0.06f,
                        cx + u * 0.17f, cy + u * 0.24f,
                        cx, cy + u * 0.24f
                    )
                    cubicTo(
                        cx - u * 0.17f, cy + u * 0.24f,
                        cx - u * 0.31f, cy + u * 0.06f,
                        cx - u * 0.32f, cy - u * 0.14f
                    )
                    cubicTo(
                        cx - u * 0.33f, cy - u * 0.32f,
                        cx - u * 0.20f, cy - u * 0.45f,
                        cx, cy - u * 0.45f
                    )
                    close()
                }

                // Crisp modern swept hair silhouette
                val hairPath = Path().apply {
                    moveTo(cx - u * 0.32f, cy - u * 0.09f)
                    cubicTo(
                        cx - u * 0.38f, cy - u * 0.22f,
                        cx - u * 0.39f, cy - u * 0.37f,
                        cx - u * 0.31f, cy - u * 0.45f
                    )
                    cubicTo(
                        cx - u * 0.18f, cy - u * 0.63f,
                        cx + u * 0.06f, cy - u * 0.62f,
                        cx + u * 0.21f, cy - u * 0.53f
                    )
                    cubicTo(
                        cx + u * 0.38f, cy - u * 0.44f,
                        cx + u * 0.39f, cy - u * 0.23f,
                        cx + u * 0.32f, cy - u * 0.09f
                    )
                    lineTo(cx + u * 0.27f, cy - u * 0.14f)
                    cubicTo(
                        cx + u * 0.27f, cy - u * 0.26f,
                        cx + u * 0.18f, cy - u * 0.34f,
                        cx + u * 0.05f, cy - u * 0.33f
                    )
                    cubicTo(
                        cx - u * 0.10f, cy - u * 0.31f,
                        cx - u * 0.25f, cy - u * 0.27f,
                        cx - u * 0.27f, cy - u * 0.14f
                    )
                    close()
                }

                // Subtle mint-teal studio rim sheen on hair crest
                val hairSheenPath = Path().apply {
                    moveTo(cx - u * 0.17f, cy - u * 0.50f)
                    cubicTo(
                        cx - u * 0.04f, cy - u * 0.55f,
                        cx + u * 0.10f, cy - u * 0.53f,
                        cx + u * 0.21f, cy - u * 0.45f
                    )
                }

                // Confident minimalist smile arc
                val smilePath = Path().apply {
                    moveTo(cx - u * 0.085f, cy + u * 0.105f)
                    cubicTo(
                        cx - u * 0.03f, cy + u * 0.155f,
                        cx + u * 0.04f, cy + u * 0.155f,
                        cx + u * 0.095f, cy + u * 0.10f
                    )
                }

                // Pre-built strokes & geometry for zero-allocation draws
                val auroraArcRectSize = Size(u * 1.76f, u * 1.76f)
                val auroraArcTopLeft = Offset(cx - u * 0.88f, cy - u * 0.88f)
                val auroraArcStroke = Stroke(width = (u * 0.045f).coerceAtLeast(1f), cap = StrokeCap.Round)
                val jacketRimStroke = Stroke(width = (u * 0.032f).coerceAtLeast(1f), cap = StrokeCap.Round)
                val lapelStroke = Stroke(
                    width = (u * 0.028f).coerceAtLeast(1f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val scarfHighlightStroke = Stroke(width = (u * 0.034f).coerceAtLeast(1f), cap = StrokeCap.Round)
                val hairSheenStroke = Stroke(width = (u * 0.032f).coerceAtLeast(1f), cap = StrokeCap.Round)
                val lensRimStroke = Stroke(width = (u * 0.018f).coerceAtLeast(0.8f))
                val smileStroke = Stroke(width = (u * 0.032f).coerceAtLeast(1f), cap = StrokeCap.Round)
                val innerGlassStroke = Stroke(width = (u * 0.03f).coerceAtLeast(0.9f))

                val lensWidth = u * 0.24f
                val lensHeight = u * 0.145f
                val lensRadius = CornerRadius(u * 0.052f, u * 0.052f)
                val leftLensTopLeft = Offset(cx - u * 0.275f, cy - u * 0.145f)
                val rightLensTopLeft = Offset(cx + u * 0.035f, cy - u * 0.145f)
                val lensSize = Size(lensWidth, lensHeight)

                // Online status dot geometry (sits centered on the bottom-right ring rim at every size)
                val dotCenter = Offset(cx + r * 0.69f, cy + r * 0.69f)
                val dotRadius = (minSide * 0.086f).coerceIn(2.2.dp.toPx(), 6.dp.toPx())
                val dotHaloRadius = dotRadius + (minSide * 0.036f).coerceAtLeast(1.3.dp.toPx())
                val dotGlowRadius = (dotHaloRadius * 1.48f).coerceAtLeast(1f)
                val onlineGlowBrush = Brush.radialGradient(
                    colors = OnlineGlowColors,
                    center = dotCenter,
                    radius = dotGlowRadius
                )

                onDrawBehind {
                    // 1. Outer flagship gradient ring + crisp white separator ring
                    drawCircle(brush = outerRingBrush, radius = r, center = Offset(cx, cy))
                    drawCircle(color = Color.White, radius = rWhite, center = Offset(cx, cy))

                    // 2. Clipped portrait canvas
                    clipPath(innerClipPath) {
                        // Deep obsidian-to-teal backdrop + luminous aurora backlight
                        drawCircle(brush = backdropBrush, radius = u, center = Offset(cx, cy))
                        drawCircle(brush = auroraBrush, radius = u * 0.96f, center = auroraCenter)
                        drawArc(
                            color = AuroraRimColor,
                            startAngle = -148f,
                            sweepAngle = 92f,
                            useCenter = false,
                            topLeft = auroraArcTopLeft,
                            size = auroraArcRectSize,
                            style = auroraArcStroke
                        )

                        // Sleek dark jacket shoulders + studio rim light + lapel detail
                        drawPath(path = jacketPath, brush = jacketBrush)
                        drawPath(path = jacketRimPath, color = JacketRimColor, style = jacketRimStroke)
                        drawPath(path = lapelPath, color = JacketSeamColor, style = lapelStroke)
                        drawLine(
                            color = JacketSeamColor,
                            start = Offset(cx, cy + u * 0.78f),
                            end = Offset(cx, cy + u * 1.04f),
                            strokeWidth = (u * 0.026f).coerceAtLeast(1f),
                            cap = StrokeCap.Round
                        )

                        // Neck + subtle chin cast shadow
                        drawRoundRect(
                            color = NeckSkinColor,
                            topLeft = Offset(cx - u * 0.14f, cy + u * 0.15f),
                            size = Size(u * 0.28f, u * 0.27f),
                            cornerRadius = CornerRadius(u * 0.08f, u * 0.08f)
                        )
                        drawOval(
                            color = ChinShadowColor,
                            topLeft = Offset(cx - u * 0.13f, cy + u * 0.19f),
                            size = Size(u * 0.26f, u * 0.10f)
                        )

                        // Signature emerald-teal scarf + folded tail + luminous mint stripe
                        drawPath(path = scarfTailPath, color = TransitColors.TealDark)
                        drawLine(
                            color = ScarfHighlightColor,
                            start = Offset(cx + u * 0.10f, cy + u * 0.70f),
                            end = Offset(cx + u * 0.27f, cy + u * 0.68f),
                            strokeWidth = (u * 0.032f).coerceAtLeast(1f),
                            cap = StrokeCap.Round
                        )
                        drawPath(path = scarfPath, brush = scarfBrush)
                        drawPath(
                            path = scarfHighlightPath,
                            color = ScarfHighlightColor,
                            style = scarfHighlightStroke
                        )

                        // Stylized ears
                        drawOval(
                            color = EarSkinColor,
                            topLeft = Offset(cx - u * 0.375f, cy - u * 0.13f),
                            size = Size(u * 0.11f, u * 0.17f)
                        )
                        drawOval(
                            color = EarSkinColor,
                            topLeft = Offset(cx + u * 0.265f, cy - u * 0.13f),
                            size = Size(u * 0.11f, u * 0.17f)
                        )

                        // Sculpted warm-toned head
                        drawPath(path = headPath, brush = faceBrush)

                        // Modern swept hair silhouette + aurora rim sheen
                        drawPath(path = hairPath, brush = hairBrush)
                        drawPath(path = hairSheenPath, color = HairSheenColor, style = hairSheenStroke)

                        // Sleek minimalist obsidian shades / visor + mint-teal lens glints
                        val armStroke = (u * 0.032f).coerceAtLeast(1f)
                        drawLine(
                            color = LensFillColor,
                            start = Offset(cx - u * 0.325f, cy - u * 0.092f),
                            end = Offset(cx - u * 0.265f, cy - u * 0.092f),
                            strokeWidth = armStroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = LensFillColor,
                            start = Offset(cx + u * 0.265f, cy - u * 0.092f),
                            end = Offset(cx + u * 0.325f, cy - u * 0.092f),
                            strokeWidth = armStroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = LensFillColor,
                            start = Offset(cx - u * 0.045f, cy - u * 0.092f),
                            end = Offset(cx + u * 0.045f, cy - u * 0.092f),
                            strokeWidth = armStroke,
                            cap = StrokeCap.Round
                        )

                        drawRoundRect(
                            color = LensFillColor,
                            topLeft = leftLensTopLeft,
                            size = lensSize,
                            cornerRadius = lensRadius
                        )
                        drawRoundRect(
                            color = LensRimColor,
                            topLeft = leftLensTopLeft,
                            size = lensSize,
                            cornerRadius = lensRadius,
                            style = lensRimStroke
                        )
                        drawRoundRect(
                            color = LensFillColor,
                            topLeft = rightLensTopLeft,
                            size = lensSize,
                            cornerRadius = lensRadius
                        )
                        drawRoundRect(
                            color = LensRimColor,
                            topLeft = rightLensTopLeft,
                            size = lensSize,
                            cornerRadius = lensRadius,
                            style = lensRimStroke
                        )

                        val primaryGlintW = (u * 0.028f).coerceAtLeast(1f)
                        val secondaryGlintW = (u * 0.016f).coerceAtLeast(0.7f)
                        // Left lens reflections
                        drawLine(
                            color = LensGlintPrimary,
                            start = Offset(cx - u * 0.22f, cy - u * 0.045f),
                            end = Offset(cx - u * 0.14f, cy - u * 0.115f),
                            strokeWidth = primaryGlintW,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = LensGlintSecondary,
                            start = Offset(cx - u * 0.14f, cy - u * 0.038f),
                            end = Offset(cx - u * 0.092f, cy - u * 0.082f),
                            strokeWidth = secondaryGlintW,
                            cap = StrokeCap.Round
                        )
                        // Right lens reflections
                        drawLine(
                            color = LensGlintPrimary,
                            start = Offset(cx + u * 0.09f, cy - u * 0.045f),
                            end = Offset(cx + u * 0.17f, cy - u * 0.115f),
                            strokeWidth = primaryGlintW,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = LensGlintSecondary,
                            start = Offset(cx + u * 0.17f, cy - u * 0.038f),
                            end = Offset(cx + u * 0.218f, cy - u * 0.082f),
                            strokeWidth = secondaryGlintW,
                            cap = StrokeCap.Round
                        )

                        // Confident minimalist smile
                        drawPath(path = smilePath, color = SmileColor, style = smileStroke)

                        // Delicate inner glass rim polish
                        drawCircle(
                            color = InnerGlassRimColor,
                            radius = u - innerGlassStroke.width * 0.5f,
                            center = Offset(cx, cy),
                            style = innerGlassStroke
                        )
                    }

                    // 3. Optional glowing emerald online status jewel with crisp white halo
                    if (showOnlineDot) {
                        drawCircle(brush = onlineGlowBrush, radius = dotGlowRadius, center = dotCenter)
                        drawCircle(color = Color.White, radius = dotHaloRadius, center = dotCenter)
                        drawCircle(color = TransitColors.Origin, radius = dotRadius, center = dotCenter)
                        drawCircle(
                            color = OnlineDotSpecColor,
                            radius = dotRadius * 0.32f,
                            center = Offset(
                                dotCenter.x - dotRadius * 0.28f,
                                dotCenter.y - dotRadius * 0.28f
                            )
                        )
                    }
                }
            }
    )
}
