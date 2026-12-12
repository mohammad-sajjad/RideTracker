package com.locationtracker.core.tracking.model

/** Explains why a reading was excluded from a tracked ride. */
enum class TrackingRejectionReason {
    Duplicate,
    PoorAccuracy,
    Stale,
    OutOfOrder,
    SuspiciousJump,
    ImpossibleJump,
}
