package com.logix.transit.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JourneyPlannerTest {

    private fun fixtureDataset(): TransitDataset {
        val stops = listOf(
            Stop("s_rly", "Railway Station", "रेल्वे स्टेशन", listOf("station"), 19.8605, 75.3107, AccessibilityStatus.UNKNOWN, ShelterStatus.YES, "OSM", "2026-12-30"),
            Stop("s_cbs", "CBS", "मध्यवर्ती बस स्थानक", listOf("cbs"), 19.8810, 75.3167, AccessibilityStatus.UNKNOWN, ShelterStatus.YES, "OSM", "2026-12-30"),
            Stop("s_cidco", "CIDCO", "सिडको", listOf("cidco"), 19.8755, 75.3671, AccessibilityStatus.UNKNOWN, ShelterStatus.YES, "OSM", "2026-12-30"),
            Stop("s_prozone", "Prozone Mall", "प्रोझोन मॉल", listOf("prozone"), 19.8768, 75.3722, AccessibilityStatus.UNKNOWN, ShelterStatus.UNKNOWN, "OSM", "2026-12-30"),
            Stop("s_airport", "Airport", "विमानतळ", listOf("airport"), 19.8695, 75.3966, AccessibilityStatus.UNKNOWN, ShelterStatus.YES, "OSM", "2026-12-30"),
            Stop("s_waluj", "Waluj", "वाळूज", listOf("waluj"), 19.8460, 75.2424, AccessibilityStatus.UNKNOWN, ShelterStatus.UNKNOWN, "OSM", "2026-12-30")
        )
        val routes = listOf(
            TransitRoute(
                routeId = "r4_out", routeNumber = "4", nameEn = "Rly to CIDCO", nameMr = "रेल्वे ते सिडको",
                direction = "OUTBOUND", headsignEn = "CIDCO", headsignMr = "सिडको",
                orderedStopIds = listOf("s_rly", "s_cbs", "s_cidco"),
                polyline = listOf(LatLon(19.8605, 75.3107), LatLon(19.8810, 75.3167), LatLon(19.8755, 75.3671)),
                serviceType = RouteServiceType.HEADWAY, firstBusMinutes = 360, lastBusMinutes = 1260,
                headwayMinutes = 20, terminalDeparturesMinutes = emptyList(),
                vehicleAccessibility = AccessibilityStatus.UNKNOWN, scheduleTrust = "VERIFIED",
                source = "ASCDCL", verifiedDate = "2022-08-15"
            ),
            TransitRoute(
                routeId = "r43_out", routeNumber = "43", nameEn = "CBS to Airport", nameMr = "सीबीएस ते विमानतळ",
                direction = "OUTBOUND", headsignEn = "Airport", headsignMr = "विमानतळ",
                orderedStopIds = listOf("s_cbs", "s_cidco", "s_prozone", "s_airport"),
                polyline = listOf(LatLon(19.8810, 75.3167), LatLon(19.8755, 75.3671), LatLon(19.8768, 75.3722), LatLon(19.8695, 75.3966)),
                serviceType = RouteServiceType.TIMETABLE, firstBusMinutes = 360, lastBusMinutes = 1130,
                headwayMinutes = 35, terminalDeparturesMinutes = listOf(360, 420, 480, 540, 600, 660, 720, 780, 840, 900, 960, 1020, 1080, 1130),
                vehicleAccessibility = AccessibilityStatus.UNKNOWN, scheduleTrust = "VERIFIED",
                source = "Aug 2022 PDF", verifiedDate = "2022-08-15"
            ),
            TransitRoute(
                routeId = "r19_in", routeNumber = "19", nameEn = "Waluj to CIDCO", nameMr = "वाळूज ते सिडको",
                direction = "INBOUND", headsignEn = "CIDCO", headsignMr = "सिडको",
                orderedStopIds = listOf("s_waluj", "s_cbs", "s_cidco", "s_prozone"),
                polyline = listOf(LatLon(19.8460, 75.2424), LatLon(19.8810, 75.3167), LatLon(19.8755, 75.3671), LatLon(19.8768, 75.3722)),
                serviceType = RouteServiceType.HEADWAY, firstBusMinutes = 360, lastBusMinutes = 1380,
                headwayMinutes = 10, terminalDeparturesMinutes = emptyList(),
                vehicleAccessibility = AccessibilityStatus.UNKNOWN, scheduleTrust = "VERIFIED_DEC_2026",
                source = "Dec 2026 Report", verifiedDate = "2026-12-09"
            )
        )
        val segments = listOf(
            SegmentTime("s_rly", "s_cbs", 2800, 9, true, "est"),
            SegmentTime("s_cbs", "s_cidco", 6200, 18, true, "est"),
            SegmentTime("s_cidco", "s_prozone", 700, 3, true, "est"),
            SegmentTime("s_prozone", "s_airport", 3200, 10, true, "est"),
            SegmentTime("s_waluj", "s_cbs", 10500, 30, true, "est")
        )
        val farePolicy = FarePolicy(
            bands = listOf(
                FareBand(1, 0.0, 2.0, 5, 5),
                FareBand(2, 2.01, 8.0, 10, 5),
                FareBand(3, 8.01, 14.0, 15, 10),
                FareBand(4, 14.01, 20.0, 25, 15)
            ),
            studentConcessionPct = 66.67,
            pwdConcessionPct = 75.0,
            escortConcessionPct = 50.0,
            dailyPassInr = 80,
            autoConfig = AutoFareConfig(25, 1.5, 17, 1.25, 24.0, "Est", "2026-12-30"),
            source = "ASCDCL",
            verifiedDate = "2022-08-15"
        )
        val places = listOf(
            Place("p_rly", "Railway Station", "रेल्वे स्टेशन", listOf("station"), "hub", 19.8605, 75.3107, listOf("s_rly"), "OSM", "2026-12-30"),
            Place("p_cidco", "CIDCO", "सिडको", listOf("cidco"), "hub", 19.8755, 75.3671, listOf("s_cidco"), "OSM", "2026-12-30"),
            Place("p_prozone", "Prozone Mall", "प्रोझोन मॉल", listOf("prozone"), "mall", 19.8780, 75.3740, listOf("s_prozone", "s_cidco"), "OSM", "2026-12-30"),
            Place("p_airport", "Airport", "विमानतळ", listOf("airport"), "hub", 19.8695, 75.3966, listOf("s_airport"), "OSM", "2026-12-30"),
            Place("p_waluj", "Waluj MIDC", "वाळूज", listOf("waluj"), "industrial", 19.8460, 75.2424, listOf("s_waluj"), "OSM", "2026-12-30")
        )
        return TransitDataset("Chhatrapati Sambhajinagar", "छत्रपती संभाजीनगर", "1.0", "2026-12-30", stops, routes, segments, farePolicy, places, "OSM", "7507953828")
    }

    @Test
    fun headwaysRespectWindowAndTimeToReachTheStop() {
        val ds = fixtureDataset()
        val origin = ds.places.first().copy(lat = 19.8615)
        val stop = ds.stops.first().point
        val bend = LatLon(19.861, 75.3137)
        val graph = RoadGraph(1, "test", listOf(origin.point, bend, stop), listOf(RoadEdge(0, 1), RoadEdge(1, 2)))
        val planner = JourneyPlanner(ds.copy(places = listOf(origin) + ds.places.drop(1),
            routes = ds.routes.take(1), roadGraph = graph))
        val req = JourneyRequest("p_rly", "p_cidco", timeMinutesOfDay = 535,
            allowedModes = setOf(TransitMode.WALK, TransitMode.BUS))
        val trip = planner.plan(req).journeys.first()
        val walk = trip.legs.first() as JourneyLeg.WalkLeg
        assertEquals(GeoMath.haversineMeters(origin.point, bend) + GeoMath.haversineMeters(bend, stop), walk.distanceMeters)
        val bus = trip.legs.last() as JourneyLeg.BusLeg
        assertTrue(walk.arriveMinutes > 540)
        assertEquals(560, bus.departMinutes)
        assertEquals(bus.departMinutes - walk.arriveMinutes, bus.waitMinutes)
        assertTrue(planner.plan(req.copy(timeMinutesOfDay = 1258)).journeys.isEmpty())
        assertTrue(planner.plan(req.copy(timeMinutesOfDay = 30)).journeys.isEmpty())
    }

    @Test
    fun personalTripUsesTheSelectedEstimateAndDeadline() {
        val req = JourneyRequest("p_rly", "p_cidco", timeMode = TimeMode.ARRIVE_BY, timeMinutesOfDay = 600)
        val option = RideComparisonOption(RideOptionKind.OWN_VEHICLE, "Bike", "Bike", 14, 16, 19, true, "Fuel", "Fuel")
        val trip = requireNotNull(JourneyPlanner(fixtureDataset()).personalTrip(req, option))
        assertEquals("own_vehicle", trip.id)
        assertEquals(581, trip.departMinutes)
        assertEquals(600, trip.arriveMinutes)
        assertEquals(14, trip.fareMinInr)
        assertEquals(16, trip.fareMaxInr)
        assertTrue(trip.legs.single() is JourneyLeg.AutoLeg)
    }

    @Test
    fun directBus_returnsZeroTransferOption() {
        val planner = JourneyPlanner(fixtureDataset())
        val res = planner.plan(JourneyRequest(originPlaceId = "p_rly", destinationPlaceId = "p_cidco", timeMinutesOfDay = 540))
        assertTrue(res.journeys.any { it.transfers == 0 && it.legs.any { l -> l is JourneyLeg.BusLeg } })
    }

    @Test
    fun transferBus_connectsWalujToAirport() {
        val planner = JourneyPlanner(fixtureDataset())
        val res = planner.plan(
            JourneyRequest(
                originPlaceId = "p_waluj",
                destinationPlaceId = "p_airport",
                timeMinutesOfDay = 540,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK)
            )
        )
        assertTrue(res.journeys.any { it.transfers >= 1 && it.legs.filterIsInstance<JourneyLeg.BusLeg>().size >= 2 })
    }

    @Test
    fun wheelchairRequired_rejectsUnknownAccessibilityHonestly() {
        val planner = JourneyPlanner(fixtureDataset())
        val res = planner.plan(
            JourneyRequest(
                originPlaceId = "p_rly",
                destinationPlaceId = "p_cidco",
                timeMinutesOfDay = 540,
                wheelchairRequired = true
            )
        )
        assertTrue(res.journeys.isEmpty())
        assertEquals(NoJourneyReason.NO_VERIFIED_STEP_FREE, res.noJourneyReason)
        assertTrue(res.guidanceEn.contains("7507953828"))
    }

    @Test
    fun tightBudget_rejectsExpensiveJourneys() {
        val planner = JourneyPlanner(fixtureDataset())
        val res = planner.plan(
            JourneyRequest(
                originPlaceId = "p_rly",
                destinationPlaceId = "p_cidco",
                timeMinutesOfDay = 540,
                maxFareInr = 2
            )
        )
        assertTrue(res.journeys.isEmpty())
        assertEquals(NoJourneyReason.EXCEEDS_BUDGET, res.noJourneyReason)
    }

    @Test
    fun afterServiceHours_returnsNoBusConnection() {
        val planner = JourneyPlanner(fixtureDataset())
        val res = planner.plan(
            JourneyRequest(
                originPlaceId = "p_rly",
                destinationPlaceId = "p_cidco",
                timeMinutesOfDay = 1410,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK)
            )
        )
        assertTrue(res.journeys.isEmpty())
    }

    @Test
    fun studentConcession_reducesBusFare() {
        val planner = JourneyPlanner(fixtureDataset())
        val adult = planner.plan(
            JourneyRequest(originPlaceId = "p_rly", destinationPlaceId = "p_cidco", timeMinutesOfDay = 540, objective = RouteObjective.CHEAPEST, allowedModes = setOf(TransitMode.BUS, TransitMode.WALK))
        ).journeys.first()
        val student = planner.plan(
            JourneyRequest(originPlaceId = "p_rly", destinationPlaceId = "p_cidco", timeMinutesOfDay = 540, objective = RouteObjective.CHEAPEST, allowedModes = setOf(TransitMode.BUS, TransitMode.WALK), studentConcession = true)
        ).journeys.first()
        assertTrue(student.fareMaxInr < adult.fareMaxInr)
    }

    @Test
    fun localQueryParser_extractsPlacesAndConstraints() {
        val ds = fixtureDataset()
        val parsed = LocalQueryParser(ds.places).parse("from railway station to prozone mall under 20 rs cheapest student", JourneyRequest())
        assertNotNull(parsed.request)
        assertEquals("p_rly", parsed.request?.originPlaceId)
        assertEquals("p_prozone", parsed.request?.destinationPlaceId)
        assertEquals(20, parsed.request?.maxFareInr)
        assertEquals(RouteObjective.CHEAPEST, parsed.request?.objective)
        assertTrue(parsed.request?.studentConcession == true)
    }
}
