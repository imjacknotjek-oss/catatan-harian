package com.jackmiller.com

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyCalculationsTest {
    @Test fun calculatesFuel() {
        assertEquals(0.5, DailyCalculations.fuelLiters(20.0, 40.0), 0.0001)
    }
    @Test fun calculatesSleepAcrossMidnight() {
        assertEquals(420, DailyCalculations.sleepMinutes("22:30", "05:30"))
    }
    @Test fun rejectsNonFiniteFuelInputs() {
        try {
            DailyCalculations.fuelLiters(Double.POSITIVE_INFINITY, 40.0)
            throw AssertionError("Expected invalid distance")
        } catch (_: IllegalArgumentException) { }
    }
    @Test fun rejectsInvalidTime() {
        assertNull(DailyCalculations.sleepMinutes("25:00", "05:30"))
    }
}
