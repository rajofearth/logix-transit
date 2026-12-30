package com.logix.transit.map

import android.animation.ValueAnimator
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.graphics.Color as AColor
import java.util.concurrent.atomic.AtomicBoolean
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.logix.transit.domain.CrowdHotspot
import com.logix.transit.domain.CrowdRoads
import com.logix.transit.domain.RoadGraph
import com.logix.transit.domain.Journey
import com.logix.transit.domain.JourneyLeg
import com.logix.transit.domain.LatLon
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.HeatmapLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.TransitionOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val SATELLITE_TILE_URL =
    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
private val DEFAULT_CENTER = LatLng(19.8762, 75.3433)
private const val DEFAULT_ZOOM = 12.2

private const val SRC_SATELLITE = "logix-satellite-src"
private const val LAYER_SATELLITE = "logix-satellite-layer"
private const val SRC_UNSEL = "logix-unselected-src"
private const val SRC_BUS = "logix-bus-src"
private const val SRC_WALK = "logix-walk-src"
private const val SRC_AUTO = "logix-auto-src"
private const val SRC_STOPS = "logix-stops-src"
private const val SRC_CROWD_ROADS = "logix-crowd-roads-src"
private const val SRC_CROWD_GLOW = "logix-crowd-glow-src"
private const val LAYER_CROWD_GLOW = "logix-crowd-glow"
private const val LAYER_CROWD_ROADS = "logix-crowd-roads"
private const val CROWD_PULSE_MS = 1100L
private const val TILT_3D = 48.0

private fun routeWidth(min: Float, max: Float) = Expression.interpolate(
    Expression.exponential(1.4f), Expression.zoom(),
    Expression.stop(11, min), Expression.stop(16, max)
)

private fun lineOf(points: List<LatLon>): Feature =
    Feature.fromGeometry(LineString.fromLngLats(PolylineSmoother.smooth(points).map { Point.fromLngLat(it.lon, it.lat) }))

private fun fc(features: List<Feature>): FeatureCollection = FeatureCollection.fromFeatures(features)

private fun stopFeature(p: LatLon, kind: String): Feature =
    Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).also { it.addStringProperty("kind", kind) }

/**
 * Native MapLibre map. Supports Standard 2D, Esri World Imagery Satellite, and 3D building extrusion + tilt.
 * Overlay sources/layers are registered once; journey changes only call setGeoJson.
 */
