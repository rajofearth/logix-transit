package com.logix.transit.domain

import com.logix.transit.data.TransitRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class BusOptionTest {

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

        private fun busLeg(
            routeNumber: String,
            routeId: String = "r_$routeNumber",
            boardEn: String = "Board",
            boardMr: String = "",
            alightEn: String = "Alight",
            depart: Int,
            arrive: Int,
            wait: Int = depart - 540
        ) = JourneyLeg.BusLeg(
            routeId = routeId,
            routeNumber = routeNumber,
            routeNameEn = "Route $routeNumber",
            routeNameMr = "मार्ग $routeNumber",
            direction = "OUTBOUND",
            headsignEn = "End",
            headsignMr = "शेवट",
            boardStopId = "s1",
            boardStopNameEn = boardEn,
            boardStopNameMr = boardMr,
            alightStopId = "s2",
            alightStopNameEn = alightEn,
            alightStopNameMr = "",
            intermediateStopNamesEn = emptyList(),
            intermediateStopNamesMr = emptyList(),
            stopCount = 2,
            departMinutes = depart,
            arriveMinutes = arrive,
            waitMinutes = wait.coerceAtLeast(0),
            waitMinMinutes = wait.coerceAtLeast(0),
            waitMaxMinutes = wait.coerceAtLeast(0),
            inVehicleMinutes = arrive - depart,
            distanceMeters = 2000,
            fareInr = 10,
            fareCertainty = CertaintyLevel.OFFICIAL_BAND_ESTIMATE,
            etaCertainty = CertaintyLevel.HEADWAY_ESTIMATE,
            accessibilityStatus = AccessibilityStatus.UNKNOWN,
            source = "test",
            verifiedDate = "2026-12-30",
            pathPoints = emptyList()
        )

        private fun walkLeg(from: Int, to: Int, meters: Int = 400) = JourneyLeg.WalkLeg(
            fromNameEn = "Origin",
            fromNameMr = "",
            toNameEn = "Board",
            toNameMr = "",
            fromPoint = LatLon(0.0, 0.0),
            toPoint = LatLon(0.0, 0.0),
            distanceMeters = meters,
            durationMinutes = to - from,
            departMinutes = from,
            arriveMinutes = to
        )

        private fun autoLeg(from: Int, to: Int) = JourneyLeg.AutoLeg(
            fromNameEn = "Origin",
            fromNameMr = "",
            toNameEn = "Board",
            toNameMr = "",
            fromPoint = LatLon(0.0, 0.0),
            toPoint = LatLon(0.0, 0.0),
            distanceMeters = 800,
            durationMinutes = to - from,
            departMinutes = from,
            arriveMinutes = to,
            estimatedFareMinInr = 30,
            estimatedFareMaxInr = 40
        )

        private fun journey(
            id: String,
            legs: List<JourneyLeg>,
            start: Int,
            usesAuto: Boolean
        ): Journey {
            val arrive = legs.last().arriveMinutes
            val buses = legs.filterIsInstance<JourneyLeg.BusLeg>()
            return Journey(
                id = id,
                badgeLabelEn = "",
                badgeLabelMr = "",
                legs = legs,
                departMinutes = start,
                arriveMinutes = arrive,
                totalDurationMinutes = arrive - start,
                totalWaitMinutes = buses.sumOf { it.waitMinutes },
                totalWalkMeters = legs.filterIsInstance<JourneyLeg.WalkLeg>().sumOf { it.distanceMeters },
                transfers = (buses.size - 1).coerceAtLeast(0),
                fareMinInr = 10,
                fareMaxInr = 10,
                hasEstimatedFare = usesAuto,
                hasEstimatedEta = true,
                fareCertainty = CertaintyLevel.OFFICIAL_BAND_ESTIMATE,
                etaCertainty = CertaintyLevel.HEADWAY_ESTIMATE,
                accessibilityStatus = AccessibilityStatus.UNKNOWN,
                accessibilityNoteEn = "",
                accessibilityNoteMr = "",
                dataSourcesSummary = "test",
                oldestVerifiedDate = "2026-12-30",
                usesAutoEstimate = usesAuto,
                usesStudentConcession = false
            )
        }
    }

    @Test
    fun from_dedupesSameBusSequence_prefersWalkOverAuto_thenEarlierArrival() {
        val walk = journey(
            id = "walk",
            legs = listOf(walkLeg(540, 550, 300), busLeg("23", depart = 560, arrive = 600)),
            start = 540,
            usesAuto = false
        )
        val auto = journey(
            id = "auto",
            legs = listOf(autoLeg(540, 548), busLeg("23", depart = 560, arrive = 600)),
            start = 540,
            usesAuto = true
        )
        val late = journey(
            id = "late",
            legs = listOf(walkLeg(540, 550, 300), busLeg("23", depart = 560, arrive = 620)),
            start = 540,
            usesAuto = false
        )

        val options = BusOptions.from(listOf(walk, auto, late))
        assertEquals(1, options.size)
        assertEquals(listOf("23"), options.single().routeNumbers)
        assertEquals("walk", options.single().journeyId)
        assertFalse(options.single().accessByAuto)
        assertFalse(options.single().includesAuto)
        assertTrue(BusOptions.from(listOf(auto)).single().includesAuto)
        assertEquals(600, options.single().arriveMinutes)
    }

    @Test
    fun from_keepsDistinctMultiBusSequences() {
        val direct = journey(
            id = "direct",
            legs = listOf(walkLeg(540, 550), busLeg("4", depart = 560, arrive = 590)),
            start = 540,
            usesAuto = false
        )
        val transfer = journey(
            id = "xfer",
            legs = listOf(
                walkLeg(540, 550),
                busLeg("4", depart = 560, arrive = 580),
                walkLeg(584, 588, 100),
                busLeg("12", routeId = "r_12", depart = 600, arrive = 630)
            ),
            start = 540,
            usesAuto = false
        )

        val options = BusOptions.from(listOf(direct, transfer))
        assertEquals(2, options.size)
        assertEquals(setOf(listOf("4"), listOf("4", "12")), options.map { it.routeNumbers }.toSet())
    }

    @Test
    fun from_dropsBusThatLeavesBeforeRiderReachesStop() {
        val tooEarly = journey(
            id = "miss",
            legs = listOf(walkLeg(540, 558), busLeg("23", depart = 555, arrive = 600, wait = 0)),
            start = 540,
            usesAuto = false
        )
        val ok = journey(
            id = "ok",
            legs = listOf(walkLeg(540, 550), busLeg("23", depart = 560, arrive = 600)),
            start = 540,
            usesAuto = false
        )

        assertTrue(BusOptions.from(listOf(tooEarly)).isEmpty())
        val options = BusOptions.from(listOf(tooEarly, ok))
        assertEquals(1, options.size)
        assertEquals("ok", options.single().journeyId)
    }

    @Test
    fun from_blankMarathiBoardStopFallsBackToEnglish() {
        val trip = journey(
            id = "mr",
            legs = listOf(
                walkLeg(540, 550),
                busLeg("23", boardEn = "CBS", boardMr = "", depart = 560, arrive = 600)
            ),
            start = 540,
            usesAuto = false
        )
        val option = BusOptions.from(listOf(trip)).single()
        assertEquals("CBS", option.boardStopNameEn)
        assertEquals("CBS", option.boardStopNameMr)
    }

    @Test
    fun from_usesFirstBusDepartureAndJourneyArrival() {
        val trip = journey(
            id = "times",
            legs = listOf(
                walkLeg(540, 550),
                busLeg("43", depart = 560, arrive = 590),
                walkLeg(590, 598, 150)
            ),
            start = 540,
            usesAuto = false
        )
        val option = BusOptions.from(listOf(trip)).single()
        assertEquals(560, option.departMinutes)
        assertEquals(598, option.arriveMinutes)
    }

    @Test
    fun rankedJourneys_canShareBusSequence_butBusOptionsCollapseForDisplay() {
        val origin = dataset.placesById.getValue("place_railway_station")
        val dest = dataset.placesById.getValue("place_prozone_mall")
        val request = JourneyRequest(
            originPlaceId = origin.id,
            destinationPlaceId = dest.id,
            timeMinutesOfDay = 9 * 60,
            allowedModes = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW)
        )
        val plan = planner.plan(request)
        val busJourneys = plan.journeys.filter { j -> j.legs.any { it is JourneyLeg.BusLeg } }
        val busSequences = busJourneys.map { j -> j.legs.filterIsInstance<JourneyLeg.BusLeg>().map { it.routeNumber } }
        val options = BusOptions.from(plan.journeys)
        val sequences = options.map { it.routeNumbers }
        assertEquals(sequences.size, sequences.distinct().size)
        assertTrue(
            "BusOptions should not list more rows than distinct bus sequences among ranked journeys",
            options.size <= busSequences.distinct().size
        )
        if (busJourneys.size > 1) {
            assertTrue(
                "Multiple ranked bus journeys (${busJourneys.size}) should collapse to fewer or equal display options (${options.size})",
                options.size <= busJourneys.size
            )
        }
        options.forEach { opt ->
            assertNotNull(plan.journeys.find { it.id == opt.journeyId })
        }
    }

    @Test
    fun bundledCorridors_haveReachableDeparturesAndUniqueBusSequences() {
        val corridors = listOf(
            Triple("place_railway_station", "place_prozone_mall", 9 * 60),
            Triple("place_railway_station", "place_prozone_mall", 21 * 60 + 30),
            Triple("place_railway_station", "place_airport", 9 * 60),
            Triple("place_railway_station", "place_airport", 23 * 60 + 15),
            Triple("place_cbs", "place_prozone_mall", 10 * 60),
            Triple("place_cidco", "place_railway_station", 18 * 60)
        )
        corridors.forEach { (originId, destId, minutes) ->
            val plan = planner.plan(
                JourneyRequest(
                    originPlaceId = originId,
                    destinationPlaceId = destId,
                    timeMinutesOfDay = minutes,
                    allowedModes = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW)
                )
            )
            val options = BusOptions.from(plan.journeys)
            val sequences = options.map { it.routeNumbers }
            assertEquals(
                "Duplicate bus sequence for $originId -> $destId @ $minutes",
                sequences.size,
                sequences.distinct().size
            )
            options.forEach { opt ->
                val journey = plan.journeys.first { it.id == opt.journeyId }
                val access = journey.legs.takeWhile { it !is JourneyLeg.BusLeg }
                val firstBus = journey.legs.filterIsInstance<JourneyLeg.BusLeg>().first()
                val ready = access.maxOfOrNull { it.arriveMinutes } ?: journey.departMinutes
                assertTrue(
                    "Bus ${opt.routeNumbers} departs ${opt.departMinutes} before rider ready $ready ($originId -> $destId)",
                    opt.departMinutes >= ready
                )
                assertEquals(firstBus.departMinutes, opt.departMinutes)
                assertEquals(journey.arriveMinutes, opt.arriveMinutes)
            }
        }
    }

    @Test
    fun headwayPlanner_neverBoardsAfterLastDeparture_orBeforeRiderReady() {
        val planner = JourneyPlanner(JourneyPlannerTestFixture.dataset())
        val afterLast = planner.plan(
            JourneyRequest("p_rly", "p_cidco", timeMinutesOfDay = 30, allowedModes = setOf(TransitMode.WALK, TransitMode.BUS))
        )
        assertTrue(afterLast.journeys.isEmpty())
        assertTrue(BusOptions.from(afterLast.journeys).isEmpty())

        val ok = planner.plan(
            JourneyRequest("p_rly", "p_cidco", timeMinutesOfDay = 535, allowedModes = setOf(TransitMode.WALK, TransitMode.BUS))
        )
        val options = BusOptions.from(ok.journeys)
        assertEquals(1, options.size)
        options.forEach { opt ->
            val journey = ok.journeys.first { it.id == opt.journeyId }
            val access = journey.legs.takeWhile { it !is JourneyLeg.BusLeg }
            val ready = access.maxOfOrNull { it.arriveMinutes } ?: journey.departMinutes
            assertTrue(opt.departMinutes >= ready)
        }
    }
}

