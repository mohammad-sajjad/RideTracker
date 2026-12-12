package com.locationtracker.feature.tracking.tripplanning.model

/**
 * Selected place used for trip planning.
 *
 * @param name Label displayed to the user.
 * @param mapplsPin Place identifier retained for map and routing requests.
 */
data class Destination(
    val name: String,
    val mapplsPin: String,
)
