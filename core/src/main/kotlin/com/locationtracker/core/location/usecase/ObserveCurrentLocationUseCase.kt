package com.locationtracker.core.location.usecase

import com.locationtracker.core.location.contract.CurrentLocationFilter
import com.locationtracker.core.location.contract.CurrentLocationUpdateSource
import com.locationtracker.core.location.model.CurrentLocationFix
import com.locationtracker.core.location.model.CurrentLocationState
import com.locationtracker.core.location.model.LocationFilterResult
import com.locationtracker.core.location.model.LocationRejectionReason
import com.locationtracker.core.location.model.LocationSourceEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Coordinates the raw location source and location filter into UI-ready domain states.
 *
 * The ViewModel invokes this use case after permission is granted. Collection emits locating,
 * available, unavailable, or failed states while retaining the last accepted fix when useful.
 */
class ObserveCurrentLocationUseCase(
    private val updateSource: CurrentLocationUpdateSource,
    private val locationFilter: CurrentLocationFilter,
) {
    /**
     * Starts a cold location-observation flow for the collecting caller.
     * Every new collection resets filter history, emits [CurrentLocationState.Locating], and then
     * translates source events into domain states. Cancelling the collector stops observation.
     *
     * @return location states suitable for mapping by the presentation layer.
     */
    operator fun invoke(): Flow<CurrentLocationState> = flow {
        var lastKnownFix: CurrentLocationFix? = null
        locationFilter.reset()
        emit(CurrentLocationState.Locating())

        try {
            updateSource.events().collect { event ->
                when (event) {
                    is LocationSourceEvent.AvailabilityChanged -> {
                        if (event.isAvailable) {
                            emit(CurrentLocationState.Locating(lastKnownFix))
                        } else {
                            emit(CurrentLocationState.Unavailable(lastKnownFix))
                        }
                    }
                    is LocationSourceEvent.LocationChanged -> {
                        when (val result = locationFilter.filter(event.reading)) {
                            is LocationFilterResult.Accepted -> {
                                val fix = CurrentLocationFix(result.reading, result.quality)
                                lastKnownFix = fix
                                emit(CurrentLocationState.Available(fix))
                            }
                            is LocationFilterResult.Rejected -> {
                                val prior = lastKnownFix
                                if (result.reason == LocationRejectionReason.StationaryJitter && prior != null &&
                                    event.reading.timestampMillis > prior.reading.timestampMillis
                                ) {
                                    // Refresh the fix without moving the marker within the GPS noise radius.
                                    val refreshed = prior.copy(reading = prior.reading.copy(
                                        timestampMillis = event.reading.timestampMillis,
                                    ))
                                    lastKnownFix = refreshed
                                    emit(CurrentLocationState.Available(refreshed))
                                }
                            }
                        }
                    }
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            emit(CurrentLocationState.Failed(lastKnownFix))
        }
    }
}
