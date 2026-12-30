package com.logix.transit.domain

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Deterministic offline journey planner (round-based, RAPTOR style, bounded labels).
 *
 * Bus leg timing contract: BusLeg.departMinutes is the actual bus departure at the board stop,
 * BusLeg.waitMinutes is time spent at the stop before it (incl. 4 min transfer buffer).
 * Journey.departMinutes is when the rider leaves the origin place.
 */
class JourneyPlanner(val dataset: TransitDataset) {
    private val roadRouter = RoadNetworkRouter(dataset.roadGraph)

    companion object {
        const val WALK_ACCESS_MAX_M = 1200
        const val MAX_STOP_WAIT_MIN = 60
        const val WALK_ONLY_MAX_M = 2500
        const val AUTO_FEEDER_MIN_M = 300
        const val AUTO_FEEDER_MAX_M = 2500
        const val AUTO_DIRECT_MIN_M = 400
        const val TRANSFER_RADIUS_M = 400
        const val TRANSFER_BUFFER_MIN = 4
        const val BUS_FALLBACK_KMH = 20.0
        const val SAME_PLACE_M = 75
        const val MIN_WALK_LEG_M = 20
        const val MAX_WALK_LINKS = 10
        const val MAX_AUTO_LINKS = 8
        const val LABELS_PER_STOP = 4
        const val MAX_HUBS = 25
        const val ARRIVE_BY_WINDOW_MIN = 120
        const val ARRIVE_BY_STEP_MIN = 15

        private fun key(a: String, b: String) = "$a|$b"
    }

    private class PolylineProjection(
        val segIndex: Int,
        val t: Double,
        val point: LatLon,
        val distanceMeters: Double
    ) {
        val progress: Double get() = segIndex.toDouble() + t
    }

    private class RouteData(
        val route: TransitRoute,
        val stops: List<Stop>,
        val cumMin: IntArray,
        val cumM: IntArray,
        val stopProjections: List<PolylineProjection>?
    ) {
        val size: Int get() = stops.size
    }

    private class Neighbor(val stop: Stop, val meters: Int)

    private class Link(
        val stop: Stop,
        val mode: TransitMode,
        val meters: Int,
        val minutes: Int,
        val fareMin: Int,
        val fareMax: Int
    )

    private class Departure(val depMinutes: Int, val waitMin: Int, val waitMax: Int, val eta: CertaintyLevel)

    private sealed class Step {
        class Access(val link: Link) : Step()
        class Transfer(val from: Stop, val to: Stop, val meters: Int, val minutes: Int) : Step()
        class Ride(val r: Int, val i: Int, val j: Int, val atStop: Int, val earliest: Int, val dep: Departure) : Step()
    }

    private class Partial(
        val steps: List<Step>,
        val arrive: Int,
        val routesUsed: Set<Int>,
        val lastRoute: Int,
        val accessMode: TransitMode,
        val fare: Int
    )

    private class Ctx(val request: JourneyRequest) {
        var afterService = false
    }

    private val segMap: Map<String, SegmentTime> =
        HashMap<String, SegmentTime>().apply { dataset.segmentTimes.forEach { put(key(it.fromStopId, it.toStopId), it) } }

    private val routeData: List<RouteData> = dataset.routes.mapNotNull { route ->
        val stops = route.orderedStopIds.mapNotNull { dataset.stopsById[it] }
        if (stops.size < 2) return@mapNotNull null
        val cumMin = IntArray(stops.size)
        val cumM = IntArray(stops.size)
        for (k in 1 until stops.size) {
            val (m, mins) = segment(stops[k - 1], stops[k])
            cumM[k] = cumM[k - 1] + m
            cumMin[k] = cumMin[k - 1] + mins
        }
        RouteData(route, stops, cumMin, cumM, matchStopsMonotonically(route.polyline, stops))
    }

    /** stopId -> list of (routeIndex, stopIndexInRoute). */
    private val routesAtStop: Map<String, List<Pair<Int, Int>>> =
        HashMap<String, MutableList<Pair<Int, Int>>>().apply {
            routeData.forEachIndexed { r, rd -> rd.stops.forEachIndexed { i, s -> getOrPut(s.id) { mutableListOf() } += r to i } }
        }

    /** Busiest interchange stops; 2-transfer search only changes buses here. */
    private val hubs: Set<String> = routesAtStop.entries
        .map { it.key to it.value.map { p -> p.first }.distinct().size }
        .filter { it.second >= 2 }
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        .take(MAX_HUBS).map { it.first }.toSet()

