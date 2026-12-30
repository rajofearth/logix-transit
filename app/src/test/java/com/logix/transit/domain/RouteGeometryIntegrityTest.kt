package com.logix.transit.domain

import com.logix.transit.data.TransitRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot

class RouteGeometryIntegrityTest {

    companion object {
        private lateinit var dataset: TransitDataset
        private lateinit var planner: JourneyPlanner

        private fun readAssetJson(fileName: String): String {
            val primary = File("src/main/assets/transit/$fileName")
            val fallback = File("app/src/main/assets/transit/$fileName")
            val file = when {
                primary.exists() -> primary
                fallback.exists() -> fallback
                else -> error(
                    "Could not find transit asset '$fileName' at '${primary.absolutePath}' or '${fallback.absolutePath}'"
                )
            }
            return file.readText(Charsets.UTF_8)
        }

        @JvmStatic
        @BeforeClass
        fun setUpDataset() {
            dataset = TransitRepository.loadFromJsonStrings(
                stopsJson = readAssetJson("stops.json"),
                routesJson = readAssetJson("routes.json"),
                journeyTimesJson = readAssetJson("journey-times.json"),
                faresJson = readAssetJson("fares.json"),
                placesJson = readAssetJson("places.json")
            )
            planner = JourneyPlanner(dataset)
        }
    }

    private fun segmentVectorMeters(a: LatLon, b: LatLon): Pair<Double, Double> {
        val midLatRad = Math.toRadians((a.lat + b.lat) * 0.5)
        val dx = (b.lon - a.lon) * 111_195.0 * cos(midLatRad)
        val dy = (b.lat - a.lat) * 111_195.0
        return dx to dy
    }

