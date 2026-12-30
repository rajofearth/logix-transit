package com.logix.transit.domain

/**
 * Hard limits first, then dedup, Pareto front over (time, fare, walk, transfers),
 * then a strict lexicographic sort by the rider's objective. No weighted sums.
 */
object JourneyRanker {
    const val MAX_RESULTS = 4
    const val DEFAULT_HELPLINE = "7507953828"

    fun filterAndRank(candidates: List<Journey>, request: JourneyRequest, dataset: TransitDataset): PlanResult {
        val helpline = dataset.helplineNumber.ifBlank { DEFAULT_HELPLINE }
        if (candidates.isEmpty()) return noJourney(NoJourneyReason.NO_CONNECTED_ROUTE, helpline, "")

        var pool = candidates
        val rejected = LinkedHashMap<NoJourneyReason, Int>()

        fun stage(reason: NoJourneyReason, active: Boolean, keep: (Journey) -> Boolean): PlanResult? {
            if (!active) return null
            val (kept, dropped) = pool.partition(keep)
            if (dropped.isNotEmpty()) rejected[reason] = dropped.size
            if (kept.isEmpty()) return noJourney(reason, helpline, summary(rejected))
            pool = kept
            return null
        }

        stage(NoJourneyReason.NO_VERIFIED_STEP_FREE, request.wheelchairRequired) { j ->
            j.legs.isNotEmpty() && j.legs.all { it.accessibilityStatus == AccessibilityStatus.CONFIRMED }
        }?.let { return it }
        stage(NoJourneyReason.EXCEEDS_BUDGET, request.maxFareInr != null) { j ->
            j.fareCertainty != CertaintyLevel.UNKNOWN && j.fareMaxInr <= request.maxFareInr!!
        }?.let { return it }
        stage(NoJourneyReason.EXCEEDS_WALK_LIMIT, request.maxWalkMeters != null) { j ->
            j.totalWalkMeters <= request.maxWalkMeters!!
        }?.let { return it }
        stage(NoJourneyReason.EXCEEDS_TRANSFERS, request.maxTransfers != null) { j ->
            j.transfers <= request.maxTransfers!!
        }?.let { return it }
        stage(NoJourneyReason.MISSED_DEADLINE, request.timeMode == TimeMode.ARRIVE_BY) { j ->
            j.arriveMinutes <= request.timeMinutesOfDay
        }?.let { return it }

        // Attach source-backed proximity advisories before dedup/Pareto ranking.
        // Default ordering stays objective-led; crowd preference is strictly optional.
        val checkedOn = CrowdContext.today()
        pool = pool.map { CrowdContext.annotate(it, request, dataset, checkedOn) }
        val riskKey: (Journey) -> Double = { if (request.preferLessCrowding) it.crowdRiskScore else 0.0 }
        val arriveBy = request.timeMode == TimeMode.ARRIVE_BY
        // Lower is better. ARRIVE_BY: latest departure that still meets the deadline wins.
        val timeKey: (Journey) -> Int = if (arriveBy) { j -> -j.departMinutes } else { j -> j.arriveMinutes }

        val deduped = pool.groupBy { signature(it) }.values.map { group ->
            group.minWith(compareBy<Journey>(riskKey).thenBy(timeKey).thenBy { it.fareMaxInr }.thenBy { it.totalWalkMeters }.thenBy { it.totalDurationMinutes })
        }

        val front = deduped.filter { a -> deduped.none { b -> b !== a && dominates(b, a, timeKey, riskKey) } }

        val comparator: Comparator<Journey> = when (request.objective) {
            RouteObjective.FASTEST -> compareBy<Journey>(timeKey)
                .thenBy { it.totalDurationMinutes }.thenBy { it.transfers }
                .thenBy { it.totalWalkMeters }.thenBy { it.fareMaxInr }
            RouteObjective.CHEAPEST -> compareBy<Journey> { it.fareMaxInr }
                .thenBy(timeKey).thenBy { it.transfers }.thenBy { it.totalWalkMeters }
            RouteObjective.LEAST_WALKING -> compareBy<Journey> { it.totalWalkMeters }
                .thenBy(timeKey).thenBy { it.fareMaxInr }.thenBy { it.transfers }
        }.thenBy { it.id }

        val sorted = front.sortedWith(compareBy<Journey>(riskKey).then(comparator))
        // Top options by objective, but always keep the fastest / cheapest / least-walking trade-offs visible.
        val picked = LinkedHashSet<Journey>()
        picked += sorted.first()
        picked += sorted.minWith(compareBy<Journey>(timeKey).thenBy { it.totalDurationMinutes })
        picked += sorted.minWith(compareBy<Journey> { it.fareMaxInr }.thenBy(timeKey))
        picked += sorted.minWith(compareBy<Journey> { it.totalWalkMeters }.thenBy(timeKey))
        for (j in sorted) if (picked.size < MAX_RESULTS) picked += j
        val ranked = sorted.filter { it in picked }
        return PlanResult(journeys = badge(ranked, request.objective, timeKey), rejectedSummary = summary(rejected))
    }