    private val neighbors: Map<String, List<Neighbor>> by lazy {
        val served = routesAtStop.keys.mapNotNull { dataset.stopsById[it] }
        val out = HashMap<String, MutableList<Neighbor>>()
        for (x in served.indices) for (y in x + 1 until served.size) {
            val a = served[x]
            val b = served[y]
            if (abs(a.lat - b.lat) > 0.005 || abs(a.lon - b.lon) > 0.005) continue
            val h = GeoMath.haversineMeters(a.point, b.point)
            if (h > TRANSFER_RADIUS_M) continue
            val road = max(1, distance(a.point, b.point, walking = true))
            if (road > TRANSFER_RADIUS_M) continue
            out.getOrPut(a.id) { mutableListOf() } += Neighbor(b, road)
            out.getOrPut(b.id) { mutableListOf() } += Neighbor(a, road)
        }
        out
    }

    private fun segment(a: Stop, b: Stop): Pair<Int, Int> {
        val seg = segMap[key(a.id, b.id)] ?: segMap[key(b.id, a.id)]
        if (seg != null) return seg.distanceMeters to seg.durationMinutes.coerceAtLeast(1)
        val m = GeoMath.estimatedRoadMeters(a.point, b.point)
        return m to ceil(m / (BUS_FALLBACK_KMH * 1000.0 / 60.0)).toInt().coerceAtLeast(1)
    }

    // ------------------------------------------------------------------ public API

    private fun distance(from: LatLon, to: LatLon, walking: Boolean): Int {
        val path = roadRouter.routePath(from, to, forWalking = walking)
        if (path.size <= 2) return GeoMath.estimatedRoadMeters(from, to)
        return path.zipWithNext { a, b -> GeoMath.haversineMeters(a, b) }.sum()
    }

    fun roadDistance(origin: Place, dest: Place): Int = distance(origin.point, dest.point, walking = false)

    fun personalTrip(req: JourneyRequest, option: RideComparisonOption): Journey? {
        if (option.kind != RideOptionKind.OWN_VEHICLE || option.etaMinutes <= 0) return null
        val origin = req.originPlaceId?.let { dataset.placesById[it] } ?: return null
        val dest = req.destinationPlaceId?.let { dataset.placesById[it] } ?: return null
        if (GeoMath.haversineMeters(origin.point, dest.point) < SAME_PLACE_M) return null
        val start = if (req.timeMode == TimeMode.ARRIVE_BY) req.timeMinutesOfDay - option.etaMinutes else req.timeMinutesOfDay
        if (start < 0) return null
        val leg = JourneyLeg.AutoLeg(
            origin.nameEn, origin.nameMr, dest.nameEn, dest.nameMr, origin.point, dest.point,
            distanceMeters = roadDistance(origin, dest), durationMinutes = option.etaMinutes,
            departMinutes = start, arriveMinutes = start + option.etaMinutes,
            estimatedFareMinInr = option.minFareInr, estimatedFareMaxInr = option.maxFareInr,
            pathPoints = roadRouter.routePath(origin.point, dest.point)
        )
        return buildJourney(listOf(leg), start, req).copy(
            id = "own_vehicle", badgeLabelEn = option.titleEn, badgeLabelMr = option.titleMr,
            dataSourcesSummary = if (req.language == AppLanguage.MR) option.noteMr else option.noteEn,
            usesAutoEstimate = false, partySize = req.partySize
        )
    }

