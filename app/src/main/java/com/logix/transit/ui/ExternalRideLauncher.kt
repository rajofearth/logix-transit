package com.logix.transit.ui

import android.app.Activity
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
    fun installed(context: Context, provider: TransitProvider): Boolean {
        val pkg = when (provider) {
            TransitProvider.OLA_AUTO -> OLA_PACKAGE
            TransitProvider.UBER -> UBER_PACKAGE
            TransitProvider.RAPIDO -> RAPIDO_PACKAGE
            else -> return false
        }
        return context.packageManager.getLaunchIntentForPackage(pkg) != null
    }

    private fun openRide(context: Context, pkg: String, name: String, origin: Place?, destination: Place?,
                         fresh: Boolean = false, link: (Place, Place) -> Uri): Boolean {
        if (origin == null || destination == null || origin.id == destination.id) {
            showFallbackToast(context, "Choose a pickup and a different destination.")
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW, link(origin, destination)).setPackage(pkg)
        if (fresh) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (isResolvable(context, intent) && launchIntent(context, intent)) return true
        showFallbackToast(context, "No compatible $name app installed.")
        return false
    }

    fun openOla(context: Context, origin: Place?, destination: Place?): Boolean =
        openRide(context, OLA_PACKAGE, "Ola", origin, destination) { a, b ->
            Uri.parse("olacabs://app/launch").buildUpon()
                .appendQueryParameter("lat", a.lat.toString()).appendQueryParameter("lng", a.lon.toString())
                .appendQueryParameter("drop_lat", b.lat.toString()).appendQueryParameter("drop_lng", b.lon.toString())
                .appendQueryParameter("category", "auto").appendQueryParameter("landing_page", "bk")
                .apply {
                    val affiliate = com.logix.transit.BuildConfig.OLA_XAPP_TOKEN
                    if (affiliate.isNotBlank()) appendQueryParameter("utm_source", affiliate)
                }.build()
        }

    fun openUber(context: Context, origin: Place?, destination: Place?): Boolean =
        openRide(context, UBER_PACKAGE, "Uber", origin, destination) { a, b ->
            Uri.parse("uber://?${buildUberQuery(a, b)}")
        }

    // Rapido handles Android geo destinations. It chooses pickup and service in its own UI.
    // It ignores a new destination while an older ride screen is open, so always start it fresh.
    fun openRapido(context: Context, origin: Place?, destination: Place?): Boolean =
        openRide(context, RAPIDO_PACKAGE, "Rapido", origin, destination, fresh = true) { _, b ->
            val coords = "${b.lat},${b.lon}"
            Uri.parse("geo:$coords?q=$coords(${Uri.encode(b.nameEn)})")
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
}
