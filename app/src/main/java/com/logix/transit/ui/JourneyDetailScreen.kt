package com.logix.transit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.CertaintyLevel
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.Place
import com.logix.transit.domain.TransitDataset
import com.logix.transit.domain.formatMinutesOfDay
import com.logix.transit.speech.SpeechController
import com.logix.transit.ui.theme.TransitColors

// Hoisted shapes, borders, path effects, and motion specs for zero per-item/per-frame allocations
private val PillShape = RoundedCornerShape(999.dp)
private val ActionButtonShape = RoundedCornerShape(14.dp)
private val SoftSectionShape = RoundedCornerShape(12.dp)
private val ExpanderShape = RoundedCornerShape(10.dp)
private val CompactBadgeShape = RoundedCornerShape(6.dp)

private val HairlineColor = TransitColors.Border
private val SubtlePillBorder = BorderStroke(1.dp, TransitColors.Border)
private val TealPillBorder = BorderStroke(1.dp, TransitColors.Teal)
private val ObsidianPillBorder = BorderStroke(1.dp, TransitColors.Obsidian)
private val AutoBadgeBorder = BorderStroke(0.75.dp, TransitColors.Teal.copy(alpha = 0.22f))
private val RailBadgeBorder = BorderStroke(2.dp, TransitColors.Card)

private val LegDashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 9f))
private val TransferDashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
private val StopDotColor = TransitColors.Teal.copy(alpha = 0.65f)
private val WalkLineColor = TransitColors.Obsidian.copy(alpha = 0.5f)
private val TransferLineColor = TransitColors.Subtle.copy(alpha = 0.45f)

private val StopsEnterTransition = expandVertically(
    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
) + fadeIn(
    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
)

private val StopsExitTransition = shrinkVertically(
    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
) + fadeOut(
    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
)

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

private fun fareCertaintyTag(j: Journey, s: Strings): String = when {
    j.usesAutoEstimate -> s.autoEstFare
    j.fareCertainty == CertaintyLevel.OFFICIAL_BAND_ESTIMATE -> s.officialSlab
    j.hasEstimatedFare -> s.est
    else -> ""
}

private fun localized(en: String, mrText: String, mr: Boolean): String =
    if (mr) mrText.ifBlank { en } else en

private fun compactFare(j: Journey): String =
    if (j.fareMinInr == j.fareMaxInr) "₹${j.fareMinInr}" else "₹${j.fareMinInr}–${j.fareMaxInr}"

private fun originName(journey: Journey, mr: Boolean): String =
    when (val first = journey.legs.firstOrNull()) {
        is JourneyLeg.WalkLeg -> localized(first.fromNameEn, first.fromNameMr, mr)
        is JourneyLeg.BusLeg -> localized(first.boardStopNameEn, first.boardStopNameMr, mr)
        is JourneyLeg.AutoLeg -> localized(first.fromNameEn, first.fromNameMr, mr)
        null -> ""
    }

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

private fun legLineColor(leg: JourneyLeg): Color = when (leg) {
    is JourneyLeg.BusLeg -> TransitColors.Teal
    is JourneyLeg.WalkLeg -> WalkLineColor
    is JourneyLeg.AutoLeg -> TransitColors.TealDark
}

private fun legLineStrokeWidth(leg: JourneyLeg): Dp = when (leg) {
    is JourneyLeg.BusLeg -> 4.dp
    is JourneyLeg.WalkLeg -> 3.dp
    is JourneyLeg.AutoLeg -> 3.5.dp
}

private fun legUsesDashedLine(leg: JourneyLeg): Boolean = when (leg) {
    is JourneyLeg.BusLeg -> false
    is JourneyLeg.WalkLeg -> true
    is JourneyLeg.AutoLeg -> true
}

private fun legItemKey(index: Int, leg: JourneyLeg): String = when (leg) {
    is JourneyLeg.WalkLeg -> "walk_${index}_${leg.departMinutes}_${leg.distanceMeters}"
    is JourneyLeg.BusLeg -> "bus_${index}_${leg.routeId}_${leg.boardStopId}_${leg.departMinutes}"
    is JourneyLeg.AutoLeg -> "auto_${index}_${leg.departMinutes}_${leg.distanceMeters}"
}

