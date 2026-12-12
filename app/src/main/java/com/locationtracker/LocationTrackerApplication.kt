package com.locationtracker

import android.app.Application
import com.mappls.sdk.maps.Mappls
import dagger.hilt.android.HiltAndroidApp

/** Application entry point that initializes Hilt and the Mappls SDK once per process. */
@HiltAndroidApp
class LocationTrackerApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        Mappls.getInstance(this)
    }
}
