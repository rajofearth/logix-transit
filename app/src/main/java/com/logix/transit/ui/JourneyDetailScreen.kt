package com.logix.transit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logix.transit.data.BookingHandoffs
import com.logix.transit.data.BookingPartner
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.CertaintyLevel
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.Place
import com.logix.transit.domain.RideQuoteOption
import com.logix.transit.domain.TransitDataset
import com.logix.transit.domain.formatMinutesOfDay
import com.logix.transit.speech.SpeechController
import com.logix.transit.ui.theme.TransitColors

internal fun fareLabel(j: Journey, s: Strings): String {
    val amount = if (j.fareMinInr == j.fareMaxInr) "₹${j.fareMinInr}" else "₹${j.fareMinInr}–${j.fareMaxInr}"
    val tag = when {
        j.usesAutoEstimate -> s.autoEstFare
        j.fareCertainty == CertaintyLevel.OFFICIAL_BAND_ESTIMATE -> s.officialSlab
        j.hasEstimatedFare -> s.est
        else -> ""
    }
    return if (tag.isEmpty()) amount else "$amount ($tag)"
}

private fun localized(en: String, mrText: String, mr: Boolean): String =
    if (mr) mrText.ifBlank { en } else en

private fun compactFare(j: Journey): String =
    if (j.fareMinInr == j.fareMaxInr) "₹${j.fareMinInr}" else "₹${j.fareMinInr}–${j.fareMaxInr}"

private fun destinationName(journey: Journey, mr: Boolean): String =
    when (val last = journey.legs.lastOrNull()) {
        is JourneyLeg.WalkLeg -> localized(last.toNameEn, last.toNameMr, mr)
        is JourneyLeg.BusLeg -> localized(last.alightStopNameEn, last.alightStopNameMr, mr)
        is JourneyLeg.AutoLeg -> localized(last.toNameEn, last.toNameMr, mr)
        null -> ""
    }

private fun formatAutoDistance(meters: Int, s: Strings, mr: Boolean): String =
    if (meters >= 1000) {
        (if (mr) "%.1f किमी" else "%.1f km").format(meters / 1000.0)
    } else {
        s.meters(meters)
    }

