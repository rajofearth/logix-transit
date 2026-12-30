package com.logix.transit.map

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
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private val DEFAULT_CENTER = LatLng(19.8762, 75.3433)
private const val DEFAULT_ZOOM = 12.2

private const val SRC_UNSEL = "logix-unselected-src"
private const val SRC_BUS = "logix-bus-src"
private const val SRC_WALK = "logix-walk-src"
private const val SRC_AUTO = "logix-auto-src"
private const val SRC_STOPS = "logix-stops-src"
private const val SRC_CROWD = "logix-crowd-evidence-src"

private fun lineOf(points: List<LatLon>): Feature =
    Feature.fromGeometry(LineString.fromLngLats(points.map { Point.fromLngLat(it.lon, it.lat) }))

private fun fc(features: List<Feature>): FeatureCollection = FeatureCollection.fromFeatures(features)

private fun stopFeature(p: LatLon, kind: String): Feature =
    Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).also { it.addStringProperty("kind", kind) }

/**
 * Native MapLibre map. Default 2D; 3D toggles building extrusion + tilt.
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
    crowdHotspots: List<CrowdHotspot> = emptyList()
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
    LaunchedEffect(style, selectedJourney, journeys) {
        val s = style ?: return@LaunchedEffect
        val m = map ?: return@LaunchedEffect
        updateOverlays(s, journeys, selectedJourney)
        selectedJourney?.let { fitJourney(m, it) }
    }

    LaunchedEffect(style, crowdHotspots) {
        val features = crowdHotspots.map { h ->
            Feature.fromGeometry(Point.fromLngLat(h.point.lon, h.point.lat))
        }
        style?.getSourceAs<GeoJsonSource>(SRC_CROWD)?.setGeoJson(fc(features))
    }

    // 2D / 3D toggle.
    var initialized3d by remember(style) { mutableStateOf(false) }
    LaunchedEffect(style, is3dEnabled) {
        val s = style ?: return@LaunchedEffect
        val m = map ?: return@LaunchedEffect
        val wasInitialized = initialized3d
        initialized3d = true
        val layer = s.getLayerAs<FillExtrusionLayer>("building-3d")
        if (is3dEnabled) {
            layer?.setProperties(
                PropertyFactory.visibility(Property.VISIBLE),
                PropertyFactory.fillExtrusionColor(AColor.parseColor("#CBD5D1")),
                PropertyFactory.fillExtrusionOpacity(0.75f)
            )
            val cur = m.cameraPosition
            m.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder(cur).tilt(48.0).zoom(maxOf(cur.zoom, 15.0)).build()
                ), 600
            )
        } else {
            layer?.setProperties(PropertyFactory.visibility(Property.NONE))
            if (wasInitialized) {
                val cur = m.cameraPosition
                m.animateCamera(
                    CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(cur).tilt(0.0).build()), 400
                )
            }
        }
    }

    // Recenter.
    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger == 0) return@LaunchedEffect
        val m = map ?: return@LaunchedEffect
        val j = selectedJourney
        if (j != null) fitJourney(m, j)
        else m.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder().target(DEFAULT_CENTER).zoom(DEFAULT_ZOOM)
                    .tilt(if (is3dEnabled) 48.0 else 0.0).build()
            ), 600
        )
    }

    AndroidView(modifier = modifier, factory = { mapView })
}

private fun registerOverlays(s: Style) {
    val empty = FeatureCollection.fromFeatures(emptyList<Feature>())
    listOf(SRC_UNSEL, SRC_BUS, SRC_WALK, SRC_AUTO, SRC_STOPS, SRC_CROWD).forEach {
        if (s.getSource(it) == null) s.addSource(GeoJsonSource(it, empty))
    }
    // An amber marker identifies a forecast event location, not measured density or a physical radius.
    if (s.getLayer("logix-crowd-forecast") == null) {
        s.addLayer(CircleLayer("logix-crowd-forecast", SRC_CROWD).withProperties(
            PropertyFactory.circleRadius(16f),
            PropertyFactory.circleColor("#D97706"),
            PropertyFactory.circleOpacity(0.30f),
            PropertyFactory.circleStrokeColor("#B45309"),
            PropertyFactory.circleStrokeWidth(2f)
        ))
    }
    val round = arrayOf(
        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
    )
    if (s.getLayer("logix-unsel-casing") == null) {
        s.addLayer(LineLayer("logix-unsel-casing", SRC_UNSEL).withProperties(
            PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(6f), PropertyFactory.lineOpacity(0.55f), *round))
    }
    if (s.getLayer("logix-unsel-fill") == null) {
        s.addLayer(LineLayer("logix-unsel-fill", SRC_UNSEL).withProperties(
            PropertyFactory.lineColor("#94A3B8"), PropertyFactory.lineWidth(4f), PropertyFactory.lineOpacity(0.55f), *round))
    }
    if (s.getLayer("logix-bus-casing") == null) {
        s.addLayer(LineLayer("logix-bus-casing", SRC_BUS).withProperties(
            PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(9f), PropertyFactory.lineOpacity(0.95f), *round))
    }
    if (s.getLayer("logix-bus-fill") == null) {
        s.addLayer(LineLayer("logix-bus-fill", SRC_BUS).withProperties(
            PropertyFactory.lineColor("#0F766E"), PropertyFactory.lineWidth(5.5f), PropertyFactory.lineOpacity(1.0f), *round))
    }
    if (s.getLayer("logix-walk") == null) {
        s.addLayer(LineLayer("logix-walk", SRC_WALK).withProperties(
            PropertyFactory.lineColor("#1D4ED8"), PropertyFactory.lineWidth(3.5f),
            PropertyFactory.lineDasharray(arrayOf(2f, 2f))))
    }
    if (s.getLayer("logix-auto") == null) {
        s.addLayer(LineLayer("logix-auto", SRC_AUTO).withProperties(
            PropertyFactory.lineColor("#B45309"), PropertyFactory.lineWidth(4.5f),
            PropertyFactory.lineDasharray(arrayOf(3f, 2f)), *round))
    }
    if (s.getLayer("logix-stops") == null) {
        s.addLayer(CircleLayer("logix-stops", SRC_STOPS).withProperties(
            PropertyFactory.circleRadius(6f),
            PropertyFactory.circleColor(
                Expression.match(
                    Expression.get("kind"),
                    Expression.color(AColor.parseColor("#0F766E")),
                    Expression.stop("origin", Expression.color(AColor.parseColor("#16A34A"))),
                    Expression.stop("dest", Expression.color(AColor.parseColor("#DC2626")))
                )
            ),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2f)))
    }
}

private fun updateOverlays(s: Style, journeys: List<Journey>, selected: Journey?) {
    val unsel = journeys.filter { it.id != selected?.id }
        .map { j -> lineOf(j.legs.flatMap { it.pathPoints }) }
        .filter { (it.geometry() as? LineString)?.coordinates()?.size ?: 0 >= 2 }
    val bus = mutableListOf<Feature>()
    val walk = mutableListOf<Feature>()
    val auto = mutableListOf<Feature>()
    val stops = mutableListOf<Feature>()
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

private fun fitJourney(m: MapLibreMap, j: Journey) {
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
    m.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 72, 72, 180, 96), 600)
}
