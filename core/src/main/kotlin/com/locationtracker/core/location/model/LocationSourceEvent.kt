package com.locationtracker.core.location.model

/** Provider-level event emitted by [CurrentLocationUpdateSource][com.locationtracker.core.location.contract.CurrentLocationUpdateSource]. */
sealed interface LocationSourceEvent {
    data class LocationChanged(val reading: LocationReading) : LocationSourceEvent

    data class AvailabilityChanged(val isAvailable: Boolean) : LocationSourceEvent
}
