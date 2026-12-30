package com.logix.transit.domain

import java.text.Normalizer

/**
 * Offline rule-based parser for English, Hindi, Hinglish and Marathi trip queries.
 * Examples: "from railway station to prozone mall under 20 rs", "bamu to airport cheapest student",
 * "cbs se waluj wheelchair", "रेल्वे स्टेशन ते सिडको स्वस्त".
 */
class LocalQueryParser(val places: List<Place>) {

    private class Name(val norm: String, val place: Place)
    private class Span(val start: Int, val end: Int, val places: MutableList<Place>)
    private class TextSpan(val start: Int, val end: Int, val afterOrigin: Boolean = false)

    private val names: List<Name> = places
        .flatMap { p -> (listOf(p.nameEn, p.nameMr) + p.aliases).map { foldIndic(normalize(it)) }.filter { it.length >= 2 }.distinct().map { Name(it, p) } }
        .sortedByDescending { it.norm.length }
    private val nameWords: Set<String> = names.flatMap { it.norm.split(' ') }.toSet()

    fun parse(query: String, baseRequest: JourneyRequest): AiParseResult {
        var text = " " + normalize(query) + " "
        var req = baseRequest

        // ---- flags
        if (has(text, WHEELCHAIR)) req = req.copy(wheelchairRequired = true)
        if (has(text, STUDENT)) req = req.copy(studentConcession = true)
        when {
            has(text, LEAST_WALK) -> req = req.copy(objective = RouteObjective.LEAST_WALKING)
            has(text, CHEAP) -> req = req.copy(objective = RouteObjective.CHEAPEST)
            has(text, FAST) -> req = req.copy(objective = RouteObjective.FASTEST)
        }

        // ---- modes
        when {
            has(text, WALK_ONLY) -> req = req.copy(allowedModes = setOf(TransitMode.WALK))
            has(text, BUS_ONLY) -> req = req.copy(allowedModes = setOf(TransitMode.BUS, TransitMode.WALK))
            has(text, NO_AUTO) -> req = req.copy(allowedModes = req.allowedModes - TransitMode.AUTO_RICKSHAW)
            has(text, AUTO_ONLY) -> req = req.copy(allowedModes = setOf(TransitMode.AUTO_RICKSHAW, TransitMode.WALK))
            has(text, AUTO_ANY) -> req = req.copy(allowedModes = req.allowedModes + TransitMode.AUTO_RICKSHAW)
        }

        // ---- max walk (before budget, so "max 500m" is not read as ₹500)
        WALK_M_RE.find(text)?.let { m ->
            req = req.copy(maxWalkMeters = m.groupValues[1].toDouble().toInt())
            text = blank(text, m.range)
        } ?: run {
            if (has(text, WALK_WORDS)) WALK_KM_RE.find(text)?.let { m ->
                req = req.copy(maxWalkMeters = (m.groupValues[1].toDouble() * 1000).toInt())
                text = blank(text, m.range)
            }
        }

        // ---- budget
        for (re in BUDGET_RES) {
            val m = re.find(text) ?: continue
            val v = m.groupValues[1].toIntOrNull() ?: continue
            req = req.copy(maxFareInr = v)
            text = blank(text, m.range)
            break
        }

        // ---- time
        var timeSet = false
        for (re in ARRIVE_RES) {
            val m = re.find(text) ?: continue
            val mins = toMinutes(m.groupValues[1], m.groupValues[2], m.groupValues[3]) ?: continue
            req = req.copy(timeMode = TimeMode.ARRIVE_BY, timeMinutesOfDay = mins)
            text = blank(text, m.range)
            timeSet = true
            break
        }
        if (!timeSet) for (re in DEPART_RES) {
            val m = re.find(text) ?: continue
            val mins = toMinutes(m.groupValues[1], m.groupValues[2], m.groupValues[3]) ?: continue
            req = req.copy(timeMode = TimeMode.DEPART_AT, timeMinutesOfDay = mins)
            text = blank(text, m.range)
            break
        }

        // ---- places
        text = splitCaseEndings(foldIndic(text))
        val spans = findSpans(text)
        val selfSpans = findSelfLocationSpans(text, spans)
        val seps = findSeparators(text).filter { sep ->
            // "से" also means "by" ("बस से"), so it marks an origin only right after a place.
            !sep.afterOrigin || spans.any { it.end == sep.start } || selfSpans.any { it.end == sep.start }
        }
        val sep = seps.lastOrNull { s ->
            val hasOriginBefore = spans.any { it.end <= s.start } || selfSpans.any { it.end <= s.start }
            val hasDestAfter = spans.any { it.start >= s.end }
            hasOriginBefore && hasDestAfter
        } ?: seps.lastOrNull { s ->
            spans.any { it.start >= s.end }
        } ?: seps.firstOrNull()
        val hasFrom = text.contains(" from ") || text.contains(" ${foldIndic("पासून")} ")
        var originSpan: Span? = null
        var destSpan: Span? = null
        var originIsMyLocation = false
        if (sep != null) {
            val originPlace = spans.lastOrNull { it.end <= sep.start }
            val originSelf = selfSpans.lastOrNull { it.end <= sep.start }
            originIsMyLocation = originSelf != null && (originPlace == null || originSelf.end > originPlace.end)
            if (!originIsMyLocation) originSpan = originPlace
            destSpan = spans.firstOrNull { it.start >= sep.end }
            // Hindi and Marathi often name the destination first: "सिडको जाना है स्टेशन से".
            if (destSpan == null && sep.afterOrigin) {
                destSpan = spans.firstOrNull { it !== originSpan && it.end <= sep.start }
            }
            if (!originIsMyLocation && originSpan == null && destSpan == null && spans.isNotEmpty()) {
                destSpan = spans.first()
            }
        } else when {
            spans.size >= 2 -> { originSpan = spans[0]; destSpan = spans[1] }
            spans.size == 1 && selfSpans.isNotEmpty() -> { originIsMyLocation = true; destSpan = spans[0] }
            spans.size == 1 && hasFrom -> originSpan = spans[0]
            spans.size == 1 -> destSpan = spans[0]
            selfSpans.isNotEmpty() -> originIsMyLocation = true
        }

        val originCands = if (originIsMyLocation) emptyList() else originSpan?.places?.distinctBy { it.id } ?: emptyList()
        val destCands = destSpan?.places?.distinctBy { it.id } ?: emptyList()
        if (originCands.size == 1) {
            val p = originCands[0]
            req = req.copy(originPlaceId = p.id, originLabel = p.displayName(req.language))
        }
        if (destCands.size == 1) {
            val p = destCands[0]
            req = req.copy(destinationPlaceId = p.id, destinationLabel = p.displayName(req.language))
        }

        var promptEn: String? = null
        var promptMr: String? = null
        when {
            originCands.size > 1 -> {
                promptEn = "Which start did you mean: ${originCands.joinToString(" or ") { it.nameEn }}?"
                promptMr = "तुम्हाला कोणती सुरुवात म्हणायची आहे: ${originCands.joinToString(" की ") { it.displayName(AppLanguage.MR) }}?"
            }
            destCands.size > 1 -> {
                promptEn = "Which destination did you mean: ${destCands.joinToString(" or ") { it.nameEn }}?"
                promptMr = "तुम्हाला कोणते गंतव्य म्हणायचे आहे: ${destCands.joinToString(" की ") { it.displayName(AppLanguage.MR) }}?"
            }
            req.destinationPlaceId == null -> {
                promptEn = "Where do you want to go?"
                promptMr = "तुम्हाला कुठे जायचे आहे?"
            }
            req.originPlaceId == null -> {
                promptEn = "Where are you starting from?"
                promptMr = "तुम्ही कुठून निघत आहात?"
            }
            req.originPlaceId == req.destinationPlaceId -> {
                promptEn = "Start and destination look the same. Where do you want to go?"
                promptMr = "सुरुवात आणि गंतव्य एकच दिसते. तुम्हाला कुठे जायचे आहे?"
            }
        }

        return AiParseResult(
            request = req,
            rawTranscript = query,
            originCandidates = originCands,
            destinationCandidates = destCands,
            clarificationPromptEn = promptEn,
            clarificationPromptMr = promptMr,
            usedAi = false,
            modelUsed = null
        )
    }

