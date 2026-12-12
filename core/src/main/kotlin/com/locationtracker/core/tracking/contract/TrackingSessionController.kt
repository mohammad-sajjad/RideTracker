package com.locationtracker.core.tracking.contract

import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.core.tracking.model.StartTrackingResult
import com.locationtracker.core.tracking.model.TrackingProcessResult
import com.locationtracker.core.tracking.model.TrackingSessionState
import kotlinx.coroutines.flow.StateFlow

/**
 * Controls the lifecycle of one ride-tracking session.
 * UI or a foreground service uses this contract instead of calling the processor directly.
 */
interface TrackingSessionController {
    /** Observable lifecycle and constant-size summary state for the current session. */
    val sessionState: StateFlow<TrackingSessionState>

    /**
     * Starts a fresh session and resets previous in-memory processing state.
     *
     * @return [StartTrackingResult.Started] when tracking begins, or another result explaining why
     * it could not begin.
     */
    fun start(): StartTrackingResult

    /** Temporarily prevents new readings from being processed while preserving session state. */
    fun pause()

    /** Continues a previously paused session; calling it in another state has no effect. */
    fun resume()

    /** Ends the current session, resets processing state, and returns the controller to idle. */
    fun stop()

    /**
     * Sends a reading to the processor only while the session is active.
     *
     * @param reading reading supplied by the active location provider.
     * @return processing result when active, or `null` when idle or paused.
     */
    fun submitLocation(reading: LocationReading): TrackingProcessResult?
}
