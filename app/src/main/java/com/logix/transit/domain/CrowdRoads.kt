package com.logix.transit.domain

import kotlin.math.ceil

/** One short piece of street near an event. [heat] runs from 0 (edge of the area) to 1 (at the venue). */
data class CrowdRoad(val from: LatLon, val to: LatLon, val heat: Double)

/** Spreads a forecast event over the streets around it. This is an expectation, not measured traffic. */
object CrowdRoads {
    private const val PIECE_METERS = 45.0

    fun around(hotspots: List<CrowdHotspot>, graph: RoadGraph?): List<CrowdRoad> {
        if (graph == null || hotspots.isEmpty()) return emptyList()
        val roads = ArrayList<CrowdRoad>()
        for (edge in graph.edges) {
            val a = graph.nodes.getOrNull(edge.from) ?: continue
            val b = graph.nodes.getOrNull(edge.to) ?: continue
            if (hotspots.none { CrowdContext.pointSegmentDistance(it.point, a, b) < it.evidence.radiusMeters }) continue
            val pieces = ceil(GeoMath.haversineMeters(a, b) / PIECE_METERS).toInt().coerceIn(1, 200)
            for (i in 0 until pieces) {
                val from = between(a, b, i.toDouble() / pieces)
                val to = between(a, b, (i + 1.0) / pieces)
                val heat = hotspots.maxOf { heatAt(between(from, to, 0.5), it) }
                if (heat > 0.0) roads += CrowdRoad(from, to, heat)
            }
        }
        return roads
    }

    private fun heatAt(p: LatLon, hotspot: CrowdHotspot): Double {
        val near = 1.0 - GeoMath.haversineMeters(p, hotspot.point) / hotspot.evidence.radiusMeters.toDouble()
        if (near <= 0.0) return 0.0
        val peak = when (hotspot.evidence.severity) {
            EventSeverity.LOW -> 0.6
            EventSeverity.MEDIUM -> 0.9
            EventSeverity.HIGH -> 1.0
        }
        // Stay hot through the inner third, then cool towards the edge.
        return peak * (near * 1.5).coerceAtMost(1.0)
    }

    private fun between(a: LatLon, b: LatLon, t: Double) =
        LatLon(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
}
