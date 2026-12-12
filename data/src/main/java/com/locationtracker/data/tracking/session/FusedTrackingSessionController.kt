package com.locationtracker.data.tracking.session

import android.annotation.SuppressLint
import android.os.Looper
import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.data.location.mapper.AndroidLocationReadingMapper
import com.locationtracker.data.location.permission.LocationPermissionChecker
import com.locationtracker.core.tracking.model.StartTrackingResult
import com.locationtracker.core.tracking.model.TrackingProcessResult
import com.locationtracker.core.tracking.contract.TrackingSessionController
import com.locationtracker.core.tracking.model.TrackingSessionState
import com.locationtracker.data.tracking.storage.RecordedPointStore
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import kotlinx.coroutines.flow.StateFlow

/**
 * Connects Fused Location Provider updates to the core tracking-session controller.
 *
 * This Android decorator owns callback registration and permission verification. The delegated
 * core controller remains responsible for session transitions and reading processing.
 *
 * @param fusedLocationProviderClient client used to start and stop provider callbacks.
 * @param locationPermissionChecker protects provider calls from missing runtime permission.
 * @param locationReadingMapper converts Android locations into core readings.
 * @param sessionController core controller receiving readings and managing session state.
 * @param locationRequest provider request shared with current-location acquisition.
 */
class FusedTrackingSessionController(
    private val fusedLocationProviderClient: FusedLocationProviderClient,
    private val locationPermissionChecker: LocationPermissionChecker,
    private val locationReadingMapper: AndroidLocationReadingMapper,
    private val sessionController: TrackingSessionController,
    private val locationRequest: LocationRequest,
    private val recordedPoints: RecordedPointStore,
) : TrackingSessionController {

    override val sessionState: StateFlow<TrackingSessionState>
        get() = sessionController.sessionState

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult) {
            locationResult.locations.forEach { location ->
                val reading = locationReadingMapper.map(location)
                submitLocation(reading)
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun start(): StartTrackingResult {
        if (!locationPermissionChecker.isLocationPermissionGranted()) {
            return StartTrackingResult.MissingPermission
        }

        val result = sessionController.start()
        if (result != StartTrackingResult.Started) return result

        // Start with the live callback so a cached point cannot seed a new trip.
        fusedLocationProviderClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper(),
        )

        return result
    }

    override fun pause() {
        fusedLocationProviderClient.removeLocationUpdates(locationCallback)
        sessionController.pause()
    }

    @SuppressLint("MissingPermission")
    override fun resume() {
        if (sessionState.value !is TrackingSessionState.Paused ||
            !locationPermissionChecker.isLocationPermissionGranted()
        ) return
        sessionController.resume()
        fusedLocationProviderClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper(),
        )
    }

    override fun stop() {
        fusedLocationProviderClient.removeLocationUpdates(locationCallback)
        sessionController.stop()
    }

    override fun submitLocation(reading: LocationReading): TrackingProcessResult? {
        val active = sessionState.value as? TrackingSessionState.Active ?: return null
        val result = sessionController.submitLocation(reading)
        if (result is TrackingProcessResult.Accepted) {
            recordedPoints.record(active.sessionId, result.point)
        }
        return result
    }
}
