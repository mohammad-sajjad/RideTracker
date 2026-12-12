package com.locationtracker.feature.tracking.mappls

import com.locationtracker.core.routing.DrivingInstruction
import com.locationtracker.core.routing.DrivingRoute
import com.locationtracker.core.routing.DrivingRouteProvider
import com.locationtracker.core.routing.RouteCoordinate
import com.mappls.sdk.geojson.Point
import com.mappls.sdk.services.api.OnResponseCallback
import com.mappls.sdk.services.api.directions.DirectionsCriteria
import com.mappls.sdk.services.api.directions.MapplsDirectionManager
import com.mappls.sdk.services.api.directions.MapplsDirections
import com.mappls.sdk.services.api.directions.models.DirectionsResponse
import com.mappls.sdk.services.api.directions.models.LegStep
import java.io.IOException
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Adapts Mappls Directions to the route preview contract. */
class MapplsDrivingRouteProvider : DrivingRouteProvider {
    override suspend fun preview(
        origin: RouteCoordinate,
        destinationId: String,
    ): DrivingRoute? = suspendCancellableCoroutine { continuation ->
        val request = MapplsDirections.builder()
            .origin(Point.fromLngLat(origin.longitude, origin.latitude))
            .destination(destinationId)
            .profile(DirectionsCriteria.PROFILE_DRIVING)
            .resource(DirectionsCriteria.RESOURCE_ROUTE_ETA)
            .overview(DirectionsCriteria.OVERVIEW_FULL)
            .steps(true)
            .instructions(true)
            .build()
        val manager = MapplsDirectionManager.newInstance(request)
        continuation.invokeOnCancellation { manager.cancel() }

        manager.call(object : OnResponseCallback<DirectionsResponse> {
            override fun onSuccess(response: DirectionsResponse?) {
                continuation.resumeWith(runCatching {
                    val route = response?.routes()?.firstOrNull() ?: return@runCatching null
                    val distance = route.distance() ?: throw IOException("Missing route distance")
                    val duration = route.duration() ?: throw IOException("Missing route duration")
                    val points = route.getCoordinates().orEmpty().map {
                        RouteCoordinate(latitude = it.latitude(), longitude = it.longitude())
                    }
                    if (points.size < 2 || !distance.isFinite() || distance < 0 ||
                        !duration.isFinite() || duration < 0
                    ) {
                        throw IOException("Invalid route preview")
                    }
                    // A route can still be previewed when the provider omits maneuver text.
                    val instructions = route.legs().orEmpty().flatMap { leg ->
                        leg.steps().orEmpty().mapNotNull { step ->
                            val text = step.instructionText()
                            val maneuver = step.maneuver()
                            val point = maneuver?.location()
                            if (text.isNullOrEmpty() || point == null ||
                                point.latitude() !in -90.0..90.0 || point.longitude() !in -180.0..180.0
                            ) {
                                null
                            } else {
                                DrivingInstruction(
                                    text = text,
                                    position = RouteCoordinate(point.latitude(), point.longitude()),
                                    isDeparture = maneuver.type() == "depart",
                                )
                            }
                        }
                    }
                    DrivingRoute(points, distance, duration, instructions)
                })
            }

            override fun onError(code: Int, message: String?) {
                continuation.resumeWithException(IOException("Directions request failed ($code)"))
            }
        })
    }
}

/** Some responses provide maneuver metadata without a human-readable instruction. */
private fun LegStep.instructionText(): String? {
    val maneuver = maneuver() ?: return null
    maneuver.instruction()?.trim()?.takeIf(String::isNotEmpty)?.let { return it }
    maneuver.shortInstruction()?.trim()?.takeIf(String::isNotEmpty)?.let { return it }

    val modifier = maneuver.modifier()
    val direction = when (modifier) {
        "left", "right", "slight left", "slight right", "sharp left", "sharp right" -> modifier
        else -> null
    }
    val action = when (maneuver.type()) {
        "depart" -> "Start driving"
        "arrive" -> return when (modifier) {
            "left", "right" -> "Arrive at your destination on the $modifier"
            else -> "Arrive at your destination"
        }
        "roundabout", "rotary" -> maneuver.exit()?.takeIf { it > 0 }
            ?.let { "Take exit $it at the roundabout" } ?: "Enter the roundabout"
        "exit roundabout", "exit rotary" -> "Exit the roundabout"
        "fork" -> direction?.let { "Keep $it at the fork" } ?: "Continue at the fork"
        "merge" -> direction?.let { "Merge $it" } ?: "Merge"
        "on ramp" -> direction?.let { "Take the ramp to the $it" } ?: "Take the ramp"
        "off ramp" -> direction?.let { "Take the exit to the $it" } ?: "Take the exit"
        else -> when {
            modifier == "uturn" -> "Make a U-turn"
            direction != null -> "Turn $direction"
            modifier == "straight" || maneuver.type() in setOf("continue", "new name", "notification") ->
                "Continue straight"
            else -> return null
        }
    }
    val road = name()?.trim()?.takeIf(String::isNotEmpty)
    return if (road == null) action else "$action onto $road"
}
