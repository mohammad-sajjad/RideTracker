package com.locationtracker.core.common

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Calculates the great-circle distance between two coordinates using the Haversine formula.
 * Both current-location filtering and ride processing use this function to keep distance
 * calculation consistent and O(1).
 *
 * @param startLatitude latitude of the first point in decimal degrees.
 * @param startLongitude longitude of the first point in decimal degrees.
 * @param endLatitude latitude of the second point in decimal degrees.
 * @param endLongitude longitude of the second point in decimal degrees.
 * @return shortest surface distance between the points in meters.
 */
fun calculateDistanceMeters(
    startLatitude: Double,
    startLongitude: Double,
    endLatitude: Double,
    endLongitude: Double,
): Float {
    val startLatitudeRadians = Math.toRadians(startLatitude)
    val endLatitudeRadians = Math.toRadians(endLatitude)
    val latitudeDeltaRadians = Math.toRadians(endLatitude - startLatitude)
    val longitudeDeltaRadians = Math.toRadians(endLongitude - startLongitude)

    val haversine =
        sin(latitudeDeltaRadians / 2) * sin(latitudeDeltaRadians / 2) +
            cos(startLatitudeRadians) * cos(endLatitudeRadians) *
            sin(longitudeDeltaRadians / 2) * sin(longitudeDeltaRadians / 2)

    val angularDistance = 2 * atan2(sqrt(haversine), sqrt(1 - haversine))
    return (EARTH_RADIUS_METERS * angularDistance).toFloat()
}

private const val EARTH_RADIUS_METERS = 6_371_000.0
