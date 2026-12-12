package com.locationtracker.core.routing

data class RouteCoordinate(val latitude: Double, val longitude: Double)

/** Text and distance for one maneuver in route order. */
data class DrivingInstruction(
    val text: String,
    val position: RouteCoordinate,
    val isDeparture: Boolean,
)

/** An estimated driving route, with geometry ordered from origin to destination. */
data class DrivingRoute(
    val coordinates: List<RouteCoordinate>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val instructions: List<DrivingInstruction> = emptyList(),
)

interface DrivingRouteProvider {
    /** Returns null when the service finds no route. Request failures throw. */
    suspend fun preview(origin: RouteCoordinate, destinationId: String): DrivingRoute?
}
