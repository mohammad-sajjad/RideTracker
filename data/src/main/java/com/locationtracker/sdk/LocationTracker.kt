package com.locationtracker.sdk

import android.content.Context
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.locationtracker.core.location.config.LocationConfiguration
import com.locationtracker.core.location.filter.ValidatingCurrentLocationFilter
import com.locationtracker.core.location.usecase.ObserveCurrentLocationUseCase
import com.locationtracker.core.tracking.contract.TrackingSessionController
import com.locationtracker.core.tracking.contract.TripHistoryRepository
import com.locationtracker.core.tracking.processor.FilteringTrackingProcessor
import com.locationtracker.core.tracking.session.InMemoryTrackingSessionController
import com.locationtracker.data.common.SystemTimeProvider
import com.locationtracker.data.location.mapper.AndroidLocationReadingMapper
import com.locationtracker.data.location.permission.AndroidLocationPermissionChecker
import com.locationtracker.data.location.source.FusedCurrentLocationUpdateSource
import com.locationtracker.data.tracking.session.ForegroundRecordingController
import com.locationtracker.data.tracking.session.FusedTrackingSessionController
import com.locationtracker.data.tracking.session.TimestampSessionIdGenerator
import com.locationtracker.data.tracking.storage.RecordedPointStore

/**
 * Android entry point for live location, recording, and local history.
 * Keep one instance for the host application. The host requests runtime location permission
 * from a visible screen. Call [newRecorder] on the main thread to access the shared recorder.
 */
class LocationTracker(
    context: Context,
    private val configuration: LocationConfiguration = LocationConfiguration(),
) {
    private val applicationContext = context.applicationContext
    private val clock = SystemTimeProvider()
    private val client = LocationServices.getFusedLocationProviderClient(applicationContext)
    private val mapper = AndroidLocationReadingMapper()
    private val permissions = AndroidLocationPermissionChecker(applicationContext)
    private val points = RecordedPointStore(applicationContext)
    private val request = LocationRequest.Builder(
        Priority.PRIORITY_HIGH_ACCURACY,
        configuration.updateIntervalMillis,
    ).setMinUpdateIntervalMillis(configuration.minimumUpdateIntervalMillis)
        .setWaitForAccurateLocation(configuration.waitForAccurateLocation)
        .build()

    /** Saved recordings stored privately by the host app. */
    val tripHistory: TripHistoryRepository get() = points

    /** Creates an independent observer. Use one collector per observer. */
    fun newLocationObserver(): ObserveCurrentLocationUseCase = ObserveCurrentLocationUseCase(
        updateSource = FusedCurrentLocationUpdateSource(client, mapper, request),
        locationFilter = ValidatingCurrentLocationFilter(clock, configuration),
    )

    private val recorder: TrackingSessionController by lazy {
        ForegroundRecordingController(
            applicationContext,
            FusedTrackingSessionController(
                fusedLocationProviderClient = client,
                locationPermissionChecker = permissions,
                locationReadingMapper = mapper,
                locationRequest = request,
                recordedPoints = points,
                sessionController = InMemoryTrackingSessionController(
                    processor = FilteringTrackingProcessor(clock, configuration),
                    timeProvider = clock,
                    sessionIdGenerator = TimestampSessionIdGenerator(clock),
                ),
            ),
        )
    }

    /** Accesses the app's recorder. Start it from a visible screen and stop it explicitly. */
    fun newRecorder(): TrackingSessionController = recorder
}
