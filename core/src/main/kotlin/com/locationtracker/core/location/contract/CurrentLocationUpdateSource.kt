package com.locationtracker.core.location.contract

import com.locationtracker.core.location.model.LocationSourceEvent
import kotlinx.coroutines.flow.Flow

/** Provides device locations without starting a tracking session. */
interface CurrentLocationUpdateSource {
    /**
     * Streams location and provider-availability events until collection is cancelled.
     * Permission must be granted by the presentation layer before this flow is collected.
     *
     * @return a cold flow that registers provider callbacks on collection and removes them when
     * collection ends.
     */
    fun events(): Flow<LocationSourceEvent>
}