private fun legContentType(leg: JourneyLeg): String = when (leg) {
    is JourneyLeg.WalkLeg -> "walk_leg"
    is JourneyLeg.BusLeg -> "bus_leg"
    is JourneyLeg.AutoLeg -> "auto_leg"
}

@Composable
fun JourneyDetailScreen(
    journey: Journey,
    dataset: TransitDataset?,
    language: AppLanguage,
    speechController: SpeechController,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    originPlace: Place? = null,
    destinationPlace: Place? = null,
    onOpenOla: (() -> Unit)? = null,
    onOpenUber: (() -> Unit)? = null,
    onOpenRapido: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onOpenMaps: (() -> Unit)? = null,
    onOpenFlights: (() -> Unit)? = null
) {
    val s = remember(language) { Strings(language) }
    val speech by speechController.state.collectAsState()
    val mr = language == AppLanguage.MR
    val speaking = speech.isSpeaking

    val originDisplay = remember(originPlace, journey, language) {
        originPlace?.displayName(language)?.takeIf { it.isNotBlank() }
            ?: originName(journey, mr)
    }
    val destinationDisplay = remember(destinationPlace, journey, language) {
        destinationPlace?.displayName(language)?.takeIf { it.isNotBlank() }
            ?: destinationName(journey, mr)
    }
    val arrivalDestination = remember(journey, mr, destinationDisplay) {
        destinationName(journey, mr).ifBlank { destinationDisplay }
    }

    val isAirportTrip = destinationPlace?.id == "place_airport"
    val hasAutoLeg = remember(journey) {
        journey.usesAutoEstimate || journey.legs.any { it is JourneyLeg.AutoLeg }
    }
    val hasRideCallbacks = onOpenOla != null || onOpenRapido != null || onOpenUber != null
    val hasFlightsAction = isAirportTrip && onOpenFlights != null
    val hasAnyExternalAction = hasRideCallbacks || hasFlightsAction

    val onToggleAudio = remember(speaking, speechController, journey, language) {
        {
            if (speaking) speechController.stopSpeaking()
            else speechController.speakJourney(journey, language)
        }
    }

    val drive = journey.legs.singleOrNull() as? JourneyLeg.AutoLeg
    if (journey.id == "own_vehicle" && drive != null) {
        LazyColumn(
            modifier = modifier.fillMaxSize().background(TransitColors.Card).navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { ActiveTripStatusPill(text = if (mr) "माझे वाहन" else "My vehicle", modifier = Modifier) }
            item {
                Text(destinationDisplay, style = MaterialTheme.typography.headlineSmall, color = TransitColors.Ink)
                Text(
                    "${formatAutoDistance(drive.distanceMeters, s, mr)} · ${s.minutes(journey.totalDurationMinutes)}",
                    style = MaterialTheme.typography.titleMedium, color = TransitColors.TealDark
                )
                Text(
                    (if (mr) "अंदाजित इंधन खर्च " else "Estimated fuel cost ") + compactFare(journey),
                    color = TransitColors.Subtle
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedButton(onClick = onToggleAudio, modifier = Modifier.weight(1f)) {
                        Text(if (speaking) s.stopReading else s.readAloud)
                    }
                    Button(onClick = { speechController.stopSpeaking(); onBack() }, modifier = Modifier.weight(1f)) {
                        Text(s.endTrip)
                    }
                }
                speech.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TransitColors.Card)
    ) {
        // Compact single-row sticky top bar (no heavy double banners)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = s.back,
                    tint = TransitColors.Ink
                )
            }
            ActiveTripStatusPill(
                text = s.activeTripBanner,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        HorizontalDivider(thickness = 1.dp, color = HairlineColor)

        // Clean scrollable Active Trip flow separated by crisp hairline dividers
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // 1. Sharp tabular Duration & Fare hierarchy + clean Read Aloud button
            item(key = "active_trip_hero", contentType = "active_trip_hero") {
                ActiveTripSummarySection(
                    journey = journey,
                    originDisplay = originDisplay,
                    destinationDisplay = destinationDisplay,
                    speaking = speaking,
                    speechError = speech.errorMessage,
                    s = s,
                    mr = mr,
                    onToggleAudio = onToggleAudio
                )
                HorizontalDivider(thickness = 1.dp, color = HairlineColor)
            }

            // 2. Compact External Booking Pills (Ola, Rapido, Uber, + Flights IXU)
            if (hasAnyExternalAction) {
                item(key = "external_redirects", contentType = "external_redirects") {
                    ExternalRedirectSection(
                        s = s,
                        emphasizeRides = hasAutoLeg && hasRideCallbacks,
                        showRideSubtitle = hasRideCallbacks,
                        onOpenOla = onOpenOla,
                        onOpenRapido = onOpenRapido,
                        onOpenUber = onOpenUber,
                        onOpenFlights = if (hasFlightsAction) onOpenFlights else null
                    )
                    HorizontalDivider(thickness = 1.dp, color = HairlineColor)
                }
            }

            // 3. Advisories, group travel notice, and Step-by-Step guide header
            item(key = "context_and_steps_header", contentType = "context_and_steps_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (journey.partySize > 1) {
                        GroupTravelSummary(journey, mr)
                    }

                    RouteContextSummary(journey, mr, showSources = true)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.stepByStepGuide,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.1.sp
                            ),
                            color = TransitColors.Ink
                        )
                        if (journey.legs.isNotEmpty()) {
                            Text(
                                text = "${journey.legs.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TransitColors.Teal
                            )
                        }
                    }
                }
            }

            // 4. Crystal-Clear Visual Step Timeline
            itemsIndexed(
                items = journey.legs,
                key = { index, leg -> legItemKey(index, leg) },
                contentType = { _, leg -> legContentType(leg) }
            ) { index, leg ->
                val previousLeg = if (index > 0) journey.legs[index - 1] else null
                val hasNext = index < journey.legs.lastIndex
                when (leg) {
                    is JourneyLeg.WalkLeg -> WalkTimelineRow(
                        leg = leg,
                        nextBus = journey.legs.getOrNull(index + 1) as? JourneyLeg.BusLeg,
                        previousLeg = previousLeg,
                        s = s,
                        mr = mr
                    )
                    is JourneyLeg.BusLeg -> BusTimelineRow(
                        leg = leg,
                        dataset = dataset,
                        previousLeg = previousLeg,
                        s = s,
                        mr = mr,
                        hasNext = hasNext
                    )
                    is JourneyLeg.AutoLeg -> AutoTimelineRow(
                        leg = leg,
                        previousLeg = previousLeg,
                        s = s,
                        mr = mr
                    )
                }
            }

            if (journey.legs.isNotEmpty()) {
                item(key = "arrival_node", contentType = "arrival_node") {
                    ArrivalTimelineRow(
                        arriveMinutes = journey.arriveMinutes,
                        destination = arrivalDestination,
                        previousLeg = journey.legs.last()
                    )
                }
            }

            // 5. Honest Data Trust & Accessibility Footer
            item(key = "trust_footer", contentType = "trust_footer") {
                HorizontalDivider(
                    modifier = Modifier.padding(top = 14.dp),
                    thickness = 1.dp,
                    color = HairlineColor
                )
                TrustFooterSection(journey = journey, dataset = dataset, s = s, mr = mr)
            }
        }

        // Clean sticky bottom End Trip button
        HorizontalDivider(thickness = 1.dp, color = HairlineColor)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(TransitColors.Card)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Button(
                onClick = onBack,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TransitColors.Teal,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Icon(
                    imageVector = TransitIcons.CheckCircle,
                    contentDescription = null,
                    tint = TransitColors.OlaLime,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = s.endTrip,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ActiveTripStatusPill(
    text: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "activeTripPulse")
    val pulseAlpha = infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Surface(
        shape = PillShape,
        color = TransitColors.Obsidian,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center
            ) {
                // Draw-phase alpha animation avoids per-frame recomposition
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer { alpha = pulseAlpha.value * 0.45f }
                        .clip(CircleShape)
                        .background(TransitColors.OlaLime)
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(TransitColors.OlaLime)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = TransitIcons.Navigation,
                contentDescription = null,
                tint = TransitColors.OlaLime,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun ActiveTripSummarySection(
    journey: Journey,
    originDisplay: String,
    destinationDisplay: String,
    speaking: Boolean,
    speechError: String?,
    s: Strings,
    mr: Boolean,
    onToggleAudio: () -> Unit
) {
    val fareTag = remember(journey, s) { fareCertaintyTag(journey, s) }
    val badgeLabel = remember(journey, mr) { localized(journey.badgeLabelEn, journey.badgeLabelMr, mr) }
    val durationText = remember(journey.totalDurationMinutes, s) { s.minutes(journey.totalDurationMinutes) }
    val fareText = remember(journey.fareMinInr, journey.fareMaxInr) { compactFare(journey) }
    val primaryProvider = remember(journey) { primaryProviderFor(journey) }
    val secondaryProvider = remember(journey) { secondaryProviderFor(journey) }
    val metaLine = remember(journey, s) {
        "${formatMinutesOfDay(journey.departMinutes)} → ${formatMinutesOfDay(journey.arriveMinutes)} · " +
            "${s.transferCount(journey.transfers)} · ${s.meters(journey.totalWalkMeters)} ${s.walkWord}"
    }
    val audioButtonBg by animateColorAsState(
        targetValue = if (speaking) TransitColors.Dest else TransitColors.Obsidian,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "audioButtonBg"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Concise route eyebrow (origin -> destination + optional badge)
        if (originDisplay.isNotBlank() && destinationDisplay.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(TransitColors.Teal)
                )
                Text(
                    text = "$originDisplay → $destinationDisplay",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TransitColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (badgeLabel.isNotBlank()) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TransitColors.Teal,
                        maxLines = 1
                    )
                }
            }
        }

        // Sharp tabular Duration & Fare hierarchy
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = durationText,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 38.sp,
                        letterSpacing = (-0.8).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TransitColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TransitColors.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                PriceWithProviderBadge(
                    priceText = fareText,
                    provider = primaryProvider,
                    secondaryProvider = secondaryProvider,
                    fontSize = 24.sp,
                    color = if (journey.usesAutoEstimate) TransitColors.Obsidian else TransitColors.TealDark
                )
                if (fareTag.isNotEmpty()) {
                    Text(
                        text = fareTag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (journey.usesAutoEstimate) TransitColors.TealDark else TransitColors.Subtle,
                        maxLines = 1
                    )
                }
            }
        }

        // Prominent, unmistakable Audio Guide CTA button (52.dp height)
        Button(
            onClick = onToggleAudio,
            shape = ActionButtonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = audioButtonBg,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .semantics {
                    contentDescription = if (speaking) s.stopReading else s.readAloud
                }
        ) {
            Icon(
                imageVector = if (speaking) TransitIcons.Stop else TransitIcons.Volume,
                contentDescription = null,
                tint = if (speaking) Color.White else TransitColors.OlaLime,
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (speaking) s.stopReading else s.readAloud,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!speechError.isNullOrBlank()) {
            Text(
                text = speechError,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = TransitColors.Dest
            )
        }
    }
}

