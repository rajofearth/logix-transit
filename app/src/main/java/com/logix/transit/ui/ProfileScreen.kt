package com.logix.transit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import com.logix.transit.data.UserProfile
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

private val HairlineBorderWidth = 0.75.dp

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
    onBack: () -> Unit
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
                .background(Color.White)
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
            item(key = "profile_header") {
                ProfileHeaderSection(
                    profile = profile,
                    strings = strings
                )
            }

            // Quick Places
            item(key = "quick_places") {
                SectionContainer(
                    title = strings.savedPlaces,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    SavedPlaceRow(
                        title = prozoneLabel,
                        subtitle = if (mr) "सिडको · एपीआय कॉर्नर" else "CIDCO · API Corner",
                        icon = TransitIcons.Star,
                        badgeBg = TransitColors.TealTint,
                        iconTint = TransitColors.Teal,
                        onClick = { onSelectSavedDestination("Prozone Mall") }
                    )
                    HairlineInsetDivider()
                    SavedPlaceRow(
                        title = railwayLabel,
                        subtitle = if (mr) "स्टेशन रोड" else "Station Road",
                        icon = TransitIcons.Home,
                        badgeBg = TransitColors.SurfaceSubtle,
                        iconTint = TransitColors.Obsidian,
                        onClick = { onSelectSavedDestination("Railway Station") }
                    )
                    HairlineInsetDivider()
                    SavedPlaceRow(
                        title = airportLabel,
                        subtitle = if (mr) "चिकलठाणा" else "Chikalthana",
                        icon = TransitIcons.Work,
                        badgeBg = TransitColors.WalkTint,
                        iconTint = TransitColors.Walk,
                        onClick = { onSelectSavedDestination("Airport") }
                    )
                }
            }

            // Trip Settings
            item(key = "trip_settings") {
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
                        badgeBg = TransitColors.SurfaceSubtle,
                        iconTint = TransitColors.Obsidian,
                        title = strings.autoReadAloud,
                        subtitle = strings.autoReadAloudDesc,
                        checked = profile.autoReadAloud,
                        onCheckedChange = onToggleAutoRead
                    )

                    HairlineInsetDivider()

                    SettingSwitchRow(
                        icon = TransitIcons.Star,
                        badgeBg = TransitColors.AutoTint,
                        iconTint = TransitColors.Auto,
                        title = "${strings.student} (-67%)",
                        subtitle = null,
                        checked = studentConcession,
                        onCheckedChange = onToggleStudent
                    )

                    HairlineInsetDivider()

                    SettingSwitchRow(
                        icon = TransitIcons.Walk,
                        badgeBg = TransitColors.WalkTint,
                        iconTint = TransitColors.Walk,
                        title = strings.stepFree,
                        subtitle = null,
                        checked = stepFree,
                        onCheckedChange = onToggleStepFree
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
                            bg = if (hasApiKey) TransitColors.TealTint else TransitColors.SurfaceSubtle,
                            tint = if (hasApiKey) TransitColors.Teal else TransitColors.Muted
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
                                            if (hasApiKey) TransitColors.OlaGreen else TransitColors.Subtle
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

            // Help & Trust
            item(key = "help_trust") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(HairlineBorderWidth, TransitColors.Border),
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
            item(key = "logout_button") {
                Button(
                    onClick = onLogout,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TransitColors.AlertBg,
                        contentColor = TransitColors.Dest
                    ),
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
    val firstChar = profile.name.trim().firstOrNull()
    val initial = if (firstChar != null && (firstChar in 'A'..'Z' || firstChar in 'a'..'z')) {
        firstChar.uppercaseChar().toString()
    } else {
        null
    }
    val hasPhone = profile.phone.isNotBlank()
    val formattedPhone = if (profile.phone.length == 10 && profile.phone.all { it.isDigit() }) {
        "+91 ${profile.phone}"
    } else {
        profile.phone
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Clean 56dp Teal circle avatar with white initial
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(TransitColors.Teal),
                contentAlignment = Alignment.Center
            ) {
                if (initial != null) {
                    Text(
                        text = initial,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                } else {
                    Icon(
                        imageVector = TransitIcons.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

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
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(HairlineBorderWidth, TransitColors.Border),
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
                uncheckedThumbColor = TransitColors.Muted,
                uncheckedTrackColor = TransitColors.SurfaceSubtle,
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
        targetValue = if (selected) TransitColors.Obsidian else TransitColors.SurfaceSubtle,
        label = "hubChipBg"
    )
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = if (selected) null else BorderStroke(HairlineBorderWidth, TransitColors.Border),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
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
                color = if (selected) Color.White else TransitColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IconBadge(
    icon: ImageVector,
    bg: Color,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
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
                .clip(RoundedCornerShape(17.dp))
                .background(TransitColors.SurfaceSubtle)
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
        label = "profileLangBg"
    )
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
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
            color = if (active) Color.White else TransitColors.Muted,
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
