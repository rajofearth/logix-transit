package com.logix.transit.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.Place

data class BookingPartner(
    val id: String,
    val nameEn: String,
    val nameMr: String,
    val subtitleEn: String,
    val subtitleMr: String,
    val category: String,
    val packageName: String?,
    val webUrl: String,
    val accentHex: Long
)

object BookingHandoffs {

    private val chalo = BookingPartner(
        id = "chalo",
        nameEn = "Chalo",
        nameMr = "चलो (Chalo)",
        subtitleEn = "City bus live tracking & passes",
        subtitleMr = "शहर बस लाइव्ह ट्रॅकिंग व पास",
        category = "BUS",
        packageName = "app.zophop",
        webUrl = "https://chalo.com/cities",
        accentHex = 0xFF0F766E
    )

    private val irctc = BookingPartner(
        id = "irctc",
        nameEn = "IRCTC Rail Connect",
        nameMr = "IRCTC रेल कनेक्ट",
        subtitleEn = "Reserved trains from Chhatrapati Sambhajinagar Stn",
        subtitleMr = "छत्रपती संभाजीनगर स्थानकावरून आरक्षित रेल्वे तिकिटे",
        category = "RAIL",
        packageName = "cris.org.in.prs.ima",
        webUrl = "https://www.irctc.co.in/",
        accentHex = 0xFF1D4ED8
    )

    private val uts = BookingPartner(
        id = "uts",
        nameEn = "UTS Railways",
        nameMr = "UTS रेल्वे तिकीट",
        subtitleEn = "Unreserved local train tickets",
        subtitleMr = "अनारक्षित लोकल रेल्वे तिकिटे",
        category = "RAIL",
        packageName = "org.cris.aikyam",
        webUrl = "https://www.utsonmobile.indianrail.gov.in/",
        accentHex = 0xFF0369A1
    )

    private val msrtc = BookingPartner(
        id = "msrtc",
        nameEn = "MSRTC ST Bus",
        nameMr = "MSRTC एसटी बस",
        subtitleEn = "Maharashtra State intercity buses via CBS/CIDCO",
        subtitleMr = "CBS/सिडको येथून महाराष्ट्र राज्य आंतरशहर एसटी बस",
        category = "INTERCITY",
        packageName = "com.itms_consumer.msrtc.msrtc",
        webUrl = "https://npublic.msrtcors.com/",
        accentHex = 0xFFB91C1C
    )

    private val ola = BookingPartner(
        id = "ola",
        nameEn = "Ola",
        nameMr = "ओला (Ola)",
        subtitleEn = "Book auto-rickshaw or cab ride",
        subtitleMr = "ऑटो-रिक्षा किंवा कॅब बुक करा",
        category = "AUTO",
        packageName = "com.olacabs.customer",
        webUrl = "https://book.olacabs.com/",
        accentHex = 0xFF15803D
    )

    private val uber = BookingPartner(
        id = "uber",
        nameEn = "Uber",
        nameMr = "उबर (Uber)",
        subtitleEn = "Book auto or cab feeder ride",
        subtitleMr = "ऑटो किंवा कॅब फीडर राईड बुक करा",
        category = "AUTO",
        packageName = "com.ubercab",
        webUrl = "https://m.uber.com/",
        accentHex = 0xFF111318
    )

    private val rapido = BookingPartner(
        id = "rapido",
        nameEn = "Rapido Auto",
        nameMr = "रॅपिडो ऑटो (Rapido)",
        subtitleEn = "Book auto-rickshaw feeder",
        subtitleMr = "ऑटो-रिक्षा फीडर बुक करा",
        category = "AUTO",
        packageName = "com.rapido.passenger",
        webUrl = "https://www.rapido.bike/",
        accentHex = 0xFFB45309
    )

