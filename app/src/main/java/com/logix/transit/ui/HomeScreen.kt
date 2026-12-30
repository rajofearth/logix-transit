package com.logix.transit.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.logix.transit.data.RouteHistoryEntry
import com.logix.transit.data.UserVehicleProfile
import com.logix.transit.data.VehiclePreset
import com.logix.transit.domain.AccessibilityStatus
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.CrowdContext
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.JourneyRequest
import com.logix.transit.domain.NoJourneyReason
import com.logix.transit.domain.Place
import com.logix.transit.domain.RideComparisonOption
import com.logix.transit.domain.RideOptionKind
import com.logix.transit.domain.RouteObjective
import com.logix.transit.domain.TimeMode
import com.logix.transit.domain.TransitMode
import com.logix.transit.domain.formatMinutesOfDay
import com.logix.transit.map.TransitMapView
import com.logix.transit.ui.theme.TransitColors
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

// Harmonized flagship sheet detents (fraction of screen height visible to map)
private const val SHEET_EXPANDED_MAP_FRACTION = 0.14f   // 86% sheet for browsing
private const val SHEET_COLLAPSED_MAP_FRACTION = 0.74f  // 74% live map / satellite exploration
private const val MIN_DRAG_MAP_FRACTION = 0.14f
private const val MAX_DRAG_MAP_FRACTION = 0.76f
private const val FLICK_VELOCITY_PX_PER_SEC = 520f

private fun defaultMapFractionFor(step: HomeFlowStep): Float = when (step) {
    HomeFlowStep.SEARCH -> 0.48f
    HomeFlowStep.OPTIONS -> 0.34f
    HomeFlowStep.ACTIVE_TRIP -> 0.28f
}

private fun resolveSheetTargetDetent(
    currentFraction: Float,
    balancedFraction: Float,
    velocityPxPerSec: Float
): Float {
    val expanded = SHEET_EXPANDED_MAP_FRACTION
    val collapsed = SHEET_COLLAPSED_MAP_FRACTION

    // Quick flick UP -> expand sheet (reveal more content)
    if (velocityPxPerSec < -FLICK_VELOCITY_PX_PER_SEC) {
        return if (currentFraction > balancedFraction + 0.04f) balancedFraction else expanded
    }
    // Quick flick DOWN -> collapse sheet (reveal full map / satellite view)
    if (velocityPxPerSec > FLICK_VELOCITY_PX_PER_SEC) {
        return if (currentFraction < balancedFraction - 0.04f) balancedFraction else collapsed
    }

    // Gentle drag: project lightly with release velocity and snap to nearest detent
    val projected = (currentFraction + (velocityPxPerSec / 4000f).coerceIn(-0.08f, 0.08f))
        .coerceIn(expanded, collapsed)
    val detents = listOf(expanded, balancedFraction, collapsed)
    return detents.minBy { abs(it - projected) }
}

private val SheetSnapSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMedium
)

private val HandleIdleColor = Color(0xFFCBD5E1)
private val OfflineDotColor = Color(0xFF94A3B8)
private val SelectedRowTint = Color(0xFFF0FDFA)
private val ListeningBannerTint = Color(0xFFFEF2F2)

private val BudgetOptions: List<Int?> = listOf(null, 10, 15, 25, 50)
private val MaxWalkOptions: List<Int?> = listOf(null, 400, 800)
private val PresetTimeMinutes: List<Int> = listOf(510, 540, 660, 840, 1080, 1350, 1410)

private data class PopularDestination(
    val query: String,
    val titleEn: String,
    val titleMr: String,
    val subtitleEn: String,
    val subtitleMr: String,
    val icon: ImageVector,
    val featured: Boolean = false,
    val highlightFlights: Boolean = false
)

private val PopularDestinations: List<PopularDestination> = listOf(
    PopularDestination(
        query = "Prozone Mall",
        titleEn = "Prozone Mall",
        titleMr = "प्रोझोन मॉल",
        subtitleEn = "Chikalthana · Shopping & Cinema",
        subtitleMr = "चिकलठाणा · मॉल आणि सिनेमा",
        icon = TransitIcons.Star,
        featured = true
    ),
    PopularDestination(
        query = "Airport",
        titleEn = "Airport (IXU)",
        titleMr = "विमानतळ (IXU)",
        subtitleEn = "Chhatrapati Sambhajinagar · Flights",
        subtitleMr = "छत्रपती संभाजीनगर · विमाने",
        icon = TransitIcons.Flight,
        featured = true,
        highlightFlights = true
    ),
    PopularDestination(
        query = "CIDCO",
        titleEn = "CIDCO",
        titleMr = "सिडको",
        subtitleEn = "CIDCO Bus Stand & Town Center",
        subtitleMr = "सिडको बस स्थानक आणि टाउन सेंटर",
        icon = TransitIcons.Bus
    ),
    PopularDestination(
        query = "Railway Station",
        titleEn = "Railway Station",
        titleMr = "रेल्वे स्टेशन",
        subtitleEn = "Station Road · Main Rail Hub",
        subtitleMr = "स्टेशन रोड · मुख्य रेल्वे केंद्र",
        icon = TransitIcons.Navigation
    ),
    PopularDestination(
        query = "Ghati Hospital",
        titleEn = "Ghati Hospital",
        titleMr = "घाटी रुग्णालय",
        subtitleEn = "Panchakki Road · Govt Medical",
        subtitleMr = "पाणचक्की रोड · शासकीय रुग्णालय",
        icon = TransitIcons.Shield
    ),
    PopularDestination(
        query = "CBS",
        titleEn = "CBS",
        titleMr = "सीबीएस",
        subtitleEn = "Central Bus Stand · Mill Corner",
        subtitleMr = "मध्यवर्ती बस स्थानक · मिल कॉर्नर",
        icon = TransitIcons.Bus
    ),
    PopularDestination(
        query = "Dr. BAMU",
        titleEn = "Dr. BAMU",
        titleMr = "डॉ. बामू",
        subtitleEn = "University Campus · Jaisingpura",
        subtitleMr = "विद्यापीठ परिसर · जयसिंगपुरा",
        icon = TransitIcons.Work
    ),
    PopularDestination(
        query = "Waluj",
        titleEn = "Waluj",
        titleMr = "वाळूज",
        subtitleEn = "Waluj MIDC Industrial Area",
        subtitleMr = "वाळूज एमआयडीसी औद्योगिक क्षेत्र",
        icon = TransitIcons.Home
    )
)

private data class RideOptionUi(
    val icon: ImageVector,
    val primaryProvider: TransitProvider,
    val secondaryProvider: TransitProvider?,
    val title: String,
    val etaWindow: String,
    val subtitle: String,
    val fareText: String,
    val durationText: String,
    val accessNote: String?
)