@Composable
fun TransitMapView(
    modifier: Modifier = Modifier,
    journeys: List<Journey>,
    selectedJourney: Journey?,
    is3dEnabled: Boolean,
    recenterTrigger: Int,
    mapPickMode: Boolean,
    onMapTap: (LatLon) -> Unit,
    crowdHotspots: List<CrowdHotspot> = emptyList(),
    roadGraph: RoadGraph? = null,
    isSatelliteEnabled: Boolean = false,
    pickup: LatLon? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context)
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    val pickMode by rememberUpdatedState(mapPickMode)
    val tapCb by rememberUpdatedState(onMapTap)
    val isDisposed = remember(mapView) { AtomicBoolean(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        var destroyed = false
        var created = false
        val appContext = context.applicationContext
        val memoryCallbacks = object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                if (!isDisposed.get() && level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
                    mapView.onLowMemory()
                }
            }

            override fun onConfigurationChanged(newConfig: Configuration) {}

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() {
                if (!isDisposed.get()) mapView.onLowMemory()
            }
        }
        appContext.registerComponentCallbacks(memoryCallbacks)
        val observer = LifecycleEventObserver { _, event ->
            if (destroyed) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_CREATE -> if (!created) { mapView.onCreate(null); created = true }
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> {
                    destroyed = true
                    isDisposed.set(true)
                    mapView.onDestroy()
                }
                else -> {}
            }
        }
        // addObserver replays ON_CREATE/ON_START/ON_RESUME up to the current state.
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            appContext.unregisterComponentCallbacks(memoryCallbacks)
            lifecycleOwner.lifecycle.removeObserver(observer)
            isDisposed.set(true)
            if (!destroyed && created) {
                destroyed = true
                val s = lifecycleOwner.lifecycle.currentState
                if (s.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
                if (s.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    // One-time map + style setup.
    LaunchedEffect(mapView) {
        mapView.getMapAsync { m ->
            if (isDisposed.get()) return@getMapAsync
            map = m
            m.uiSettings.isRotateGesturesEnabled = false
            m.uiSettings.isLogoEnabled = false
            m.uiSettings.isAttributionEnabled = false
            m.cameraPosition = CameraPosition.Builder().target(DEFAULT_CENTER).zoom(DEFAULT_ZOOM).tilt(0.0).build()
            m.addOnMapClickListener { latLng ->
                if (pickMode) {
                    tapCb(LatLon(latLng.latitude, latLng.longitude))
                    true
                } else false
            }
            m.setStyle(Style.Builder().fromUri(STYLE_URL)) { s ->
                if (isDisposed.get()) return@setStyle
                registerOverlays(s)
                s.getLayerAs<FillExtrusionLayer>("building-3d")?.setProperties(
                    PropertyFactory.visibility(Property.NONE)
                )
                style = s
            }
        }
    }

    // In-place GeoJSON updates on selection change.
    LaunchedEffect(style, selectedJourney, journeys, pickup) {
        val s = style ?: return@LaunchedEffect
        updateOverlays(s, journeys, selectedJourney, pickup)
    }

    // Streets around a forecast event turn yellow to red, with a slow pulse while they are shown.
    LaunchedEffect(style, crowdHotspots, roadGraph) {
        val s = style ?: return@LaunchedEffect
        val (roads, glow) = withContext(Dispatchers.Default) {
            val pieces = CrowdRoads.around(crowdHotspots, roadGraph)
            val lines = pieces.map { r ->
                Feature.fromGeometry(LineString.fromLngLats(listOf(
                    Point.fromLngLat(r.from.lon, r.from.lat), Point.fromLngLat(r.to.lon, r.to.lat)
                ))).also { it.addNumberProperty("heat", r.heat) }
            }
            val points = pieces.map { r ->
                Feature.fromGeometry(Point.fromLngLat(r.from.lon, r.from.lat)).also { it.addNumberProperty("heat", r.heat) }
            }
            fc(lines) to fc(points)
        }
        s.getSourceAs<GeoJsonSource>(SRC_CROWD_ROADS)?.setGeoJson(roads)
        s.getSourceAs<GeoJsonSource>(SRC_CROWD_GLOW)?.setGeoJson(glow)
        if (roads.features().isNullOrEmpty() || !ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        var bright = true
        while (true) {
            delay(CROWD_PULSE_MS)
            if (isDisposed.get()) return@LaunchedEffect
            bright = !bright
            s.getLayerAs<HeatmapLayer>(LAYER_CROWD_GLOW)?.setProperties(
                PropertyFactory.heatmapOpacity(if (bright) 0.75f else 0.4f))
        }
    }

    // 2D / 3D toggle.
    var initialized3d by remember(style) { mutableStateOf(false) }
    LaunchedEffect(style, is3dEnabled, isSatelliteEnabled) {
        val s = style ?: return@LaunchedEffect
        val m = map ?: return@LaunchedEffect
        val wasInitialized = initialized3d
        initialized3d = true
        val layer = s.getLayerAs<FillExtrusionLayer>("building-3d")
        if (is3dEnabled && !isSatelliteEnabled) {
            layer?.setProperties(
                PropertyFactory.visibility(Property.VISIBLE),
                PropertyFactory.fillExtrusionColor(AColor.parseColor("#CBD5D1")),
                PropertyFactory.fillExtrusionOpacity(0.75f)
            )
            // The recenter effect frames the first view; only an explicit toggle moves the camera here.
            if (wasInitialized) {
                val cur = m.cameraPosition
                val zoom = if (selectedJourney == null) maxOf(cur.zoom, 15.0) else cur.zoom
                m.animateCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder(cur).tilt(TILT_3D).zoom(zoom).build()
                    ), 600
                )
            }
        } else {
            layer?.setProperties(PropertyFactory.visibility(Property.NONE))
            if (wasInitialized && m.cameraPosition.tilt > 0.5) {
                val cur = m.cameraPosition
                m.animateCamera(
                    CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(cur).tilt(0.0).build()), 400
                )
            }
        }
    }

    // Satellite raster overlay & high-contrast route styling.
    LaunchedEffect(style, isSatelliteEnabled) {
        val s = style ?: return@LaunchedEffect
        s.getLayerAs<RasterLayer>(LAYER_SATELLITE)?.setProperties(
            PropertyFactory.visibility(if (isSatelliteEnabled) Property.VISIBLE else Property.NONE)
        )
        if (isSatelliteEnabled) {
            s.getLayerAs<LineLayer>("logix-unsel-fill")?.setProperties(
                PropertyFactory.lineColor("#9A9A95"), PropertyFactory.lineOpacity(0.72f))
            s.getLayerAs<LineLayer>("logix-bus-fill")?.setProperties(
                PropertyFactory.lineColor("#62A82A"), PropertyFactory.lineOpacity(1.0f))
            s.getLayerAs<LineLayer>("logix-walk")?.setProperties(
                PropertyFactory.lineColor("#38BDF8"))
            s.getLayerAs<LineLayer>("logix-auto")?.setProperties(
                PropertyFactory.lineColor("#FBBF24"))
        } else {
            s.getLayerAs<LineLayer>("logix-unsel-fill")?.setProperties(
                PropertyFactory.lineColor("#9A9A95"), PropertyFactory.lineOpacity(0.55f))
            s.getLayerAs<LineLayer>("logix-bus-fill")?.setProperties(
                PropertyFactory.lineColor("#3B7312"), PropertyFactory.lineOpacity(1.0f))
            s.getLayerAs<LineLayer>("logix-walk")?.setProperties(
                PropertyFactory.lineColor("#171717"))
            s.getLayerAs<LineLayer>("logix-auto")?.setProperties(
                PropertyFactory.lineColor("#4E8F1D"))
        }
    }

    // Recenter.
    LaunchedEffect(style, recenterTrigger, selectedJourney, pickup) {
        if (style == null) return@LaunchedEffect
        val m = map ?: return@LaunchedEffect
        val j = selectedJourney
        val tilt = if (is3dEnabled && !isSatelliteEnabled) TILT_3D else 0.0
        if (j != null) fitJourney(m, j, tilt)
        else if (pickup != null || recenterTrigger != 0) m.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(pickup?.let { LatLng(it.lat, it.lon) } ?: DEFAULT_CENTER)
                    .zoom(if (pickup != null) 15.0 else DEFAULT_ZOOM)
                    .tilt(tilt).build()
            ), 600
        )
    }

    AndroidView(modifier = modifier, factory = { mapView })
}

