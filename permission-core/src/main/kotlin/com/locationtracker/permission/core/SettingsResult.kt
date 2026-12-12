package com.locationtracker.permission.core

sealed interface SettingsResult {
    data object Opened : SettingsResult
    data object Unavailable : SettingsResult
    data object Failed : SettingsResult
}
