package com.logix.transit.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.logix.transit.data.BookingHandoffs
import com.logix.transit.data.BookingPartner
import com.logix.transit.data.SavedTrip
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.TransitDataset
import com.logix.transit.ui.theme.TransitColors

private val QUICK_COMMUTES: List<SavedTrip> = listOf(
    SavedTrip(
        originId = "place_railway_station",
        destinationId = "place_prozone_mall",
        originNameEn = "Railway Station",
        originNameMr = "रेल्वे स्टेशन",
        destNameEn = "Prozone Mall",
        destNameMr = "प्रोझोन मॉल"
    ),
    SavedTrip(
        originId = "place_bamu",
        destinationId = "place_airport",
        originNameEn = "Dr. BAMU",
        originNameMr = "डॉ. बामू विद्यापीठ",
        destNameEn = "Airport",
        destNameMr = "विमानतळ"
    ),
    SavedTrip(
        originId = "place_waluj_midc",
        destinationId = "place_cidco",
        originNameEn = "Waluj MIDC",
        originNameMr = "वाळूज MIDC",
        destNameEn = "CIDCO",
        destNameMr = "सिडको"
    )
)

@Composable
fun TripsAndBookingScreen(
    savedTrips: List<SavedTrip>,
    dataset: TransitDataset?,
    language: AppLanguage,
    hasApiKey: Boolean,
    onOpenSavedTrip: (SavedTrip) -> Unit,
    onRemoveSavedTrip: (SavedTrip) -> Unit,
    onOpenApiKey: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val mr = language == AppLanguage.MR
    val context = LocalContext.current
    val partners = remember { BookingHandoffs.allPartners() }
    val installedById = remember(context, partners) {
        partners.associate { partner ->
            partner.id to BookingHandoffs.isInstalled(context, partner.packageName)
        }
    }
    var trustExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(TransitColors.Canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "trips_header") {
            Column {
                Text(
                    text = if (mr) "प्रवास आणि बुकिंग" else "Trips & Booking",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TransitColors.Ink
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (mr) {
                        "जतन केलेले मार्ग, पार्टनर अॅप्स आणि सेटिंग्ज"
                    } else {
                        "Saved commutes, booking apps & preferences"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TransitColors.Muted
                )
            }
        }

        // Section 1 — Saved Commutes
        item(key = "section_saved_commutes") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(
                    title = if (mr) "जतन केलेले प्रवास" else "Saved Commutes",
                    trailing = if (savedTrips.isNotEmpty()) "${savedTrips.size}" else null
                )
                SavedCommutesCard(
                    savedTrips = savedTrips,
                    language = language,
                    onOpenSavedTrip = onOpenSavedTrip,
                    onRemoveSavedTrip = onRemoveSavedTrip
                )
            }
        }

        // Section 2 — Continue & Book (Partner Apps)
        item(key = "section_partner_booking") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(
                    title = if (mr) "पुढे सुरू ठेवा आणि बुक करा" else "Continue & Book",
                    trailing = if (mr) "पार्टनर अॅप्स" else "Partner apps"
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    partners.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { partner ->
                                PartnerAppCard(
                                    partner = partner,
                                    isInstalled = installedById[partner.id] == true,
                                    language = language,
                                    onClick = { BookingHandoffs.launch(context, partner) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Section 3 — Preferences & AI
        item(key = "section_preferences") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(
                    title = if (mr) "प्राधान्ये आणि AI" else "Preferences & AI"
                )
                PreferencesCard(
                    language = language,
                    hasApiKey = hasApiKey,
                    onOpenApiKey = onOpenApiKey,
                    onLanguageChange = onLanguageChange
                )
            }
        }

        // Section 4 — Fares, Accessibility & Data Trust
        item(key = "section_trust") {
            FaresAndTrustCard(
                dataset = dataset,
                language = language,
                expanded = trustExpanded,
                onToggle = { trustExpanded = !trustExpanded },
                onCallHelpline = { number ->
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(dialIntent) }
                }
            )
        }
    }
}

@Composable
private fun SectionLabel(
    title: String,
    trailing: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = TransitColors.Muted
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = TransitColors.Subtle
            )
        }
    }
}

