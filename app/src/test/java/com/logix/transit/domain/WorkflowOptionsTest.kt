package com.logix.transit.domain

import com.logix.transit.data.PlaceIndex
import com.logix.transit.data.TransitRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class WorkflowOptionsTest {

    companion object {
        private lateinit var dataset: TransitDataset
        private lateinit var placeIndex: PlaceIndex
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
            placeIndex = PlaceIndex(dataset.places, dataset.stops)
            planner = JourneyPlanner(dataset)
        }
    }

    private fun requirePlace(placeId: String): Place =
        dataset.placesById[placeId] ?: error("Missing required place '$placeId' in bundled dataset")

    @Test
    fun publishedTimetableUsesDirectionalTerminalWindowsAndExcludesUnmatchedCorridors() {
        val rows = readAssetJson("ascdcl-service.txt").lines().filter { it.isNotBlank() }
        assertEquals(56, rows.size)
        val services = TransitRepository.publishedServices(dataset.routes, rows)
        assertEquals(8, services.size)
        val outbound = services.single { it.routeNumber == "23" && it.orderedStopIds.first() == "stop_railway_station" }
        assertEquals(456, outbound.firstBusMinutes)
        assertEquals(1186, outbound.lastBusMinutes)
        assertEquals(46, outbound.headwayMinutes)
        assertEquals(410, services.single { it.routeNumber == "23" && it != outbound }.firstBusMinutes)
        assertTrue(TransitRepository.publishedServices(dataset.routes, emptyList()).isEmpty())
        val request = JourneyRequest(originPlaceId = "place_railway_station",
            destinationPlaceId = "place_prozone_mall", timeMinutesOfDay = 23 * 60,
            allowedModes = setOf(TransitMode.WALK, TransitMode.BUS))
        val actual = JourneyPlanner(dataset.copy(routes = services)).plan(request)
        assertTrue(actual.journeys.none { j -> j.legs.any { it is JourneyLeg.BusLeg } })
    }

    @Test
    fun railwayStationToProzoneMall_returnsDistinctOptionsAcrossAllThreeSimplifiedFilters() {
        val origin = requirePlace("place_railway_station")
        val destination = requirePlace("place_prozone_mall")
        val allModes = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW)

        val cheapestPlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                objective = RouteObjective.CHEAPEST,
                allowedModes = allModes
            )
        )
        val comfortablePlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                objective = RouteObjective.LEAST_WALKING,
                allowedModes = allModes
            )
        )
        val fastestPlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = destination.id,
                originLabel = origin.nameEn,
                destinationLabel = destination.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                objective = RouteObjective.FASTEST,
                allowedModes = allModes
            )
        )

        val filterPlans = listOf(
            RouteObjective.CHEAPEST to cheapestPlan,
            RouteObjective.LEAST_WALKING to comfortablePlan,
            RouteObjective.FASTEST to fastestPlan
        )

        filterPlans.forEach { (objective, result) ->
            assertEquals("Expected valid plan for $objective", NoJourneyReason.NONE, result.noJourneyReason)
            assertTrue(
                "Expected multiple distinct options for $objective, got ${result.journeys.size}",
                result.journeys.size >= 2
            )
            assertEquals(
                "Journey IDs must be unique for $objective",
                result.journeys.size,
                result.journeys.map { it.id }.distinct().size
            )
            assertEquals(
                "Route/mode signatures must be distinct for $objective",
                result.journeys.size,
                result.journeys.map { JourneyRanker.signature(it) }.distinct().size
            )
            assertTrue(
                "Expected at least one pure-bus option in $objective results",
                result.journeys.any { !it.usesAutoEstimate && it.legs.any { leg -> leg is JourneyLeg.BusLeg } }
            )
            val direct = result.journeys.mapNotNull { it.legs.singleOrNull() as? JourneyLeg.AutoLeg }
                .single()
            assertEquals(origin.point, direct.fromPoint)
            assertEquals(destination.point, direct.toPoint)
            assertTrue(direct.estimatedFareMinInr in 1..direct.estimatedFareMaxInr)
            for (journey in result.journeys) {
                var ready = 9 * 60
                for (leg in journey.legs) {
                    assertTrue("Unreachable departure in $objective", leg.departMinutes >= ready)
                    if (leg is JourneyLeg.BusLeg) assertEquals(leg.departMinutes - ready, leg.waitMinutes)
                    if (leg is JourneyLeg.WalkLeg) assertTrue(leg.distanceMeters <= JourneyPlanner.WALK_ACCESS_MAX_M)
                    ready = leg.arriveMinutes
                }
                assertEquals(journey.arriveMinutes, ready)
            }
        }

        val cheapestTop = cheapestPlan.journeys.first()
        val comfortableTop = comfortablePlan.journeys.first()
        val fastestTop = fastestPlan.journeys.first()

        assertEquals("Cheapest", cheapestTop.badgeLabelEn)
        assertEquals("Least walking", comfortableTop.badgeLabelEn)
        assertEquals("Fastest", fastestTop.badgeLabelEn)
        assertEquals(
            "Each simplified filter should surface a distinct primary badge",
            3,
            setOf(cheapestTop.badgeLabelEn, comfortableTop.badgeLabelEn, fastestTop.badgeLabelEn).size
        )

        assertNotEquals(
            "CHEAPEST and FASTEST should prioritize different journeys",
            cheapestTop.id,
            fastestTop.id
        )
        assertTrue(
            "CHEAPEST top option (${cheapestTop.fareMaxInr} INR) should cost less than FASTEST (${fastestTop.fareMaxInr} INR)",
            cheapestTop.fareMaxInr < fastestTop.fareMaxInr
        )
        assertTrue(
            "FASTEST top option (${fastestTop.totalDurationMinutes} min) should be faster than CHEAPEST (${cheapestTop.totalDurationMinutes} min)",
            fastestTop.totalDurationMinutes < cheapestTop.totalDurationMinutes
        )
        assertTrue(
            "FASTEST top option should arrive earlier than CHEAPEST",
            fastestTop.arriveMinutes < cheapestTop.arriveMinutes
        )
        assertEquals(
            "LEAST_WALKING ('Comfortable') top option must achieve minimum walking meters",
            comfortablePlan.journeys.minOf { it.totalWalkMeters },
            comfortableTop.totalWalkMeters
        )
        assertTrue(
            "LEAST_WALKING ('Comfortable') walking (${comfortableTop.totalWalkMeters}m) must be <= CHEAPEST (${cheapestTop.totalWalkMeters}m)",
            comfortableTop.totalWalkMeters <= cheapestTop.totalWalkMeters
        )

        assertTrue(cheapestTop.legs.any { it is JourneyLeg.BusLeg })
        assertTrue(fastestTop.legs.singleOrNull() is JourneyLeg.AutoLeg)
    }

    @Test
    fun railwayStationToAirport_returnsGroundedBusAndAutoTransferOptions() {
        val origin = requirePlace("place_railway_station")
        val airport = requirePlace("place_airport")

        val ixuMatch = placeIndex.search("IXU").firstOrNull()
        assertNotNull("Expected PlaceIndex to resolve IXU flight code", ixuMatch)
        assertEquals("IXU should resolve to place_airport", airport.id, ixuMatch!!.id)

        val departPlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = airport.id,
                originLabel = origin.nameEn,
                destinationLabel = airport.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                objective = RouteObjective.CHEAPEST,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW)
            )
        )

        assertEquals(NoJourneyReason.NONE, departPlan.noJourneyReason)
        assertTrue(
            "Expected grounded airport transfer options from Railway Station to IXU Airport",
            departPlan.journeys.size >= 2
        )

        val busTransfer = departPlan.journeys.firstOrNull { journey ->
            !journey.usesAutoEstimate && journey.legs.any { it is JourneyLeg.BusLeg }
        }
        assertNotNull("Expected a grounded bus transfer option to Chhatrapati Sambhajinagar Airport", busTransfer)
        assertTrue("Bus airport transfer must have positive fare", busTransfer!!.fareMinInr > 0)
        assertTrue("Bus airport transfer must have positive duration", busTransfer.totalDurationMinutes > 0)
        assertTrue("Bus airport transfer must cite data sources", busTransfer.dataSourcesSummary.isNotBlank())
        assertTrue("Bus airport transfer must report source verification date", busTransfer.oldestVerifiedDate.isNotBlank())
        assertEquals(
            "Direct airport bus should alight at stop_airport",
            "stop_airport",
            busTransfer.legs.filterIsInstance<JourneyLeg.BusLeg>().last().alightStopId
        )

        val directAutoTransfer = departPlan.journeys.firstOrNull { journey ->
            journey.usesAutoEstimate && journey.legs.size == 1 && journey.legs.single() is JourneyLeg.AutoLeg
        }
        assertNotNull("Expected a direct auto estimate transfer option to IXU Airport", directAutoTransfer)
        assertTrue("Auto airport transfer must have positive fare range", directAutoTransfer!!.fareMinInr > 0)
        assertTrue(
            "Auto airport transfer max fare must be >= min fare",
            directAutoTransfer.fareMaxInr >= directAutoTransfer.fareMinInr
        )
        assertTrue(
            "Direct auto (${directAutoTransfer.totalDurationMinutes} min) should be faster than bus (${busTransfer.totalDurationMinutes} min)",
            directAutoTransfer.totalDurationMinutes < busTransfer.totalDurationMinutes
        )
        assertTrue(
            "Bus transfer (${busTransfer.fareMaxInr} INR) should be cheaper than direct auto (${directAutoTransfer.fareMinInr} INR)",
            busTransfer.fareMaxInr < directAutoTransfer.fareMinInr
        )

        // Flight-catching deadline check: arrive at IXU by 11:00
        val deadlineMinutes = 11 * 60
        val arriveByPlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = airport.id,
                originLabel = origin.nameEn,
                destinationLabel = airport.nameEn,
                timeMode = TimeMode.ARRIVE_BY,
                timeMinutesOfDay = deadlineMinutes,
                objective = RouteObjective.FASTEST,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW)
            )
        )
        assertEquals(NoJourneyReason.NONE, arriveByPlan.noJourneyReason)
        assertTrue("Expected feasible ARRIVE_BY airport transfers for 11:00 flight window", arriveByPlan.journeys.isNotEmpty())
        arriveByPlan.journeys.forEach { journey ->
            assertTrue(
                "Airport transfer arriving at ${journey.arriveMinutes} exceeded 11:00 deadline ($deadlineMinutes)",
                journey.arriveMinutes <= deadlineMinutes
            )
        }
        assertTrue(
            "ARRIVE_BY airport options should retain a bus choice",
            arriveByPlan.journeys.any { !it.usesAutoEstimate && it.legs.any { leg -> leg is JourneyLeg.BusLeg } }
        )
        assertTrue(
            "ARRIVE_BY airport options should retain an auto estimate choice",
            arriveByPlan.journeys.any { it.usesAutoEstimate && it.legs.any { leg -> leg is JourneyLeg.AutoLeg } }
        )
    }

    @Test
    fun autoRickshawAndCabEstimateOptions_areCleanlyFlaggedForExternalRideRedirects() {
        val origin = requirePlace("place_railway_station")
        val prozone = requirePlace("place_prozone_mall")
        val airport = requirePlace("place_airport")
        val allModes = setOf(TransitMode.BUS, TransitMode.WALK, TransitMode.AUTO_RICKSHAW)

        val multiModeCorridors = listOf(prozone, airport).map { dest ->
            planner.plan(
                JourneyRequest(
                    originPlaceId = origin.id,
                    destinationPlaceId = dest.id,
                    originLabel = origin.nameEn,
                    destinationLabel = dest.nameEn,
                    timeMode = TimeMode.DEPART_AT,
                    timeMinutesOfDay = 9 * 60,
                    objective = RouteObjective.FASTEST,
                    allowedModes = allModes
                )
            )
        }

        multiModeCorridors.forEach { result ->
            assertEquals(NoJourneyReason.NONE, result.noJourneyReason)
            assertTrue("Expected auto-flagged options in multi-mode corridor results", result.journeys.any { it.usesAutoEstimate })
            assertTrue("Expected non-auto transit options alongside auto estimates", result.journeys.any { !it.usesAutoEstimate })

            result.journeys.forEach { journey ->
                val containsAutoLeg = journey.legs.any { it is JourneyLeg.AutoLeg }
                assertEquals(
                    "usesAutoEstimate must strictly mirror presence of AutoLeg for journey ${journey.id}",
                    containsAutoLeg,
                    journey.usesAutoEstimate
                )
                if (containsAutoLeg) {
                    assertTrue("Auto-flagged option must mark hasEstimatedFare = true", journey.hasEstimatedFare)
                    assertEquals(
                        "Auto-flagged option must report ESTIMATED fare certainty",
                        CertaintyLevel.ESTIMATED,
                        journey.fareCertainty
                    )
                    assertTrue("Auto-flagged option must have positive min fare", journey.fareMinInr > 0)
                    assertTrue("Auto-flagged option must have fareMaxInr >= fareMinInr", journey.fareMaxInr >= journey.fareMinInr)
                    assertTrue(
                        "Auto-flagged option should document auto fare estimate source",
                        journey.dataSourcesSummary.contains("Auto", ignoreCase = true)
                    )
                } else {
                    assertFalse("Pure bus/walk option must not set usesAutoEstimate", journey.usesAutoEstimate)
                    assertFalse("Pure bus/walk option must not mark auto estimated fare", journey.hasEstimatedFare)
                    if (journey.legs.any { it is JourneyLeg.BusLeg }) {
                        assertEquals(
                            "Bus-only option should keep OFFICIAL_BAND_ESTIMATE fare certainty",
                            CertaintyLevel.OFFICIAL_BAND_ESTIMATE,
                            journey.fareCertainty
                        )
                    }
                }
            }
        }

        // Direct auto-only request cleanly flags usesAutoEstimate = true for 1-tap Ola / Rapido / Uber handoff
        val autoOnlyPlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = prozone.id,
                originLabel = origin.nameEn,
                destinationLabel = prozone.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                allowedModes = setOf(TransitMode.AUTO_RICKSHAW)
            )
        )
        assertEquals(NoJourneyReason.NONE, autoOnlyPlan.noJourneyReason)
        assertEquals(1, autoOnlyPlan.journeys.size)
        val autoOnly = autoOnlyPlan.journeys.single()
        assertTrue("Direct auto-only option must set usesAutoEstimate = true", autoOnly.usesAutoEstimate)
        assertTrue("Direct auto-only option must have a single AutoLeg", autoOnly.legs.single() is JourneyLeg.AutoLeg)
        assertTrue("Direct auto-only option must have positive fare estimate", autoOnly.fareMinInr > 0)

        // Bus+walk-only request never sets usesAutoEstimate = true
        val busOnlyPlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = prozone.id,
                originLabel = origin.nameEn,
                destinationLabel = prozone.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 9 * 60,
                allowedModes = setOf(TransitMode.BUS, TransitMode.WALK)
            )
        )
        assertEquals(NoJourneyReason.NONE, busOnlyPlan.noJourneyReason)
        assertTrue("Expected bus-only options for Railway Station -> Prozone Mall", busOnlyPlan.journeys.isNotEmpty())
        assertTrue(
            "No bus+walk-only option may set usesAutoEstimate = true",
            busOnlyPlan.journeys.none { it.usesAutoEstimate }
        )

        // Late-night airport trip (23:45) still surfaces an auto-flagged option for external cab/auto booking
        val lateNightAirportPlan = planner.plan(
            JourneyRequest(
                originPlaceId = origin.id,
                destinationPlaceId = airport.id,
                originLabel = origin.nameEn,
                destinationLabel = airport.nameEn,
                timeMode = TimeMode.DEPART_AT,
                timeMinutesOfDay = 23 * 60 + 45,
                allowedModes = allModes
            )
        )
        assertEquals(NoJourneyReason.NONE, lateNightAirportPlan.noJourneyReason)
        assertEquals(
            "Late-night airport trip should fall back cleanly to direct auto estimate",
            1,
            lateNightAirportPlan.journeys.size
        )
        val lateNightOption = lateNightAirportPlan.journeys.single()
        assertTrue("Late-night fallback must set usesAutoEstimate = true", lateNightOption.usesAutoEstimate)
        assertTrue("Late-night fallback must use an AutoLeg", lateNightOption.legs.single() is JourneyLeg.AutoLeg)
        assertTrue(
            "Late-night fallback should honestly explain bus service hours ended",
            lateNightAirportPlan.guidanceEn.isNotBlank()
        )
    }
}
