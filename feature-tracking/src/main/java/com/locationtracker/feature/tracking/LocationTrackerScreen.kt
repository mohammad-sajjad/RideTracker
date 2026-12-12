package com.locationtracker.feature.tracking

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.locationtracker.core.tracking.contract.EndpointAddressResolver
import com.locationtracker.feature.tracking.currentlocation.presentation.CurrentLocationViewModel
import com.locationtracker.feature.tracking.currentlocation.ui.CurrentLocationRoute
import com.locationtracker.feature.tracking.history.presentation.TripHistoryViewModel
import com.locationtracker.feature.tracking.mappls.MapplsDrivingRouteProvider
import com.locationtracker.feature.tracking.tripplanning.presentation.TripPlanningViewModel
import com.locationtracker.feature.tracking.tripplanning.presentation.TripRecordingViewModel
import com.locationtracker.sdk.LocationTracker

/**
 * Hosts the trip-planning, directions, recording, and history screens.
 *
 * The host initializes Mappls with its own configuration before showing this screen
 * and supplies an application-scoped [tracker]. Set [addressResolver] only when the
 * host wants to resolve saved trip endpoints through a place provider.
 * Use a separate ViewModelStoreOwner for each independent screen instance.
 */
@Composable
fun LocationTrackerScreen(
    tracker: LocationTracker,
    modifier: Modifier = Modifier,
    addressResolver: EndpointAddressResolver? = null,
) {
    CurrentLocationRoute(
        modifier = modifier,
        viewModel = viewModel { CurrentLocationViewModel(tracker.newLocationObserver()) },
        tripPlanningViewModel = viewModel { TripPlanningViewModel(MapplsDrivingRouteProvider()) },
        tripRecordingViewModel = viewModel { TripRecordingViewModel(tracker.newRecorder()) },
        tripHistoryViewModel = viewModel {
            TripHistoryViewModel(tracker.tripHistory, addressResolver ?: EndpointAddressResolver { _, _ -> null })
        },
    )
}
