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
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.Place
import com.logix.transit.domain.ScreenFare
import com.logix.transit.ui.theme.TransitColors
import kotlinx.coroutines.delay

private const val QUOTE_LIFETIME_MS = 120_000L

@Composable
fun RideQuotePanel(origin: Place, destination: Place, mr: Boolean) {
    val context = LocalContext.current
    val scan by RideScan.state.collectAsState()
    val connected by RideScan.connected.collectAsState()
    var disclosure by remember { mutableStateOf(false) }
    var confirmProvider by remember(scan.startedAt, origin, destination) { mutableStateOf<String?>(null) }
    val language = if (mr) AppLanguage.MR else AppLanguage.EN
    val route = "${origin.displayName(language)} → ${destination.displayName(language)}"
    val matches = scan.origin == origin && scan.destination == destination
    val expires = scan.startedAt + QUOTE_LIFETIME_MS
    val age by key(scan.startedAt, matches) {
        produceState(SystemClock.elapsedRealtime() - scan.startedAt, scan.startedAt) {
            while (matches && value < QUOTE_LIFETIME_MS) {
                delay(minOf(1_000L, QUOTE_LIFETIME_MS - value))
                value = SystemClock.elapsedRealtime() - scan.startedAt
            }
        }
    }
    val expired = age >= QUOTE_LIFETIME_MS
    val fresh = matches && !expired && SystemClock.elapsedRealtime() < expires
    val cancel = if (mr) "रद्द करा" else "Cancel"

    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (mr) "राइडचे भाडे तपासा" else "Compare ride fares", style = MaterialTheme.typography.titleMedium)
        Text(route, style = MaterialTheme.typography.bodyMedium, color = TransitColors.Muted)
        when {
            scan.running -> {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when {
                            !matches -> if (mr) "दुसरा मार्ग तपासत आहे" else "Checking a different route"
                            mr -> "तपासत आहे · ${scan.active}"
                            else -> "Checking ${scan.active}…"
                        },
                        Modifier.weight(1f)
                    )
                    TextButton(onClick = { RideScan.cancel() }) { Text(cancel) }
                }
            }
            connected -> {
                Text(
                    if (mr) "अ‍ॅप्स आपोआप उघडतील. रॅपिडोमध्ये पिकअप तपासा. बुकिंग होणार नाही."
                    else "Opens Uber, Rapido and Ola. Check pickup in Rapido. No ride is booked.",
                    style = MaterialTheme.typography.bodySmall, color = TransitColors.Muted
                )
                Button(onClick = { RideScan.start(origin, destination) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (mr) "आता तुलना करा" else "Compare now")
                }
            }
            else -> {
                Text(
                    if (mr) "राइड अ‍ॅप्समधील भाडे वाचण्यासाठी प्रवेश द्या."
                    else "Allow Logix Transit to read fares shown in your ride apps.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(onClick = { disclosure = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (mr) "तुलना सुरू करण्याची पद्धत" else "Set up fare comparison")
                }
            }
        }
        if (matches && expired && scan.results.isNotEmpty()) {
            Text(if (mr) "दोन मिनिटे झाली. पुन्हा तपासा." else "Fares expired after two minutes. Compare again.")
        }
        if (fresh) {
            if (scan.results.any { it.fares.isNotEmpty() }) {
                Text(
                    if (mr) "तपासणी ${age / 1000} सेकंदांपूर्वी सुरू झाली · २ मिनिटांनंतर भाडे लपवले जाईल"
                    else "Scan started ${age / 1000}s ago · fares expire after 2 min",
                    style = MaterialTheme.typography.bodySmall, color = TransitColors.Muted
                )
            }
            val ranked = scan.results.filter { it.verified }
                .flatMap { result -> result.fares.map { result.provider to it } }
                .sortedBy { it.second.priceInr }
            if (ranked.isNotEmpty()) {
                Text(
                    if (mr) "तपासलेला मार्ग · कमी भाडे आधी" else "Matched route · lowest fare first",
                    style = MaterialTheme.typography.labelLarge, color = TransitColors.TealDark
                )
                ranked.forEach { (provider, fare) -> QuoteLine(provider, fare, mr) }
                Text(
                    if (mr) "भाडे बदलू शकते. बुकिंगपूर्वी अ‍ॅपमध्ये तपासा."
                    else "Fares can change. Check the ride app before booking.",
                    style = MaterialTheme.typography.bodySmall, color = TransitColors.Muted
                )
            }
            scan.results.forEach { result ->
                if (result.fares.isEmpty()) {
                    Text("${result.provider} · ${result.message.ifBlank { if (mr) "भाडे मिळाले नाही" else "No fare found" }}",
                        style = MaterialTheme.typography.bodySmall, color = TransitColors.Muted)
                } else if (!result.verified) {
                    HorizontalDivider(color = TransitColors.Border)
                    Text(
                        if (mr) "${result.provider} · मार्ग तपासलेला नाही" else "${result.provider} · route unconfirmed",
                        style = MaterialTheme.typography.labelLarge
                    )
                    result.fares.forEach { QuoteLine(result.provider, it, mr) }
                    if (!scan.running) {
                        OutlinedButton(onClick = { confirmProvider = result.provider }) {
                            Text(if (mr) "मार्ग पडताळा" else "Check route match")
                        }
                    }
                }
            }
        }
    }

    if (fresh && !scan.running) confirmProvider?.let { provider ->
        AlertDialog(
            onDismissRequest = { confirmProvider = null },
            title = { Text(if (mr) "$provider मधील मार्ग हाच आहे का?" else "Did you check both locations in $provider?") },
            text = {
                Text(if (mr) "$route\n\nअ‍ॅपमध्ये दोन्ही ठिकाणे जुळत असतील तरच भाडे जोडा."
                else "$route\n\nOnly include these fares if you checked that pickup and drop-off match in the ride app.")
            },
            dismissButton = { TextButton(onClick = { confirmProvider = null }) { Text(cancel) } },
            confirmButton = {
                TextButton(onClick = {
                    if (SystemClock.elapsedRealtime() < expires && RideScan.state.value.startedAt == scan.startedAt) {
                        RideScan.confirm(provider)
                    }
                    confirmProvider = null
                }) { Text(if (mr) "दोन्ही जुळतात" else "I checked both") }
            }
        )
    }
    if (disclosure) {
        AlertDialog(
            onDismissRequest = { disclosure = false },
            title = { Text(if (mr) "भाडे कसे तपासले जाते?" else "How fare comparison works") },
            text = {
                Text(
                    if (mr) "तुम्ही तुलना सुरू केल्यावर Logix Transit आपोआप उबर व ओलाला पिकअप आणि गंतव्य पाठवते. रॅपिडोला फक्त गंतव्य पाठवते. बुकिंग होत नाही.\n\nAccessibility सेवेने राइड अ‍ॅपच्या स्क्रीनवरील मजकूर वाचला जातो. तो फक्त फोनच्या तात्पुरत्या मेमरीत वापरला जातो.\n\nसेटिंग्जमध्ये डाउनलोड केलेल्या सेवांमध्ये Logix ride comparison सुरू करा. परत येऊन तुलना करा. सेवा बंद करण्यासाठी त्याच सेटिंग्ज वापरा."
                    else "When you tap Compare now, Logix Transit sends pickup and destination to Uber and Ola, and destination to Rapido. It switches apps automatically. Rapido chooses the pickup. Returning to Logix stops the scan. No ride is booked.\n\nThe accessibility service reads visible text on ride screens to find fares and times. Logix Transit processes that text locally in memory only.\n\nIn Accessibility settings, find Logix ride comparison under installed or downloaded apps, enable it once, then return here. You can turn it off there anytime.",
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

@Composable
private fun QuoteLine(provider: String, fare: ScreenFare, mr: Boolean) {
    val times = listOfNotNull(
        fare.pickupMinutes?.let { if (mr) "पिकअप $it मि." else "Pickup $it min" },
        fare.tripMinutes?.let { if (mr) "प्रवास $it मि." else "Ride $it min" },
        fare.arrival?.let { if (mr) "आगमन $it" else "Arrival $it" }
    )
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("$provider · ${fare.vehicle}", style = MaterialTheme.typography.bodyMedium)
            if (times.isNotEmpty()) Text(times.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = TransitColors.Muted)
        }
        Text("₹${fare.priceInr}", fontWeight = FontWeight.SemiBold)
    }
}