    fun plan(request: JourneyRequest): PlanResult {
        val helpline = dataset.helplineNumber.ifBlank { JourneyRanker.DEFAULT_HELPLINE }
        val origin = request.originPlaceId?.let { dataset.placesById[it] }
        val dest = request.destinationPlaceId?.let { dataset.placesById[it] }
        if (origin == null || dest == null) return JourneyRanker.noJourney(NoJourneyReason.MISSING_LOCATION, helpline)
        if (origin.id == dest.id || GeoMath.haversineMeters(origin.point, dest.point) < SAME_PLACE_M) {
            return JourneyRanker.noJourney(NoJourneyReason.SAME_ORIGIN_DESTINATION, helpline)
        }
        val modes = request.allowedModes
        if (modes.isEmpty()) return JourneyRanker.noJourney(NoJourneyReason.MODES_RESTRICTED, helpline)

        val ctx = Ctx(request)
        val candidates = ArrayList<Journey>()
        val t = request.timeMinutesOfDay
        val arriveBy = request.timeMode == TimeMode.ARRIVE_BY
        val road = roadDistance(origin, dest)
        val walkMeters = if (TransitMode.WALK in modes && GeoMath.haversineMeters(origin.point, dest.point) <= WALK_ONLY_MAX_M)
            distance(origin.point, dest.point, walking = true) else Int.MAX_VALUE
        val autoCfg = dataset.farePolicy.autoConfig

        if (walkMeters <= WALK_ONLY_MAX_M) {
            val mins = GeoMath.walkDurationMinutes(walkMeters)
            val start = if (arriveBy) t - mins else t
            val leg = JourneyLeg.WalkLeg(
                origin.nameEn, origin.nameMr, dest.nameEn, dest.nameMr, origin.point, dest.point,
                distanceMeters = walkMeters, durationMinutes = mins, departMinutes = start, arriveMinutes = start + mins,
                pathPoints = roadRouter.routePath(origin.point, dest.point, forWalking = true)
            )
            if (start >= 0) candidates += buildJourney(listOf(leg), start, request)
        }

        if (TransitMode.AUTO_RICKSHAW in modes && road >= AUTO_DIRECT_MIN_M) {
            val mins = GeoMath.autoDurationMinutes(road, autoCfg.avgSpeedKmh)
            val start = if (arriveBy) t - mins else t
            val (fMin, fMax) = GeoMath.estimateAutoFareRange(road, start, autoCfg)
            val leg = JourneyLeg.AutoLeg(
                origin.nameEn, origin.nameMr, dest.nameEn, dest.nameMr, origin.point, dest.point,
                distanceMeters = road, durationMinutes = mins, departMinutes = start, arriveMinutes = start + mins,
                estimatedFareMinInr = fMin, estimatedFareMaxInr = fMax,
                pathPoints = roadRouter.routePath(origin.point, dest.point)
            )
            if (start >= 0) candidates += buildJourney(listOf(leg), start, request)
        }

        var busFound = false
        if (TransitMode.BUS in modes) {
            val walkLimit = min(WALK_ACCESS_MAX_M, request.maxWalkMeters ?: WALK_ACCESS_MAX_M)
            val maxTransfers = request.maxTransfers ?: 2
            var bus = busCandidates(origin, dest, ctx, walkLimit, maxTransfers)
            // Relaxed pass so the ranker can name the honest reason (walk / transfer limit) instead of "no route".
            if (bus.isEmpty() && candidates.isEmpty() && (walkLimit < WALK_ACCESS_MAX_M || maxTransfers < 2)) {
                bus = busCandidates(origin, dest, ctx, WALK_ACCESS_MAX_M, 2)
            }
            busFound = bus.isNotEmpty()
            candidates += bus
        }

        if (candidates.isEmpty()) {
            val reason = when {
                TransitMode.BUS in modes && ctx.afterService -> NoJourneyReason.AFTER_SERVICE_HOURS
                !modes.containsAll(TransitMode.entries) -> NoJourneyReason.MODES_RESTRICTED
                else -> NoJourneyReason.NO_CONNECTED_ROUTE
            }
            return JourneyRanker.noJourney(reason, helpline)
        }

        val result = JourneyRanker.filterAndRank(candidates, request, dataset)
        val noBusShown = result.journeys.none { j -> j.legs.any { it is JourneyLeg.BusLeg } }
        if (TransitMode.BUS in modes && !busFound && ctx.afterService) {
            if (result.journeys.isEmpty() && result.noJourneyReason == NoJourneyReason.NO_CONNECTED_ROUTE) {
                return JourneyRanker.noJourney(NoJourneyReason.AFTER_SERVICE_HOURS, helpline, result.rejectedSummary)
            }
            if (result.journeys.isNotEmpty() && noBusShown && result.guidanceEn.isBlank()) {
                val (en, mr) = JourneyRanker.guidance(NoJourneyReason.AFTER_SERVICE_HOURS, helpline)
                return result.copy(guidanceEn = en, guidanceMr = mr)
            }
        }
        return result
    }

    // ------------------------------------------------------------------ bus search

    private fun busCandidates(origin: Place, dest: Place, ctx: Ctx, walkLimit: Int, maxTransfers: Int): List<Journey> {
        val req = ctx.request
        val oLinks = links(origin, req, walkLimit)
        val dLinks = links(dest, req, walkLimit, toStop = false)
        if (oLinks.isEmpty() || dLinks.isEmpty()) return emptyList()
        val t = req.timeMinutesOfDay
        val starts = if (req.timeMode == TimeMode.ARRIVE_BY) {
            (ARRIVE_BY_WINDOW_MIN downTo 0 step ARRIVE_BY_STEP_MIN).map { t - it }.filter { it >= 0 }
        } else {
            listOf(t)
        }
        val out = ArrayList<Journey>()
        for (s in starts) out += busSearch(origin, dest, oLinks, dLinks, s, ctx, maxTransfers)
        return out
    }

    private fun busSearch(
        origin: Place, dest: Place, oLinks: List<Link>, dLinks: List<Link>,
        start: Int, ctx: Ctx, maxTransfers: Int
    ): List<Journey> {
        val round0 = HashMap<String, MutableList<Partial>>()
        for (l in oLinks) {
            round0.getOrPut(l.stop.id) { mutableListOf() } +=
                Partial(listOf(Step.Access(l)), start + l.minutes, emptySet(), -1, l.mode, l.fareMax)
        }
        val out = ArrayList<Journey>()
        val rideSigs = HashSet<String>()

        val r1 = expand(round0, transfer = false, onlyFrom = null, ctx = ctx)
        complete(r1, dLinks, origin, dest, start, ctx.request, out, rideSigs)
        if (maxTransfers >= 1) {
            val r2 = expand(r1, transfer = true, onlyFrom = null, ctx = ctx)
            complete(r2, dLinks, origin, dest, start, ctx.request, out, rideSigs)
            if (maxTransfers >= 2 && rideSigs.size < 3) {
                val r3 = expand(r2, transfer = true, onlyFrom = hubs, ctx = ctx)
                complete(r3, dLinks, origin, dest, start, ctx.request, out, rideSigs)
            }
        }
        return out
    }

