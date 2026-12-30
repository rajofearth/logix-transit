package com.logix.transit.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.logix.transit.domain.AccessibilityStatus
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.NoJourneyReason
import com.logix.transit.domain.Place
import com.logix.transit.domain.RouteObjective
import com.logix.transit.domain.TimeMode
import com.logix.transit.domain.TransitMode
import com.logix.transit.domain.formatMinutesOfDay
import com.logix.transit.map.TransitMapView
import com.logix.transit.ui.theme.TransitColors

// Local lightweight Swiss vector glyphs (no material-icons-extended, zero deprecations)
private val ArrowForwardGlyph: ImageVector by lazy {
    ImageVector.Builder("ArrowForwardGlyph", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            addPathNodes("M12,4l-1.41,1.41L16.17,11H4v2h12.17l-5.58,5.59L12,20l8,-8z"),
            fill = SolidColor(Color.Black)
        )
    }.build()
}

private val SlidersGlyph: ImageVector by lazy {
    ImageVector.Builder("SlidersGlyph", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            addPathNodes("M3,17v2h6v-2H3zM3,5v2h10V5H3zM13,21v-2h8v-2h-8v-2h-2v6h2zM7,9v2H3v2h4v2h2V9H7zM21,13v-2H11v2h10zM15,9h2V7h4V5h-4V3h-2v6z"),
            fill = SolidColor(Color.Black)
        )
    }.build()
}

private val ClockGlyph: ImageVector by lazy {
    ImageVector.Builder("ClockGlyph", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            addPathNodes("M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8zM12.5,7H11v6l5.25,3.15 0.75,-1.23 -4.5,-2.67z"),
            fill = SolidColor(Color.Black)
        )
    }.build()
}

private val HairlineColor = Color(0xFFE4E9EF)
private val SelectedCardTint = Color(0xFFF0FAF8)
private val HandleColor = Color(0xFFD1D5DB)
private val OfflineDotColor = Color(0xFF98A2B3)
private val SoftPillBg = Color(0xFFF3F4F6)
private val SegmentedTrackBg = Color(0xFFF1F3F5)
private val UnselectedCardBg = Color(0xFFF5F6F8)
private val UnselectedCtaBg = Color(0xFFE8EBEF)
private val BudgetOptions: List<Int?> = listOf(null, 10, 15, 25, 50)
private val MaxWalkOptions: List<Int?> = listOf(null, 400, 800)
private val PresetTimeMinutes: List<Int> = listOf(510, 540, 660, 840, 1080, 1350, 1410)

