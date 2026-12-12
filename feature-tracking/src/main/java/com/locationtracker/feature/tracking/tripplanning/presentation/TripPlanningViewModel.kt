package com.locationtracker.feature.tracking.tripplanning.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.locationtracker.core.routing.DrivingRouteProvider
import com.locationtracker.core.routing.ManeuverProgress
import com.locationtracker.core.routing.RouteCoordinate
import com.locationtracker.core.routing.UpcomingManeuver
import com.locationtracker.feature.tracking.tripplanning.model.Destination
import com.locationtracker.feature.tracking.tripplanning.model.RoutePreviewState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Owns destination selection and the route preview for the current trip. */
internal class TripPlanningViewModel(
    private val drivingRouteProvider: DrivingRouteProvider,
) : ViewModel() {
    private val _selectedDestination = MutableStateFlow<Destination?>(null)
    val selectedDestination = _selectedDestination.asStateFlow()

    private val _routePreview = MutableStateFlow<RoutePreviewState>(RoutePreviewState.Idle)
    val routePreview = _routePreview.asStateFlow()
    private var request: Job? = null
    private var maneuverProgress: ManeuverProgress? = null
    private val _upcomingManeuver = MutableStateFlow<UpcomingManeuver?>(null)
    val upcomingManeuver = _upcomingManeuver.asStateFlow()

    /** Feeds only fresh fixes into the active route's maneuver tracker. */
    fun onLocationChanged(location: RouteCoordinate?) {
        _upcomingManeuver.value = location?.let { maneuverProgress?.update(it) }
    }

    private fun clearManeuverProgress() {
        maneuverProgress = null
        _upcomingManeuver.value = null
    }

    /** Discards a preview that belongs to the previous destination. */
    fun onDestinationChanged(destination: Destination?) {
        if (_selectedDestination.value == destination) return
        request?.cancel()
        clearManeuverProgress()
        _selectedDestination.value = destination
        _routePreview.value = RoutePreviewState.Idle
    }

    /** Uses a snapshot of the current fix so GPS updates do not trigger network requests. */
    fun previewRoute(origin: RouteCoordinate) {
        val destination = _selectedDestination.value ?: return
        request?.cancel()
        clearManeuverProgress()
        _routePreview.value = RoutePreviewState.Loading
        request = viewModelScope.launch {
            _routePreview.value = try {
                val route = drivingRouteProvider.preview(origin, destination.mapplsPin)
                if (route == null) {
                    RoutePreviewState.NoRoute
                } else {
                    maneuverProgress = ManeuverProgress(route.instructions)
                    RoutePreviewState.Ready(route)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                RoutePreviewState.Failed
            }
        }
    }
}
