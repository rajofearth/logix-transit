package com.logix.transit.ui

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.logix.transit.MainActivity
import com.logix.transit.domain.Place
import com.logix.transit.domain.RideQuoteParser
import com.logix.transit.domain.ScreenFare
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ScanResult(val provider: String, val fares: List<ScreenFare>, val verified: Boolean, val message: String)
data class ScanState(
    val origin: Place? = null, val destination: Place? = null, val running: Boolean = false,
    val active: String = "", val results: List<ScanResult> = emptyList(), val startedAt: Long = 0
)

object RideScan {
    private val snapshot = MutableStateFlow(ScanState())
    private val available = MutableStateFlow(false)
    val state = snapshot.asStateFlow()
    val connected = available.asStateFlow()
    private var reader: RideScanService? = null
    internal fun bind(service: RideScanService?) {
        reader = service
        available.value = service != null
        if (service == null) snapshot.value = ScanState()
    }
    fun start(origin: Place, destination: Place) {
        val service = reader ?: return
        if (snapshot.value.running || origin.point == destination.point) return
        snapshot.value = ScanState(origin, destination, running = true, startedAt = SystemClock.elapsedRealtime())
        service.compare(origin, destination)
    }
    internal fun active(name: String) = snapshot.update { it.copy(active = name) }
    internal fun add(result: ScanResult) = snapshot.update { it.copy(results = it.results + result) }
    internal fun finish() = snapshot.update { it.copy(active = "", running = false) }
    internal fun clear() { snapshot.value = ScanState() }
    fun cancel() { reader?.stopScan() }
    fun confirm(provider: String) = snapshot.update { st ->
        if (st.running || SystemClock.elapsedRealtime() - st.startedAt >= 120000) st
        else st.copy(results = st.results.map {
            if (it.provider == provider && it.fares.isNotEmpty()) it.copy(verified = true, message = "Route confirmed") else it
        })
    }
}

private enum class Rider(val label: String, val pkg: String, val provider: TransitProvider) {
    UBER("Uber", "com.ubercab", TransitProvider.UBER),
    RAPIDO("Rapido", "com.rapido.passenger", TransitProvider.RAPIDO),
    OLA("Ola", "com.olacabs.customer", TransitProvider.OLA_AUTO)
}

/** User-triggered, read-only comparison. No taps, screenshots, storage or network requests. */
class RideScanService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    private var expiry: Job? = null
    override fun onServiceConnected() = RideScan.bind(this)
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = stopScan()
    override fun onDestroy() {
        scope.cancel()
        RideScan.bind(null)
        super.onDestroy()
    }
    internal fun stopScan() {
        job?.cancel()
        RideScan.finish()
    }

    internal fun compare(a: Place, b: Place) {
        expiry?.cancel()
        expiry = scope.launch {
            delay(120000)
            stopScan()
            RideScan.clear()
        }
        job = scope.launch {
            var switched = false
            try {
                for (app in Rider.entries) {
                    ensureActive()
                    RideScan.active(app.label)
                    val opened = ExternalRideLauncher.installed(this@RideScanService, app.provider) &&
                        when (app) {
                            Rider.UBER -> ExternalRideLauncher.openUber(this@RideScanService, a, b)
                            Rider.RAPIDO -> ExternalRideLauncher.openRapido(this@RideScanService, a, b)
                            Rider.OLA -> ExternalRideLauncher.openOla(this@RideScanService, a, b)
                        }
                    if (!opened) {
                        RideScan.add(ScanResult(app.label, emptyList(), false, "App unavailable"))
                        continue
                    }
                    switched = true
                    val result = readListing(app, a, b) ?: return@launch
                    RideScan.add(result)
                }
                if (switched) startActivity(Intent(this@RideScanService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))
            } catch (_: SecurityException) {
                RideScan.add(ScanResult(RideScan.state.value.active, emptyList(), false, "Access unavailable"))
            } finally {
                RideScan.finish()
            }
        }
    }

    private suspend fun readListing(app: Rider, a: Place, b: Place): ScanResult? {
        var entered = false
        var last = emptyList<ScreenFare>()
        repeat(20) { tick ->
            delay(450)
            val root = rootInActiveWindow ?: return@repeat
            val owner = root.packageName?.toString()
            if (owner != app.pkg) {
                // Never read another window or take focus back from a user who left.
                if (entered) return null
                if (tick >= 4) {
                    if (Rider.entries.any { it.pkg == owner }) return ScanResult(app.label, emptyList(), false, "App did not open")
                    return null
                }
                return@repeat
            }
            entered = true
            val lines = mutableListOf<String>()
            var remaining = 350
            fun visit(node: AccessibilityNodeInfo, depth: Int) {
                if (--remaining < 0 || depth > 32 || node.isPassword || node.isEditable) return
                if (node.isVisibleToUser && node.packageName?.toString() == app.pkg) {
                    listOf(node.text, node.contentDescription).forEach { value ->
                        if (value != null && value.length in 1..350) lines += value.toString()
                    }
                }
                for (i in 0 until node.childCount.coerceAtMost(100)) {
                    if (remaining <= 0) break
                    node.getChild(i)?.let { visit(it, depth + 1) }
                }
            }
            visit(root, 0)
            val fares = RideQuoteParser.parse(lines)
            if (tick >= 5 && fares.isNotEmpty() && last == fares) {
                val verified = matchesEndpoints(lines, a, b)
                return ScanResult(app.label, fares, verified, if (verified) "Route shown" else "Check pickup and drop")
            }
            last = fares
        }
        return ScanResult(app.label, emptyList(), false, "No readable quote")
    }

    private fun matchesEndpoints(lines: List<String>, a: Place, b: Place): Boolean {
        fun match(place: Place, labels: List<String>): Boolean {
            if (place.category in setOf("location", "pin")) return false
            return lines.any { line ->
                labels.any { prefix -> line.startsWith(prefix, true) &&
                    line.substring(prefix.length).trim().equals(place.nameEn, true) }
            }
        }
        return match(a, listOf("Pickup:", "Pick-up:", "From:")) &&
            match(b, listOf("Drop:", "Drop-off:", "Destination:", "To:"))
    }
}
