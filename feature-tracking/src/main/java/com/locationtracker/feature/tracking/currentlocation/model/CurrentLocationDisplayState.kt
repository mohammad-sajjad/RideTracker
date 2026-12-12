package com.locationtracker.feature.tracking.currentlocation.model

import com.locationtracker.core.location.model.LocationQuality

/** Presentation-specific representation of current-location progress and availability. */
sealed interface CurrentLocationDisplayState {
    data object PermissionRequired : CurrentLocationDisplayState

    data class Locating(val lastKnown: Available? = null) : CurrentLocationDisplayState

    data class Available(
        val coordinate: GeoCoordinate,
        val accuracyMeters: Float,
        val quality: LocationQuality,
        val timestampMillis: Long,
    ) : CurrentLocationDisplayState

    data class Unavailable(val lastKnown: Available? = null) : CurrentLocationDisplayState

    data class Failed(val lastKnown: Available? = null) : CurrentLocationDisplayState
}

internal fun CurrentLocationDisplayState.lastKnownLocation():
    CurrentLocationDisplayState.Available? {
    return when (this) {
        CurrentLocationDisplayState.PermissionRequired -> null
        is CurrentLocationDisplayState.Available -> this
        is CurrentLocationDisplayState.Locating -> lastKnown
        is CurrentLocationDisplayState.Unavailable -> lastKnown
        is CurrentLocationDisplayState.Failed -> lastKnown
    }
}
