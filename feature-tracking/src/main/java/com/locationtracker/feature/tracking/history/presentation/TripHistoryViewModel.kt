package com.locationtracker.feature.tracking.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.locationtracker.core.tracking.contract.RecordedTripSummary
import com.locationtracker.core.tracking.contract.EndpointAddressResolver
import com.locationtracker.core.tracking.contract.TripHistoryRepository
import com.locationtracker.core.tracking.model.TrackPoint
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

internal sealed interface TripHistoryState {
    data object Loading : TripHistoryState
    data object Failed : TripHistoryState
    data class Loaded(val trips: List<RecordedTripSummary>) : TripHistoryState
}

internal class TripHistoryViewModel(
    private val repository: TripHistoryRepository,
    private val addressResolver: EndpointAddressResolver,
) : ViewModel() {
    private val refresh = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = refresh.flatMapLatest {
        repository.observeTrips()
            .map<List<RecordedTripSummary>, TripHistoryState> { TripHistoryState.Loaded(it) }
            .onStart { emit(TripHistoryState.Loading) }
            .catch { emit(TripHistoryState.Failed) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), TripHistoryState.Loading)

    fun tripDetails(sessionId: String) = flow<TripDetailState> {
        val points = repository.loadTripPoints(sessionId)
        val first = points.firstOrNull()
        if (first == null) {
            emit(TripDetailState.Unavailable)
            return@flow
        }
        val last = points.last()
        emit(TripDetailState.Loaded(points, resolvingAddresses = true))
        // The lookup needs only the trip endpoints. Samples and trip statistics stay local.
        val (start, end) = coroutineScope {
            val startAddress = async { resolveAddress(first) }
            val endAddress = if (first.latitude == last.latitude && first.longitude == last.longitude) {
                startAddress
            } else {
                async { resolveAddress(last) }
            }
            startAddress.await() to endAddress.await()
        }
        emit(TripDetailState.Loaded(points, start, end))
    }.catch { emit(TripDetailState.Unavailable) }

    private suspend fun resolveAddress(point: TrackPoint): String? = try {
        withTimeoutOrNull(8_000L) {
            addressResolver.resolve(point.latitude, point.longitude)
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        null
    }

    fun retry() {
        refresh.value++
    }
}

internal sealed interface TripDetailState {
    data object Loading : TripDetailState
    data object Unavailable : TripDetailState
    data class Loaded(
        val points: List<TrackPoint>,
        val startAddress: String? = null,
        val endAddress: String? = null,
        val resolvingAddresses: Boolean = false,
    ) : TripDetailState
}
