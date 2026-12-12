package com.locationtracker.feature.tracking.currentlocation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.locationtracker.core.routing.DrivingRoute
import com.locationtracker.feature.tracking.currentlocation.model.GeoCoordinate
import com.locationtracker.feature.tracking.tripplanning.model.Destination
import com.mappls.sdk.maps.MapView
import com.mappls.sdk.maps.MapplsMap
import com.mappls.sdk.maps.OnMapReadyCallback
import com.mappls.sdk.maps.annotations.Marker
import com.mappls.sdk.maps.annotations.MarkerOptions
import com.mappls.sdk.maps.camera.CameraUpdateFactory
import com.mappls.sdk.maps.geometry.LatLng
import com.mappls.sdk.maps.geometry.LatLngBounds
import com.mappls.sdk.plugin.annotation.Circle
import com.mappls.sdk.plugin.annotation.CircleManager
import com.mappls.sdk.plugin.annotation.CircleOptions
import com.mappls.sdk.plugin.annotation.LineManager
import com.mappls.sdk.plugin.annotation.LineOptions

/**
 * Mappls view adapter responsible for map lifecycle, marker animation, and camera following.
 * User gestures interrupt following; a changed recenter request lets the screen resume it.
 *
 * @param currentLocation newest accepted coordinate, or `null` while waiting for a fix.
 * @param destination Selected place for the destination pin.
 * @param drivingRoute Preview geometry to draw, or null to clear it.
 * @param isCameraFollowing whether the camera should continue tracking marker movement.
 * @param overviewRequest Signals an explicit request to frame the full driving route.
 * @param recordedPath Saved GPS points grouped by recording segment.
 * @param recenterRequest incrementing signal used to restart camera following.
 * @param onCameraFollowInterrupted called when the user moves the camera manually.
 * @param modifier modifier applied to the Android map view.
 */