@Composable
fun JourneyDetailScreen(
    journey: Journey,
    dataset: TransitDataset?,
    language: AppLanguage,
    speechController: SpeechController,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    partySize: Int = 1,
    originPlace: Place? = null,
    destPlace: Place? = null,
    rideComparisons: List<RideQuoteOption> = emptyList()
) {
    val s = remember(language) { Strings(language) }
    val speech by speechController.state.collectAsState()
    val mr = language == AppLanguage.MR
    val speaking = speech.isSpeaking
    val speechButtonColor by animateColorAsState(
        targetValue = if (speaking) TransitColors.Dest else TransitColors.Teal,
        animationSpec = tween(durationMillis = 180),
        label = "speech_button_color"
    )
    val partners = remember(journey.id, originPlace?.id, destPlace?.id) {
        BookingHandoffs.forJourney(journey, originPlace, destPlace)
    }
    val effectivePartySize = maxOf(partySize, journey.partySize)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TransitColors.Card)
    ) {
        // Compact sticky header
        Surface(color = TransitColors.Card) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = s.back,
                            tint = TransitColors.Ink
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val groupTag = if (effectivePartySize > 1) " · ×$effectivePartySize" else ""
                        Text(
                            text = "${s.minutes(journey.totalDurationMinutes)} · ${compactFare(journey)}$groupTag",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TransitColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatMinutesOfDay(journey.departMinutes)} → ${formatMinutesOfDay(journey.arriveMinutes)} · " +
                                "${s.transferCount(journey.transfers)} · ${s.meters(journey.totalWalkMeters)} ${s.walkWord}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TransitColors.Muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            if (speaking) speechController.stopSpeaking()
                            else speechController.speakJourney(journey, language)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = speechButtonColor,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription = if (speaking) s.stopReading else s.readAloud
                            }
                    ) {
                        Icon(
                            imageVector = if (speaking) TransitIcons.Stop else TransitIcons.Volume,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (speaking) s.stop else s.readAloud,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            maxLines = 1
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = TransitColors.Border)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                GroupTravelSummary(journey, mr)
                RouteContextSummary(journey, mr, showSources = true)
                Spacer(Modifier.height(12.dp))
            }
            itemsIndexed(journey.legs) { index, leg ->
                when (leg) {
                    is JourneyLeg.WalkLeg -> WalkTimelineRow(leg = leg, s = s, mr = mr)
                    is JourneyLeg.BusLeg -> BusTimelineRow(
                        leg = leg,
                        s = s,
                        mr = mr,
                        hasNext = index < journey.legs.lastIndex
                    )
                    is JourneyLeg.AutoLeg -> AutoTimelineRow(leg = leg, s = s, mr = mr)
                }
            }

            if (journey.legs.isNotEmpty()) {
                item(key = "arrival_node") {
                    ArrivalTimelineRow(
                        arriveMinutes = journey.arriveMinutes,
                        destination = destinationName(journey, mr),
                        previousLeg = journey.legs.last()
                    )
                }
            }

            if (rideComparisons.isNotEmpty()) {
                item(key = "ride_comparisons") {
                    Spacer(Modifier.height(20.dp))
                    RideComparisonStrip(rideComparisons = rideComparisons, mr = mr)
                }
            }

            if (partners.isNotEmpty()) {
                item(key = "booking_handoffs") {
                    Spacer(Modifier.height(if (rideComparisons.isNotEmpty()) 16.dp else 20.dp))
                    BookingHandoffsStrip(partners = partners, mr = mr)
                }
            }

            item(key = "trust_footer") {
                Spacer(Modifier.height(16.dp))
                TrustFooterCard(journey = journey, dataset = dataset, s = s, mr = mr)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun TimeColumn(timeMinutes: Int) {
    Column(
        modifier = Modifier
            .width(58.dp)
            .fillMaxHeight()
            .padding(end = 4.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = formatMinutesOfDay(timeMinutes),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                fontFeatureSettings = "tnum"
            ),
            color = TransitColors.Ink,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun WalkTimelineRow(leg: JourneyLeg.WalkLeg, s: Strings, mr: Boolean) {
    val from = localized(leg.fromNameEn, leg.fromNameMr, mr)
    val to = localized(leg.toNameEn, leg.toNameMr, mr)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        TimeColumn(leg.departMinutes)

        Canvas(
            modifier = Modifier
                .width(26.dp)
                .fillMaxHeight()
                .clearAndSetSemantics {}
        ) {
            val cx = size.width / 2f
            val topY = 9.dp.toPx()
            drawLine(
                color = TransitColors.Walk,
                start = Offset(cx, topY),
                end = Offset(cx, size.height),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
            )
            drawCircle(
                color = Color.White,
                radius = 5.5.dp.toPx(),
                center = Offset(cx, topY)
            )
            drawCircle(
                color = TransitColors.Walk,
                radius = 4.dp.toPx(),
                center = Offset(cx, topY)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = TransitIcons.Walk,
                    contentDescription = null,
                    tint = TransitColors.Walk,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${s.walk} ${s.minutes(leg.durationMinutes)} (${s.meters(leg.distanceMeters)})",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TransitColors.Ink
                )
            }
            Text(
                text = "$from → $to",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = TransitColors.Muted
            )
        }
    }
}

@Composable
private fun BusTimelineRow(
    leg: JourneyLeg.BusLeg,
    s: Strings,
    mr: Boolean,
    hasNext: Boolean
) {
    var expanded by remember(leg.routeId, leg.boardStopId) { mutableStateOf(false) }
    val stops = if (mr && leg.intermediateStopNamesMr.isNotEmpty()) leg.intermediateStopNamesMr else leg.intermediateStopNamesEn
    val boardName = localized(leg.boardStopNameEn, leg.boardStopNameMr, mr)
    val alightName = localized(leg.alightStopNameEn, leg.alightStopNameMr, mr)
    val headsign = localized(leg.headsignEn, leg.headsignMr, mr)
    val fareTag = when (leg.fareCertainty) {
        CertaintyLevel.OFFICIAL_BAND_ESTIMATE -> " (${s.officialSlab})"
        CertaintyLevel.VERIFIED -> ""
        else -> " (${s.est})"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        TimeColumn(leg.departMinutes)

        Canvas(
            modifier = Modifier
                .width(26.dp)
                .fillMaxHeight()
                .clearAndSetSemantics {}
        ) {
            val cx = size.width / 2f
            val topY = 10.dp.toPx()
            val alightY = (size.height - 34.dp.toPx()).coerceAtLeast(topY + 16.dp.toPx())

            // Subtle connector below alight ring into next leg or final arrival node
            drawLine(
                color = if (hasNext) TransitColors.BorderStrong else TransitColors.Teal,
                start = Offset(cx, alightY),
                end = Offset(cx, size.height),
                strokeWidth = if (hasNext) 2.dp.toPx() else 5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = if (hasNext) PathEffect.dashPathEffect(floatArrayOf(6f, 8f)) else null
            )

            // Solid teal transit spine between board and alight
            drawLine(
                color = TransitColors.Teal,
                start = Offset(cx, topY),
                end = Offset(cx, alightY),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Top boarding node: 12.dp white circle with 3.dp teal ring
            drawCircle(
                color = Color.White,
                radius = 6.dp.toPx(),
                center = Offset(cx, topY)
            )
            drawCircle(
                color = TransitColors.Teal,
                radius = 6.dp.toPx(),
                center = Offset(cx, topY),
                style = Stroke(width = 3.dp.toPx())
            )

            // Bottom alight node: 10.dp white circle with teal ring
            drawCircle(
                color = Color.White,
                radius = 5.dp.toPx(),
                center = Offset(cx, alightY)
            )
            drawCircle(
                color = TransitColors.Teal,
                radius = 5.dp.toPx(),
                center = Offset(cx, alightY),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = boardName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TransitColors.Ink
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = TransitColors.Teal
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = TransitIcons.Bus,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = s.busLabel(leg.routeNumber),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = "${s.toward} $headsign",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = TransitColors.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "${s.wait} ${leg.waitMinMinutes}–${leg.waitMaxMinutes} ${s.min} · ₹${leg.fareInr}$fareTag",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = TransitColors.Muted
            )

            if (stops.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${stops.size} ${s.intermediateStops} · ${if (expanded) s.hideStops else s.showStops}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TransitColors.Teal
                    )
                    ChevronGlyph(expanded = expanded, color = TransitColors.Teal)
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
                    exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(140))
                ) {
                    Column(
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        stops.forEach { stopName ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clearAndSetSemantics {}
                                ) {
                                    drawCircle(color = TransitColors.Teal.copy(alpha = 0.65f))
                                }
                                Text(
                                    text = stopName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = TransitColors.Muted
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = s.stopsCount(leg.stopCount),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TransitColors.Subtle
                )
            }

            Text(
                text = "${s.getOffAt} · $alightName · ${formatMinutesOfDay(leg.arriveMinutes)}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = TransitColors.Ink
            )

            Text(
                text = "${s.source}: ${leg.source} · ${if (mr) "स्रोत तपासला" else "Source checked"} ${leg.verifiedDate}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = "tnum"
                ),
                color = TransitColors.Subtle
            )
        }
    }
}