/** Shared small planner dataset (same as [JourneyPlannerTest]). */
internal object JourneyPlannerTestFixture {
    fun dataset(): TransitDataset {
        val stops = listOf(
            Stop("s_rly", "Railway Station", "रेल्वे स्टेशन", listOf("station"), 19.8605, 75.3107, AccessibilityStatus.UNKNOWN, ShelterStatus.YES, "OSM", "2026-12-30"),
            Stop("s_cbs", "CBS", "मध्यवर्ती बस स्थानक", listOf("cbs"), 19.8810, 75.3167, AccessibilityStatus.UNKNOWN, ShelterStatus.YES, "OSM", "2026-12-30"),
            Stop("s_cidco", "CIDCO", "सिडको", listOf("cidco"), 19.8755, 75.3671, AccessibilityStatus.UNKNOWN, ShelterStatus.YES, "OSM", "2026-12-30")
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
            )
        )
        val segments = listOf(SegmentTime("s_rly", "s_cbs", 2800, 9, true, "est"), SegmentTime("s_cbs", "s_cidco", 6200, 18, true, "est"))
        val farePolicy = FarePolicy(
            bands = listOf(FareBand(1, 0.0, 2.0, 5, 5), FareBand(2, 2.01, 8.0, 10, 5)),
            studentConcessionPct = 66.67, pwdConcessionPct = 75.0, escortConcessionPct = 50.0, dailyPassInr = 80,
            autoConfig = AutoFareConfig(25, 1.5, 17, 1.25, 24.0, "Est", "2026-12-30"),
            source = "ASCDCL", verifiedDate = "2022-08-15"
        )
        val places = listOf(
            Place("p_rly", "Railway Station", "रेल्वे स्टेशन", listOf("station"), "hub", 19.8605, 75.3107, listOf("s_rly"), "OSM", "2026-12-30"),
            Place("p_cidco", "CIDCO", "सिडको", listOf("cidco"), "hub", 19.8755, 75.3671, listOf("s_cidco"), "OSM", "2026-12-30")
        )
        return TransitDataset("Test", "चाचणी", "1.0", "2026-12-30", stops, routes, segments, farePolicy, places, "OSM", "7507953828")
    }
}