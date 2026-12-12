package com.locationtracker.data.location.source

import android.annotation.SuppressLint
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationAvailability
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.locationtracker.core.location.contract.CurrentLocationUpdateSource
import com.locationtracker.core.location.model.LocationSourceEvent
import com.locationtracker.data.location.mapper.AndroidLocationReadingMapper
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Adapts Google Fused Location Provider callbacks into the core location-event flow.
 *
 * The feature collects [events] only after runtime permission is granted. Cancelling collection
 * removes the callback, preventing background updates and lifecycle leaks.
 *
 * @param fusedLocationClient Google Play Services client used to receive updates.
 * @param locationReadingMapper converts Android locations before they cross into core.
 * @param locationRequest immutable provider request built by the app composition root.
 */
class FusedCurrentLocationUpdateSource(
    private val fusedLocationClient: FusedLocationProviderClient,
    private val locationReadingMapper: AndroidLocationReadingMapper,
    private val locationRequest: LocationRequest,
) : CurrentLocationUpdateSource {

    @SuppressLint("MissingPermission")
    override fun events(): Flow<LocationSourceEvent> = callbackFlow {
        val callback = object : LocationCallback() {
            override fun onLocationAvailability(availability: LocationAvailability) {
                trySend(
                    LocationSourceEvent.AvailabilityChanged(
                        isAvailable = availability.isLocationAvailable,
                    ),
                )
            }

            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    trySend(
                        LocationSourceEvent.LocationChanged(
                            reading = locationReadingMapper.map(location),
                        ),
                    )
                }
            }
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            location?.let {
                trySend(
                    LocationSourceEvent.LocationChanged(
                        reading = locationReadingMapper.map(it),
                    ),
                )
            }
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            callback,
            Looper.getMainLooper(),
        ).addOnFailureListener(::close)

        awaitClose {
            fusedLocationClient.removeLocationUpdates(callback)
        }
    }
}