@Composable
fun HomeScreen(vm: TransitViewModel) {
    val st by vm.state.collectAsState()
    val onMyLocation = rememberLocationPickup(vm)
    LaunchedEffect(st.loading) {
        if (!st.loading && st.request.originPlaceId == null) onMyLocation()
    }
    LaunchedEffect(st.flowStep) {
        while (st.flowStep == HomeFlowStep.OPTIONS) {
            vm.refreshClock()
            kotlinx.coroutines.delay(5000)
        }
    }
    val context = LocalContext.current
    val lang = st.request.language
    val mr = lang == AppLanguage.MR
    val s = remember(lang) { Strings(lang) }
    var showKeyDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val mapFractionAnim = remember { Animatable(defaultMapFractionFor(st.flowStep)) }
    var isSheetDragging by remember { mutableStateOf(false) }

    // Smoothly glide to each flow step's balanced detent on step transitions
    LaunchedEffect(st.flowStep) {
        isSheetDragging = false
        mapFractionAnim.animateTo(
            targetValue = defaultMapFractionFor(st.flowStep),
            animationSpec = SheetSnapSpring
        )
    }

    val journeys = st.planResult?.journeys ?: emptyList()
    val selected = remember(journeys, st.selectedJourneyId) {
        journeys.firstOrNull { it.id == st.selectedJourneyId } ?: journeys.firstOrNull()
    }
    val detail = st.personalJourney?.takeIf { it.id == st.detailJourneyId } ?: remember(journeys, st.detailJourneyId) {
        journeys.firstOrNull { it.id == st.detailJourneyId }
    }
    val crowdHotspots = remember(st.crowdHotspots, selected) {
        (st.crowdHotspots + selected?.crowdAdvisories.orEmpty().map { it.hotspot })
            .distinctBy { it.evidence.id }
    }

    BackHandler(enabled = st.flowStep == HomeFlowStep.ACTIVE_TRIP) {
        vm.endTrip()
    }
    BackHandler(enabled = st.flowStep == HomeFlowStep.OPTIONS) {
        vm.backToSearch()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TransitColors.Card)
    ) {
        val density = LocalDensity.current
        val maxHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val balancedFraction = defaultMapFractionFor(st.flowStep)
        val currentFraction = mapFractionAnim.value
        val mapHeight = maxHeight * currentFraction
        val mapCanvasHeight = (mapHeight + 48.dp).coerceAtMost(maxHeight)
        val isSheetExpanded = currentFraction <= (SHEET_EXPANDED_MAP_FRACTION + balancedFraction) * 0.5f

        val isSatellite = st.mapStyleMode == MapStyleMode.SATELLITE
        val is3d = st.mapStyleMode == MapStyleMode.THREE_D

        val mapJourneys = remember(st.flowStep, journeys) {
            if (st.flowStep == HomeFlowStep.SEARCH) emptyList() else journeys
        }
        val mapSelected = detail ?: remember(st.flowStep, selected) {
            if (st.flowStep == HomeFlowStep.SEARCH) null else selected
        }
        val onOpenKey = remember { { showKeyDialog = true } }
        val onToggleSatellite = remember(vm, st.mapStyleMode) {
            {
                vm.setMapStyleMode(
                    if (st.mapStyleMode == MapStyleMode.SATELLITE) MapStyleMode.STANDARD
                    else MapStyleMode.SATELLITE
                )
            }
        }
        val onToggle3d = remember(vm, st.mapStyleMode) {
            {
                vm.setMapStyleMode(
                    if (st.mapStyleMode == MapStyleMode.THREE_D) MapStyleMode.STANDARD
                    else MapStyleMode.THREE_D
                )
            }
        }
        val onTapHandle = remember(balancedFraction, scope) {
            {
                val cur = mapFractionAnim.value
                val target = when {
                    cur <= SHEET_EXPANDED_MAP_FRACTION + 0.06f -> balancedFraction
                    cur >= SHEET_COLLAPSED_MAP_FRACTION - 0.08f -> balancedFraction
                    else -> SHEET_EXPANDED_MAP_FRACTION
                }
                scope.launch {
                    mapFractionAnim.animateTo(targetValue = target, animationSpec = SheetSnapSpring)
                }
                Unit
            }
        }

        // Direct 1:1 finger drag modifier shared by the generous drag handle AND top header area
        val directDragModifier = Modifier.pointerInput(maxHeightPx, balancedFraction) {
            val velocityTracker = VelocityTracker()
            var dragFraction = 0f
            var cumulativeY = 0f
            detectVerticalDragGestures(
                onDragStart = {
                    isSheetDragging = true
                    dragFraction = mapFractionAnim.value
                    cumulativeY = 0f
                    velocityTracker.resetTracking()
                },
                onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    cumulativeY += dragAmount
                    velocityTracker.addPosition(change.uptimeMillis, Offset(0f, cumulativeY))
                    dragFraction = (dragFraction + dragAmount / maxHeightPx)
                        .coerceIn(MIN_DRAG_MAP_FRACTION, MAX_DRAG_MAP_FRACTION)
                    val snapped = dragFraction
                    scope.launch { mapFractionAnim.snapTo(snapped) }
                },
                onDragEnd = {
                    isSheetDragging = false
                    val velocityY = velocityTracker.calculateVelocity().y
                    val target = resolveSheetTargetDetent(
                        currentFraction = dragFraction,
                        balancedFraction = balancedFraction,
                        velocityPxPerSec = velocityY
                    )
                    scope.launch {
                        mapFractionAnim.animateTo(
                            targetValue = target,
                            initialVelocity = (velocityY / maxHeightPx).coerceIn(-6f, 6f),
                            animationSpec = SheetSnapSpring
                        )
                    }
                },
                onDragCancel = {
                    isSheetDragging = false
                    val target = resolveSheetTargetDetent(
                        currentFraction = dragFraction,
                        balancedFraction = balancedFraction,
                        velocityPxPerSec = 0f
                    )
                    scope.launch {
                        mapFractionAnim.animateTo(
                            targetValue = target,
                            animationSpec = SheetSnapSpring
                        )
                    }
                }
            )
        }

        // Seamless nested-scroll bridge: swipe UP anywhere on the sheet to expand first;
        // pull DOWN at top of list to collapse sheet and explore the live map / satellite view.
        var nestedFraction by remember { mutableFloatStateOf(balancedFraction) }
        var nestedConsumed by remember { mutableStateOf(false) }

        val sheetNestedScroll = remember(maxHeightPx, balancedFraction) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput) return Offset.Zero
                    val dy = available.y
                    val current = if (nestedConsumed) nestedFraction else mapFractionAnim.value
                    if (dy < 0f && current > SHEET_EXPANDED_MAP_FRACTION + 0.002f) {
                        val next = (current + dy / maxHeightPx)
                            .coerceIn(MIN_DRAG_MAP_FRACTION, MAX_DRAG_MAP_FRACTION)
                        val consumedY = (next - current) * maxHeightPx
                        nestedFraction = next
                        nestedConsumed = true
                        isSheetDragging = true
                        scope.launch { mapFractionAnim.snapTo(next) }
                        return Offset(0f, consumedY)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    if (source != NestedScrollSource.UserInput) return Offset.Zero
                    val dy = available.y
                    val current = if (nestedConsumed) nestedFraction else mapFractionAnim.value
                    if (dy > 0f && current < MAX_DRAG_MAP_FRACTION - 0.002f) {
                        val next = (current + dy / maxHeightPx)
                            .coerceIn(MIN_DRAG_MAP_FRACTION, MAX_DRAG_MAP_FRACTION)
                        val consumedY = (next - current) * maxHeightPx
                        nestedFraction = next
                        nestedConsumed = true
                        isSheetDragging = true
                        scope.launch { mapFractionAnim.snapTo(next) }
                        return Offset(0f, consumedY)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (!nestedConsumed) return Velocity.Zero
                    val current = nestedFraction
                    nestedConsumed = false
                    isSheetDragging = false
                    // If already fully expanded and user is flinging up to scroll the list, pass fling through
                    if (current <= SHEET_EXPANDED_MAP_FRACTION + 0.004f && available.y < 0f) {
                        return Velocity.Zero
                    }
                    val target = resolveSheetTargetDetent(
                        currentFraction = current,
                        balancedFraction = balancedFraction,
                        velocityPxPerSec = available.y
                    )
                    scope.launch {
                        mapFractionAnim.animateTo(
                            targetValue = target,
                            initialVelocity = (available.y / maxHeightPx).coerceIn(-6f, 6f),
                            animationSpec = SheetSnapSpring
                        )
                    }
                    return Velocity(0f, available.y)
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (!nestedConsumed) return Velocity.Zero
                    val current = nestedFraction
                    nestedConsumed = false
                    isSheetDragging = false
                    val target = resolveSheetTargetDetent(
                        currentFraction = current,
                        balancedFraction = balancedFraction,
                        velocityPxPerSec = available.y
                    )
                    scope.launch {
                        mapFractionAnim.animateTo(
                            targetValue = target,
                            animationSpec = SheetSnapSpring
                        )
                    }
                    return Velocity(0f, available.y)
                }
            }
        }

        // 1. Live Full-Bleed Map Canvas (48dp buffer tucked cleanly behind sheet rounded corners)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(mapCanvasHeight)
        ) {
            TransitMapView(
                modifier = Modifier.fillMaxSize(),
                journeys = mapJourneys,
                selectedJourney = mapSelected,
                is3dEnabled = is3d,
                isSatelliteEnabled = isSatellite,
                recenterTrigger = st.recenterTick,
                pickup = st.dataset?.placesById?.get(st.request.originPlaceId)?.point,
                mapPickMode = st.pickTarget != PickTarget.NONE,
                onMapTap = vm::onMapPicked,
                crowdHotspots = crowdHotspots
            )
        }

        // 2. Floating Top Map HUD (Unclipped: Dope Avatar left, Language + Key pill right)
        MinimalMapHudBar(
            userName = st.userProfile.name,
            s = s,
            lang = lang,
            hasKey = st.hasApiKey,
            onProfileClick = vm::openProfile,
            onLang = vm::setLanguage,
            onKey = onOpenKey,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )

        // Active map-pick prompt
        if (st.pickTarget != PickTarget.NONE) {
            Surface(
                color = TransitColors.Obsidian,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 66.dp, start = 16.dp, end = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Place,
                        contentDescription = null,
                        tint = TransitColors.OlaLime,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = s.tapMapToPick,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = { vm.setPickTarget(PickTarget.NONE) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = s.cancel,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 3. Floating Map-Edge Controls (Satellite + 3D + MyLocation) & Attribution
        // Tracks the draggable sheet top edge 1:1 and fades smoothly away when sheet fully expands.
        val bottomHudAlpha = ((currentFraction - 0.17f) / 0.09f).coerceIn(0f, 1f)
        if (currentFraction >= 0.175f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(mapHeight)
                    .graphicsLayer { alpha = bottomHudAlpha }
            ) {
                val useHorizontalControls = mapHeight < 268.dp
                if (useHorizontalControls) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MapControlButtons(
                            isSatellite = isSatellite,
                            is3d = is3d,
                            compact = true,
                            s = s,
                            onToggleSatellite = onToggleSatellite,
                            onToggle3d = onToggle3d,
                            onMyLocation = onMyLocation
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        MapControlButtons(
                            isSatellite = isSatellite,
                            is3d = is3d,
                            compact = false,
                            s = s,
                            onToggleSatellite = onToggleSatellite,
                            onToggle3d = onToggle3d,
                            onMyLocation = onMyLocation
                        )
                    }
                }

                // Harmonized map attribution pill (adapts cleanly for Satellite vs Standard)
                val attrBg by animateColorAsState(
                    targetValue = if (isSatellite) TransitColors.Obsidian.copy(alpha = 0.74f)
                    else Color.White.copy(alpha = 0.88f),
                    animationSpec = tween(180),
                    label = "attrBg"
                )
                val attrInk by animateColorAsState(
                    targetValue = if (isSatellite) Color.White.copy(alpha = 0.90f)
                    else TransitColors.Muted,
                    animationSpec = tween(180),
                    label = "attrInk"
                )
                Surface(
                    color = attrBg,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 12.dp)
                        .widthIn(max = if (useHorizontalControls) 148.dp else 220.dp)
                ) {
                    Text(
                        text = if (isSatellite) s.mapAttributionSat else s.attribution,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp
                        ),
                        color = attrInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // 4. Real 120fps Finger-Draggable Porcelain Floating Sheet (28dp radius, tactile handle)
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = mapHeight)
                .nestedScroll(sheetNestedScroll),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = TransitColors.Card,
            shadowElevation = 18.dp
        ) {
            Column(Modifier.fillMaxSize()) {
                // Generous 40dp finger-draggable grip handle with tactile width & Teal glow feedback
                val handleDesc = if (isSheetExpanded) s.expandMap else s.collapseMap
                val handleWidth by animateDpAsState(
                    targetValue = if (isSheetDragging) 52.dp else 38.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "handleWidth"
                )
                val handleColor by animateColorAsState(
                    targetValue = if (isSheetDragging) TransitColors.Teal else HandleIdleColor,
                    animationSpec = tween(150),
                    label = "handleColor"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .then(directDragModifier)
                        .clickable(role = Role.Button, onClickLabel = handleDesc, onClick = onTapHandle)
                        .semantics { contentDescription = handleDesc },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(handleWidth)
                            .height(4.5.dp)
                            .clip(CircleShape)
                            .background(handleColor)
                    )
                }

                // Buttery smooth step transitions
                val sheetStep: HomeFlowStep? = if (st.loading) null else st.flowStep
                AnimatedContent(
                    targetState = sheetStep,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        val from = initialState
                        val to = targetState
                        if (from == null || to == null) {
                            fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(150, easing = FastOutSlowInEasing))
                        } else {
                            val forward = to.ordinal >= from.ordinal
                            val enter = fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(210, easing = FastOutSlowInEasing)) { h ->
                                    if (forward) h / 20 else -h / 20
                                }
                            val exit = fadeOut(tween(150, easing = FastOutSlowInEasing))
                            enter togetherWith exit
                        }
                    },
                    label = "homeSheetStep"
                ) { step ->
                    when (step) {
                        null -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = TransitColors.Teal,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = s.loading,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TransitColors.Muted
                                )
                            }
                        }

                        HomeFlowStep.ACTIVE_TRIP -> {
                            val activeJourney = detail ?: selected
                            if (activeJourney != null) {
                                val originPlace = remember(st.request.originPlaceId, st.dataset) {
                                    vm.currentOriginPlace()
                                }
                                val destPlace = remember(st.request.destinationPlaceId, st.dataset) {
                                    vm.currentDestinationPlace()
                                }
                                JourneyDetailScreen(
                                    journey = activeJourney,
                                    dataset = st.dataset,
                                    language = lang,
                                    speechController = vm.speech,
                                    originPlace = originPlace,
                                    destinationPlace = destPlace,
                                    onOpenOla = { ExternalRideLauncher.openOla(context, originPlace, destPlace) },
                                    onOpenUber = { ExternalRideLauncher.openUber(context, originPlace, destPlace) },
                                    onOpenRapido = { ExternalRideLauncher.openRapido(context, originPlace, destPlace) },
                                    onOpenMaps = null,
                                    onOpenFlights = { ExternalRideLauncher.openFlightsFromIxu(context, null) },
                                    onBack = vm::endTrip
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = s.noJourney,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TransitColors.Obsidian
                                        )
                                        OutlinedButton(
                                            onClick = vm::endTrip,
                                            border = BorderStroke(1.dp, TransitColors.Teal),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(s.back, color = TransitColors.Teal)
                                        }
                                    }
                                }
                            }
                        }

                        HomeFlowStep.OPTIONS -> OptionsStepSheet(
                            vm = vm,
                            st = st,
                            s = s,
                            mr = mr,
                            journeys = journeys,
                            selected = selected,
                            context = context,
                            headerDragModifier = directDragModifier
                        )

                        HomeFlowStep.SEARCH -> SearchStepSheet(
                            vm = vm,
                            st = st,
                            s = s,
                            mr = mr,
                            context = context,
                            headerDragModifier = directDragModifier
                        )
                    }
                }
            }
        }
    }

    if (showKeyDialog) {
        ApiKeyDialog(
            strings = s,
            hasKey = st.hasApiKey,
            onSave = vm::saveApiKey,
            onClear = vm::clearApiKey,
            onDismiss = { showKeyDialog = false }
        )
    }
}

