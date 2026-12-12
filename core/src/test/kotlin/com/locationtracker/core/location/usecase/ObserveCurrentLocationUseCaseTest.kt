package com.locationtracker.core.location.usecase

import com.locationtracker.core.location.config.LocationConfiguration
import com.locationtracker.core.location.contract.CurrentLocationUpdateSource
import com.locationtracker.core.location.filter.ValidatingCurrentLocationFilter
import com.locationtracker.core.location.model.CurrentLocationState
import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.core.location.model.LocationSourceEvent
import com.locationtracker.core.location.usecase.ObserveCurrentLocationUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveCurrentLocationUseCaseTest {

    private val now = 1_000_000L

    @Test
    fun `valid provider event becomes available state`() = runBlocking {
        val useCase = useCaseWith(
            LocationSourceEvent.LocationChanged(reading()),
        )

        val states = useCase().toList()

        assertTrue(states.first() is CurrentLocationState.Locating)
        assertTrue(states.last() is CurrentLocationState.Available)
    }

    @Test
    fun `unavailable state retains last accepted fix`() = runBlocking {
        val useCase = useCaseWith(
            LocationSourceEvent.LocationChanged(reading()),
            LocationSourceEvent.AvailabilityChanged(isAvailable = false),
        )

        val states = useCase().toList()
        val unavailable = states.last() as CurrentLocationState.Unavailable

        assertEquals(reading(), unavailable.lastKnownFix?.reading)
    }

    @Test
    fun `stationary readings refresh an unavailable fix without moving the marker`() = runBlocking {
        val first = reading().copy(timestampMillis = now - 5_000L)
        val jitter = reading().copy(latitude = first.latitude + 0.000001)
        val useCase = useCaseWith(
            LocationSourceEvent.LocationChanged(first),
            LocationSourceEvent.AvailabilityChanged(isAvailable = false),
            LocationSourceEvent.LocationChanged(jitter),
        )

        val recovered = useCase().toList().last() as CurrentLocationState.Available
        assertEquals(first.latitude, recovered.fix.reading.latitude, 0.0)
        assertEquals(now, recovered.fix.reading.timestampMillis)
    }

    private fun useCaseWith(
        vararg events: LocationSourceEvent,
    ): ObserveCurrentLocationUseCase {
        val updateSource = object : CurrentLocationUpdateSource {
            override fun events(): Flow<LocationSourceEvent> = flowOf(*events)
        }
        val locationFilter = ValidatingCurrentLocationFilter(
            timeProvider = { now },
            configuration = LocationConfiguration(),
        )
        return ObserveCurrentLocationUseCase(updateSource, locationFilter)
    }

    private fun reading() = LocationReading(
        latitude = 12.864967,
        longitude = 77.655072,
        timestampMillis = now,
        accuracyMeters = 5f,
        speedMetersPerSecond = null,
    )
}
