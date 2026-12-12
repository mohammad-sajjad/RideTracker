package com.locationtracker.core.tracking.session

import com.locationtracker.core.location.config.LocationConfiguration
import com.locationtracker.core.location.model.LocationReading
import com.locationtracker.core.tracking.model.TrackingProcessResult
import com.locationtracker.core.tracking.model.TrackingSessionState
import com.locationtracker.core.tracking.processor.FilteringTrackingProcessor
import com.locationtracker.core.tracking.session.InMemoryTrackingSessionController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryTrackingSessionControllerTest {

    @Test
    fun start_moves_session_to_active_state() {
        val controller = InMemoryTrackingSessionController(
            processor = FilteringTrackingProcessor(
                timeProvider = { 10_000L },
                configuration = LocationConfiguration(),
            ),
            timeProvider = { 10_000L },
            sessionIdGenerator = { "session-1" },
        )

        controller.start()

        val state = controller.sessionState.value
        assertTrue(state is TrackingSessionState.Active)

        state as TrackingSessionState.Active
        assertEquals("session-1", state.sessionId)
        assertEquals(10_000L, state.startedAtMillis)
        assertEquals(0, state.snapshot.acceptedPointCount)
    }

    @Test
    fun sample_is_ignored_when_session_is_not_active() {
        val controller = InMemoryTrackingSessionController(
            processor = FilteringTrackingProcessor(
                timeProvider = { 10_000L },
                configuration = LocationConfiguration(),
            ),
            timeProvider = { 10_000L },
            sessionIdGenerator = { "unused-session" },
        )

        val result = controller.submitLocation(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = null,
            ),
        )

        assertNull(result)
    }

    @Test
    fun accepted_sample_updates_active_session_snapshot() {
        val controller = InMemoryTrackingSessionController(
            processor = FilteringTrackingProcessor(
                timeProvider = { 10_000L },
                configuration = LocationConfiguration(),
            ),
            timeProvider = { 10_000L },
            sessionIdGenerator = { "session-2" },
        )

        controller.start()

        val result = controller.submitLocation(
            LocationReading(
                latitude = 12.864967,
                longitude = 77.655072,
                timestampMillis = 1_000L,
                accuracyMeters = 8f,
                speedMetersPerSecond = null,
            ),
        )

        assertTrue(result is TrackingProcessResult.Accepted)

        val state = controller.sessionState.value as TrackingSessionState.Active
        assertEquals(1, state.snapshot.acceptedPointCount)
        assertEquals(1_000L, state.lastSampleAtMillis)
    }

    @Test
    fun pause_and_resume_preserve_session_id_and_snapshot() {
        val controller = InMemoryTrackingSessionController(
            processor = FilteringTrackingProcessor(
                timeProvider = { 10_000L },
                configuration = LocationConfiguration(),
            ),
            timeProvider = { 15_000L },
            sessionIdGenerator = { "session-3" },
        )

        controller.start()
        controller.pause()

        val paused = controller.sessionState.value as TrackingSessionState.Paused
        assertEquals("session-3", paused.sessionId)
        assertEquals(15_000L, paused.pausedAtMillis)

        controller.resume()

        val resumed = controller.sessionState.value as TrackingSessionState.Active
        assertEquals("session-3", resumed.sessionId)
    }
}
