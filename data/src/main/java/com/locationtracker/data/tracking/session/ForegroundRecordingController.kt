package com.locationtracker.data.tracking.session

import android.content.Context
import android.content.Intent
import androidx.annotation.MainThread
import androidx.core.content.ContextCompat
import com.locationtracker.core.tracking.contract.TrackingSessionController
import com.locationtracker.core.tracking.model.StartTrackingResult
import java.util.UUID

/** Keeps one recording alive independently of the host screen or Activity. */
internal class ForegroundRecordingController(
    private val context: Context,
    private val delegate: TrackingSessionController,
) : TrackingSessionController by delegate {
    @MainThread
    override fun start(): StartTrackingResult {
        if (RecordingServiceSession.active != null) return StartTrackingResult.Unavailable

        val result = try {
            delegate.start()
        } catch (_: SecurityException) {
            delegate.stop()
            return StartTrackingResult.MissingPermission
        }
        if (result != StartTrackingResult.Started) return result

        val session = RecordingServiceSession(UUID.randomUUID().toString(), delegate)
        RecordingServiceSession.active = session
        try {
            ContextCompat.startForegroundService(
                context,
                Intent(context, TripRecordingService::class.java)
                    .putExtra(TripRecordingService.EXTRA_SESSION, session.token),
            )
        } catch (_: SecurityException) {
            session.finish()
            return StartTrackingResult.MissingPermission
        } catch (_: IllegalStateException) {
            session.finish()
            return StartTrackingResult.Unavailable
        }
        return result
    }

    @MainThread
    override fun stop() {
        val active = RecordingServiceSession.active?.takeIf { it.recorder === delegate } ?: return
        active.finish()
        context.stopService(Intent(context, TripRecordingService::class.java))
    }
}

/** Shared only by the recorder and its in-process service. Both access it on the main thread. */
internal class RecordingServiceSession(val token: String, val recorder: TrackingSessionController) {
    fun finish() {
        if (active !== this) return
        active = null
        recorder.stop()
    }

    companion object {
        var active: RecordingServiceSession? = null
    }
}
