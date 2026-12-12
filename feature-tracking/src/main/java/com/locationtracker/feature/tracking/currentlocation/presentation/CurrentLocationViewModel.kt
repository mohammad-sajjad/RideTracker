package com.locationtracker.feature.tracking.currentlocation.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.locationtracker.core.location.model.CurrentLocationFix
import com.locationtracker.core.location.model.CurrentLocationState
import com.locationtracker.core.location.usecase.ObserveCurrentLocationUseCase
import com.locationtracker.feature.tracking.currentlocation.model.CurrentLocationDisplayState
import com.locationtracker.feature.tracking.currentlocation.model.CurrentLocationScreenState
import com.locationtracker.feature.tracking.currentlocation.model.GeoCoordinate
import com.locationtracker.feature.tracking.currentlocation.model.LocationPermissionStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Owns current-location screen state and starts observation only while permission is granted.
 * The route reports permission changes; this ViewModel maps domain states into display models.
 *
 * @param observeCurrentLocation use case that supplies filtered domain location states.
 */
internal class CurrentLocationViewModel(
    private val observeCurrentLocation: ObserveCurrentLocationUseCase,
) : ViewModel() {

    private val permission = MutableStateFlow(LocationPermissionStatus.NotRequested)

    /**
     * Screen state observed by [CurrentLocationRoute][com.locationtracker.feature.tracking.currentlocation.ui.CurrentLocationRoute].
     * Collection remains active briefly across configuration changes to avoid restarting GPS work.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<CurrentLocationScreenState> = permission
        .flatMapLatest { permissionStatus ->
            if (permissionStatus.isGranted) {
                observeCurrentLocation().map { state ->
                    CurrentLocationScreenState(
                        permission = permissionStatus,
                        location = state.toDisplayState(),
                    )
                }
            } else {
                flowOf(
                    CurrentLocationScreenState(
                        permission = permissionStatus,
                        location = CurrentLocationDisplayState.PermissionRequired,
                    ),
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_STOP_TIMEOUT_MILLIS),
            initialValue = CurrentLocationScreenState(),
        )

    /**
     * Updates permission state after the route checks or requests Android runtime permission.
     * Granting permission starts location-flow collection; losing permission switches the screen
     * back to permission-required state and cancels the previous observation flow.
     *
     * @param status latest permission precision reported by Android.
     */
    fun onPermissionChanged(status: LocationPermissionStatus) {
        permission.value = status
    }}

private const val SUBSCRIPTION_STOP_TIMEOUT_MILLIS = 5_000L

private val LocationPermissionStatus.isGranted: Boolean
    get() = this == LocationPermissionStatus.Precise ||
        this == LocationPermissionStatus.Approximate

private fun CurrentLocationState.toDisplayState(): CurrentLocationDisplayState {
    return when (this) {
        is CurrentLocationState.Locating -> CurrentLocationDisplayState.Locating(
            lastKnown = lastKnownFix?.toAvailableState(),
        )
        is CurrentLocationState.Available -> fix.toAvailableState()
        is CurrentLocationState.Unavailable -> CurrentLocationDisplayState.Unavailable(
            lastKnown = lastKnownFix?.toAvailableState(),
        )
        is CurrentLocationState.Failed -> CurrentLocationDisplayState.Failed(
            lastKnown = lastKnownFix?.toAvailableState(),
        )
    }
}

private fun CurrentLocationFix.toAvailableState(): CurrentLocationDisplayState.Available {
    return CurrentLocationDisplayState.Available(
        coordinate = GeoCoordinate(
            latitude = reading.latitude,
            longitude = reading.longitude,
        ),
        accuracyMeters = reading.accuracyMeters,
        quality = quality,
        timestampMillis = reading.timestampMillis,
    )
}
