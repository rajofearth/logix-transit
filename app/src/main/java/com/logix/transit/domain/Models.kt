package com.logix.transit.domain

import kotlinx.serialization.Serializable

enum class AppLanguage { EN, MR }

enum class TransitMode { BUS, WALK, AUTO_RICKSHAW }

enum class RouteObjective { FASTEST, CHEAPEST, LEAST_WALKING }

enum class TimeMode { DEPART_AT, ARRIVE_BY }

enum class AccessibilityStatus { CONFIRMED, NOT_ACCESSIBLE, UNKNOWN }

enum class ShelterStatus { YES, NO, UNKNOWN }

enum class CertaintyLevel {
    VERIFIED,
    OFFICIAL_BAND_ESTIMATE,
    TIMETABLE_WITH_EST_SEGMENTS,
    HEADWAY_ESTIMATE,
    ESTIMATED,
    UNKNOWN
}

enum class RouteServiceType { TIMETABLE, HEADWAY }

@Serializable
data class LatLon(
    val lat: Double,
    val lon: Double
)

@Serializable
data class RoadGraph(
    val version: Int,
    val attribution: String,
    val nodes: List<LatLon>,
    val edges: List<RoadEdge>
)

@Serializable
data class RoadEdge(val from: Int, val to: Int, val oneWay: Int = 0)

data class Stop(
    val id: String,
    val nameEn: String,
    val nameMr: String,
    val aliases: List<String>,
    val lat: Double,
    val lon: Double,
    val wheelchairStatus: AccessibilityStatus,
    val shelter: ShelterStatus,
    val source: String,
    val verifiedDate: String
) {
    val point: LatLon get() = LatLon(lat, lon)
    fun displayName(lang: AppLanguage): String = if (lang == AppLanguage.MR && nameMr.isNotBlank()) nameMr else nameEn
}

data class Place(
    val id: String,
    val nameEn: String,
    val nameMr: String,
    val aliases: List<String>,
    val category: String,
    val lat: Double,
    val lon: Double,
    val nearestStopIds: List<String>,
    val source: String,
    val verifiedDate: String
) {
    val point: LatLon get() = LatLon(lat, lon)
    fun displayName(lang: AppLanguage): String = if (lang == AppLanguage.MR && nameMr.isNotBlank()) nameMr else nameEn
}

data class TransitRoute(
    val routeId: String,
    val routeNumber: String,
    val nameEn: String,
    val nameMr: String,
    val direction: String,
    val headsignEn: String,
    val headsignMr: String,
    val orderedStopIds: List<String>,
    val polyline: List<LatLon>,
    val serviceType: RouteServiceType,
    val firstBusMinutes: Int,
    val lastBusMinutes: Int,
    val headwayMinutes: Int,
    val terminalDeparturesMinutes: List<Int>,
    val vehicleAccessibility: AccessibilityStatus,
    val scheduleTrust: String,
    val source: String,
    val verifiedDate: String,
    val notes: String = ""
) {
    fun displayName(lang: AppLanguage): String = if (lang == AppLanguage.MR && nameMr.isNotBlank()) nameMr else nameEn
    fun displayHeadsign(lang: AppLanguage): String = if (lang == AppLanguage.MR && headsignMr.isNotBlank()) headsignMr else headsignEn
}

data class SegmentTime(
    val fromStopId: String,
    val toStopId: String,
    val distanceMeters: Int,
    val durationMinutes: Int,
    val estimated: Boolean,
    val basis: String
)

data class FareBand(
    val stage: Int,
    val minKm: Double,
    val maxKm: Double,
    val adultInr: Int,
    val childInr: Int
)

data class AutoFareConfig(
    val baseFareInr: Int,
    val baseKm: Double,
    val perKmInr: Int,
    val nightMultiplier: Double,
    val avgSpeedKmh: Double,
    val source: String,
    val verifiedDate: String
)

