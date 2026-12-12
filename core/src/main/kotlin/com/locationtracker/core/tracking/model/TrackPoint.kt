package com.locationtracker.core.tracking.model

/**
 * Accepted ride point enriched with incremental distance and speed values.
 * A persistence consumer will store each emitted point independently.
 *
 * @property latitude accepted latitude in decimal degrees.
 * @property longitude accepted longitude in decimal degrees.
 * @property timestampMillis time reported by the location provider.
 * @property accuracyMeters horizontal accuracy radius for diagnostics.
 * @property distanceFromPreviousMeters incremental distance from the prior accepted point.
 * @property totalDistanceMeters cumulative ride distance after accepting this point.
 * @property speedMetersPerSecond provider or derived speed at this point.
 */
data class TrackPoint(
    val latitude: Double,
    val longitude: Double,
    val timestampMillis: Long,
    val accuracyMeters: Float,
    val distanceFromPreviousMeters: Float,
    val totalDistanceMeters: Float,
    val speedMetersPerSecond: Float,
    val altitudeMeters: Double? = null,
    val bearingDegrees: Float? = null,
    val startsSegment: Boolean = false,
)
