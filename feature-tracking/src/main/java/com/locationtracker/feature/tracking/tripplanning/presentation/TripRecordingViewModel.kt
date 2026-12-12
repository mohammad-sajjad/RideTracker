package com.locationtracker.feature.tracking.tripplanning.presentation

import androidx.lifecycle.ViewModel
import com.locationtracker.core.tracking.contract.TrackingSessionController
import com.locationtracker.core.tracking.model.StartTrackingResult
import com.locationtracker.core.tracking.model.TrackingSessionSnapshot
import com.locationtracker.core.tracking.model.TrackingSessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Controls recording independently of the planned route and retains the last trip summary. */
internal class TripRecordingViewModel(
    private val controller: TrackingSessionController,
) : ViewModel() {
    val session = controller.sessionState
    private val _completed = MutableStateFlow<TrackingSessionSnapshot?>(null)
    val completed = _completed.asStateFlow()
    private val _startFailed = MutableStateFlow(false)
    val startFailed = _startFailed.asStateFlow()

    fun start(): Boolean {
        if (session.value != TrackingSessionState.Idle) return false
        val started = controller.start() == StartTrackingResult.Started
        _startFailed.value = !started
        if (started) _completed.value = null
        return started
    }

    fun pauseOrResume() {
        when (session.value) {
            is TrackingSessionState.Active -> controller.pause()
            is TrackingSessionState.Paused -> controller.resume()
            TrackingSessionState.Idle -> Unit
        }
    }

    fun stop() {
        _completed.value = when (val current = session.value) {
            is TrackingSessionState.Active -> current.snapshot
            is TrackingSessionState.Paused -> current.snapshot
            TrackingSessionState.Idle -> return
        }
        controller.stop()
    }

}
