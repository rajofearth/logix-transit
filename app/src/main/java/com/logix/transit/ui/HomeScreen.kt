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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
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
import com.logix.transit.domain.CertaintyLevel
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
private val HandleColor = Color(0xFFCBD2D9)
private val OfflineDotColor = Color(0xFF98A2B3)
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

    Box(
        Modifier
            .fillMaxSize()
            .background(TransitColors.Card)
    ) {
        AnimatedContent(
            targetState = st.activeTab,
            modifier = Modifier.fillMaxSize(),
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
                        .padding(bottom = 86.dp)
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
                        .padding(bottom = 86.dp)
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
                        modifier = Modifier.fillMaxSize()
                    )
                }

                AppTab.PLAN -> BoxWithConstraints(Modifier.fillMaxSize()) {
            val targetMapHeight = if (mapExpanded && detail == null) maxHeight * 0.43f else maxHeight * 0.27f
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

                    // Floating translucent top chrome directly over full-bleed map
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(TransitColors.Teal)
                                )
                                Text(
                                    text = s.appName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TransitColors.Ink
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.94f),
                                shadowElevation = 4.dp,
                                modifier = Modifier.height(42.dp)
                            ) {
                                Row(
                                    Modifier.padding(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LangSegment(s.langEn, lang == AppLanguage.EN) { vm.setLanguage(AppLanguage.EN) }
                                    LangSegment(s.langMr, lang == AppLanguage.MR) { vm.setLanguage(AppLanguage.MR) }
                                }
                            }
                            Surface(
                                onClick = { showKeyDialog = true },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.94f),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(44.dp)
                                    .semantics {
                                        contentDescription = if (st.hasApiKey) s.apiKeySaved else s.apiKeyMissing
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        TransitIcons.Key,
                                        contentDescription = null,
                                        tint = TransitColors.Ink,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (st.hasApiKey) TransitColors.Origin else TransitColors.BorderStrong)
                                    )
                                }
                            }
                        }
                    }

                    // Floating right-edge map controls (compact stack)
                    Column(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = sheetOverlap + 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MapButton(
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
                        MapButton(onClick = vm::recenter, desc = s.recenter) {
                            Icon(
                                TransitIcons.MyLocation,
                                contentDescription = null,
                                tint = TransitColors.Ink,
                                modifier = Modifier.size(20.dp)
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

                    // Compact OSM / OpenFreeMap attribution badge above sheet curve
                    Surface(
                        color = Color.White.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp, bottom = sheetOverlap + 8.dp)
                    ) {
                        Text(
                            text = s.attribution,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = TransitColors.Muted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Pure white floating bottom sheet (28dp radius, zero heavy border)
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = mapHeight),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = TransitColors.Card,
                    shadowElevation = 14.dp
                ) {
                    Column(Modifier.fillMaxSize()) {
                        // Subtle 36dp x 4dp drag handle pill (48dp touch target, tappable to toggle map size)
                        val handleDesc = if (mapExpanded) s.collapseMap else s.expandMap
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = handleDesc
                                ) { mapExpanded = !mapExpanded }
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
                                        destPlace = destPlace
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

        BottomNavBar(
            activeTab = st.activeTab,
            mr = lang == AppLanguage.MR,
            savedCount = st.savedTrips.size,
            onSelect = vm::selectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        )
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
private fun MapButton(
    onClick: () -> Unit,
    desc: String,
    selected: Boolean = false,
    content: @Composable () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) TransitColors.Teal else TransitColors.Card,
        label = "mapBtnBg"
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = desc
                this.selected = selected
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bg,
            border = BorderStroke(1.dp, if (selected) TransitColors.Teal else TransitColors.Border),
            shadowElevation = 2.dp,
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) { content() }
        }
    }
}

