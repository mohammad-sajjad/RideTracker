package com.locationtracker.data.tracking.storage

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Query
import com.locationtracker.core.tracking.contract.RecordedTripSummary
import kotlinx.coroutines.flow.Flow
import androidx.room.RoomDatabase

@Entity(tableName = "recorded_points", primaryKeys = ["sessionId", "timestampMillis"])
internal data class RecordedPointEntity(
    val sessionId: String,
    val timestampMillis: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val speedMetersPerSecond: Float,
    val altitudeMeters: Double?,
    val bearingDegrees: Float?,
    val distanceFromPreviousMeters: Float,
    val totalDistanceMeters: Float,
    val startsSegment: Boolean,
)

@Dao
internal interface RecordedPointDao {
    @Insert
    suspend fun insert(point: RecordedPointEntity)

    @Query("SELECT * FROM recorded_points WHERE sessionId = :sessionId ORDER BY timestampMillis")
    suspend fun loadTripPoints(sessionId: String): List<RecordedPointEntity>

    @Query(
        """
        SELECT sessionId, MIN(timestampMillis) AS firstPointAtMillis, COUNT(*) AS pointCount,
               MAX(totalDistanceMeters) AS distanceMeters,
               MAX(speedMetersPerSecond) AS peakSpeedMetersPerSecond
        FROM recorded_points
        GROUP BY sessionId
        ORDER BY firstPointAtMillis DESC, sessionId DESC
        """,
    )
    fun observeTrips(): Flow<List<RecordedTripSummary>>
}

@Database(entities = [RecordedPointEntity::class], version = 1, exportSchema = false)
internal abstract class RecordedTripDatabase : RoomDatabase() {
    abstract fun points(): RecordedPointDao
}