data class FarePolicy(
    val bands: List<FareBand>,
    val studentConcessionPct: Double,
    val pwdConcessionPct: Double,
    val escortConcessionPct: Double,
    val dailyPassInr: Int,
    val autoConfig: AutoFareConfig,
    val source: String,
    val verifiedDate: String
)

data class TransitDataset(
    val cityNameEn: String,
    val cityNameMr: String,
    val datasetVersion: String,
    val generatedDate: String,
    val stops: List<Stop>,
    val routes: List<TransitRoute>,
    val segmentTimes: List<SegmentTime>,
    val farePolicy: FarePolicy,
    val places: List<Place>,
    val attribution: String,
    val helplineNumber: String,
    val crowdEvents: List<CrowdEvidence> = emptyList(),
    val roadGraph: RoadGraph? = null
) {
    val stopsById: Map<String, Stop> = stops.associateBy { it.id }
    val routesById: Map<String, TransitRoute> = routes.associateBy { it.routeId }
    val placesById: Map<String, Place> = places.associateBy { it.id }
}

data class JourneyRequest(
    val originPlaceId: String? = null,
    val destinationPlaceId: String? = null,
    val originLabel: String = "",
    val destinationLabel: String = "",
    val timeMode: TimeMode = TimeMode.DEPART_AT,
    val timeMinutesOfDay: Int = java.time.LocalTime.now(java.time.ZoneId.of("Asia/Kolkata")).toSecondOfDay() / 60,
    val language: AppLanguage = AppLanguage.EN,
    val maxFareInr: Int? = null,
    val maxWalkMeters: Int? = null,
    val maxTransfers: Int? = null,
    val wheelchairRequired: Boolean = false,
    val objective: RouteObjective = RouteObjective.FASTEST,
    val allowedModes: Set<TransitMode> = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW),
    val studentConcession: Boolean = false,
    // Optional functional travel preferences; never collect a diagnosis.
    val partySize: Int = 1,
    val travelDate: String = CrowdContext.todayIso(),
    val preferLessCrowding: Boolean = false
)

sealed class JourneyLeg {
    abstract val mode: TransitMode
    abstract val departMinutes: Int
    abstract val arriveMinutes: Int
    abstract val durationMinutes: Int
    abstract val distanceMeters: Int
    abstract val accessibilityStatus: AccessibilityStatus
    abstract val pathPoints: List<LatLon>

    data class WalkLeg(
        val fromNameEn: String,
        val fromNameMr: String,
        val toNameEn: String,
        val toNameMr: String,
        val fromPoint: LatLon,
        val toPoint: LatLon,
        override val distanceMeters: Int,
        override val durationMinutes: Int,
        override val departMinutes: Int,
        override val arriveMinutes: Int,
        override val accessibilityStatus: AccessibilityStatus = AccessibilityStatus.UNKNOWN,
        override val pathPoints: List<LatLon> = listOf(fromPoint, toPoint)
    ) : JourneyLeg() {
        override val mode: TransitMode = TransitMode.WALK
    }

    data class BusLeg(
        val routeId: String,
        val routeNumber: String,
        val routeNameEn: String,
        val routeNameMr: String,
        val direction: String,
        val headsignEn: String,
        val headsignMr: String,
        val boardStopId: String,
        val boardStopNameEn: String,
        val boardStopNameMr: String,
        val alightStopId: String,
        val alightStopNameEn: String,
        val alightStopNameMr: String,
        val intermediateStopNamesEn: List<String>,
        val intermediateStopNamesMr: List<String>,
        val stopCount: Int,
        override val departMinutes: Int,
        override val arriveMinutes: Int,
        val waitMinutes: Int,
        val waitMinMinutes: Int,
        val waitMaxMinutes: Int,
        val inVehicleMinutes: Int,
        override val distanceMeters: Int,
        val fareInr: Int,
        val fareCertainty: CertaintyLevel,
        val etaCertainty: CertaintyLevel,
        override val accessibilityStatus: AccessibilityStatus,
        val source: String,
        val verifiedDate: String,
        override val pathPoints: List<LatLon>
    ) : JourneyLeg() {
        override val mode: TransitMode = TransitMode.BUS
        override val durationMinutes: Int get() = waitMinutes + inVehicleMinutes
    }

