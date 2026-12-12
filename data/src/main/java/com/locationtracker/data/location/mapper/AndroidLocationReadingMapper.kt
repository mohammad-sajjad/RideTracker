package com.locationtracker.data.location.mapper

import android.location.Location
import com.locationtracker.core.location.model.LocationReading

/** Converts Android [Location] values into platform-independent domain readings. */
class AndroidLocationReadingMapper {
    /**
     * Maps coordinates, timestamp, accuracy, and optional provider speed.
     *
     * @param location Android provider value received from Fused Location Provider.
     * @return equivalent platform-independent domain reading.
     */
    fun map(location: Location): LocationReading {
        return LocationReading(
            latitude = location.latitude,
            longitude = location.longitude,
            timestampMillis = location.time,
            accuracyMeters = location.accuracy,
            speedMetersPerSecond = location.speedOrNull(),
            altitudeMeters = location.altitude.takeIf { location.hasAltitude() && it.isFinite() },
            bearingDegrees = location.bearing.takeIf { location.hasBearing() && it in 0f..<360f },
        )
    }

    private fun Location.speedOrNull(): Float? {
        return if (hasSpeed()) speed else null
    }
}
