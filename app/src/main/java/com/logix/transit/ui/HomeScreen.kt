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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.logix.transit.domain.AccessibilityStatus
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.CertaintyLevel
import com.logix.transit.domain.CrowdContext
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.JourneyRequest
import com.logix.transit.domain.NoJourneyReason
import com.logix.transit.domain.Place
import com.logix.transit.domain.RouteObjective
import com.logix.transit.domain.TimeMode
import com.logix.transit.domain.TransitMode
import com.logix.transit.domain.formatMinutesOfDay
import com.logix.transit.map.TransitMapView
import com.logix.transit.ui.theme.TransitColors

private val SoftSurface = Color(0xFFF8FAFC)
private val PillTrackBg = Color(0xFFF1F5F9)
private val DividerSubtle = Color(0xFFF1F5F9)
private val HandleColor = Color(0xFFCBD5E1)
private val SelectedRowTint = Color(0xFFF0FDFA)
private val OfflineDotColor = Color(0xFF94A3B8)
private val RapidoChipYellow = Color(0xFFFACC15)
private val OlaChipAccent = Color(0xFFA3E635)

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
    val iconTint: Color = TransitColors.Obsidian,
    val circleBg: Color = PillTrackBg,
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
        iconTint = TransitColors.Teal,
        circleBg = TransitColors.TealTint
    ),
    PopularDestination(
        query = "Airport",
        titleEn = "Airport (IXU)",
        titleMr = "विमानतळ (IXU)",
        subtitleEn = "Chhatrapati Sambhajinagar · Flights",
        subtitleMr = "छत्रपती संभाजीनगर · विमाने",
        icon = TransitIcons.Flight,
        iconTint = TransitColors.TealDark,
        circleBg = TransitColors.OlaLimeSoft,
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
        icon = TransitIcons.Shield,
        iconTint = TransitColors.Dest,
        circleBg = TransitColors.AlertBg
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
    val circleBg: Color,
    val iconTint: Color,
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
    val context = LocalContext.current
    val lang = st.request.language
    val mr = lang == AppLanguage.MR
    val s = remember(lang) { Strings(lang) }
    var showKeyDialog by remember { mutableStateOf(false) }

    // Per-step map height toggle; cleanly resets on step change
    var mapToggled by remember(st.flowStep) { mutableStateOf(false) }

    val journeys = st.planResult?.journeys ?: emptyList()
    val selected = remember(journeys, st.selectedJourneyId) {
        journeys.firstOrNull { it.id == st.selectedJourneyId } ?: journeys.firstOrNull()
    }
    val detail = remember(journeys, st.detailJourneyId) {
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
            .background(Color.White)
    ) {
        val targetFraction = when (st.flowStep) {
            HomeFlowStep.SEARCH -> if (mapToggled) 0.26f else 0.50f
            HomeFlowStep.OPTIONS -> if (mapToggled) 0.56f else 0.34f
            HomeFlowStep.ACTIVE_TRIP -> if (mapToggled) 0.52f else 0.28f
        }
        val targetMapHeight = maxHeight * targetFraction
        val mapHeight by animateDpAsState(
            targetValue = targetMapHeight,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "mapHeight"
        )
        val sheetOverlap = 28.dp
        val isMapLargerThanDefault = when (st.flowStep) {
            HomeFlowStep.SEARCH -> !mapToggled
            HomeFlowStep.OPTIONS -> mapToggled
            HomeFlowStep.ACTIVE_TRIP -> mapToggled
        }
        val mapJourneys = remember(st.flowStep, journeys) {
            if (st.flowStep == HomeFlowStep.SEARCH) emptyList() else journeys
        }
        val mapSelected = remember(st.flowStep, selected) {
            if (st.flowStep == HomeFlowStep.SEARCH) null else selected
        }
        val onOpenKey = remember { { showKeyDialog = true } }
        val onMyLocation = remember(vm) {
            {
                vm.setMyLocationAsOrigin()
                vm.recenter()
            }
        }
        val onToggleExpand = remember(st.flowStep) { { mapToggled = !mapToggled } }

        // 1. Full-Bleed Map Canvas with Minimal Floating HUD
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(mapHeight + sheetOverlap)
        ) {
            TransitMapView(
                modifier = Modifier.fillMaxSize(),
                journeys = mapJourneys,
                selectedJourney = mapSelected,
                is3dEnabled = st.is3dEnabled,
                recenterTrigger = st.recenterTick,
                mapPickMode = st.pickTarget != PickTarget.NONE,
                onMapTap = vm::onMapPicked,
                crowdHotspots = crowdHotspots
            )

            // Ultra-Clean Top HUD: Profile circle left, compact Language + Key pill right
            MinimalMapHudBar(
                userName = st.userProfile.name,
                isLoggedIn = st.userProfile.isLoggedIn,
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
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 64.dp, start = 16.dp, end = 16.dp)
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

            // Sleek floating right-edge map buttons (layout anchored to target height, zero mid-flight jump)
            val useHorizontalControls = targetMapHeight < 248.dp
            if (useHorizontalControls) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = sheetOverlap + 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MapControlButtons(
                        is3dEnabled = st.is3dEnabled,
                        isMapExpanded = isMapLargerThanDefault,
                        s = s,
                        onToggle3d = vm::toggle3d,
                        onMyLocation = onMyLocation,
                        onToggleExpand = onToggleExpand
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = sheetOverlap + 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MapControlButtons(
                        is3dEnabled = st.is3dEnabled,
                        isMapExpanded = isMapLargerThanDefault,
                        s = s,
                        onToggle3d = vm::toggle3d,
                        onMyLocation = onMyLocation,
                        onToggleExpand = onToggleExpand
                    )
                }
            }

            // Subtle attribution badge
            Surface(
                color = Color.White.copy(alpha = 0.88f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = sheetOverlap + 12.dp)
            ) {
                Text(
                    text = s.attribution,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp
                    ),
                    color = TransitColors.Muted,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        // 2. Pure White Floating Sheet (28dp radius, soft shadow, NO grey outline border)
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = mapHeight),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color.White,
            shadowElevation = 16.dp
        ) {
            Column(Modifier.fillMaxSize()) {
                // Minimal drag handle
                val handleDesc = if (isMapLargerThanDefault) s.collapseMap else s.expandMap
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clickable(role = Role.Button, onClickLabel = handleDesc, onClick = onToggleExpand)
                        .semantics { contentDescription = handleDesc },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(HandleColor)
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
                            val enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(200, easing = FastOutSlowInEasing)) { h ->
                                    if (forward) h / 18 else -h / 18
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
                                    onOpenMaps = { ExternalRideLauncher.openGoogleMaps(context, originPlace, destPlace) },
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
                            context = context
                        )

                        HomeFlowStep.SEARCH -> SearchStepSheet(
                            vm = vm,
                            st = st,
                            s = s,
                            mr = mr,
                            context = context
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
    isLoggedIn: Boolean,
    s: Strings,
    lang: AppLanguage,
    hasKey: Boolean,
    onProfileClick: () -> Unit,
    onLang: (AppLanguage) -> Unit,
    onKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initial = remember(userName, isLoggedIn) {
        if (isLoggedIn) userName.trim().firstOrNull()?.uppercaseChar()?.toString() else null
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Sleek circular 44dp white Profile button
        Surface(
            onClick = onProfileClick,
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(44.dp)
                .semantics { contentDescription = s.profileTitle }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (initial != null) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TransitColors.Obsidian
                    )
                } else {
                    Icon(
                        imageVector = TransitIcons.Person,
                        contentDescription = null,
                        tint = TransitColors.Obsidian,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Right: Single compact floating white pill (EN | मराठी + Key dot)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier.height(42.dp)
        ) {
            Row(
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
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
                        .background(DividerSubtle)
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
                        tint = TransitColors.Obsidian,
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
            color = if (active) Color.White else TransitColors.Muted,
            maxLines = 1
        )
    }
}

@Composable
private fun MapControlButtons(
    is3dEnabled: Boolean,
    isMapExpanded: Boolean,
    s: Strings,
    onToggle3d: () -> Unit,
    onMyLocation: () -> Unit,
    onToggleExpand: () -> Unit
) {
    MapFloatingButton(
        onClick = onToggle3d,
        desc = s.toggle3dDesc,
        selected = is3dEnabled
    ) {
        Text(
            text = if (is3dEnabled) s.map2d else s.map3d,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (is3dEnabled) Color.White else TransitColors.Obsidian
        )
    }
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
    MapFloatingButton(
        onClick = onToggleExpand,
        desc = if (isMapExpanded) s.collapseMap else s.expandMap
    ) {
        Icon(
            imageVector = if (isMapExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = TransitColors.Obsidian,
            modifier = Modifier.size(21.dp)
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
        targetValue = if (selected) TransitColors.Obsidian else Color.White,
        animationSpec = tween(160),
        label = "mapFabBg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        shadowElevation = 5.dp,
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
// STEP 1: SEARCH (Flagship Mobility Home — Zero Emojis, Zero Box Clutter)
// =========================================================================

@Composable
private fun SearchStepSheet(
    vm: TransitViewModel,
    st: TransitUiState,
    s: Strings,
    mr: Boolean,
    context: Context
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Minimal pickup line (NO box around it) + expandable inline origin editor
        item(key = "pickup_line", contentType = "pickup_line") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        text = "${if (mr) "इथून" else "From"} · ${st.originText.ifBlank { s.myLocationLabel }}",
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
                        color = SoftSurface,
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
                                        vm.setMyLocationAsOrigin()
                                        editingOrigin = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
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
                                    color = Color.White,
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
                                            tint = TransitColors.Obsidian,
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

        // 2. Single Unified Hero Search Pill (56dp, 18dp radius, #F1F5F9 fill, embedded 44dp Teal Mic)
        item(key = "hero_search_pill", contentType = "hero_search_pill") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PillTrackBg,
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
                                    color = TransitColors.Obsidian.copy(alpha = 0.72f),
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
                                    tint = TransitColors.Obsidian,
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

                        // Embedded 44dp circular Teal Voice Mic Button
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
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (place.id == "place_airport") TransitColors.OlaLimeSoft
                                            else PillTrackBg
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (place.id == "place_airport") TransitIcons.Flight else Icons.Default.Place,
                                        contentDescription = null,
                                        tint = TransitColors.Teal,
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
                                HorizontalDivider(thickness = 0.75.dp, color = DividerSubtle)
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

        // 3. Modern 4-Tile "Ways to Move" Service Strip (Zero Emojis)
        item(key = "ways_to_move", contentType = "ways_to_move") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ServiceModeTile(
                    label = s.bus,
                    icon = TransitIcons.Bus,
                    circleBg = TransitColors.TealTint,
                    iconTint = TransitColors.Teal,
                    onClick = {
                        focusManager.clearFocus()
                        vm.updateRequest {
                            it.copy(
                                allowedModes = it.allowedModes + TransitMode.BUS,
                                objective = RouteObjective.CHEAPEST
                            )
                        }
                        vm.showOptions()
                    },
                    modifier = Modifier.weight(1f)
                )
                ServiceModeTile(
                    label = if (mr) "ऑटो / कॅब" else "Auto / Cab",
                    icon = TransitIcons.Auto,
                    circleBg = TransitColors.AutoTint,
                    iconTint = TransitColors.Auto,
                    onClick = {
                        focusManager.clearFocus()
                        vm.updateRequest {
                            it.copy(
                                allowedModes = it.allowedModes + TransitMode.AUTO_RICKSHAW,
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
                    circleBg = TransitColors.WalkTint,
                    iconTint = TransitColors.Walk,
                    onClick = {
                        focusManager.clearFocus()
                        vm.updateRequest {
                            it.copy(
                                allowedModes = it.allowedModes + TransitMode.WALK,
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
                    circleBg = TransitColors.OlaLimeSoft,
                    iconTint = TransitColors.TealDark,
                    onClick = {
                        focusManager.clearFocus()
                        vm.openDestinationFromQuickPick("Airport", highlightFlights = true)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Clean Single-Column Popular Destinations List (Zero Emojis, Hairline Dividers)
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
                        color = DividerSubtle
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
    circleBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = SoftSurface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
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
private fun PopularDestinationRow(
    dest: PopularDestination,
    mr: Boolean,
    onClick: () -> Unit
) {
    val title = if (mr) dest.titleMr else dest.titleEn
    val subtitle = if (mr) dest.subtitleMr else dest.subtitleEn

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
                .background(dest.circleBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = dest.icon,
                contentDescription = null,
                tint = dest.iconTint,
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
            tint = HandleColor,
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
        color = TransitColors.AlertBg,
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
// STEP 2: OPTIONS (Crisp Modern Ride Picker + Segmented Control + Sticky CTA)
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
    context: Context
) {
    val req = st.request
    val lang = req.language
    var editingRoute by remember { mutableStateOf(false) }
    var hubForOrigin by remember { mutableStateOf(false) }
    var showMoreFilters by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var flightExpanded by remember { mutableStateOf(false) }

    val originPlace = remember(req.originPlaceId, st.dataset) { vm.currentOriginPlace() }
    val destPlace = remember(req.destinationPlaceId, st.dataset) { vm.currentDestinationPlace() }
    val todayIso = remember { CrowdContext.todayIso() }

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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Compact Route Summary Row (Back + Origin -> Dest + Swap)
            item(key = "route_header", contentType = "route_header") {
                CompactRouteSummary(
                    st = st,
                    s = s,
                    lang = lang,
                    editing = editingRoute,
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

                    // Compact circular Sliders button for More filters
                    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        val moreBg by animateColorAsState(
                            targetValue = if (showMoreFilters) TransitColors.Obsidian else PillTrackBg,
                            animationSpec = tween(160),
                            label = "moreBtnBg"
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
                                    tint = if (showMoreFilters) Color.White else TransitColors.Obsidian,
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

            // 3. Expandable Full Preferences Drawer (Time, Date/Travellers, Modes, Step-free, Events, Student, Budget, Walk)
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
                        color = SoftSurface,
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
                                color = Color.White,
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
                                FilterChipPill(s.autoEst, TransitMode.AUTO_RICKSHAW in req.allowedModes) {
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

            // 4. Optional Banners + AI Insight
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

            // 5. Clean Modern Ride Option Rows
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

            // 6. Sleek External Ride Pills Row ("Or book directly" + Ola · Rapido · Uber)
            item(key = "external_ride_pills", contentType = "external_ride_pills") {
                Column(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (mr) "किंवा थेट बुक करा" else "Or book directly",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TransitColors.Muted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExternalRidePill(
                            label = "Ola",
                            desc = s.bookOnOla,
                            icon = TransitIcons.Car,
                            containerColor = TransitColors.Obsidian,
                            iconTint = OlaChipAccent,
                            textColor = Color.White,
                            onClick = { ExternalRideLauncher.openOla(context, originPlace, destPlace) },
                            modifier = Modifier.weight(1f)
                        )
                        ExternalRidePill(
                            label = "Rapido",
                            desc = s.bookOnRapido,
                            icon = TransitIcons.Bike,
                            containerColor = RapidoChipYellow,
                            iconTint = TransitColors.Obsidian,
                            textColor = TransitColors.Obsidian,
                            onClick = { ExternalRideLauncher.openRapido(context, originPlace, destPlace) },
                            modifier = Modifier.weight(1f)
                        )
                        ExternalRidePill(
                            label = "Uber",
                            desc = s.bookOnUber,
                            icon = TransitIcons.Car,
                            containerColor = TransitColors.Obsidian,
                            iconTint = Color.White,
                            textColor = Color.White,
                            onClick = { ExternalRideLauncher.openUber(context, originPlace, destPlace) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 7. Flights from IXU (prominent when Airport/Flight active, sleek 1-tap pill otherwise)
            item(
                key = "flights_ixu",
                contentType = if (isAirportDestination || flightExpanded) "flight_card" else "flight_pill"
            ) {
                if (isAirportDestination || flightExpanded) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SelectedRowTint,
                        border = BorderStroke(1.dp, TransitColors.TealContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(TransitColors.Teal),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TransitIcons.Flight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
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
                        color = SoftSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = TransitIcons.Flight,
                                contentDescription = null,
                                tint = TransitColors.Teal,
                                modifier = Modifier.size(18.dp)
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

        // 8. Sticky Bottom Action Bar (Crisp white bar + solid Obsidian 54dp Start Trip CTA)
        Surface(
            color = Color.White,
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(thickness = 0.75.dp, color = DividerSubtle)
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
        color = SoftSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.back,
                        tint = TransitColors.Obsidian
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
                            .background(HandleColor)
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
                    HorizontalDivider(thickness = 0.75.dp, color = DividerSubtle)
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
                    HorizontalDivider(thickness = 0.75.dp, color = DividerSubtle)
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
                                color = Color.White,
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
        color = PillTrackBg,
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (active) Color.White else Color.Transparent,
        shadowElevation = if (active) 2.dp else 0.dp,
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
                color = if (active) TransitColors.Obsidian else TransitColors.Muted,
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
        val circleBg: Color
        val iconTint: Color
        val title: String

        when {
            hasBus && hasAuto -> {
                icon = TransitIcons.Bus
                circleBg = TransitColors.OlaLimeSoft
                iconTint = TransitColors.TealDark
                val busStr = if (busNumbers.isNotEmpty()) {
                    if (mr) "बस ${busNumbers.joinToString("+")}" else "Bus ${busNumbers.joinToString("+")}"
                } else s.bus
                title = "$busStr + ${if (mr) "ऑटो" else "Auto"}"
            }
            hasBus -> {
                icon = TransitIcons.Bus
                circleBg = TransitColors.TealTint
                iconTint = TransitColors.Teal
                title = if (busNumbers.isNotEmpty()) {
                    if (mr) "बस ${busNumbers.joinToString(" → ")}" else "Bus ${busNumbers.joinToString(" → ")}"
                } else s.bus
            }
            hasAuto -> {
                icon = TransitIcons.Auto
                circleBg = TransitColors.AutoTint
                iconTint = TransitColors.Auto
                title = s.autoEst
            }
            else -> {
                icon = TransitIcons.Walk
                circleBg = TransitColors.WalkTint
                iconTint = TransitColors.Walk
                title = s.walk
            }
        }

        val transferText = if (journey.transfers == 0) {
            if (mr) "थेट" else "Direct"
        } else {
            s.transferCount(journey.transfers)
        }
        val walkText = if (mr) "${journey.totalWalkMeters}मी चालणे" else "${journey.totalWalkMeters}m walk"
        val basisSuffix = when {
            journey.usesAutoEstimate -> " · ${s.autoEstFare}"
            journey.fareCertainty == CertaintyLevel.OFFICIAL_BAND_ESTIMATE -> ""
            else -> ""
        }
        val subtitle = "$transferText · $walkText$basisSuffix"
        val etaWindow = "${formatMinutesOfDay(journey.departMinutes)} – ${formatMinutesOfDay(journey.arriveMinutes)}"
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
            circleBg = circleBg,
            iconTint = iconTint,
            title = title,
            etaWindow = etaWindow,
            subtitle = subtitle,
            fareText = fareText,
            durationText = durationText,
            accessNote = accessNote
        )
    }

    val rowBg by animateColorAsState(
        targetValue = if (selected) SelectedRowTint else Color.White,
        animationSpec = tween(160),
        label = "rideRowBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) TransitColors.Teal else DividerSubtle,
        animationSpec = tween(160),
        label = "rideRowBorder"
    )

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = rowBg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "${ui.title}. ${ui.fareText}, ${ui.durationText}. ${ui.etaWindow}. ${ui.subtitle}."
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
                // 44dp tinted circle mode icon
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ui.circleBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ui.icon,
                        contentDescription = null,
                        tint = ui.iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Middle: Bold title + ETA + compact 1-line subtitle
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            text = ui.etaWindow,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = TransitColors.Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = ui.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = TransitColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right: Bold tabular Fare + Duration
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = ui.fareText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = TransitColors.Obsidian,
                        maxLines = 1
                    )
                    Text(
                        text = ui.durationText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = if (selected) TransitColors.TealDark else TransitColors.Muted,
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

@Composable
private fun ExternalRidePill(
    label: String,
    desc: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = modifier
            .height(44.dp)
            .semantics { contentDescription = desc }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = textColor,
                maxLines = 1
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) TransitColors.Obsidian else Color.White,
        border = if (selected) null else BorderStroke(1.dp, DividerSubtle),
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
                color = if (selected) Color.White else TransitColors.Obsidian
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
        color = SoftSurface,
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
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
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
            HorizontalDivider(thickness = 0.75.dp, color = DividerSubtle)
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
        color = SoftSurface,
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
                color = if (isStepFreeBlock) TransitColors.Warn else Color.White,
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
        containerColor = Color.White,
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
                    color = PillTrackBg,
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
                                color = if (active) Color.White else Color.Transparent,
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
                            color = if (m == currentMinutes) TransitColors.Obsidian else PillTrackBg,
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
