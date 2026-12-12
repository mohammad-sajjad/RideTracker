package com.locationtracker.core.tracking.contract

/** Creates identifiers for new tracking sessions without coupling core code to a storage format. */
fun interface SessionIdGenerator {
    /**
     * Creates an identifier when a fresh tracking session starts.
     *
     * @return an identifier suitable for associating the ride and its persisted route points.
     */
    fun generate(): String
}
