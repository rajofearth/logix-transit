package com.logix.transit.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.logix.transit.domain.Place
import java.util.Locale

object ExternalRideLauncher {
    private const val OLA_PACKAGE = "com.olacabs.customer"
    private const val UBER_PACKAGE = "com.ubercab"
    private const val RAPIDO_PACKAGE = "com.rapido.passenger"
    private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

    fun openOla(context: Context, origin: Place?, destination: Place?): Boolean {
        val nativeParams = buildList {
            if (origin != null) {
                add("lat=${origin.lat}")
                add("lng=${origin.lon}")
            }
            if (destination != null) {
                add("drop_lat=${destination.lat}")
                add("drop_lng=${destination.lon}")
            }
            add("landing_page=bk")
        }
        val nativeUri = Uri.parse("olacabs://app/launch?${nativeParams.joinToString("&")}")
        val nativeIntent = Intent(Intent.ACTION_VIEW, nativeUri).apply {
            setPackage(OLA_PACKAGE)
        }
        if (isResolvable(context, nativeIntent) && launchIntent(context, nativeIntent)) {
            return true
        }

        val webParams = buildList {
            if (origin != null) {
                add("lat=${origin.lat}")
                add("lng=${origin.lon}")
            }
            if (destination != null) {
                add("drop_lat=${destination.lat}")
                add("drop_lng=${destination.lon}")
            }
        }
        val webUrl = if (webParams.isEmpty()) {
            "https://book.olacabs.com/"
        } else {
            "https://book.olacabs.com/?${webParams.joinToString("&")}"
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))
        if (launchIntent(context, webIntent)) {
            return true
        }

        showFallbackToast(context, "Unable to open Ola on this device")
        return false
    }

    fun openUber(context: Context, origin: Place?, destination: Place?): Boolean {
        val query = buildUberQuery(origin, destination)
        val nativeUri = Uri.parse("uber://?$query")
        val nativeIntent = Intent(Intent.ACTION_VIEW, nativeUri).apply {
            setPackage(UBER_PACKAGE)
        }
        if (isResolvable(context, nativeIntent) && launchIntent(context, nativeIntent)) {
            return true
        }

        val webUri = Uri.parse("https://m.uber.com/ul/?$query")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri)
        if (launchIntent(context, webIntent)) {
            return true
        }

        showFallbackToast(context, "Unable to open Uber on this device")
        return false
    }

    fun openRapido(context: Context, origin: Place?, destination: Place?): Boolean {
        val dropLabel = destination?.nameEn?.trim().orEmpty()
        val rapidoParams = buildList {
            if (origin != null) {
                add("pickup_lat=${origin.lat}")
                add("pickup_lng=${origin.lon}")
                val pickupName = origin.nameEn.trim()
                if (pickupName.isNotEmpty()) {
                    add("pickup_name=${Uri.encode(pickupName)}")
                }
            }
            if (destination != null) {
                add("drop_lat=${destination.lat}")
                add("drop_lng=${destination.lon}")
                if (dropLabel.isNotEmpty()) {
                    add("drop_name=${Uri.encode(dropLabel)}")
                }
            }
        }

        val nativeUrl = if (rapidoParams.isEmpty()) {
            "rapido://open"
        } else {
            "rapido://open?${rapidoParams.joinToString("&")}"
        }
        val nativeIntent = Intent(Intent.ACTION_VIEW, Uri.parse(nativeUrl)).apply {
            setPackage(RAPIDO_PACKAGE)
        }
        if (isResolvable(context, nativeIntent)) {
            if (dropLabel.isNotEmpty()) {
                copyToClipboard(context, "Drop location", dropLabel)
            }
            if (launchIntent(context, nativeIntent)) {
                return true
            }
        }

        val launchAppIntent = runCatching {
            context.packageManager.getLaunchIntentForPackage(RAPIDO_PACKAGE)
        }.getOrNull()
        if (launchAppIntent != null) {
            if (dropLabel.isNotEmpty()) {
                copyToClipboard(context, "Drop location", dropLabel)
            }
            if (launchIntent(context, launchAppIntent)) {
                return true
            }
        }

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.rapido.bike/"))
        if (launchIntent(context, webIntent)) {
            return true
        }

        showFallbackToast(context, "Unable to open Rapido on this device")
        return false
    }

    fun openFlightsFromIxu(context: Context, destinationLabel: String? = null): Boolean {
        val cleaned = destinationLabel?.trim().orEmpty()
        val lower = cleaned.lowercase(Locale.US)
        val isAirportHint = cleaned.isEmpty() ||
            lower.contains("airport") ||
            lower.contains("ixu") ||
            lower.contains("chikalthana") ||
            lower.contains("sambhajinagar") ||
            lower.contains("aurangabad")

        val url = if (isAirportHint) {
            "https://www.google.com/travel/flights?q=Flights+from+IXU"
        } else {
            "https://www.google.com/travel/flights?q=Flights+from+IXU+to+${Uri.encode(cleaned)}"
        }

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        if (launchIntent(context, webIntent)) {
            return true
        }

        showFallbackToast(context, "Unable to open Google Flights on this device")
        return false
    }

    fun openGoogleMaps(context: Context, origin: Place?, destination: Place?): Boolean {
        val params = buildList {
            add("api=1")
            if (origin != null) {
                add("origin=${origin.lat},${origin.lon}")
            }
            if (destination != null) {
                add("destination=${destination.lat},${destination.lon}")
            }
            add("travelmode=transit")
        }
        val uri = Uri.parse("https://www.google.com/maps/dir/?${params.joinToString("&")}")

        val mapsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(GOOGLE_MAPS_PACKAGE)
        }
        if (isResolvable(context, mapsIntent) && launchIntent(context, mapsIntent)) {
            return true
        }

        val webIntent = Intent(Intent.ACTION_VIEW, uri)
        if (launchIntent(context, webIntent)) {
            return true
        }

        showFallbackToast(context, "Unable to open Google Maps on this device")
        return false
    }

    fun callHelpline(context: Context, phoneNumber: String): Boolean {
        val trimmed = phoneNumber.trim()
        if (trimmed.isEmpty()) {
            showFallbackToast(context, "Helpline number is unavailable")
            return false
        }

        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$trimmed"))
        if (launchIntent(context, dialIntent)) {
            return true
        }

        showFallbackToast(context, "Unable to open phone dialer")
        return false
    }

    private fun buildUberQuery(origin: Place?, destination: Place?): String {
        val params = buildList {
            add("action=setPickup")
            if (origin != null) {
                add("pickup[latitude]=${origin.lat}")
                add("pickup[longitude]=${origin.lon}")
                val pickupName = origin.nameEn.trim()
                if (pickupName.isNotEmpty()) {
                    add("pickup[nickname]=${Uri.encode(pickupName)}")
                }
            }
            if (destination != null) {
                add("dropoff[latitude]=${destination.lat}")
                add("dropoff[longitude]=${destination.lon}")
                val dropoffName = destination.nameEn.trim()
                if (dropoffName.isNotEmpty()) {
                    add("dropoff[nickname]=${Uri.encode(dropoffName)}")
                }
            }
        }
        return params.joinToString("&")
    }

    private fun isResolvable(context: Context, intent: Intent): Boolean {
        return runCatching {
            intent.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)
    }

    private fun launchIntent(context: Context, intent: Intent): Boolean {
        return runCatching {
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun showFallbackToast(context: Context, message: String) {
        runCatching {
            Toast.makeText(context.applicationContext ?: context, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun copyToClipboard(context: Context, label: String, text: String) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }
}
