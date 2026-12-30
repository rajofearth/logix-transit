package com.logix.transit.domain

/** One bus choice as a rider reads it: when to leave, where to board, when they arrive. */
data class BusOption(
    val journeyId: String,
    /** Buses in boarding order, e.g. ["23"] or ["4", "12"]. */
    val routeNumbers: List<String>,
    val boardStopNameEn: String,
    val boardStopNameMr: String,
    val alightStopNameEn: String,
    val alightStopNameMr: String,
    /** Time spent reaching the boarding stop from the rider's origin. */
    val accessMinutes: Int,
    val accessMeters: Int,
    val accessByAuto: Boolean,
    val departMinutes: Int,
    /** Arrival at the destination itself, including the last walk or auto. */
    val arriveMinutes: Int,
    val fareMinInr: Int,
    val fareMaxInr: Int,
    val transfers: Int,
    /** An auto covers part of this trip, so the fare includes an auto estimate. */
    val includesAuto: Boolean,
    /** True unless every bus time is verified. Show such times as estimates. */
    val timesEstimated: Boolean
)

object BusOptions {
    /**
     * Reachable bus choices from planned journeys, one per bus sequence, earliest arrival first.
     * For the same buses, a trip without an auto wins, then the earlier arrival, then less walking.
     */
    fun from(journeys: List<Journey>): List<BusOption> = journeys
        .filter { j -> j.legs.any { it is JourneyLeg.BusLeg } }
        .groupBy { j -> j.legs.filterIsInstance<JourneyLeg.BusLeg>().map { it.routeNumber } }
        .mapNotNull { (_, same) ->
            same.sortedWith(
                compareBy<Journey> { it.usesAutoEstimate }.thenBy { it.arriveMinutes }.thenBy { it.totalWalkMeters }
            ).firstNotNullOfOrNull(::toOption)
        }
        .sortedWith(compareBy<BusOption> { it.arriveMinutes }.thenBy { it.departMinutes })

    private fun toOption(journey: Journey): BusOption? {
        val buses = journey.legs.filterIsInstance<JourneyLeg.BusLeg>()
        val first = buses.first()
        val access = journey.legs.takeWhile { it !is JourneyLeg.BusLeg }
        val accessMinutes = access.sumOf { it.durationMinutes }
        val readyAtBoard = access.maxOfOrNull { it.arriveMinutes } ?: journey.departMinutes
        if (readyAtBoard > first.departMinutes) return null
        return BusOption(
            journeyId = journey.id,
            routeNumbers = buses.map { it.routeNumber },
            boardStopNameEn = first.boardStopNameEn,
            boardStopNameMr = first.boardStopNameMr.ifBlank { first.boardStopNameEn },
            alightStopNameEn = buses.last().alightStopNameEn,
            alightStopNameMr = buses.last().alightStopNameMr.ifBlank { buses.last().alightStopNameEn },
            accessMinutes = accessMinutes,
            accessMeters = access.sumOf { it.distanceMeters },
            accessByAuto = access.any { it is JourneyLeg.AutoLeg },
            departMinutes = first.departMinutes,
            arriveMinutes = journey.arriveMinutes,
            fareMinInr = journey.fareMinInr,
            fareMaxInr = journey.fareMaxInr,
            transfers = journey.transfers,
            includesAuto = journey.legs.any { it is JourneyLeg.AutoLeg },
            timesEstimated = buses.any { it.etaCertainty != CertaintyLevel.VERIFIED }
        )
    }
}
