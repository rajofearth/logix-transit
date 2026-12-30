package com.logix.transit.data

import android.content.Context
import com.logix.transit.domain.TransitDataset
import kotlinx.serialization.json.Json

object TransitRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Volatile
    private var cachedDataset: TransitDataset? = null

    fun loadFromAssets(context: Context): TransitDataset {
        cachedDataset?.let { return it }
        synchronized(this) {
            cachedDataset?.let { return it }
            val assets = context.assets
            val stopsJson = assets.open("transit/stops.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val routesJson = assets.open("transit/routes.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val journeyTimesJson = assets.open("transit/journey-times.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val faresJson = assets.open("transit/fares.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val placesJson = assets.open("transit/places.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val eventsJson = runCatching {
                assets.open("transit/crowd-events.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrNull()
            val ds = loadFromJsonStrings(
                stopsJson = stopsJson,
                routesJson = routesJson,
                journeyTimesJson = journeyTimesJson,
                faresJson = faresJson,
                placesJson = placesJson,
                eventsJson = eventsJson
            )
            cachedDataset = ds
            return ds
        }
    }

    fun loadFromJsonStrings(
        stopsJson: String,
        routesJson: String,
        journeyTimesJson: String,
        faresJson: String,
        placesJson: String,
        eventsJson: String? = null
    ): TransitDataset {
        val stopsFile = json.decodeFromString<StopsFileDto>(stopsJson)
        val routesFile = json.decodeFromString<RoutesFileDto>(routesJson)
        val timesFile = json.decodeFromString<JourneyTimesFileDto>(journeyTimesJson)
        val faresFile = json.decodeFromString<FaresFileDto>(faresJson)
        val placesFile = json.decodeFromString<PlacesFileDto>(placesJson)

        val stops = stopsFile.stops.map { it.toDomain() }
        val routes = routesFile.routes.map { it.toDomain() }
        val segments = timesFile.segments.map { it.toDomain() }
        val farePolicy = faresFile.toDomain()
        val places = placesFile.places.map { it.toDomain() }

        return TransitDataset(
            cityNameEn = stopsFile.cityNameEn,
            cityNameMr = stopsFile.cityNameMr,
            datasetVersion = stopsFile.datasetVersion,
            generatedDate = stopsFile.generatedDate,
            stops = stops,
            routes = routes,
            segmentTimes = segments,
            farePolicy = farePolicy,
            places = places,
            attribution = stopsFile.attribution,
            helplineNumber = stopsFile.helplineNumber,
            crowdEvents = eventsJson?.let { raw ->
                runCatching { json.decodeFromString<com.logix.transit.domain.CrowdEvidenceFeed>(raw) }
                    .getOrNull()?.takeIf { it.schemaVersion == 1 }?.events
            }.orEmpty()
        )
    }
}