@Composable
private fun TopBar(
    s: Strings,
    lang: AppLanguage,
    hasKey: Boolean,
    onLang: (AppLanguage) -> Unit,
    onKey: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(TransitColors.Card)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = s.appName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    lineHeight = 21.sp,
                    color = TransitColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = s.citySubtitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 14.sp,
                    color = TransitColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Crisp EN | मराठी segmented capsule (36dp visible pill inside 48dp touch height)
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .semantics { contentDescription = s.switchLanguage },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(TransitColors.SurfaceSubtle)
                        .border(1.dp, TransitColors.Border, RoundedCornerShape(17.dp))
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LangSegment(s.langEn, lang == AppLanguage.EN) { onLang(AppLanguage.EN) }
                    LangSegment(s.langMr, lang == AppLanguage.MR) { onLang(AppLanguage.MR) }
                }
            }

            Spacer(Modifier.width(2.dp))

            // Compact AI Key icon button (48dp target) with crisp 8dp status dot
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                IconButton(onClick = onKey, modifier = Modifier.size(48.dp)) {
                    Icon(
                        TransitIcons.Key,
                        contentDescription = if (hasKey) s.apiKeySaved else s.apiKeyMissing,
                        tint = TransitColors.Ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 11.dp, end = 10.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (hasKey) TransitColors.Origin else OfflineDotColor)
                        .border(1.dp, TransitColors.Card, CircleShape)
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = TransitColors.Border)
    }
}

