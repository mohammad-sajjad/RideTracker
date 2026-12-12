package com.locationtracker.core.tracking.processor

import com.locationtracker.core.common.TimeProvider
import com.locationtracker.core.common.calculateDistanceMeters
import com.locationtracker.core.location.config.LocationConfiguration
import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.core.tracking.contract.TrackingProcessor
import com.locationtracker.core.tracking.model.TrackPoint
import com.locationtracker.core.tracking.model.TrackingProcessResult
import com.locationtracker.core.tracking.model.TrackingRejectionReason
import com.locationtracker.core.tracking.model.TrackingSessionSnapshot

/**
 * Converts readings into accepted ride points using constant-time validation and calculations.
 *
 * Only the latest sample, movement anchor, and fixed-size summary are retained. Callers consume each
 * accepted point from [TrackingProcessResult.Accepted] and persist it incrementally.
 *
 * @param timeProvider clock used for stale-reading validation.
 * @param configuration shared accuracy, age, and speed policies.
 */
class FilteringTrackingProcessor(
    private val timeProvider: TimeProvider,
    private val configuration: LocationConfiguration,
) : TrackingProcessor {

    private var lastAcceptedPoint: TrackPoint? = null
    private var movementAnchor: TrackPoint? = null
    private var currentSnapshot = TrackingSessionSnapshot()

    override fun process(reading: LocationReading): TrackingProcessResult {
        if (reading.accuracyMeters > configuration.trackingMaxAccuracyMeters) {
            return TrackingProcessResult.Rejected(
                reason = TrackingRejectionReason.PoorAccuracy,
            )
        }

        val previousPoint = lastAcceptedPoint

        if (previousPoint != null) {
            val readingAgeMillis = timeProvider.currentTimeMillis() - reading.timestampMillis
            if (readingAgeMillis > configuration.trackingMaxAgeMillis) {
                return TrackingProcessResult.Rejected(
                    reason = TrackingRejectionReason.Stale,
                )
            }
        }

        if (previousPoint != null) {
            if (reading.timestampMillis < previousPoint.timestampMillis) {
                return TrackingProcessResult.Rejected(
                    reason = TrackingRejectionReason.OutOfOrder,
                )
            }

            if (reading.timestampMillis == previousPoint.timestampMillis) {
                return TrackingProcessResult.Rejected(
                    reason = TrackingRejectionReason.Duplicate,
                )
            }
        }

        val anchor = movementAnchor
        val displacementMeters = if (anchor == null) {
            0f
        } else {
            calculateDistanceMeters(
                startLatitude = anchor.latitude,
                startLongitude = anchor.longitude,
                endLatitude = reading.latitude,
                endLongitude = reading.longitude,
            )
        }

        // Keep the anchor through small GPS fluctuations so slow movement can accumulate.
        val distanceFromPreviousMeters =
            displacementMeters.takeIf { it >= configuration.minimumMovementMeters } ?: 0f
        val anchorTimeMillis = if (anchor != null && distanceFromPreviousMeters > 0f) {
            reading.timestampMillis - anchor.timestampMillis
        } else {
            0L
        }
        val reportedSpeed = reading.speedMetersPerSecond?.takeIf { it.isFinite() && it >= 0f }
        val speedMetersPerSecond = reportedSpeed ?: if (anchorTimeMillis > 0L) {
            distanceFromPreviousMeters / (anchorTimeMillis / MILLIS_PER_SECOND)
        } else {
            0f
        }

        if (speedMetersPerSecond > configuration.impossibleJumpSpeedMetersPerSecond) {
            return TrackingProcessResult.Rejected(
                reason = TrackingRejectionReason.ImpossibleJump,
            )
        }

        if (speedMetersPerSecond > configuration.suspiciousJumpSpeedMetersPerSecond) {
            return TrackingProcessResult.Rejected(
                reason = TrackingRejectionReason.SuspiciousJump,
            )
        }

        val movementTimeMillis = if (previousPoint != null && distanceFromPreviousMeters > 0f) {
            reading.timestampMillis - previousPoint.timestampMillis
        } else {
            0L
        }
        val totalDistanceMeters = currentSnapshot.totalDistanceMeters + distanceFromPreviousMeters

        val acceptedPoint = TrackPoint(
            latitude = reading.latitude,
            longitude = reading.longitude,
            timestampMillis = reading.timestampMillis,
            accuracyMeters = reading.accuracyMeters,
            distanceFromPreviousMeters = distanceFromPreviousMeters,
            totalDistanceMeters = totalDistanceMeters,
            speedMetersPerSecond = speedMetersPerSecond,
            altitudeMeters = reading.altitudeMeters,
            bearingDegrees = reading.bearingDegrees,
            startsSegment = anchor == null,
        )

        val updatedSnapshot = TrackingSessionSnapshot(
            acceptedPointCount = currentSnapshot.acceptedPointCount + 1,
            totalDistanceMeters = totalDistanceMeters,
            currentSpeedMetersPerSecond = acceptedPoint.speedMetersPerSecond,
            peakSpeedMetersPerSecond = maxOf(currentSnapshot.peakSpeedMetersPerSecond, speedMetersPerSecond),
            movingTimeMillis = currentSnapshot.movingTimeMillis + movementTimeMillis,
            lastPoint = acceptedPoint,
        )

        if (anchor == null || distanceFromPreviousMeters > 0f) movementAnchor = acceptedPoint
        lastAcceptedPoint = acceptedPoint
        currentSnapshot = updatedSnapshot

        return TrackingProcessResult.Accepted(
            point = acceptedPoint,
            snapshot = updatedSnapshot,
        )
    }

    override fun snapshot(): TrackingSessionSnapshot {
        return currentSnapshot
    }

    override fun beginSegment() {
        movementAnchor = null
    }

    override fun reset() {
        beginSegment()
        lastAcceptedPoint = null
        currentSnapshot = TrackingSessionSnapshot()
    }

}

private const val MILLIS_PER_SECOND = 1_000f
