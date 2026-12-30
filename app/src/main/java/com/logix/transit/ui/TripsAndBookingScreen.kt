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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logix.transit.data.AccessibilityPrefs
import com.logix.transit.data.BookingHandoffs
import com.logix.transit.data.BookingPartner
import com.logix.transit.data.RouteHistoryEntry
import com.logix.transit.data.SavedTrip
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.RideQuoteOption
import com.logix.transit.domain.TransitDataset
import com.logix.transit.domain.UserVehicleProfile
import com.logix.transit.domain.VehiclePreset
import com.logix.transit.ui.theme.TransitColors
import kotlin.math.roundToInt

private val TripsSoftCardBg = Color(0xFFF5F6F8)
private val TripsSoftPillBg = Color(0xFFE8EBEF)
private val TripsSoftDivider = Color(0xFFE8EBEF)

private val RailIcon: ImageVector by lazy {
    ImageVector.Builder("Rail", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            addPathNodes(
                "M12,2c-4,0 -8,0.5 -8,4v9.5C4,17.43 5.57,19 7.5,19L6,20.5v0.5h2.23l2,-2H14l2,2h2v-0.5L16.5,19c1.93,0 3.5,-1.57 3.5,-3.5V6c0,-3.5 -3.58,-4 -8,-4zM7.5,17c-0.83,0 -1.5,-0.67 -1.5,-1.5S6.67,14 7.5,14s1.5,0.67 1.5,1.5S8.33,17 7.5,17zM11,10H6V6h5v4zM13,10V6h5v4h-5zM16.5,17c-0.83,0 -1.5,-0.67 -1.5,-1.5s0.67,-1.5 1.5,-1.5 1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5z"
            ),
            fill = SolidColor(Color.Black)
        )
    }.build()
}

