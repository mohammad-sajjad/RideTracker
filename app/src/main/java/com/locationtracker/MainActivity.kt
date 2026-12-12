package com.locationtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.locationtracker.ui.theme.LocationTrackerTheme
import com.locationtracker.feature.tracking.LocationTrackerScreen
import com.locationtracker.feature.tracking.mappls.MapplsEndpointAddressResolver
import com.locationtracker.sdk.LocationTracker
import javax.inject.Inject
import dagger.hilt.android.AndroidEntryPoint

/** Hosts the Compose application and opens the current-location feature. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var tracker: LocationTracker
    private val addressResolver = MapplsEndpointAddressResolver()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LocationTrackerTheme {
                LocationTrackerScreen(tracker, addressResolver = addressResolver)
            }
        }
    }
}
