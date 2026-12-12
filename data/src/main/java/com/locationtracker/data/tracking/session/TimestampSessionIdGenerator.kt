package com.locationtracker.data.tracking.session

import com.locationtracker.core.common.TimeProvider
import com.locationtracker.core.tracking.contract.SessionIdGenerator

/** Generates locally unique session identifiers from the injected clock. */
class TimestampSessionIdGenerator(
    private val timeProvider: TimeProvider,
) : SessionIdGenerator {
    override fun generate(): String = "session-${timeProvider.currentTimeMillis()}"
}
