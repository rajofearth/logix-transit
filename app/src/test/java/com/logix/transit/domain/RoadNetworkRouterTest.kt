package com.logix.transit.domain

import com.logix.transit.data.TransitRepository
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot

class RoadNetworkRouterTest {
    companion object {
        private lateinit var dataset: TransitDataset
        private lateinit var router: RoadNetworkRouter

        private fun read(name: String): String {
            val candidates = listOf(File("src/main/assets/transit/$name"), File("app/src/main/assets/transit/$name"))
            return candidates.firstOrNull { it.exists() }?.readText(Charsets.UTF_8)
                ?: error("Missing transit asset $name")
        }

        @JvmStatic @BeforeClass fun loadGraph() {
            dataset = TransitRepository.loadFromJsonStrings(
                read("stops.json"), read("routes.json"), read("journey-times.json"),
                read("fares.json"), read("places.json"), roadGraphJson = read("road-graph.json")
            )
            router = RoadNetworkRouter(dataset.roadGraph)
        }
    }

    private fun angle(a: LatLon, b: LatLon, c: LatLon): Double {
        val m = 111_195.0 * cos(Math.toRadians(b.lat))
        val ux = (b.lon - a.lon) * m; val uy = (b.lat - a.lat) * 111_195.0
        val vx = (c.lon - b.lon) * m; val vy = (c.lat - b.lat) * 111_195.0
        val x = hypot(ux, uy); val y = hypot(vx, vy)
        if (x == 0.0 || y == 0.0) return 0.0
        return Math.toDegrees(acos(((ux * vx + uy * vy) / (x * y)).coerceIn(-1.0, 1.0)))
    }

    @Test fun sameStreetStopsDoNotOvershootAndRespectOneWayDriving() {
        val a = LatLon(19.9, 75.30)
        val b = LatLon(19.9, 75.31)
        val c = LatLon(19.91, 75.305)
        val local = RoadNetworkRouter(RoadGraph(1, "fixture", listOf(a, b, c),
            listOf(RoadEdge(0, 1, 1), RoadEdge(1, 2), RoadEdge(2, 0))))
        val start = LatLon(19.9, 75.303)
        val end = LatLon(19.9, 75.307)
        assertTrue(local.routePath(start, end) == listOf(start, end))
        assertTrue(local.routePath(end, start, forWalking = true) == listOf(end, start))
        assertTrue(c in local.routePath(end, start))
    }

    @Test fun graphLoadsAndAllStopsAndPlacesSnapWithin250m() {
        val graph = dataset.roadGraph
        assertTrue("road graph should load", graph != null)
        assertTrue("graph should contain many road nodes", graph!!.nodes.size > 4000)
        (dataset.stops.map { it.point } + dataset.places.map { it.point }).forEach { point ->
            val nearest = graph.edges.minOf { edge ->
                val a = graph.nodes[edge.from]; val b = graph.nodes[edge.to]
                val mLat = 111_195.0; val mLon = mLat * cos(Math.toRadians(point.lat))
                val ax = (a.lon - point.lon) * mLon; val ay = (a.lat - point.lat) * mLat
                val bx = (b.lon - point.lon) * mLon; val by = (b.lat - point.lat) * mLat
                val dx = bx - ax; val dy = by - ay; val den = dx * dx + dy * dy
                val t = if (den == 0.0) 0.0 else (-(ax * dx + ay * dy) / den).coerceIn(0.0, 1.0)
                hypot(ax + t * dx, ay + t * dy)
            }
            assertTrue("point snap distance $nearest m", nearest <= 250.0)
        }
    }

    @Test fun representativeCityRoutesStayOnRoadsWithoutSharpReversalsAndAreFast() {
        val cases = listOf(
            "stop_railway_station" to "stop_prozone",
            "stop_railway_station" to "stop_airport",
            "stop_cbs" to "stop_cidco",
            "stop_waluj" to "stop_airport"
        )
        for ((fromId, toId) in cases) {
            val from = dataset.stopsById.getValue(fromId).point
            val to = dataset.stopsById.getValue(toId).point
            val started = System.nanoTime()
            val path = router.routePath(from, to)
            val elapsedMs = (System.nanoTime() - started) / 1_000_000.0
            assertTrue("$fromId -> $toId should have road vertices", path.size >= 4)
            var roadMeters = 0.0
            for (i in 1 until path.size) roadMeters += GeoMath.haversineMeters(path[i - 1], path[i])
            val straightMeters = GeoMath.haversineMeters(from, to)
            assertTrue("$fromId -> $toId road ratio ${roadMeters / straightMeters}", roadMeters / straightMeters <= 1.65)
            for (i in 1 until path.lastIndex) assertTrue("$fromId -> $toId has a sharp reversal", angle(path[i - 1], path[i], path[i + 1]) <= 150.0)
            assertTrue("$fromId -> $toId took ${elapsedMs}ms", elapsedMs < 50.0)
        }
    }
}