private fun registerOverlays(s: Style) {
    if (s.getSource(SRC_SATELLITE) == null) {
        val satTileSet = TileSet("2.2.0", SATELLITE_TILE_URL).apply {
            setMinZoom(0f)
            setMaxZoom(19f)
        }
        s.addSource(RasterSource(SRC_SATELLITE, satTileSet, 256))
    }
    if (s.getLayer(LAYER_SATELLITE) == null) {
        val satLayer = RasterLayer(LAYER_SATELLITE, SRC_SATELLITE).withProperties(
            PropertyFactory.visibility(Property.NONE),
            PropertyFactory.rasterFadeDuration(250f)
        )
        if (s.getLayer(LAYER_CROWD_GLOW) != null) {
            s.addLayerBelow(satLayer, LAYER_CROWD_GLOW)
        } else {
            s.addLayer(satLayer)
        }
    }
    val empty = FeatureCollection.fromFeatures(emptyList<Feature>())
    listOf(SRC_UNSEL, SRC_BUS, SRC_WALK, SRC_AUTO, SRC_STOPS, SRC_CROWD_ROADS, SRC_CROWD_GLOW).forEach {
        if (s.getSource(it) == null) s.addSource(GeoJsonSource(it, empty))
    }
    // Forecast crowding around an event, not measured traffic. Drawn under the route so the trip stays readable.
    if (s.getLayer(LAYER_CROWD_GLOW) == null) {
        val heat = Expression.get("heat")
        s.addLayer(HeatmapLayer(LAYER_CROWD_GLOW, SRC_CROWD_GLOW).withProperties(
            PropertyFactory.heatmapWeight(heat),
            PropertyFactory.heatmapIntensity(Expression.interpolate(Expression.linear(), Expression.zoom(),
                Expression.stop(11, 0.5f), Expression.stop(16, 1.1f))),
            PropertyFactory.heatmapRadius(Expression.interpolate(Expression.exponential(1.6f), Expression.zoom(),
                Expression.stop(11, 13f), Expression.stop(16, 60f))),
            PropertyFactory.heatmapColor(Expression.interpolate(Expression.linear(), Expression.heatmapDensity(),
                Expression.stop(0f, Expression.rgba(250, 204, 21, 0f)),
                Expression.stop(0.25f, Expression.rgba(250, 204, 21, 0.45f)),
                Expression.stop(0.55f, Expression.rgba(249, 115, 22, 0.65f)),
                Expression.stop(1f, Expression.rgba(220, 38, 38, 0.8f)))),
            PropertyFactory.heatmapOpacity(0.75f)
        ).apply { heatmapOpacityTransition = TransitionOptions(CROWD_PULSE_MS, 0) })
        s.addLayer(LineLayer(LAYER_CROWD_ROADS, SRC_CROWD_ROADS).withProperties(
            PropertyFactory.lineColor(Expression.interpolate(Expression.linear(), heat,
                Expression.stop(0f, Expression.color(AColor.parseColor("#FACC15"))),
                Expression.stop(0.4f, Expression.color(AColor.parseColor("#F97316"))),
                Expression.stop(0.8f, Expression.color(AColor.parseColor("#DC2626"))))),
            PropertyFactory.lineWidth(routeWidth(3f, 9f)),
            PropertyFactory.lineOpacity(0.9f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
        ))
    }
    val round = arrayOf(
        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
    )
    if (s.getLayer("logix-unsel-casing") == null) {
        s.addLayer(LineLayer("logix-unsel-casing", SRC_UNSEL).withProperties(
            PropertyFactory.lineColor("#CFCFCA"), PropertyFactory.lineWidth(routeWidth(3f, 7f)),
            PropertyFactory.lineOpacity(0.48f), *round))
    }
    if (s.getLayer("logix-unsel-fill") == null) {
        s.addLayer(LineLayer("logix-unsel-fill", SRC_UNSEL).withProperties(
            PropertyFactory.lineColor("#9A9A95"), PropertyFactory.lineWidth(routeWidth(1.8f, 4.5f)), PropertyFactory.lineOpacity(0.62f), *round))
    }
    if (s.getLayer("logix-bus-shadow") == null) {
        s.addLayer(LineLayer("logix-bus-shadow", SRC_BUS).withProperties(
            PropertyFactory.lineColor("#171717"), PropertyFactory.lineWidth(routeWidth(7f, 14f)),
            PropertyFactory.lineOpacity(0.18f), PropertyFactory.lineBlur(3f), *round))
    }
    if (s.getLayer("logix-bus-casing") == null) {
        s.addLayer(LineLayer("logix-bus-casing", SRC_BUS).withProperties(
            PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(routeWidth(5f, 10f)), PropertyFactory.lineOpacity(1f), *round))
    }
    if (s.getLayer("logix-bus-fill") == null) {
        s.addLayer(LineLayer("logix-bus-fill", SRC_BUS).withProperties(
            PropertyFactory.lineColor("#3B7312"), PropertyFactory.lineWidth(routeWidth(3f, 6.5f)), PropertyFactory.lineOpacity(1f), *round))
    }
    if (s.getLayer("logix-walk") == null) {
        // Dash spacing scales with stroke width. A second dotted layer drifts out
        // of phase, so use a translucent continuous backing over aerial imagery.
        s.addLayer(LineLayer("logix-walk-halo", SRC_WALK).withProperties(
            PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(routeWidth(4f, 7f)),
            PropertyFactory.lineOpacity(0.64f), *round))
        s.addLayer(LineLayer("logix-walk", SRC_WALK).withProperties(
            PropertyFactory.lineColor("#171717"), PropertyFactory.lineWidth(routeWidth(2.2f, 4f)),
            PropertyFactory.lineDasharray(arrayOf(0.01f, 1.8f)), *round))
    }
    if (s.getLayer("logix-auto") == null) {
        s.addLayer(LineLayer("logix-auto-casing", SRC_AUTO).withProperties(
            PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(routeWidth(4.5f, 8f)), *round))
        s.addLayer(LineLayer("logix-auto", SRC_AUTO).withProperties(
            PropertyFactory.lineColor("#4E8F1D"), PropertyFactory.lineWidth(routeWidth(2.8f, 5f)), *round))
    }
    if (s.getLayer("logix-stops") == null) {
        s.addLayer(CircleLayer("logix-stops", SRC_STOPS).withProperties(
            PropertyFactory.circleRadius(Expression.match(
                Expression.get("kind"), Expression.literal(5f),
                Expression.stop("origin", Expression.literal(7.5f)),
                Expression.stop("dest", Expression.literal(7.5f))
            )),
            PropertyFactory.circleColor(
                Expression.match(
                    Expression.get("kind"),
                    Expression.color(AColor.parseColor("#3B7312")),
                    Expression.stop("origin", Expression.color(AColor.parseColor("#16A34A"))),
                    Expression.stop("dest", Expression.color(AColor.parseColor("#DC2626")))
                )
            ),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2f)))
    }
}

