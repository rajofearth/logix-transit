package com.logix.transit.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrowdContextTest {
    private val checked = LocalDate.parse("2026-12-30")
    private val day = "2027-01-21"
    private val center = LatLon(19.8768, 75.3722)
    private val west = LatLon(19.8768, 75.3622)
    private val east = LatLon(19.8768, 75.3822)
    private val detour = LatLon(19.8868, 75.3722)

    private fun event(
        kind: EventEvidenceKind = EventEvidenceKind.SCHEDULED_EVENT,
        start: String = "${day}T10:20", end: String = "${day}T10:40",
        sourceChecked: String = "2026-12-30", p: LatLon? = center
    ) = CrowdEvidence("test", "Synthetic fixture", "Fixture location", point = p,
        radiusMeters = 200, startLocal = start, endLocal = end, kind = kind,
        severity = EventSeverity.HIGH, sourceUrl = "https://example.com/event",
        sourceName = "Synthetic test", checkedDate = sourceChecked, reason = "Test evidence")

    private fun dataset(vararg events: CrowdEvidence) = TransitDataset(
        "City", "City", "test", "2026-12-30", emptyList(), emptyList(), emptyList(),
        FarePolicy(emptyList(), 0.0, 0.0, 0.0, 0, AutoFareConfig(0, 0.0, 0, 1.0, 20.0, "test", day), "test", day),
        emptyList(), "test", "test", events.toList()
    )

    private fun journey(id: String = "direct", points: List<LatLon> = listOf(west, east),
                        dep: Int = 600, arr: Int = 660): Journey {
        val leg = JourneyLeg.WalkLeg("West", "West", "East", "East", points.first(), points.last(),
            2500, arr - dep, dep, arr, pathPoints = points)
        return Journey(id, "", "", listOf(leg), dep, arr, arr - dep, 0, 2500, 0,
            0, 0, false, true, CertaintyLevel.ESTIMATED, CertaintyLevel.ESTIMATED,
            AccessibilityStatus.UNKNOWN, "", "", "test", day, false, false)
    }

    private fun request(date: String = day) = JourneyRequest(travelDate = date, timeMinutesOfDay = 630, partySize = 3)

    @Test fun nearMiddleOfRoute_matchesByTimeAndGeometryWithoutInventingETA() {
        val baseline = journey()
        val result = CrowdContext.annotate(baseline, request(), dataset(event()), checked)
        assertEquals(1, result.crowdAdvisories.size)
        assertEquals(1.0, result.crowdRiskScore, 0.00001)
        assertEquals(3, result.partySize)
        assertEquals(baseline.arriveMinutes, result.arriveMinutes)
        assertEquals(baseline.fareMaxInr, result.fareMaxInr)
    }

    @Test fun samePlaceWrongTimeOrDate_doesNotMatch() {
        val ds = dataset(event(start = "${day}T10:00", end = "${day}T10:05"))
        assertTrue(CrowdContext.annotate(journey(), request(), ds, checked).crowdAdvisories.isEmpty())
        assertTrue(CrowdContext.annotate(journey(), request("2027-01-22"), dataset(event()), checked).crowdAdvisories.isEmpty())
    }

    @Test fun detouredPath_doesNotMatchNearbyStraightLineBetweenEndpoints() {
        val result = CrowdContext.annotate(journey(points = listOf(west, detour, east)), request(), dataset(event()), checked)
        assertTrue(result.crowdAdvisories.isEmpty())
    }

    @Test fun historicStaleOrMissingGeometry_isNotCurrent() {
        val old = event(EventEvidenceKind.HISTORICAL_OBSERVATION)
        val stale = event(EventEvidenceKind.REPORTED_DISRUPTION, sourceChecked = "2026-12-01")
        val missing = event(p = null)
        for (e in listOf(old, stale, missing)) {
            assertTrue(CrowdContext.annotate(journey(), request(), dataset(e), checked).crowdAdvisories.isEmpty())
        }
    }

    @Test fun mapHotspots_areDateTimeScopedNotLive() {
        assertEquals(1, CrowdContext.hotspots(request(), dataset(event()), checked).size)
        assertTrue(CrowdContext.hotspots(request().copy(timeMinutesOfDay = 700), dataset(event()), checked).isEmpty())
        assertTrue(CrowdContext.hotspots(request(), dataset(event(EventEvidenceKind.HISTORICAL_OBSERVATION)), checked).isEmpty())
    }

    @Test fun crowdPreference_retainsSaferOptionBeforeDedup() {
        val today = CrowdContext.todayIso()
        val active = event(start = "${today}T10:00", end = "${today}T12:00", sourceChecked = today)
        val fast = journey("fast")
        val slower = journey("detour", listOf(west, detour, east), arr = 680)
        val req = request(today).copy(timeMinutesOfDay = 600)
        val normal = JourneyRanker.filterAndRank(listOf(fast, slower), req, dataset(active))
        assertEquals("fast", normal.journeys.first().id)
        val mindful = JourneyRanker.filterAndRank(listOf(fast, slower), req.copy(preferLessCrowding = true), dataset(active))
        assertEquals("detour", mindful.journeys.first().id)
    }
}