    fun signature(j: Journey): String = j.legs.joinToString(">") { leg ->
        when (leg) {
            is JourneyLeg.BusLeg -> "B:${leg.routeId}"
            is JourneyLeg.WalkLeg -> "W"
            is JourneyLeg.AutoLeg -> "A"
        }
    }

    private fun dominates(a: Journey, b: Journey, timeKey: (Journey) -> Int, riskKey: (Journey) -> Double): Boolean {
        val ta = timeKey(a)
        val tb = timeKey(b)
        val noWorse = ta <= tb && a.fareMaxInr <= b.fareMaxInr &&
            a.totalWalkMeters <= b.totalWalkMeters && a.transfers <= b.transfers && riskKey(a) <= riskKey(b)
        val better = ta < tb || a.fareMaxInr < b.fareMaxInr ||
            a.totalWalkMeters < b.totalWalkMeters || a.transfers < b.transfers || riskKey(a) < riskKey(b)
        return noWorse && better
    }

    private fun badge(ranked: List<Journey>, objective: RouteObjective, timeKey: (Journey) -> Int): List<Journey> {
        if (ranked.isEmpty()) return ranked
        val fastest = ranked.minWith(compareBy<Journey>(timeKey).thenBy { it.totalDurationMinutes })
        val cheapest = ranked.minWith(compareBy<Journey> { it.fareMaxInr }.thenBy(timeKey))
        val leastWalk = ranked.minWith(compareBy<Journey> { it.totalWalkMeters }.thenBy(timeKey))
        val supers = listOf(
            Triple(RouteObjective.FASTEST, fastest, "Fastest" to "सर्वात जलद"),
            Triple(RouteObjective.CHEAPEST, cheapest, "Cheapest" to "सर्वात स्वस्त"),
            Triple(RouteObjective.LEAST_WALKING, leastWalk, "Least walking" to "सर्वात कमी चालणे")
        ).sortedBy { if (it.first == objective) 0 else 1 }
        val used = HashSet<String>()
        return ranked.map { j ->
            val sup = supers.firstOrNull { it.second === j && it.third.first !in used }
            val (en, mr) = if (sup != null) {
                used += sup.third.first
                sup.third
            } else {
                describe(j)
            }
            j.copy(badgeLabelEn = en, badgeLabelMr = mr)
        }
    }

    private fun describe(j: Journey): Pair<String, String> {
        val buses = j.legs.count { it is JourneyLeg.BusLeg }
        return when {
            buses == 0 && j.usesAutoEstimate -> "Auto estimate" to "रिक्षा अंदाज"
            buses == 0 -> "Walk" to "चालत"
            j.usesAutoEstimate -> "Bus + auto" to "बस + रिक्षा"
            j.transfers == 0 -> "Direct bus" to "थेट बस"
            j.transfers == 1 -> "1 transfer" to "१ बदल"
            else -> "${j.transfers} transfers" to "${toMarathiDigits(j.transfers)} बदल"
        }
    }

    private fun toMarathiDigits(n: Int): String = n.toString().map { c -> if (c.isDigit()) '०' + (c - '0') else c }.joinToString("")

    private fun summary(rejected: Map<NoJourneyReason, Int>): String =
        if (rejected.isEmpty()) "" else "Rejected: " + rejected.entries.joinToString(", ") { "${it.value} ${label(it.key)}" }

