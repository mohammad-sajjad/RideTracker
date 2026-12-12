package com.locationtracker.core.location.model

/** Explains why a current-location reading was not accepted for display. */
enum class LocationRejectionReason {
    InvalidCoordinate,
    InvalidAccuracy,
    PoorAccuracy,
    Stale,
    Duplicate,
    OutOfOrder,
    StationaryJitter,
    ImpossibleJump,
}
