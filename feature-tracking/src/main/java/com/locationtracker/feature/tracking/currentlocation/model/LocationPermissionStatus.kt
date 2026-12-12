package com.locationtracker.feature.tracking.currentlocation.model

/** Permission detail needed by current-location presentation logic. */
enum class LocationPermissionStatus {
    NotRequested,
    Denied,
    Approximate,
    Precise,
}