    private fun label(r: NoJourneyReason): String = when (r) {
        NoJourneyReason.NO_VERIFIED_STEP_FREE -> "not verified step-free"
        NoJourneyReason.EXCEEDS_BUDGET -> "over budget or unknown fare"
        NoJourneyReason.EXCEEDS_WALK_LIMIT -> "over walk limit"
        NoJourneyReason.EXCEEDS_TRANSFERS -> "too many transfers"
        NoJourneyReason.MISSED_DEADLINE -> "arrive after deadline"
        else -> r.name.lowercase()
    }

    fun noJourney(reason: NoJourneyReason, helpline: String = DEFAULT_HELPLINE, rejectedSummary: String = ""): PlanResult {
        val (en, mr) = guidance(reason, helpline)
        return PlanResult(emptyList(), reason, en, mr, rejectedSummary)
    }

    fun guidance(reason: NoJourneyReason, helpline: String = DEFAULT_HELPLINE): Pair<String, String> = when (reason) {
        NoJourneyReason.NONE -> "" to ""
        NoJourneyReason.SAME_ORIGIN_DESTINATION ->
            "Start and destination are the same place. Pick a different destination." to
                "सुरुवात आणि गंतव्य एकच आहे. वेगळे गंतव्य निवडा."
        NoJourneyReason.MISSING_LOCATION ->
            "Choose both a start and a destination." to
                "सुरुवात आणि गंतव्य दोन्ही निवडा."
        NoJourneyReason.NO_VERIFIED_STEP_FREE ->
            "No verified step-free journey found. Current Chhatrapati Sambhajinagar bus stops and vehicles have unverified ramp status. Verify at the stop or call Smart City Bus helpline $helpline." to
                "पडताळलेला पायरीविरहित प्रवास सापडला नाही. छत्रपती संभाजीनगरमधील सध्याचे बस थांबे आणि बसगाड्यांच्या रॅम्पची स्थिती पडताळलेली नाही. थांब्यावर खात्री करा किंवा स्मार्ट सिटी बस हेल्पलाइन $helpline वर संपर्क करा."
        NoJourneyReason.EXCEEDS_BUDGET ->
            "No journey fits your fare limit. Raise the budget or turn on student concession if eligible." to
                "तुमच्या भाड्याच्या मर्यादेत प्रवास सापडला नाही. बजेट वाढवा किंवा पात्र असल्यास विद्यार्थी सवलत चालू करा."
        NoJourneyReason.EXCEEDS_WALK_LIMIT ->
            "Every option needs more walking than your limit. Allow more walking or add auto-rickshaw." to
                "प्रत्येक पर्यायात तुमच्या मर्यादेपेक्षा जास्त चालावे लागते. चालण्याची मर्यादा वाढवा किंवा रिक्षा पर्याय जोडा."
        NoJourneyReason.EXCEEDS_TRANSFERS ->
            "This trip needs more bus changes than you allowed. Allow more transfers or add auto-rickshaw." to
                "या प्रवासासाठी तुम्ही दिलेल्यापेक्षा जास्त बस बदलाव्या लागतात. जास्त बदल किंवा रिक्षा पर्याय निवडा."
        NoJourneyReason.AFTER_SERVICE_HOURS ->
            "Buses have stopped for the day on this trip. Try an auto-rickshaw or plan for the first morning bus." to
                "या मार्गावरील आजच्या बस सेवा संपल्या आहेत. रिक्षा वापरा किंवा सकाळच्या पहिल्या बसचे नियोजन करा."
        NoJourneyReason.MISSED_DEADLINE ->
            "No option arrives by your chosen time. Pick a later arrival time or leave earlier." to
                "निवडलेल्या वेळेपर्यंत पोहोचणारा पर्याय नाही. नंतरची वेळ निवडा किंवा लवकर निघा."
        NoJourneyReason.NO_CONNECTED_ROUTE ->
            "No bus route connects these places in our data. Try an auto-rickshaw or a nearby landmark." to
                "आमच्या माहितीत या ठिकाणांना जोडणारा बस मार्ग नाही. रिक्षा किंवा जवळचे ठिकाण वापरून पाहा."
        NoJourneyReason.MODES_RESTRICTED ->
            "No journey with the travel modes you selected. Allow bus, walking or auto-rickshaw." to
                "निवडलेल्या प्रवास प्रकारांनी प्रवास सापडला नाही. बस, चालणे किंवा रिक्षा पर्याय चालू करा."
    }
}
