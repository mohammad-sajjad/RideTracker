package com.locationtracker.feature.tracking.currentlocation.model

/** Minimal coordinate required by the map UI, independent of any map SDK type. */
data class GeoCoordinate(
    val latitude: Double,
    val longitude: Double,
)
