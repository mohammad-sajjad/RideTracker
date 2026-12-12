package com.locationtracker.core.location.model

/** An accepted current-location reading paired with its user-facing GPS quality. */
data class CurrentLocationFix(
    val reading: LocationReading,
    val quality: LocationQuality,
)
