package com.locationtracker.core.routing

import com.locationtracker.core.common.calculateDistanceMeters

data class UpcomingManeuver(
    val index: Int,
    val instruction: DrivingInstruction,
    val distanceMeters: Float,
)

data class ManeuverProgressConfiguration(
    val approachRadiusMeters: Float = 25f,
    val departureMarginMeters: Float = 15f,
)

/**
 * Tracks the next maneuver along one route. A fix must approach and then move
 * away from a maneuver before it advances. Each update checks at most two points.
 */
class ManeuverProgress(
    private val instructions: List<DrivingInstruction>,
    private val configuration: ManeuverProgressConfiguration = ManeuverProgressConfiguration(),
) {
    private var index = if (instructions.firstOrNull()?.isDeparture == true && instructions.size > 1) 1 else 0
    private var closestApproach = Float.POSITIVE_INFINITY

    fun update(location: RouteCoordinate): UpcomingManeuver? {
        val instruction = instructions.getOrNull(index) ?: return null
        val distance = location.distanceTo(instruction.position)
        if (index < instructions.lastIndex &&
            closestApproach <= configuration.approachRadiusMeters &&
            distance > configuration.approachRadiusMeters &&
            distance >= closestApproach + configuration.departureMarginMeters
        ) {
            index++
            val next = instructions[index]
            val nextDistance = location.distanceTo(next.position)
            closestApproach = nextDistance
            return UpcomingManeuver(index, next, nextDistance)
        }

        closestApproach = minOf(closestApproach, distance)
        return UpcomingManeuver(index, instruction, distance)
    }
}

private fun RouteCoordinate.distanceTo(other: RouteCoordinate): Float =
    calculateDistanceMeters(latitude, longitude, other.latitude, other.longitude)
