package com.logix.transit.data

import com.logix.transit.domain.AccessibilityStatus
import com.logix.transit.domain.AutoFareConfig
import com.logix.transit.domain.FareBand
import com.logix.transit.domain.FarePolicy
import com.logix.transit.domain.LatLon
import com.logix.transit.domain.Place
import com.logix.transit.domain.RouteServiceType
import com.logix.transit.domain.SegmentTime
import com.logix.transit.domain.ShelterStatus
import com.logix.transit.domain.Stop
import com.logix.transit.domain.TransitRoute
import kotlinx.serialization.Serializable

@Serializable
data class StopsFileDto(
    val cityNameEn: String,
    val cityNameMr: String,
    val datasetVersion: String,
    val generatedDate: String,
    val attribution: String,
    val helplineNumber: String,
    val stops: List<StopDto>
)

@Serializable
data class StopDto(
    val id: String,
    val nameEn: String,
    val nameMr: String,
    val aliases: List<String> = emptyList(),
    val lat: Double,
    val lon: Double,
    val wheelchairStatus: String = "UNKNOWN",
    val shelter: String = "UNKNOWN",
    val source: String,
    val verifiedDate: String
) {
    fun toDomain(): Stop = Stop(
        id = id,
        nameEn = nameEn,
        nameMr = nameMr,
        aliases = aliases,
        lat = lat,
        lon = lon,
        wheelchairStatus = parseAccessibility(wheelchairStatus),
        shelter = parseShelter(shelter),
        source = source,
        verifiedDate = verifiedDate
    )
}

@Serializable
data class RoutesFileDto(
    val routes: List<RouteDto>
)

@Serializable
data class RouteDto(
    val routeId: String,
    val routeNumber: String,
    val nameEn: String,
    val nameMr: String,
    val direction: String,
    val headsignEn: String,
    val headsignMr: String,
    val orderedStopIds: List<String>,
    val polyline: List<LatLon>,
    val serviceType: String,
    val firstBusMinutes: Int,
    val lastBusMinutes: Int,
    val headwayMinutes: Int,
    val terminalDeparturesMinutes: List<Int> = emptyList(),
    val vehicleAccessibility: String = "UNKNOWN",
    val scheduleTrust: String,
    val source: String,
    val verifiedDate: String,
    val notes: String = ""
) {
    fun toDomain(): TransitRoute = TransitRoute(
        routeId = routeId,
        routeNumber = routeNumber,
        nameEn = nameEn,
        nameMr = nameMr,
        direction = direction,
        headsignEn = headsignEn,
        headsignMr = headsignMr,
        orderedStopIds = orderedStopIds,
        polyline = polyline,
        serviceType = parseServiceType(serviceType),
        firstBusMinutes = firstBusMinutes,
        lastBusMinutes = lastBusMinutes,
        headwayMinutes = headwayMinutes,
        terminalDeparturesMinutes = terminalDeparturesMinutes,
        vehicleAccessibility = parseAccessibility(vehicleAccessibility),
        scheduleTrust = scheduleTrust,
        source = source,
        verifiedDate = verifiedDate,
        notes = notes
    )
}

@Serializable
data class JourneyTimesFileDto(
    val segments: List<SegmentTimeDto>
)

@Serializable
data class SegmentTimeDto(
    val fromStopId: String,
    val toStopId: String,
    val distanceMeters: Int,
    val durationMinutes: Int,
    val estimated: Boolean = true,
    val basis: String
) {
    fun toDomain(): SegmentTime = SegmentTime(
        fromStopId = fromStopId,
        toStopId = toStopId,
        distanceMeters = distanceMeters,
        durationMinutes = durationMinutes,
        estimated = estimated,
        basis = basis
    )
}

@Serializable
data class FareBandDto(
    val stage: Int,
    val minKm: Double,
    val maxKm: Double,
    val adultInr: Int,
    val childInr: Int
) {
    fun toDomain(): FareBand = FareBand(
        stage = stage,
        minKm = minKm,
        maxKm = maxKm,
        adultInr = adultInr,
        childInr = childInr
    )
}

@Serializable
data class AutoFareConfigDto(
    val baseFareInr: Int,
    val baseKm: Double,
    val perKmInr: Int,
    val nightMultiplier: Double,
    val avgSpeedKmh: Double,
    val source: String,
    val verifiedDate: String
) {
    fun toDomain(): AutoFareConfig = AutoFareConfig(
        baseFareInr = baseFareInr,
        baseKm = baseKm,
        perKmInr = perKmInr,
        nightMultiplier = nightMultiplier,
        avgSpeedKmh = avgSpeedKmh,
        source = source,
        verifiedDate = verifiedDate
    )
}

@Serializable
data class FaresFileDto(
    val bands: List<FareBandDto>,
    val studentConcessionPct: Double,
    val pwdConcessionPct: Double,
    val escortConcessionPct: Double,
    val dailyPassInr: Int,
    val autoConfig: AutoFareConfigDto,
    val source: String,
    val verifiedDate: String
) {
    fun toDomain(): FarePolicy = FarePolicy(
        bands = bands.map { it.toDomain() },
        studentConcessionPct = studentConcessionPct,
        pwdConcessionPct = pwdConcessionPct,
        escortConcessionPct = escortConcessionPct,
        dailyPassInr = dailyPassInr,
        autoConfig = autoConfig.toDomain(),
        source = source,
        verifiedDate = verifiedDate
    )
}

@Serializable
data class PlacesFileDto(
    val places: List<PlaceDto>
)

@Serializable
data class PlaceDto(
    val id: String,
    val nameEn: String,
    val nameMr: String,
    val aliases: List<String> = emptyList(),
    val category: String,
    val lat: Double,
    val lon: Double,
    val nearestStopIds: List<String>,
    val source: String,
    val verifiedDate: String
) {
    fun toDomain(): Place = Place(
        id = id,
        nameEn = nameEn,
        nameMr = nameMr,
        aliases = aliases,
        category = category,
        lat = lat,
        lon = lon,
        nearestStopIds = nearestStopIds,
        source = source,
        verifiedDate = verifiedDate
    )
}

private fun parseAccessibility(raw: String): AccessibilityStatus = when (raw.trim().uppercase()) {
    "CONFIRMED" -> AccessibilityStatus.CONFIRMED
    "NOT_ACCESSIBLE" -> AccessibilityStatus.NOT_ACCESSIBLE
    else -> AccessibilityStatus.UNKNOWN
}

private fun parseShelter(raw: String): ShelterStatus = when (raw.trim().uppercase()) {
    "YES" -> ShelterStatus.YES
    "NO" -> ShelterStatus.NO
    else -> ShelterStatus.UNKNOWN
}

private fun parseServiceType(raw: String): RouteServiceType = when (raw.trim().uppercase()) {
    "TIMETABLE" -> RouteServiceType.TIMETABLE
    else -> RouteServiceType.HEADWAY
}
