package com.logix.transit.ui

import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.logix.transit.domain.Place
import com.logix.transit.domain.ScreenFare
import com.logix.transit.ui.theme.TransitColors
import kotlinx.coroutines.delay

private const val QUOTE_LIFETIME_MS = 120_000L

@Composable
fun RideQuotePanel(origin: Place, destination: Place, mr: Boolean, partySize: Int = 1) {
    val context = LocalContext.current
    val scan by RideScan.state.collectAsState()
    val connected by RideScan.connected.collectAsState()
    var disclosure by remember { mutableStateOf(false) }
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
    val cancel = if (mr) "रद्द करा" else "Cancel"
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
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (scan.running) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(if (mr) "तपासत आहे · ${scan.active}" else "Checking ${scan.active}…", Modifier.weight(1f))
                TextButton(onClick = { RideScan.cancel() }) { Text(cancel) }
            }
        } else if (results.isEmpty()) {
            Button(
                onClick = { if (connected) RideScan.start(origin, destination) else disclosure = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                apps.values.forEach { app ->
                    ProviderLogoBadge(app, 24.dp)
                    Spacer(Modifier.width(4.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (mr) "राइडची तुलना करा" else "Compare rides", fontWeight = FontWeight.SemiBold)
            }
        } else {
            verified.forEachIndexed { index, (result, fare) ->
                QuoteLine(result.provider, apps.getValue(result.provider), fare, mr, index == 0) { open(result.provider) }
            }
            if (uncertain.isNotEmpty()) {
                Text(if (mr) "पिकअप वेगळा असू शकतो" else "Pickup may differ",
                    style = MaterialTheme.typography.labelMedium, color = TransitColors.WarnInk)
                uncertain.forEach { (result, fare) ->
                    QuoteLine(result.provider, apps.getValue(result.provider), fare, mr, false) { open(result.provider) }
                }
            }
            apps.forEach { (name, provider) ->
                if (offers.none { it.first.provider == name }) {
                    QuoteLine(name, provider, null, mr, false) { open(name) }
                }
            }
            TextButton(onClick = { if (connected) RideScan.start(origin, destination) else disclosure = true },
                modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(if (mr) "पुन्हा तपासा" else "Refresh fares")
            }
        }
    }
    if (disclosure) {
        AlertDialog(
            onDismissRequest = { disclosure = false },
            title = { Text(if (mr) "भाडे कसे तपासले जाते?" else "How fare comparison works") },
            text = {
                Text(
                    if (mr) "तुम्ही तुलना सुरू केल्यावर Logix Transit आपोआप उबर व ओलाला पिकअप आणि गंतव्य पाठवते. रॅपिडोला फक्त गंतव्य पाठवते. बुकिंग होत नाही.\n\nAccessibility सेवेने राइड अ‍ॅपच्या स्क्रीनवरील मजकूर वाचला जातो. तो फक्त फोनच्या तात्पुरत्या मेमरीत वापरला जातो.\n\nसेटिंग्जमध्ये डाउनलोड केलेल्या सेवांमध्ये Logix ride comparison सुरू करा. परत येऊन तुलना करा. सेवा बंद करण्यासाठी त्याच सेटिंग्ज वापरा."
                    else "When you tap Compare rides, Logix Transit sends pickup and destination to Uber and Ola, and destination to Rapido. It switches apps automatically. Rapido chooses the pickup. Returning to Logix stops the scan. No ride is booked.\n\nThe accessibility service reads visible text on ride screens to find fares and times. Logix Transit processes that text locally in memory only.\n\nIn Accessibility settings, find Logix ride comparison under installed or downloaded apps, enable it once, then return here. You can turn it off there anytime.",
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            dismissButton = { TextButton(onClick = { disclosure = false }) { Text(cancel) } },
            confirmButton = {
                TextButton(onClick = {
                    disclosure = false
                    runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        .onFailure { Toast.makeText(context, if (mr) "सेटिंग्ज उघडता आल्या नाहीत" else "Couldn’t open settings", Toast.LENGTH_SHORT).show() }
                }) { Text(if (mr) "सेटिंग्ज उघडा" else "Open settings") }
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
private fun QuoteLine(
    name: String, app: TransitProvider, fare: ScreenFare?, mr: Boolean, highlight: Boolean, open: () -> Unit
) {
    val times = listOfNotNull(
        fare?.pickupMinutes?.let { if (mr) "पिकअप $it मि." else "Pickup $it min" },
        fare?.tripMinutes?.let { if (mr) "प्रवास $it मि." else "Ride $it min" },
        fare?.arrival?.let { if (mr) "आगमन $it" else "Arrive $it" }
    )
    Surface(onClick = open, shape = RoundedCornerShape(14.dp),
        color = if (highlight) TransitColors.TealTint else TransitColors.SurfaceSubtle) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ProviderLogoBadge(app, 30.dp)
            Column(Modifier.weight(1f)) {
                val vehicle = fare?.vehicle.orEmpty()
                Text(when {
                    vehicle.isBlank() -> name
                    vehicle.startsWith(name, ignoreCase = true) -> vehicle
                    else -> "$name $vehicle"
                }, style = MaterialTheme.typography.titleSmall)
                if (times.isNotEmpty()) Text(times.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = TransitColors.Muted)
                if (fare == null) Text(if (mr) "भाडे उपलब्ध नाही" else "Fare unavailable", style = MaterialTheme.typography.bodySmall, color = TransitColors.Muted)
            }
            Text(if (fare != null) "₹${fare.priceInr.toPlainString()}" else if (mr) "उघडा" else "Open",
                color = if (highlight || fare == null) TransitColors.TealDark else TransitColors.Ink,
                fontWeight = FontWeight.SemiBold)
            Icon(TransitIcons.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp), tint = TransitColors.Subtle)
        }
    }
}

