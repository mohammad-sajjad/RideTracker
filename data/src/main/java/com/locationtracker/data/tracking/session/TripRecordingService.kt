package com.locationtracker.data.tracking.session

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.locationtracker.core.tracking.model.TrackingSessionState
import com.locationtracker.data.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Maintains Android's foreground location access for the active recording. */
class TripRecordingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var session: RecordingServiceSession? = null
    private var notificationUpdates: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val active = RecordingServiceSession.active
        val token = intent?.getStringExtra(EXTRA_SESSION)
        if (active == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (active.token != token) return START_NOT_STICKY

        if (intent?.action == ACTION_STOP) {
            active.finish()
            stopSelf(startId)
            return START_NOT_STICKY
        }

        session = active
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.locationtracker_recording_channel),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        try {
            val initial = notification(active, active.recorder.sessionState.value)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, initial, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(NOTIFICATION_ID, initial)
            }
        } catch (_: SecurityException) {
            active.finish()
            stopSelf(startId)
            return START_NOT_STICKY
        }

        notificationUpdates?.cancel()
        notificationUpdates = scope.launch {
            active.recorder.sessionState
                .map { when (it) {
                    is TrackingSessionState.Active -> Status.Active
                    is TrackingSessionState.Paused -> Status.Paused
                    TrackingSessionState.Idle -> Status.Ended
                } }
                .distinctUntilChanged()
                .collect { status ->
                    if (status == Status.Ended) stopSelf()
                    else updateNotification(manager, active)
                }
        }
        return START_NOT_STICKY
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun updateNotification(manager: NotificationManager, active: RecordingServiceSession) {
        manager.notify(NOTIFICATION_ID, notification(active, active.recorder.sessionState.value))
    }

    private fun notification(active: RecordingServiceSession, state: TrackingSessionState): Notification {
        val stopIntent = Intent(this, TripRecordingService::class.java)
            .setAction(ACTION_STOP)
            .putExtra(EXTRA_SESSION, active.token)
        val stop = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.locationtracker_ic_recording)
            .setContentTitle(getString(if (state is TrackingSessionState.Paused) {
                R.string.locationtracker_recording_paused
            } else {
                R.string.locationtracker_recording_active
            }))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(R.drawable.locationtracker_ic_recording, getString(R.string.locationtracker_recording_stop), stop)
        packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
            builder.setContentIntent(
                PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE),
            )
        }
        return builder.build()
    }

    override fun onDestroy() {
        scope.cancel()
        session?.finish()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private enum class Status { Active, Paused, Ended }

    companion object {
        internal const val EXTRA_SESSION = "com.locationtracker.extra.RECORDING_SESSION"
        private const val ACTION_STOP = "com.locationtracker.action.STOP_RECORDING"
        private const val CHANNEL_ID = "locationtracker.trip_recording"
        private const val NOTIFICATION_ID = 0x4c5452
    }
}
