package com.locationtracker.core.tracking.model

/** Result of processing one reading for an active tracking session. */
sealed interface TrackingProcessResult {
    data class Accepted(
        val point: TrackPoint,
        val snapshot: TrackingSessionSnapshot,
    ) : TrackingProcessResult

    data class Rejected(
        val reason: TrackingRejectionReason,
    ) : TrackingProcessResult
}
