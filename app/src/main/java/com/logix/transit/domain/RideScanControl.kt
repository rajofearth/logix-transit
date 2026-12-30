package com.logix.transit.domain

enum class ScanForeground { TARGET, OTHER_RIDE, LOGIX, SYSTEM, OTHER }

enum class ScanTickAction { READ, WAIT, USER_LEFT }

/** Timing stays inside the 120-second quote lifetime used by the comparison panel. */
object RideScanTiming {
    const val TICK_MS = 450L
    const val TICKS_PER_APP = 24
    const val APP_COUNT = 3
    const val LAUNCH_SLACK_MS = 3_000L
    const val QUOTE_LIFETIME_MS = 120_000L
    val longestScanMs: Long = APP_COUNT * (TICKS_PER_APP * TICK_MS + LAUNCH_SLACK_MS)
}

object RideScanControl {
    private val ridePackages = setOf("com.ubercab", "com.rapido.passenger", "com.olacabs.customer")

    fun classify(owner: String?, targetPkg: String, logixPkg: String): ScanForeground {
        if (owner.isNullOrBlank()) return ScanForeground.SYSTEM
        if (owner == targetPkg) return ScanForeground.TARGET
        if (owner in ridePackages) return ScanForeground.OTHER_RIDE
        if (owner == logixPkg) return ScanForeground.LOGIX
        if (isSystem(owner)) return ScanForeground.SYSTEM
        return ScanForeground.OTHER
    }

    /**
     * After the target app has been on screen, leaving it stops the scan.
     * A slow launch, leftover previous ride app, or system overlay only waits.
     */
    fun onTick(foreground: ScanForeground, entered: Boolean): ScanTickAction = when {
        foreground == ScanForeground.TARGET -> ScanTickAction.READ
        !entered -> ScanTickAction.WAIT
        foreground == ScanForeground.SYSTEM -> ScanTickAction.WAIT
        else -> ScanTickAction.USER_LEFT
    }

    fun emptyMessage(entered: Boolean, pickupConfirm: Boolean): String = when {
        pickupConfirm -> "Pickup confirmation needed"
        !entered -> "App did not open"
        else -> "No readable quote"
    }

    private fun isSystem(owner: String): Boolean {
        val name = owner.lowercase()
        return name == "android" ||
            name.contains("systemui") ||
            name.contains("permissioncontroller") ||
            name.contains("packageinstaller")
    }
}