@Composable
internal fun MapplsCurrentLocationMap(
    currentLocation: GeoCoordinate?,
    drivingRoute: DrivingRoute?,
    destination: Destination?,
    isCameraFollowing: Boolean,
    recenterRequest: Int,
    onCameraFollowInterrupted: () -> Unit,
    modifier: Modifier = Modifier,
    overviewRequest: Int = 0,
    recordedPath: List<List<GeoCoordinate>> = emptyList(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember(context) { MapView(context) }

    var mapplsMap by remember { mutableStateOf<MapplsMap?>(null) }
    var markerManager by remember { mutableStateOf<CircleManager?>(null) }
    var routeManager by remember { mutableStateOf<LineManager?>(null) }
    var currentMarker by remember { mutableStateOf<Circle?>(null) }
    var renderedLocation by remember { mutableStateOf<GeoCoordinate?>(null) }

    DisposableEffect(mapView, lifecycleOwner) {
        var cameraListener: MapplsMap.OnCameraMoveStartedListener? = null
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                Lifecycle.Event.ON_ANY -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        mapView.getMapAsync(
            object : OnMapReadyCallback {
                override fun onMapReady(map: MapplsMap) {
                    mapplsMap = map
                    if (recordedPath.isNotEmpty()) {
                        // Leave vertical gestures to the surrounding trip-details list.
                        map.uiSettings?.setAllGesturesEnabled(false)
                        map.setMaxZoomPreference(HISTORY_MAX_ZOOM)
                    }
                    cameraListener = MapplsMap.OnCameraMoveStartedListener { reason ->
                        if (reason == MapplsMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                            onCameraFollowInterrupted()
                        }
                    }.also(map::addOnCameraMoveStartedListener)
                    map.getStyle { style ->
                        markerManager?.onDestroy()
                        routeManager?.onDestroy()
                        routeManager = LineManager(mapView, map, style)
                        markerManager = CircleManager(mapView, map, style)
                    }
                }

                override fun onMapError(errorCode: Int, errorMessage: String) = Unit
            },
        )

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            cameraListener?.let { mapplsMap?.removeOnCameraMoveStartedListener(it) }
            markerManager?.onDestroy()
            routeManager?.onDestroy()
            routeManager = null
            markerManager = null
            currentMarker = null
            if (!mapView.isDestroyed) {
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    val routeEndpoint = drivingRoute?.coordinates?.lastOrNull()
    DisposableEffect(mapplsMap, destination, routeEndpoint) {
        val map = mapplsMap
        if (map == null || destination == null) return@DisposableEffect onDispose {}

        val options = MarkerOptions().title(destination.name)
        var disposed = false
        var marker: Marker? = null
        marker = if (routeEndpoint == null) {
            // Mappls resolves its pin asynchronously. Remove a late result after a new selection.
            map.addMarker(
                options.mapplsPin(destination.mapplsPin),
                object : MapplsMap.OnMarkerAddedListener {
                    override fun onSuccess() {
                        // Cached pins can call back before addMarker returns the Marker.
                        mapView.post {
                            if (mapView.isDestroyed) return@post
                            val resolved = marker ?: return@post
                            if (disposed) {
                                map.removeMarker(resolved)
                            } else {
                                val position = resolved.position ?: return@post
                                val origin = currentLocation?.toMapplsLatLng()
                                if (origin != null && origin != position) {
                                    map.fitTripPoints(mapView, listOf(origin, position))
                                } else {
                                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(position, FOLLOW_ZOOM))
                                }
                            }
                        }
                    }

                    override fun onFailure() = Unit
                },
            )
        } else {
            map.addMarker(options.position(LatLng(routeEndpoint.latitude, routeEndpoint.longitude)))
        }

        onDispose {
            disposed = true
            if (!mapView.isDestroyed) marker?.let(map::removeMarker)
        }
    }

    val routePoints = remember(drivingRoute) {
        drivingRoute?.coordinates.orEmpty().map { LatLng(it.latitude, it.longitude) }
    }
    val savedSegments = remember(recordedPath) {
        recordedPath.map { segment -> segment.map { it.toMapplsLatLng() } }
    }

    LaunchedEffect(routePoints, savedSegments, routeManager) {
        val lines = routeManager ?: return@LaunchedEffect
        lines.clearAll()
        val segments = if (savedSegments.isEmpty()) listOf(routePoints) else savedSegments
        for (segment in segments) {
            if (segment.size > 1) {
                lines.create(LineOptions().points(segment).lineColor(ROUTE_COLOR).lineWidth(ROUTE_WIDTH))
            }
        }
    }

    LaunchedEffect(overviewRequest) {
        if (overviewRequest > 0) mapplsMap?.fitTripPoints(mapView, routePoints)
    }

    DisposableEffect(savedSegments, markerManager, mapplsMap) {
        val circles = markerManager
        val map = mapplsMap
        val first = savedSegments.firstOrNull()?.firstOrNull()
        val last = savedSegments.lastOrNull()?.lastOrNull()
        if (circles == null || map == null || first == null || last == null) {
            return@DisposableEffect onDispose {}
        }

        val start = circles.create(endpointOptions(first, CURRENT_LOCATION_COLOR))
        val finish = if (last != first) circles.create(endpointOptions(last, HISTORY_END_COLOR)) else null
        mapView.post {
            if (!mapView.isDestroyed) {
                val points = savedSegments.flatten()
                if (points.any { it != first }) {
                    map.fitTripPoints(mapView, points, topFraction = 0.12f, bottomFraction = 0.16f)
                } else {
                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(first, FOLLOW_ZOOM))
                }
            }
        }

        onDispose {
            if (!mapView.isDestroyed) {
                circles.clear(start)
                finish?.let(circles::clear)
            }
        }
    }

    LaunchedEffect(
        mapplsMap,
        markerManager,
        currentLocation,
        isCameraFollowing,
        recenterRequest,
    ) {
        val map = mapplsMap ?: return@LaunchedEffect
        val circles = markerManager ?: return@LaunchedEffect
        val target = currentLocation ?: return@LaunchedEffect
        val start = renderedLocation
        val marker = currentMarker

        if (marker == null || start == null) {
            currentMarker = circles.create(
                CircleOptions()
                    .position(target.toMapplsLatLng())
                    .circleRadius(CURRENT_LOCATION_RADIUS_PIXELS)
                    .circleColor(CURRENT_LOCATION_COLOR)
                    .circleStrokeWidth(CURRENT_LOCATION_STROKE_WIDTH_PIXELS)
                    .circleStrokeColor(CURRENT_LOCATION_STROKE_COLOR),
            )
            renderedLocation = target
            if (isCameraFollowing) {
                map.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(target.toMapplsLatLng(), FOLLOW_ZOOM),
                )
            }
            return@LaunchedEffect
        }

        if (isCameraFollowing) {
            map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(target.toMapplsLatLng(), FOLLOW_ZOOM),
                ANIMATION_DURATION_MILLIS,
            )
        }

        val startedAtNanos = withFrameNanos { it }
        do {
            val frameTimeNanos = withFrameNanos { it }
            val fraction = (
                (frameTimeNanos - startedAtNanos) /
                    (ANIMATION_DURATION_MILLIS * NANOS_PER_MILLISECOND).toFloat()
                ).coerceIn(0f, 1f)
            val frameLocation = start.interpolateTo(target, fraction.smoothStep())
            marker.position = frameLocation.toMapplsLatLng()
            circles.update(marker)
            renderedLocation = frameLocation
        } while (fraction < 1f)
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
    )
}

