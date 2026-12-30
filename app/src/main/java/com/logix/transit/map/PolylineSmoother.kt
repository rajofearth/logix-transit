package com.logix.transit.map

import com.logix.transit.domain.LatLon
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Small, bounded visual cleanup for route geometry. Endpoints always stay fixed. */
internal object PolylineSmoother {
    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val DUPLICATE_METERS = 3.0
    private const val WOBBLE_DEVIATION_METERS = 6.0
    private const val WOBBLE_SEGMENT_METERS = 35.0
    private const val MAX_CUT_METERS = 18.0

    fun smooth(points: List<LatLon>): List<LatLon> {
        if (points.size < 3) return deduplicate(points)
        val clean = deduplicate(points)
        if (clean.size < 3) return clean

        val stable = ArrayList<LatLon>(clean.size)
        stable += clean.first()
        var i = 1
        while (i < clean.lastIndex) {
            val prev = stable.last()
            val current = clean[i]
            val next = clean[i + 1]
            val ab = local(prev, current)
            val ac = local(prev, next)
            val bc = local(current, next)
            val deviation = if (ac.x == 0.0 && ac.y == 0.0) 0.0
            else kotlin.math.abs(ab.x * ac.y - ab.y * ac.x) / hypot(ac.x, ac.y)
            if (hypot(ab.x, ab.y) < WOBBLE_SEGMENT_METERS &&
                hypot(bc.x, bc.y) < WOBBLE_SEGMENT_METERS &&
                deviation < WOBBLE_DEVIATION_METERS
            ) {
                i++
            } else {
                stable += current
                i++
            }
        }
        stable += clean.last()
        if (stable.size < 3) return stable

        val rounded = ArrayList<LatLon>(stable.size * 2)
        rounded += stable.first()
        for (index in 1 until stable.lastIndex) {
            val prev = stable[index - 1]
            val corner = stable[index]
            val next = stable[index + 1]
            val incoming = local(corner, prev)
            val outgoing = local(corner, next)
            val inLength = hypot(incoming.x, incoming.y)
            val outLength = hypot(outgoing.x, outgoing.y)
            if (inLength == 0.0 || outLength == 0.0) continue
            val cosAngle = ((incoming.x * outgoing.x + incoming.y * outgoing.y) /
                (inLength * outLength)).coerceIn(-1.0, 1.0)
            val turn = Math.toDegrees(kotlin.math.acos(cosAngle))
            // The angle between rays to neighbors is supplementary to the road turn.
            val roadTurn = 180.0 - turn
            if (roadTurn !in 20.0..135.0) {
                rounded += corner
                continue
            }
            val cut = minOf(inLength * 0.25, outLength * 0.25, MAX_CUT_METERS)
            rounded += along(corner, prev, cut / inLength)
            rounded += along(corner, next, cut / outLength)
        }
        rounded += stable.last()
        return rounded
    }

    private fun deduplicate(points: List<LatLon>): List<LatLon> {
        if (points.size < 2) return points
        val result = ArrayList<LatLon>(points.size)
        result += points.first()
        for (i in 1 until points.size) {
            if (distance(result.last(), points[i]) >= DUPLICATE_METERS) result += points[i]
        }
        if (result.size > 1 && distance(result.last(), points.last()) < DUPLICATE_METERS) {
            result[result.lastIndex] = points.last()
        }
        return result
    }

    private data class XY(val x: Double, val y: Double)

    private fun local(origin: LatLon, point: LatLon): XY {
        val meanLat = Math.toRadians((origin.lat + point.lat) * 0.5)
        return XY(
            Math.toRadians(point.lon - origin.lon) * EARTH_RADIUS_METERS * cos(meanLat),
            Math.toRadians(point.lat - origin.lat) * EARTH_RADIUS_METERS
        )
    }

    private fun distance(a: LatLon, b: LatLon): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_METERS * atan2(sqrt(h), sqrt(1 - h))
    }

    private fun along(from: LatLon, to: LatLon, fraction: Double): LatLon =
        LatLon(from.lat + (to.lat - from.lat) * fraction, from.lon + (to.lon - from.lon) * fraction)
}