    private fun expand(
        labels: Map<String, List<Partial>>, transfer: Boolean, onlyFrom: Set<String>?, ctx: Ctx
    ): Map<String, List<Partial>> {
        val out = HashMap<String, MutableList<Partial>>()
        val walkAllowed = TransitMode.WALK in ctx.request.allowedModes
        val policy = dataset.farePolicy
        val student = ctx.request.studentConcession
        for ((s1, partials) in labels) {
            if (onlyFrom != null && s1 !in onlyFrom) continue
            val fromStop = dataset.stopsById[s1] ?: continue
            val boards = ArrayList<Neighbor>()
            boards += Neighbor(fromStop, 0)
            if (transfer && walkAllowed) neighbors[s1]?.let { boards.addAll(it) }
            for (nb in boards) {
                val rs = routesAtStop[nb.stop.id] ?: continue
                val walkMin = GeoMath.walkDurationMinutes(nb.meters)
                val buffer = if (transfer) TRANSFER_BUFFER_MIN else 0
                for (p in partials) {
                    if (transfer && p.lastRoute < 0) continue
                    val atStop = p.arrive + walkMin
                    val earliest = atStop + buffer
                    for ((r, i) in rs) {
                        if (r in p.routesUsed) continue
                        val rd = routeData[r]
                        if (i >= rd.size - 1) continue
                        val dep = nextDeparture(rd, i, earliest, ctx) ?: continue
                        var baseSteps: List<Step>? = null
                        for (j in i + 1 until rd.size) {
                            val arr = dep.depMinutes + rd.cumMin[j] - rd.cumMin[i]
                            val fare = p.fare + GeoMath.lookupBusFareInr(rd.cumM[j] - rd.cumM[i], policy, student)
                            val target = rd.stops[j].id
                            val list = out.getOrPut(target) { mutableListOf() }
                            if (!accepts(list, arr, fare, r, p.accessMode)) continue
                            val steps = baseSteps ?: (if (nb.meters > 0) p.steps + Step.Transfer(fromStop, nb.stop, nb.meters, walkMin) else p.steps)
                                .also { baseSteps = it }
                            insert(list, Partial(steps + Step.Ride(r, i, j, atStop, earliest, dep), arr, p.routesUsed + r, r, p.accessMode, fare))
                        }
                    }
                }
            }
        }
        return out
    }

    private fun better(arrA: Int, fareA: Int, b: Partial) = arrA < b.arrive || (arrA == b.arrive && fareA < b.fare)

    private fun accepts(list: List<Partial>, arr: Int, fare: Int, r: Int, mode: TransitMode): Boolean {
        val same = list.firstOrNull { it.lastRoute == r && it.accessMode == mode }
        if (same != null) return better(arr, fare, same)
        if (list.size < LABELS_PER_STOP) return true
        val worst = list.maxWith(compareBy<Partial> { it.arrive }.thenBy { it.fare })
        return better(arr, fare, worst)
    }

    private fun insert(list: MutableList<Partial>, p: Partial) {
        val idx = list.indexOfFirst { it.lastRoute == p.lastRoute && it.accessMode == p.accessMode }
        if (idx >= 0) {
            list[idx] = p
            return
        }
        if (list.size >= LABELS_PER_STOP) {
            val worst = list.maxWith(compareBy<Partial> { it.arrive }.thenBy { it.fare })
            list.remove(worst)
        }
        list += p
    }

    /** Next feasible departure at stop index [i] at or after [earliest]. Null = no more buses (never board after last bus). */
    private fun nextDeparture(rd: RouteData, i: Int, earliest: Int, ctx: Ctx): Departure? {
        val route = rd.route
        val offset = rd.cumMin[i]
        val firstAtStop = route.firstBusMinutes + offset
        val lastAtStop = route.lastBusMinutes + offset
        if (earliest > lastAtStop || firstAtStop - earliest > MAX_STOP_WAIT_MIN) {
            ctx.afterService = true
            return null
        }
        if (route.serviceType == RouteServiceType.TIMETABLE) {
            var best = Int.MAX_VALUE
            for (d in route.terminalDeparturesMinutes) {
                val atStop = d + offset
                if (atStop in max(earliest, firstAtStop)..lastAtStop && atStop < best) best = atStop
            }
            if (best == Int.MAX_VALUE || best - earliest > MAX_STOP_WAIT_MIN) {
                ctx.afterService = true
                return null
            }
            val wait = best - earliest
            return Departure(best, wait, wait, CertaintyLevel.TIMETABLE_WITH_EST_SEGMENTS)
        }
        // Project the terminal's service interval to this stop.
        val headway = route.headwayMinutes.coerceAtLeast(1)
        val elapsed = (earliest - firstAtStop).coerceAtLeast(0)
        val runs = (elapsed + headway - 1) / headway
        val departure = min(firstAtStop + runs * headway, lastAtStop)
        val wait = departure - earliest
        if (wait !in 0..MAX_STOP_WAIT_MIN) return null
        return Departure(departure, max(0, firstAtStop - earliest),
            min(lastAtStop - earliest, max(headway, wait)), CertaintyLevel.HEADWAY_ESTIMATE)
    }

