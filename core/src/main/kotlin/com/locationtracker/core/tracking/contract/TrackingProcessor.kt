package com.locationtracker.core.tracking.contract

import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.core.tracking.model.TrackingProcessResult
import com.locationtracker.core.tracking.model.TrackingSessionSnapshot

/**
 * Processes provider readings into ride points and an O(1) session summary.
 * Point persistence is outside this contract so the processor never retains a complete route.
 */
interface TrackingProcessor {
    /**
     * Validates and processes one reading without scanning previously accepted points.
     *
     * @param reading next provider reading for the active ride.
     * @return an accepted point and updated summary, or a rejection reason.
     */
    fun process(reading: LocationReading): TrackingProcessResult

    /**
     * Returns the current constant-size tracking summary.
     * The returned value never contains the complete route.
     */
    fun snapshot(): TrackingSessionSnapshot

    /** Clears the previous point, counters, distance, and speed before a new ride starts. */
    fun reset()

    /** Starts a new distance segment after a pause while retaining trip totals. */
    fun beginSegment()
}