@Composable
private fun MinimalMapHudBar(
    userName: String,
    s: Strings,
    lang: AppLanguage,
    hasKey: Boolean,
    onProfileClick: () -> Unit,
    onLang: (AppLanguage) -> Unit,
    onKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Dope illustrated CommuterAvatar inside a crisp shadow-elevated 48dp touch halo
        Surface(
            onClick = onProfileClick,
            shape = CircleShape,
            color = TransitColors.Card,
            shadowElevation = 8.dp,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.95f)),
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = s.profileTitle }
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CommuterAvatar(
                    name = userName,
                    size = 44.dp,
                    showOnlineDot = true
                )
            }
        }

        Spacer(Modifier.weight(1f))

        // Right: Compact floating porcelain pill (EN | मराठी + Key status)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = TransitColors.Card,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, TransitColors.Border.copy(alpha = 0.65f)),
            modifier = Modifier.height(44.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .semantics { contentDescription = s.switchLanguage },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudLangSegment(s.langEn, lang == AppLanguage.EN) { onLang(AppLanguage.EN) }
                    HudLangSegment(s.langMr, lang == AppLanguage.MR) { onLang(AppLanguage.MR) }
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(18.dp)
                        .background(TransitColors.Border)
                )

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onKey)
                        .semantics {
                            contentDescription = if (hasKey) s.apiKeySaved else s.apiKeyMissing
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TransitIcons.Key,
                        contentDescription = null,
                        tint = TransitColors.IconTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (hasKey) TransitColors.Origin else OfflineDotColor)
                            .border(1.dp, Color.White, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudLangSegment(text: String, active: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (active) TransitColors.Obsidian else Color.Transparent,
        animationSpec = tween(160),
        label = "hudLangBg"
    )
    val ink by animateColorAsState(
        targetValue = if (active) Color.White else TransitColors.Muted,
        animationSpec = tween(160),
        label = "hudLangInk"
    )
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                selected = active
                contentDescription = text
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            ),
            color = ink,
            maxLines = 1
        )
    }
}