    private fun turnAngleDegrees(a: LatLon, b: LatLon, c: LatLon): Double {
        val (ux, uy) = segmentVectorMeters(a, b)
        val (vx, vy) = segmentVectorMeters(b, c)
        val lu = hypot(ux, uy)
        val lv = hypot(vx, vy)
        if (lu < 1e-6 || lv < 1e-6) return 0.0
        val cosTheta = ((ux * vx + uy * vy) / (lu * lv)).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cosTheta))
    }

    private fun projectOntoPolyline(point: LatLon, polyline: List<LatLon>): Pair<Double, Double> {
        val mPerDegLat = 111_195.0
        val mPerDegLon = mPerDegLat * cos(Math.toRadians(point.lat))
        var bestProgress = 0.0
        var bestDist = Double.POSITIVE_INFINITY
        for (i in 0 until polyline.size - 1) {
            val a = polyline[i]
            val b = polyline[i + 1]
            val ax = (a.lon - point.lon) * mPerDegLon
            val ay = (a.lat - point.lat) * mPerDegLat
            val bx = (b.lon - point.lon) * mPerDegLon
            val by = (b.lat - point.lat) * mPerDegLat
            val dx = bx - ax
            val dy = by - ay
            val denom = dx * dx + dy * dy
            val t = if (denom <= 1e-9) 0.0 else (-(ax * dx + ay * dy) / denom).coerceIn(0.0, 1.0)
            val dist = hypot(ax + t * dx, ay + t * dy)
            if (dist < bestDist) {
                bestDist = dist
                bestProgress = i.toDouble() + t
            }
        }
        return bestProgress to bestDist
    }

    private fun segmentsProperlyIntersect(a: LatLon, b: LatLon, c: LatLon, d: LatLon): Boolean {
        fun orient(p: LatLon, q: LatLon, r: LatLon): Double =
            (q.lon - p.lon) * (r.lat - p.lat) - (q.lat - p.lat) * (r.lon - p.lon)
        val o1 = orient(a, b, c)
        val o2 = orient(a, b, d)
        val o3 = orient(c, d, a)
        val o4 = orient(c, d, b)
        return (o1 * o2 < 0.0) && (o3 * o4 < 0.0)
    }

    private fun assertNoAbruptReversalOrOvershoot(label: String, path: List<LatLon>, alightPoint: LatLon) {
        assertTrue("$label must have >= 2 path points", path.size >= 2)
        for (i in 1 until path.size - 1) {
            val prevMeters = GeoMath.haversineMeters(path[i - 1], path[i])
            val nextMeters = GeoMath.haversineMeters(path[i], path[i + 1])
            val turnDeg = turnAngleDegrees(path[i - 1], path[i], path[i + 1])
            assertFalse(
                "$label has abrupt U-turn/backtrack at vertex $i: ${"%.1f".format(turnDeg)} deg (prev=${prevMeters}m, next=${nextMeters}m)",
                turnDeg > 155.0 && minOf(prevMeters, nextMeters) > 30
            )
            assertFalse(
                "$label has severe backtracking reversal at vertex $i: ${"%.1f".format(turnDeg)} deg (prev=${prevMeters}m, next=${nextMeters}m)",
                turnDeg > 135.0 && minOf(prevMeters, nextMeters) > 150
            )
        }

        // Verify the leg does not reach the destination stop, overshoot away (>200m), and double back.
        var reachedDestAt = -1
        for (i in 0 until path.size - 1) {
            val d = GeoMath.haversineMeters(path[i], alightPoint)
            if (d < 80) {
                reachedDestAt = i
                break
            }
        }
        if (reachedDestAt >= 0) {
            for (j in reachedDestAt + 1 until path.size - 1) {
                val awayMeters = GeoMath.haversineMeters(path[j], alightPoint)
                assertTrue(
                    "$label overshot destination stop after vertex $reachedDestAt (moved ${awayMeters}m away at vertex $j before doubling back)",
                    awayMeters <= 200
                )
            }
        }
    }

    private fun assertPlannedBusCorridorClean(originPlaceId: String, destPlaceId: String, label: String) {
        val result = planner.plan(
            JourneyRequest(
                originPlaceId = originPlaceId,
                destinationPlaceId = destPlaceId,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK)
            )
        )
        assertTrue("$label should return at least one bus journey", result.journeys.isNotEmpty())
        val busJourneys = result.journeys.filter { j -> j.legs.any { it is JourneyLeg.BusLeg } }
        assertTrue("$label should include bus legs", busJourneys.isNotEmpty())
        busJourneys.forEach { journey ->
            journey.legs.filterIsInstance<JourneyLeg.BusLeg>().forEach { leg ->
                val alightStop = dataset.stopsById[leg.alightStopId]
                assertNotNull("Alight stop ${leg.alightStopId} must exist", alightStop)
                assertNoAbruptReversalOrOvershoot(
                    label = "$label (${leg.routeId}: ${leg.boardStopId}->${leg.alightStopId})",
                    path = leg.pathPoints,
                    alightPoint = alightStop!!.point
                )
            }
        }
    }

    @Test
    fun plannedCorridors_haveNoUturnsOrDestinationOvershoot() {
        assertPlannedBusCorridorClean("place_railway_station", "place_prozone_mall", "Railway Station -> Prozone Mall")
        assertPlannedBusCorridorClean("place_railway_station", "place_cidco", "Railway Station -> CIDCO")
        assertPlannedBusCorridorClean("place_cbs", "place_airport", "CBS -> Airport")
    }

    @Test
    fun allRoutes_followOrderedStopsMonotonicallyWithoutUturnsOrSelfIntersections() {
        assertTrue("Expected 24 routes in dataset", dataset.routes.size == 24)
        dataset.routes.forEach { route ->
            val pl = route.polyline
            assertTrue("Route ${route.routeId} must have >= 2 polyline vertices", pl.size >= 2)
            pl.forEach { pt ->
                assertTrue(
                    "Route ${route.routeId} point (${pt.lat}, ${pt.lon}) outside Chhatrapati Sambhajinagar bounds",
                    pt.lat in 19.70..20.05 && pt.lon in 75.15..75.60
                )
            }

            // No abrupt U-turns or backtracking spikes anywhere on the route.
            for (i in 1 until pl.size - 1) {
                val prevM = GeoMath.haversineMeters(pl[i - 1], pl[i])
                val nextM = GeoMath.haversineMeters(pl[i], pl[i + 1])
                val turnDeg = turnAngleDegrees(pl[i - 1], pl[i], pl[i + 1])
                assertFalse(
                    "Route ${route.routeId} has sharp U-turn at vertex $i: ${"%.1f".format(turnDeg)} deg (${prevM}m -> ${nextM}m)",
                    turnDeg > 135.0 && minOf(prevM, nextM) > 30
                )
            }

            // No self-intersecting loops.
            for (i in 0 until pl.size - 1) {
                for (j in i + 2 until pl.size - 1) {
                    assertFalse(
                        "Route ${route.routeId} self-intersects between segments $i and $j",
                        segmentsProperlyIntersect(pl[i], pl[i + 1], pl[j], pl[j + 1])
                    )
                }
            }

            // Every stop in orderedStopIds progresses strictly monotonically along the polyline.
            var prevProgress = -1.0
            route.orderedStopIds.forEach { stopId ->
                val stop = dataset.stopsById[stopId]
                assertNotNull("Route ${route.routeId} missing stop $stopId", stop)
                val (progress, distMeters) = projectOntoPolyline(stop!!.point, pl)
                assertTrue(
                    "Route ${route.routeId} stop $stopId is ${distMeters.toInt()}m from polyline (expected <= 200m)",
                    distMeters <= 200.0
                )
                assertTrue(
                    "Route ${route.routeId} stop $stopId projected out-of-order ($progress <= $prevProgress)",
                    progress > prevProgress
                )
                prevProgress = progress
            }
        }
    }

    @Test
    fun sliceRoutePolyline_clipsMidSegmentWithoutBacktrackingOrOvershoot() {
        val longCorridor = listOf(
            LatLon(19.8750, 75.3200),
            LatLon(19.8750, 75.3800)
        )
        val board = LatLon(19.8750, 75.3350)
        val alight = LatLon(19.8750, 75.3600)

        val sliced = planner.sliceRoutePolyline(longCorridor, board, alight, listOf(board, alight))
        assertTrue("Expected clipped mid-segment slice", sliced.size >= 2)
        assertTrue("Start point should align with board stop", GeoMath.haversineMeters(sliced.first(), board) <= 10)
        assertTrue("End point should align with alight stop", GeoMath.haversineMeters(sliced.last(), alight) <= 10)
        for (i in 1 until sliced.size) {
            assertTrue(
                "Clipped slice must advance strictly eastward without backtracking",
                sliced[i].lon > sliced[i - 1].lon
            )
        }
    }

    @Test
    fun sliceRoutePolyline_handlesRevisitedCorridorMonotonically() {
        // Synthetic U-shaped route that passes near boardPoint early (seg 0) and closer later (seg 2),
        // with alightPoint in between (seg 0). Monotonic slicing must pick seg 0, not fail or reverse.
        val polyline = listOf(
            LatLon(19.8700, 75.3200),
            LatLon(19.8700, 75.3400),
            LatLon(19.8760, 75.3400),
            LatLon(19.8702, 75.3200)
        )
        val board = LatLon(19.87018, 75.3200) // slightly closer to seg 2 end than seg 0 start
        val alight = LatLon(19.8700, 75.3350)

        val sliced = planner.sliceRoutePolyline(polyline, board, alight, listOf(board, alight))
        assertNoAbruptReversalOrOvershoot("Monotonic revisited corridor", sliced, alight)
        assertTrue("Slice should start near board", GeoMath.haversineMeters(sliced.first(), board) <= 50)
        assertTrue("Slice should end near alight", GeoMath.haversineMeters(sliced.last(), alight) <= 50)
    }
}