/** Leaves space above and below the route for the map's control panels. */
private fun MapplsMap.fitTripPoints(
    mapView: MapView,
    points: List<LatLng>,
    topFraction: Float = 0.38f,
    bottomFraction: Float = 0.18f,
) {
    val first = points.firstOrNull() ?: return
    if (points.none { it != first }) return
    val bounds = LatLngBounds.Builder().includes(points).build()
    val horizontal = (mapView.width * 0.12f).toInt()
    moveCamera(CameraUpdateFactory.newLatLngBounds(
        bounds,
        horizontal,
        (mapView.height * topFraction).toInt(),
        horizontal,
        (mapView.height * bottomFraction).toInt(),
    ))
}

private fun endpointOptions(position: LatLng, color: String) = CircleOptions()
    .position(position)
    .circleRadius(CURRENT_LOCATION_RADIUS_PIXELS)
    .circleColor(color)
    .circleStrokeWidth(CURRENT_LOCATION_STROKE_WIDTH_PIXELS)
    .circleStrokeColor(CURRENT_LOCATION_STROKE_COLOR)

private fun GeoCoordinate.toMapplsLatLng() = LatLng(latitude, longitude)

private fun GeoCoordinate.interpolateTo(
    target: GeoCoordinate,
    fraction: Float,
) = GeoCoordinate(
    latitude = latitude + (target.latitude - latitude) * fraction,
    longitude = longitude + (target.longitude - longitude) * fraction,
)

private fun Float.smoothStep(): Float = this * this * (3f - 2f * this)

private const val HISTORY_MAX_ZOOM = 20.0
private const val HISTORY_END_COLOR = "#D75D18"
private const val ROUTE_COLOR = "#3949AB"
private const val ROUTE_WIDTH = 6f
private const val FOLLOW_ZOOM = 16.0
private const val ANIMATION_DURATION_MILLIS = 750
private const val NANOS_PER_MILLISECOND = 1_000_000L
private const val CURRENT_LOCATION_RADIUS_PIXELS = 9f
private const val CURRENT_LOCATION_STROKE_WIDTH_PIXELS = 3f
private const val CURRENT_LOCATION_COLOR = "#1976D2"
private const val CURRENT_LOCATION_STROKE_COLOR = "#FFFFFF"
