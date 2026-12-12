package com.locationtracker.feature.tracking.tripplanning.model

import com.locationtracker.core.routing.DrivingRoute

sealed interface RoutePreviewState {
    data object Idle : RoutePreviewState
    data object Loading : RoutePreviewState
    data object NoRoute : RoutePreviewState
    data object Failed : RoutePreviewState
    data class Ready(val route: DrivingRoute) : RoutePreviewState
}