    /**
     * Fills in places the AI missed. An omitted id would otherwise fall back to the previous trip,
     * so an exact name match in the query wins over a missing or unchanged AI place.
     */
    fun fillMissedPlaces(ai: AiParseResult, query: String, base: JourneyRequest): AiParseResult {
        val local = parse(query, base.copy(destinationPlaceId = null, destinationLabel = ""))
        val named = local.request?.takeIf { local.clarificationPromptEn == null && it.destinationPlaceId != null } ?: return ai
        val request = ai.request ?: return local.copy(usedAi = ai.usedAi, modelUsed = ai.modelUsed)
        var fixed = request
        if (request.destinationPlaceId == base.destinationPlaceId) {
            fixed = fixed.copy(destinationPlaceId = named.destinationPlaceId, destinationLabel = named.destinationLabel)
        }
        if (request.originPlaceId == base.originPlaceId) {
            fixed = fixed.copy(originPlaceId = named.originPlaceId, originLabel = named.originLabel)
        }
        return if (fixed == request) ai else ai.copy(request = fixed)
    }

    private fun findSpans(text: String): List<Span> {
        val spans = ArrayList<Span>()
        for (n in names) {
            val needle = " ${n.norm} "
            var from = 0
            while (true) {
                val idx = text.indexOf(needle, from)
                if (idx < 0) break
                val start = idx + 1
                val end = start + n.norm.length
                val same = spans.firstOrNull { it.start == start && it.end == end }
                if (same != null) {
                    if (same.places.none { it.id == n.place.id }) same.places += n.place
                } else if (spans.none { start < it.end && it.start < end }) {
                    spans += Span(start, end, mutableListOf(n.place))
                }
                from = idx + 1
            }
        }
        return spans.sortedBy { it.start }
    }

