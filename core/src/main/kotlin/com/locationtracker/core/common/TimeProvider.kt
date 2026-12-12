package com.locationtracker.core.common

/**
 * Supplies wall-clock time to domain code without depending on Android or the JVM clock directly.
 * Production uses the system clock; tests provide deterministic timestamps.
 */
fun interface TimeProvider {
    /** Returns the current Unix timestamp in milliseconds. */
    fun currentTimeMillis(): Long
}
