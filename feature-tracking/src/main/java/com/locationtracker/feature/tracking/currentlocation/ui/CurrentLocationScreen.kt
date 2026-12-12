package com.locationtracker.feature.tracking.currentlocation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.locationtracker.core.routing.UpcomingManeuver
import com.locationtracker.feature.tracking.R
import com.locationtracker.feature.tracking.currentlocation.model.CurrentLocationScreenState
import com.locationtracker.feature.tracking.tripplanning.model.Destination
import com.locationtracker.feature.tracking.tripplanning.model.RoutePreviewState
import kotlin.math.ceil
import com.locationtracker.feature.tracking.ui.tripDistance

/**
 * Stateless current-location layout apart from local camera-follow interaction state.
 * It renders the live location and destination search controls.
 *
 * @param uiState Current GPS and permission state.
 * @param onRequestPermission callback used by the permission button.
 * @param destination Selected place to display in the trip panel and on the map.
 * @param routePreview Current request status or estimated driving route.
 * @param recordingControls Recording actions displayed above the bottom map controls.
 * @param onOpenHistory Opens recorded trips.
 * @param showDirections Whether the directions screen is open.
 * @param onBackToPlanning Returns to trip planning.
 * @param upcomingManeuver Next turn and its distance from the latest fix.
 * @param canPreviewRoute Whether a fresh origin fix is available.
 * @param onPreviewRoute Requests a route from the current fix.
 * @param canSearchDestination Whether the host can launch the destination picker.
 * @param onSearchDestination Opens the picker to select or replace a destination.
 * @param modifier modifier applied to the root layout.
 */