    private fun findSelfLocationSpans(text: String, placeSpans: List<Span>): List<TextSpan> {
        val result = ArrayList<TextSpan>()
        for (phrase in MY_LOCATION_PHRASES) {
            val needle = " $phrase "
            var from = 0
            while (true) {
                val idx = text.indexOf(needle, from)
                if (idx < 0) break
                val start = idx + 1
                val end = start + phrase.length
                val overlapsPlace = placeSpans.any { start < it.end && it.start < end }
                val overlapsSelf = result.any { start < it.end && it.start < end }
                if (!overlapsPlace && !overlapsSelf) {
                    result += TextSpan(start, end)
                }
                from = idx + 1
            }
        }
        return result.sortedBy { it.start }
    }

    private fun findSeparators(text: String): List<TextSpan> {
        val result = ArrayList<TextSpan>()
        for (s in SEPARATORS) {
            var from = 0
            while (true) {
                val idx = text.indexOf(s, from)
                if (idx < 0) break
                result += TextSpan(idx, idx + s.length)
                from = idx + 1
            }
        }
        for (s in ORIGIN_MARKERS) {
            var from = 0
            while (true) {
                val idx = text.indexOf(" $s ", from)
                if (idx < 0) break
                result += TextSpan(idx, idx + s.length + 2, afterOrigin = true)
                from = idx + 1
            }
        }
        return result.sortedBy { it.start }
    }

    /** Splits Marathi case endings off place words: "स्टेशनपासून" becomes "स्टेशन पासून". */
    private fun splitCaseEndings(text: String): String = text.split(' ').joinToString(" ") { word ->
        if (word in nameWords) return@joinToString word
        for (ending in CASE_ENDINGS) {
            if (!word.endsWith(ending)) continue
            val stem = word.removeSuffix(ending)
            val name = listOf(stem, stem.removeSuffix("ा")).firstOrNull { it in nameWords } ?: continue
            return@joinToString "$name $ending"
        }
        word
    }

