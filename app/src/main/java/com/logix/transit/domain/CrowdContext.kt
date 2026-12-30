package com.logix.transit.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.serialization.Serializable
import kotlin.math.cos
import kotlin.math.hypot

/** A source-backed planning signal, not measured crowd density or a verified live ETA. */
@Serializable
enum class EventEvidenceKind { SCHEDULED_EVENT, CALENDAR_FORECAST, REPORTED_DISRUPTION, HISTORICAL_OBSERVATION }

@Serializable
enum class EventSeverity(val weight: Double) { LOW(0.25), MEDIUM(0.55), HIGH(1.0) }

@Serializable
data class CrowdEvidence(
    val id: String,
    val title: String,
    val placeName: String,
    val placeId: String? = null,
    val point: LatLon? = null,
    val radiusMeters: Int = 500,
    val startLocal: String,
    val endLocal: String,
    val kind: EventEvidenceKind,
    val severity: EventSeverity,
    val sourceUrl: String,
    val sourceName: String,
    val checkedDate: String,
    val historicalSourceUrl: String? = null,
    val reason: String,
    val titleMr: String = "",
    val placeNameMr: String = "",
    val reasonMr: String = ""
)

@Serializable
data class CrowdEvidenceFeed(val schemaVersion: Int = 1, val events: List<CrowdEvidence> = emptyList())

data class CrowdHotspot(val evidence: CrowdEvidence, val point: LatLon)

data class RouteAdvisory(val hotspot: CrowdHotspot, val nearbyMode: TransitMode)

object CrowdContext {
    private val zone = ZoneId.of("Asia/Kolkata")
    fun today(): LocalDate = LocalDate.now(zone)
    fun todayIso(): String = today().toString()

    private fun window(event: CrowdEvidence, checkedOn: LocalDate): Pair<LocalDateTime, LocalDateTime>? {
        if (event.kind == EventEvidenceKind.HISTORICAL_OBSERVATION) return null
        if (event.id.isBlank() || event.title.isBlank() || event.reason.isBlank() ||
            event.sourceName.isBlank() || !event.sourceUrl.startsWith("https://") ||
            event.radiusMeters !in 50..5000) return null
        if (event.kind == EventEvidenceKind.CALENDAR_FORECAST &&
            event.historicalSourceUrl?.startsWith("https://") != true) return null
        val checked = runCatching { LocalDate.parse(event.checkedDate) }.getOrNull() ?: return null
        if (checked > checkedOn) return null
        val a = runCatching { LocalDateTime.parse(event.startLocal) }.getOrNull() ?: return null
        val b = runCatching { LocalDateTime.parse(event.endLocal) }.getOrNull() ?: return null
        if (b <= a) return null
        // Old traffic notices must not remain current. Scheduled events are not live observations.
        val maxAge = when (event.kind) {
            EventEvidenceKind.REPORTED_DISRUPTION -> 3L
            EventEvidenceKind.CALENDAR_FORECAST -> 365L
            else -> 90L
        }
        if (ChronoUnit.DAYS.between(checked, checkedOn) > maxAge) return null
        return a to b
    }

    private fun hotspot(event: CrowdEvidence, dataset: TransitDataset): CrowdHotspot? {
        val p = event.placeId?.let { dataset.placesById[it]?.point } ?: event.point ?: return null
        // This dataset is local. Reject bad/out-of-domain coordinates rather than map globally.
        if (!p.lat.isFinite() || !p.lon.isFinite() || p.lat !in 19.70..20.05 || p.lon !in 75.15..75.60) return null
        return CrowdHotspot(event, p)
    }

    private fun midnight(request: JourneyRequest): LocalDateTime? =
        runCatching { LocalDate.parse(request.travelDate).atStartOfDay() }.getOrNull()

