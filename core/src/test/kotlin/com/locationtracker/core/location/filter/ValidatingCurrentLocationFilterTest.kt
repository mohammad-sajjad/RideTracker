package com.locationtracker.core.location.filter

import com.locationtracker.core.location.config.LocationConfiguration
import com.locationtracker.core.location.filter.ValidatingCurrentLocationFilter
import com.locationtracker.core.location.model.LocationFilterResult
import com.locationtracker.core.location.model.LocationQuality
import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.core.location.model.LocationRejectionReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatingCurrentLocationFilterTest {

    private val now = 1_000_000L
    private val locationFilter = ValidatingCurrentLocationFilter(
        timeProvider = { now },
        configuration = LocationConfiguration(),
    )

    @Test
    fun `valid accurate fix is accepted`() {
        val result = locationFilter.filter(reading(accuracyMeters = 8f))

        assertTrue(result is LocationFilterResult.Accepted)
        assertEquals(LocationQuality.Excellent, (result as LocationFilterResult.Accepted).quality)
    }

    @Test
    fun `stale first fix is rejected`() {
        val result = locationFilter.filter(reading(timestampMillis = now - 10_001L))

        assertEquals(
            LocationRejectionReason.Stale,
            (result as LocationFilterResult.Rejected).reason,
        )
    }

    @Test
    fun `poor accuracy fix is rejected`() {
        val result = locationFilter.filter(reading(accuracyMeters = 51f))

        assertEquals(
            LocationRejectionReason.PoorAccuracy,
            (result as LocationFilterResult.Rejected).reason,
        )
    }

    @Test
    fun `small movement inside accuracy radius is rejected as jitter`() {
        locationFilter.filter(reading(timestampMillis = now - 1_000L))

        val result = locationFilter.filter(
            reading(
                latitude = 12.864976,
                timestampMillis = now,
            ),
        )

        assertEquals(
            LocationRejectionReason.StationaryJitter,
            (result as LocationFilterResult.Rejected).reason,
        )
    }

    @Test
    fun `impossible jump is rejected`() {
        locationFilter.filter(reading(timestampMillis = now - 1_000L))

        val result = locationFilter.filter(
            reading(
                latitude = 13.864967,
                timestampMillis = now,
            ),
        )

        assertEquals(
            LocationRejectionReason.ImpossibleJump,
            (result as LocationFilterResult.Rejected).reason,
        )
    }

    private fun reading(
        latitude: Double = 12.864967,
        longitude: Double = 77.655072,
        timestampMillis: Long = now,
        accuracyMeters: Float = 5f,
    ) = LocationReading(
        latitude = latitude,
        longitude = longitude,
        timestampMillis = timestampMillis,
        accuracyMeters = accuracyMeters,
        speedMetersPerSecond = null,
    )
}
