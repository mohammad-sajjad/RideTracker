package com.locationtracker.core.tracking.processor

import com.locationtracker.core.location.config.LocationConfiguration
import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.core.tracking.model.TrackingProcessResult
import com.locationtracker.core.tracking.model.TrackingRejectionReason
import com.locationtracker.core.tracking.processor.FilteringTrackingProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilteringTrackingProcessorTest {

    @Test
    fun poor_accuracy_sample_is_rejected() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 10_000L },
            configuration = LocationConfiguration(),
        )

        val result = processor.process(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 40f,
                speedMetersPerSecond = null,
            ),
        )

        assertTrue(result is TrackingProcessResult.Rejected)

        val rejected = result as TrackingProcessResult.Rejected
        assertEquals(TrackingRejectionReason.PoorAccuracy, rejected.reason)
    }

    @Test
    fun acceptable_accuracy_sample_is_still_accepted() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 10_000L },
            configuration = LocationConfiguration(),
        )

        val result = processor.process(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 12f,
                speedMetersPerSecond = null,
            ),
        )

        assertTrue(result is TrackingProcessResult.Accepted)
    }

    @Test
    fun first_sample_is_accepted_and_starts_session() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 10_000L },
            configuration = LocationConfiguration(),
        )

        val sample = LocationReading(
            latitude = 12.864967,
            longitude = 77.655072,
            timestampMillis = 1_000L,
            accuracyMeters = 8f,
            speedMetersPerSecond = null,
        )

        val result = processor.process(sample)

        assertTrue(result is TrackingProcessResult.Accepted)

        val accepted = result as TrackingProcessResult.Accepted
        assertEquals(0f, accepted.point.distanceFromPreviousMeters)
        assertEquals(0f, accepted.point.totalDistanceMeters)
        assertEquals(1, accepted.snapshot.acceptedPointCount)
        assertEquals(0f, accepted.snapshot.currentSpeedMetersPerSecond)
    }

    @Test
    fun duplicate_timestamp_is_rejected() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 10_000L },
            configuration = LocationConfiguration(),
        )

        processor.process(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = null,
            ),
        )

        val result = processor.process(
            LocationReading(
                latitude = 12.865000,
                longitude = 77.655100,
                timestampMillis = 1_000L,
                accuracyMeters = 7f,
                speedMetersPerSecond = null,
            ),
        )

        assertTrue(result is TrackingProcessResult.Rejected)

        val rejected = result as TrackingProcessResult.Rejected
        assertEquals(TrackingRejectionReason.Duplicate, rejected.reason)
    }

    @Test
    fun older_timestamp_is_rejected() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 10_000L },
            configuration = LocationConfiguration(),
        )

        processor.process(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 2_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = null,
            ),
        )

        val result = processor.process(
            LocationReading(
                latitude = 12.865000,
                longitude = 77.655100,
                timestampMillis = 1_500L,
                accuracyMeters = 7f,
                speedMetersPerSecond = null,
            ),
        )

        assertTrue(result is TrackingProcessResult.Rejected)

        val rejected = result as TrackingProcessResult.Rejected
        assertEquals(TrackingRejectionReason.OutOfOrder, rejected.reason)
    }

    @Test
    fun second_valid_sample_adds_distance_and_updates_snapshot() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 10_000L },
            configuration = LocationConfiguration(),
        )

        processor.process(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = 2.5f,
            ),
        )

        val result = processor.process(
            LocationReading(
                latitude = 12.865410,
                longitude = 77.655510,
                timestampMillis = 2_000L,
                accuracyMeters = 7f,
                speedMetersPerSecond = 3.2f,
            ),
        )

        assertTrue(result is TrackingProcessResult.Accepted)

        val accepted = result as TrackingProcessResult.Accepted
        assertTrue(accepted.point.distanceFromPreviousMeters > 0f)
        assertEquals(2, accepted.snapshot.acceptedPointCount)
        assertEquals(
            accepted.point.totalDistanceMeters,
            accepted.snapshot.totalDistanceMeters,
        )
        assertEquals(3.2f, accepted.snapshot.currentSpeedMetersPerSecond)
    }

    @Test
    fun reset_clears_snapshot() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 10_000L },
            configuration = LocationConfiguration(),
        )

        processor.process(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = 2f,
            ),
        )

        processor.reset()

        val snapshot = processor.snapshot()

        assertEquals(0, snapshot.acceptedPointCount)
        assertEquals(0f, snapshot.totalDistanceMeters)
        assertEquals(0f, snapshot.currentSpeedMetersPerSecond)
    }

    @Test
    fun stale_sample_is_rejected() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 20_000L },
            configuration = LocationConfiguration(),
        )

        val firstResult = processor.process(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = null,
            ),
        )

        assertTrue(firstResult is TrackingProcessResult.Accepted)

        val result = processor.process(
            LocationReading(
                latitude = 12.865100,
                longitude = 77.655210,
                timestampMillis = 2_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = null,
            ),
        )

        assertTrue(result is TrackingProcessResult.Rejected)

        val rejected = result as TrackingProcessResult.Rejected
        assertEquals(TrackingRejectionReason.Stale, rejected.reason)
    }

    @Test
    fun suspicious_jump_is_rejected_from_derived_speed() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 10_000L },
            configuration = LocationConfiguration(),
        )

        processor.process(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = null,
            ),
        )

        val result = processor.process(
            LocationReading(
                latitude = 12.865367,
                longitude = 77.655472,
                timestampMillis = 2_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = null,
            ),
        )

        assertTrue(result is TrackingProcessResult.Rejected)

        val rejected = result as TrackingProcessResult.Rejected
        assertEquals(TrackingRejectionReason.SuspiciousJump, rejected.reason)
    }

    @Test
    fun impossible_jump_is_rejected_from_reported_speed() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 10_000L },
            configuration = LocationConfiguration(),
        )

        processor.process(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = null,
            ),
        )

        val result = processor.process(
            LocationReading(
                latitude = 12.865100,
                longitude = 77.655210,
                timestampMillis = 2_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = 100f,
            ),
        )

        assertTrue(result is TrackingProcessResult.Rejected)

        val rejected = result as TrackingProcessResult.Rejected
        assertEquals(TrackingRejectionReason.ImpossibleJump, rejected.reason)
    }

    @Test
    fun gpsJitterDoesNotAddDistanceAndResumeStartsANewSegment() {
        val processor = FilteringTrackingProcessor(
            timeProvider = { 5_000L },
            configuration = LocationConfiguration(),
        )
        fun sample(longitude: Double, timestamp: Long) =
            LocationReading(0.0, longitude, timestamp, 5f, null)

        processor.process(sample(0.0, 1_000L))
        processor.process(sample(0.00001, 2_000L))
        assertEquals(0f, processor.snapshot().totalDistanceMeters)

        val moving = processor.process(sample(0.00007, 3_000L)) as TrackingProcessResult.Accepted
        assertTrue(moving.snapshot.totalDistanceMeters > 0f)
        assertTrue(moving.snapshot.peakSpeedMetersPerSecond > 0f)
        assertEquals(1_000L, moving.snapshot.movingTimeMillis)

        processor.beginSegment()
        val resumed = processor.process(sample(0.002, 4_000L)) as TrackingProcessResult.Accepted
        assertTrue(resumed.point.startsSegment)
        assertEquals(moving.snapshot.totalDistanceMeters, resumed.snapshot.totalDistanceMeters)
    }
}
