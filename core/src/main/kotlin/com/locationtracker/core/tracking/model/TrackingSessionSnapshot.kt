package com.locationtracker.core.tracking.model

/**
 * Constant-size summary of the current ride-processing state.
 * It excludes the route list so every location update remains O(1).
 *
 * @property acceptedPointCount number of readings accepted during this session.
 * @property totalDistanceMeters cumulative distance across accepted points.
 * @property currentSpeedMetersPerSecond speed associated with the newest accepted point.
 */
data class TrackingSessionSnapshot(
    val acceptedPointCount: Int = 0,
    val totalDistanceMeters: Float = 0f,
    val currentSpeedMetersPerSecond: Float = 0f,
    val peakSpeedMetersPerSecond: Float = 0f,
    val movingTimeMillis: Long = 0L,
    val lastPoint: TrackPoint? = null,
)
