package com.logix.transit.ui

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.logix.transit.MainActivity
import com.logix.transit.domain.Place
import com.logix.transit.domain.RideEndpointMatch
import com.logix.transit.domain.RideQuoteParser
import com.logix.transit.domain.RideScanControl
import com.logix.transit.domain.RideScanScreens
import com.logix.transit.domain.RideScanTiming
import com.logix.transit.domain.ScanTickAction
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
    fun start(origin: Place, destination: Place, marathi: Boolean = false) {
        val service = reader ?: return
        if (snapshot.value.running || origin.point == destination.point) return
        snapshot.value = ScanState(origin, destination, running = true, startedAt = SystemClock.elapsedRealtime())
        service.compare(origin, destination, marathi)
    }
    internal fun active(name: String) = snapshot.update { it.copy(active = name) }
    internal fun add(result: ScanResult) = snapshot.update { it.copy(results = it.results + result) }
    internal fun finish() = snapshot.update { it.copy(active = "", running = false) }
    internal fun clear() { snapshot.value = ScanState() }
    fun cancel() { reader?.stopScan() ?: finish() }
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
    private val cover by lazy { RideScanCover(this) { stopAndReturn() } }
    override fun onServiceConnected() = RideScan.bind(this)
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = stopScan()
    override fun onDestroy() {
        job?.cancel()
        expiry?.cancel()
        job = null
        expiry = null
        cover.hide()
        scope.cancel()
        RideScan.bind(null)
        super.onDestroy()
    }
    internal fun stopScan() {
        job?.cancel()
        job = null
        cover.hide()
        RideScan.finish()
    }

    private fun stopAndReturn() {
        stopScan()
        returnToLogix()
    }

    private fun returnToLogix() = startActivity(Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))

    internal fun compare(a: Place, b: Place, marathi: Boolean) {
        expiry?.cancel()
        expiry = scope.launch {
            delay(RideScanTiming.QUOTE_LIFETIME_MS)
            stopScan()
            RideScan.clear()
        }
        job = scope.launch {
            var switched = false
            var userLeft = false
            try {
                cover.show(marathi)
                for (app in Rider.entries) {
                    ensureActive()
                    RideScan.active(app.label)
                    cover.checking(app.label)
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
                    val result = readListing(app, a, b, firstApp = !switched)
                    switched = true
                    if (result == null) {
                        userLeft = true
                        break
                    }
                    RideScan.add(result)
                }
                if (switched && !userLeft) {
                    returnToLogix()
                    delay(500) // Let Logix draw before the cover lifts.
                }
            } catch (_: SecurityException) {
                RideScan.add(ScanResult(RideScan.state.value.active, emptyList(), false, "Access unavailable"))
            } finally {
                if (job == null || job === coroutineContext[Job]) cover.hide()
                RideScan.finish()
            }
        }
    }

    private suspend fun readListing(app: Rider, a: Place, b: Place, firstApp: Boolean): ScanResult? {
        var entered = false
        var pickupConfirm = false
        var last = emptyList<ScreenFare>()
        val logixPkg = packageName
        repeat(RideScanTiming.TICKS_PER_APP) { tick ->
            delay(RideScanTiming.TICK_MS)
            val root = rootInActiveWindow
            if (RideScanCover.isCover(root)) return@repeat
            val owner = root?.packageName?.toString()
            val action = RideScanControl.onTick(
                RideScanControl.classify(owner, app.pkg, logixPkg), entered, tick, firstApp)
            when (action) {
                ScanTickAction.USER_LEFT -> return null
                ScanTickAction.WAIT -> return@repeat
                ScanTickAction.READ -> Unit
            }
            if (root == null) return@repeat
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
            if (RideScanScreens.isPickupConfirmation(lines)) {
                pickupConfirm = true
                last = emptyList()
                return@repeat
            }
            pickupConfirm = false
            val fares = RideQuoteParser.parse(lines)
            if (tick >= 5 && fares.isNotEmpty() && last == fares) {
                val verified = RideEndpointMatch.verified(lines, a, b)
                return ScanResult(app.label, fares, verified, if (verified) "Route shown" else "Check pickup and drop")
            }
            last = fares
        }
        return ScanResult(app.label, emptyList(), false, RideScanControl.emptyMessage(entered, pickupConfirm))
    }
}
