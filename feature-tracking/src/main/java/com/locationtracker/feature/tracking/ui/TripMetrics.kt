package com.locationtracker.feature.tracking.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.locationtracker.feature.tracking.R
import kotlin.math.roundToInt

@Composable
internal fun tripDistance(meters: Double): String =
    if (meters < 1000) stringResource(R.string.instruction_distance_m, meters.roundToInt())
    else stringResource(R.string.instruction_distance_km, meters / 1000)

@Composable
internal fun TripMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium)
    }
}