    private fun has(text: String, words: List<String>) = words.any { text.contains(it) }

    private fun blank(text: String, range: IntRange): String =
        text.substring(0, range.first) + " ".repeat(range.last - range.first + 1) + text.substring(range.last + 1)

    private fun toMinutes(h: String, m: String, ampm: String): Int? {
        var hour = h.toIntOrNull() ?: return null
        val min = if (m.isBlank()) 0 else m.toIntOrNull() ?: return null
        if (hour > 23 || min > 59) return null
        when (ampm) {
            "pm" -> if (hour < 12) hour += 12
            "am" -> if (hour == 12) hour = 0
            else -> if (hour in 1..6) hour += 12 // "by 5" in a transit app means 5 PM
        }
        return hour * 60 + min
    }

    companion object {
        private val WHEELCHAIR = listOf(" wheelchair", " wheel chair", " step free", " stepfree", " व्हीलचेअर", " व्हीलचेयर", " व्हील चेयर", " divyang", " दिव्यांग", " ramp ")
        private val STUDENT = listOf(" student", " vidyarthi", " विद्यार्थी", " छात्र", " स्टूडेंट", " college pass")
        private val LEAST_WALK = listOf(
            " less walk", " least walk", " minimum walk", " min walk", " no walk", " kam chal", " kam paidal", " कमी चाल", " कम चल", " कम पैदल",
            " comfortable", " comfort", " comfy", " easy", " aaram", " आरामदायी", " आराम"
        )
        private val CHEAP = listOf(" cheap", " budget", " sasta", " sasti", " saste", " सस्ता", " सस्ती", " सस्ते", " कम पैस", " कमी पैश", " स्वस्त", " low cost", " kam paise")
        private val FAST = listOf(" fast", " quick", " jaldi", " जलद", " लवकर", " जल्दी", " तेज", " shortest", " urgent")
        private val WALK_ONLY = listOf(" walk only ", " only walk ", " on foot ", " paidal ", " सिर्फ पैदल ", " पैदल जाना ")
        private val BUS_ONLY = listOf(" bus only ", " only bus ", " sirf bus ", " फक्त बस ", " सिर्फ बस ", " केवल बस ", " no auto bus only ")
        private val NO_AUTO = listOf(" no auto", " without auto", " auto nako", " auto nahi", " no rickshaw", " रिक्षा नको", " ऑटो नको", " ऑटो नहीं", " रिक्शा नहीं", " बिना ऑटो", " बिना रिक्शा")
        private val AUTO_ONLY = listOf(" by auto ", " auto only ", " only auto ", " auto se jana ", " फक्त रिक्षा ", " ऑटो से ", " रिक्शा से ", " रिक्षाने ", " ऑटोने ")
        private val AUTO_ANY = listOf(" auto ", " rickshaw", " रिक्षा", " रिक्शा", " ऑटो ")
        private val WALK_WORDS = listOf(" walk", " chal", " चाल", " paidal", " पायी", " पैदल")

        private val SEPARATORS = listOf(" to ", " se ", " ते ", " te ", " pasun ", " till ", " towards ")
        private val MY_LOCATION_PHRASES = listOf(
            "my current location",
            "माझ्या ठिकाणापासून",
            "माझ्या ठिकाणाहून",
            "current location",
            "सध्याचे ठिकाण",
            "माझे ठिकाण",
            "my location",
            "from here",
            "येथून",
            "इथून",
            "here",
            "माझ्या लोकेशनपासून",
            "माझ्या लोकेशनवरून",
            "माझे लोकेशन",
            "मेरी लोकेशन",
            "मेरे लोकेशन",
            "मेरी जगह",
            "यहां",
            "इकडून"
        ).map(::foldIndic).sortedByDescending { it.length }

        /** Written after the origin in Hindi and Marathi: "स्टेशन से", "स्टेशन पासून". */
        private val ORIGIN_MARKERS = listOf("से", "पासून", "पासुन", "वरून", "हून", "तून").map(::foldIndic).distinct()
        private val CASE_ENDINGS =
            listOf("पासून", "पर्यंत", "वरून", "हून", "तून", "कडे", "ला", "वर", "त").map(::foldIndic)

        private const val U = "(?:₹|rs|inr|rupees|rupee|rupaye|rupay|रु\\S*)"
        private val WALK_M_RE = Regex("""(\d+(?:\.\d+)?)\s*(?:m|mtr|mtrs|meter|meters|metre|metres|मीटर|मी)(?![a-z\u0900-\u097F])""")
        private val WALK_KM_RE = Regex("""(\d+(?:\.\d+)?)\s*(?:km|kms|kilometer|kilometers|किमी)(?![a-z])""")
        private val BUDGET_RES = listOf(
            Regex("""(?:under|below|max|maximum|within|upto|up to|less than|budget)?\s*$U\s*(\d+)"""),
            Regex("""(\d+)\s*$U"""),
            Regex("""(?:under|below|max|maximum|within|upto|up to|less than|budget)\s+(\d+)(?!\s*:)""")
        )
        private const val T = """(\d{1,2})(?::(\d{2}))?\s*(am|pm)?(?![a-z0-9])"""
        private val ARRIVE_RES = listOf(
            Regex("""(?:arrive|arriving|reach|reaching|pahunch\S*|पोहोच\S*)\s*(?:by|at|before|till)?\s*$T"""),
            Regex("""(?<![a-z])(?:by|before)\s+$T""")
        )
        private val DEPART_RES = listOf(
            Regex("""(?:depart|departing|leave|leaving|start|starting|nikal\S*)\s*(?:at|by)?\s*$T"""),
            Regex("""(?<![a-z])at\s+$T"""),
            Regex("""(?<![0-9])(\d{1,2}):(\d{2})\s*(am|pm)?(?![a-z0-9])""")
        )

        /** Lowercase, Devanagari digits to ASCII, punctuation to spaces (keeps ':' and '₹' and Indic vowel signs). */
        fun normalize(s: String): String {
            val sb = StringBuilder(s.length)
            for (ch in Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)) {
                if (ch == NUKTA) continue
                val c = if (ch in '०'..'९') '0' + (ch - '०') else ch
                val type = Character.getType(c).toByte()
                val keep = c.isLetterOrDigit() || c == ':' || c == '₹' ||
                    type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK || type == Character.ENCLOSING_MARK
                sb.append(if (keep) c else ' ')
            }
            return sb.toString().replace(Regex("\\s+"), " ").trim()
        }

        private const val NUKTA = '\u093C'

        /**
         * Gives Hindi and Marathi spellings of one name the same form, such as रेलवे/रेल्वे,
         * प्रोजोन/प्रोझोन and एमआईटी/एमआयटी. For matching only, never for display.
         */
        fun foldIndic(s: String): String {
            if (s.none { it in '\u0900'..'\u097F' }) return s
            val sb = StringBuilder(s.length)
            for (ch in s.replace("व्ह", "व").replace("आय", "आइ")) {
                when (ch) {
                    '\u0901', '\u0902', '\u094D' -> Unit // nasal marks and virama
                    'ी' -> sb.append('ि')
                    'ू' -> sb.append('ु')
                    'ई' -> sb.append('इ')
                    'ऊ' -> sb.append('उ')
                    'ॉ' -> sb.append('ा')
                    'ऑ' -> sb.append('आ')
                    'ै', 'ॅ' -> sb.append('े')
                    'ऐ', 'ॲ', 'ऍ' -> sb.append('ए')
                    'झ' -> sb.append('ज')
                    'ळ' -> sb.append('ल')
                    'ण' -> sb.append('न')
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }
    }
}