@Composable
private fun ChevronGlyph(expanded: Boolean, color: Color) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "chevron_rotation"
    )
    Canvas(
        modifier = Modifier
            .size(12.dp)
            .rotate(rotation)
            .clearAndSetSemantics {}
    ) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.68f)
            lineTo(w * 0.82f, h * 0.36f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun AutoTimelineRow(leg: JourneyLeg.AutoLeg, s: Strings, mr: Boolean) {
    val from = localized(leg.fromNameEn, leg.fromNameMr, mr)
    val to = localized(leg.toNameEn, leg.toNameMr, mr)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        TimeColumn(leg.departMinutes)

        Canvas(
            modifier = Modifier
                .width(26.dp)
                .fillMaxHeight()
                .clearAndSetSemantics {}
        ) {
            val cx = size.width / 2f
            val topY = 9.dp.toPx()
            drawLine(
                color = TransitColors.Auto,
                start = Offset(cx, topY),
                end = Offset(cx, size.height),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
            drawCircle(
                color = Color.White,
                radius = 5.5.dp.toPx(),
                center = Offset(cx, topY)
            )
            drawCircle(
                color = TransitColors.Auto,
                radius = 5.5.dp.toPx(),
                center = Offset(cx, topY),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = TransitIcons.Auto,
                    contentDescription = null,
                    tint = TransitColors.Auto,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${s.autoEst} · ${s.minutes(leg.durationMinutes)} · ${formatAutoDistance(leg.distanceMeters, s, mr)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TransitColors.Ink
                )
            }
            Text(
                text = "$from → $to",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = TransitColors.Muted
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = TransitColors.AutoTint
            ) {
                Text(
                    text = "₹${leg.estimatedFareMinInr}–${leg.estimatedFareMaxInr} ${s.est}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TransitColors.WarnInk,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = s.autoWarning,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = TransitColors.WarnInk
            )
        }
    }
}

@Composable
private fun ArrivalTimelineRow(
    arriveMinutes: Int,
    destination: String,
    previousLeg: JourneyLeg
) {
    val stubColor = when (previousLeg) {
        is JourneyLeg.BusLeg -> TransitColors.Teal
        is JourneyLeg.WalkLeg -> TransitColors.Walk
        is JourneyLeg.AutoLeg -> TransitColors.Auto
    }
    val stubWidth = when (previousLeg) {
        is JourneyLeg.BusLeg -> 5.dp
        is JourneyLeg.WalkLeg -> 3.dp
        is JourneyLeg.AutoLeg -> 3.5.dp
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        TimeColumn(arriveMinutes)

        Canvas(
            modifier = Modifier
                .width(26.dp)
                .fillMaxHeight()
                .clearAndSetSemantics {}
        ) {
            val cx = size.width / 2f
            val dotY = 10.dp.toPx()
            drawLine(
                color = stubColor,
                start = Offset(cx, 0f),
                end = Offset(cx, dotY),
                strokeWidth = stubWidth.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = TransitColors.Ink,
                radius = 6.dp.toPx(),
                center = Offset(cx, dotY)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, bottom = 4.dp)
        ) {
            Text(
                text = destination,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TransitColors.Ink
            )
        }
    }
}

@Composable
private fun RideComparisonStrip(
    rideComparisons: List<RideQuoteOption>,
    mr: Boolean
) {
    val context = LocalContext.current
    val itemsToShow = remember(rideComparisons) {
        rideComparisons.filter { it.id != "smart_city_bus" }.ifEmpty { rideComparisons }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (mr) "राईड आणि इंधन तुलना" else "Compare rides & own vehicle",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TransitColors.Ink
            )
            Text(
                text = if (mr) "अंदाजे दर" else "Est. fares",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = TransitColors.Subtle
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(itemsToShow, key = { it.id }) { quote ->
                val rawName = localized(quote.providerNameEn, quote.providerNameMr, mr)
                val shortName = rawName
                    .replace(" (Est.)", "")
                    .replace(" (अंदाजे)", "")
                val fareText = if (quote.minFareInr == quote.maxFareInr) {
                    "₹${quote.minFareInr}"
                } else {
                    "₹${quote.minFareInr}–${quote.maxFareInr}"
                }
                val canLaunch = !quote.packageName.isNullOrBlank() || !quote.webUrl.isNullOrBlank()
                val dotColor = remember(quote.accentHex) { Color(quote.accentHex) }

                Surface(
                    onClick = {
                        if (canLaunch) {
                            BookingHandoffs.launchRideDeepLink(
                                context = context,
                                packageName = quote.packageName,
                                deepLinkUri = quote.deepLinkUri,
                                fallbackWebUrl = quote.webUrl
                            )
                        }
                    },
                    enabled = canLaunch,
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF5F6F8),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Column(
                            modifier = Modifier.widthIn(max = 156.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = shortName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TransitColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$fareText · ~${quote.etaMinutes} ${if (mr) "मि." else "min"}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TransitColors.TealDark,
                                maxLines = 1
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (canLaunch) TransitColors.Ink else TransitColors.Card
                        ) {
                            Text(
                                text = if (canLaunch) {
                                    if (mr) "उघडा →" else "Open →"
                                } else {
                                    if (mr) "स्वतःचे" else "Own"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (canLaunch) Color.White else TransitColors.Muted,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingHandoffsStrip(
    partners: List<BookingPartner>,
    mr: Boolean
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (mr) "पुढे सुरू ठेवा" else "Continue in apps",
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            color = TransitColors.Ink
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(partners, key = { it.id }) { partner ->
                val installed = remember(partner.packageName) {
                    BookingHandoffs.isInstalled(context, partner.packageName)
                }
                val name = localized(partner.nameEn, partner.nameMr, mr)
                val subtitle = localized(partner.subtitleEn, partner.subtitleMr, mr)
                val actionLabel = if (installed) {
                    if (mr) "अॅप उघडा" else "Open app"
                } else {
                    if (mr) "उघडा" else "Open"
                }

                Surface(
                    onClick = { BookingHandoffs.launch(context, partner) },
                    shape = RoundedCornerShape(12.dp),
                    color = TransitColors.Card,
                    border = BorderStroke(1.dp, TransitColors.Border),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(partner.accentHex))
                        )
                        Column(
                            modifier = Modifier.widthIn(max = 176.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TransitColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = TransitColors.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (installed) TransitColors.TealTint else TransitColors.SurfaceSubtle
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (installed) TransitColors.TealDark else TransitColors.Muted,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrustFooterCard(
    journey: Journey,
    dataset: TransitDataset?,
    s: Strings,
    mr: Boolean
) {
    var trustExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.Card,
        border = BorderStroke(1.dp, TransitColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { trustExpanded = !trustExpanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (trustExpanded) {
                        s.trustTitle
                    } else if (mr) {
                        "अंदाज आणि स्रोत · तपशीलासाठी टॅप करा"
                    } else {
                        "Estimates & sources · Tap for details"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = if (trustExpanded) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (trustExpanded) TransitColors.Ink else TransitColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                ChevronGlyph(expanded = trustExpanded, color = TransitColors.Muted)
            }

            AnimatedVisibility(
                visible = trustExpanded,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(140))
            ) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.padding(bottom = 5.dp),
                        thickness = 1.dp,
                        color = TransitColors.Border.copy(alpha = 0.7f)
                    )
                    Text(
                        text = if (mr) journey.accessibilityNoteMr else journey.accessibilityNoteEn,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = TransitColors.Ink
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 3.dp),
                        thickness = 1.dp,
                        color = TransitColors.Border.copy(alpha = 0.7f)
                    )
                    dataset?.let {
                        Text(
                            text = "${s.datasetDate}: ${it.generatedDate} (v${it.datasetVersion})",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TransitColors.Muted
                        )
                    }
                    Text(
                        text = "${if (mr) "सर्वात जुनी स्रोत तारीख" else "Oldest source date"}: ${journey.oldestVerifiedDate}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TransitColors.Muted
                    )
                    Text(
                        text = "${s.source}: ${journey.dataSourcesSummary}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = TransitColors.Muted
                    )
                    Text(
                        text = s.trustOsm,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = TransitColors.Muted
                    )
                    Text(
                        text = s.trustNoLive,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = TransitColors.Muted
                    )
                    Text(
                        text = "${s.helpline}: ${s.helplineNumber}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TransitColors.Teal,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}