    private val gmaps = BookingPartner(
        id = "gmaps",
        nameEn = "Google Maps",
        nameMr = "गुगल मॅप्स (Google Maps)",
        subtitleEn = "Turn-by-turn directions",
        subtitleMr = "टर्म-बाय-टर्न दिशादर्शन",
        category = "MAPS",
        packageName = "com.google.android.apps.maps",
        webUrl = "https://www.google.com/maps/dir/?api=1&travelmode=transit",
        accentHex = 0xFF0B7A43
    )

    fun allPartners(): List<BookingPartner> = listOf(
        chalo,
        irctc,
        uts,
        msrtc,
        ola,
        uber,
        rapido,
        gmaps
    )

    fun forJourney(journey: Journey, origin: Place?, dest: Place?): List<BookingPartner> {
        val partners = mutableListOf<BookingPartner>()

        val hasBusLeg = journey.legs.any { it is JourneyLeg.BusLeg }
        val hasAutoLeg = journey.legs.any { it is JourneyLeg.AutoLeg }

        if (hasBusLeg) {
            partners.add(chalo)
        }

        if (mentionsRailwayStation(origin) || mentionsRailwayStation(dest)) {
            partners.add(irctc)
            partners.add(uts)
        }

        if (mentionsIntercityBusHub(origin) || mentionsIntercityBusHub(dest)) {
            partners.add(msrtc)
        }

        if (hasAutoLeg) {
            partners.add(ola)
            partners.add(uber)
            partners.add(rapido)
        }

        val mapsUrl = if (origin != null && dest != null) {
            "https://www.google.com/maps/dir/?api=1&origin=${origin.lat},${origin.lon}&destination=${dest.lat},${dest.lon}&travelmode=transit"
        } else {
            gmaps.webUrl
        }
        partners.add(gmaps.copy(webUrl = mapsUrl))

        return partners
    }

    fun isInstalled(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun launch(context: Context, partner: BookingPartner): Boolean {
        return try {
            if (partner.id == "gmaps") {
                val mapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse(partner.webUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(mapsIntent)
                return true
            }

            val pkg = partner.packageName
            if (!pkg.isNullOrBlank()) {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    return true
                }
            }

            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(partner.webUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun launchRideDeepLink(
        context: Context,
        packageName: String?,
        deepLinkUri: String?,
        fallbackWebUrl: String?
    ): Boolean {
        val installed = !packageName.isNullOrBlank() && isInstalled(context, packageName)

        if (installed) {
            if (!deepLinkUri.isNullOrBlank()) {
                try {
                    val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLinkUri)).apply {
                        setPackage(packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(deepLinkIntent)
                    return true
                } catch (_: Throwable) {
                    // Fall through to app launch intent
                }
            }

            try {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName!!)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    return true
                }
            } catch (_: Throwable) {
                // Fall through to web fallback
            }
        }

        val webTarget = fallbackWebUrl?.takeIf { it.isNotBlank() }
            ?: deepLinkUri?.takeIf { it.startsWith("https://", ignoreCase = true) }

        if (!webTarget.isNullOrBlank()) {
            try {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webTarget)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
                return true
            } catch (_: Throwable) {
                return false
            }
        }

        return false
    }

    fun openPlayStore(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        try {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(marketIntent)
            return true
        } catch (_: Throwable) {
            // Fall through to Play Store web URL
        }

        return try {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun mentionsRailwayStation(place: Place?): Boolean {
        if (place == null) return false
        val haystacks = listOf(place.id, place.nameEn, place.nameMr) + place.aliases
        return haystacks.any { text ->
            val lower = text.lowercase()
            lower.contains("railway_station") ||
                lower.contains("railway station") ||
                lower.contains("रेल्वे स्टेशन") ||
                lower.contains("रेल्वे स्थानक")
        }
    }

    private fun mentionsIntercityBusHub(place: Place?): Boolean {
        if (place == null) return false
        val haystacks = listOf(place.id, place.nameEn, place.nameMr) + place.aliases
        return haystacks.any { text ->
            val lower = text.lowercase()
            lower.contains("cbs") ||
                lower.contains("cidco") ||
                lower.contains("central bus") ||
                lower.contains("सिडको") ||
                lower.contains("सीबीएस")
        }
    }
}
