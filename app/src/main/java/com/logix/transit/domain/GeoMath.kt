package com.logix.transit.domain

import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Pure distance, duration and fare helpers. No Android imports. */
object GeoMath {
    private const val EARTH_RADIUS_M = 6_371_000.0

    /** Straight line to road distance factor for Indian city streets. */
    const val ROAD_FACTOR = 1.3

    /** ~4.5 km/h walking speed. */
    const val WALK_METERS_PER_MIN = 75.0

    /** Auto fare range spread: upper bound covers detours, waiting and haggling. */
    const val AUTO_FARE_SPREAD = 1.2

    fun haversineMeters(a: LatLon, b: LatLon): Int {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val s1 = sin(dLat / 2)
        val s2 = sin(dLon / 2)
        val h = s1 * s1 + cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * s2 * s2
        return (2 * EARTH_RADIUS_M * asin(min(1.0, sqrt(h)))).roundToInt()
    }

    fun estimatedRoadMeters(a: LatLon, b: LatLon): Int = (haversineMeters(a, b) * ROAD_FACTOR).roundToInt()

    fun walkDurationMinutes(meters: Int): Int =
        if (meters <= 0) 0 else ceil(meters / WALK_METERS_PER_MIN).toInt().coerceAtLeast(1)

    fun autoDurationMinutes(meters: Int, avgSpeedKmh: Double): Int {
        if (meters <= 0) return 0
        val speed = if (avgSpeedKmh > 0.0) avgSpeedKmh else 20.0
        return ceil(meters / (speed * 1000.0 / 60.0)).toInt().coerceAtLeast(1)
    }

    /** Night tariff window 00:00-05:00 (Maharashtra RTA midnight surcharge). */
    fun isNight(minutesOfDay: Int): Boolean {
        val m = ((minutesOfDay % 1440) + 1440) % 1440
        return m < 300
    }

    fun estimateAutoFareRange(meters: Int, departMinutes: Int, config: AutoFareConfig): Pair<Int, Int> {
        val km = meters / 1000.0
        var fare = config.baseFareInr + max(0.0, km - config.baseKm) * config.perKmInr
        if (isNight(departMinutes) && config.nightMultiplier > 1.0) fare *= config.nightMultiplier
        val low = fare.roundToInt()
        val high = (ceil(fare * AUTO_FARE_SPREAD / 5.0) * 5.0).toInt()
        return low to max(low, high)
    }

    /**
     * Official stage band lookup. Concession pct accepts either a percent (50.0) or a fraction (0.5).
     */
    fun lookupBusFareInr(distanceMeters: Int, policy: FarePolicy, studentConcession: Boolean): Int {
        if (policy.bands.isEmpty()) return 0
        val km = distanceMeters.coerceAtLeast(0) / 1000.0
        val sorted = policy.bands.sortedBy { it.maxKm }
        val band = sorted.firstOrNull { km <= it.maxKm } ?: sorted.last()
        val adult = band.adultInr
        if (!studentConcession) return adult
        val pct = policy.studentConcessionPct
        val frac = (if (pct > 1.0) pct / 100.0 else pct).coerceIn(0.0, 1.0)
        return (adult * (1.0 - frac)).roundToInt().coerceAtLeast(0)
    }
}
