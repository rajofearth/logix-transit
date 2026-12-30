package com.logix.transit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.ui.theme.TransitColors

// Hoisted brand palette constants (zero per-frame allocations)
private val SmartBusTeal = Color(0xFF0F766E)
private val SmartBusMint = Color(0xFF2DD4BF)
private val BrandObsidian = Color(0xFF0B1120)
private val OlaElectricLime = Color(0xFFD9F93D)
private val RapidoYellow = Color(0xFFFACC15)
private val UberBlack = Color(0xFF000000)
private val WalkSlate = Color(0xFFEEF2F6)
private val FlightMidnight = Color(0xFF0F172A)
private val FlightMint = Color(0xFF2DD4BF)
private val OwnVehicleSlate = Color(0xFF0F172A)

private const val SquircleRadiusRatio = 0.28f

enum class TransitProvider {
    AUTO,
    SMART_CITY_BUS,
    OLA_AUTO,
    RAPIDO,
    UBER,
    WALK,
    FLIGHT_IXU,
    OWN_VEHICLE
}

/**
 * Crisp, zero-allocation geometric vector brand mark that stays sharp from
 * 16.dp mini price badges up to 44.dp ride cards.
 */
@Composable
fun ProviderLogoBadge(
    provider: TransitProvider,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val s = this.size.minDimension
                val cx = this.size.width * 0.5f
                val cy = this.size.height * 0.5f
                val ox = cx - s * 0.5f
                val oy = cy - s * 0.5f
                val badgeOrigin = Offset(ox, oy)
                val badgeSize = Size(s, s)
                val squircleRadius = CornerRadius(s * SquircleRadiusRatio, s * SquircleRadiusRatio)

                when (provider) {
                    TransitProvider.SMART_CITY_BUS -> {
                        val wheelRadius = CornerRadius(s * 0.045f, s * 0.045f)
                        val wheelSize = Size(s * 0.13f, s * 0.14f)
                        val leftWheelTopLeft = Offset(ox + s * 0.26f, oy + s * 0.68f)
                        val rightWheelTopLeft = Offset(ox + s * 0.61f, oy + s * 0.68f)

                        val bodyTopLeft = Offset(ox + s * 0.21f, oy + s * 0.18f)
                        val bodySize = Size(s * 0.58f, s * 0.56f)
                        val bodyRadius = CornerRadius(s * 0.12f, s * 0.12f)

                        val windshieldTopLeft = Offset(ox + s * 0.275f, oy + s * 0.275f)
                        val windshieldSize = Size(s * 0.45f, s * 0.245f)
                        val windshieldRadius = CornerRadius(s * 0.055f, s * 0.055f)

                        val leftHeadlight = Offset(ox + s * 0.335f, oy + s * 0.63f)
                        val rightHeadlight = Offset(ox + s * 0.665f, oy + s * 0.63f)
                        val headlightRadius = s * 0.055f

                        val grilleTopLeft = Offset(ox + s * 0.44f, oy + s * 0.612f)
                        val grilleSize = Size(s * 0.12f, s * 0.036f)
                        val grilleRadius = CornerRadius(s * 0.018f, s * 0.018f)

                        onDrawBehind {
                            drawRoundRect(
                                color = SmartBusTeal,
                                topLeft = badgeOrigin,
                                size = badgeSize,
                                cornerRadius = squircleRadius
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = leftWheelTopLeft,
                                size = wheelSize,
                                cornerRadius = wheelRadius
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = rightWheelTopLeft,
                                size = wheelSize,
                                cornerRadius = wheelRadius
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = bodyTopLeft,
                                size = bodySize,
                                cornerRadius = bodyRadius
                            )
                            drawRoundRect(
                                color = SmartBusTeal,
                                topLeft = windshieldTopLeft,
                                size = windshieldSize,
                                cornerRadius = windshieldRadius
                            )
                            drawCircle(
                                color = SmartBusMint,
                                radius = headlightRadius,
                                center = leftHeadlight
                            )
                            drawCircle(
                                color = SmartBusMint,
                                radius = headlightRadius,
                                center = rightHeadlight
                            )
                            drawRoundRect(
                                color = SmartBusTeal,
                                topLeft = grilleTopLeft,
                                size = grilleSize,
                                cornerRadius = grilleRadius
                            )
                        }
                    }

                    TransitProvider.OLA_AUTO -> {
                        val center = Offset(cx, cy)
                        val outerRingRadius = s * 0.34f
                        val innerCoreRadius = s * 0.165f

                        onDrawBehind {
                            drawRoundRect(
                                color = BrandObsidian,
                                topLeft = badgeOrigin,
                                size = badgeSize,
                                cornerRadius = squircleRadius
                            )
                            drawCircle(
                                color = OlaElectricLime,
                                radius = outerRingRadius,
                                center = center
                            )
                            drawCircle(
                                color = BrandObsidian,
                                radius = innerCoreRadius,
                                center = center
                            )
                        }
                    }

                    TransitProvider.RAPIDO -> {
                        val chevronPath = Path().apply {
                            // Leading forward-leaning speed chevron
                            moveTo(ox + s * 0.43f, oy + s * 0.20f)
                            lineTo(ox + s * 0.61f, oy + s * 0.20f)
                            lineTo(ox + s * 0.82f, oy + s * 0.50f)
                            lineTo(ox + s * 0.53f, oy + s * 0.80f)
                            lineTo(ox + s * 0.35f, oy + s * 0.80f)
                            lineTo(ox + s * 0.64f, oy + s * 0.50f)
                            close()

                            // Trailing kinetic speed chevron
                            moveTo(ox + s * 0.22f, oy + s * 0.29f)
                            lineTo(ox + s * 0.37f, oy + s * 0.29f)
                            lineTo(ox + s * 0.52f, oy + s * 0.50f)
                            lineTo(ox + s * 0.32f, oy + s * 0.71f)
                            lineTo(ox + s * 0.17f, oy + s * 0.71f)
                            lineTo(ox + s * 0.37f, oy + s * 0.50f)
                            close()
                        }

                        onDrawBehind {
                            drawRoundRect(
                                color = RapidoYellow,
                                topLeft = badgeOrigin,
                                size = badgeSize,
                                cornerRadius = squircleRadius
                            )
                            drawPath(
                                path = chevronPath,
                                color = BrandObsidian
                            )
                        }
                    }

                    TransitProvider.UBER -> {
                        val leftX = ox + s * 0.305f
                        val rightX = ox + s * 0.695f
                        val topY = oy + s * 0.21f
                        val arcCenterY = oy + s * 0.53f
                        val arcRadius = (rightX - leftX) * 0.5f
                        val arcRect = Rect(
                            left = leftX,
                            top = arcCenterY - arcRadius,
                            right = rightX,
                            bottom = arcCenterY + arcRadius
                        )
                        val uPath = Path().apply {
                            moveTo(leftX, topY)
                            lineTo(leftX, arcCenterY)
                            arcTo(
                                rect = arcRect,
                                startAngleDegrees = 180f,
                                sweepAngleDegrees = -180f,
                                forceMoveTo = false
                            )
                            lineTo(rightX, topY)
                        }
                        val uStroke = Stroke(
                            width = s * 0.135f,
                            cap = StrokeCap.Butt,
                            join = StrokeJoin.Miter
                        )

                        onDrawBehind {
                            drawRoundRect(
                                color = UberBlack,
                                topLeft = badgeOrigin,
                                size = badgeSize,
                                cornerRadius = squircleRadius
                            )
                            drawPath(
                                path = uPath,
                                color = Color.White,
                                style = uStroke
                            )
                        }
                    }

                    TransitProvider.WALK -> {
                        val center = Offset(cx, cy)
                        val radius = s * 0.5f

                        onDrawBehind {
                            drawCircle(
                                color = WalkSlate,
                                radius = radius,
                                center = center
                            )
                        }
                    }

                    TransitProvider.FLIGHT_IXU -> {
                        onDrawBehind {
                            drawRoundRect(
                                color = FlightMidnight,
                                topLeft = badgeOrigin,
                                size = badgeSize,
                                cornerRadius = squircleRadius
                            )
                        }
                    }

                    TransitProvider.AUTO, TransitProvider.OWN_VEHICLE -> {
                        onDrawBehind {
                            drawRoundRect(
                                color = OwnVehicleSlate,
                                topLeft = badgeOrigin,
                                size = badgeSize,
                                cornerRadius = squircleRadius
                            )
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        when (provider) {
            TransitProvider.AUTO -> Icon(
                imageVector = TransitIcons.Auto,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.72f)
            )
            TransitProvider.WALK -> Icon(
                imageVector = TransitIcons.Walk,
                contentDescription = null,
                tint = BrandObsidian,
                modifier = Modifier.size(size * 0.62f)
            )

            TransitProvider.FLIGHT_IXU -> Icon(
                imageVector = TransitIcons.Flight,
                contentDescription = null,
                tint = FlightMint,
                modifier = Modifier.size(size * 0.62f)
            )

            TransitProvider.OWN_VEHICLE -> Icon(
                imageVector = TransitIcons.Car,
                contentDescription = null,
                tint = TransitColors.OlaLime,
                modifier = Modifier.size(size * 0.62f)
            )

            else -> Unit
        }
    }
}

/**
 * Compact price readout paired with the transport provider's brand badge (plus an optional
 * secondary badge for multimodal bus and auto combinations).
 */
@Composable
fun PriceWithProviderBadge(
    priceText: String,
    provider: TransitProvider,
    secondaryProvider: TransitProvider? = null,
    fontSize: TextUnit = 18.sp,
    color: Color = TransitColors.Obsidian,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (secondaryProvider != null && secondaryProvider != provider) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ProviderLogoBadge(provider = provider, size = 18.dp)
                ProviderLogoBadge(provider = secondaryProvider, size = 16.dp)
            }
        } else {
            ProviderLogoBadge(provider = provider, size = 18.dp)
        }
        Text(
            text = priceText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
                letterSpacing = (-0.4).sp,
                lineHeight = if (fontSize.isSp) (fontSize.value * 1.2f).sp else TextUnit.Unspecified
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun primaryProviderFor(journey: Journey): TransitProvider {
    val hasBus = journey.legs.any { it is JourneyLeg.BusLeg }
    return when {
        journey.id == "own_vehicle" -> TransitProvider.OWN_VEHICLE
        !hasBus && journey.legs.any { it is JourneyLeg.AutoLeg } -> TransitProvider.AUTO
        hasBus -> TransitProvider.SMART_CITY_BUS
        else -> TransitProvider.WALK
    }
}

fun secondaryProviderFor(journey: Journey): TransitProvider? {
    val hasBus = journey.legs.any { it is JourneyLeg.BusLeg }
    val hasAuto = journey.legs.any { it is JourneyLeg.AutoLeg }
    return if (hasBus && hasAuto) TransitProvider.AUTO else null
}