    fun hotspots(request: JourneyRequest, dataset: TransitDataset, checkedOn: LocalDate = today()): List<CrowdHotspot> {
        val date = midnight(request) ?: return emptyList()
        val time = date.plusMinutes(request.timeMinutesOfDay.toLong())
        return dataset.crowdEvents.distinctBy { it.id }.mapNotNull { e ->
            val (a, b) = window(e, checkedOn) ?: return@mapNotNull null
            if (time < a || time >= b) null else hotspot(e, dataset)
        }
    }

    fun annotate(journey: Journey, request: JourneyRequest, dataset: TransitDataset, checkedOn: LocalDate = today()): Journey {
        val date = midnight(request)
        val matches = if (date == null) emptyList() else dataset.crowdEvents.distinctBy { it.id }.mapNotNull { e ->
            val (a, b) = window(e, checkedOn) ?: return@mapNotNull null
            val h = hotspot(e, dataset) ?: return@mapNotNull null
            val start = ChronoUnit.MINUTES.between(date, a).toDouble()
            val end = ChronoUnit.MINUTES.between(date, b).toDouble()
            journey.legs.firstOrNull { matches(it, h.point, e.radiusMeters.toDouble(), start, end) }
                ?.let { RouteAdvisory(h, it.mode) }
        }.sortedWith(compareByDescending<RouteAdvisory> { it.hotspot.evidence.severity.weight }.thenBy { it.hotspot.evidence.id })
        return journey.copy(
            partySize = request.partySize.coerceIn(1, 20),
            crowdAdvisories = matches,
            crowdRiskScore = matches.maxOfOrNull { it.hotspot.evidence.severity.weight } ?: 0.0
        )
    }

    private fun matches(leg: JourneyLeg, point: LatLon, radius: Double, start: Double, end: Double): Boolean {
        val path = leg.pathPoints.filter { it.lat.isFinite() && it.lon.isFinite() }
        if (path.isEmpty()) return false
        val departure = leg.departMinutes.toDouble()
        val arrival = leg.arriveMinutes.toDouble()
        // Bus departure excludes waiting. Compare the waiting stop separately.
        val waitStart = departure - (if (leg is JourneyLeg.BusLeg) leg.waitMinutes else 0)
        if (start < departure && end > waitStart && GeoMath.haversineMeters(path.first(), point) <= radius) return true
        if (arrival < start || departure >= end || arrival < departure) return false
        if (path.size == 1 || arrival == departure) {
            return GeoMath.haversineMeters(path.first(), point) <= radius
        }
        val distances = path.zipWithNext { a, b -> GeoMath.haversineMeters(a, b).toDouble() }
        val total = distances.sum()
        if (total <= 0.0) return GeoMath.haversineMeters(path.first(), point) <= radius
        var elapsed = 0.0
        for (i in distances.indices) {
            val length = distances[i]
            val a = departure + (arrival - departure) * elapsed / total
            elapsed += length
            val b = departure + (arrival - departure) * elapsed / total
            val left = maxOf(start, a)
            val right = minOf(end, b)
            if (right < left || b <= a || left >= end) continue
            val p = interpolate(path[i], path[i + 1], (left - a) / (b - a))
            val q = interpolate(path[i], path[i + 1], (right - a) / (b - a))
            if (pointSegmentDistance(point, p, q) <= radius) return true
        }
        return false
    }

    private fun interpolate(a: LatLon, b: LatLon, t: Double) =
        LatLon(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)

    // Local equirectangular projection; suitable for city-scale proximity only.
    internal fun pointSegmentDistance(p: LatLon, a: LatLon, b: LatLon): Double {
        val m = 111195.0
        val lonScale = m * cos(Math.toRadians(p.lat))
        val ax = (a.lon - p.lon) * lonScale
        val ay = (a.lat - p.lat) * m
        val bx = (b.lon - p.lon) * lonScale
        val by = (b.lat - p.lat) * m
        val dx = bx - ax
        val dy = by - ay
        val denom = dx * dx + dy * dy
        val t = if (denom <= 0.0) 0.0 else (-(ax * dx + ay * dy) / denom).coerceIn(0.0, 1.0)
        return hypot(ax + t * dx, ay + t * dy)
    }
}
