package com.logix.transit.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logix.transit.domain.CertaintyLevel
import com.logix.transit.domain.CrowdContext
import com.logix.transit.domain.EventEvidenceKind
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyRequest
import com.logix.transit.ui.theme.TransitColors
import java.time.LocalDate

@Composable
internal fun TripContextControls(request: JourneyRequest, vm: TransitViewModel, mr: Boolean) {
    val context = LocalContext.current
    val date = runCatching { LocalDate.parse(request.travelDate) }.getOrElse { CrowdContext.today() }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = TransitColors.Card,
        border = BorderStroke(1.dp, TransitColors.Border)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(if (mr) "प्रवासी" else "Travellers", Modifier.weight(1f), color = TransitColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedButton(
                    onClick = { vm.setPartySize(request.partySize - 1) },
                    enabled = request.partySize > 1,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).semantics { contentDescription = if (mr) "प्रवासी कमी करा" else "Remove traveller" }
                ) { Text("−") }
                Text(request.partySize.toString(), color = TransitColors.Ink, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = { vm.setPartySize(request.partySize + 1) },
                    enabled = request.partySize < 20,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).semantics { contentDescription = if (mr) "प्रवासी जोडा" else "Add traveller" }
                ) { Text("+") }
            }
            Row(
                Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(if (mr) "प्रवासाची तारीख" else "Travel date", Modifier.weight(1f), color = TransitColors.Ink, fontSize = 13.sp)
                OutlinedButton(onClick = {
                    DatePickerDialog(context, { _, year, month, day ->
                        vm.setTravelDate(LocalDate.of(year, month + 1, day).toString())
                    }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                }) { Text(date.toString()) }
            }
            Text(
                if (mr) "आरोग्याविषयी माहिती देणे आवश्यक नाही. चालण्याची मर्यादा, पायरीविरहित मार्ग किंवा कमी गर्दीचे पर्याय फिल्टरमध्ये निवडा."
                else "Health information is optional. Choose walking limits, step-free access or less crowding in Filters; no diagnosis needed.",
                color = TransitColors.Muted, fontSize = 11.sp
            )
            Text(
                if (mr) "भाडे मर्यादा एका प्रवाशासाठी. गटाची आसन उपलब्धता तपासा."
                else "Fare limits are per traveller. Group seating is not confirmed.",
                color = TransitColors.Muted, fontSize = 11.sp
            )
        }
    }
}

@Composable
internal fun GroupTravelSummary(journey: Journey, mr: Boolean) {
    if (journey.partySize <= 1) return
    val n = journey.partySize
    val message = when {
        journey.usesAutoEstimate || journey.fareCertainty == CertaintyLevel.UNKNOWN ->
            if (mr) "$n प्रवासी · गटभाडे आणि वाहनक्षमता पडताळलेली नाही."
            else "$n travellers · group fare and vehicle capacity not verified."
        else -> {
            val low = journey.fareMinInr * n
            val high = journey.fareMaxInr * n
            val amount = if (low == high) "₹$low" else "₹$low–$high"
            if (mr) "$n प्रवासी · अंदाजित गटभाडे $amount (समान भाडे गृहीत); आसनांची खात्री नाही."
            else "$n travellers · estimated group fare $amount (same fare each; concessions not confirmed for every traveller); seating not guaranteed."
        }
    }
    Text(message, color = TransitColors.Muted, fontSize = 12.sp)
}

@Composable
internal fun RouteContextSummary(journey: Journey, mr: Boolean, showSources: Boolean) {
    val uri = LocalUriHandler.current
    if (journey.crowdAdvisories.isEmpty()) {
        if (showSources) Text(
            if (mr) "संग्रहित कार्यक्रमांमध्ये जुळणारी नोंद नाही. प्रत्यक्ष गर्दी अज्ञात."
            else "No matching records in bundled event data. Actual traffic is unknown.",
            color = TransitColors.Muted, fontSize = 12.sp
        )
        return
    }
    Surface(
        shape = RoundedCornerShape(8.dp), color = TransitColors.SurfaceSubtle,
        border = BorderStroke(1.dp, TransitColors.Border), modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                if (mr) "मार्गाजवळील कार्यक्रम / वाहतूक सूचना" else "Event & traffic advisories near route",
                color = TransitColors.WarnInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp
            )
            val all = journey.crowdAdvisories
            (if (showSources) all else all.take(2)).forEach { item ->
                val e = item.hotspot.evidence
                val title = if (mr) e.titleMr.ifBlank { e.title } else e.title
                val place = if (mr) e.placeNameMr.ifBlank { e.placeName } else e.placeName
                val reason = if (mr) e.reasonMr.ifBlank { e.reason } else e.reason
                val label = when (e.kind) {
                    EventEvidenceKind.REPORTED_DISRUPTION -> if (mr) "नोंदवलेला अडथळा" else "Reported disruption"
                    EventEvidenceKind.SCHEDULED_EVENT -> if (mr) "नियोजित कार्यक्रम: अंदाज" else "Scheduled event: forecast"
                    EventEvidenceKind.CALENDAR_FORECAST -> if (mr) "दिनदर्शिका आणि इतिहासावर आधारित अंदाज" else "Calendar + past evidence: forecast"
                    EventEvidenceKind.HISTORICAL_OBSERVATION -> if (mr) "ऐतिहासिक नोंद" else "Historical observation"
                }
                Text("$title · $place · $label", color = TransitColors.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(reason, color = TransitColors.Muted, fontSize = 12.sp)
                if (showSources) {
                    Text(
                        "${e.startLocal.replace('T', ' ')} – ${e.endLocal.replace('T', ' ')} IST",
                        color = TransitColors.Muted, fontSize = 11.sp
                    )
                    Text(
                        "${e.sourceName} · ${e.checkedDate}",
                        color = TransitColors.Teal, fontSize = 12.sp,
                        modifier = Modifier.clickable { runCatching { uri.openUri(e.sourceUrl) } }
                    )
                    e.historicalSourceUrl?.takeIf { it.startsWith("https://") }?.let { source ->
                        Text(if (mr) "मागील नोंद" else "Historical evidence", color = TransitColors.Teal, fontSize = 12.sp,
                            modifier = Modifier.clickable { runCatching { uri.openUri(source) } })
                    }
                }
            }
            if (!showSources && all.size > 2) Text("+${all.size - 2}", color = TransitColors.Muted, fontSize = 11.sp)
            if (showSources) Text(
                if (mr) "मार्गाच्या अंदाजित रेषेजवळील संकेत; प्रत्यक्ष गर्दी, रस्ता बंद किंवा आगमन वेळ याची खात्री नाही."
                else "Approximate route proximity only; no live density, road-closure or arrival-time guarantee.",
                color = TransitColors.Muted, fontSize = 11.sp
            )
        }
    }
}
