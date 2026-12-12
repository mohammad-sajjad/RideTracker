package com.locationtracker.data.tracking.storage

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.locationtracker.core.tracking.contract.TripHistoryRepository
import com.locationtracker.core.tracking.model.TrackPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** Persists GPS points in arrival order, off the location callback thread. */
class RecordedPointStore(context: Context) : TripHistoryRepository {
    private val database = Room.databaseBuilder(
        context.applicationContext,
        RecordedTripDatabase::class.java,
        "recorded-trips.db",
    ).build()
    private val queue = Channel<RecordedPointEntity>(Channel.UNLIMITED)

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            for (point in queue) {
                try {
                    database.points().insert(point)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (exception: Exception) {
                    Log.e("RecordedPointStore", "Trip point write failed", exception)
                }
            }
        }
    }

    override fun observeTrips() = database.points().observeTrips()

    override suspend fun loadTripPoints(sessionId: String): List<TrackPoint> =
        database.points().loadTripPoints(sessionId).map { point ->
            TrackPoint(
                latitude = point.latitude,
                longitude = point.longitude,
                timestampMillis = point.timestampMillis,
                accuracyMeters = point.accuracyMeters,
                distanceFromPreviousMeters = point.distanceFromPreviousMeters,
                totalDistanceMeters = point.totalDistanceMeters,
                speedMetersPerSecond = point.speedMetersPerSecond,
                altitudeMeters = point.altitudeMeters,
                bearingDegrees = point.bearingDegrees,
                startsSegment = point.startsSegment,
            )
        }

    fun record(sessionId: String, point: TrackPoint) {
        queue.trySend(
            RecordedPointEntity(
                sessionId = sessionId,
                timestampMillis = point.timestampMillis,
                latitude = point.latitude,
                longitude = point.longitude,
                accuracyMeters = point.accuracyMeters,
                speedMetersPerSecond = point.speedMetersPerSecond,
                altitudeMeters = point.altitudeMeters,
                bearingDegrees = point.bearingDegrees,
                distanceFromPreviousMeters = point.distanceFromPreviousMeters,
                totalDistanceMeters = point.totalDistanceMeters,
                startsSegment = point.startsSegment,
            ),
        )
    }
}
