package com.logix.transit.ui

import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.Place
import com.logix.transit.domain.ScreenFare
import com.logix.transit.ui.theme.TransitColors
import kotlinx.coroutines.delay

private const val QUOTE_LIFETIME_MS = 120_000L

@Composable
fun RideQuotePanel(
    origin: Place,
    destination: Place,
    mr: Boolean,
    partySize: Int = 1,
    s: Strings = Strings(if (mr) AppLanguage.MR else AppLanguage.EN)
) {
    val context = LocalContext.current
    val scan by RideScan.state.collectAsState()
    val connected by RideScan.connected.collectAsState()
    var disclosure by remember { mutableStateOf(false) }
    var allFares by remember(scan.startedAt) { mutableStateOf(false) }
    val matches = scan.origin == origin && scan.destination == destination
    val expires = scan.startedAt + QUOTE_LIFETIME_MS
    val fresh by key(expires, matches) {
        produceState(matches && SystemClock.elapsedRealtime() < expires) {
            if (value) {
                delay((expires - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                value = false
            }
        }
    }
    val results = scan.results.takeIf { fresh && !scan.running }.orEmpty()
    val offers = results.flatMap { result ->
        result.fares.filter { it.fitsGroup(partySize) }.map { result to it }
    }
    val verified = offers.filter { it.first.verified }.sortedBy { it.second.priceInr }
    val uncertain = offers.filterNot { it.first.verified }
    val apps = linkedMapOf("Uber" to TransitProvider.UBER, "Rapido" to TransitProvider.RAPIDO, "Ola" to TransitProvider.OLA_AUTO)
    fun open(name: String) {
        when (name) {
            "Ola" -> ExternalRideLauncher.openOla(context, origin, destination)
            "Uber" -> ExternalRideLauncher.openUber(context, origin, destination)
            "Rapido" -> ExternalRideLauncher.openRapido(context, origin, destination)
        }
    }
    // Collapsed: the lowest fare within each app. Apps are never ranked against each other here.
    fun shown(list: List<Pair<ScanResult, ScreenFare>>) =
        if (allFares) list else list.groupBy { it.first.provider }.values.map { rows -> rows.minBy { it.second.priceInr } }
    val hiddenFares = offers.size - shown(verified).size - shown(uncertain).size
    fun startScan() {
        if (connected) RideScan.start(origin, destination, mr) else disclosure = true
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (scan.running) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = TransitColors.Teal)
                Text(
                    s.checkingProvider(scan.active),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TransitColors.Obsidian
                )
                TextButton(
                    onClick = { RideScan.cancel() },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text(s.cancel) }
            }
        } else if (results.isEmpty()) {
            Button(
                onClick = { startScan() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .semantics { contentDescription = s.compareRides },
                shape = RoundedCornerShape(16.dp)
            ) {
                apps.values.forEach { app ->
                    ProviderLogoBadge(app, 24.dp)
                    Spacer(Modifier.width(4.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(s.compareRides, fontWeight = FontWeight.SemiBold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                apps.keys.forEach { name -> OpenAppChip(name, s, Modifier.weight(1f)) { open(name) } }
            }
        } else {
            if (verified.isNotEmpty()) {
                QuoteCard {
                    shown(verified).forEachIndexed { index, (result, fare) ->
                        if (index > 0) QuoteDivider()
                        QuoteLine(
                            name = result.provider,
                            app = apps.getValue(result.provider),
                            fare = fare,
                            s = s,
                            highlight = index == 0,
                            unavailable = false
                        ) { open(result.provider) }
                    }
                }
            }
            if (uncertain.isNotEmpty()) {
                Text(
                    s.pickupMayDiffer,
                    style = MaterialTheme.typography.labelMedium,
                    color = TransitColors.WarnInk
                )
                QuoteCard {
                    shown(uncertain).forEachIndexed { index, (result, fare) ->
                        if (index > 0) QuoteDivider()
                        QuoteLine(
                            name = result.provider,
                            app = apps.getValue(result.provider),
                            fare = fare,
                            s = s,
                            highlight = false,
                            unavailable = false
                        ) { open(result.provider) }
                    }
                }
            }
            val missing = apps.filter { (name, _) -> offers.none { it.first.provider == name } }
            if (missing.isNotEmpty()) {
                QuoteCard {
                    missing.entries.forEachIndexed { index, (name, provider) ->
                        if (index > 0) QuoteDivider()
                        QuoteLine(
                            name = name,
                            app = provider,
                            fare = null,
                            s = s,
                            highlight = false,
                            unavailable = true
                        ) { open(name) }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { startScan() }, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text(s.refreshFares)
                }
                if (allFares || hiddenFares > 0) {
                    TextButton(onClick = { allFares = !allFares }, modifier = Modifier.heightIn(min = 44.dp)) {
                        Text(if (allFares) s.showFewer else s.showAllFares(offers.size))
                    }
                }
            }
        }
    }
    if (disclosure) {
        AlertDialog(
            onDismissRequest = { disclosure = false },
            title = { Text(s.howFareComparisonWorks) },
            text = {
                Text(
                    s.fareComparisonDisclosure,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { disclosure = false },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text(s.cancel) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        disclosure = false
                        runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                            .onFailure { Toast.makeText(context, s.couldNotOpenSettings, Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text(s.openSettings) }
            }
        )
    }
}

// Screen quotes are for one vehicle. Never multiply a quote to cover a larger group.
private fun ScreenFare.fitsGroup(riders: Int): Boolean {
    val type = vehicle.lowercase()
    return when {
        "bike" in type || "moto" in type || "share" in type -> riders <= 1
        "auto" in type -> riders <= 3
        "xl" in type || "suv" in type -> riders <= 6
        else -> riders <= 4
    }
}

@Composable
private fun OpenAppChip(name: String, s: Strings, modifier: Modifier, open: () -> Unit) {
    Surface(
        onClick = open,
        shape = RoundedCornerShape(12.dp),
        color = TransitColors.Card,
        border = BorderStroke(1.dp, TransitColors.Border),
        modifier = modifier.heightIn(min = 44.dp).semantics { contentDescription = "${s.openRideApp} $name" }
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(name, style = MaterialTheme.typography.labelLarge, color = TransitColors.Obsidian, maxLines = 1)
            Spacer(Modifier.width(5.dp))
            Icon(TransitIcons.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp), tint = TransitColors.Subtle)
        }
    }
}

@Composable
private fun QuoteCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = TransitColors.Card,
        border = BorderStroke(1.dp, TransitColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun QuoteDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp),
        thickness = 0.75.dp,
        color = TransitColors.SurfaceSubtle
    )
}

@Composable
private fun QuoteLine(
    name: String,
    app: TransitProvider,
    fare: ScreenFare?,
    s: Strings,
    highlight: Boolean,
    unavailable: Boolean,
    open: () -> Unit
) {
    val vehicle = fare?.vehicle.orEmpty()
    val title = when {
        vehicle.isBlank() -> name
        vehicle.startsWith(name, ignoreCase = true) -> vehicle
        else -> "$name $vehicle"
    }
    val meta = when {
        fare != null -> listOfNotNull(
            fare.pickupMinutes?.let { s.pickupIn(it) },
            fare.tripMinutes?.let { s.rideIn(it) },
            fare.arrival?.let { s.arriveAt(it) }
        ).joinToString(" · ")
        unavailable -> s.fareUnavailable
        else -> ""
    }
    val price = when {
        fare != null -> "₹${fare.priceInr.toPlainString()}"
        else -> s.openRideApp
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (highlight) TransitColors.TealTint else TransitColors.Card)
            .clickable(role = Role.Button, onClick = open)
            .heightIn(min = 52.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = listOf(title, price, meta).filter { it.isNotBlank() }.joinToString(". ")
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProviderLogoBadge(app, 36.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TransitColors.Obsidian,
                maxLines = 1
            )
            if (meta.isNotBlank()) Text(
                meta,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = TransitColors.Muted,
                maxLines = 1
            )
        }
        Text(
            price,
            color = if (highlight || fare == null) TransitColors.TealDark else TransitColors.Ink,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp)
        )
        Icon(TransitIcons.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp), tint = TransitColors.Subtle)
    }
}