@Composable
private fun ExternalRedirectSection(
    s: Strings,
    emphasizeRides: Boolean,
    showRideSubtitle: Boolean,
    onOpenOla: (() -> Unit)?,
    onOpenRapido: (() -> Unit)?,
    onOpenUber: (() -> Unit)?,
    onOpenFlights: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (emphasizeRides) TransitColors.TealTint else TransitColors.Card)
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = s.externalRideTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TransitColors.Ink,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (emphasizeRides) {
                    Text(
                        text = s.autoEst,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TransitColors.TealDark,
                        maxLines = 1
                    )
                }
            }
            if (showRideSubtitle) {
                Text(
                    text = s.externalRideSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = if (emphasizeRides) TransitColors.TealDark else TransitColors.Muted
                )
            }
        }

        if (onOpenOla != null || onOpenRapido != null || onOpenUber != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                onOpenOla?.let { openOla ->
                    ExternalRedirectPill(
                        label = s.bookOnOla,
                        provider = TransitProvider.OLA_AUTO,
                        containerColor = if (emphasizeRides) TransitColors.Teal else TransitColors.Card,
                        contentColor = if (emphasizeRides) Color.White else TransitColors.Obsidian,
                        border = if (emphasizeRides) TealPillBorder else SubtlePillBorder,
                        onClick = openOla
                    )
                }
                onOpenRapido?.let { openRapido ->
                    ExternalRedirectPill(
                        label = s.bookOnRapido,
                        provider = TransitProvider.RAPIDO,
                        containerColor = if (emphasizeRides) TransitColors.Obsidian else TransitColors.Card,
                        contentColor = if (emphasizeRides) Color.White else TransitColors.Obsidian,
                        border = if (emphasizeRides) ObsidianPillBorder else SubtlePillBorder,
                        onClick = openRapido
                    )
                }
                onOpenUber?.let { openUber ->
                    ExternalRedirectPill(
                        label = s.bookOnUber,
                        provider = TransitProvider.UBER,
                        containerColor = if (emphasizeRides) TransitColors.Obsidian else TransitColors.Card,
                        contentColor = if (emphasizeRides) Color.White else TransitColors.Obsidian,
                        border = if (emphasizeRides) ObsidianPillBorder else SubtlePillBorder,
                        onClick = openUber
                    )
                }
            }
        }

        if (onOpenFlights != null) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                Button(
                    onClick = onOpenFlights,
                    shape = ActionButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TransitColors.Teal,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    ProviderLogoBadge(
                        provider = TransitProvider.FLIGHT_IXU,
                        size = 20.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${s.flightOption} · ${s.openFlights}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = TransitIcons.OpenInNew,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExternalRedirectPill(
    label: String,
    provider: TransitProvider,
    containerColor: Color,
    contentColor: Color,
    border: BorderStroke,
    onClick: () -> Unit
) {
    Surface(
        shape = PillShape,
        color = containerColor,
        border = border,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ProviderLogoBadge(
                provider = provider,
                size = 20.dp
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = contentColor,
                maxLines = 1
            )
            Icon(
                imageVector = TransitIcons.OpenInNew,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.65f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun TimeColumn(timeMinutes: Int) {
    val formattedTime = remember(timeMinutes) { formatMinutesOfDay(timeMinutes) }
    Column(
        modifier = Modifier
            .width(56.dp)
            .fillMaxHeight()
            .padding(top = 9.dp, end = 4.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = formattedTime,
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
private fun TimelineBadgeRail(
    icon: ImageVector,
    badgeColor: Color,
    iconTint: Color,
    lineColor: Color,
    lineWidth: Dp,
    dashedLine: Boolean,
    previousLeg: JourneyLeg?,
    showOutgoingLine: Boolean = true,
    showAlightDot: Boolean = false,
    dashedBelowAlight: Boolean = false
) {
    Box(
        modifier = Modifier
            .width(40.dp)
            .fillMaxHeight(),
        contentAlignment = Alignment.TopCenter
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .clearAndSetSemantics {}
                .drawWithCache {
                    val cx = size.width / 2f
                    val centerY = 18.dp.toPx()
                    val strokePx = lineWidth.toPx()
                    val prevColor = previousLeg?.let(::legLineColor)
                    val prevStrokePx = previousLeg?.let { legLineStrokeWidth(it).toPx() } ?: 0f
                    val prevPathEffect = if (previousLeg != null && legUsesDashedLine(previousLeg)) {
                        LegDashEffect
                    } else {
                        null
                    }
                    val outPathEffect = if (dashedLine) LegDashEffect else null
                    val alightY = (size.height - 26.dp.toPx()).coerceAtLeast(centerY + 24.dp.toPx())
                    val belowAlightColor = if (dashedBelowAlight) TransferLineColor else lineColor
                    val belowAlightStrokePx = if (dashedBelowAlight) 2.5.dp.toPx() else strokePx
                    val belowAlightEffect = if (dashedBelowAlight) TransferDashEffect else null
                    val alightRadiusPx = 5.dp.toPx()
                    val alightRingStroke = Stroke(width = 2.5.dp.toPx())

                    onDrawBehind {
                        if (prevColor != null) {
                            drawLine(
                                color = prevColor,
                                start = Offset(cx, 0f),
                                end = Offset(cx, centerY),
                                strokeWidth = prevStrokePx,
                                cap = StrokeCap.Round,
                                pathEffect = prevPathEffect
                            )
                        }

                        if (showOutgoingLine) {
                            if (showAlightDot) {
                                drawLine(
                                    color = belowAlightColor,
                                    start = Offset(cx, alightY),
                                    end = Offset(cx, size.height),
                                    strokeWidth = belowAlightStrokePx,
                                    cap = StrokeCap.Round,
                                    pathEffect = belowAlightEffect
                                )
                                drawLine(
                                    color = lineColor,
                                    start = Offset(cx, centerY),
                                    end = Offset(cx, alightY),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = alightRadiusPx,
                                    center = Offset(cx, alightY)
                                )
                                drawCircle(
                                    color = lineColor,
                                    radius = alightRadiusPx,
                                    center = Offset(cx, alightY),
                                    style = alightRingStroke
                                )
                            } else {
                                drawLine(
                                    color = lineColor,
                                    start = Offset(cx, centerY),
                                    end = Offset(cx, size.height),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round,
                                    pathEffect = outPathEffect
                                )
                            }
                        }
                    }
                }
        )

        // Bold visual leg icon in colored circle
        Surface(
            shape = CircleShape,
            color = badgeColor,
            border = RailBadgeBorder,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun WalkTimelineRow(
    leg: JourneyLeg.WalkLeg,
    nextBus: JourneyLeg.BusLeg?,
    previousLeg: JourneyLeg?,
    s: Strings,
    mr: Boolean
) {
    val headline = remember(leg, s) {
        "${s.walk} ${s.minutes(leg.durationMinutes)} (${s.meters(leg.distanceMeters)})"
    }
    val routeText = remember(leg, mr, nextBus) {
        if (nextBus != null) {
            val stop = localized(nextBus.boardStopNameEn, nextBus.boardStopNameMr, mr)
            val arrival = formatMinutesOfDay(leg.arriveMinutes)
            if (mr) "$stop बस थांब्यापर्यंत चाला · अंदाजे $arrival"
            else "Walk to the bus stop at $stop · arrive around $arrival"
        } else {
            "${localized(leg.fromNameEn, leg.fromNameMr, mr)} → ${localized(leg.toNameEn, leg.toNameMr, mr)}"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(IntrinsicSize.Min)
    ) {
        TimeColumn(leg.departMinutes)

        TimelineBadgeRail(
            icon = TransitIcons.Walk,
            badgeColor = TransitColors.Obsidian,
            iconTint = Color.White,
            lineColor = WalkLineColor,
            lineWidth = 3.dp,
            dashedLine = true,
            previousLeg = previousLeg
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, top = 5.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = TransitColors.Ink
            )
            Text(
                text = routeText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = TransitColors.Muted
            )
        }
    }
}

// Use the planner's segment order. Keep names alone when the timings cannot be reconciled.
private fun intermediateTimes(leg: JourneyLeg.BusLeg, dataset: TransitDataset): List<Int> {
    val ids = dataset.routesById[leg.routeId]?.orderedStopIds ?: return emptyList()
    val start = ids.indices.firstOrNull {
        ids[it] == leg.boardStopId && ids.getOrNull(it + leg.stopCount) == leg.alightStopId
    } ?: return emptyList()
    val segments = dataset.segmentTimes.associateBy { it.fromStopId to it.toStopId }
    var time = leg.departMinutes
    val arrivals = (start until start + leg.stopCount).map { i ->
        val from = ids[i]
        val next = ids[i + 1]
        val segment = segments[from to next] ?: segments[next to from] ?: return emptyList()
        time += segment.durationMinutes.coerceAtLeast(1)
        time
    }
    return if (time == leg.arriveMinutes) arrivals.dropLast(1) else emptyList()
}

@Composable
private fun BusTimelineRow(
    leg: JourneyLeg.BusLeg,
    dataset: TransitDataset?,
    previousLeg: JourneyLeg?,
    s: Strings,
    mr: Boolean,
    hasNext: Boolean
) {
    var expanded by remember(leg.routeId, leg.boardStopId, leg.departMinutes) { mutableStateOf(true) }
    val times = remember(leg, dataset) { dataset?.let { intermediateTimes(leg, it) }.orEmpty() }
    val stops = remember(leg, mr) {
        if (mr && leg.intermediateStopNamesMr.isNotEmpty()) {
            leg.intermediateStopNamesMr
        } else {
            leg.intermediateStopNamesEn
        }
    }
    val boardName = remember(leg, mr) { localized(leg.boardStopNameEn, leg.boardStopNameMr, mr) }
    val routeBadgeText = remember(leg.routeNumber, s) { s.busLabel(leg.routeNumber) }
    val towardText = remember(leg, s, mr) { "${s.toward} ${localized(leg.headsignEn, leg.headsignMr, mr)}" }
    val waitAndFareText = remember(leg, s) {
        val fareTag = when (leg.fareCertainty) {
            CertaintyLevel.OFFICIAL_BAND_ESTIMATE -> " (${s.officialSlab})"
            CertaintyLevel.VERIFIED -> ""
            else -> " (${s.est})"
        }
        "${s.wait} ${leg.waitMinMinutes}–${leg.waitMaxMinutes} ${s.min} · ₹${leg.fareInr}$fareTag"
    }
    val alightText = remember(leg, s, mr) {
        val alightName = localized(leg.alightStopNameEn, leg.alightStopNameMr, mr)
        "${s.getOffAt} · $alightName · ≈ ${formatMinutesOfDay(leg.arriveMinutes)}"
    }
    val sourceText = remember(leg, s) {
        "${s.source}: ${leg.source} · ${s.verified} ${leg.verifiedDate}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(IntrinsicSize.Min)
    ) {
        TimeColumn(leg.departMinutes)

        TimelineBadgeRail(
            icon = TransitIcons.Bus,
            badgeColor = TransitColors.Teal,
            iconTint = Color.White,
            lineColor = TransitColors.Teal,
            lineWidth = 4.dp,
            dashedLine = false,
            previousLeg = previousLeg,
            showOutgoingLine = true,
            showAlightDot = true,
            dashedBelowAlight = hasNext
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, top = 4.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (mr) "अंदाजे ${formatMinutesOfDay(leg.departMinutes)} वाजता बसमध्ये चढा"
                        else "Board around ${formatMinutesOfDay(leg.departMinutes)} at",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TransitColors.Teal
                )
                Text(
                    text = boardName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TransitColors.Ink
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CompactBadgeShape,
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
                            text = routeBadgeText,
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
                    text = towardText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = TransitColors.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProviderLogoBadge(
                    provider = TransitProvider.SMART_CITY_BUS,
                    size = 18.dp
                )
                Text(
                    text = waitAndFareText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TransitColors.Muted
                )
            }

            if (stops.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(ExpanderShape)
                        .background(TransitColors.IconBg)
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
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
                    enter = StopsEnterTransition,
                    exit = StopsExitTransition
                ) {
                    Column(
                        modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (times.isNotEmpty()) {
                            Text(
                                if (mr) "थांब्यांवरील अंदाजित वेळा" else "Estimated stop times",
                                style = MaterialTheme.typography.labelMedium, color = TransitColors.TealDark
                            )
                        }
                        stops.forEachIndexed { index, stopName ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .background(StopDotColor, CircleShape)
                                )
                                Text(
                                    text = stopName,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = TransitColors.Muted
                                )
                                times.getOrNull(index)?.let {
                                    Text(formatMinutesOfDay(it), style = MaterialTheme.typography.labelMedium, color = TransitColors.Ink)
                                }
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

            // Crisp alight stop callout
            Text(
                text = alightText,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = TransitColors.Ink
            )

            Text(
                text = sourceText,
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
    val rotation = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "chevronRotation"
    )
    Spacer(
        modifier = Modifier
            .size(12.dp)
            .clearAndSetSemantics {}
            .graphicsLayer { rotationZ = rotation.value }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val left = Offset(w * 0.18f, h * 0.36f)
                val mid = Offset(w * 0.50f, h * 0.68f)
                val right = Offset(w * 0.82f, h * 0.36f)
                val strokePx = 1.8.dp.toPx()
                onDrawBehind {
                    drawLine(
                        color = color,
                        start = left,
                        end = mid,
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = color,
                        start = mid,
                        end = right,
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

@Composable
private fun AutoTimelineRow(
    leg: JourneyLeg.AutoLeg,
    previousLeg: JourneyLeg?,
    s: Strings,
    mr: Boolean
) {
    val headline = remember(leg, s, mr) {
        "${s.autoEst} · ${s.minutes(leg.durationMinutes)} · ${formatAutoDistance(leg.distanceMeters, s, mr)}"
    }
    val routeText = remember(leg, mr) {
        "${localized(leg.fromNameEn, leg.fromNameMr, mr)} → ${localized(leg.toNameEn, leg.toNameMr, mr)}"
    }
    val fareEstText = remember(leg, s) {
        "₹${leg.estimatedFareMinInr}–${leg.estimatedFareMaxInr} ${s.est}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(IntrinsicSize.Min)
    ) {
        TimeColumn(leg.departMinutes)

        TimelineBadgeRail(
            icon = TransitIcons.Auto,
            badgeColor = TransitColors.TealDark,
            iconTint = Color.White,
            lineColor = TransitColors.TealDark,
            lineWidth = 3.5.dp,
            dashedLine = true,
            previousLeg = previousLeg
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, top = 5.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = TransitColors.Ink
            )
            Text(
                text = routeText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = TransitColors.Muted
            )
            Surface(
                shape = CompactBadgeShape,
                color = TransitColors.TealTint,
                border = AutoBadgeBorder
            ) {
                Row(
                    modifier = Modifier.padding(start = 5.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProviderLogoBadge(
                        provider = TransitProvider.OLA_AUTO,
                        size = 18.dp
                    )
                    Text(
                        text = fareEstText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TransitColors.TealDark
                    )
                }
            }
            Text(
                text = s.autoWarning,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = TransitColors.Muted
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(IntrinsicSize.Min)
    ) {
        TimeColumn(arriveMinutes)

        TimelineBadgeRail(
            icon = TransitIcons.CheckCircle,
            badgeColor = TransitColors.Obsidian,
            iconTint = TransitColors.OlaLime,
            lineColor = legLineColor(previousLeg),
            lineWidth = legLineStrokeWidth(previousLeg),
            dashedLine = legUsesDashedLine(previousLeg),
            previousLeg = previousLeg,
            showOutgoingLine = false
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, top = 7.dp, bottom = 6.dp)
        ) {
            Text(
                text = destination,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TransitColors.Ink
            )
        }
    }
}

@Composable
private fun TrustFooterSection(
    journey: Journey,
    dataset: TransitDataset?,
    s: Strings,
    mr: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .clip(SoftSectionShape)
            .background(TransitColors.SurfaceSubtle)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = TransitIcons.Shield,
                contentDescription = null,
                tint = TransitColors.Teal,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = s.trustTitle,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TransitColors.Ink
            )
        }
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
            color = HairlineColor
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
            text = "${s.oldestVerified}: ${journey.oldestVerifiedDate}",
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 2.dp)
        ) {
            Icon(
                imageVector = TransitIcons.Phone,
                contentDescription = null,
                tint = TransitColors.Teal,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${s.helpline}: ${s.helplineNumber}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = TransitColors.Teal
            )
        }
    }
}
