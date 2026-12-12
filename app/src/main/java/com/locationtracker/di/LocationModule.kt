package com.locationtracker.di

import android.content.Context
import com.locationtracker.sdk.LocationTracker
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Adapts the reusable tracker API to the sample app's dependency injection. */
@Module
@InstallIn(SingletonComponent::class)
object LocationModule {
    @Provides
    @Singleton
    fun provideLocationTracker(@ApplicationContext context: Context): LocationTracker =
        LocationTracker(context)
}
