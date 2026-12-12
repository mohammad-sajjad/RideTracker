package com.locationtracker.core.tracking.model

/** Lifecycle state and current summary of a ride-tracking session. */
sealed interface TrackingSessionState {
    data object Idle : TrackingSessionState

    data class Active(
        val sessionId: String,
        val snapshot: TrackingSessionSnapshot,
        val startedAtMillis: Long,
        val lastSampleAtMillis: Long?,
    ) : TrackingSessionState

    data class Paused(
        val sessionId: String,
        val snapshot: TrackingSessionSnapshot,
        val startedAtMillis: Long,
        val pausedAtMillis: Long,
        val lastSampleAtMillis: Long?,
    ) : TrackingSessionState
}
