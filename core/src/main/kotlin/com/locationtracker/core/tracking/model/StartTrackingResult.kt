package com.locationtracker.core.tracking.model

/** Outcome returned when a caller requests that tracking start. */
sealed interface StartTrackingResult {
    data object Started : StartTrackingResult

    data object MissingPermission : StartTrackingResult

    /** The foreground service could not start, or a recording is already running. */
    data object Unavailable : StartTrackingResult
}