private fun partnerIcon(category: String): ImageVector = when (category.uppercase()) {
    "BUS", "INTERCITY" -> TransitIcons.Bus
    "AUTO" -> TransitIcons.Auto
    "RAIL" -> RailIcon
    else -> Icons.Filled.Place
}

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
    modifier: Modifier = Modifier,
    routeTitle: String = "",
    userVehicle: UserVehicleProfile = UserVehicleProfile(),
    rideComparisons: List<RideQuoteOption> = emptyList(),
    onVehicleChange: (UserVehicleProfile) -> Unit = {},
    routeHistory: List<RouteHistoryEntry> = emptyList(),
    onOpenHistory: (RouteHistoryEntry) -> Unit = {},
    onClearHistory: () -> Unit = {},
    accessibilityPrefs: AccessibilityPrefs = AccessibilityPrefs(),
    onAccessibilityChange: (AccessibilityPrefs) -> Unit = {}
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
            .background(TransitColors.Card)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "trips_header") {
            Column {
                Text(
                    text = if (mr) "प्रवास आणि बुकिंग" else "Trips & Book",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = TransitColors.Ink
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (mr) {
                        "जतन केलेले मार्ग, पार्टनर अॅप्स आणि सेटिंग्ज"
                    } else {
                        "Saved commutes, booking apps & preferences"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TransitColors.Subtle
                )
            }
        }

        // Section 2b — Recent Routing History
        if (routeHistory.isNotEmpty()) {
            item(key = "section_route_history") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (mr) "अलीकडील प्रवास इतिहास" else "Recent Routes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TransitColors.Ink
                        )
                        Surface(
                            onClick = onClearHistory,
                            shape = RoundedCornerShape(999.dp),
                            color = TripsSoftPillBg
                        ) {
                            Text(
                                text = if (mr) "इतिहास साफ करा" else "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                color = TransitColors.Ink,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    RouteHistoryCard(
                        history = routeHistory,
                        mr = mr,
                        onOpenHistory = onOpenHistory
                    )
                }
            }
        }

        // Section 2c — Accessibility Controls
        item(key = "section_accessibility") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(
                    title = if (mr) "सुलभता सेटिंग्ज" else "Accessibility",
                    trailing = if (mr) "तुमच्या सोयीनुसार" else "On-device"
                )
                AccessibilityPrefsCard(
                    prefs = accessibilityPrefs,
                    mr = mr,
                    onChange = onAccessibilityChange
                )
            }
        }

        // Section 1 — Route Fare & Fuel Comparison
        if (rideComparisons.isNotEmpty()) {
            item(key = "section_route_comparison") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SectionLabel(
                            title = if (mr) "सध्याच्या मार्गासाठी तुलना" else "Compare for current route",
                            trailing = if (mr) "सर्वात स्वस्त प्रथम" else "Cheapest first"
                        )
                        if (routeTitle.isNotBlank()) {
                            Text(
                                text = routeTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TransitColors.Subtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    RouteComparisonCard(
                        rideComparisons = rideComparisons,
                        language = language,
                        onLaunchQuote = { quote ->
                            BookingHandoffs.launchRideDeepLink(
                                context = context,
                                packageName = quote.packageName,
                                deepLinkUri = quote.deepLinkUri,
                                fallbackWebUrl = quote.webUrl
                            )
                        }
                    )
                }
            }
        }

        // Section 2 — My Vehicle & Mileage Tracker
        item(key = "section_vehicle_mileage") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(
                    title = if (mr) "माझे वाहन आणि मायलेज" else "My Vehicle & Mileage",
                    trailing = if (userVehicle.preset == VehiclePreset.NONE) {
                        if (mr) "पर्यायी" else "Optional"
                    } else if (userVehicle.preset.isElectric) {
                        "EV"
                    } else {
                        "${formatMileageValue(userVehicle.kmPerLitre)} km/L"
                    }
                )
                VehicleMileageCard(
                    userVehicle = userVehicle,
                    language = language,
                    onVehicleChange = onVehicleChange
                )
            }
        }

        // Section 3 — Saved Commutes
        item(key = "section_saved_commutes") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(
                    title = if (mr) "पुढे सुरू ठेवा आणि बुक करा" else "Continue & Book",
                    trailing = if (mr) "पार्टनर अॅप्स" else "Partner apps"
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    partners.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { partner ->
                                PartnerAppCard(
                                    partner = partner,
                                    isInstalled = installedById[partner.id] == true,
                                    language = language,
                                    onClick = { BookingHandoffs.launch(context, partner) },
                                    onInstallClick = partner.packageName?.let { pkg ->
                                        { BookingHandoffs.openPlayStore(context, pkg) }
                                    },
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
        shape = RoundedCornerShape(20.dp),
        color = TripsSoftCardBg
    ) {
        if (savedTrips.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                savedTrips.forEachIndexed { index, trip ->
                    val originLabel = if (mr && trip.originNameMr.isNotBlank()) trip.originNameMr else trip.originNameEn
                    val destLabel = if (mr && trip.destNameMr.isNotBlank()) trip.destNameMr else trip.destNameEn
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 60.dp)
                            .clickable(role = Role.Button) { onOpenSavedTrip(trip) }
                            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(TransitColors.Card),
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
                            color = TripsSoftDivider,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
            ) {
                Text(
                    text = if (mr) {
                        "एका टॅपमध्ये पोहोचण्यासाठी 'योजना' मधून कोणताही मार्ग बुकमार्क करा"
                    } else {
                        "Bookmark any route from Plan to reach it in one tap"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TransitColors.Muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (mr) "जलद स्थानिक प्रवास" else "Quick local commutes",
                    style = MaterialTheme.typography.labelSmall,
                    color = TransitColors.Subtle,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                QUICK_COMMUTES.forEachIndexed { index, commute ->
                    val originLabel = if (mr) commute.originNameMr else commute.originNameEn
                    val destLabel = if (mr) commute.destNameMr else commute.destNameEn
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(role = Role.Button) { onOpenSavedTrip(commute) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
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
                            tint = TransitColors.Ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (index < QUICK_COMMUTES.lastIndex) {
                        HorizontalDivider(
                            color = TripsSoftDivider,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteComparisonCard(
    rideComparisons: List<RideQuoteOption>,
    language: AppLanguage,
    onLaunchQuote: (RideQuoteOption) -> Unit
) {
    val mr = language == AppLanguage.MR
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = TripsSoftCardBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rideComparisons.forEachIndexed { index, quote ->
                val isCheapest = index == 0
                val provider = if (mr && quote.providerNameMr.isNotBlank()) quote.providerNameMr else quote.providerNameEn
                val category = if (mr && quote.categoryMr.isNotBlank()) quote.categoryMr else quote.categoryEn
                val detail = if (mr && quote.detailMr.isNotBlank()) quote.detailMr else quote.detailEn
                val priceText = if (quote.minFareInr == quote.maxFareInr) {
                    "₹${quote.minFareInr}"
                } else {
                    "₹${quote.minFareInr}–${quote.maxFareInr}"
                }
                val canLaunch = !quote.packageName.isNullOrBlank() || !quote.webUrl.isNullOrBlank()
                val dotColor = remember(quote.accentHex) { Color(quote.accentHex) }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCheapest) TransitColors.Card else Color.Transparent,
                    border = if (isCheapest) BorderStroke(1.5.dp, TransitColors.Teal) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 64.dp)
                            .let { base ->
                                if (canLaunch) {
                                    base.clickable(role = Role.Button) { onLaunchQuote(quote) }
                                } else {
                                    base
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = provider,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TransitColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isCheapest) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = TransitColors.TealTint
                                    ) {
                                        Text(
                                            text = if (mr) "सर्वात स्वस्त" else "Cheapest",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = TransitColors.TealDark,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "$category · ${quote.etaMinutes} ${if (mr) "मि." else "min"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TransitColors.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = TransitColors.Subtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = priceText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isCheapest) TransitColors.TealDark else TransitColors.Ink,
                                maxLines = 1
                            )

                            if (canLaunch) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = TransitColors.Ink
                                ) {
                                    Text(
                                        text = if (mr) "उघडा →" else "Open →",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                val staticLabel = when (quote.id) {
                                    "smart_city_bus" -> if (mr) "बस" else "Bus"
                                    else -> if (mr) "स्वतःचे" else "Own"
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = TripsSoftPillBg
                                ) {
                                    Text(
                                        text = staticLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = TransitColors.Muted,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isCheapest && index < rideComparisons.lastIndex) {
                    HorizontalDivider(
                        color = TripsSoftDivider,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

private fun presetChipLabel(preset: VehiclePreset, mr: Boolean): String = when (preset) {
    VehiclePreset.NONE -> if (mr) "नाही" else "None"
    VehiclePreset.COMMUTER_BIKE -> if (mr) "कॉम्युटर बाईक ~58" else "Commuter Bike ~58 km/L"
    VehiclePreset.MOTORCYCLE_150 -> if (mr) "150–250cc ~38" else "150–250cc ~38 km/L"
    VehiclePreset.HEAVY_BIKE -> if (mr) "हेवी बाईक ~14" else "Heavy / V8 Bike ~14 km/L"
    VehiclePreset.CAR_HATCHBACK -> if (mr) "कार ~16" else "Car ~16 km/L"
    VehiclePreset.SUV_V8 -> if (mr) "SUV / V8 ~8" else "SUV / V8 ~8 km/L"
    VehiclePreset.EV_SCOOTER -> if (mr) "इलेक्ट्रिक स्कूटर" else "EV Scooter"
}

private fun formatMileageValue(kmPerLitre: Double): String =
    kmPerLitre.roundToInt().toString()

@Composable
private fun VehicleMileageCard(
    userVehicle: UserVehicleProfile,
    language: AppLanguage,
    onVehicleChange: (UserVehicleProfile) -> Unit
) {
    val mr = language == AppLanguage.MR
    val preset = userVehicle.preset
    val presets = remember { VehiclePreset.entries }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = TripsSoftCardBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (mr) {
                    "बस विरुद्ध तुमच्या वाहनाचा इंधन खर्च तपासा"
                } else {
                    "Compare Smart City Bus against your vehicle's fuel cost"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TransitColors.Muted,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(presets, key = { it.name }) { item ->
                    val selected = item == preset
                    Surface(
                        onClick = {
                            onVehicleChange(
                                userVehicle.copy(
                                    preset = item,
                                    kmPerLitre = item.defaultKmPerLitre
                                )
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) TransitColors.Ink else TransitColors.Card,
                        border = if (selected) null else BorderStroke(1.dp, TripsSoftDivider)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = presetChipLabel(item, mr),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (selected) Color.White else TransitColors.Ink,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (preset != VehiclePreset.NONE && !preset.isElectric) {
                val activeKmpl = (if (userVehicle.kmPerLitre > 0.0) userVehicle.kmPerLitre else preset.defaultKmPerLitre)
                    .coerceIn(4.0, 120.0)
                val fuelPrice = (if (userVehicle.fuelPriceInrPerLitre > 0.0) userVehicle.fuelPriceInrPerLitre else 104.0)
                    .roundToInt()

                HorizontalDivider(
                    color = TripsSoftDivider,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (mr) "मायलेज (km/L)" else "Mileage (km/L)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TransitColors.Ink
                        )
                        Text(
                            text = "${if (mr) "इंधन" else "Fuel"} ₹$fuelPrice/L · ${if (mr) preset.rangeNoteMr else preset.rangeNoteEn}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = TransitColors.Subtle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = {
                                val next = (activeKmpl - 2.0).coerceAtLeast(4.0)
                                onVehicleChange(userVehicle.copy(kmPerLitre = next))
                            },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = TransitColors.Card,
                            border = BorderStroke(1.dp, TripsSoftDivider)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "−2",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = TransitColors.Ink
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TransitColors.TealTint,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "${formatMileageValue(activeKmpl)} km/L",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = TransitColors.TealDark,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                val next = (activeKmpl + 2.0).coerceAtMost(120.0)
                                onVehicleChange(userVehicle.copy(kmPerLitre = next))
                            },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = TransitColors.Card,
                            border = BorderStroke(1.dp, TripsSoftDivider)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+2",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = TransitColors.Ink
                                )
                            }
                        }
                    }
                }
            } else if (preset.isElectric) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(TransitColors.Teal)
                    )
                    Text(
                        text = if (mr) preset.rangeNoteMr else preset.rangeNoteEn,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = TransitColors.TealDark
                    )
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
    onInstallClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val mr = language == AppLanguage.MR
    val accentColor = remember(partner.accentHex) { Color(partner.accentHex) }
    val title = if (mr && partner.nameMr.isNotBlank()) partner.nameMr else partner.nameEn
    val subtitle = if (mr && partner.subtitleMr.isNotBlank()) partner.subtitleMr else partner.subtitleEn

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 142.dp),
        shape = RoundedCornerShape(18.dp),
        color = TripsSoftCardBg,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = partnerIcon(partner.category),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = if (isInstalled) {
                            if (mr) "अॅप" else "App"
                        } else {
                            partner.category
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TransitColors.Subtle
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isInstalled) TransitColors.Ink else TripsSoftPillBg
                ) {
                    Text(
                        text = if (mr) "उघडा →" else "Open →",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isInstalled) Color.White else TransitColors.Ink,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (!isInstalled && onInstallClick != null) {
                    Surface(
                        onClick = onInstallClick,
                        shape = RoundedCornerShape(999.dp),
                        color = TransitColors.Card
                    ) {
                        Text(
                            text = if (mr) "इंस्टॉल" else "Install",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TransitColors.TealDark,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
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
        shape = RoundedCornerShape(20.dp),
        color = TripsSoftCardBg
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Gemini AI Key row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .clickable(role = Role.Button, onClick = onOpenApiKey)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (hasApiKey) TransitColors.TealTint else TransitColors.Card),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TransitIcons.Key,
                        contentDescription = null,
                        tint = if (hasApiKey) TransitColors.TealDark else TransitColors.Ink,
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
                        color = TransitColors.Subtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (hasApiKey) TransitColors.TealTint else TripsSoftPillBg
                ) {
                    Text(
                        text = if (hasApiKey) {
                            if (mr) "सक्रिय" else "Active"
                        } else {
                            if (mr) "ऑफलाइन" else "Offline"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasApiKey) TransitColors.TealDark else TransitColors.Muted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                color = TripsSoftDivider,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // Language row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        color = TransitColors.Subtle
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
        shape = RoundedCornerShape(12.dp),
        color = if (selected) TransitColors.Ink else TransitColors.Card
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
        shape = RoundedCornerShape(20.dp),
        color = if (expanded) TransitColors.Card else TripsSoftCardBg,
        border = if (expanded) BorderStroke(1.5.dp, TransitColors.Ink) else null,
        shadowElevation = if (expanded) 4.dp else 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (expanded) TripsSoftCardBg else TransitColors.Card),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = TransitColors.Ink,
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
                        color = TransitColors.Subtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (expanded) TripsSoftCardBg else TransitColors.Card),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (expanded) {
                            if (mr) "लपवा" else "Collapse"
                        } else {
                            if (mr) "तपशील पहा" else "Expand details"
                        },
                        tint = TransitColors.Ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = expandSpec) + fadeIn(animationSpec = fadeSpec),
                exit = shrinkVertically(animationSpec = expandSpec) + fadeOut(animationSpec = fadeSpec)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = TripsSoftDivider)

                    // ASCDCL official fare slabs
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Button(
                        onClick = { onCallHelpline(helpline) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TransitColors.Ink,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = Color.White,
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
                            color = Color.White
                        )
                    }

                    // Honest prototype schedule & unverified step-free notice
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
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
                            modifier = Modifier.padding(12.dp)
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
        shape = RoundedCornerShape(14.dp),
        color = TripsSoftCardBg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = fare,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TransitColors.Ink
            )
            Text(
                text = range,
                style = MaterialTheme.typography.bodySmall,
                color = TransitColors.Subtle,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RouteHistoryCard(
    history: List<RouteHistoryEntry>,
    mr: Boolean,
    onOpenHistory: (RouteHistoryEntry) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = TripsSoftCardBg
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            history.take(6).forEachIndexed { idx, entry ->
                val from = if (mr && entry.originNameMr.isNotBlank()) entry.originNameMr else entry.originNameEn
                val to = if (mr && entry.destNameMr.isNotBlank()) entry.destNameMr else entry.destNameEn
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp)
                        .clickable(role = Role.Button) { onOpenHistory(entry) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$from → $to",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TransitColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entry.fareSummary} · ${if (mr) "${entry.durationMinutes} मि." else "${entry.durationMinutes} min"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TransitColors.Muted
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TransitColors.Muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (idx < minOf(history.size, 6) - 1) {
                    HorizontalDivider(
                        color = TripsSoftDivider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AccessibilityPrefsCard(
    prefs: AccessibilityPrefs,
    mr: Boolean,
    onChange: (AccessibilityPrefs) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = TripsSoftCardBg
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            AccessibilityToggleRow(
                title = if (mr) "मोठा मजकूर (1.18×)" else "Large text (1.18×)",
                subtitle = if (mr) "वाचण्यासाठी मोठे अक्षर" else "Increase font scale across screens",
                enabled = prefs.largeText,
                onToggle = { onChange(prefs.copy(largeText = !prefs.largeText)) }
            )
            HorizontalDivider(color = TripsSoftDivider, modifier = Modifier.padding(horizontal = 16.dp))
            AccessibilityToggleRow(
                title = if (mr) "उच्च कॉन्ट्रास्ट" else "High contrast",
                subtitle = if (mr) "तीक्ष्ण बॉर्डर्स आणि मजकूर" else "Stronger outlines for outdoor glare",
                enabled = prefs.highContrast,
                onToggle = { onChange(prefs.copy(highContrast = !prefs.highContrast)) }
            )
            HorizontalDivider(color = TripsSoftDivider, modifier = Modifier.padding(horizontal = 16.dp))
            AccessibilityToggleRow(
                title = if (mr) "टप्पे आपोआप वाचून दाखवा" else "Auto-read steps aloud",
                subtitle = if (mr) "प्रवास तपशील उघडताच TTS सुरू" else "Start Android TTS when opening route steps",
                enabled = prefs.autoReadSteps,
                onToggle = { onChange(prefs.copy(autoReadSteps = !prefs.autoReadSteps)) }
            )
            HorizontalDivider(color = TripsSoftDivider, modifier = Modifier.padding(horizontal = 16.dp))
            AccessibilityToggleRow(
                title = if (mr) "फक्त थेट मार्ग (बदल नाही)" else "Direct routes only (0 transfers)",
                subtitle = if (mr) "बस बदल टाळण्यासाठी कमाल बदल 0 ठेवा" else "Avoid transfers by filtering to direct trips",
                enabled = prefs.preferDirectOnly,
                onToggle = { onChange(prefs.copy(preferDirectOnly = !prefs.preferDirectOnly)) }
            )
        }
    }
}

@Composable
private fun AccessibilityToggleRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TransitColors.Ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TransitColors.Muted
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (enabled) TransitColors.Ink else TripsSoftPillBg
        ) {
            Text(
                text = if (enabled) "ON" else "OFF",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) Color.White else TransitColors.Muted,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}
