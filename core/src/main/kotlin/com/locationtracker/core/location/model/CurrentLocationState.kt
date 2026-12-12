package com.locationtracker.core.location.model

/**
 * Domain state produced while observing the current device location.
 * Presentation maps these variants into screen state without knowing provider details.
 */
sealed interface CurrentLocationState {
    data class Locating(val lastKnownFix: CurrentLocationFix? = null) : CurrentLocationState

    data class Available(val fix: CurrentLocationFix) : CurrentLocationState

    data class Unavailable(val lastKnownFix: CurrentLocationFix? = null) : CurrentLocationState

    data class Failed(val lastKnownFix: CurrentLocationFix? = null) : CurrentLocationState
}
