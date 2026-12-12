package com.locationtracker.data.common

import com.locationtracker.core.common.TimeProvider

/** Production [TimeProvider] backed by the device wall clock. */
class SystemTimeProvider : TimeProvider {
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