    private fun links(place: Place, req: JourneyRequest, walkLimit: Int, toStop: Boolean = true): List<Link> {
        val autoAllowed = TransitMode.AUTO_RICKSHAW in req.allowedModes
        val cfg = dataset.farePolicy.autoConfig
        val walk = ArrayList<Link>()
        val auto = ArrayList<Link>()
        for (stopId in routesAtStop.keys) {
            val stop = dataset.stopsById[stopId] ?: continue
            if (abs(stop.lat - place.lat) > 0.045 || abs(stop.lon - place.lon) > 0.05) continue
            val from = if (toStop) place.point else stop.point
            val to = if (toStop) stop.point else place.point
            val straight = GeoMath.haversineMeters(from, to)
            if (straight <= walkLimit && (TransitMode.WALK in req.allowedModes || straight < MIN_WALK_LEG_M)) {
                val m = if (straight < MIN_WALK_LEG_M) 0 else distance(from, to, walking = true)
                if (m <= walkLimit) walk += Link(stop, TransitMode.WALK, m, GeoMath.walkDurationMinutes(m), 0, 0)
            }
            if (autoAllowed && straight in MIN_WALK_LEG_M..AUTO_FEEDER_MAX_M) {
                val road = distance(from, to, walking = false)
                if (road !in AUTO_FEEDER_MIN_M..AUTO_FEEDER_MAX_M) continue
                val (fMin, fMax) = GeoMath.estimateAutoFareRange(road, req.timeMinutesOfDay, cfg)
                auto += Link(stop, TransitMode.AUTO_RICKSHAW, road, GeoMath.autoDurationMinutes(road, cfg.avgSpeedKmh), fMin, fMax)
            }
        }
        return walk.sortedWith(compareBy<Link> { it.meters }.thenBy { it.stop.id }).take(MAX_WALK_LINKS) +
            auto.sortedWith(compareBy<Link> { it.meters }.thenBy { it.stop.id }).take(MAX_AUTO_LINKS)
    }

    // ------------------------------------------------------------------ materialise

    private fun complete(
        labels: Map<String, List<Partial>>, dLinks: List<Link>, origin: Place, dest: Place,
        start: Int, req: JourneyRequest, out: MutableList<Journey>, rideSigs: MutableSet<String>
    ) {
        for (eg in dLinks) {
            val ps = labels[eg.stop.id] ?: continue
            for (p in ps) {
                if (p.lastRoute < 0) continue
                val j = materialize(p, eg, origin, dest, start, req)
                out += j
                rideSigs += j.legs.filterIsInstance<JourneyLeg.BusLeg>().joinToString(">") { it.routeId }
            }
        }
    }

    private fun materialize(p: Partial, eg: Link, origin: Place, dest: Place, start: Int, req: JourneyRequest): Journey {
        val legs = ArrayList<JourneyLeg>()
        var cursor = start
        for (s in p.steps) {
            when (s) {
                is Step.Access -> {
                    placeStopLeg(origin, s.link, cursor, toStop = true)?.let { legs += it }
                    cursor += s.link.minutes
                }
                is Step.Transfer -> {
                    legs += JourneyLeg.WalkLeg(
                        s.from.nameEn, s.from.nameMr, s.to.nameEn, s.to.nameMr, s.from.point, s.to.point,
                        distanceMeters = s.meters, durationMinutes = s.minutes,
                        departMinutes = cursor, arriveMinutes = cursor + s.minutes,
                        pathPoints = roadRouter.routePath(s.from.point, s.to.point, forWalking = true),
                        accessibilityStatus = combine(listOf(s.from.wheelchairStatus, s.to.wheelchairStatus))
                    )
                    cursor += s.minutes
                }
                is Step.Ride -> {
                    val leg = busLeg(routeData[s.r], s, req)
                    legs += leg
                    cursor = leg.arriveMinutes
                }
            }
        }
        placeStopLeg(dest, eg, cursor, toStop = false)?.let { legs += it }
        return buildJourney(legs, start, req)
    }

