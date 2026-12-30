package com.logix.transit.data

import com.logix.transit.domain.LatLon
import com.logix.transit.domain.Place
import com.logix.transit.domain.Stop
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class PlaceIndex(
    val places: List<Place>,
    val stops: List<Stop>
) {
    private data class IndexedEntry(
        val place: Place,
        val primaryNorm: String,
        val marathiNorm: String,
        val ownTermsNorm: List<String>,
        val stopTermsNorm: List<String>,
        val tokens: Set<String>
    )

    private val byId: Map<String, Place> = places.associateBy { it.id }
    private val stopsById: Map<String, Stop> = stops.associateBy { it.id }

    private val entries: List<IndexedEntry> = places.map { place ->
        val ownRaw = buildList {
            add(place.nameEn)
            add(place.nameMr)
            addAll(place.aliases)
        }
        val stopRaw = place.nearestStopIds
            .mapNotNull { stopsById[it] }
            .flatMap { stop -> listOf(stop.nameEn, stop.nameMr) + stop.aliases }
        val ownNorm = ownRaw.map(::normalize).filter { it.isNotEmpty() }.distinct()
        val stopNorm = stopRaw.map(::normalize).filter { it.isNotEmpty() && it !in ownNorm }.distinct()
        val tokenSet = (ownNorm + stopNorm).flatMap { it.split(' ') }.filter { it.isNotEmpty() }.toSet()
        IndexedEntry(
            place = place,
            primaryNorm = normalize(place.nameEn),
            marathiNorm = normalize(place.nameMr),
            ownTermsNorm = ownNorm,
            stopTermsNorm = stopNorm,
            tokens = tokenSet
        )
    }

    fun findById(id: String?): Place? = id?.let { byId[it] }

    fun search(query: String, limit: Int = 8): List<Place> {
        val normQuery = normalize(query)
        if (normQuery.isEmpty()) return places.take(limit)
        val queryTokens = normQuery.split(' ').filter { it.isNotEmpty() }

        val scored = entries.mapNotNull { entry ->
            val score = scoreEntry(entry, normQuery, queryTokens)
            if (score > 0.0) entry.place to score else null
        }

        return scored
            .sortedWith(compareByDescending<Pair<Place, Double>> { it.second }.thenBy { it.first.nameEn })
            .take(limit)
            .map { it.first }
    }

    fun resolveBest(query: String): List<Place> {
        val normQuery = normalize(query)
        if (normQuery.isEmpty()) return emptyList()
        val queryTokens = normQuery.split(' ').filter { it.isNotEmpty() }

        val scored = entries.mapNotNull { entry ->
            val score = scoreEntry(entry, normQuery, queryTokens)
            if (score >= 40.0) entry.place to score else null
        }.sortedWith(compareByDescending<Pair<Place, Double>> { it.second }.thenBy { it.first.nameEn })

        if (scored.isEmpty()) return emptyList()
        val topScore = scored.first().second
        if (topScore >= 95.0) {
            val exactPeers = scored.filter { it.second >= topScore - 5.0 }.take(3).map { it.first }
            return exactPeers
        }
        return scored.filter { it.second >= topScore * 0.78 }.take(4).map { it.first }
    }

    fun nearestPlace(point: LatLon): Place? {
        if (places.isEmpty()) return null
        return places.minByOrNull { haversineMeters(point, it.point) }
    }

    private fun scoreEntry(entry: IndexedEntry, q: String, qTokens: List<String>): Double {
        if (entry.primaryNorm == q || entry.marathiNorm == q) return 100.0
        if (entry.ownTermsNorm.any { it == q }) return 96.0
        if (entry.primaryNorm.startsWith(q) || entry.marathiNorm.startsWith(q)) return 90.0
        if (entry.ownTermsNorm.any { it.startsWith(q) }) return 84.0
        if (entry.primaryNorm.contains(q) || entry.marathiNorm.contains(q)) return 76.0
        if (entry.ownTermsNorm.any { it.contains(q) }) return 72.0
        if (entry.stopTermsNorm.any { it == q }) return 68.0
        if (entry.stopTermsNorm.any { it.startsWith(q) }) return 64.0
        if (entry.stopTermsNorm.any { it.contains(q) }) return 58.0

        var matchedTokens = 0
        var fuzzySum = 0.0
        for (qt in qTokens) {
            when {
                qt in entry.tokens -> {
                    matchedTokens++
                    fuzzySum += 1.0
                }
                entry.tokens.any { it.startsWith(qt) || (qt.length >= 4 && it.contains(qt)) } -> {
                    matchedTokens++
                    fuzzySum += 0.85
                }
                qt.length >= 4 -> {
                    val bestDist = entry.tokens.minOfOrNull { token ->
                        if (kotlin.math.abs(token.length - qt.length) > 2) Int.MAX_VALUE
                        else levenshtein(qt, token)
                    } ?: Int.MAX_VALUE
                    if (bestDist <= 1 || (qt.length >= 6 && bestDist <= 2)) {
                        matchedTokens++
                        fuzzySum += if (bestDist == 1) 0.72 else 0.58
                    }
                }
            }
        }

        if (matchedTokens == 0) {
            if (q.length >= 4) {
                val dist = minOf(
                    levenshtein(q, entry.primaryNorm),
                    entry.ownTermsNorm.minOfOrNull { levenshtein(q, it) } ?: Int.MAX_VALUE
                )
                val maxAllowed = if (q.length >= 7) 2 else 1
                if (dist <= maxAllowed) return 52.0 - dist * 6.0
            }
            return 0.0
        }

        val coverage = fuzzySum / qTokens.size.toDouble()
        return if (matchedTokens == qTokens.size) {
            54.0 + coverage * 20.0
        } else {
            28.0 + coverage * 26.0
        }
    }

    private fun normalize(input: String): String {
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (ch in input.lowercase(Locale.ROOT)) {
            val isWordChar = ch.isLetterOrDigit() || ch in '\u0900'..'\u097F'
            if (isWordChar) {
                sb.append(ch)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        }
        return sb.toString().trim()
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            val ca = a[i - 1]
            for (j in 1..b.length) {
                val cost = if (ca == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, b.length + 1)
        }
        return prev[b.length]
    }

    private fun haversineMeters(a: LatLon, b: LatLon): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2 * r * asin(min(1.0, sqrt(h)))
    }
}
