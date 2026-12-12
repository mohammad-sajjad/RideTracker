package com.locationtracker.core.tracking.session

import com.locationtracker.core.common.TimeProvider
import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.core.tracking.contract.SessionIdGenerator
import com.locationtracker.core.tracking.contract.TrackingProcessor
import com.locationtracker.core.tracking.contract.TrackingSessionController
import com.locationtracker.core.tracking.model.StartTrackingResult
import com.locationtracker.core.tracking.model.TrackingProcessResult
import com.locationtracker.core.tracking.model.TrackingSessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Core implementation of tracking-session state transitions.
 * It delegates readings to [TrackingProcessor] and exposes lifecycle state through [StateFlow].
 * Android callbacks and foreground-service concerns remain outside the core module.
 *
 * @param processor validates readings and produces accepted ride points.
 * @param timeProvider supplies timestamps for lifecycle transitions.
 * @param sessionIdGenerator creates the identifier for each new session.
 */
class InMemoryTrackingSessionController(
    private val processor: TrackingProcessor,
    private val timeProvider: TimeProvider,
    private val sessionIdGenerator: SessionIdGenerator,
) : TrackingSessionController {

    private val _sessionState = MutableStateFlow<TrackingSessionState>(TrackingSessionState.Idle)
    override val sessionState: StateFlow<TrackingSessionState> = _sessionState.asStateFlow()

    override fun start(): StartTrackingResult {
        processor.reset()
        val startedAtMillis = timeProvider.currentTimeMillis()
        _sessionState.value = TrackingSessionState.Active(
            sessionId = sessionIdGenerator.generate(),
            snapshot = processor.snapshot(),
            startedAtMillis = startedAtMillis,
            lastSampleAtMillis = null,
        )
        return StartTrackingResult.Started
    }

    override fun pause() {
        val currentState = _sessionState.value as? TrackingSessionState.Active ?: return

        _sessionState.value = TrackingSessionState.Paused(
            sessionId = currentState.sessionId,
            snapshot = currentState.snapshot,
            startedAtMillis = currentState.startedAtMillis,
            pausedAtMillis = timeProvider.currentTimeMillis(),
            lastSampleAtMillis = currentState.lastSampleAtMillis,
        )
    }

    override fun resume() {
        val currentState = _sessionState.value as? TrackingSessionState.Paused ?: return
        processor.beginSegment()

        _sessionState.value = TrackingSessionState.Active(
            sessionId = currentState.sessionId,
            snapshot = currentState.snapshot,
            startedAtMillis = currentState.startedAtMillis,
            lastSampleAtMillis = currentState.lastSampleAtMillis,
        )
    }

    override fun stop() {
        processor.reset()
        _sessionState.value = TrackingSessionState.Idle
    }

    override fun submitLocation(reading: LocationReading): TrackingProcessResult? {
        val currentState = _sessionState.value as? TrackingSessionState.Active ?: return null
        val result = processor.process(reading)

        if (result is TrackingProcessResult.Accepted) {
            _sessionState.update {
                currentState.copy(
                    snapshot = result.snapshot,
                    lastSampleAtMillis = result.point.timestampMillis,
                )
            }
        }

        return result
    }
}
