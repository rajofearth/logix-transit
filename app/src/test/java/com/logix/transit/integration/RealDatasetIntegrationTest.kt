package com.logix.transit.integration

import com.logix.transit.data.PlaceIndex
import com.logix.transit.data.TransitRepository
import com.logix.transit.domain.AccessibilityStatus
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.JourneyPlanner
import com.logix.transit.domain.JourneyRequest
import com.logix.transit.domain.LocalQueryParser
import com.logix.transit.domain.NoJourneyReason
import com.logix.transit.domain.Place
import com.logix.transit.domain.RouteObjective
import com.logix.transit.domain.TimeMode
import com.logix.transit.domain.TransitDataset
import com.logix.transit.domain.TransitMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class RealDatasetIntegrationTest {

    companion object {
        private lateinit var dataset: TransitDataset
        private lateinit var placeIndex: PlaceIndex
        private lateinit var planner: JourneyPlanner
        private lateinit var queryParser: LocalQueryParser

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
            placeIndex = PlaceIndex(dataset.places, dataset.stops)
            planner = JourneyPlanner(dataset)
            queryParser = LocalQueryParser(dataset.places)
        }
    }

    private fun resolvePlace(vararg queries: String): Place {
        for (query in queries) {
            val indexed = placeIndex.search(query).firstOrNull()
            if (indexed != null) return indexed

            val direct = dataset.places.firstOrNull { place ->
                place.nameEn.contains(query, ignoreCase = true) ||
                    place.nameMr.contains(query, ignoreCase = true) ||
                    place.id.contains(query, ignoreCase = true) ||
                    place.aliases.any { it.contains(query, ignoreCase = true) }
            }
            if (direct != null) return direct
        }
        error("Unable to resolve place for queries: ${queries.joinToString()}")
    }

    @Test
    fun datasetIntegrity_meetsThresholdsAndHonestAccessibility() {
        assertTrue("Expected >= 20 routes, got ${dataset.routes.size}", dataset.routes.size >= 20)
        assertTrue("Expected >= 30 stops, got ${dataset.stops.size}", dataset.stops.size >= 30)
        assertTrue("Expected >= 25 places, got ${dataset.places.size}", dataset.places.size >= 25)

        dataset.stops.forEach { stop ->
            assertTrue("Stop ${stop.id} must have non-blank EN name", stop.nameEn.isNotBlank())
            assertTrue("Stop ${stop.id} must have non-blank MR name", stop.nameMr.isNotBlank())
            assertTrue(
                "Stop ${stop.id} must not claim unverified CONFIRMED wheelchair access",
                stop.wheelchairStatus != AccessibilityStatus.CONFIRMED
            )
        }
        assertTrue(
            "Dataset should honestly report UNKNOWN wheelchair status for stops",
            dataset.stops.any { it.wheelchairStatus == AccessibilityStatus.UNKNOWN }
        )

        dataset.routes.forEach { route ->
            assertTrue("Route ${route.routeId} must have non-blank EN name", route.nameEn.isNotBlank())
            assertTrue("Route ${route.routeId} must have non-blank MR name", route.nameMr.isNotBlank())
            assertTrue(
                "Route ${route.routeId} must have >= 2 stops",
                route.orderedStopIds.size >= 2
            )
            route.orderedStopIds.forEach { stopId ->
                assertNotNull(
                    "Route ${route.routeId} references missing stop '$stopId'",
                    dataset.stopsById[stopId]
                )
            }
            assertTrue(
                "Route ${route.routeId} must have >= 2 polyline points",
                route.polyline.size >= 2
            )
            assertTrue(
                "Route ${route.routeId} must not claim unverified CONFIRMED vehicle accessibility",
                route.vehicleAccessibility != AccessibilityStatus.CONFIRMED
            )
        }
        assertTrue(
            "Dataset should honestly report UNKNOWN wheelchair status for routes",
            dataset.routes.any { it.vehicleAccessibility == AccessibilityStatus.UNKNOWN }
        )

        dataset.places.forEach { place ->
            assertTrue("Place ${place.id} must have non-blank EN name", place.nameEn.isNotBlank())
            assertTrue("Place ${place.id} must have non-blank MR name", place.nameMr.isNotBlank())
            assertTrue(
                "Place ${place.id} must reference at least one nearest stop",
                place.nearestStopIds.isNotEmpty()
            )
            place.nearestStopIds.forEach { stopId ->
                assertNotNull(
                    "Place ${place.id} references missing nearest stop '$stopId'",
                    dataset.stopsById[stopId]
                )
            }
        }

        dataset.segmentTimes.forEach { segment ->
            assertNotNull(
                "Segment references missing fromStopId '${segment.fromStopId}'",
                dataset.stopsById[segment.fromStopId]
            )
            assertNotNull(
                "Segment references missing toStopId '${segment.toStopId}'",
                dataset.stopsById[segment.toStopId]
            )
            assertTrue(
                "Segment ${segment.fromStopId}->${segment.toStopId} must have positive duration",
                segment.durationMinutes > 0
            )
        }
    }

    @Test
    fun directBusRoute_railwayStationToCidcoAt0900() {
        val origin = resolvePlace("Railway Station", "Aurangabad Railway Station")
        val destination = resolvePlace("CIDCO", "CIDCO Bus Stand")

        val result = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK)
            )
        )

        assertEquals(NoJourneyReason.NONE, result.noJourneyReason)
        assertTrue("Expected at least one journey from Railway Station to CIDCO", result.journeys.isNotEmpty())

        val directBus = result.journeys.firstOrNull { journey ->
            journey.transfers == 0 && journey.legs.count { it is JourneyLeg.BusLeg } == 1
        }
        assertNotNull("Expected a direct (0-transfer) bus journey from Railway Station to CIDCO", directBus)
        assertTrue("Direct bus journey should have positive fare", directBus!!.fareMinInr > 0)
        assertTrue("Direct bus journey should have positive duration", directBus.totalDurationMinutes > 0)
    }

    @Test
    fun transferJourney_walujOrRanjangaonToAirportAt0900() {
        val destination = resolvePlace("Airport", "Chikkalthana Airport", "Aurangabad Airport")
        val originCandidates = listOf(
            listOf("Waluj", "Waluj MIDC"),
            listOf("Ranjangaon", "Ranjangaon Shenpunji")
        ).mapNotNull { queries ->
            runCatching { resolvePlace(*queries.toTypedArray()) }.getOrNull()
        }

        assertTrue("Expected at least Waluj or Ranjangaon in dataset", originCandidates.isNotEmpty())

        val plans = originCandidates.map { origin ->
            origin to planner.plan(
                JourneyRequest(
                    originPlaceId = origin.id,
                    destinationPlaceId = destination.id,
                    originLabel = origin.nameEn,
                    destinationLabel = destination.nameEn,
                    timeMode = TimeMode.DEPART_AT,
                    timeMinutesOfDay = 9 * 60,
                    maxTransfers = 2,
                    allowedModes = setOf(TransitMode.BUS, TransitMode.WALK)
                )
            )
        }

        val transferJourney = plans.flatMap { it.second.journeys }.firstOrNull { journey ->
            journey.transfers >= 1 && journey.legs.count { it is JourneyLeg.BusLeg } >= 2
        }
        assertNotNull(
            "Expected a multi-leg bus transfer journey from Waluj or Ranjangaon to Airport at 09:00",
            transferJourney
        )
        assertTrue("Transfer journey must have positive duration", transferJourney!!.totalDurationMinutes > 0)
    }

    @Test
    fun studentBudgetVsReducedWalkingTradeoff_railwayStationToProzoneMall() {
        val origin = resolvePlace("Railway Station", "Aurangabad Railway Station")
        val destination = resolvePlace("Prozone Mall", "Prozone")

        val studentCheapestPlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                objective = RouteObjective.CHEAPEST,
                studentConcession = true,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW)
            )
        )

        val leastWalkPlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                objective = RouteObjective.LEAST_WALKING,
                studentConcession = false,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW)
            )
        )

        assertTrue("Student budget query should return journeys", studentCheapestPlan.journeys.isNotEmpty())
        assertTrue("Least walking query should return journeys", leastWalkPlan.journeys.isNotEmpty())

        val cheapest = studentCheapestPlan.journeys.first()
        val leastWalk = leastWalkPlan.journeys.first()

        assertTrue(
            "Student cheapest option (${cheapest.fareMinInr} INR) should cost <= least-walking option (${leastWalk.fareMaxInr} INR)",
            cheapest.fareMinInr <= leastWalk.fareMaxInr
        )
        assertTrue(
            "Least-walking option (${leastWalk.totalWalkMeters}m) should walk <= student cheapest option (${cheapest.totalWalkMeters}m)",
            leastWalk.totalWalkMeters <= cheapest.totalWalkMeters
        )

        val parsed = queryParser.parse(
            "Railway Station to Prozone Mall student cheapest",
            JourneyRequest(timeMinutesOfDay = 9 * 60)
        )
        assertNotNull("LocalQueryParser should parse natural-language student query", parsed.request)
        assertTrue("Parsed student query should enable studentConcession", parsed.request!!.studentConcession)
    }

    @Test
    fun tightBudgetRejection_maxFare2InrReturnsExceedsBudget() {
        val origin = resolvePlace("Railway Station", "Aurangabad Railway Station")
        val destination = resolvePlace("Airport", "Chikkalthana Airport", "CIDCO")

        val result = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                maxFareInr = 2,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK)
            )
        )

        assertTrue("No journey should fit a 2 INR budget", result.journeys.isEmpty())
        assertEquals(NoJourneyReason.EXCEEDS_BUDGET, result.noJourneyReason)
    }

    @Test
    fun afterHoursRejection_2345BusAndWalkReturnsEmpty() {
        val origin = resolvePlace("Railway Station", "Aurangabad Railway Station")
        val destination = resolvePlace("Airport", "Chikkalthana Airport", "CIDCO")

        val result = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 23 * 60 + 45,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK)
            )
        )

        assertTrue("Bus+walk at 23:45 should return no journeys", result.journeys.isEmpty())
        assertTrue(
            "Expected non-NONE failure reason for 23:45 after-hours request",
            result.noJourneyReason != NoJourneyReason.NONE
        )
    }

    @Test
    fun tightArriveByDeadlineRejection_0605ReturnsEmpty() {
        val origin = resolvePlace("Railway Station", "Aurangabad Railway Station")
        val destination = resolvePlace("Airport", "Chikkalthana Airport", "CIDCO")

        val result = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.ARRIVE_BY,
                timeMinutesOfDay = 6 * 60 + 5,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK)
            )
        )

        assertTrue("ARRIVE_BY 06:05 should return no feasible bus+walk journeys", result.journeys.isEmpty())
        assertTrue(
            "Expected non-NONE failure reason for tight 06:05 deadline",
            result.noJourneyReason != NoJourneyReason.NONE
        )
    }

    @Test
    fun strictWheelchairCheck_returnsNoVerifiedStepFreeAndHelplineGuidance() {
        val origin = resolvePlace("Railway Station", "Aurangabad Railway Station")
        val destination = resolvePlace("CIDCO", "CIDCO Bus Stand")

        val result = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                wheelchairRequired = true,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW)
            )
        )

        assertTrue("Wheelchair-required query must not fabricate step-free journeys", result.journeys.isEmpty())
        assertEquals(NoJourneyReason.NO_VERIFIED_STEP_FREE, result.noJourneyReason)
        assertTrue(
            "English guidance should include Smart City Bus helpline 7507953828",
            result.guidanceEn.contains("7507953828")
        )
        assertTrue(
            "Marathi guidance should include Smart City Bus helpline 7507953828",
            result.guidanceMr.contains("7507953828")
        )
    }

    @Test
    fun bilingualPlaceIndexSearch_matchesEnglishAndMarathiQueries() {
        val queries = listOf("CBS", "BAMU", "Prozone", "Ghati", "सिडको", "रेल्वे स्टेशन")

        queries.forEach { query ->
            val matches = placeIndex.search(query)
            assertTrue("Expected PlaceIndex to return matches for '$query'", matches.isNotEmpty())
        }
    }
}
