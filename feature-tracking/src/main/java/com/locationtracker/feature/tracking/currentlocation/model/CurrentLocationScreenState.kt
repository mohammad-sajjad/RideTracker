package com.locationtracker.feature.tracking.currentlocation.model

/**
 * Immutable state rendered by the current-location screen.
 * Derived labels keep formatting decisions out of composables.
 */
data class CurrentLocationScreenState(
    val permission: LocationPermissionStatus = LocationPermissionStatus.NotRequested,
    val location: CurrentLocationDisplayState = CurrentLocationDisplayState.PermissionRequired,
) {
    val currentCoordinate: GeoCoordinate?
        get() = location.lastKnownLocation()?.coordinate

    val isPermissionGranted: Boolean
        get() = permission == LocationPermissionStatus.Precise ||
            permission == LocationPermissionStatus.Approximate

    val permissionMessage: String
        get() = when (permission) {
            LocationPermissionStatus.NotRequested ->
                "Location permission is needed to show your position on the map."
            LocationPermissionStatus.Denied ->
                "Location permission was denied. Allow it to show your position on the map."
            LocationPermissionStatus.Approximate,
            LocationPermissionStatus.Precise -> ""
        }

    val statusLabel: String
        get() = when (location) {
            CurrentLocationDisplayState.PermissionRequired -> "Permission required"
            is CurrentLocationDisplayState.Locating -> "Locating"
            is CurrentLocationDisplayState.Available -> "Available"
            is CurrentLocationDisplayState.Unavailable -> "Location unavailable"
            is CurrentLocationDisplayState.Failed -> "Location error"
        }

    val accuracyLabel: String
        get() = location.lastKnownLocation()?.let {
            String.format("%.0f m", it.accuracyMeters)
        } ?: "--"

    val qualityLabel: String
        get() = location.lastKnownLocation()?.quality?.name ?: "--"

    val coordinateLabel: String
        get() = currentCoordinate?.let {
            String.format("%.6f, %.6f", it.latitude, it.longitude)
        } ?: "Waiting for GPS"
}
