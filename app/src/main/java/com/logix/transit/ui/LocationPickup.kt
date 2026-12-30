package com.logix.transit.ui

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.LatLon
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun rememberLocationPickup(vm: TransitViewModel): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Job?>(null) }
    fun message(en: String, mr: String) {
        val text = if (vm.state.value.request.language == AppLanguage.MR) mr else en
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }
    fun locate() {
        pending?.cancel()
        pending = scope.launch {
            val manager = context.getSystemService(LocationManager::class.java)
            if (manager == null || !LocationManagerCompat.isLocationEnabled(manager)) {
                message("Turn on location or pick a point on the map.", "लोकेशन सुरू करा किंवा नकाशावर ठिकाण निवडा.")
                return@launch
            }
            message("Finding your location…", "तुमचे ठिकाण शोधत आहोत…")
            val fix = currentFix(context, manager)
            if (fix == null) {
                message("Location unavailable. Pick a point on the map.", "ठिकाण सापडले नाही. नकाशावर निवडा.")
                return@launch
            }
            if (fix.accuracy > 100f) {
                message("Approximate pickup. Check the map.", "अंदाजे ठिकाण नकाशावर तपासा.")
            }
            vm.setDeviceLocation(LatLon(fix.latitude, fix.longitude))
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (it.values.any { granted -> granted }) locate()
        else message("Location permission denied. Pick a point on the map.", "परवानगी मिळाली नाही. नकाशावर ठिकाण निवडा.")
    }
    return remember(permission, vm, context) {
        {
            if (context.granted(ACCESS_COARSE_LOCATION) || context.granted(ACCESS_FINE_LOCATION)) locate()
            else permission.launch(arrayOf(ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION))
        }
    }
}

private fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private suspend fun currentFix(context: Context, manager: LocationManager): Location? {
    val precise = context.granted(ACCESS_FINE_LOCATION)
    val providers = buildList {
        if (precise) add(LocationManager.GPS_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        if (android.os.Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
    }
    val fixes = Channel<Location?>(providers.size)
    val signals = mutableListOf<CancellationSignal>()
    var best: Location? = null
    try {
        for (provider in providers) {
            if (!manager.isProviderEnabled(provider)) continue
            val signal = CancellationSignal()
            LocationManagerCompat.getCurrentLocation(
                manager, provider, signal, ContextCompat.getMainExecutor(context)
            ) { fixes.trySend(it) }
            signals.add(signal)
        }
        withTimeoutOrNull(10_000L) {
            repeat(signals.size) {
                val fix = fixes.receive() ?: return@repeat
                if (SystemClock.elapsedRealtimeNanos() - fix.elapsedRealtimeNanos > 30_000_000_000L) return@repeat
                if (fix.accuracy < (best?.accuracy ?: Float.MAX_VALUE)) best = fix
                if (!precise || fix.accuracy <= 100f) return@withTimeoutOrNull
            }
        }
    } catch (_: SecurityException) {
        return null
    } finally {
        signals.forEach { it.cancel() }
        fixes.close()
    }
    return best
}
