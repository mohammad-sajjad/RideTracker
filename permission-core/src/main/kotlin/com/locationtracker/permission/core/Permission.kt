package com.locationtracker.permission.core

/**
 * Author : Mohammad Sajjad
 * Email  : mohammadsajjad679@gmail.com
 * Date   : 07/08/26
 */
sealed interface Permission {
    data object Camera: Permission
    data object Microphone: Permission
    data object Notifications: Permission
    data object Contacts: Permission
    data object ActivityRecognition: Permission

    sealed interface Location: Permission {
        data class Foreground(val precision: LocationPrecision = LocationPrecision.Precise): Location
        data object Background: Location

    }

    sealed interface Bluetooth : Permission {

        data object Scan : Bluetooth

        data object Connect : Bluetooth

        data object Advertise : Bluetooth
    }


    sealed interface Media : Permission {

        data object Images : Media

        data object Videos : Media

        data object Audio : Media
    }


}

enum class LocationPrecision {
    Approximate,
    Precise,
}