    private fun placeStopLeg(place: Place, link: Link, depart: Int, toStop: Boolean): JourneyLeg? {
        val stop = link.stop
        val fromEn = if (toStop) place.nameEn else stop.nameEn
        val fromMr = if (toStop) place.nameMr else stop.nameMr
        val toEn = if (toStop) stop.nameEn else place.nameEn
        val toMr = if (toStop) stop.nameMr else place.nameMr
        val fromPt = if (toStop) place.point else stop.point
        val toPt = if (toStop) stop.point else place.point
        return when (link.mode) {
            TransitMode.AUTO_RICKSHAW -> JourneyLeg.AutoLeg(
                fromEn, fromMr, toEn, toMr, fromPt, toPt,
                distanceMeters = link.meters, durationMinutes = link.minutes,
                departMinutes = depart, arriveMinutes = depart + link.minutes,
                estimatedFareMinInr = link.fareMin, estimatedFareMaxInr = link.fareMax,
                pathPoints = roadRouter.routePath(fromPt, toPt)
            )
            else -> if (link.meters <= 0) null else JourneyLeg.WalkLeg(
                fromEn, fromMr, toEn, toMr, fromPt, toPt,
                distanceMeters = link.meters, durationMinutes = link.minutes,
                departMinutes = depart, arriveMinutes = depart + link.minutes,
                accessibilityStatus = combine(listOf(stop.wheelchairStatus)),
                pathPoints = roadRouter.routePath(fromPt, toPt, forWalking = true)
            )
        }
    }

    private fun busLeg(rd: RouteData, s: Step.Ride, req: JourneyRequest): JourneyLeg.BusLeg {
        val route = rd.route
        val board = rd.stops[s.i]
        val alight = rd.stops[s.j]
        val inVeh = rd.cumMin[s.j] - rd.cumMin[s.i]
        val dist = rd.cumM[s.j] - rd.cumM[s.i]
        val mids = rd.stops.subList(s.i + 1, s.j)
        val extra = s.earliest - s.atStop
        val wait = s.dep.depMinutes - s.atStop
        val fallbackPoints = rd.stops.subList(s.i, s.j + 1).map { it.point }
        val slicedPath = rd.stopProjections?.let { projs ->
            sliceBetweenProjections(route.polyline, board.point, alight.point, projs[s.i], projs[s.j], fallbackPoints)
        } ?: sliceRoutePolyline(route.polyline, board.point, alight.point, fallbackPoints)
        return JourneyLeg.BusLeg(
            routeId = route.routeId,
            routeNumber = route.routeNumber,
            routeNameEn = route.nameEn,
            routeNameMr = route.nameMr,
            direction = route.direction,
            headsignEn = route.headsignEn,
            headsignMr = route.headsignMr,
            boardStopId = board.id,
            boardStopNameEn = board.nameEn,
            boardStopNameMr = board.nameMr,
            alightStopId = alight.id,
            alightStopNameEn = alight.nameEn,
            alightStopNameMr = alight.nameMr,
            intermediateStopNamesEn = mids.map { it.nameEn },
            intermediateStopNamesMr = mids.map { it.nameMr },
            stopCount = s.j - s.i,
            departMinutes = s.dep.depMinutes,
            arriveMinutes = s.dep.depMinutes + inVeh,
            waitMinutes = wait,
            waitMinMinutes = min(wait, s.dep.waitMin + extra),
            waitMaxMinutes = max(wait, s.dep.waitMax + extra),
            inVehicleMinutes = inVeh,
            distanceMeters = dist,
            fareInr = GeoMath.lookupBusFareInr(dist, dataset.farePolicy, req.studentConcession),
            fareCertainty = CertaintyLevel.OFFICIAL_BAND_ESTIMATE,
            etaCertainty = s.dep.eta,
            accessibilityStatus = combine(listOf(route.vehicleAccessibility, board.wheelchairStatus, alight.wheelchairStatus)),
            source = route.source,
            verifiedDate = route.verifiedDate,
            pathPoints = slicedPath
        )
    }

    private fun projectOntoSegment(p: LatLon, a: LatLon, b: LatLon, segIndex: Int): PolylineProjection {
        val mPerDegLat = 111_195.0
        val mPerDegLon = mPerDegLat * cos(Math.toRadians(p.lat))
        val ax = (a.lon - p.lon) * mPerDegLon
        val ay = (a.lat - p.lat) * mPerDegLat
        val bx = (b.lon - p.lon) * mPerDegLon
        val by = (b.lat - p.lat) * mPerDegLat
        val dx = bx - ax
        val dy = by - ay
        val denom = dx * dx + dy * dy
        val t = if (denom <= 1e-9) 0.0 else (-(ax * dx + ay * dy) / denom).coerceIn(0.0, 1.0)
        val projLat = a.lat + (b.lat - a.lat) * t
        val projLon = a.lon + (b.lon - a.lon) * t
        val dist = hypot(ax + t * dx, ay + t * dy)
        return PolylineProjection(segIndex, t, LatLon(projLat, projLon), dist)
    }