@Composable
fun HomeScreen(vm: TransitViewModel) {
    val st by vm.state.collectAsState()
    val lang = st.request.language
    val s = remember(lang) { Strings(lang) }
    var mapExpanded by remember { mutableStateOf(true) }
    var showKeyDialog by remember { mutableStateOf(false) }

    val journeys = st.planResult?.journeys ?: emptyList()
    val selected = remember(journeys, st.selectedJourneyId) {
        journeys.firstOrNull { it.id == st.selectedJourneyId }
    }
    val detail = remember(journeys, st.detailJourneyId) {
        journeys.firstOrNull { it.id == st.detailJourneyId }
    }
    val crowdHotspots = remember(st.crowdHotspots, selected) {
        (st.crowdHotspots + selected?.crowdAdvisories.orEmpty().map { it.hotspot })
            .distinctBy { it.evidence.id }
    }

    BackHandler(enabled = detail != null || st.activeTab != AppTab.PLAN) {
        if (detail != null) vm.closeDetail() else vm.selectTab(AppTab.PLAN)
    }

    val originPlace = remember(st.dataset, st.request.originPlaceId) {
        st.dataset?.placesById?.get(st.request.originPlaceId)
    }
    val destPlace = remember(st.dataset, st.request.destinationPlaceId) {
        st.dataset?.placesById?.get(st.request.destinationPlaceId)
    }
    val routeTitle = remember(originPlace, destPlace, lang) {
        if (originPlace != null && destPlace != null) {
            "${originPlace.displayName(lang)} → ${destPlace.displayName(lang)}"
        } else ""
    }

    LaunchedEffect(detail?.id, st.accessibilityPrefs.autoReadSteps) {
        val d = detail
        if (d != null && st.accessibilityPrefs.autoReadSteps) {
            vm.speech.speakJourney(d, lang)
        }
    }

    val baseDensity = LocalDensity.current
    val effectiveDensity = remember(baseDensity, st.accessibilityPrefs.largeText) {
        if (st.accessibilityPrefs.largeText) {
            Density(baseDensity.density, fontScale = (baseDensity.fontScale * 1.18f).coerceAtMost(1.6f))
        } else {
            baseDensity
        }
    }

    CompositionLocalProvider(LocalDensity provides effectiveDensity) {
    Column(
        Modifier
            .fillMaxSize()
            .background(TransitColors.Card)
    ) {
        AnimatedContent(
            targetState = st.activeTab,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { if (forward) it / 8 else -it / 8 })
                    .togetherWith(fadeOut(tween(140)) + slideOutHorizontally(tween(160)) { if (forward) -it / 10 else it / 10 })
            },
            label = "mainTabs"
        ) { tab ->
            when (tab) {
                AppTab.LINES -> Column(
                    Modifier
                        .fillMaxSize()
                        .background(TransitColors.Canvas)
                        .statusBarsPadding()
                ) {
                    LinesScreen(
                        dataset = st.dataset,
                        language = lang,
                        onPlanRoute = vm::planBetweenStops,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                AppTab.TRIPS -> Column(
                    Modifier
                        .fillMaxSize()
                        .background(TransitColors.Canvas)
                        .statusBarsPadding()
                ) {
                    TripsAndBookingScreen(
                        savedTrips = st.savedTrips,
                        dataset = st.dataset,
                        language = lang,
                        hasApiKey = st.hasApiKey,
                        onOpenSavedTrip = vm::openSavedTrip,
                        onRemoveSavedTrip = vm::removeSavedTrip,
                        onOpenApiKey = { showKeyDialog = true },
                        onLanguageChange = vm::setLanguage,
                        routeTitle = routeTitle,
                        userVehicle = st.userVehicle,
                        rideComparisons = st.rideComparisons,
                        onVehicleChange = vm::setUserVehicle,
                        routeHistory = st.routeHistory,
                        onOpenHistory = vm::openHistoryEntry,
                        onClearHistory = vm::clearRouteHistory,
                        accessibilityPrefs = st.accessibilityPrefs,
                        onAccessibilityChange = vm::setAccessibilityPrefs,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                AppTab.PLAN -> BoxWithConstraints(Modifier.fillMaxSize()) {
                    val targetMapHeight = if (mapExpanded && detail == null) maxHeight * 0.37f else maxHeight * 0.23f
                    val mapHeight by animateDpAsState(
                        targetValue = targetMapHeight,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                        label = "mapHeight"
                    )
                    val sheetOverlap = 24.dp

                    Box(Modifier.fillMaxSize()) {
                        // Full-bleed edge-to-edge MapLibre canvas all the way under status bar
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(mapHeight + sheetOverlap)
                        ) {
                            TransitMapView(
                                modifier = Modifier.fillMaxSize(),
                                journeys = journeys,
                                selectedJourney = selected,
                                is3dEnabled = st.is3dEnabled,
                                recenterTrigger = st.recenterTick,
                                mapPickMode = st.pickTarget != PickTarget.NONE,
                                onMapTap = vm::onMapPicked,
                                crowdHotspots = crowdHotspots
                            )

                            // Top-right minimal chrome: ONLY 1-tap language circle + compact API key circle
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .statusBarsPadding()
                                    .padding(top = 8.dp, end = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FloatingMapCircle(
                                    onClick = {
                                        vm.setLanguage(if (lang == AppLanguage.EN) AppLanguage.MR else AppLanguage.EN)
                                    },
                                    desc = s.switchLanguage
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) "म" else "EN",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TransitColors.Ink
                                    )
                                }

                                FloatingMapCircle(
                                    onClick = { showKeyDialog = true },
                                    desc = if (st.hasApiKey) s.apiKeySaved else s.apiKeyMissing
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            TransitIcons.Key,
                                            contentDescription = null,
                                            tint = TransitColors.Ink,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Box(
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (st.hasApiKey) TransitColors.Origin else OfflineDotColor)
                                        )
                                    }
                                }
                            }

                            // Bottom-right sleek floating map controls (3D/2D + Recenter)
                            Column(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 12.dp, bottom = sheetOverlap + 6.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                FloatingMapCircle(
                                    onClick = vm::toggle3d,
                                    desc = s.toggle3dDesc,
                                    selected = st.is3dEnabled
                                ) {
                                    Text(
                                        text = if (st.is3dEnabled) s.map2d else s.map3d,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (st.is3dEnabled) Color.White else TransitColors.Ink
                                    )
                                }
                                FloatingMapCircle(
                                    onClick = vm::recenter,
                                    desc = s.recenter
                                ) {
                                    Icon(
                                        TransitIcons.MyLocation,
                                        contentDescription = null,
                                        tint = TransitColors.Ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Active map-pick prompt
                            if (st.pickTarget != PickTarget.NONE) {
                                Surface(
                                    color = TransitColors.Ink,
                                    shape = RoundedCornerShape(999.dp),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = sheetOverlap + 12.dp)
                                ) {
                                    Text(
                                        text = s.tapMapToPick,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }

                            // Ultra-subtle map attribution (no clunky white box)
                            Text(
                                text = "© OpenStreetMap",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = TransitColors.Ink.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 12.dp, bottom = sheetOverlap + 6.dp)
                            )
                        }

                        // Pure white floating bottom sheet (28dp radius, tight top rhythm)
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = mapHeight),
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                            color = TransitColors.Card,
                            shadowElevation = 16.dp
                        ) {
                            Column(Modifier.fillMaxSize()) {
                                // Clean tight drag handle (tappable to toggle map size)
                                val handleDesc = if (mapExpanded) s.collapseMap else s.expandMap
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = handleDesc
                                        ) { mapExpanded = !mapExpanded }
                                        .padding(top = 10.dp, bottom = 6.dp)
                                        .semantics { contentDescription = handleDesc },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        Modifier
                                            .width(36.dp)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(HandleColor)
                                    )
                                }

                                when {
                                    st.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(
                                                color = TransitColors.Teal,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                s.loading,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TransitColors.Muted
                                            )
                                        }
                                    }

                                    else -> AnimatedContent(
                                        targetState = detail,
                                        transitionSpec = {
                                            val opening = targetState != null
                                            (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { if (opening) it / 6 else -it / 6 })
                                                .togetherWith(fadeOut(tween(140)))
                                        },
                                        label = "planOrDetail"
                                    ) { activeDetail ->
                                        if (activeDetail != null) {
                                            JourneyDetailScreen(
                                                journey = activeDetail,
                                                dataset = st.dataset,
                                                language = lang,
                                                speechController = vm.speech,
                                                onBack = vm::closeDetail,
                                                partySize = st.request.partySize,
                                                originPlace = originPlace,
                                                destPlace = destPlace,
                                                rideComparisons = st.rideComparisons
                                            )
                                        } else {
                                            PlannerPane(
                                                vm = vm,
                                                st = st,
                                                s = s,
                                                journeys = journeys
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dedicated non-overlapping floating dark pill dock slot on pure white
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(TransitColors.Card)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            BottomNavBar(
                activeTab = st.activeTab,
                mr = lang == AppLanguage.MR,
                savedCount = st.savedTrips.size,
                onSelect = vm::selectTab
            )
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
}

@Composable
private fun FloatingMapCircle(
    onClick: () -> Unit,
    desc: String,
    selected: Boolean = false,
    content: @Composable () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) TransitColors.Ink else Color.White.copy(alpha = 0.94f),
        label = "floatingCircleBg"
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = desc
                this.selected = selected
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = bg,
            shadowElevation = 4.dp,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) { content() }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlannerPane(
    vm: TransitViewModel,
    st: TransitUiState,
    s: Strings,
    journeys: List<Journey>
) {
    val speechState by vm.speech.state.collectAsState()
    val isListening = speechState.isListening
    val partial = speechState.partialText
    val speechError = speechState.errorMessage
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var micDenied by remember { mutableStateOf(false) }
    var editingRoute by remember { mutableStateOf(false) }
    var hubForOrigin by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micDenied = !granted
        if (granted) vm.startVoice()
    }

    val req = st.request
    val lang = req.language
    val mr = lang == AppLanguage.MR

    val activeFilterCount = remember(req) {
        var count = 0
        if (req.wheelchairRequired) count++
        if (req.studentConcession) count++
        if (req.preferLessCrowding) count++
        if (req.maxFareInr != null) count++
        if (req.maxWalkMeters != null) count++
        if (req.allowedModes.size < 3) count++
        count
    }

    val isSaved = remember(st.savedTrips, req.originPlaceId, req.destinationPlaceId) {
        st.savedTrips.any { it.originId == req.originPlaceId && it.destinationId == req.destinationPlaceId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Unified 56dp Route + Voice + AI Bar (expands smoothly for AI query + From/To + hubs + Bookmark)
        item(key = "unified_route_bar") {
            Column(Modifier.fillMaxWidth()) {
                UnifiedRouteVoiceBar(
                    st = st,
                    s = s,
                    lang = lang,
                    mr = mr,
                    editing = editingRoute,
                    isListening = isListening,
                    isSaved = isSaved,
                    onToggleEdit = { editingRoute = !editingRoute },
                    onCloseEdit = {
                        focusManager.clearFocus()
                        editingRoute = false
                    },
                    onQueryChange = vm::onQueryChange,
                    onSubmitQuery = {
                        focusManager.clearFocus()
                        vm.submitQuery()
                        editingRoute = false
                    },
                    onMicClick = {
                        if (isListening) {
                            vm.speech.stopListening()
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED
                        ) {
                            vm.startVoice()
                        } else {
                            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSwap = vm::swap,
                    onToggleSave = vm::toggleSaveCurrentTrip,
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
                    onSelectHub = { key ->
                        vm.selectHub(key, hubForOrigin)
                        if (!hubForOrigin) editingRoute = false
                    }
                )

                // Active Voice Listening Bar (inline inside item so zero phantom gap when hidden)
                AnimatedVisibility(
                    visible = isListening,
                    enter = expandVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)) + fadeIn(),
                    exit = shrinkVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)) + fadeOut()
                ) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFFF5F5),
                            border = BorderStroke(1.dp, TransitColors.Dest),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = s.listening }
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(TransitColors.Dest)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = s.listening,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TransitColors.Dest
                                    )
                                    Text(
                                        text = partial.ifBlank { "…" },
                                        fontSize = 13.sp,
                                        color = TransitColors.Ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = { vm.speech.stopListening() },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                                ) {
                                    Text(s.stop, color = TransitColors.Dest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                TextButton(
                                    onClick = { vm.speech.cancelListening() },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                                ) {
                                    Text(s.cancel, color = TransitColors.Muted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Honest Banners (Mic / Fallback / Ambiguity)
        if (micDenied || speechError != null) {
            item(key = "mic_banner") {
                CalmAmberBanner(if (micDenied) s.micPermissionDenied else speechError.orEmpty())
            }
        }
        st.fallbackText?.let { msg ->
            item(key = "fallback_banner") {
                CalmAmberBanner(msg)
            }
        }
        if (st.originCandidates.isNotEmpty() || st.destinationCandidates.isNotEmpty()) {
            item(key = "clarify_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TransitColors.Card,
                    border = BorderStroke(1.dp, TransitColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.clarify, style = MaterialTheme.typography.titleSmall, color = TransitColors.Ink)
                        if (st.originCandidates.isNotEmpty()) {
                            CandidateRow(s.origin, st.originCandidates, lang, vm::selectOrigin)
                        }
                        if (st.destinationCandidates.isNotEmpty()) {
                            CandidateRow(s.destination, st.destinationCandidates, lang, vm::selectDestination)
                        }
                    }
                }
            }
        }

        // 3. Non-clipping Apple-style 3-Segment Objective Track + Clock & Sliders Icon Buttons + Filters Drawer
        item(key = "control_strip") {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 3-segment objective track (equal weight, NEVER clips, NEVER scrolls)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SegmentedTrackBg,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ObjectiveSegment(
                                label = s.cheapest,
                                selected = req.objective == RouteObjective.CHEAPEST,
                                onClick = { vm.setObjective(RouteObjective.CHEAPEST) },
                                modifier = Modifier.weight(1f)
                            )
                            ObjectiveSegment(
                                label = s.fastest,
                                selected = req.objective == RouteObjective.FASTEST,
                                onClick = { vm.setObjective(RouteObjective.FASTEST) },
                                modifier = Modifier.weight(1f)
                            )
                            ObjectiveSegment(
                                label = s.leastWalk,
                                selected = req.objective == RouteObjective.LEAST_WALKING,
                                onClick = { vm.setObjective(RouteObjective.LEAST_WALKING) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Compact Clock icon button -> TimeDialog
                    Surface(
                        onClick = { showTime = true },
                        shape = RoundedCornerShape(14.dp),
                        color = SegmentedTrackBg,
                        modifier = Modifier
                            .size(42.dp)
                            .semantics {
                                contentDescription = "${s.pickTime}: ${formatMinutesOfDay(req.timeMinutesOfDay)}"
                            }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                ClockGlyph,
                                contentDescription = null,
                                tint = TransitColors.Ink,
                                modifier = Modifier.size(19.dp)
                            )
                            if (req.timeMode == TimeMode.ARRIVE_BY) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(TransitColors.Teal)
                                )
                            }
                        }
                    }

                    // Compact Sliders icon button -> Filters drawer (with #0F766E badge dot when activeFilterCount > 0)
                    Surface(
                        onClick = { showFilters = !showFilters },
                        shape = RoundedCornerShape(14.dp),
                        color = if (showFilters) TransitColors.Ink else SegmentedTrackBg,
                        modifier = Modifier
                            .size(42.dp)
                            .semantics {
                                contentDescription = "Options"
                                selected = showFilters
                            }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                SlidersGlyph,
                                contentDescription = null,
                                tint = if (showFilters) Color.White else TransitColors.Ink,
                                modifier = Modifier.size(19.dp)
                            )
                            if (activeFilterCount > 0) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(7.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(TransitColors.Teal)
                                        .border(
                                            1.dp,
                                            if (showFilters) TransitColors.Ink else SegmentedTrackBg,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }

                // Expandable Preferences Drawer (inline so zero phantom gap when closed)
                AnimatedVisibility(
                    visible = showFilters,
                    enter = expandVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)) + fadeIn(),
                    exit = shrinkVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)) + fadeOut()
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = UnselectedCardBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TripContextControls(request = req, vm = vm, mr = mr)

                                // Modes
                                FilterSectionLabel(if (mr) "वाहन प्रकार" else "Modes")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterOptionPill(s.bus, TransitMode.BUS in req.allowedModes) {
                                        vm.toggleMode(TransitMode.BUS)
                                    }
                                    FilterOptionPill(s.walk, TransitMode.WALK in req.allowedModes) {
                                        vm.toggleMode(TransitMode.WALK)
                                    }
                                    FilterOptionPill(s.autoEst, TransitMode.AUTO_RICKSHAW in req.allowedModes) {
                                        vm.toggleMode(TransitMode.AUTO_RICKSHAW)
                                    }
                                }

                                // Optional functional needs
                                FilterSectionLabel(if (mr) "प्रवासाच्या ऐच्छिक गरजा" else "Optional travel needs")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterOptionPill(s.stepFree, req.wheelchairRequired) {
                                        vm.setStepFree(!req.wheelchairRequired)
                                    }
                                    FilterOptionPill(
                                        label = if (mr) "नोंदवलेले कार्यक्रम कमी असलेला मार्ग" else "Prefer fewer known event hotspots",
                                        selected = req.preferLessCrowding
                                    ) { vm.setPreferLessCrowding(!req.preferLessCrowding) }
                                    FilterOptionPill(
                                        label = "${s.student} (-67%)",
                                        selected = req.studentConcession
                                    ) {
                                        vm.setStudent(!req.studentConcession)
                                    }
                                }
                                Text(
                                    text = if (mr) "आरोग्याविषयी माहिती देणे आवश्यक नाही. चालण्याची मर्यादा, पायरीविरहित मार्ग किंवा कमी गर्दीचे पर्याय निवडा."
                                    else "Health information is optional. Choose walking limits, step-free access or less crowding; no diagnosis needed.",
                                    color = TransitColors.Muted,
                                    fontSize = 11.sp
                                )

                                // Budget
                                FilterSectionLabel(s.budget)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    BudgetOptions.forEach { limit ->
                                        FilterOptionPill(
                                            label = s.budgetLabel(limit),
                                            selected = req.maxFareInr == limit
                                        ) { vm.setBudget(limit) }
                                    }
                                }

                                // Max Walk
                                FilterSectionLabel(s.maxWalk)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MaxWalkOptions.forEach { limit ->
                                        FilterOptionPill(
                                            label = s.walkLimitLabel(limit),
                                            selected = req.maxWalkMeters == limit
                                        ) { vm.setMaxWalk(limit) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Grounded Gemini Recommendation Strip (never overrides engine numbers)
        st.explanation?.let { ex ->
            item(key = "ai_explanation") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TransitColors.Card,
                    border = BorderStroke(1.dp, TransitColors.Border),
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
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = s.aiInsight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TransitColors.Teal,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ex.modelUsed.isNotBlank()) {
                                    Surface(
                                        color = TransitColors.SurfaceSubtle,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = ex.modelUsed,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TransitColors.Muted,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (mr) ex.headlineMr else ex.headlineEn,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TransitColors.Ink
                            )
                            Text(
                                text = if (mr) ex.tradeoffNoteMr else ex.tradeoffNoteEn,
                                fontSize = 12.sp,
                                color = TransitColors.Muted
                            )
                        }
                    }
                }
            }
        }

        // 5. Breathing Dribbble 2-Zone Route Cards
        val plan = st.planResult
        if (journeys.isNotEmpty()) {
            items(journeys, key = { it.id }) { j ->
                val isSelected = j.id == st.selectedJourneyId
                JourneyCard(
                    j = j,
                    s = s,
                    mr = mr,
                    selected = isSelected,
                    onClickCard = {
                        if (isSelected) vm.openDetail(j.id) else vm.selectJourney(j.id)
                    },
                    onDetail = { vm.openDetail(j.id) }
                )
            }
        } else if (plan != null && plan.noJourneyReason != NoJourneyReason.NONE) {
            item(key = "empty_state") {
                HonestEmptyStateCard(
                    reason = plan.noJourneyReason,
                    guidance = if (mr) plan.guidanceMr.ifBlank { plan.guidanceEn } else plan.guidanceEn,
                    req = req,
                    s = s,
                    mr = mr,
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

    if (showTime) {
        TimeDialog(
            s = s,
            currentMinutes = req.timeMinutesOfDay,
            currentMode = req.timeMode,
            onApply = { mode, minutes ->
                vm.updateRequest { it.copy(timeMode = mode, timeMinutesOfDay = minutes) }
                showTime = false
            },
            onDismiss = { showTime = false }
        )
    }
}

@Composable
private fun UnifiedRouteVoiceBar(
    st: TransitUiState,
    s: Strings,
    lang: AppLanguage,
    mr: Boolean,
    editing: Boolean,
    isListening: Boolean,
    isSaved: Boolean,
    onToggleEdit: () -> Unit,
    onCloseEdit: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onMicClick: () -> Unit,
    onSwap: () -> Unit,
    onToggleSave: () -> Unit,
    onFocusOrigin: () -> Unit,
    onFocusDest: () -> Unit,
    onOriginText: (String) -> Unit,
    onDestText: (String) -> Unit,
    onSelectOrigin: (Place) -> Unit,
    onSelectDest: (Place) -> Unit,
    onPickTarget: (PickTarget) -> Unit,
    onSelectHub: (String) -> Unit
) {
    val routeTitle = "${st.originText.ifBlank { s.origin }} → ${st.destinationText.ifBlank { s.destination }}"
    val subline = when {
        st.planning -> s.planning
        mr -> "AI विचारा, शोधा किंवा मार्ग बदला"
        else -> "Ask AI, search, or edit route"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SoftPillBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Single compact 56dp unified Route + Voice + Swap bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mini green -> red route dot connector
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(end = 10.dp)
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(TransitColors.Origin)
                    )
                    Box(
                        Modifier
                            .width(1.5.dp)
                            .height(12.dp)
                            .background(HandleColor)
                    )
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(TransitColors.Dest)
                    )
                }

                // Tappable route summary + AI prompt subline
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(role = Role.Button, onClick = onToggleEdit)
                        .semantics { contentDescription = "$routeTitle. $subline" },
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = routeTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TransitColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subline,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = TransitColors.Subtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Inline 44dp Mic button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onMicClick)
                        .semantics { contentDescription = s.mic },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        TransitIcons.Mic,
                        contentDescription = null,
                        tint = if (isListening) TransitColors.Dest else TransitColors.Ink,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // Inline 44dp Swap button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onSwap)
                        .semantics { contentDescription = s.swap },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        TransitIcons.Swap,
                        contentDescription = null,
                        tint = TransitColors.Muted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Smooth expandable editor: AI natural-language search + From/To + hubs + Bookmark + Done
            AnimatedVisibility(
                visible = editing,
                enter = expandVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)) + fadeOut()
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = HairlineColor)

                    // Natural-language AI input with inline Clear + solid #111318 Go button
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TransitColors.Card,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = TransitColors.Muted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (st.queryText.isEmpty()) {
                                    Text(
                                        text = s.searchHint,
                                        fontSize = 14.sp,
                                        color = TransitColors.Subtle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = st.queryText,
                                    onValueChange = onQueryChange,
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TransitColors.Ink
                                    ),
                                    cursorBrush = SolidColor(TransitColors.Teal),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { onSubmitQuery() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { contentDescription = s.searchHint }
                                )
                            }

                            if (st.queryText.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = s.clear,
                                        tint = TransitColors.Muted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            val canGo = !st.planning && st.queryText.isNotBlank()
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = canGo, role = Role.Button, onClick = onSubmitQuery)
                                    .semantics { contentDescription = if (st.hasApiKey) s.askAi else s.plan },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (canGo || st.planning) TransitColors.Ink else TransitColors.Ink.copy(alpha = 0.25f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (st.planning) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        } else {
                                            Icon(
                                                ArrowForwardGlyph,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PlaceField(
                        label = s.origin,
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
                        label = s.destination,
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

                    // Quick hub pills
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        s.hubs.forEach { (key, label) ->
                            Surface(
                                onClick = { onSelectHub(key) },
                                shape = RoundedCornerShape(10.dp),
                                color = TransitColors.Card,
                                modifier = Modifier.height(34.dp)
                            ) {
                                Box(
                                    Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TransitColors.Ink
                                    )
                                }
                            }
                        }
                    }

                    // Bookmark (Save route) pill + Done button
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onToggleSave,
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSaved) TransitColors.TealTint else TransitColors.Card,
                            modifier = Modifier.height(36.dp)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (isSaved) TransitColors.Teal else TransitColors.Muted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isSaved) {
                                        if (mr) "जतन केले" else "Saved"
                                    } else {
                                        if (mr) "मार्ग जतन करा" else "Save route"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSaved) TransitColors.TealDark else TransitColors.Ink
                                )
                            }
                        }

                        Surface(
                            onClick = onCloseEdit,
                            shape = RoundedCornerShape(999.dp),
                            color = TransitColors.Ink,
                            modifier = Modifier.height(36.dp)
                        ) {
                            Box(
                                Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (mr) "पूर्ण" else "Done",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ObjectiveSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) Color.White else Color.Transparent,
        label = "segmentBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) TransitColors.Ink else TransitColors.Subtle,
        label = "segmentFg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = bg,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                this.selected = selected
                contentDescription = label
            }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FilterSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        color = TransitColors.Muted
    )
}

