package com.locationtracker.core.location.model

/**
 * Platform-independent measurement received from a location provider.
 * Android locations and future KMP provider values are mapped into this model before processing.
 *
 * @property latitude latitude in decimal degrees.
 * @property longitude longitude in decimal degrees.
 * @property timestampMillis provider timestamp in Unix milliseconds.
 * @property accuracyMeters estimated horizontal accuracy radius in meters.
 * @property speedMetersPerSecond provider speed when available; otherwise `null` so it can be
 * derived from consecutive accepted points.
 */
data class LocationReading(
    val latitude: Double,
    val longitude: Double,
    val timestampMillis: Long,
    val accuracyMeters: Float,
    val speedMetersPerSecond: Float?,
    val altitudeMeters: Double? = null,
    val bearingDegrees: Float? = null,
)