    private fun matchStopsMonotonically(polyline: List<LatLon>, stops: List<Stop>): List<PolylineProjection>? {
        if (polyline.size < 2 || stops.size < 2) return null
        val segCount = polyline.size - 1
        val m = stops.size
        val projs = Array(m) { k ->
            val p = stops[k].point
            Array(segCount) { seg -> projectOntoSegment(p, polyline[seg], polyline[seg + 1], seg) }
        }
        val dp = Array(m) { DoubleArray(segCount) { Double.POSITIVE_INFINITY } }
        val parent = Array(m) { IntArray(segCount) { -1 } }
        for (seg in 0 until segCount) {
            dp[0][seg] = projs[0][seg].distanceMeters
        }
        for (k in 1 until m) {
            var bestPrevCost = Double.POSITIVE_INFINITY
            var bestPrevSeg = -1
            for (seg in 0 until segCount) {
                var bestCost = Double.POSITIVE_INFINITY
                var bestFrom = -1
                if (bestPrevSeg >= 0) {
                    bestCost = bestPrevCost + projs[k][seg].distanceMeters
                    bestFrom = bestPrevSeg
                }
                val samePrev = dp[k - 1][seg]
                if (samePrev.isFinite() && projs[k][seg].t >= projs[k - 1][seg].t - 1e-6) {
                    val cand = samePrev + projs[k][seg].distanceMeters
                    if (cand < bestCost) {
                        bestCost = cand
                        bestFrom = seg
                    }
                }
                dp[k][seg] = bestCost
                parent[k][seg] = bestFrom
                if (dp[k - 1][seg] < bestPrevCost) {
                    bestPrevCost = dp[k - 1][seg]
                    bestPrevSeg = seg
                }
            }
        }
        var endSeg = -1
        var bestTotal = Double.POSITIVE_INFINITY
        for (seg in 0 until segCount) {
            if (dp[m - 1][seg] < bestTotal) {
                bestTotal = dp[m - 1][seg]
                endSeg = seg
            }
        }
        if (endSeg < 0 || !bestTotal.isFinite()) return null
        val chosen = arrayOfNulls<PolylineProjection>(m)
        var cur = endSeg
        for (k in m - 1 downTo 0) {
            if (cur < 0) return null
            chosen[k] = projs[k][cur]
            cur = parent[k][cur]
        }
        return chosen.filterNotNull().takeIf { it.size == m }
    }

    private fun sliceBetweenProjections(
        polyline: List<LatLon>,
        boardPoint: LatLon,
        alightPoint: LatLon,
        startProj: PolylineProjection,
        endProj: PolylineProjection,
        fallbackStops: List<LatLon>
    ): List<LatLon> {
        if (polyline.size < 2) return fallbackStops
        if (endProj.progress <= startProj.progress + 1e-6) return fallbackStops
        if (startProj.distanceMeters > 500.0 || endProj.distanceMeters > 500.0) return fallbackStops

        val sliced = ArrayList<LatLon>(endProj.segIndex - startProj.segIndex + 4)
        fun addDistinct(pt: LatLon) {
            if (sliced.isEmpty() || GeoMath.haversineMeters(sliced.last(), pt) >= 5) {
                sliced += pt
            }
        }

        if (startProj.distanceMeters > 40.0) addDistinct(boardPoint)
        addDistinct(startProj.point)
        for (idx in (startProj.segIndex + 1)..endProj.segIndex) {
            addDistinct(polyline[idx])
        }
        addDistinct(endProj.point)
        if (endProj.distanceMeters > 40.0) addDistinct(alightPoint)

        return if (sliced.size >= 2) sliced else fallbackStops
    }

    internal fun sliceRoutePolyline(
        polyline: List<LatLon>,
        boardPoint: LatLon,
        alightPoint: LatLon,
        fallbackStops: List<LatLon>
    ): List<LatLon> {
        if (polyline.size < 2) return fallbackStops
        val segCount = polyline.size - 1
        val startProjs = Array(segCount) { seg -> projectOntoSegment(boardPoint, polyline[seg], polyline[seg + 1], seg) }
        val endProjs = Array(segCount) { seg -> projectOntoSegment(alightPoint, polyline[seg], polyline[seg + 1], seg) }

        var bestCost = Double.POSITIVE_INFINITY
        var bestStart: PolylineProjection? = null
        var bestEnd: PolylineProjection? = null
        var bestPrefixStart: PolylineProjection? = null

        for (eSeg in 0 until segCount) {
            val eProj = endProjs[eSeg]
            val pref = bestPrefixStart
            if (pref != null) {
                val cost = pref.distanceMeters + eProj.distanceMeters
                if (cost < bestCost) {
                    bestCost = cost
                    bestStart = pref
                    bestEnd = eProj
                }
            }
            val sProj = startProjs[eSeg]
            if (eProj.t > sProj.t + 1e-6) {
                val cost = sProj.distanceMeters + eProj.distanceMeters
                if (cost < bestCost) {
                    bestCost = cost
                    bestStart = sProj
                    bestEnd = eProj
                }
            }
            if (bestPrefixStart == null || sProj.distanceMeters < bestPrefixStart.distanceMeters) {
                bestPrefixStart = sProj
            }
        }

        val chosenStart = bestStart ?: return fallbackStops
        val chosenEnd = bestEnd ?: return fallbackStops
        return sliceBetweenProjections(polyline, boardPoint, alightPoint, chosenStart, chosenEnd, fallbackStops)
    }

