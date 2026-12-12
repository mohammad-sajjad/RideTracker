package com.locationtracker.feature.tracking.tripplanning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.locationtracker.core.tracking.model.TrackingSessionSnapshot
import com.locationtracker.core.tracking.model.TrackingSessionState
import com.locationtracker.feature.tracking.R
import com.locationtracker.feature.tracking.ui.TripMetric
import com.locationtracker.feature.tracking.ui.tripDistance

@Composable
internal fun TripRecordingControls(
    session: TrackingSessionState,
    completed: TrackingSessionSnapshot?,
    canRecord: Boolean,
    startFailed: Boolean,
    onStart: () -> Unit,
    onPauseOrResume: () -> Unit,
    onStop: () -> Unit,
) {
    val metrics = when (session) {
        is TrackingSessionState.Active -> session.snapshot
        is TrackingSessionState.Paused -> session.snapshot
        TrackingSessionState.Idle -> completed
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (metrics != null) {
                val status = when (session) {
                    is TrackingSessionState.Active -> R.string.recording_active
                    is TrackingSessionState.Paused -> R.string.recording_paused
                    TrackingSessionState.Idle -> R.string.recording_complete
                }
                Text(stringResource(status), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.trip_point_count, metrics.acceptedPointCount),
                    style = MaterialTheme.typography.bodySmall,
                )
                val speed = if (session is TrackingSessionState.Active) {
                    metrics.currentSpeedMetersPerSecond * 3.6f
                } else {
                    0f
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TripMetric(
                        stringResource(R.string.trip_distance),
                        tripDistance(metrics.totalDistanceMeters.toDouble()),
                        Modifier.weight(1f),
                    )
                    if (session is TrackingSessionState.Active) {
                        TripMetric(
                            stringResource(R.string.trip_speed),
                            stringResource(R.string.trip_speed_value, speed),
                            Modifier.weight(1f),
                        )
                    }
                    TripMetric(
                        stringResource(R.string.trip_peak_speed),
                        stringResource(R.string.trip_speed_value, metrics.peakSpeedMetersPerSecond * 3.6f),
                        Modifier.weight(1f),
                    )
                }
                metrics.lastPoint?.let { point ->
                    Text(
                        stringResource(R.string.recording_location, point.latitude, point.longitude, point.accuracyMeters),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (session == TrackingSessionState.Idle) {
                if (startFailed) {
                    Text(
                        stringResource(R.string.recording_start_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Button(onClick = onStart, enabled = canRecord, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.recording_start))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPauseOrResume,
                        enabled = session is TrackingSessionState.Active || canRecord,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(
                            if (session is TrackingSessionState.Active) R.string.recording_pause
                            else R.string.recording_resume,
                        ))
                    }
                    Button(onClick = onStop, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.recording_stop))
                    }
                }
            }
        }
    }
}
