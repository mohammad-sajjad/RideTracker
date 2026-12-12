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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.locationtracker.core.tracking.contract.RecordedTripSummary
import com.locationtracker.feature.tracking.R
import com.locationtracker.feature.tracking.ui.TripMetric
import com.locationtracker.feature.tracking.ui.tripDistance
import com.locationtracker.feature.tracking.history.presentation.TripHistoryState
import com.locationtracker.feature.tracking.history.presentation.TripHistoryViewModel
import java.text.DateFormat
import java.util.Date

@Composable
internal fun TripHistoryRoute(
    activeSessionId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TripHistoryViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedTripId by rememberSaveable { mutableStateOf<String?>(null) }
    val tripId = selectedTripId
    if (tripId != null) {
        RecordedTripDetailRoute(tripId, viewModel, onBack = { selectedTripId = null }, modifier = modifier)
        return
    }
    BackHandler(onBack = onBack)

    Surface(modifier = modifier.fillMaxSize()) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.trip_history), style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onBack) { Text(stringResource(R.string.back_to_trip)) }
            }
            HorizontalDivider()
            when (val current = state) {
                TripHistoryState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                TripHistoryState.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.trip_history_error))
                        TextButton(onClick = viewModel::retry) { Text(stringResource(R.string.trip_history_retry)) }
                    }
                }
                is TripHistoryState.Loaded -> TripHistoryList(
                    trips = remember(current, activeSessionId) {
                        current.trips.filterNot { it.sessionId == activeSessionId }
                    },
                    onOpenTrip = { selectedTripId = it },
                )
            }
        }
    }
}

@Composable
private fun TripHistoryList(trips: List<RecordedTripSummary>, onOpenTrip: (String) -> Unit) {
    if (trips.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.trip_history_empty), style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(trips, key = { it.sessionId }) { trip ->
            val startedAt = remember(trip.firstPointAtMillis) {
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(Date(trip.firstPointAtMillis))
            }
            Surface(
                onClick = { onOpenTrip(trip.sessionId) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(startedAt, style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TripMetric(
                            stringResource(R.string.trip_distance),
                            tripDistance(trip.distanceMeters.toDouble()),
                            Modifier.weight(1f),
                        )
                        TripMetric(
                            stringResource(R.string.trip_peak_speed),
                            stringResource(R.string.trip_speed_value, trip.peakSpeedMetersPerSecond * 3.6f),
                            Modifier.weight(1f),
                        )
                    }
                    Text(
                        stringResource(R.string.trip_point_count, trip.pointCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
