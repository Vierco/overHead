package com.alvarez.overhead.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class FlightPhaseTest {
    @Test
    fun `given no vertical rate when deriving the phase then it is unknown`() {
        assertEquals(FlightPhase.UNKNOWN, FlightPhase.fromVerticalRate(null))
    }

    @Test
    fun `given a rate within plus minus 300 fpm when deriving the phase then it is level`() {
        assertEquals(FlightPhase.LEVEL, FlightPhase.fromVerticalRate(0))
        assertEquals(FlightPhase.LEVEL, FlightPhase.fromVerticalRate(300))
        assertEquals(FlightPhase.LEVEL, FlightPhase.fromVerticalRate(-300))
    }

    @Test
    fun `given a rate above 300 fpm when deriving the phase then it is climb`() {
        assertEquals(FlightPhase.CLIMB, FlightPhase.fromVerticalRate(301))
    }

    @Test
    fun `given a rate below minus 300 fpm when deriving the phase then it is descent`() {
        assertEquals(FlightPhase.DESCENT, FlightPhase.fromVerticalRate(-301))
    }
}
