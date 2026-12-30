package com.logix.transit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logix.transit.data.AccessibilityPrefs
import com.logix.transit.data.UserProfile
import com.logix.transit.data.UserVehicleProfile
import com.logix.transit.data.VehiclePreset
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.Place
import com.logix.transit.ui.theme.TransitColors

private val PriorityHubSpecs = listOf(
    Triple("place_railway_station", "Railway Station", "रेल्वे स्टेशन"),
    Triple("place_cidco", "CIDCO", "सिडको"),
    Triple("place_cbs", "CBS", "सीबीएस"),
    Triple("place_prozone_mall", "Prozone Mall", "प्रोझोन मॉल"),
    Triple("place_bamu", "Dr. BAMU", "डॉ. बामू"),
    Triple("place_airport", "Airport", "विमानतळ")
)

private val VehiclePresetChoices = listOf(
    VehiclePreset.COMMUTER_BIKE,
    VehiclePreset.MOTORCYCLE_150,
    VehiclePreset.CAR_HATCHBACK,
    VehiclePreset.SUV_V8,
    VehiclePreset.EV_SCOOTER,
    VehiclePreset.NONE
)

private val HairlineBorderWidth = 0.75.dp
private val SectionCardShape = RoundedCornerShape(16.dp)
private val LogoutButtonShape = RoundedCornerShape(14.dp)
private val ChipShape = RoundedCornerShape(10.dp)
private val LangPillShape = RoundedCornerShape(17.dp)
private val LangSegmentShape = RoundedCornerShape(14.dp)
private val HairlineBorder = BorderStroke(HairlineBorderWidth, TransitColors.Border)
private val LogoutBorder = BorderStroke(HairlineBorderWidth, TransitColors.Dest.copy(alpha = 0.16f))
private val ColorTransitionSpec = tween<Color>(durationMillis = 180, easing = FastOutSlowInEasing)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    strings: Strings,
    lang: AppLanguage,
    places: List<Place>,
    hasApiKey: Boolean,
    studentConcession: Boolean,
    stepFree: Boolean,
    onLang: (AppLanguage) -> Unit,
    onToggleAutoRead: (Boolean) -> Unit,
    onToggleStudent: (Boolean) -> Unit,
    onToggleStepFree: (Boolean) -> Unit,
    onChangeDefaultOrigin: (Place) -> Unit,
    onSelectSavedDestination: (String) -> Unit,
    onOpenApiKey: () -> Unit,
    onCallHelpline: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    userVehicle: UserVehicleProfile = UserVehicleProfile(),
    accessibilityPrefs: AccessibilityPrefs = AccessibilityPrefs(),
    onChangeVehicle: (UserVehicleProfile) -> Unit = {},
    onChangeAccessibility: (AccessibilityPrefs) -> Unit = {},
    onLaunchDemoScenario: (PresentationScenario) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val mr = lang == AppLanguage.MR
    val topHubs = remember(places) { resolveTopHubs(places) }
    val activeOrigin = remember(places, profile.defaultOriginPlaceId, topHubs) {
        places.firstOrNull { it.id == profile.defaultOriginPlaceId } ?: topHubs.firstOrNull()
    }

    val prozoneLabel = remember(places, lang) {
        places.firstOrNull { it.id == "place_prozone_mall" }?.displayName(lang)
            ?: if (mr) "प्रोझोन मॉल" else "Prozone Mall"
    }
    val railwayLabel = remember(places, lang) {
        places.firstOrNull { it.id == "place_railway_station" }?.displayName(lang)
            ?: if (mr) "रेल्वे स्टेशन" else "Railway Station"
    }
    val airportLabel = remember(places, lang) {
        places.firstOrNull { it.id == "place_airport" }?.displayName(lang)
            ?: if (mr) "छत्रपती संभाजीनगर विमानतळ" else "Chhatrapati Sambhajinagar Airport"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TransitColors.Canvas)
            .statusBarsPadding()
    ) {
        // Clean flat white top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TransitColors.Card)
                .height(56.dp)
                .padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.back,
                    tint = TransitColors.Obsidian
                )
            }
            Text(
                text = strings.profileTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                color = TransitColors.Obsidian,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )
            ProfileLangPill(
                strings = strings,
                lang = lang,
                onLang = onLang
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Flat modern white user profile header directly at the top (no heavy card box)
            item(key = "profile_header", contentType = "profile_header") {
                ProfileHeaderSection(
                    profile = profile,
                    strings = strings
                )
            }

            // Quick Places
            item(key = "quick_places", contentType = "quick_places") {
                SectionContainer(
                    title = strings.savedPlaces,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    SavedPlaceRow(
                        title = prozoneLabel,
                        subtitle = if (mr) "सिडको · एपीआय कॉर्नर" else "CIDCO · API Corner",
                        icon = TransitIcons.Star,
                        badgeBg = TransitColors.IconBg,
                        iconTint = TransitColors.Obsidian,
                        onClick = { onSelectSavedDestination("Prozone Mall") }
                    )
                    HairlineInsetDivider()
                    SavedPlaceRow(
                        title = railwayLabel,
                        subtitle = if (mr) "स्टेशन रोड" else "Station Road",
                        icon = TransitIcons.Home,
                        badgeBg = TransitColors.IconBg,
                        iconTint = TransitColors.Obsidian,
                        onClick = { onSelectSavedDestination("Railway Station") }
                    )
                    HairlineInsetDivider()
                    SavedPlaceRow(
                        title = airportLabel,
                        subtitle = if (mr) "चिकलठाणा" else "Chikalthana",
                        icon = TransitIcons.Work,
                        badgeBg = TransitColors.IconBg,
                        iconTint = TransitColors.Obsidian,
                        onClick = { onSelectSavedDestination("Airport") }
                    )
                }
            }

            // My Vehicle & Mileage
            item(key = "vehicle_mileage", contentType = "vehicle_mileage") {
                SectionContainer(
                    title = if (mr) "माझे वाहन आणि मायलेज" else "My Vehicle & Mileage",
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconBadge(
                                icon = TransitIcons.Car,
                                bg = TransitColors.TealTint,
                                tint = TransitColors.Teal
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (mr) "वैयक्तिक वाहन तुलना" else "Personal vehicle comparison",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TransitColors.Ink
                                )
                                Text(
                                    text = if (mr) userVehicle.preset.labelMr else userVehicle.preset.labelEn,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TransitColors.Teal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VehiclePresetChoices.forEach { preset ->
                                val isSelected = userVehicle.preset == preset
                                OriginHubChip(
                                    label = vehiclePresetChipLabel(preset, mr),
                                    selected = isSelected,
                                    onClick = {
                                        onChangeVehicle(
                                            userVehicle.copy(
                                                preset = preset,
                                                kmPerLitre = preset.defaultKmPerLitre
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        if (!userVehicle.preset.isElectric && userVehicle.preset != VehiclePreset.NONE) {
                            HairlineInsetDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (mr) "सरासरी मायलेज" else "Real-world mileage",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TransitColors.Ink
                                    )
                                    Text(
                                        text = "${userVehicle.kmPerLitre.toInt()} km/L · ₹${userVehicle.fuelPriceInrPerLitre.toInt()}/L",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TransitColors.Teal
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MileageStepperButton(
                                        symbol = "−",
                                        description = if (mr) "मायलेज कमी करा" else "Decrease mileage",
                                        enabled = userVehicle.kmPerLitre > 5.0,
                                        onClick = {
                                            val next = (userVehicle.kmPerLitre - 2.0).coerceIn(5.0, 120.0)
                                            onChangeVehicle(userVehicle.copy(kmPerLitre = next))
                                        }
                                    )
                                    Text(
                                        text = "${userVehicle.kmPerLitre.toInt()}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TransitColors.Obsidian,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    MileageStepperButton(
                                        symbol = "+",
                                        description = if (mr) "मायलेज वाढवा" else "Increase mileage",
                                        enabled = userVehicle.kmPerLitre < 120.0,
                                        onClick = {
                                            val next = (userVehicle.kmPerLitre + 2.0).coerceIn(5.0, 120.0)
                                            onChangeVehicle(userVehicle.copy(kmPerLitre = next))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Trip Settings
            item(key = "trip_settings", contentType = "trip_settings") {
                SectionContainer(
                    title = strings.preferences,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    // Default pickup selector + inline hub chips
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconBadge(
                                icon = TransitIcons.MyLocation,
                                bg = TransitColors.TealTint,
                                tint = TransitColors.Teal
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.defaultPickup,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TransitColors.Ink
                                )
                                activeOrigin?.let { origin ->
                                    Text(
                                        text = origin.displayName(lang),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TransitColors.Teal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (topHubs.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                topHubs.forEach { hub ->
                                    val isSelected = hub.id == activeOrigin?.id
                                    OriginHubChip(
                                        label = shortHubLabel(hub, lang),
                                        selected = isSelected,
                                        onClick = { onChangeDefaultOrigin(hub) }
                                    )
                                }
                            }
                        }
                    }

                    HairlineInsetDivider()

                    SettingSwitchRow(
                        icon = TransitIcons.Volume,
                        badgeBg = TransitColors.IconBg,
                        iconTint = TransitColors.Obsidian,
                        title = strings.autoReadAloud,
                        subtitle = strings.autoReadAloudDesc,
                        checked = profile.autoReadAloud,
                        onCheckedChange = onToggleAutoRead
                    )

                    HairlineInsetDivider()

                    SettingSwitchRow(
                        icon = TransitIcons.Star,
                        badgeBg = TransitColors.IconBg,
                        iconTint = TransitColors.Obsidian,
                        title = "${strings.student} (-67%)",
                        subtitle = null,
                        checked = studentConcession,
                        onCheckedChange = onToggleStudent
                    )

                    HairlineInsetDivider()

                    SettingSwitchRow(
                        icon = TransitIcons.Walk,
                        badgeBg = TransitColors.IconBg,
                        iconTint = TransitColors.Obsidian,
                        title = strings.stepFree,
                        subtitle = null,
                        checked = stepFree,
                        onCheckedChange = onToggleStepFree
                    )

                    HairlineInsetDivider()

                    SettingSwitchRow(
                        icon = TransitIcons.Sliders,
                        badgeBg = TransitColors.IconBg,
                        iconTint = TransitColors.Obsidian,
                        title = if (mr) "मोठा मजकूर (1.15×)" else "Large text (1.15×)",
                        subtitle = if (mr) "अ‍ॅपमधील सर्व अक्षरे मोठी दाखवा" else "Scales text cleanly across the app",
                        checked = accessibilityPrefs.largeText,
                        onCheckedChange = {
                            onChangeAccessibility(accessibilityPrefs.copy(largeText = it))
                        }
                    )

                    HairlineInsetDivider()

                    SettingSwitchRow(
                        icon = TransitIcons.Bus,
                        badgeBg = TransitColors.IconBg,
                        iconTint = TransitColors.Obsidian,
                        title = if (mr) "फक्त थेट मार्ग" else "Direct routes only",
                        subtitle = if (mr) "बस न बदलता थेट मार्गांना प्राधान्य" else "Avoid transfers when planning trips",
                        checked = accessibilityPrefs.preferDirectOnly,
                        onCheckedChange = {
                            onChangeAccessibility(accessibilityPrefs.copy(preferDirectOnly = it))
                        }
                    )

                    HairlineInsetDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clickable(role = Role.Button, onClick = onOpenApiKey)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconBadge(
                            icon = TransitIcons.Key,
                            bg = if (hasApiKey) TransitColors.TealTint else TransitColors.IconBg,
                            tint = if (hasApiKey) TransitColors.Teal else TransitColors.Obsidian
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.apiKeyTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TransitColors.Ink
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (hasApiKey) TransitColors.Teal else TransitColors.Subtle
                                        )
                                )
                                Text(
                                    text = if (hasApiKey) strings.apiKeySaved else strings.apiKeyMissing,
                                    fontSize = 12.sp,
                                    color = TransitColors.Muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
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
                }
            }

            // Presentation & Festival Routing Test Launcher (1-tap live judge demo)
            item(key = "festival_demo", contentType = "festival_demo") {
                SectionContainer(
                    title = if (mr) "सादरीकरण · सण व गर्दी चाचणी" else "Presentation · Festival routing test"
                ) {
                    Text(
                        text = if (mr) "सणांच्या दिवशी मार्ग कसे बदलतात ते एका टॅपमध्ये पहा"
                        else "Pick a date to see how crowds affect your trip.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = TransitColors.Muted,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PresentationScenario.entries.forEachIndexed { idx, scenario ->
                        if (idx > 0) HairlineInsetDivider()
                        val isReset = scenario == PresentationScenario.NORMAL_DAY
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clickable(role = Role.Button) { onLaunchDemoScenario(scenario) }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconBadge(
                                icon = if (isReset) TransitIcons.CheckCircle else TransitIcons.Bolt,
                                bg = if (isReset) TransitColors.IconBg else TransitColors.TealTint,
                                tint = if (isReset) TransitColors.Obsidian else TransitColors.Teal
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = if (mr) scenario.titleMr else scenario.titleEn,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TransitColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (mr) scenario.subtitleMr else scenario.subtitleEn,
                                    fontSize = 12.sp,
                                    color = TransitColors.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = TransitIcons.ArrowForward,
                                contentDescription = null,
                                tint = TransitColors.Subtle,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Help & Trust
            item(key = "help_trust", contentType = "help_trust") {
                Surface(
                    shape = SectionCardShape,
                    color = TransitColors.Card,
                    border = HairlineBorder,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clickable(role = Role.Button, onClick = onCallHelpline)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconBadge(
                                icon = TransitIcons.Phone,
                                bg = TransitColors.TealTint,
                                tint = TransitColors.Teal
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = strings.callHelpline,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TransitColors.Ink
                                )
                                Text(
                                    text = strings.helplineNumber,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TransitColors.Teal
                                )
                            }
                            Icon(
                                imageVector = TransitIcons.ArrowForward,
                                contentDescription = null,
                                tint = TransitColors.Subtle,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        HairlineInsetDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = TransitIcons.Shield,
                                contentDescription = null,
                                tint = TransitColors.Subtle,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(15.dp)
                            )
                            Text(
                                text = strings.trustNoLive,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = TransitColors.Muted,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Full-width Log Out button
            item(key = "logout_button", contentType = "logout_button") {
                Button(
                    onClick = onLogout,
                    shape = LogoutButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TransitColors.Dest.copy(alpha = 0.08f),
                        contentColor = TransitColors.Dest
                    ),
                    border = LogoutBorder,
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = TransitIcons.Logout,
                        contentDescription = null,
                        tint = TransitColors.Dest,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.logout,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TransitColors.Dest
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileHeaderSection(
    profile: UserProfile,
    strings: Strings
) {
    val displayName = profile.name.trim().ifBlank { strings.demoCommuter }
    val hasPhone = profile.phone.isNotBlank()
    val formattedPhone = if (profile.phone.length == 10 && profile.phone.all { it.isDigit() }) {
        "+91 ${profile.phone}"
    } else {
        profile.phone
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TransitColors.Card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CommuterAvatar(
                name = displayName,
                size = 60.dp,
                showOnlineDot = true
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = displayName,
                    fontSize = 22.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = TransitColors.Obsidian,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hasPhone) formattedPhone else strings.demoCommuter,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium,
                    color = TransitColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(thickness = HairlineBorderWidth, color = TransitColors.Border)
    }
}

@Composable
private fun SectionContainer(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
            color = TransitColors.Muted,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            shape = SectionCardShape,
            color = TransitColors.Card,
            border = HairlineBorder,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun HairlineInsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = HairlineBorderWidth,
        color = TransitColors.Border.copy(alpha = 0.7f)
    )
}

@Composable
private fun SavedPlaceRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconBadge(icon = icon, bg = badgeBg, tint = iconTint)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TransitColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TransitColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = TransitIcons.ArrowForward,
            contentDescription = null,
            tint = TransitColors.Subtle,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    badgeBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconBadge(icon = icon, bg = badgeBg, tint = iconTint)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TransitColors.Ink
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = TransitColors.Muted
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = TransitColors.Teal,
                checkedBorderColor = TransitColors.Teal,
                uncheckedThumbColor = TransitColors.Subtle,
                uncheckedTrackColor = TransitColors.IconBg,
                uncheckedBorderColor = TransitColors.Border
            )
        )
    }
}

@Composable
private fun OriginHubChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) TransitColors.Obsidian else TransitColors.IconBg,
        animationSpec = ColorTransitionSpec,
        label = "hubChipBg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else TransitColors.Ink,
        animationSpec = ColorTransitionSpec,
        label = "hubChipLabel"
    )
    Surface(
        shape = ChipShape,
        color = bg,
        border = if (selected) null else HairlineBorder,
        shadowElevation = 0.dp,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(ChipShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = label
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = TransitIcons.CheckCircle,
                    contentDescription = null,
                    tint = TransitColors.OlaLime,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IconBadge(
    icon: ImageVector,
    bg: Color = TransitColors.IconBg,
    tint: Color = TransitColors.Obsidian
) {
    val animatedBg by animateColorAsState(
        targetValue = bg,
        animationSpec = ColorTransitionSpec,
        label = "iconBadgeBg"
    )
    val animatedTint by animateColorAsState(
        targetValue = tint,
        animationSpec = ColorTransitionSpec,
        label = "iconBadgeTint"
    )
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(animatedBg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = animatedTint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ProfileLangPill(
    strings: Strings,
    lang: AppLanguage,
    onLang: (AppLanguage) -> Unit
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .semantics { contentDescription = strings.switchLanguage },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .height(34.dp)
                .clip(LangPillShape)
                .background(TransitColors.IconBg)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileLangSegment(
                label = strings.langEn,
                active = lang == AppLanguage.EN,
                onClick = { onLang(AppLanguage.EN) }
            )
            ProfileLangSegment(
                label = strings.langMr,
                active = lang == AppLanguage.MR,
                onClick = { onLang(AppLanguage.MR) }
            )
        }
    }
}

@Composable
private fun ProfileLangSegment(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (active) TransitColors.Obsidian else Color.Transparent,
        animationSpec = ColorTransitionSpec,
        label = "profileLangBg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (active) Color.White else TransitColors.Muted,
        animationSpec = ColorTransitionSpec,
        label = "profileLangLabel"
    )
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(LangSegmentShape)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                selected = active
                contentDescription = label
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1
        )
    }
}

private fun resolveTopHubs(places: List<Place>): List<Place> {
    if (places.isEmpty()) return emptyList()
    val byId = places.associateBy { it.id }
    val picked = mutableListOf<Place>()
    val seenIds = mutableSetOf<String>()

    for ((id, enNeedle, _) in PriorityHubSpecs) {
        val match = byId[id] ?: places.firstOrNull { place ->
            place.id !in seenIds && (
                place.nameEn.contains(enNeedle, ignoreCase = true) ||
                    place.aliases.any { it.equals(enNeedle, ignoreCase = true) }
                )
        }
        if (match != null && seenIds.add(match.id)) {
            picked += match
        }
    }

    if (picked.size < 6) {
        for (place in places) {
            if (picked.size >= 6) break
            if (seenIds.add(place.id)) {
                picked += place
            }
        }
    }
    return picked
}

private fun shortHubLabel(place: Place, lang: AppLanguage): String {
    val spec = PriorityHubSpecs.firstOrNull { it.first == place.id }
    if (spec != null) {
        return if (lang == AppLanguage.MR) spec.third else spec.second
    }
    val raw = place.displayName(lang)
    return if (raw.length > 20) raw.substring(0, 19).trimEnd() + "…" else raw
}

@Composable
private fun MileageStepperButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = ChipShape,
        color = if (enabled) TransitColors.Obsidian else TransitColors.IconBg,
        border = if (enabled) null else HairlineBorder,
        shadowElevation = 0.dp,
        modifier = Modifier
            .size(36.dp)
            .clip(ChipShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color.White else TransitColors.Subtle
            )
        }
    }
}

private fun vehiclePresetChipLabel(preset: VehiclePreset, mr: Boolean): String = when (preset) {
    VehiclePreset.COMMUTER_BIKE -> if (mr) "बाईक · 58 km/L" else "Commuter Bike · 58 km/L"
    VehiclePreset.MOTORCYCLE_150 -> if (mr) "150cc · 38 km/L" else "150cc · 38 km/L"
    VehiclePreset.HEAVY_BIKE -> if (mr) "हेवी बाईक · 14 km/L" else "Heavy Bike · 14 km/L"
    VehiclePreset.CAR_HATCHBACK -> if (mr) "कार · 16 km/L" else "Car · 16 km/L"
    VehiclePreset.SUV_V8 -> if (mr) "एसयूव्ही · 8 km/L" else "SUV · 8 km/L"
    VehiclePreset.EV_SCOOTER -> if (mr) "ईव्ही स्कूटर" else "EV Scooter"
    VehiclePreset.NONE -> if (mr) "नाही" else "None"
}
