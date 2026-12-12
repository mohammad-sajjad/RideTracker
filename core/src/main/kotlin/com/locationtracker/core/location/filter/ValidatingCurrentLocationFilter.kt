package com.locationtracker.core.location.filter

import com.locationtracker.core.common.TimeProvider
import com.locationtracker.core.common.calculateDistanceMeters
import com.locationtracker.core.location.config.LocationConfiguration
import com.locationtracker.core.location.contract.CurrentLocationFilter
import com.locationtracker.core.location.model.LocationFilterResult
import com.locationtracker.core.location.model.LocationQuality
import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.core.location.model.LocationRejectionReason
import kotlin.math.max

/**
 * Applies coordinate, accuracy, age, ordering, jitter, and speed validation to location readings.
 *
 * It is stateful because comparisons require the previous accepted reading. Create one instance
 * for the current-location observation scope and call [reset] before starting a fresh stream.
 *
 * @param timeProvider clock used to reject stale readings deterministically.
 * @param configuration shared thresholds controlling accuracy, age, jitter, and speed checks.
 */
class ValidatingCurrentLocationFilter(
    private val timeProvider: TimeProvider,
    private val configuration: LocationConfiguration,
) : CurrentLocationFilter {

    private var lastAcceptedReading: LocationReading? = null

    override fun filter(reading: LocationReading): LocationFilterResult {
        if (!reading.hasValidCoordinate()) {
            return rejected(LocationRejectionReason.InvalidCoordinate)
        }
        if (!reading.accuracyMeters.isFinite() || reading.accuracyMeters <= 0f) {
            return rejected(LocationRejectionReason.InvalidAccuracy)
        }
        if (reading.accuracyMeters > configuration.currentLocationMaxAccuracyMeters) {
            return rejected(LocationRejectionReason.PoorAccuracy)
        }
        if (isStale(reading)) {
            return rejected(LocationRejectionReason.Stale)
        }

        val previous = lastAcceptedReading
        if (previous != null) {
            validateAgainstPrevious(reading, previous)?.let { return it }
        }

        lastAcceptedReading = reading
        return LocationFilterResult.Accepted(
            reading = reading,
            quality = reading.accuracyMeters.toLocationQuality(),
        )
    }

    override fun reset() {
        lastAcceptedReading = null
    }

    private fun isStale(reading: LocationReading): Boolean {
        val ageMillis = timeProvider.currentTimeMillis() - reading.timestampMillis
        return ageMillis > configuration.currentLocationMaxAgeMillis
    }

    private fun validateAgainstPrevious(
        reading: LocationReading,
        previous: LocationReading,
    ): LocationFilterResult.Rejected? {
        if (reading.timestampMillis < previous.timestampMillis) {
            return rejected(LocationRejectionReason.OutOfOrder)
        }
        if (reading.timestampMillis == previous.timestampMillis) {
            return rejected(LocationRejectionReason.Duplicate)
        }

        val distanceMeters = calculateDistanceMeters(
            startLatitude = previous.latitude,
            startLongitude = previous.longitude,
            endLatitude = reading.latitude,
            endLongitude = reading.longitude,
        )
        val jitterRadiusMeters = max(
            configuration.minimumMovementMeters,
            minOf(previous.accuracyMeters, reading.accuracyMeters),
        )
        if (distanceMeters < jitterRadiusMeters) {
            return rejected(LocationRejectionReason.StationaryJitter)
        }

        val elapsedSeconds =
            (reading.timestampMillis - previous.timestampMillis) / MILLIS_PER_SECOND
        val speedMetersPerSecond = distanceMeters / elapsedSeconds
        if (speedMetersPerSecond > configuration.impossibleJumpSpeedMetersPerSecond) {
            return rejected(LocationRejectionReason.ImpossibleJump)
        }

        return null
    }

    private fun Float.toLocationQuality(): LocationQuality {
        return when {
            this <= configuration.excellentAccuracyMeters -> LocationQuality.Excellent
            this <= configuration.goodAccuracyMeters -> LocationQuality.Good
            else -> LocationQuality.Weak
        }
    }

    private fun rejected(reason: LocationRejectionReason) =
        LocationFilterResult.Rejected(reason)
}

private fun LocationReading.hasValidCoordinate(): Boolean {
    return latitude.isFinite() && longitude.isFinite() &&
        latitude in MIN_LATITUDE..MAX_LATITUDE &&
        longitude in MIN_LONGITUDE..MAX_LONGITUDE
}

private const val MILLIS_PER_SECOND = 1_000f
private const val MIN_LATITUDE = -90.0
private const val MAX_LATITUDE = 90.0
private const val MIN_LONGITUDE = -180.0
private const val MAX_LONGITUDE = 180.0