@Composable
private fun SavedCommutesCard(
    savedTrips: List<SavedTrip>,
    language: AppLanguage,
    onOpenSavedTrip: (SavedTrip) -> Unit,
    onRemoveSavedTrip: (SavedTrip) -> Unit
) {
    val mr = language == AppLanguage.MR
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.Card,
        border = BorderStroke(1.dp, TransitColors.Border)
    ) {
        if (savedTrips.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                savedTrips.forEachIndexed { index, trip ->
                    val originLabel = if (mr && trip.originNameMr.isNotBlank()) trip.originNameMr else trip.originNameEn
                    val destLabel = if (mr && trip.destNameMr.isNotBlank()) trip.destNameMr else trip.destNameEn
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .clickable(role = Role.Button) { onOpenSavedTrip(trip) }
                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(TransitColors.TealTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = TransitColors.Teal,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "$originLabel → $destLabel",
                                style = MaterialTheme.typography.titleMedium,
                                color = TransitColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (mr) "योजना करण्यासाठी टॅप करा" else "Tap to plan now",
                                style = MaterialTheme.typography.bodySmall,
                                color = TransitColors.Subtle
                            )
                        }
                        IconButton(
                            onClick = { onRemoveSavedTrip(trip) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (mr) "जतन केलेला प्रवास काढा" else "Remove saved trip",
                                tint = TransitColors.Subtle,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (index < savedTrips.lastIndex) {
                        HorizontalDivider(
                            color = TransitColors.Border,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = if (mr) {
                        "एका टॅपमध्ये पोहोचण्यासाठी 'योजना' मधून कोणताही मार्ग बुकमार्क करा"
                    } else {
                        "Bookmark any route from Plan to reach it in one tap"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TransitColors.Muted,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (mr) "जलद स्थानिक प्रवास" else "Quick local commutes",
                    style = MaterialTheme.typography.labelSmall,
                    color = TransitColors.Subtle,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
                QUICK_COMMUTES.forEachIndexed { index, commute ->
                    val originLabel = if (mr) commute.originNameMr else commute.originNameEn
                    val destLabel = if (mr) commute.destNameMr else commute.destNameEn
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(role = Role.Button) { onOpenSavedTrip(commute) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(TransitColors.Teal)
                        )
                        Text(
                            text = "$originLabel → $destLabel",
                            style = MaterialTheme.typography.titleSmall,
                            color = TransitColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = TransitColors.Teal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (index < QUICK_COMMUTES.lastIndex) {
                        HorizontalDivider(
                            color = TransitColors.Border,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerAppCard(
    partner: BookingPartner,
    isInstalled: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mr = language == AppLanguage.MR
    val accentColor = remember(partner.accentHex) { Color(partner.accentHex) }
    val title = if (mr && partner.nameMr.isNotBlank()) partner.nameMr else partner.nameEn
    val subtitle = if (mr && partner.subtitleMr.isNotBlank()) partner.subtitleMr else partner.subtitleEn

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 118.dp),
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.Card,
        border = BorderStroke(1.dp, TransitColors.Border),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = partner.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    if (isInstalled) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TransitColors.TealTint
                        ) {
                            Text(
                                text = if (mr) "इंस्टॉल" else "Installed",
                                style = MaterialTheme.typography.labelSmall,
                                color = TransitColors.TealDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TransitColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TransitColors.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = if (isInstalled) {
                    if (mr) "अॅप उघडा →" else "Open app →"
                } else {
                    if (mr) "वेब उघडा →" else "Open web →"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (isInstalled) TransitColors.TealDark else TransitColors.Muted
            )
        }
    }
}

@Composable
private fun PreferencesCard(
    language: AppLanguage,
    hasApiKey: Boolean,
    onOpenApiKey: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val mr = language == AppLanguage.MR
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.Card,
        border = BorderStroke(1.dp, TransitColors.Border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Gemini AI Key row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 60.dp)
                    .clickable(role = Role.Button, onClick = onOpenApiKey)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (hasApiKey) TransitColors.TealTint else TransitColors.SurfaceSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TransitIcons.Key,
                        contentDescription = null,
                        tint = if (hasApiKey) TransitColors.TealDark else TransitColors.Muted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (mr) "Gemini AI की" else "Gemini AI Key",
                        style = MaterialTheme.typography.titleMedium,
                        color = TransitColors.Ink
                    )
                    Text(
                        text = if (hasApiKey) {
                            if (mr) "नैसर्गिक भाषा आणि प्रवास सूचना सुरू" else "Natural-language planning & insights on"
                        } else {
                            if (mr) "ऑफलाइन नियोजक की शिवायही चालतो" else "Offline planner works without a key"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TransitColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (hasApiKey) TransitColors.TealTint else TransitColors.SurfaceSubtle
                ) {
                    Text(
                        text = if (hasApiKey) {
                            if (mr) "सक्रिय" else "Active"
                        } else {
                            if (mr) "ऑफलाइन" else "Offline mode"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasApiKey) TransitColors.TealDark else TransitColors.Muted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TransitColors.Subtle,
                    modifier = Modifier.size(20.dp)
                )
            }

            HorizontalDivider(
                color = TransitColors.Border,
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            // Language row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 60.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (mr) "भाषा" else "Language",
                        style = MaterialTheme.typography.titleMedium,
                        color = TransitColors.Ink
                    )
                    Text(
                        text = if (mr) "इंग्रजी किंवा मराठी निवडा" else "Switch between English & Marathi",
                        style = MaterialTheme.typography.bodySmall,
                        color = TransitColors.Muted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LanguageToggleButton(
                        label = "EN",
                        selected = language == AppLanguage.EN,
                        onClick = { onLanguageChange(AppLanguage.EN) }
                    )
                    LanguageToggleButton(
                        label = "मराठी",
                        selected = language == AppLanguage.MR,
                        onClick = { onLanguageChange(AppLanguage.MR) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageToggleButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.defaultMinSize(minWidth = 56.dp, minHeight = 48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) TransitColors.Teal else TransitColors.SurfaceSubtle,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) TransitColors.Teal else TransitColors.Border
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) Color.White else TransitColors.Ink
            )
        }
    }
}

@Composable
private fun FaresAndTrustCard(
    dataset: TransitDataset?,
    language: AppLanguage,
    expanded: Boolean,
    onToggle: () -> Unit,
    onCallHelpline: (String) -> Unit
) {
    val mr = language == AppLanguage.MR
    val helpline = dataset?.helplineNumber?.takeIf { it.isNotBlank() } ?: "7507953828"
    val datasetDate = dataset?.generatedDate?.takeIf { it.isNotBlank() } ?: "2026-12-30"
    val attribution = dataset?.attribution?.takeIf { it.isNotBlank() }
        ?: "ASCDCL Smart City Bus schedules & fares; OpenStreetMap contributors (ODbL)"

    val expandSpec = remember {
        spring<IntSize>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }
    val fadeSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.Card,
        border = BorderStroke(1.dp, TransitColors.Border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 58.dp)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(TransitColors.SurfaceSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = TransitColors.Muted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (mr) "भाडे, सुलभता आणि डेटा विश्वास" else "Fares, Accessibility & Data Trust",
                        style = MaterialTheme.typography.titleMedium,
                        color = TransitColors.Ink
                    )
                    Text(
                        text = if (mr) {
                            "ASCDCL भाडे टप्पे · हेल्पलाइन $helpline · OSM ODbL"
                        } else {
                            "ASCDCL fare slabs · Helpline $helpline · OSM ODbL"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TransitColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) {
                        if (mr) "लपवा" else "Collapse"
                    } else {
                        if (mr) "तपशील पहा" else "Expand details"
                    },
                    tint = TransitColors.Muted,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = expandSpec) + fadeIn(animationSpec = fadeSpec),
                exit = shrinkVertically(animationSpec = expandSpec) + fadeOut(animationSpec = fadeSpec)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = TransitColors.Border)

                    // ASCDCL official fare slabs
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (mr) "अधिकृत ASCDCL भाडे टप्पे" else "Official ASCDCL fare stages",
                            style = MaterialTheme.typography.titleSmall,
                            color = TransitColors.Ink
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FareStageChip(range = "0–2 km", fare = "₹5", modifier = Modifier.weight(1f))
                            FareStageChip(range = "2.1–8 km", fare = "₹10", modifier = Modifier.weight(1f))
                            FareStageChip(range = "8.1–14 km", fare = "₹15", modifier = Modifier.weight(1f))
                        }

                        Text(
                            text = if (mr) {
                                "सवलती: विद्यार्थी 66.67% · दिव्यांग (PwD) 75%"
                            } else {
                                "Concessions: Student 66.67% · PwD 75%"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TransitColors.Muted
                        )
                    }

                    // Helpline button
                    OutlinedButton(
                        onClick = { onCallHelpline(helpline) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TransitColors.Teal)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = TransitColors.TealDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (mr) {
                                "स्मार्ट सिटी बस हेल्पलाइन: $helpline"
                            } else {
                                "Smart City Bus Helpline: $helpline"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TransitColors.TealDark
                        )
                    }

                    // Honest prototype schedule & unverified step-free notice
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = TransitColors.Warn
                    ) {
                        Text(
                            text = if (mr) {
                                "प्रोटोटाइप वेळापत्रक व सुलभता सूचना: बस वेळा आणि मार्ग अंदाज आहेत; पायऱ्यांशिवाय (step-free) प्रवेशाची अधिकृत पुष्टी अद्याप उपलब्ध नाही. कृपया Chalo किंवा चालकाकडे खात्री करा."
                            } else {
                                "Prototype schedule & accessibility notice: Bus timings and frequencies are estimates, and step-free / wheelchair boarding status is currently unverified. Please confirm with Chalo or the bus operator."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TransitColors.WarnInk,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    // OSM ODbL attribution & dataset date
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = attribution,
                            style = MaterialTheme.typography.bodySmall,
                            color = TransitColors.Muted
                        )
                        Text(
                            text = if (mr) {
                                "नकाशा डेटा © OpenStreetMap योगदानकर्ते (ODbL) · डेटा तारीख: $datasetDate"
                            } else {
                                "Map data © OpenStreetMap contributors (ODbL) · Dataset date: $datasetDate"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TransitColors.Subtle
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FareStageChip(
    range: String,
    fare: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = TransitColors.SurfaceSubtle,
        border = BorderStroke(1.dp, TransitColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = fare,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TransitColors.TealDark
            )
            Text(
                text = range,
                style = MaterialTheme.typography.bodySmall,
                color = TransitColors.Muted,
                maxLines = 1
            )
        }
    }
}
