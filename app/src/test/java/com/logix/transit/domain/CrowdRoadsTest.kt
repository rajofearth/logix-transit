package com.logix.transit.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrowdRoadsTest {
    private val venue = LatLon(19.8750, 75.3400)
    private val event = CrowdEvidence(
        id = "e", title = "Event", placeName = "Venue", point = venue, radiusMeters = 600,
        startLocal = "2027-01-20T00:00", endLocal = "2027-01-21T00:00", kind = EventEvidenceKind.SCHEDULED_EVENT,
        severity = EventSeverity.MEDIUM, sourceUrl = "https://example.com", sourceName = "s", checkedDate = "2026-12-01", reason = "r"
    )
    // One long street through the venue and one far away.
    private val graph = RoadGraph(
        1, "OSM",
        listOf(LatLon(19.8750, 75.3300), LatLon(19.8750, 75.3500), LatLon(19.9500, 75.3300), LatLon(19.9500, 75.3500)),
        listOf(RoadEdge(0, 1), RoadEdge(2, 3))
    )

    @Test
    fun onlyNearbyStreetIsHeated_andHottestAtTheVenue() {
        val roads = CrowdRoads.around(listOf(CrowdHotspot(event, venue)), graph)
        assertTrue(roads.isNotEmpty())
        assertTrue(roads.all { GeoMath.haversineMeters(it.from, venue) < 680 && it.heat in 0.0..1.0 })
        val hottest = roads.maxBy { it.heat }
        assertTrue(GeoMath.haversineMeters(hottest.from, venue) < 260)
        assertTrue(roads.first().heat < hottest.heat && roads.last().heat < hottest.heat)
    }

    @Test
    fun noEventMeansNoHeat() {
        assertEquals(emptyList<CrowdRoad>(), CrowdRoads.around(emptyList(), graph))
    }
}