@Composable
private fun FilterOptionPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (selected) TransitColors.Teal else TransitColors.Card,
            border = BorderStroke(1.dp, if (selected) TransitColors.Teal else HairlineColor),
            modifier = Modifier.heightIn(min = 36.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (selected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) Color.White else TransitColors.Ink
                )
            }
        }
    }
}

@Composable
private fun CalmAmberBanner(text: String) {
    Surface(
        color = TransitColors.Warn,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = TransitColors.WarnInk,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                color = TransitColors.WarnInk,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CandidateRow(label: String, places: List<Place>, lang: AppLanguage, onPick: (Place) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$label:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TransitColors.Muted)
        places.forEach { p ->
            Surface(
                onClick = { onPick(p) },
                shape = RoundedCornerShape(8.dp),
                color = SelectedCardTint,
                border = BorderStroke(1.dp, TransitColors.Teal),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = p.displayName(lang),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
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
                label = { Text(label, fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TransitColors.Teal,
                    unfocusedBorderColor = HairlineColor,
                    focusedLabelColor = TransitColors.Teal,
                    focusedContainerColor = TransitColors.Card,
                    unfocusedContainerColor = TransitColors.Card
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .onFocusChanged { if (it.isFocused) onFocus() }
                    .semantics { contentDescription = label }
            )
            IconButton(onClick = onPick, modifier = Modifier.size(46.dp)) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable(role = Role.Button) { onSelect(p) }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TransitColors.Ink
            )
            HorizontalDivider(thickness = 0.5.dp, color = HairlineColor)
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
            Text(s.pickTime, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TransitColors.Ink)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Depart / Arrive segmented toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TransitColors.SurfaceSubtle)
                        .border(1.dp, TransitColors.Border, RoundedCornerShape(10.dp))
                        .padding(3.dp)
                ) {
                    listOf(TimeMode.DEPART_AT to s.departAt, TimeMode.ARRIVE_BY to s.arriveBy).forEach { (m, label) ->
                        val active = mode == m
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) TransitColors.Ink else Color.Transparent)
                                .clickable(role = Role.Tab) { mode = m }
                                .semantics { selected = active },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else TransitColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        }
                    }
                }

                // Quick time presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetTimeMinutes.forEach { m ->
                        Surface(
                            onClick = { onApply(mode, m) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (m == currentMinutes) SelectedCardTint else TransitColors.SurfaceSubtle,
                            border = BorderStroke(
                                1.dp,
                                if (m == currentMinutes) TransitColors.Teal else TransitColors.Border
                            ),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "%02d:%02d".format(m / 60, m % 60),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TransitColors.Ink,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }

                Text(s.customTime, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TransitColors.Muted)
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

@Composable
private fun JourneyCard(
    j: Journey,
    s: Strings,
    mr: Boolean,
    selected: Boolean,
    onClickCard: () -> Unit,
    onDetail: () -> Unit
) {
    val badgeText = if (mr) j.badgeLabelMr else j.badgeLabelEn
    val timeWindow = "${formatMinutesOfDay(j.departMinutes)} → ${formatMinutesOfDay(j.arriveMinutes)}"
    val fareShort = compactFareMeta(j, s)
    val transferText = if (j.transfers == 0) {
        if (mr) "थेट" else "Direct"
    } else {
        s.transferCount(j.transfers)
    }
    val walkText = if (mr) "${j.totalWalkMeters}मी चालणे" else "${j.totalWalkMeters}m walk"
    val metaLine = "$fareShort · $transferText · $walkText"
    val accessNote = when (j.accessibilityStatus) {
        AccessibilityStatus.CONFIRMED -> null
        AccessibilityStatus.NOT_ACCESSIBLE -> if (mr) s.accessNo else "Step-free: not accessible"
        AccessibilityStatus.UNKNOWN -> if (mr) s.accessUnverified else "Step-free: unverified"
    }
    val spokenSummary = j.legs.joinToString(", ") { leg ->
        when (leg) {
            is JourneyLeg.WalkLeg -> "${s.walk} ${s.minutes(leg.durationMinutes)}"
            is JourneyLeg.BusLeg -> s.busLabel(leg.routeNumber)
            is JourneyLeg.AutoLeg -> "${s.autoEst} ${s.minutes(leg.durationMinutes)}"
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 500f),
        label = "cardScale"
    )

    Surface(
        onClick = onClickCard,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) TransitColors.Card else UnselectedCardBg,
        border = if (selected) BorderStroke(1.5.dp, TransitColors.Ink) else null,
        shadowElevation = if (selected) 4.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .semantics(mergeDescendants = true) {
                contentDescription = "$badgeText. $timeWindow, ${s.minutes(j.totalDurationMinutes)}. $spokenSummary. $metaLine. ${accessNote ?: s.accessConfirmed}"
                this.selected = selected
            }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Zone: Signage pills + quiet time range on left | Macro duration on right
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Inline signage pill chain (Bus / Auto / Walk)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .clearAndSetSemantics {},
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        j.legs.forEachIndexed { idx, leg ->
                            if (idx > 0) {
                                Text(
                                    text = "›",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OfflineDotColor
                                )
                            }
                            when (leg) {
                                is JourneyLeg.BusLeg -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = TransitColors.Teal
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                TransitIcons.Bus,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = s.busLabel(leg.routeNumber),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                    }
                                }

                                is JourneyLeg.AutoLeg -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = TransitColors.AutoTint,
                                        border = BorderStroke(1.dp, TransitColors.Auto)
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                TransitIcons.Auto,
                                                contentDescription = null,
                                                tint = TransitColors.WarnInk,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = s.autoEstFare,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TransitColors.WarnInk
                                            )
                                        }
                                    }
                                }

                                is JourneyLeg.WalkLeg -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            TransitIcons.Walk,
                                            contentDescription = null,
                                            tint = TransitColors.Subtle,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (mr) "${leg.durationMinutes}मि" else "${leg.durationMinutes}m",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TransitColors.Subtle,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quiet time range below pills
                    Text(
                        text = timeWindow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TransitColors.Subtle,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(12.dp))

                // Bold macro duration (26sp Bold tnum + 12sp min)
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = TransitColors.Ink,
                                letterSpacing = (-0.5).sp
                            )
                        ) {
                            append("${j.totalDurationMinutes}")
                        }
                        withStyle(
                            SpanStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TransitColors.Subtle
                            )
                        ) {
                            append(" ${s.min}")
                        }
                    },
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            GroupTravelSummary(j, mr)
            RouteContextSummary(j, mr, showSources = false)

            // Bottom Zone: Crisp metadata on left | Sleek Steps -> pill CTA on right
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metaLine,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TransitColors.Muted,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Surface(
                    onClick = onDetail,
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) TransitColors.Ink else UnselectedCtaBg
                ) {
                    Text(
                        text = if (mr) "टप्पे →" else "Steps →",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else TransitColors.Ink,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

private fun compactFareMeta(j: Journey, s: Strings): String {
    val amount = if (j.fareMinInr == j.fareMaxInr) "₹${j.fareMinInr}" else "₹${j.fareMinInr}–${j.fareMaxInr}"
    return if (j.usesAutoEstimate) "$amount (${s.autoEstFare})" else amount
}

@Composable
private fun HonestEmptyStateCard(
    reason: NoJourneyReason,
    guidance: String,
    req: com.logix.transit.domain.JourneyRequest,
    s: Strings,
    mr: Boolean,
    onTurnOffStepFree: () -> Unit,
    onClearBudget: () -> Unit,
    onClearMaxWalk: () -> Unit,
    onResetFilters: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SoftPillBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = s.noJourney,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TransitColors.Ink
            )
            if (guidance.isNotBlank()) {
                Text(
                    text = guidance,
                    fontSize = 13.sp,
                    color = TransitColors.Muted
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (reason == NoJourneyReason.NO_VERIFIED_STEP_FREE) TransitColors.Warn else TransitColors.Card,
                border = BorderStroke(
                    1.dp,
                    if (reason == NoJourneyReason.NO_VERIFIED_STEP_FREE) TransitColors.Auto.copy(alpha = 0.5f) else TransitColors.Border
                )
            ) {
                Text(
                    text = "${s.helpline}: ${s.helplineNumber}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (reason == NoJourneyReason.NO_VERIFIED_STEP_FREE) TransitColors.WarnInk else TransitColors.Ink,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            when {
                reason == NoJourneyReason.NO_VERIFIED_STEP_FREE && req.wheelchairRequired -> {
                    OutlinedButton(
                        onClick = onTurnOffStepFree,
                        border = BorderStroke(1.dp, TransitColors.Teal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(s.turnOffStepFree, color = TransitColors.Teal, fontWeight = FontWeight.SemiBold)
                    }
                }

                reason == NoJourneyReason.EXCEEDS_BUDGET && req.maxFareInr != null -> {
                    OutlinedButton(
                        onClick = onClearBudget,
                        border = BorderStroke(1.dp, TransitColors.Teal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (mr) "बजेट मर्यादा काढा" else "Clear budget",
                            color = TransitColors.Teal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                reason == NoJourneyReason.EXCEEDS_WALK_LIMIT && req.maxWalkMeters != null -> {
                    OutlinedButton(
                        onClick = onClearMaxWalk,
                        border = BorderStroke(1.dp, TransitColors.Teal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (mr) "चालण्याची मर्यादा काढा" else "Clear walk limit",
                            color = TransitColors.Teal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                req.wheelchairRequired || req.preferLessCrowding || req.maxFareInr != null || req.maxWalkMeters != null || req.allowedModes.size < 3 -> {
                    OutlinedButton(
                        onClick = onResetFilters,
                        border = BorderStroke(1.dp, TransitColors.Teal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (mr) "फिल्टर रीसेट करा" else "Reset filters",
                            color = TransitColors.Teal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNavBar(
    activeTab: AppTab,
    mr: Boolean,
    savedCount: Int,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = TransitColors.Ink,
        shape = RoundedCornerShape(999.dp),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem(
                label = if (mr) "नियोजन" else "Plan",
                icon = Icons.Default.Place,
                selected = activeTab == AppTab.PLAN,
                onClick = { onSelect(AppTab.PLAN) },
                modifier = Modifier.weight(1f)
            )
            NavTabItem(
                label = if (mr) "मार्ग" else "Lines",
                icon = TransitIcons.Bus,
                selected = activeTab == AppTab.LINES,
                onClick = { onSelect(AppTab.LINES) },
                modifier = Modifier.weight(1f)
            )
            NavTabItem(
                label = if (mr) {
                    if (savedCount > 0) "बुक · $savedCount" else "बुक"
                } else {
                    if (savedCount > 0) "Book · $savedCount" else "Book"
                },
                icon = Icons.Default.Star,
                selected = activeTab == AppTab.TRIPS,
                onClick = { onSelect(AppTab.TRIPS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) Color.White else Color.Transparent,
        label = "navBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) TransitColors.Ink else Color.White.copy(alpha = 0.74f),
        label = "navFg"
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f),
        label = "navScale"
    )
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics {
                this.selected = selected
                contentDescription = label
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
