package com.logix.transit.domain

import java.math.BigDecimal

data class ScreenFare(
    val vehicle: String,
    val priceInr: BigDecimal,
    val pickupMinutes: Int? = null,
    val tripMinutes: Int? = null,
    val arrival: String? = null
)

/** Read only complete, unambiguous ride rows. Never infer a price or duration from another row. */
object RideQuoteParser {
    private val vehicle = Regex(
        """^(?:selected[,. ]+)?((?:Uber\s*|Ola\s+|Rapido\s+)?(?:Auto(?:\s*(?:Lite|Plus|Saver|Premium|Share))?|Bike(?:\s+(?:Lite|Taxi|Plus))?|Moto(?:\s+Saver)?|Go(?:\s*(?:Sedan|Saver))?|Premier|Mini|Prime(?:\s+(?:Sedan|SUV|Plus|Play))?|Sedan|SUV|XL|Cab|Comfort|Green|Electric|Intercity|Rentals|Economy|Black|Express|Share|Lux|X))(?=[\s,.:(•₹]|$)""",
        RegexOption.IGNORE_CASE
    )
    private val price = Regex(
        """(?:₹|Rs\.?|INR)\s*((?:[1-9]\d{0,2},\d{3}|[1-9]\d{0,4})(?:\.\d{1,2})?)(?=$|\s|[•()]|[,.](?!\d)|in\s*\d|(?:not\s*)?selected\b)""",
        RegexOption.IGNORE_CASE
    )
    private val currency = Regex("""₹|\b(?:Rs\.?|INR)""", RegexOption.IGNORE_CASE)
    private val dropoff = Regex(
        """\b(?:estimated\s+)?drop[- ]?off\s*:\s*((?:0?[1-9]|1[0-2]):[0-5]\d\s*[ap]m|(?:[01]?\d|2[0-3]):[0-5]\d)\b""",
        RegexOption.IGNORE_CASE
    )
    private val driverAway = Regex("""\bdriver\s+is\s+(\d{1,3})\s*min(?:ute)?s?\s+away\b""", RegexOption.IGNORE_CASE)
    private val parcel = Regex("""\bparcel\b""", RegexOption.IGNORE_CASE)
    private val reject = Regex(
        """[-–—−/+%]|\b(?:to|from|off|save|offer|promo|discount|coupon|cashback|was|original|deal|starting|up\s+to|per|extra|fee|toll|wallet|balance|tax|surge|less|more|approx|around|only|apply|applied|voucher|free|cash)\b""",
        RegexOption.IGNORE_CASE
    )
    private val time = Regex(
        """\b(pick\s*up|trip|ride|journey)(?:\s+(?:time|duration|eta))?[\s:.]*(?:in\s*)?(\d{1,3})\s*min(?:ute)?s?\b""",
        RegexOption.IGNORE_CASE
    )
    private val nonPriceNumbers = Regex(
        """\b(?:\d{1,2}:\d{2}\s*(?:am|pm)?|\d{1,3}\s*min(?:ute)?s?|\d\s*(?:seats?|passengers?))\b""",
        RegexOption.IGNORE_CASE
    )
    private val metadata = Regex(
        """^(?:\d{1,2}(?::\d{2})?\s*(?:am|pm)|\d{1,3}\s*min(?:ute)?s?\b|(?:pick\s*up|trip|ride|journey|estimated fare|fare|selected|not selected|in|away|seats?|capacity)\b|[1-8]$|[₹•]|Rs\.?|INR|\d{2,5}(?:\.00)?$)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(lines: List<String>): List<ScreenFare> {
        if (RideScanScreens.isPickupConfirmation(lines)) return emptyList()
        val rows = mutableListOf<ScreenFare>()
        var name: String? = null
        val parts = mutableListOf<String>()
        fun flush() {
            name?.let { label -> parseRow(label, parts.joinToString(" "))?.let(rows::add) }
            name = null
            parts.clear()
        }
        for (raw in lines) for (segment in raw.lineSequence()) {
            val line = segment.trim().replace('\u00a0', ' ')
            if (line.isEmpty()) continue
            if (parcel.containsMatchIn(line)) {
                flush()
                continue
            }
            val start = vehicle.find(line)
            if (start != null) {
                flush()
                name = start.groupValues[1]
                parts += line.substring(start.range.last + 1)
            } else if (name != null) {
                when {
                    dropoff.containsMatchIn(line) || driverAway.containsMatchIn(line) -> parts += line
                    reject.containsMatchIn(line) -> { name = null; parts.clear() }
                    parts.size >= 9 || !metadata.containsMatchIn(line) -> flush()
                    else -> parts += line
                }
            }
        }
        flush()
        return rows.groupBy { it.vehicle.lowercase().replace(" ", "") }.values.mapNotNull { it.distinct().singleOrNull() }
    }

    private fun parseRow(name: String, row: String): ScreenFare? {
        if (reject.containsMatchIn(dropoff.replace(row, "")) || currency.findAll(row).count() != 1) return null
        val match = price.findAll(row).singleOrNull() ?: return null
        val amount = match.groupValues[1].replace(",", "").toBigDecimalOrNull() ?: return null
        val remainder = row.replaceRange(match.range, " ")
        if (Regex("""\d{2,}""").containsMatchIn(nonPriceNumbers.replace(remainder, ""))) return null
        val times = time.findAll(remainder).toList()
        val (pickup, trip) = times.partition { it.groupValues[1].startsWith("pick", true) }
        val pickupTimes = pickup.map { it.groupValues[2].toInt() } +
            driverAway.findAll(remainder).map { it.groupValues[1].toInt() }
        val arrival = dropoff.findAll(remainder).singleOrNull()?.groupValues?.get(1)
        return ScreenFare(name, amount, pickupTimes.distinct().singleOrNull(),
            trip.singleOrNull()?.groupValues?.get(2)?.toIntOrNull(), arrival)
    }
}
