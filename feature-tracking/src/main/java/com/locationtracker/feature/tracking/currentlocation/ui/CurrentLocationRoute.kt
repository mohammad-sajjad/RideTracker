package com.locationtracker.feature.tracking.currentlocation.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.locationtracker.core.routing.RouteCoordinate
import com.locationtracker.core.tracking.model.TrackingSessionState
import com.locationtracker.feature.tracking.history.presentation.TripHistoryViewModel
import com.locationtracker.feature.tracking.history.ui.TripHistoryRoute
import com.locationtracker.feature.tracking.currentlocation.model.lastKnownLocation
import com.locationtracker.feature.tracking.currentlocation.model.LocationPermissionStatus
import com.locationtracker.feature.tracking.currentlocation.presentation.CurrentLocationViewModel
import com.locationtracker.feature.tracking.tripplanning.model.RoutePreviewState
import com.locationtracker.feature.tracking.tripplanning.presentation.TripPlanningViewModel
import com.locationtracker.feature.tracking.tripplanning.presentation.TripRecordingViewModel
import com.locationtracker.feature.tracking.tripplanning.ui.DestinationSearchScreen
import com.locationtracker.feature.tracking.tripplanning.ui.TripRecordingControls
import kotlinx.coroutines.delay

/**
 * Connects Android permission and Mappls search results to the screen's state holders.
 * Navigation should call this composable rather than constructing the screen directly.
 *
 * @param modifier modifier applied to the complete feature layout.
 * @param viewModel State holder for location permission and GPS observation.
 * @param tripPlanningViewModel State holder for destination and route.
 * @param tripRecordingViewModel State holder for recording controls.
 * @param tripHistoryViewModel State holder for recorded trips.
 */
@Composable
internal fun CurrentLocationRoute(
    modifier: Modifier = Modifier,
    viewModel: CurrentLocationViewModel,
    tripPlanningViewModel: TripPlanningViewModel,
    tripRecordingViewModel: TripRecordingViewModel,
    tripHistoryViewModel: TripHistoryViewModel,
) {
    var requestedNotifications by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var showDirections by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val destination by tripPlanningViewModel.selectedDestination.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val routePreview by tripPlanningViewModel.routePreview.collectAsStateWithLifecycle()
    val upcomingManeuver by tripPlanningViewModel.upcomingManeuver.collectAsStateWithLifecycle()
    val recordingSession by tripRecordingViewModel.session.collectAsStateWithLifecycle()
    val completedRecording by tripRecordingViewModel.completed.collectAsStateWithLifecycle()
    val recordingStartFailed by tripRecordingViewModel.startFailed.collectAsStateWithLifecycle()
    val lastFix = uiState.location.lastKnownLocation()
    val fixTimestamp = lastFix?.timestampMillis
    // Only publish expiration. A new GPS fix is usable immediately, before its timer starts.
    val expiredTimestamp by produceState<Long?>(initialValue = null, key1 = fixTimestamp) {
        val remaining = remainingRouteFixMillis(fixTimestamp)
        if (remaining > 0) delay(remaining)
        value = fixTimestamp
    }
    val origin = lastFix?.takeIf {
        fixTimestamp != expiredTimestamp && remainingRouteFixMillis(fixTimestamp) > 0
    }?.coordinate

    LaunchedEffect(origin, routePreview) {
        tripPlanningViewModel.onLocationChanged(origin?.let { RouteCoordinate(it.latitude, it.longitude) })
    }

    LaunchedEffect(context) {
        viewModel.onPermissionChanged(context.currentLocationPermissionStatus())
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.onPermissionChanged(context.currentLocationPermissionStatus())
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Android can run the service even when the user declines notifications. */ }

    if (showHistory) {
        val activeSessionId = when (val session = recordingSession) {
            is TrackingSessionState.Active -> session.sessionId
            is TrackingSessionState.Paused -> session.sessionId
            TrackingSessionState.Idle -> null
        }
        TripHistoryRoute(
            activeSessionId,
            onBack = { showHistory = false },
            modifier = modifier,
            viewModel = tripHistoryViewModel,
        )
        return
    }

    CurrentLocationScreen(
        onOpenHistory = { showHistory = true },
        destination = destination,
        routePreview = routePreview,
        upcomingManeuver = upcomingManeuver,
        showDirections = showDirections,
        recordingControls = if (
            (showDirections && routePreview is RoutePreviewState.Ready) ||
            recordingSession != TrackingSessionState.Idle || completedRecording != null
        ) {
            {
                TripRecordingControls(
                    session = recordingSession,
                    completed = completedRecording,
                    canRecord = uiState.isPermissionGranted,
                    startFailed = recordingStartFailed,
                    onStart = {
                        if (tripRecordingViewModel.start() && !requestedNotifications &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            requestedNotifications = true
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onPauseOrResume = tripRecordingViewModel::pauseOrResume,
                    onStop = tripRecordingViewModel::stop,
                )
            }
        } else {
            null
        },
        onBackToPlanning = { showDirections = false },
        canPreviewRoute = origin != null,
        onPreviewRoute = {
            if (routePreview is RoutePreviewState.Ready) {
                showDirections = true
            } else if (origin != null && remainingRouteFixMillis(fixTimestamp) > 0) {
                showDirections = true
                tripPlanningViewModel.previewRoute(RouteCoordinate(origin.latitude, origin.longitude))
            }
        },
        canSearchDestination = true,
        onSearchDestination = { showSearch = true },
        uiState = uiState,
        modifier = modifier,
        onRequestPermission = {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        },
    )
    if (showSearch) {
        DestinationSearchScreen(
            onDismiss = { showSearch = false },
            onSelected = {
                tripPlanningViewModel.onDestinationChanged(it)
                showSearch = false
            },
        )
    }
}

private fun Context.currentLocationPermissionStatus(): LocationPermissionStatus {
    val fineGranted = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

    return when {
        fineGranted -> LocationPermissionStatus.Precise
        coarseGranted -> LocationPermissionStatus.Approximate
        else -> LocationPermissionStatus.Denied
    }
}

private fun remainingRouteFixMillis(timestampMillis: Long?): Long =
    timestampMillis?.let { ROUTE_FIX_MAX_AGE_MILLIS - (System.currentTimeMillis() - it).coerceAtLeast(0) } ?: 0

private const val ROUTE_FIX_MAX_AGE_MILLIS = 10_000L