@Composable
private fun LangSegment(text: String, active: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (active) TransitColors.Teal else Color.Transparent,
        label = "langBg"
    )
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(15.dp))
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
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            color = if (active) Color.White else TransitColors.Ink,
            maxLines = 1
        )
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Compact Unified Search & Voice Bar (50dp)
        item(key = "search_bar") {
            UnifiedSearchBar(
                query = st.queryText,
                hint = s.searchHint,
                planning = st.planning,
                isListening = isListening,
                clearDesc = s.clear,
                micDesc = s.mic,
                goDesc = if (st.hasApiKey) s.askAi else s.plan,
                onQueryChange = vm::onQueryChange,
                onSubmit = {
                    focusManager.clearFocus()
                    vm.submitQuery()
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
                }
            )
        }

        // 2. Active Voice Listening Bar
        item(key = "voice_bar") {
            AnimatedVisibility(
                visible = isListening,
                enter = expandVertically(spring(0.85f, 450f)) + fadeIn(),
                exit = shrinkVertically(spring(0.85f, 450f)) + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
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
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Text(s.stop, color = TransitColors.Dest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        TextButton(
                            onClick = { vm.speech.cancelListening() },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Text(s.cancel, color = TransitColors.Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 3. Honest Banners (Mic / Fallback / Ambiguity)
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
                    shape = RoundedCornerShape(12.dp),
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

        // 4. Compact Origin -> Destination Capsule (~74dp collapsed)
        item(key = "route_capsule") {
            val isSaved = remember(st.savedTrips, req.originPlaceId, req.destinationPlaceId) {
                st.savedTrips.any { it.originId == req.originPlaceId && it.destinationId == req.destinationPlaceId }
            }
            OriginDestinationCapsule(
                st = st,
                s = s,
                lang = lang,
                editing = editingRoute,
                hubForOrigin = hubForOrigin,
                isSaved = isSaved,
                onToggleSave = vm::toggleSaveCurrentTrip,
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

        // 5. Ultra-clean single control rail (Objectives + Time + Options; Date/Travellers tucked cleanly in Options!)
        item(key = "control_strip") {
            val filtersText = if (mr) {
                if (activeFilterCount > 0) "पर्याय · $activeFilterCount" else "पर्याय"
            } else {
                if (activeFilterCount > 0) "Options · $activeFilterCount" else "Options"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlPill(
                    label = s.cheapest,
                    selected = req.objective == RouteObjective.CHEAPEST,
                    onClick = { vm.setObjective(RouteObjective.CHEAPEST) }
                )
                ControlPill(
                    label = s.fastest,
                    selected = req.objective == RouteObjective.FASTEST,
                    onClick = { vm.setObjective(RouteObjective.FASTEST) }
                )
                ControlPill(
                    label = s.leastWalk,
                    selected = req.objective == RouteObjective.LEAST_WALKING,
                    onClick = { vm.setObjective(RouteObjective.LEAST_WALKING) }
                )
                ControlPill(
                    label = formatMinutesOfDay(req.timeMinutesOfDay),
                    selected = false,
                    accent = false,
                    desc = s.pickTime,
                    leadingIcon = {
                        Icon(
                            ClockGlyph,
                            contentDescription = null,
                            tint = TransitColors.Muted,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    onClick = { showTime = true }
                )
                ControlPill(
                    label = filtersText,
                    selected = showFilters || activeFilterCount > 0,
                    accent = activeFilterCount > 0 && !showFilters,
                    leadingIcon = {
                        Icon(
                            SlidersGlyph,
                            contentDescription = null,
                            tint = when {
                                showFilters -> Color.White
                                activeFilterCount > 0 -> TransitColors.Teal
                                else -> TransitColors.Muted
                            },
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    onClick = { showFilters = !showFilters }
                )
            }
        }

        // 6. Expandable Preferences Drawer (Date, Travellers, Modes, Accessibility, Budget, Walk)
        item(key = "filters_drawer") {
            AnimatedVisibility(
                visible = showFilters,
                enter = expandVertically(spring(0.85f, 450f)) + fadeIn(),
                exit = shrinkVertically(spring(0.85f, 450f)) + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFF6F7F9),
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

                        // Optional functional needs, rather than medical diagnoses.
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

        // 7. Grounded Gemini Recommendation Strip (never overrides engine numbers)
        st.explanation?.let { ex ->
            item(key = "ai_explanation") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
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

        // 8. Swiss / Citymapper 3-Row Journey Option Cards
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
            item(key = "quiet_footer") {
                Spacer(Modifier.height(84.dp))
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
private fun UnifiedSearchBar(
    query: String,
    hint: String,
    planning: Boolean,
    isListening: Boolean,
    clearDesc: String,
    micDesc: String,
    goDesc: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onMicClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.Card,
        border = BorderStroke(1.dp, TransitColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(start = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = TransitColors.Muted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = hint,
                        fontSize = 14.sp,
                        color = TransitColors.Subtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TransitColors.Ink
                    ),
                    cursorBrush = SolidColor(TransitColors.Teal),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = hint }
                )
            }

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = clearDesc,
                        tint = TransitColors.Muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Clean transparent Mic button (48dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onMicClick)
                    .semantics { contentDescription = micDesc },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    TransitIcons.Mic,
                    contentDescription = null,
                    tint = if (isListening) TransitColors.Dest else TransitColors.Ink,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Solid #0F766E Go submit icon button (38dp visual inside 48dp touch target)
            val canGo = !planning && query.isNotBlank()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = canGo, role = Role.Button, onClick = onSubmit)
                    .semantics { contentDescription = goDesc },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (canGo || planning) TransitColors.Teal else TransitColors.Teal.copy(alpha = 0.35f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (planning) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                ArrowForwardGlyph,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OriginDestinationCapsule(
    st: TransitUiState,
    s: Strings,
    lang: AppLanguage,
    editing: Boolean,
    hubForOrigin: Boolean,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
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
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF3F4F6),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Compact ~72dp summary row (always visible)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vertical connector: green dot -> thin line -> red dot
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(TransitColors.Origin)
                    )
                    Box(
                        Modifier
                            .width(1.5.dp)
                            .height(22.dp)
                            .background(HandleColor)
                    )
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(TransitColors.Dest)
                    )
                }

                // Origin + Destination clickable rows separated by 0.5dp hairline
                Column(Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clickable(role = Role.Button, onClick = onTapOrigin)
                            .semantics { contentDescription = "${s.origin}: ${st.originText}" },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = st.originText.ifBlank { s.origin },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (st.originText.isBlank()) TransitColors.Subtle else TransitColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = HairlineColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clickable(role = Role.Button, onClick = onTapDest)
                            .semantics { contentDescription = "${s.destination}: ${st.destinationText}" },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = st.destinationText.ifBlank { s.destination },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (st.destinationText.isBlank()) TransitColors.Subtle else TransitColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Bookmark button (48dp)
                IconButton(onClick = onToggleSave, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = if (isSaved) "Remove saved route" else "Save route",
                        tint = if (isSaved) TransitColors.Teal else TransitColors.BorderStrong,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Swap button (48dp)
                IconButton(onClick = onSwap, modifier = Modifier.size(48.dp)) {
                    Icon(
                        TransitIcons.Swap,
                        contentDescription = s.swap,
                        tint = TransitColors.Muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Expandable inline editor with autocomplete + map pick + quick hub pills
            AnimatedVisibility(
                visible = editing,
                enter = expandVertically(spring(0.85f, 450f)) + fadeIn(),
                exit = shrinkVertically(spring(0.85f, 450f)) + fadeOut()
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = HairlineColor)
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
                                shape = RoundedCornerShape(8.dp),
                                color = TransitColors.SurfaceSubtle,
                                border = BorderStroke(1.dp, TransitColors.Border),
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = onCloseEdit,
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Text(s.close, color = TransitColors.Teal, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlPill(
    label: String,
    selected: Boolean,
    accent: Boolean = false,
    desc: String = label,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = when {
            selected && !accent -> TransitColors.Ink
            accent -> SelectedCardTint
            else -> TransitColors.Card
        },
        label = "pillBg"
    )
    val borderColor = when {
        selected && !accent -> TransitColors.Ink
        accent -> TransitColors.Teal
        else -> TransitColors.Border
    }
    val textColor = when {
        selected && !accent -> Color.White
        accent -> TransitColors.Teal
        else -> TransitColors.Ink
    }

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = desc
                this.selected = selected
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = bg,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.height(34.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (leadingIcon != null) leadingIcon()
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = textColor,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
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
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (selected) TransitColors.Teal else TransitColors.SurfaceSubtle,
            border = BorderStroke(1.dp, if (selected) TransitColors.Teal else TransitColors.Border),
            modifier = Modifier.heightIn(min = 38.dp)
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
        shape = RoundedCornerShape(10.dp),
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
                    unfocusedBorderColor = TransitColors.Border,
                    focusedLabelColor = TransitColors.Teal
                ),
                shape = RoundedCornerShape(10.dp),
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
    val badgeText = (if (mr) j.badgeLabelMr else j.badgeLabelEn).uppercase()
    val timeWindow = "${s.est} ${formatMinutesOfDay(j.departMinutes)} → ${formatMinutesOfDay(j.arriveMinutes)}"
    val fareShort = compactFareMeta(j, s, mr)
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

    val cardBg by animateColorAsState(
        targetValue = if (selected) SelectedCardTint else TransitColors.Card,
        label = "cardBg"
    )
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
        shape = RoundedCornerShape(22.dp),
        color = if (selected) TransitColors.Card else Color(0xFFF6F7F9),
        border = if (selected) BorderStroke(1.5.dp, TransitColors.Ink) else null,
        shadowElevation = if (selected) 6.dp else 0.dp,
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
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Row 1: Primary Scan Line (Time Window + inline uppercase badge | Macro Duration)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = timeWindow,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TransitColors.Ink,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (badgeText.isNotBlank()) {
                        Text(
                            text = badgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = TransitColors.Teal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = TransitColors.Ink
                            )
                        ) {
                            append("${j.totalDurationMinutes}")
                        }
                        withStyle(
                            SpanStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TransitColors.Muted
                            )
                        ) {
                            append(" ${s.min}")
                        }
                    },
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            // Row 2: Compact Signage Pill Chain (vehicles ONLY get solid pills; walk is plain!)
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
                                shape = RoundedCornerShape(6.dp),
                                color = TransitColors.Teal
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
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
                                shape = RoundedCornerShape(6.dp),
                                color = TransitColors.AutoTint,
                                border = BorderStroke(1.dp, TransitColors.Auto)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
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
                                    tint = TransitColors.Muted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (mr) "${leg.durationMinutes}मि" else "${leg.durationMinutes}m",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TransitColors.Muted,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }
            }

            GroupTravelSummary(j, mr)
            RouteContextSummary(j, mr, showSources = false)

            // Row 3: Quiet Metadata Footer + Steps Action
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = metaLine,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TransitColors.Muted,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(role = Role.Button, onClick = onDetail),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) TransitColors.Ink else TransitColors.SurfaceSubtle
                    ) {
                        Text(
                            text = if (mr) "टप्पे →" else "Steps →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else TransitColors.Ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun compactFareMeta(j: Journey, s: Strings, mr: Boolean): String {
    val amount = if (j.fareMinInr == j.fareMaxInr) "₹${j.fareMinInr}" else "₹${j.fareMinInr}–${j.fareMaxInr}"
    val basis = when {
        j.usesAutoEstimate -> s.autoEstFare
        j.fareCertainty == CertaintyLevel.OFFICIAL_BAND_ESTIMATE -> if (mr) "अधिकृत स्लॅब" else "Official slab"
        j.hasEstimatedFare -> s.est
        else -> ""
    }
    return if (basis.isEmpty()) amount else "$amount · $basis"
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
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF3F4F6),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(14.dp),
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
                color = if (reason == NoJourneyReason.NO_VERIFIED_STEP_FREE) TransitColors.Warn else TransitColors.SurfaceSubtle,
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
        shadowElevation = 14.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            .heightIn(min = 48.dp)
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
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
