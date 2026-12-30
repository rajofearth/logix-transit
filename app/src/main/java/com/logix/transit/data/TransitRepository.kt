package com.logix.transit.data

import android.content.Context
import com.logix.transit.domain.TransitDataset
import com.logix.transit.domain.RoadGraph
import com.logix.transit.domain.RoadEdge
import com.logix.transit.domain.LatLon
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable

@Serializable
private data class CompactRoadGraphDto(
    val version: Int,
    val attribution: String,
    val nodes: List<List<Double>>,
    val edges: List<List<Int>>
)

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
            val roadGraphJson = runCatching {
                assets.open("transit/road-graph.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrNull()
            val ds = loadFromJsonStrings(
                stopsJson = stopsJson,
                routesJson = routesJson,
                journeyTimesJson = journeyTimesJson,
                faresJson = faresJson,
                placesJson = placesJson,
                eventsJson = eventsJson,
                roadGraphJson = roadGraphJson
            )
            val schedules = assets.open("transit/ascdcl-service.txt").bufferedReader().use { it.readLines() }
            val active = ds.copy(routes = publishedServices(ds.routes, schedules))
            cachedDataset = active
            return active
        }
    }

    // ASCDCL publishes terminal frequencies, not GPS arrivals or intermediate stop times.
    // Only keep local corridors whose two endpoints match the same published direction.
    internal fun publishedServices(routes: List<com.logix.transit.domain.TransitRoute>, rows: List<String>): List<com.logix.transit.domain.TransitRoute> {
        val names = mapOf("stop_cbs" to "CBS", "stop_railway_station" to "RAILWAY STATION",
            "stop_harsul_t_point" to "HARSUL T POINT", "stop_cidco" to "CIDCO",
            "stop_chikalthana" to "CHIKHALTHANA")
        val services = rows.map { it.split('|') }.filter { it.size == 6 }
        fun minutes(value: String) = value.substringBefore(':').toInt() * 60 + value.substringAfter(':').toInt()
        return routes.mapNotNull { route ->
            val from = names[route.orderedStopIds.firstOrNull()] ?: return@mapNotNull null
            val to = names[route.orderedStopIds.lastOrNull()] ?: return@mapNotNull null
            val row = services.singleOrNull { it[1] == from && it[2] == to && it[0] != "18" } ?: return@mapNotNull null
            route.copy(routeNumber = row[0], firstBusMinutes = minutes(row[3]), lastBusMinutes = minutes(row[4]),
                headwayMinutes = minutes(row[5]), scheduleTrust = "HEADWAY_ESTIMATE",
                source = "ASCDCL terminal frequency · intermediate stops and times estimated · https://aurangabadsmartcity.in/sb112522820")
        }
    }

    fun loadFromJsonStrings(
        stopsJson: String,
        routesJson: String,
        journeyTimesJson: String,
        faresJson: String,
        placesJson: String,
        eventsJson: String? = null,
        roadGraphJson: String? = null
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
            }.orEmpty(),
            roadGraph = roadGraphJson?.let { raw ->
                runCatching {
                    val compact = json.decodeFromString<CompactRoadGraphDto>(raw)
                    RoadGraph(compact.version, compact.attribution,
                        compact.nodes.map { LatLon(it[0], it[1]) },
                        compact.edges.map { RoadEdge(it[0], it[1], it.getOrElse(2) { 0 }) })
                }.getOrNull()
            }
        )
    }
}
