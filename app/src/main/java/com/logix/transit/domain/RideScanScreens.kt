package com.logix.transit.domain

/** Visible-text checks for ride screens. Never infers a fare. */
object RideScanScreens {
    private val pickupConfirm = Regex(
        """\bconfirm\s+(?:your\s+)?(?:pick[\s-]*up(?:\s+location)?|location)\b""",
        RegexOption.IGNORE_CASE
    )

    fun isPickupConfirmation(lines: List<String>): Boolean =
        lines.any { pickupConfirm.containsMatchIn(it.replace('\u00a0', ' ')) }
}