private fun updateOverlays(s: Style, journeys: List<Journey>, selected: Journey?, pickup: LatLon?) {
    // Limit competing paths, especially where multiple fares share one road.
    val unsel = journeys.filter { it.id != selected?.id }
        .distinctBy { journey -> journey.legs.map { it.pathPoints } }
        .take(2)
        .flatMap { j -> j.legs }
        .filter { it.pathPoints.size >= 2 }
        .distinctBy { it.pathPoints }
        .map { leg -> lineOf(leg.pathPoints) }
    val bus = mutableListOf<Feature>()
    val walk = mutableListOf<Feature>()
    val auto = mutableListOf<Feature>()
    val stops = mutableListOf<Feature>()
    if (selected == null && pickup != null) stops += stopFeature(pickup, "origin")
    selected?.let { j ->
        j.legs.forEach { leg ->
            if (leg.pathPoints.size < 2) return@forEach
            when (leg) {
                is JourneyLeg.BusLeg -> bus += lineOf(leg.pathPoints)
                is JourneyLeg.WalkLeg -> walk += lineOf(leg.pathPoints)
                is JourneyLeg.AutoLeg -> auto += lineOf(leg.pathPoints)
            }
        }
        j.legs.forEachIndexed { i, leg ->
            if (leg is JourneyLeg.BusLeg) {
                leg.pathPoints.firstOrNull()?.let { stops += stopFeature(it, "board") }
            }
            if (i == 0) leg.pathPoints.firstOrNull()?.let { stops += stopFeature(it, "origin") }
            if (i == j.legs.lastIndex) leg.pathPoints.lastOrNull()?.let { stops += stopFeature(it, "dest") }
        }
    }
    (s.getSourceAs<GeoJsonSource>(SRC_UNSEL))?.setGeoJson(fc(unsel))
    (s.getSourceAs<GeoJsonSource>(SRC_BUS))?.setGeoJson(fc(bus))
    (s.getSourceAs<GeoJsonSource>(SRC_WALK))?.setGeoJson(fc(walk))
    (s.getSourceAs<GeoJsonSource>(SRC_AUTO))?.setGeoJson(fc(auto))
    (s.getSourceAs<GeoJsonSource>(SRC_STOPS))?.setGeoJson(fc(stops))
}

private fun fitJourney(m: MapLibreMap, j: Journey, tilt: Double) {
    val pts = j.legs.flatMap { it.pathPoints }
    if (pts.isEmpty()) return
    var minLat = pts.minOf { it.lat }
    var maxLat = pts.maxOf { it.lat }
    var minLon = pts.minOf { it.lon }
    var maxLon = pts.maxOf { it.lon }
    if (maxLat - minLat < 0.001 && maxLon - minLon < 0.001) {
        minLat -= 0.003; maxLat += 0.003; minLon -= 0.003; maxLon += 0.003
    }
    val bounds = LatLngBounds.Builder()
        .include(LatLng(minLat, minLon))
        .include(LatLng(maxLat, maxLon))
        .build()
    m.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 0.0, tilt, 72, 72, 180, 96), 600)
}
