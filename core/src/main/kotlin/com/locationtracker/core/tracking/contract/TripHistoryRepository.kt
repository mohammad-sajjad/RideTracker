package com.locationtracker.core.tracking.contract

import com.locationtracker.core.tracking.model.TrackPoint
import kotlinx.coroutines.flow.Flow

data class RecordedTripSummary(
    val sessionId: String,
    val firstPointAtMillis: Long,
    val pointCount: Int,
    val distanceMeters: Float,
    val peakSpeedMetersPerSecond: Float,
)

interface TripHistoryRepository {
    /** Observes recordings with saved GPS points, newest first. */
    fun observeTrips(): Flow<List<RecordedTripSummary>>

    /** Loads the saved points for a single trip in timestamp order. */
    suspend fun loadTripPoints(sessionId: String): List<TrackPoint>
}

/** Optional place lookup used by a host that chooses to resolve recorded coordinates. */
fun interface EndpointAddressResolver {
    suspend fun resolve(latitude: Double, longitude: Double): String?
}