    data class AutoLeg(
        val fromNameEn: String,
        val fromNameMr: String,
        val toNameEn: String,
        val toNameMr: String,
        val fromPoint: LatLon,
        val toPoint: LatLon,
        override val distanceMeters: Int,
        override val durationMinutes: Int,
        override val departMinutes: Int,
        override val arriveMinutes: Int,
        val estimatedFareMinInr: Int,
        val estimatedFareMaxInr: Int,
        override val accessibilityStatus: AccessibilityStatus = AccessibilityStatus.UNKNOWN,
        override val pathPoints: List<LatLon> = listOf(fromPoint, toPoint)
    ) : JourneyLeg() {
        override val mode: TransitMode = TransitMode.AUTO_RICKSHAW
    }
}

data class Journey(
    val id: String,
    val badgeLabelEn: String,
    val badgeLabelMr: String,
    val legs: List<JourneyLeg>,
    val departMinutes: Int,
    val arriveMinutes: Int,
    val totalDurationMinutes: Int,
    val totalWaitMinutes: Int,
    val totalWalkMeters: Int,
    val transfers: Int,
    val fareMinInr: Int,
    val fareMaxInr: Int,
    val hasEstimatedFare: Boolean,
    val hasEstimatedEta: Boolean,
    val fareCertainty: CertaintyLevel,
    val etaCertainty: CertaintyLevel,
    val accessibilityStatus: AccessibilityStatus,
    val accessibilityNoteEn: String,
    val accessibilityNoteMr: String,
    val dataSourcesSummary: String,
    val oldestVerifiedDate: String,
    val usesAutoEstimate: Boolean,
    val usesStudentConcession: Boolean,
    val partySize: Int = 1,
    val crowdRiskScore: Double = 0.0,
    val crowdAdvisories: List<RouteAdvisory> = emptyList()
)

enum class NoJourneyReason {
    NONE,
    SAME_ORIGIN_DESTINATION,
    MISSING_LOCATION,
    NO_VERIFIED_STEP_FREE,
    EXCEEDS_BUDGET,
    EXCEEDS_WALK_LIMIT,
    EXCEEDS_TRANSFERS,
    AFTER_SERVICE_HOURS,
    MISSED_DEADLINE,
    NO_CONNECTED_ROUTE,
    MODES_RESTRICTED
}

data class PlanResult(
    val journeys: List<Journey>,
    val noJourneyReason: NoJourneyReason = NoJourneyReason.NONE,
    val guidanceEn: String = "",
    val guidanceMr: String = "",
    val rejectedSummary: String = ""
)

data class AiParseResult(
    val request: JourneyRequest?,
    val rawTranscript: String,
    val originCandidates: List<Place> = emptyList(),
    val destinationCandidates: List<Place> = emptyList(),
    val clarificationPromptEn: String? = null,
    val clarificationPromptMr: String? = null,
    val usedAi: Boolean = false,
    val modelUsed: String? = null,
    val fallbackMessageEn: String? = null,
    val fallbackMessageMr: String? = null
)

data class AiExplanation(
    val recommendedJourneyId: String,
    val headlineEn: String,
    val headlineMr: String,
    val tradeoffNoteEn: String,
    val tradeoffNoteMr: String,
    val modelUsed: String
)

fun formatMinutesOfDay(minutes: Int): String {
    val normalized = ((minutes % 1440) + 1440) % 1440
    val h = normalized / 60
    val m = normalized % 60
    val amPm = if (h < 12) "AM" else "PM"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return "%d:%02d %s".format(h12, m, amPm)
}