@Composable
internal fun CurrentLocationScreen(
    uiState: CurrentLocationScreenState,
    onRequestPermission: () -> Unit,
    destination: Destination?,
    routePreview: RoutePreviewState,
    upcomingManeuver: UpcomingManeuver?,
    showDirections: Boolean,
    onOpenHistory: () -> Unit,
    recordingControls: (@Composable () -> Unit)?,
    onBackToPlanning: () -> Unit,
    canPreviewRoute: Boolean,
    onPreviewRoute: () -> Unit,
    canSearchDestination: Boolean,
    onSearchDestination: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isCameraFollowing by remember { mutableStateOf(true) }
    var recenterRequest by remember { mutableIntStateOf(0) }
    var overviewRequest by remember { mutableIntStateOf(0) }

    val recenter: () -> Unit = {
        isCameraFollowing = true
        recenterRequest += 1
    }
    val directions = (routePreview as? RoutePreviewState.Ready)?.takeIf { showDirections }
    val drivingRoute = directions?.route
    BackHandler(enabled = directions != null, onBack = onBackToPlanning)
    LaunchedEffect(drivingRoute, destination) {
        isCameraFollowing = drivingRoute != null || destination == null
    }

    Box(modifier = modifier.fillMaxSize()) {
        MapplsCurrentLocationMap(
            currentLocation = uiState.currentCoordinate,
            drivingRoute = drivingRoute,
            destination = destination,
            isCameraFollowing = isCameraFollowing,
            recenterRequest = recenterRequest,
            overviewRequest = overviewRequest,
            onCameraFollowInterrupted = { isCameraFollowing = false },
            modifier = Modifier
                .fillMaxSize()
                // Mappls draws its attribution at the bottom of the view.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
        )

        // Keep controls clear of the status bar, navigation bar, and display cutouts.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
        ) {
            // Bound both overlays so controls remain reachable on compact and large-text layouts.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight * 0.56f)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (directions != null) {
                    DirectionsPanel(
                        route = directions,
                        destinationName = destination?.name,
                        upcomingManeuver = upcomingManeuver,
                        onBack = onBackToPlanning,
                        onShowOverview = {
                            isCameraFollowing = false
                            overviewRequest++
                        },
                    )
                } else {
                    TripPlanningPanel(
                        onOpenHistory = onOpenHistory,
                        uiState = uiState,
                        destination = destination,
                        routePreview = routePreview,
                        canPreviewRoute = canPreviewRoute,
                        onPreviewRoute = onPreviewRoute,
                        canSearchDestination = canSearchDestination,
                        onSearchDestination = onSearchDestination,
                        recenter = recenter,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .heightIn(max = maxHeight * 0.42f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!uiState.isPermissionGranted) {
                    PermissionBanner(
                        message = uiState.permissionMessage,
                        onRequestPermission = onRequestPermission,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                recordingControls?.invoke()
                if (uiState.currentCoordinate != null && uiState.isPermissionGranted) {
                    FloatingActionButton(onClick = recenter) {
                        Icon(
                            painter = painterResource(R.drawable.ic_current_location),
                            contentDescription = stringResource(R.string.recenter_on_current_location),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TripPlanningPanel(
    onOpenHistory: () -> Unit,
    uiState: CurrentLocationScreenState,
    destination: Destination?,
    routePreview: RoutePreviewState,
    canPreviewRoute: Boolean,
    onPreviewRoute: () -> Unit,
    canSearchDestination: Boolean,
    onSearchDestination: () -> Unit,
    recenter: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.trip_plan_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(onClick = onOpenHistory) {
                    Text(stringResource(R.string.trip_history))
                }
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column {
                    TripEndpointRow(
                        label = stringResource(R.string.trip_origin),
                        title = stringResource(R.string.my_location),
                        supportingText = uiState.currentCoordinate?.let {
                            stringResource(
                                R.string.location_fix_details,
                                uiState.accuracyLabel,
                                uiState.qualityLabel,
                            )
                        } ?: uiState.statusLabel,
                        isOrigin = true,
                        enabled = uiState.currentCoordinate != null,
                        onClick = recenter,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                    TripEndpointRow(
                        label = stringResource(R.string.trip_destination),
                        title = destination?.name ?: stringResource(R.string.search_destination),
                        isOrigin = false,
                        enabled = canSearchDestination,
                        onClick = onSearchDestination,
                    )
                }
            }
            if (destination != null) {
                RoutePreviewInfo(routePreview, canPreviewRoute)
                if (routePreview != RoutePreviewState.Loading) {
                    Button(
                        onClick = onPreviewRoute,
                        enabled = canPreviewRoute || routePreview is RoutePreviewState.Ready,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.preview_driving_route))
                    }
                }
            }
        }
    }
}

/** Gives driving directions a dedicated map view without the trip-planning controls. */
@Composable
private fun DirectionsPanel(
    route: RoutePreviewState.Ready,
    destinationName: String?,
    upcomingManeuver: UpcomingManeuver?,
    onBack: () -> Unit,
    onShowOverview: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack) { Text(stringResource(R.string.back_to_trip)) }
                TextButton(onClick = onShowOverview) { Text(stringResource(R.string.route_overview)) }
            }
            RouteInstructionPanel(upcomingManeuver, route.route.instructions.size)
            destinationName?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
            Text(
                text = stringResource(
                    R.string.route_summary,
                    route.route.distanceMeters / 1000,
                    ceil(route.route.durationSeconds / 60).toInt(),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Shows the upcoming turn and straight-line distance from the latest accepted GPS fix. */
@Composable
private fun RouteInstructionPanel(maneuver: UpcomingManeuver?, instructionCount: Int) {
    if (maneuver == null) {
        Text(
            text = stringResource(
                if (instructionCount == 0) R.string.route_instructions_unavailable
                else R.string.route_waiting_for_location,
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    val distance = tripDistance(maneuver.distanceMeters.toDouble())

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = distance, style = MaterialTheme.typography.headlineSmall)
            Text(text = maneuver.instruction.text, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.route_instruction_position, maneuver.index + 1, instructionCount),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun RoutePreviewInfo(state: RoutePreviewState, canPreviewRoute: Boolean) {
    val message = when (state) {
        RoutePreviewState.Idle -> {
            if (canPreviewRoute) return
            stringResource(R.string.route_waiting_for_location)
        }
        RoutePreviewState.Loading -> stringResource(R.string.route_loading)
        RoutePreviewState.NoRoute -> stringResource(R.string.route_not_found)
        RoutePreviewState.Failed -> stringResource(R.string.route_request_failed)
        is RoutePreviewState.Ready -> return
    }
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Uses distinct origin and destination symbols so the rows are recognizable without color. */
@Composable
private fun TripEndpointRow(
    label: String,
    title: String,
    isOrigin: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    supportingText: String? = null,
) {
    val markerColor = if (isOrigin) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(12.dp)) {
                if (isOrigin) {
                    drawCircle(markerColor)
                } else {
                    val inset = 1.dp.toPx()
                    drawRect(
                        color = markerColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                supportingText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionBanner(
    message: String,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = message)
            Button(
                modifier = Modifier.padding(top = 12.dp),
                onClick = onRequestPermission,
            ) {
                Text(text = "Allow location")
            }
        }
    }
}
