package com.locationtracker.feature.tracking.history.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.locationtracker.core.tracking.model.TrackPoint
import com.locationtracker.feature.tracking.R
import com.locationtracker.feature.tracking.currentlocation.model.GeoCoordinate
import com.locationtracker.feature.tracking.currentlocation.ui.MapplsCurrentLocationMap
import com.locationtracker.feature.tracking.ui.tripDistance
import com.locationtracker.feature.tracking.history.presentation.TripDetailState
import com.locationtracker.feature.tracking.history.presentation.TripHistoryViewModel
import java.text.DateFormat
import java.util.Date

@Composable
internal fun RecordedTripDetailRoute(
    tripId: String,
    viewModel: TripHistoryViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val details = remember(tripId, viewModel) { viewModel.tripDetails(tripId) }
    val state by details.collectAsStateWithLifecycle(TripDetailState.Loading)
    BackHandler(onBack = onBack)

    Surface(modifier.fillMaxSize()) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.recorded_trip_details), style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onBack) { Text(stringResource(R.string.trip_history)) }
            }
            HorizontalDivider()
            when (val current = state) {
                TripDetailState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                TripDetailState.Unavailable -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.recorded_trip_unavailable))
                }
                is TripDetailState.Loaded -> RecordedTripDetails(current)
            }
        }
    }
}

@Composable
private fun RecordedTripDetails(details: TripDetailState.Loaded) {
    val points = details.points
    val first = points.first()
    val last = points.last()
    val peakKmh = remember(points) { points.maxOf { it.speedMetersPerSecond } * 3.6f }
    val tripSeconds = (last.timestampMillis - first.timestampMillis) / 1000
    val recordedPath = remember(points) { points.toRecordedSegments() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RecordedEndpoint(R.string.recorded_trip_start, first, details.startAddress, details.resolvingAddresses)
                RecordedEndpoint(R.string.recorded_trip_end, last, details.endAddress, details.resolvingAddresses)
                HorizontalDivider()
                Text(
                    stringResource(
                        R.string.trip_distance_with_points,
                        tripDistance(last.totalDistanceMeters.toDouble()),
                        points.size,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(stringResource(R.string.trip_history_peak_speed, peakKmh))
                Text(stringResource(R.string.recorded_trip_elapsed, tripSeconds / 60, tripSeconds % 60))
            }
        }
        item(key = "recorded-route") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.recorded_trip_map), style = MaterialTheme.typography.titleMedium)
                MapplsCurrentLocationMap(
                    currentLocation = null,
                    drivingRoute = null,
                    destination = null,
                    isCameraFollowing = false,
                    recenterRequest = 0,
                    onCameraFollowInterrupted = {},
                    modifier = Modifier.fillMaxWidth().height(240.dp).clip(MaterialTheme.shapes.large),
                    recordedPath = recordedPath,
                )
            }
        }
        item { Text(stringResource(R.string.recorded_trip_samples), style = MaterialTheme.typography.titleMedium) }
        items(points, key = { it.timestampMillis }) { point ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (point.startsSegment) {
                    Text(stringResource(R.string.recorded_trip_segment), style = MaterialTheme.typography.labelMedium)
                }
                Text(recordedAt(point.timestampMillis), style = MaterialTheme.typography.titleSmall)
                RecordedCoordinates(point)
                Text(stringResource(R.string.recorded_sample_speed, point.speedMetersPerSecond * 3.6f))
                point.altitudeMeters?.let { Text(stringResource(R.string.recorded_sample_altitude, it)) }
                point.bearingDegrees?.let { Text(stringResource(R.string.recorded_sample_bearing, it)) }
                HorizontalDivider()
            }
        }
    }
}

/** Preserves pause gaps rather than drawing a straight line across unrecorded movement. */
private fun List<TrackPoint>.toRecordedSegments(): List<List<GeoCoordinate>> {
    val segments = mutableListOf<MutableList<GeoCoordinate>>()
    for (point in this) {
        if (segments.isEmpty() || point.startsSegment) segments.add(mutableListOf())
        segments.last().add(GeoCoordinate(point.latitude, point.longitude))
    }
    return segments
}

@Composable
private fun RecordedEndpoint(label: Int, point: TrackPoint, address: String?, resolving: Boolean) {
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
        val place = address ?: stringResource(
            if (resolving) R.string.recorded_address_loading else R.string.recorded_address_unavailable,
        )
        Text(place, style = MaterialTheme.typography.titleSmall)
        RecordedCoordinates(point)
        Text(recordedAt(point.timestampMillis), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun RecordedCoordinates(point: TrackPoint) {
    Text(
        stringResource(R.string.recording_location, point.latitude, point.longitude, point.accuracyMeters),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun recordedAt(timestampMillis: Long): String = remember(timestampMillis) {
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM).format(Date(timestampMillis))
}
