package com.locationtracker.core.location.model

/** Result of validating one raw [LocationReading]. */
sealed interface LocationFilterResult {
    data class Accepted(
        val reading: LocationReading,
        val quality: LocationQuality,
    ) : LocationFilterResult

    data class Rejected(
        val reason: LocationRejectionReason,
    ) : LocationFilterResult
}
