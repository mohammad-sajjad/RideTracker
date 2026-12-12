package com.locationtracker.core.location.config

/**
 * Central policy for acquiring, validating, and processing location readings.
 *
 * The app composition root creates one instance and supplies it to Android request creation,
 * current-location filtering, and ride processing. Keeping these values here prevents behavior
 * from being hidden as magic constants inside implementations.
 *
 * @property updateIntervalMillis desired interval between regular provider updates.
 * @property minimumUpdateIntervalMillis fastest interval the app is willing to receive.
 * @property waitForAccurateLocation whether the provider should delay an initial inaccurate fix.
 * @property currentLocationMaxAccuracyMeters worst accuracy accepted for map display.
 * @property currentLocationMaxAgeMillis oldest reading accepted for map display.
 * @property trackingMaxAccuracyMeters worst accuracy accepted as part of a recorded ride.
 * @property trackingMaxAgeMillis oldest reading accepted while recording a ride.
 * @property minimumMovementMeters minimum displacement treated as real movement.
 * @property excellentAccuracyMeters upper accuracy limit for an excellent quality label.
 * @property goodAccuracyMeters upper accuracy limit for a good quality label.
 * @property suspiciousJumpSpeedMetersPerSecond speed requiring jump confirmation in ride logic.
 * @property impossibleJumpSpeedMetersPerSecond speed that cannot represent a valid reading.
 */
data class LocationConfiguration(
    val updateIntervalMillis: Long = 1_000L,
    val minimumUpdateIntervalMillis: Long = 1_000L,
    val waitForAccurateLocation: Boolean = true,
    val currentLocationMaxAccuracyMeters: Float = 50f,
    val currentLocationMaxAgeMillis: Long = 10_000L,
    val trackingMaxAccuracyMeters: Float = 25f,
    val trackingMaxAgeMillis: Long = 15_000L,
    val minimumMovementMeters: Float = 3f,
    val excellentAccuracyMeters: Float = 10f,
    val goodAccuracyMeters: Float = 25f,
    val suspiciousJumpSpeedMetersPerSecond: Float = 45f,
    val impossibleJumpSpeedMetersPerSecond: Float = 83.33f,
)
