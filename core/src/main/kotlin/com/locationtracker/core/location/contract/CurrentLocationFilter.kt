package com.locationtracker.core.location.contract

import com.locationtracker.core.location.model.LocationFilterResult
import com.locationtracker.core.location.model.LocationReading

/**
 * Validates raw location readings before they are displayed as the user's current location.
 * Implementations retain only the previous accepted reading, keeping each operation O(1).
 */
interface CurrentLocationFilter {
    /**
     * Evaluates one provider reading against location-quality policies and the previous accepted
     * reading.
     *
     * @param reading raw platform-independent reading to validate.
     * @return [LocationFilterResult.Accepted] when it is safe to display, otherwise
     * [LocationFilterResult.Rejected] with the exact reason.
     */
    fun filter(reading: LocationReading): LocationFilterResult

    /**
     * Clears the previous accepted reading.
     * Call this before collecting a new independent location-observation session so data from an
     * old collection cannot influence duplicate, ordering, jitter, or speed checks.
     */
    fun reset()
}
