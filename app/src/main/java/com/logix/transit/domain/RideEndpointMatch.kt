package com.logix.transit.domain

/** Route labels must name both endpoints. GPS and map pins never count as a match. */
object RideEndpointMatch {
    fun verified(lines: List<String>, origin: Place, destination: Place): Boolean =
        match(origin, lines, listOf("Pickup:", "Pick-up:", "From:")) &&
            match(destination, lines, listOf("Drop:", "Drop-off:", "Destination:", "To:"))

    private fun match(place: Place, lines: List<String>, labels: List<String>): Boolean {
        if (place.category in setOf("location", "pin")) return false
        return lines.any { line ->
            labels.any { prefix ->
                line.startsWith(prefix, true) &&
                    line.substring(prefix.length).trim().equals(place.nameEn, true)
            }
        }
    }
}