@Composable
private fun MapControlButtons(
    isSatellite: Boolean,
    is3d: Boolean,
    compact: Boolean,
    s: Strings,
    onToggleSatellite: () -> Unit,
    onToggle3d: () -> Unit,
    onMyLocation: () -> Unit
) {
    // 1-tap Satellite View Hero Pill
    val satBg by animateColorAsState(
        targetValue = if (isSatellite) TransitColors.Obsidian else TransitColors.Card,
        animationSpec = tween(180),
        label = "satBtnBg"
    )
    val satIconTint by animateColorAsState(
        targetValue = if (isSatellite) TransitColors.OlaLime else TransitColors.IconTint,
        animationSpec = tween(180),
        label = "satIconTint"
    )
    val satLabelColor by animateColorAsState(
        targetValue = if (isSatellite) Color.White else TransitColors.Obsidian,
        animationSpec = tween(180),
        label = "satLabelColor"
    )
    val satBorder by animateColorAsState(
        targetValue = if (isSatellite) TransitColors.Obsidian else TransitColors.Border.copy(alpha = 0.7f),
        animationSpec = tween(180),
        label = "satBorder"
    )

    Surface(
        onClick = onToggleSatellite,
        shape = RoundedCornerShape(14.dp),
        color = satBg,
        border = BorderStroke(1.dp, satBorder),
        shadowElevation = 6.dp,
        modifier = Modifier
            .height(42.dp)
            .semantics {
                contentDescription = "${s.switchMapStyle}: ${s.mapSatellite}"
                selected = isSatellite
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = TransitIcons.Satellite,
                contentDescription = null,
                tint = satIconTint,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = if (compact && s.lang == AppLanguage.EN) "Sat" else s.mapSatellite,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.1).sp
                ),
                color = satLabelColor,
                maxLines = 1
            )
        }
    }

    // Subtle 3D toggle right below Satellite
    val text3dColor by animateColorAsState(
        targetValue = if (is3d) TransitColors.OlaLime else TransitColors.Obsidian,
        animationSpec = tween(180),
        label = "btn3dText"
    )
    MapFloatingButton(
        onClick = onToggle3d,
        desc = s.toggle3dDesc,
        selected = is3d
    ) {
        Text(
            text = s.map3d,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            color = text3dColor
        )
    }

    // Recenter / My Location
    MapFloatingButton(
        onClick = onMyLocation,
        desc = "${s.myLocationLabel} · ${s.recenter}"
    ) {
        Icon(
            imageVector = TransitIcons.MyLocation,
            contentDescription = null,
            tint = TransitColors.Teal,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun MapFloatingButton(
    onClick: () -> Unit,
    desc: String,
    selected: Boolean = false,
    content: @Composable () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) TransitColors.Obsidian else TransitColors.Card,
        animationSpec = tween(180),
        label = "mapFabBg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) TransitColors.Obsidian else TransitColors.Border.copy(alpha = 0.7f),
        animationSpec = tween(180),
        label = "mapFabBorder"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = 6.dp,
        modifier = Modifier
            .size(42.dp)
            .semantics {
                contentDescription = desc
                this.selected = selected
            }
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

// =========================================================================
// STEP 1: SEARCH (Flagship Mobility Home — Cohesive Luxury Palette & Logos)
// =========================================================================

@Composable
private fun SearchStepSheet(
    vm: TransitViewModel,
    st: TransitUiState,
    s: Strings,
    mr: Boolean,
    context: Context,
    headerDragModifier: Modifier
) {
    val speechState by vm.speech.state.collectAsState()
    val isListening = speechState.isListening
    val partial = speechState.partialText
    val speechError = speechState.errorMessage
    val focusManager = LocalFocusManager.current
    val lang = st.request.language

    var micDenied by remember { mutableStateOf(false) }
    var editingOrigin by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micDenied = !granted
        if (granted) vm.startVoice()
    }

    var timetable by remember { mutableStateOf(false) }
    if (timetable) BusTimetable { timetable = false }
    val requestPickup = rememberLocationPickup(vm)
    val searchPlaceMatches = remember(st.queryText, st.dataset) {
        val q = st.queryText.trim().lowercase()
        if (q.length < 2) emptyList()
        else st.dataset?.places.orEmpty().filter { p ->
            p.nameEn.lowercase().contains(q) ||
                p.nameMr.lowercase().contains(q) ||
                p.aliases.any { it.lowercase().contains(q) }
        }.take(4)
    }

    val micClickAction: () -> Unit = {
        if (isListening) {
            vm.speech.stopListening()
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            vm.startVoice()
        } else {
            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Minimal pickup line (also draggable vertically to slide the sheet!)
        item(key = "pickup_line", contentType = "pickup_line") {
            Column(
                modifier = headerDragModifier,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 34.dp)
                        .clickable(role = Role.Button) { editingOrigin = !editingOrigin },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(TransitColors.Origin)
                    )
                    Text(
                        text = "${if (mr) "इथून" else "From"} · ${st.originText.ifBlank { if (mr) "ठिकाण निवडा" else "Choose pickup" }}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = TransitColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = s.changePlace,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TransitColors.Teal,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                AnimatedVisibility(
                    visible = editingOrigin,
                    enter = expandVertically(
                        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(180)),
                    exit = shrinkVertically(
                        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                    ) + fadeOut(tween(140))
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = TransitColors.Canvas,
                        border = BorderStroke(1.dp, TransitColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlaceField(
                                label = s.pickupLabel,
                                text = st.originText,
                                onText = vm::onOriginTextChange,
                                suggestions = st.originSuggestions,
                                lang = lang,
                                onSelect = {
                                    vm.selectOrigin(it)
                                    editingOrigin = false
                                },
                                onPick = {
                                    vm.setPickTarget(PickTarget.ORIGIN)
                                    editingOrigin = false
                                },
                                pickActive = st.pickTarget == PickTarget.ORIGIN,
                                pickDesc = s.pickOnMap,
                                onFocus = {}
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        requestPickup()
                                        editingOrigin = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = TransitColors.Card,
                                    border = BorderStroke(1.dp, TransitColors.Border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            TransitIcons.MyLocation,
                                            contentDescription = null,
                                            tint = TransitColors.Teal,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = s.myLocationLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TransitColors.Teal,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        vm.setPickTarget(PickTarget.ORIGIN)
                                        editingOrigin = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = TransitColors.Card,
                                    border = BorderStroke(1.dp, TransitColors.Border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Place,
                                            contentDescription = null,
                                            tint = TransitColors.IconTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = s.pickOnMap,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TransitColors.Obsidian,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Single Unified Hero Search Pill (56dp, 18dp radius, SurfaceSubtle fill, embedded 44dp Teal Mic)
        item(key = "hero_search_pill", contentType = "hero_search_pill") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TransitColors.SurfaceSubtle,
                    border = BorderStroke(1.dp, TransitColors.Border.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = st.queryText,
                            onValueChange = vm::onQueryChange,
                            placeholder = {
                                Text(
                                    text = if (mr) "कुठे जायचे?" else "Where to?",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.25).sp
                                    ),
                                    color = TransitColors.Obsidian.copy(alpha = 0.70f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.25).sp,
                                color = TransitColors.Obsidian
                            ),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = TransitColors.IconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            trailingIcon = {
                                if (st.planning) {
                                    CircularProgressIndicator(
                                        color = TransitColors.Teal,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (st.queryText.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { vm.onQueryChange("") },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = s.clear,
                                                tint = TransitColors.Muted,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                focusManager.clearFocus()
                                                vm.submitQuery()
                                            },
                                            shape = CircleShape,
                                            color = TransitColors.Obsidian,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .semantics {
                                                    contentDescription = if (st.hasApiKey) s.askAi else s.plan
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    TransitIcons.ArrowForward,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    vm.submitQuery()
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = TransitColors.Teal
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = s.whereToBig }
                        )

                        Spacer(Modifier.width(4.dp))

                        EmbeddedVoiceMicButton(
                            isListening = isListening,
                            desc = s.mic,
                            onClick = micClickAction
                        )
                    }
                }

                // Live listening bar (shown only while actively recording)
                AnimatedVisibility(
                    visible = isListening,
                    enter = expandVertically(
                        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(180)),
                    exit = shrinkVertically(
                        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                    ) + fadeOut(tween(140))
                ) {
                    VoiceListeningBanner(
                        s = s,
                        partialText = partial,
                        onStop = { vm.speech.stopListening() },
                        onCancel = { vm.speech.cancelListening() }
                    )
                }

                // Instant autocomplete suggestions while typing
                if (searchPlaceMatches.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth()) {
                        searchPlaceMatches.forEachIndexed { idx, place ->
                            val isAirport = place.id == "place_airport"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable(role = Role.Button) {
                                        focusManager.clearFocus()
                                        vm.onQueryChange("")
                                        vm.selectDestination(place)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isAirport) TransitColors.TealTint else TransitColors.IconBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isAirport) TransitIcons.Flight else Icons.Default.Place,
                                        contentDescription = null,
                                        tint = if (isAirport) TransitColors.Teal else TransitColors.IconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = place.displayName(lang),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = TransitColors.Obsidian,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (place.category.isNotBlank()) {
                                        Text(
                                            text = place.category.replace('_', ' '),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TransitColors.Muted,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = TransitIcons.ArrowForward,
                                    contentDescription = null,
                                    tint = TransitColors.Subtle,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (idx < searchPlaceMatches.lastIndex) {
                                HorizontalDivider(thickness = 0.75.dp, color = TransitColors.SurfaceSubtle)
                            }
                        }
                    }
                }
            }
        }

        // Honest voice / fallback / ambiguity notices (only when present)
        if (micDenied || speechError != null) {
            item(key = "search_mic_banner", contentType = "amber_banner") {
                CalmAmberBanner(if (micDenied) s.micPermissionDenied else speechError.orEmpty())
            }
        }
        st.fallbackText?.let { msg ->
            item(key = "search_fallback", contentType = "amber_banner") {
                CalmAmberBanner(msg)
            }
        }
        if (st.originCandidates.isNotEmpty() || st.destinationCandidates.isNotEmpty()) {
            item(key = "search_clarify", contentType = "clarify_card") {
                ClarificationCard(
                    s = s,
                    lang = lang,
                    originCandidates = st.originCandidates,
                    destinationCandidates = st.destinationCandidates,
                    onPickOrigin = vm::selectOrigin,
                    onPickDest = vm::selectDestination
                )
            }
        }

        // 3. Cohesive Luxury 4-Tile Service Strip (Bus, Ola Auto, Walk, Flight IXU) + Provider Logos
        item(key = "ways_to_move", contentType = "ways_to_move") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ServiceModeTile(
                    label = if (mr) "वेळापत्रक" else "Bus times",
                    icon = TransitIcons.Bus,
                    provider = TransitProvider.SMART_CITY_BUS,
                    featured = true,
                    onClick = { timetable = true },
                    modifier = Modifier.weight(1f)
                )
                ServiceModeTile(
                    label = if (mr) "ऑटो" else "Auto",
                    icon = TransitIcons.Auto,
                    provider = TransitProvider.AUTO,
                    featured = false,
                    onClick = {
                        focusManager.clearFocus()
                        vm.updateRequest {
                            it.copy(
                                allowedModes = setOf(TransitMode.AUTO_RICKSHAW),
                                objective = RouteObjective.FASTEST
                            )
                        }
                        vm.showOptions()
                    },
                    modifier = Modifier.weight(1f)
                )
                ServiceModeTile(
                    label = s.walk,
                    icon = TransitIcons.Walk,
                    provider = TransitProvider.WALK,
                    featured = false,
                    onClick = {
                        focusManager.clearFocus()
                        vm.updateRequest {
                            it.copy(
                                allowedModes = setOf(TransitMode.WALK),
                                objective = RouteObjective.LEAST_WALKING
                            )
                        }
                        vm.showOptions()
                    },
                    modifier = Modifier.weight(1f)
                )
                ServiceModeTile(
                    label = if (mr) "विमान IXU" else "Flight IXU",
                    icon = TransitIcons.Flight,
                    provider = TransitProvider.FLIGHT_IXU,
                    featured = false,
                    onClick = {
                        focusManager.clearFocus()
                        vm.openDestinationFromQuickPick("Airport", highlightFlights = true)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3b. Recent trips (offline route history) — 1-tap replay of the last 2 corridors
        val recentTrips = st.routeHistory.take(2)
        if (recentTrips.isNotEmpty()) {
            item(key = "recent_header", contentType = "section_header") {
                Text(
                    text = if (mr) "अलीकडील प्रवास" else "Recent trips",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.1.sp
                    ),
                    color = TransitColors.Muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            items(
                items = recentTrips,
                key = { "recent_${it.originId}_${it.destinationId}" },
                contentType = { "recent_row" }
            ) { entry ->
                RecentTripRow(
                    entry = entry,
                    s = s,
                    mr = mr,
                    onClick = {
                        focusManager.clearFocus()
                        vm.replayHistory(entry)
                    }
                )
            }
        }

        // 4. Clean Single-Column Popular Destinations List (Cohesive Monochrome-Slate + Subtle Teal Featured)
        item(key = "popular_header", contentType = "section_header") {
            Text(
                text = s.quickDestinations,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp
                ),
                color = TransitColors.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        itemsIndexed(
            items = PopularDestinations,
            key = { _, item -> "pop_${item.query}" },
            contentType = { _, _ -> "popular_row" }
        ) { index, dest ->
            Column(Modifier.fillMaxWidth()) {
                PopularDestinationRow(
                    dest = dest,
                    mr = mr,
                    onClick = {
                        focusManager.clearFocus()
                        vm.openDestinationFromQuickPick(
                            query = dest.query,
                            highlightFlights = dest.highlightFlights
                        )
                    }
                )
                if (index < PopularDestinations.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 52.dp),
                        thickness = 0.75.dp,
                        color = TransitColors.SurfaceSubtle
                    )
                }
            }
        }
    }
}

@Composable
private fun EmbeddedVoiceMicButton(
    isListening: Boolean,
    desc: String,
    onClick: () -> Unit
) {
    val pulseScale = if (isListening) {
        val transition = rememberInfiniteTransition(label = "micPulse")
        val anim by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.16f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "micScale"
        )
        anim
    } else {
        1.0f
    }

    val bg by animateColorAsState(
        targetValue = if (isListening) TransitColors.Dest else TransitColors.Teal,
        animationSpec = tween(180),
        label = "micBg"
    )

    Box(
        modifier = Modifier.size(46.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(TransitColors.Dest.copy(alpha = 0.24f))
            )
        }
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bg,
            modifier = Modifier
                .size(44.dp)
                .semantics { contentDescription = desc }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isListening) TransitIcons.Stop else TransitIcons.Mic,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun ServiceModeTile(
    label: String,
    icon: ImageVector,
    provider: TransitProvider,
    featured: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val circleBg = if (featured) TransitColors.TealTint else TransitColors.IconBg
    val iconTint = if (featured) TransitColors.Teal else TransitColors.IconTint
    val tileBorder = if (featured) TransitColors.Teal.copy(alpha = 0.22f) else TransitColors.Border.copy(alpha = 0.65f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = TransitColors.Canvas,
        border = BorderStroke(1.dp, tileBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Transport icon circle + crisp corner provider mark
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(circleBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(RoundedCornerShape(6.dp))
                        .background(TransitColors.Canvas)
                        .padding(1.5.dp)
                ) {
                    ProviderLogoBadge(
                        provider = provider,
                        size = 17.dp
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp
                ),
                color = TransitColors.Obsidian,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentTripRow(
    entry: RouteHistoryEntry,
    s: Strings,
    mr: Boolean,
    onClick: () -> Unit
) {
    val origin = if (mr) entry.originNameMr.ifBlank { entry.originNameEn } else entry.originNameEn
    val dest = if (mr) entry.destNameMr.ifBlank { entry.destNameEn } else entry.destNameEn
    val title = "$origin → $dest"
    val subtitle = listOfNotNull(
        entry.fareSummary.takeIf { it.isNotBlank() },
        entry.durationMinutes.takeIf { it > 0 }?.let { s.minutes(it) }
    ).joinToString(" · ")

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.Canvas,
        border = BorderStroke(1.dp, TransitColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = if (subtitle.isBlank()) title else "$title. $subtitle"
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(TransitColors.TealTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TransitIcons.Clock,
                    contentDescription = null,
                    tint = TransitColors.Teal,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.15).sp
                    ),
                    color = TransitColors.Obsidian,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TransitColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = TransitIcons.ArrowForward,
                contentDescription = null,
                tint = HandleIdleColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun PopularDestinationRow(
    dest: PopularDestination,
    mr: Boolean,
    onClick: () -> Unit
) {
    val title = if (mr) dest.titleMr else dest.titleEn
    val subtitle = if (mr) dest.subtitleMr else dest.subtitleEn
    val circleBg = if (dest.featured) TransitColors.TealTint else TransitColors.IconBg
    val iconTint = if (dest.featured) TransitColors.Teal else TransitColors.IconTint

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(circleBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = dest.icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp
                ),
                color = TransitColors.Obsidian,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = TransitColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = TransitIcons.ArrowForward,
            contentDescription = null,
            tint = HandleIdleColor,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun VoiceListeningBanner(
    s: Strings,
    partialText: String,
    onStop: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ListeningBannerTint,
        border = BorderStroke(1.dp, TransitColors.Dest.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = s.listening }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(TransitColors.Dest)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = s.listening,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TransitColors.Dest
                )
                Text(
                    text = partialText.ifBlank { "…" },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = TransitColors.Obsidian,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onStop,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            ) {
                Text(s.stop, color = TransitColors.Dest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            TextButton(
                onClick = onCancel,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            ) {
                Text(s.cancel, color = TransitColors.Muted, fontSize = 12.sp)
            }
        }
    }
}

// =========================================================================
// STEP 2: OPTIONS (Ultra-Clean Ride Picker + Provider Logos + Sticky CTA)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionsStepSheet(
    vm: TransitViewModel,
    st: TransitUiState,
    s: Strings,
    mr: Boolean,
    journeys: List<Journey>,
    selected: Journey?,
    context: Context,
    headerDragModifier: Modifier
) {
    val req = st.request
    val lang = req.language
    var editingRoute by remember { mutableStateOf(false) }
    var hubForOrigin by remember { mutableStateOf(false) }
    var showMoreFilters by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var flightExpanded by remember { mutableStateOf(false) }
    // Hoisted so the USP block keeps its state when LazyColumn recycles the item
    var showAllApps by remember { mutableStateOf(false) }
    var showVehiclePicker by remember { mutableStateOf(false) }

    val originPlace = remember(req.originPlaceId, st.dataset) { vm.currentOriginPlace() }
    val destPlace = remember(req.destinationPlaceId, st.dataset) { vm.currentDestinationPlace() }
    val todayIso = remember { CrowdContext.todayIso() }

    val onRideOptionClick: (RideComparisonOption) -> Unit = { option ->
        when (option.kind) {
            RideOptionKind.SMART_CITY_BUS -> vm.selectBestBusJourneyAndStart()
            RideOptionKind.OWN_VEHICLE -> vm.selectOwnVehicleAndStart()
            RideOptionKind.RAPIDO_BIKE,
            RideOptionKind.RAPIDO_AUTO -> ExternalRideLauncher.openRapido(context, originPlace, destPlace)
            RideOptionKind.OLA_AUTO,
            RideOptionKind.CAB -> ExternalRideLauncher.openOla(context, originPlace, destPlace)
            RideOptionKind.UBER_AUTO -> ExternalRideLauncher.openUber(context, originPlace, destPlace)
        }
    }
    val onPickVehicle: (VehiclePreset) -> Unit = { preset ->
        val current = st.userVehicle
        if (preset != current.preset) {
            vm.setUserVehicle(
                current.copy(
                    preset = preset,
                    customName = "",
                    kmPerLitre = preset.defaultKmPerLitre
                )
            )
        }
        showVehiclePicker = false
    }

    val isAirportDestination = remember(st.showFlightCard, req.destinationPlaceId, destPlace?.id, st.destinationText) {
        st.showFlightCard ||
            req.destinationPlaceId == "place_airport" ||
            destPlace?.id == "place_airport" ||
            st.destinationText.contains("airport", ignoreCase = true) ||
            st.destinationText.contains("विमानतळ")
    }

    val activeFilterCount = remember(req, todayIso) {
        var count = 0
        if (req.wheelchairRequired) count++
        if (req.studentConcession) count++
        if (req.preferLessCrowding) count++
        if (req.maxFareInr != null) count++
        if (req.maxWalkMeters != null) count++
        if (req.allowedModes.size < 3) count++
        if (req.partySize > 1) count++
        if (req.travelDate != todayIso) count++
        if (req.timeMode == TimeMode.ARRIVE_BY) count++
        count
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 0.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Compact Route Summary Row (Back + Origin -> Dest + Swap; top bar drags sheet smoothly!)
            item(key = "route_header", contentType = "route_header") {
                CompactRouteSummary(
                    st = st,
                    s = s,
                    lang = lang,
                    editing = editingRoute,
                    headerDragModifier = headerDragModifier,
                    onBack = vm::backToSearch,
                    onTapOrigin = {
                        hubForOrigin = true
                        editingRoute = !editingRoute
                    },
                    onTapDest = {
                        hubForOrigin = false
                        editingRoute = !editingRoute
                    },
                    onCloseEdit = { editingRoute = false },
                    onFocusOrigin = { hubForOrigin = true },
                    onFocusDest = { hubForOrigin = false },
                    onOriginText = vm::onOriginTextChange,
                    onDestText = vm::onDestinationTextChange,
                    onSelectOrigin = { vm.selectOrigin(it) },
                    onSelectDest = {
                        vm.selectDestination(it)
                        editingRoute = false
                    },
                    onPickTarget = vm::setPickTarget,
                    onSwap = vm::swap,
                    onSelectHub = { key ->
                        vm.selectHub(key, hubForOrigin)
                        if (!hubForOrigin) editingRoute = false
                    }
                )
            }

            // 2. Modern Segmented Control Bar (Cheapest | Comfortable | Fastest) + Circular More Button
            item(key = "segmented_control", contentType = "segmented_control") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ObjectiveSegmentedBar(
                        selected = req.objective,
                        cheapestLabel = s.cheapest,
                        comfortableLabel = s.comfortable,
                        fastestLabel = s.fastest,
                        onSelect = vm::setObjective,
                        modifier = Modifier.weight(1f)
                    )

                    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        val moreBg by animateColorAsState(
                            targetValue = if (showMoreFilters) TransitColors.Obsidian else TransitColors.SurfaceSubtle,
                            animationSpec = tween(160),
                            label = "moreBtnBg"
                        )
                        val moreTint by animateColorAsState(
                            targetValue = if (showMoreFilters) Color.White else TransitColors.IconTint,
                            animationSpec = tween(160),
                            label = "moreBtnTint"
                        )
                        Surface(
                            onClick = { showMoreFilters = !showMoreFilters },
                            shape = CircleShape,
                            color = moreBg,
                            modifier = Modifier
                                .size(42.dp)
                                .semantics {
                                    contentDescription = s.moreFilters
                                    this.selected = showMoreFilters
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = TransitIcons.Sliders,
                                    contentDescription = null,
                                    tint = moreTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (activeFilterCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 2.dp, end = 2.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(TransitColors.Teal)
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activeFilterCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        lineHeight = 10.sp
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 3. Expandable Full Preferences Drawer
            item(key = "more_filters_drawer", contentType = "more_filters_drawer") {
                AnimatedVisibility(
                    visible = showMoreFilters,
                    enter = expandVertically(
                        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(180)),
                    exit = shrinkVertically(
                        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                    ) + fadeOut(tween(140))
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = TransitColors.Canvas,
                        border = BorderStroke(1.dp, TransitColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val timePrefix = if (req.timeMode == TimeMode.DEPART_AT) {
                                if (mr) "निघणे" else "Depart"
                            } else {
                                if (mr) "पोहोचणे" else "Arrive"
                            }
                            Surface(
                                onClick = { showTimeDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                color = TransitColors.Card,
                                border = BorderStroke(1.dp, TransitColors.Border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = TransitIcons.Clock,
                                        contentDescription = null,
                                        tint = TransitColors.Teal,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "$timePrefix · ${formatMinutesOfDay(req.timeMinutesOfDay)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                        color = TransitColors.Obsidian,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = s.changePlace,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TransitColors.Teal
                                    )
                                }
                            }

                            TripContextControls(request = req, vm = vm, mr = mr)

                            FilterSectionLabel(if (mr) "वाहन प्रकार" else "Modes")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChipPill(s.bus, TransitMode.BUS in req.allowedModes) {
                                    vm.toggleMode(TransitMode.BUS)
                                }
                                FilterChipPill(s.walk, TransitMode.WALK in req.allowedModes) {
                                    vm.toggleMode(TransitMode.WALK)
                                }
                                FilterChipPill(
                                    label = if (mr) "ऑटो" else "Auto",
                                    selected = TransitMode.AUTO_RICKSHAW in req.allowedModes
                                ) {
                                    vm.toggleMode(TransitMode.AUTO_RICKSHAW)
                                }
                            }

                            FilterSectionLabel(if (mr) "प्रवासाच्या गरजा" else "Travel preferences")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChipPill(s.stepFree, req.wheelchairRequired) {
                                    vm.setStepFree(!req.wheelchairRequired)
                                }
                                FilterChipPill(
                                    label = if (mr) "कमी कार्यक्रम मार्ग" else "Fewer event hotspots",
                                    selected = req.preferLessCrowding
                                ) {
                                    vm.setPreferLessCrowding(!req.preferLessCrowding)
                                }
                                FilterChipPill(
                                    label = "${s.student} (-67%)",
                                    selected = req.studentConcession
                                ) {
                                    vm.setStudent(!req.studentConcession)
                                }
                            }
                            Text(
                                text = if (mr) "आरोग्याविषयी माहिती आवश्यक नाही. चालण्याची मर्यादा, पायरीविरहित मार्ग किंवा कमी गर्दीचे पर्याय निवडा."
                                else "Health information is optional. Choose walking limits, step-free access or fewer hotspots.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = TransitColors.Muted
                            )

                            FilterSectionLabel(s.budget)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BudgetOptions.forEach { limit ->
                                    FilterChipPill(
                                        label = s.budgetLabel(limit),
                                        selected = req.maxFareInr == limit
                                    ) { vm.setBudget(limit) }
                                }
                            }

                            FilterSectionLabel(s.maxWalk)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MaxWalkOptions.forEach { limit ->
                                    FilterChipPill(
                                        label = s.walkLimitLabel(limit),
                                        selected = req.maxWalkMeters == limit
                                    ) { vm.setMaxWalk(limit) }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "departure_clock") {
                var open by remember { mutableStateOf(false) }
                if (open) BusTimetable { open = false }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showTimeDialog = true }) {
                        Text((if (req.timeMode == TimeMode.ARRIVE_BY) "Arrive by " else "Depart ") +
                            formatMinutesOfDay(req.timeMinutesOfDay))
                    }
                    TextButton(onClick = vm::departNow) { Text(if (mr) "आता" else "Now") }
                    TextButton(onClick = { open = true }) { Text(if (mr) "वेळापत्रक" else "Bus times") }
                }
            }
            if (req.originPlaceId == null) {
                item(key = "pickup_needed") {
                    val locate = rememberLocationPickup(vm)
                    androidx.compose.material3.TextButton(onClick = locate) { Text(if (mr) "माझे ठिकाण वापरा" else "Use current location") }
                }
            }
            if (st.crowdHotspots.isNotEmpty()) {
                item(key = "event_notice") {
                    val event = st.crowdHotspots.first().evidence
                    val name = if (mr) event.titleMr.ifBlank { event.title } else event.title
                    Text("${req.travelDate} · $name · " + (if (mr) "गर्दीची शक्यता" else "Possible crowds"),
                        color = TransitColors.TealDark, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (originPlace != null && destPlace != null && originPlace.id != destPlace.id &&
                TransitMode.AUTO_RICKSHAW in req.allowedModes) {
                item(key = "ride_apps") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (mr) "भाडे आणि वेळ संबंधित अॅपमध्ये तपासा" else "Check fares and times in each app",
                            style = MaterialTheme.typography.titleSmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(TransitProvider.RAPIDO to "Rapido", TransitProvider.OLA_AUTO to "Ola",
                                TransitProvider.UBER to "Uber").forEach { (provider, name) ->
                                val installed = ExternalRideLauncher.installed(context, provider)
                                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                                    color = TransitColors.SurfaceSubtle, enabled = installed, onClick = {
                                        when (provider) {
                                            TransitProvider.RAPIDO -> ExternalRideLauncher.openRapido(context, originPlace, destPlace)
                                            TransitProvider.OLA_AUTO -> ExternalRideLauncher.openOla(context, originPlace, destPlace)
                                            else -> ExternalRideLauncher.openUber(context, originPlace, destPlace)
                                        }
                                    }) {
                                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        ProviderLogoBadge(provider, size = 24.dp)
                                        Text(name, style = MaterialTheme.typography.labelLarge)
                                        if (!installed) Text(if (mr) "इंस्टॉल नाही" else "Not installed",
                                            style = MaterialTheme.typography.labelSmall, color = TransitColors.Muted)
                                    }
                                }
                            }
                        }
                        Text(if (mr) "पिकअप, गंतव्य व वाहन तपासा." else "Confirm pickup, destination and ride type before booking.",
                            style = MaterialTheme.typography.bodySmall, color = TransitColors.Muted)
                    }
                }
            }
            // 4. USP — Multi-app & fuel price comparison, cheapest first, ABOVE THE FOLD
            if (st.rideComparisons.isNotEmpty()) {
                item(key = "all_apps_price_comparison", contentType = "all_apps_price_comparison") {
                    val busTrip = st.planResult?.journeys?.filter { j ->
                        !j.usesAutoEstimate && j.legs.any { it is JourneyLeg.BusLeg }
                    }?.minByOrNull { it.fareMinInr }
                    val bus = busTrip?.legs?.filterIsInstance<JourneyLeg.BusLeg>()?.firstOrNull()
                    if (bus != null && st.rideComparisons.any { it.kind == RideOptionKind.SMART_CITY_BUS }) {
                        val walk = busTrip.legs.takeWhile { it !is JourneyLeg.BusLeg }.sumOf { it.distanceMeters }
                        val stop = if (mr) bus.boardStopNameMr.ifBlank { bus.boardStopNameEn } else bus.boardStopNameEn
                        val access = if (walk == 0) "" else if (mr) "$walk मी चालत · " else "Walk $walk m · "
                        val times = "${formatMinutesOfDay(bus.departMinutes)} → ${formatMinutesOfDay(bus.arriveMinutes)}"
                        val drop = if (mr) bus.alightStopNameMr.ifBlank { bus.alightStopNameEn } else bus.alightStopNameEn
                        Text("${access}${s.bus} ${bus.routeNumber} · $stop → $drop\n" +
                            (if (mr) "अंदाजे " else "Estimated stops & times · ") + times,
                            style = MaterialTheme.typography.bodyMedium, color = TransitColors.TealDark,
                            modifier = Modifier.padding(bottom = 8.dp))
                    }
                    AllAppsPriceComparisonSection(
                        options = st.rideComparisons,
                        vehicle = st.userVehicle,
                        s = s,
                        mr = mr,
                        showAll = showAllApps,
                        onToggleShowAll = { showAllApps = !showAllApps },
                        vehiclePickerOpen = showVehiclePicker,
                        onToggleVehiclePicker = { showVehiclePicker = !showVehiclePicker },
                        onPickVehicle = onPickVehicle,
                        onOptionClick = onRideOptionClick,
                        onOpenOla = { ExternalRideLauncher.openOla(context, originPlace, destPlace) },
                        onOpenUber = { ExternalRideLauncher.openUber(context, originPlace, destPlace) }
                    )
                }
            }

            // 5. Optional Banners + AI Insight
            st.fallbackText?.let { msg ->
                item(key = "options_fallback", contentType = "amber_banner") {
                    CalmAmberBanner(msg)
                }
            }
            if (st.originCandidates.isNotEmpty() || st.destinationCandidates.isNotEmpty()) {
                item(key = "options_clarify", contentType = "clarify_card") {
                    ClarificationCard(
                        s = s,
                        lang = lang,
                        originCandidates = st.originCandidates,
                        destinationCandidates = st.destinationCandidates,
                        onPickOrigin = vm::selectOrigin,
                        onPickDest = vm::selectDestination
                    )
                }
            }
            st.explanation?.let { ex ->
                item(key = "ai_insight", contentType = "ai_insight") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SelectedRowTint,
                        border = BorderStroke(1.dp, TransitColors.Teal.copy(alpha = 0.18f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            Box(
                                Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(TransitColors.Teal)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (mr) ex.headlineMr else ex.headlineEn,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = TransitColors.Obsidian
                                )
                                Text(
                                    text = if (mr) ex.tradeoffNoteMr else ex.tradeoffNoteEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TransitColors.Muted
                                )
                            }
                        }
                    }
                }
            }

            // 6. Detailed transit routes (tap updates map polyline + sticky Start Trip CTA)
            if (journeys.isNotEmpty()) {
                item(key = "transit_routes_header", contentType = "section_header") {
                    Text(
                        text = if (mr) "तपशीलवार बस मार्ग · नकाशावर पाहण्यासाठी टॅप करा"
                        else "Detailed transit routes · tap to preview on map",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.1.sp
                        ),
                        color = TransitColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (st.planning && journeys.isEmpty()) {
                item(key = "planning_spinner", contentType = "planning_spinner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = TransitColors.Teal,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = s.planning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TransitColors.Muted
                        )
                    }
                }
            } else if (journeys.isNotEmpty()) {
                items(
                    items = journeys,
                    key = { it.id },
                    contentType = { "ride_option_row" }
                ) { journey ->
                    val isSelected = journey.id == selected?.id
                    ModernRideOptionRow(
                        journey = journey,
                        s = s,
                        mr = mr,
                        selected = isSelected,
                        onSelect = { vm.selectJourney(journey.id) }
                    )
                }
            } else {
                val plan = st.planResult
                if (plan != null && plan.noJourneyReason != NoJourneyReason.NONE) {
                    item(key = "empty_state", contentType = "empty_state") {
                        HonestEmptyStateCard(
                            reason = plan.noJourneyReason,
                            guidance = if (mr) plan.guidanceMr.ifBlank { plan.guidanceEn } else plan.guidanceEn,
                            req = req,
                            s = s,
                            mr = mr,
                            onCallHelpline = { ExternalRideLauncher.callHelpline(context, s.helplineNumber) },
                            onTurnOffStepFree = { vm.setStepFree(false) },
                            onClearBudget = { vm.setBudget(null) },
                            onClearMaxWalk = { vm.setMaxWalk(null) },
                            onResetFilters = {
                                vm.setPreferLessCrowding(false)
                                vm.updateRequest {
                                    it.copy(
                                        wheelchairRequired = false,
                                        preferLessCrowding = false,
                                        maxFareInr = null,
                                        maxWalkMeters = null,
                                        allowedModes = setOf(
                                            TransitMode.BUS,
                                            TransitMode.WALK,
                                            TransitMode.AUTO_RICKSHAW
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
            }

            // 7. Flights from IXU with ProviderLogoBadge (prominent when Airport/Flight active)
            item(
                key = "flights_ixu",
                contentType = if (isAirportDestination || flightExpanded) "flight_card" else "flight_pill"
            ) {
                if (isAirportDestination || flightExpanded) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SelectedRowTint,
                        border = BorderStroke(1.dp, TransitColors.Teal.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProviderLogoBadge(
                                provider = TransitProvider.FLIGHT_IXU,
                                size = 38.dp
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = s.flightsFromIxu,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = TransitColors.Obsidian,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = s.flightsSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = TransitColors.Muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = { ExternalRideLauncher.openFlightsFromIxu(context, null) },
                                shape = RoundedCornerShape(12.dp),
                                color = TransitColors.Obsidian,
                                modifier = Modifier.height(38.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = s.openFlights,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = TransitIcons.OpenInNew,
                                        contentDescription = null,
                                        tint = TransitColors.OlaLime,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        onClick = { flightExpanded = true },
                        shape = RoundedCornerShape(14.dp),
                        color = TransitColors.Canvas,
                        border = BorderStroke(1.dp, TransitColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProviderLogoBadge(
                                provider = TransitProvider.FLIGHT_IXU,
                                size = 22.dp
                            )
                            Text(
                                text = s.flightsFromIxu,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = TransitColors.Obsidian,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = s.openFlights,
                                style = MaterialTheme.typography.labelMedium,
                                color = TransitColors.Teal,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) {
                                        ExternalRideLauncher.openFlightsFromIxu(context, null)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Quiet honest prototype footnote
            item(key = "prototype_footnote", contentType = "footnote") {
                Text(
                    text = if (mr) "नमुना अंदाज — बस क्रमांक व वेळा प्रवासापूर्वी तपासा. पिवळे बिंदू कार्यक्रमाची ठिकाणे दाखवतात."
                    else "Prototype estimates — confirm bus numbers & times locally. Amber markers mark event hotspots.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = TransitColors.Subtle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 8. Sticky Bottom Action Bar (Crisp porcelain bar + solid Obsidian 54dp Start Trip CTA)
        Surface(
            color = TransitColors.Card,
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(thickness = 0.75.dp, color = TransitColors.SurfaceSubtle)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = vm::startSelectedTrip,
                        enabled = selected != null,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TransitColors.Obsidian,
                            contentColor = Color.White,
                            disabledContainerColor = TransitColors.Obsidian.copy(alpha = 0.30f),
                            disabledContentColor = Color.White.copy(alpha = 0.85f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = s.startTrip,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.15).sp
                            )
                        )
                    }
                }
            }
        }
    }

    if (showTimeDialog) {
        TimeDialog(
            s = s,
            currentMinutes = req.timeMinutesOfDay,
            currentMode = req.timeMode,
            onApply = { mode, minutes ->
                vm.updateRequest { it.copy(timeMode = mode, timeMinutesOfDay = minutes) }
                showTimeDialog = false
            },
            onDismiss = { showTimeDialog = false }
        )
    }
}

@Composable
private fun CompactRouteSummary(
    st: TransitUiState,
    s: Strings,
    lang: AppLanguage,
    editing: Boolean,
    headerDragModifier: Modifier,
    onBack: () -> Unit,
    onTapOrigin: () -> Unit,
    onTapDest: () -> Unit,
    onCloseEdit: () -> Unit,
    onFocusOrigin: () -> Unit,
    onFocusDest: () -> Unit,
    onOriginText: (String) -> Unit,
    onDestText: (String) -> Unit,
    onSelectOrigin: (Place) -> Unit,
    onSelectDest: (Place) -> Unit,
    onPickTarget: (PickTarget) -> Unit,
    onSwap: () -> Unit,
    onSelectHub: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TransitColors.Canvas,
        border = BorderStroke(1.dp, TransitColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(headerDragModifier)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.back,
                        tint = TransitColors.IconTint
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(end = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(TransitColors.Origin)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .height(18.dp)
                            .background(HandleIdleColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(TransitColors.Dest)
                    )
                }

                Column(Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .clickable(role = Role.Button, onClick = onTapOrigin)
                            .semantics { contentDescription = "${s.pickupLabel}: ${st.originText}" },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = st.originText.ifBlank { s.pickupLabel },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = TransitColors.Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(thickness = 0.75.dp, color = TransitColors.SurfaceSubtle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .clickable(role = Role.Button, onClick = onTapDest)
                            .semantics { contentDescription = "${s.dropLabel}: ${st.destinationText}" },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = st.destinationText.ifBlank { s.dropLabel },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.15).sp
                            ),
                            color = TransitColors.Obsidian,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                IconButton(onClick = onSwap, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = TransitIcons.Swap,
                        contentDescription = s.swap,
                        tint = TransitColors.Teal,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = editing,
                enter = expandVertically(
                    spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                ) + fadeIn(tween(180)),
                exit = shrinkVertically(
                    spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                ) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(thickness = 0.75.dp, color = TransitColors.SurfaceSubtle)
                    PlaceField(
                        label = s.pickupLabel,
                        text = st.originText,
                        onText = onOriginText,
                        suggestions = st.originSuggestions,
                        lang = lang,
                        onSelect = onSelectOrigin,
                        onPick = { onPickTarget(PickTarget.ORIGIN) },
                        pickActive = st.pickTarget == PickTarget.ORIGIN,
                        pickDesc = s.pickOnMap,
                        onFocus = onFocusOrigin
                    )
                    PlaceField(
                        label = s.dropLabel,
                        text = st.destinationText,
                        onText = onDestText,
                        suggestions = st.destinationSuggestions,
                        lang = lang,
                        onSelect = onSelectDest,
                        onPick = { onPickTarget(PickTarget.DESTINATION) },
                        pickActive = st.pickTarget == PickTarget.DESTINATION,
                        pickDesc = s.pickOnMap,
                        onFocus = onFocusDest
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        s.hubs.forEach { (key, label) ->
                            Surface(
                                onClick = { onSelectHub(key) },
                                shape = RoundedCornerShape(10.dp),
                                color = TransitColors.Card,
                                border = BorderStroke(1.dp, TransitColors.Border),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TransitColors.Obsidian
                                    )
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onCloseEdit) {
                            Text(s.close, color = TransitColors.Teal, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ObjectiveSegmentedBar(
    selected: RouteObjective,
    cheapestLabel: String,
    comfortableLabel: String,
    fastestLabel: String,
    onSelect: (RouteObjective) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.SurfaceSubtle,
        modifier = modifier.height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SegmentedTabItem(
                label = cheapestLabel,
                active = selected == RouteObjective.CHEAPEST,
                onClick = { onSelect(RouteObjective.CHEAPEST) },
                modifier = Modifier.weight(1f)
            )
            SegmentedTabItem(
                label = comfortableLabel,
                active = selected == RouteObjective.LEAST_WALKING,
                onClick = { onSelect(RouteObjective.LEAST_WALKING) },
                modifier = Modifier.weight(1f)
            )
            SegmentedTabItem(
                label = fastestLabel,
                active = selected == RouteObjective.FASTEST,
                onClick = { onSelect(RouteObjective.FASTEST) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentedTabItem(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (active) TransitColors.Card else Color.Transparent,
        animationSpec = tween(170),
        label = "segTabBg"
    )
    val ink by animateColorAsState(
        targetValue = if (active) TransitColors.Obsidian else TransitColors.Muted,
        animationSpec = tween(170),
        label = "segTabInk"
    )
    val elevation by animateDpAsState(
        targetValue = if (active) 2.dp else 0.dp,
        animationSpec = tween(170),
        label = "segTabElev"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = bg,
        shadowElevation = elevation,
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                this.selected = active
                contentDescription = label
            }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = (-0.1).sp
                ),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModernRideOptionRow(
    journey: Journey,
    s: Strings,
    mr: Boolean,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val ui = remember(journey, mr, s) {
        val hasBus = journey.legs.any { it is JourneyLeg.BusLeg }
        val hasAuto = journey.legs.any { it is JourneyLeg.AutoLeg }
        val busNumbers = journey.legs.filterIsInstance<JourneyLeg.BusLeg>().map { it.routeNumber }.distinct()

        val icon: ImageVector
        val title: String

        when {
            hasBus && hasAuto -> {
                icon = TransitIcons.Bus
                val busStr = if (busNumbers.isNotEmpty()) {
                    if (mr) "बस ${busNumbers.joinToString("+")}" else "Bus ${busNumbers.joinToString("+")}"
                } else s.bus
                title = "$busStr + ${if (mr) "ऑटो" else "Auto"}"
            }
            hasBus -> {
                icon = TransitIcons.Bus
                title = if (busNumbers.isNotEmpty()) {
                    if (mr) "बस ${busNumbers.joinToString(" → ")}" else "Bus ${busNumbers.joinToString(" → ")}"
                } else s.bus
            }
            hasAuto -> {
                icon = TransitIcons.Auto
                title = if (mr) "ऑटो (अंदाजे)" else "Metered auto (estimate)"
            }
            else -> {
                icon = TransitIcons.Walk
                title = s.walk
            }
        }

        val transferText = if (journey.transfers == 0) {
            if (mr) "थेट" else "Direct"
        } else {
            s.transferCount(journey.transfers)
        }
        val walkText = if (mr) "${journey.totalWalkMeters}मी चालणे" else "${journey.totalWalkMeters}m walk"
        val etaWindow = "${formatMinutesOfDay(journey.departMinutes)} – ${formatMinutesOfDay(journey.arriveMinutes)}"
        val subtitle = "$etaWindow · $transferText · $walkText"
        val fareText = if (journey.fareMinInr == journey.fareMaxInr) "₹${journey.fareMinInr}"
        else "₹${journey.fareMinInr}–${journey.fareMaxInr}"
        val durationText = s.minutes(journey.totalDurationMinutes)
        val accessNote = when (journey.accessibilityStatus) {
            AccessibilityStatus.CONFIRMED -> null
            AccessibilityStatus.NOT_ACCESSIBLE -> if (mr) s.accessNo else "Not step-free"
            AccessibilityStatus.UNKNOWN -> if (mr) s.accessUnverified else "Step-free unverified"
        }

        RideOptionUi(
            icon = icon,
            primaryProvider = primaryProviderFor(journey),
            secondaryProvider = secondaryProviderFor(journey),
            title = title,
            etaWindow = etaWindow,
            subtitle = subtitle,
            fareText = fareText,
            durationText = durationText,
            accessNote = accessNote
        )
    }

    val rowBg by animateColorAsState(
        targetValue = if (selected) SelectedRowTint else TransitColors.Card,
        animationSpec = tween(180),
        label = "rideRowBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) TransitColors.Teal else TransitColors.Border,
        animationSpec = tween(180),
        label = "rideRowBorder"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 1.5.dp else 1.dp,
        animationSpec = tween(180),
        label = "rideRowBorderW"
    )
    val rowElevation by animateDpAsState(
        targetValue = if (selected) 3.dp else 0.dp,
        animationSpec = tween(180),
        label = "rideRowElev"
    )
    val iconWellBg by animateColorAsState(
        targetValue = if (selected) TransitColors.Teal else TransitColors.IconBg,
        animationSpec = tween(180),
        label = "rideIconBg"
    )
    val iconWellTint by animateColorAsState(
        targetValue = if (selected) Color.White else TransitColors.IconTint,
        animationSpec = tween(180),
        label = "rideIconTint"
    )
    val durationColor by animateColorAsState(
        targetValue = if (selected) TransitColors.TealDark else TransitColors.Muted,
        animationSpec = tween(180),
        label = "rideDurColor"
    )

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = rowBg,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = rowElevation,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "${ui.title}. ${ui.fareText}, ${ui.durationText}. ${ui.subtitle}."
                this.selected = selected
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left: Harmonized transport mode well + corner ProviderLogoBadge
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(iconWellBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ui.icon,
                            contentDescription = null,
                            tint = iconWellTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(7.dp))
                            .background(rowBg)
                            .padding(1.5.dp)
                    ) {
                        ProviderLogoBadge(
                            provider = ui.primaryProvider,
                            size = 20.dp
                        )
                    }
                }

                // Middle: Bold title + crisp 1-line tabular ETA & transfer metadata
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = ui.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = TransitColors.Obsidian,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ui.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TransitColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right: Paying Price with Company Provider Logo(s) + tabular Duration
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PriceWithProviderBadge(
                        priceText = ui.fareText,
                        provider = ui.primaryProvider,
                        secondaryProvider = ui.secondaryProvider,
                        fontSize = 18.sp,
                        color = TransitColors.Obsidian
                    )
                    Text(
                        text = ui.durationText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = durationColor,
                        maxLines = 1
                    )
                }
            }

            // Optional contextual info (group fare, event advisories, accessibility note)
            if (journey.partySize > 1) {
                GroupTravelSummary(journey, mr)
            }
            if (journey.crowdAdvisories.isNotEmpty()) {
                RouteContextSummary(journey, mr, showSources = false)
            }
            if (selected && ui.accessNote != null) {
                Text(
                    text = ui.accessNote,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = TransitColors.Subtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// =========================================================================
// USP: ALL-APPS PRICE COMPARISON (Bus · Your vehicle · Rapido · Ola · Uber)
// =========================================================================

private const val ALL_APPS_VISIBLE_COUNT = 4
private val VehiclePresetChoices: List<VehiclePreset> = VehiclePreset.values().toList()

private fun formatKmpl(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

private fun vehicleChipLabel(vehicle: UserVehicleProfile, mr: Boolean): String {
    val preset = vehicle.preset
    return when {
        preset == VehiclePreset.NONE -> if (mr) "वाहन जोडा" else "Add vehicle"
        preset.isElectric -> if (mr) "ईव्ही" else "EV"
        else -> {
            val kmpl = vehicle.kmPerLitre.takeIf { it.isFinite() && it > 0.0 } ?: preset.defaultKmPerLitre
            if (mr) "${formatKmpl(kmpl)} किमी/लि" else "${formatKmpl(kmpl)} km/L"
        }
    }
}

private fun vehicleIconFor(preset: VehiclePreset): ImageVector = when (preset) {
    VehiclePreset.CAR_HATCHBACK, VehiclePreset.SUV_V8 -> TransitIcons.Car
    VehiclePreset.EV_SCOOTER -> TransitIcons.Bolt
    else -> TransitIcons.Bike
}

private fun presetPillLabel(preset: VehiclePreset, mr: Boolean): String {
    val name = when (preset) {
        VehiclePreset.COMMUTER_BIKE -> if (mr) "स्कूटर / बाईक" else "Scooter / Bike"
        VehiclePreset.MOTORCYCLE_150 -> if (mr) "१५०–२५० सीसी" else "150–250cc"
        VehiclePreset.HEAVY_BIKE -> if (mr) "हेवी बाईक" else "Heavy bike"
        VehiclePreset.CAR_HATCHBACK -> if (mr) "कार" else "Car"
        VehiclePreset.SUV_V8 -> if (mr) "एसयूव्ही" else "SUV"
        VehiclePreset.EV_SCOOTER -> if (mr) "ईव्ही स्कूटर" else "EV scooter"
        VehiclePreset.NONE -> if (mr) "वाहन नाही" else "No vehicle"
    }
    return if (preset.isElectric || preset == VehiclePreset.NONE || preset.defaultKmPerLitre <= 0.0) name
    else "$name · ${formatKmpl(preset.defaultKmPerLitre)}"
}

private fun providerForRide(kind: RideOptionKind): TransitProvider = when (kind) {
    RideOptionKind.SMART_CITY_BUS -> TransitProvider.SMART_CITY_BUS
    RideOptionKind.OWN_VEHICLE -> TransitProvider.OWN_VEHICLE
    RideOptionKind.RAPIDO_BIKE, RideOptionKind.RAPIDO_AUTO -> TransitProvider.RAPIDO
    RideOptionKind.UBER_AUTO -> TransitProvider.UBER
    RideOptionKind.OLA_AUTO, RideOptionKind.CAB -> TransitProvider.OLA_AUTO
}

private fun ridePriceText(option: RideComparisonOption): String =
    if (option.minFareInr == option.maxFareInr) "₹${option.minFareInr}"
    else "₹${option.minFareInr}–${option.maxFareInr}"

private fun rideMetaLine(option: RideComparisonOption, s: Strings, mr: Boolean, isWinner: Boolean): String {
    val estimatePrefix = if (option.isEstimate && option.kind != RideOptionKind.OWN_VEHICLE) "~" else ""
    val duration = estimatePrefix + s.minutes(option.etaMinutes) + " · ${option.averageKmh} km/h"
    val tag = when (option.kind) {
        RideOptionKind.SMART_CITY_BUS -> {
            val timeEst = option.noteEn.contains("time est.")
            when {
                mr && timeEst -> "अधिकृत टप्पा दर · वेळ अंदाजे"
                mr -> "अधिकृत टप्पा दर"
                timeEst -> "Official slab · time est."
                else -> "Official slab"
            }
        }
        RideOptionKind.OWN_VEHICLE -> {
            val note = if (mr) option.noteMr else option.noteEn
            var base = note.substringBefore(" — ").substringBefore(" · ")
            if (!mr) base = base.replace(" petrol at ", " · ")
            val savings = if (isWinner) null else if (mr) option.savingsNoteMr else option.savingsNoteEn
            listOfNotNull(base.takeIf { it.isNotBlank() }, savings).joinToString(" · ")
        }
        else -> if (mr) "अंदाजे · अ‍ॅपमध्ये थेट दर तपासा" else "Est. · check live fare in app"
    }
    return if (tag.isBlank()) duration else "$duration · $tag"
}

/** Savings headline for the #1 best-economics row (engine note first, else delta vs runner-up). */
private fun winnerSavingsText(options: List<RideComparisonOption>, mr: Boolean): String? {
    val winner = options.firstOrNull() ?: return null
    val engineNote = if (mr) winner.savingsNoteMr else winner.savingsNoteEn
    if (!engineNote.isNullOrBlank() && !engineNote.startsWith("Bus saves") && !engineNote.startsWith("बसने")) {
        return engineNote
    }
    val runnerUp = options.getOrNull(1) ?: return null
    val delta = runnerUp.minFareInr - winner.minFareInr
    if (delta <= 0) return null
    val runnerName = if (mr) runnerUp.titleMr else runnerUp.titleEn
    return if (mr) "$runnerName पेक्षा ₹$delta कमी" else "₹$delta less than $runnerName"
}

@Composable
private fun AllAppsPriceComparisonSection(
    options: List<RideComparisonOption>,
    vehicle: UserVehicleProfile,
    s: Strings,
    mr: Boolean,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    vehiclePickerOpen: Boolean,
    onToggleVehiclePicker: () -> Unit,
    onPickVehicle: (VehiclePreset) -> Unit,
    onOptionClick: (RideComparisonOption) -> Unit,
    onOpenOla: () -> Unit,
    onOpenUber: () -> Unit
) {
    val winnerSavings = remember(options, mr) { winnerSavingsText(options, mr) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header: title + subtitle (left) · vehicle chip (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = if (mr) "सर्वोत्तम दर · सर्व अ‍ॅप्स" else "Compare fares",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = TransitColors.Obsidian,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (mr) "सर्वात स्वस्त प्रथम · समान मार्ग" else "Estimates · lowest first",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = TransitColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            VehicleChip(
                vehicle = vehicle,
                mr = mr,
                open = vehiclePickerOpen,
                onClick = onToggleVehiclePicker
            )
        }

        // Inline 1-row vehicle preset selector (no screen change)
        AnimatedVisibility(
            visible = vehiclePickerOpen,
            enter = expandVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeIn(tween(160)),
            exit = shrinkVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeOut(tween(120))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VehiclePresetChoices.forEach { preset ->
                    FilterChipPill(
                        label = presetPillLabel(preset, mr),
                        selected = preset == vehicle.preset
                    ) { onPickVehicle(preset) }
                }
            }
        }

        // Cheapest-first app price rows
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = TransitColors.Card,
            border = BorderStroke(1.dp, TransitColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, option ->
                    val row: @Composable () -> Unit = {
                        Column(Modifier.fillMaxWidth()) {
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 58.dp),
                                    thickness = 0.75.dp,
                                    color = TransitColors.SurfaceSubtle
                                )
                            }
                            AppPriceRow(
                                option = option,
                                isWinner = index == 0 && options.size > 1,
                                winnerSavings = if (index == 0) winnerSavings else null,
                                s = s,
                                mr = mr,
                                onClick = { onOptionClick(option) },
                                onOpenOla = onOpenOla,
                                onOpenUber = onOpenUber
                            )
                        }
                    }
                    if (index < ALL_APPS_VISIBLE_COUNT) {
                        row()
                    } else {
                        AnimatedVisibility(
                            visible = showAll,
                            enter = expandVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeIn(tween(160)),
                            exit = shrinkVertically(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) + fadeOut(tween(120))
                        ) { row() }
                    }
                }

                if (options.size > ALL_APPS_VISIBLE_COUNT) {
                    HorizontalDivider(thickness = 0.75.dp, color = TransitColors.SurfaceSubtle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .clickable(role = Role.Button, onClick = onToggleShowAll)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (showAll) {
                                if (mr) "कमी दाखवा" else "Show fewer"
                            } else {
                                if (mr) "सर्व ${options.size} पर्याय दाखवा" else "Show all ${options.size} options"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = TransitColors.Teal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleChip(
    vehicle: UserVehicleProfile,
    mr: Boolean,
    open: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (open) TransitColors.Obsidian else TransitColors.SurfaceSubtle,
        animationSpec = tween(160),
        label = "vehicleChipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (open) Color.White else TransitColors.Obsidian,
        animationSpec = tween(160),
        label = "vehicleChipFg"
    )
    val label = vehicleChipLabel(vehicle, mr)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = Modifier
            .heightIn(min = 34.dp)
            .semantics {
                contentDescription = if (mr) "तुमचे वाहन: $label" else "Your vehicle: $label"
                this.selected = open
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = vehicleIconFor(vehicle.preset),
                contentDescription = null,
                tint = if (open) TransitColors.OlaLime else TransitColors.Teal,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AppPriceRow(
    option: RideComparisonOption,
    isWinner: Boolean,
    winnerSavings: String?,
    s: Strings,
    mr: Boolean,
    onClick: () -> Unit,
    onOpenOla: () -> Unit,
    onOpenUber: () -> Unit
) {
    val title = if (mr) option.titleMr else option.titleEn
    val meta = remember(option, mr, isWinner, s) { rideMetaLine(option, s, mr, isWinner) }
    val price = ridePriceText(option)
    val provider = providerForRide(option.kind)
    val isInApp = option.kind == RideOptionKind.SMART_CITY_BUS || option.kind == RideOptionKind.OWN_VEHICLE
    val isCab = option.kind == RideOptionKind.CAB

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isWinner) TransitColors.TealTint else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(title).append(". ").append(price).append(". ").append(meta).append('.')
                    if (isWinner) append(if (mr) " सर्वोत्तम." else " Best value.")
                    winnerSavings?.let { append(' ').append(it).append('.') }
                }
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProviderLogoBadge(provider = provider, size = 36.dp)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                ),
                color = TransitColors.Obsidian,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isWinner) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (mr) "सर्वोत्तम" else "Best value",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TransitColors.Teal)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    if (winnerSavings != null) {
                        Text(
                            text = winnerSavings,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TransitColors.TealDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = TransitColors.Muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PriceWithProviderBadge(
                priceText = price,
                provider = provider,
                secondaryProvider = if (isCab) TransitProvider.UBER else null,
                fontSize = 16.sp,
                color = if (isWinner) TransitColors.TealDark else TransitColors.Obsidian
            )
            if (isCab) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RideLaunchChip(label = "Ola", onClick = onOpenOla)
                    RideLaunchChip(label = "Uber", onClick = onOpenUber)
                }
            } else {
                RideActionBadge(
                    text = if (isInApp) {
                        if (mr) "सुरू करा" else "Start"
                    } else {
                        if (mr) "उघडा" else "Open"
                    },
                    external = !isInApp,
                    emphasized = isWinner
                )
            }
        }
    }
}

@Composable
private fun RideActionBadge(text: String, external: Boolean, emphasized: Boolean) {
    val bg = if (emphasized) TransitColors.Obsidian else TransitColors.SurfaceSubtle
    val fg = if (emphasized) Color.White else TransitColors.Obsidian
    val accent = if (emphasized) TransitColors.OlaLime else TransitColors.Teal
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (!external) {
            Icon(
                imageVector = TransitIcons.PlayArrow,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(11.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            color = fg,
            maxLines = 1
        )
        if (external) {
            Icon(
                imageVector = TransitIcons.OpenInNew,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
private fun RideLaunchChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = TransitColors.SurfaceSubtle,
        modifier = Modifier
            .heightIn(min = 24.dp)
            .semantics { contentDescription = "Open $label" }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TransitColors.Obsidian,
                maxLines = 1
            )
            Icon(
                imageVector = TransitIcons.OpenInNew,
                contentDescription = null,
                tint = TransitColors.Teal,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

// =========================================================================
// SHARED HELPER COMPONENTS (Filters, Empty States, Dialogs, Banners)
// =========================================================================

@Composable
private fun FilterSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = TransitColors.Muted
    )
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) TransitColors.Obsidian else TransitColors.Card,
        animationSpec = tween(160),
        label = "chipBg"
    )
    val ink by animateColorAsState(
        targetValue = if (selected) Color.White else TransitColors.Obsidian,
        animationSpec = tween(160),
        label = "chipInk"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, TransitColors.Border),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = TransitColors.OlaLime,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = ink
            )
        }
    }
}

@Composable
private fun CalmAmberBanner(text: String) {
    Surface(
        color = TransitColors.Warn,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = TransitColors.WarnInk,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = TransitColors.WarnInk
            )
        }
    }
}

@Composable
private fun ClarificationCard(
    s: Strings,
    lang: AppLanguage,
    originCandidates: List<Place>,
    destinationCandidates: List<Place>,
    onPickOrigin: (Place) -> Unit,
    onPickDest: (Place) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.Canvas,
        border = BorderStroke(1.dp, TransitColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = s.clarify,
                style = MaterialTheme.typography.titleSmall,
                color = TransitColors.Obsidian
            )
            if (originCandidates.isNotEmpty()) {
                CandidateRow(s.pickupLabel, originCandidates, lang, onPickOrigin)
            }
            if (destinationCandidates.isNotEmpty()) {
                CandidateRow(s.dropLabel, destinationCandidates, lang, onPickDest)
            }
        }
    }
}

@Composable
private fun CandidateRow(label: String, places: List<Place>, lang: AppLanguage, onPick: (Place) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = TransitColors.Muted
        )
        places.forEach { p ->
            Surface(
                onClick = { onPick(p) },
                shape = RoundedCornerShape(10.dp),
                color = TransitColors.TealTint,
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = p.displayName(lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = TransitColors.TealDark
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceField(
    label: String,
    text: String,
    onText: (String) -> Unit,
    suggestions: List<Place>,
    lang: AppLanguage,
    onSelect: (Place) -> Unit,
    onPick: () -> Unit,
    pickActive: Boolean,
    pickDesc: String,
    onFocus: () -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = onText,
                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = TransitColors.Card,
                    unfocusedContainerColor = TransitColors.Card,
                    focusedBorderColor = TransitColors.Teal,
                    unfocusedBorderColor = TransitColors.Border,
                    focusedLabelColor = TransitColors.Teal
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .onFocusChanged { if (it.isFocused) onFocus() }
                    .semantics { contentDescription = label }
            )
            IconButton(onClick = onPick, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Default.Place,
                    contentDescription = "$pickDesc: $label",
                    tint = if (pickActive) TransitColors.Teal else TransitColors.Muted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        suggestions.forEach { p ->
            Text(
                text = p.displayName(lang),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TransitColors.Obsidian,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable(role = Role.Button) { onSelect(p) }
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            )
            HorizontalDivider(thickness = 0.75.dp, color = TransitColors.SurfaceSubtle)
        }
    }
}

@Composable
private fun HonestEmptyStateCard(
    reason: NoJourneyReason,
    guidance: String,
    req: JourneyRequest,
    s: Strings,
    mr: Boolean,
    onCallHelpline: () -> Unit,
    onTurnOffStepFree: () -> Unit,
    onClearBudget: () -> Unit,
    onClearMaxWalk: () -> Unit,
    onResetFilters: () -> Unit
) {
    val isStepFreeBlock = reason == NoJourneyReason.NO_VERIFIED_STEP_FREE
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TransitColors.Canvas,
        border = BorderStroke(1.dp, TransitColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = s.noJourney,
                style = MaterialTheme.typography.titleMedium,
                color = TransitColors.Obsidian
            )
            if (guidance.isNotBlank()) {
                Text(
                    text = guidance,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = TransitColors.Muted
                )
            }

            Surface(
                onClick = onCallHelpline,
                shape = RoundedCornerShape(12.dp),
                color = if (isStepFreeBlock) TransitColors.Warn else TransitColors.Card,
                border = if (isStepFreeBlock) null else BorderStroke(1.dp, TransitColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = TransitIcons.Phone,
                        contentDescription = null,
                        tint = if (isStepFreeBlock) TransitColors.WarnInk else TransitColors.Teal,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "${s.helpline}: ${s.helplineNumber}",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                        color = if (isStepFreeBlock) TransitColors.WarnInk else TransitColors.Obsidian,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (mr) "कॉल करा" else "Call",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isStepFreeBlock) TransitColors.WarnInk else TransitColors.Teal
                    )
                }
            }

            when {
                isStepFreeBlock && req.wheelchairRequired -> {
                    OutlinedButton(
                        onClick = onTurnOffStepFree,
                        border = BorderStroke(1.dp, TransitColors.Teal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                    ) {
                        Text(s.turnOffStepFree, color = TransitColors.Teal, fontWeight = FontWeight.SemiBold)
                    }
                }

                reason == NoJourneyReason.EXCEEDS_BUDGET && req.maxFareInr != null -> {
                    OutlinedButton(
                        onClick = onClearBudget,
                        border = BorderStroke(1.dp, TransitColors.Teal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                    ) {
                        Text(
                            text = if (mr) "बजेट मर्यादा काढा" else "Clear budget limit",
                            color = TransitColors.Teal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                reason == NoJourneyReason.EXCEEDS_WALK_LIMIT && req.maxWalkMeters != null -> {
                    OutlinedButton(
                        onClick = onClearMaxWalk,
                        border = BorderStroke(1.dp, TransitColors.Teal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                    ) {
                        Text(
                            text = if (mr) "चालण्याची मर्यादा काढा" else "Clear walk limit",
                            color = TransitColors.Teal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                req.wheelchairRequired || req.preferLessCrowding || req.maxFareInr != null ||
                    req.maxWalkMeters != null || req.allowedModes.size < 3 -> {
                    OutlinedButton(
                        onClick = onResetFilters,
                        border = BorderStroke(1.dp, TransitColors.Teal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                    ) {
                        Text(
                            text = if (mr) "फिल्टर रीसेट करा" else "Reset filters",
                            color = TransitColors.Teal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TimeDialog(
    s: Strings,
    currentMinutes: Int,
    currentMode: TimeMode,
    onApply: (TimeMode, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(currentMode) }
    val state = rememberTimePickerState(
        initialHour = currentMinutes / 60,
        initialMinute = currentMinutes % 60,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TransitColors.Card,
        title = {
            Text(
                text = s.pickTime,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TransitColors.Obsidian
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TransitColors.SurfaceSubtle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                    ) {
                        listOf(TimeMode.DEPART_AT to s.departAt, TimeMode.ARRIVE_BY to s.arriveBy).forEach { (m, label) ->
                            val active = mode == m
                            Surface(
                                onClick = { mode = m },
                                shape = RoundedCornerShape(9.dp),
                                color = if (active) TransitColors.Card else Color.Transparent,
                                shadowElevation = if (active) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .semantics { selected = active }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) TransitColors.Obsidian else TransitColors.Muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetTimeMinutes.forEach { m ->
                        Surface(
                            onClick = { onApply(mode, m) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (m == currentMinutes) TransitColors.Obsidian else TransitColors.SurfaceSubtle,
                            modifier = Modifier.height(34.dp)
                        ) {
                            Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "%02d:%02d".format(m / 60, m % 60),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (m == currentMinutes) Color.White else TransitColors.Obsidian
                                )
                            }
                        }
                    }
                }

                Text(
                    text = s.customTime,
                    style = MaterialTheme.typography.labelMedium,
                    color = TransitColors.Muted
                )
                TimeInput(state = state)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(mode, state.hour * 60 + state.minute) },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(s.ok, color = TransitColors.Teal, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(s.cancel, color = TransitColors.Muted)
            }
        }
    )
}
