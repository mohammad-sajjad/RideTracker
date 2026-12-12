package com.locationtracker.core.routing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManeuverProgressTest {
    @Test
    fun showsUpcomingTurnAndAdvancesAfterPassingIt() {
        val tracker = ManeuverProgress(
            listOf(
                DrivingInstruction("Depart", fix(0.0), isDeparture = true),
                DrivingInstruction("Turn left", fix(0.001), isDeparture = false),
                DrivingInstruction("Arrive", fix(0.002), isDeparture = false),
            ),
        )

        val first = requireNotNull(tracker.update(fix(0.0)))
        val approach = requireNotNull(tracker.update(fix(0.00095)))
        assertEquals("Turn left", first.instruction.text)
        assertTrue(approach.distanceMeters < first.distanceMeters)
        assertEquals("Turn left", tracker.update(fix(0.00103))?.instruction?.text)
        assertEquals("Arrive", tracker.update(fix(0.0013))?.instruction?.text)
    }

    @Test
    fun returnsNoManeuverForAnEmptyRoute() {
        assertNull(ManeuverProgress(emptyList()).update(fix(0.0)))
    }

    private fun fix(longitude: Double) = RouteCoordinate(latitude = 0.0, longitude = longitude)
}
