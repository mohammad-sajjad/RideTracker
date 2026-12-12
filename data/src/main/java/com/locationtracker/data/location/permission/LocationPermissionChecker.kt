package com.locationtracker.data.location.permission

/** Platform boundary used by tracking infrastructure to verify location access. */
interface LocationPermissionChecker {
    /** Returns true when either precise or approximate location permission is granted. */
    fun isLocationPermissionGranted(): Boolean
}