    private fun combine(statuses: List<AccessibilityStatus>): AccessibilityStatus = when {
        statuses.any { it == AccessibilityStatus.NOT_ACCESSIBLE } -> AccessibilityStatus.NOT_ACCESSIBLE
        statuses.isNotEmpty() && statuses.all { it == AccessibilityStatus.CONFIRMED } -> AccessibilityStatus.CONFIRMED
        else -> AccessibilityStatus.UNKNOWN
    }

    private fun buildJourney(legs: List<JourneyLeg>, start: Int, req: JourneyRequest): Journey {
        val bus = legs.filterIsInstance<JourneyLeg.BusLeg>()
        val autos = legs.filterIsInstance<JourneyLeg.AutoLeg>()
        val walks = legs.filterIsInstance<JourneyLeg.WalkLeg>()
        val arrive = legs.last().arriveMinutes
        val busFare = bus.sumOf { it.fareInr }
        val fareCert = when {
            autos.isNotEmpty() -> CertaintyLevel.ESTIMATED
            bus.isNotEmpty() -> bus.maxBy { it.fareCertainty.ordinal }.fareCertainty
            else -> CertaintyLevel.VERIFIED
        }
        val etas = bus.map { it.etaCertainty } + if (autos.isNotEmpty() || bus.isEmpty()) listOf(CertaintyLevel.ESTIMATED) else emptyList()
        val etaCert = etas.maxBy { it.ordinal }
        val access = combine(legs.map { it.accessibilityStatus })
        val (noteEn, noteMr) = when (access) {
            AccessibilityStatus.CONFIRMED ->
                "Step-free access verified for every leg." to "प्रत्येक टप्प्यासाठी पायरीविरहित प्रवेश पडताळलेला आहे."
            AccessibilityStatus.NOT_ACCESSIBLE ->
                "Includes a stop or vehicle marked not wheelchair accessible." to "यात व्हीलचेअरसाठी योग्य नसलेला थांबा किंवा वाहन आहे."
            AccessibilityStatus.UNKNOWN ->
                "Ramp and step-free status not verified. Check at the stop." to "रॅम्प व पायरीविरहित स्थिती पडताळलेली नाही. थांब्यावर खात्री करा."
        }
        val sources = LinkedHashSet<String>()
        bus.forEach { if (it.source.isNotBlank()) sources += it.source }
        if (bus.isNotEmpty() && dataset.farePolicy.source.isNotBlank()) sources += "Fares: ${dataset.farePolicy.source}"
        if (walks.isNotEmpty()) sources += "Walking: estimated from local roads where available"
        if (autos.isNotEmpty()) sources += "Auto fare estimate: ${dataset.farePolicy.autoConfig.source}"
        val dates = ArrayList<String>()
        bus.forEach { dates += it.verifiedDate }
        if (bus.isNotEmpty()) dates += dataset.farePolicy.verifiedDate
        if (autos.isNotEmpty()) dates += dataset.farePolicy.autoConfig.verifiedDate
        val oldest = dates.filter { it.isNotBlank() }.minOrNull() ?: dataset.generatedDate
        val sig = legs.joinToString("-") { leg ->
            when (leg) {
                is JourneyLeg.BusLeg -> "${leg.routeId}@${leg.boardStopId}>${leg.alightStopId}#${leg.departMinutes}"
                is JourneyLeg.WalkLeg -> "W${leg.distanceMeters}"
                is JourneyLeg.AutoLeg -> "A${leg.distanceMeters}"
            }
        }
        return Journey(
            id = "j_${start}_${Integer.toHexString(sig.hashCode())}",
            badgeLabelEn = "",
            badgeLabelMr = "",
            legs = legs,
            departMinutes = start,
            arriveMinutes = arrive,
            totalDurationMinutes = arrive - start,
            totalWaitMinutes = bus.sumOf { it.waitMinutes },
            totalWalkMeters = walks.sumOf { it.distanceMeters },
            transfers = (bus.size - 1).coerceAtLeast(0),
            fareMinInr = busFare + autos.sumOf { it.estimatedFareMinInr },
            fareMaxInr = busFare + autos.sumOf { it.estimatedFareMaxInr },
            hasEstimatedFare = autos.isNotEmpty(),
            hasEstimatedEta = etaCert != CertaintyLevel.VERIFIED,
            fareCertainty = fareCert,
            etaCertainty = etaCert,
            accessibilityStatus = access,
            accessibilityNoteEn = noteEn,
            accessibilityNoteMr = noteMr,
            dataSourcesSummary = sources.joinToString("; "),
            oldestVerifiedDate = oldest,
            usesAutoEstimate = autos.isNotEmpty(),
            usesStudentConcession = req.studentConcession && bus.isNotEmpty()
        )
    }
}
