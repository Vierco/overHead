package com.alvarez.overhead.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class UnitsTest {
    @Test
    fun `given knots when converting to kmh then it multiplies by 1852`() {
        assertEquals(861.18, knotsToKmh(465.0), absoluteTolerance = 0.001)
    }

    @Test
    fun `given nautical miles when converting to km then it multiplies by 1852`() {
        assertEquals(4.643, nauticalMilesToKm(2.507), absoluteTolerance = 0.001)
    }

    @Test
    fun `given feet when computing the flight level then it rounds to hundreds of feet`() {
        assertEquals(340, flightLevel(34000))
        assertEquals(340, flightLevel(34040))
        assertEquals(341, flightLevel(34060))
    }

    @Test
    fun `given the edges of each sector when deriving the cardinal direction then 22_5 starts the next sector`() {
        assertEquals(CardinalDirection.N, CardinalDirection.fromDegrees(0.0))
        assertEquals(CardinalDirection.N, CardinalDirection.fromDegrees(22.4))
        assertEquals(CardinalDirection.NE, CardinalDirection.fromDegrees(22.5))
        assertEquals(CardinalDirection.NE, CardinalDirection.fromDegrees(42.0))
        assertEquals(CardinalDirection.S, CardinalDirection.fromDegrees(180.0))
        assertEquals(CardinalDirection.SW, CardinalDirection.fromDegrees(225.0))
        assertEquals(CardinalDirection.NW, CardinalDirection.fromDegrees(337.4))
        assertEquals(CardinalDirection.N, CardinalDirection.fromDegrees(337.5))
        assertEquals(CardinalDirection.N, CardinalDirection.fromDegrees(359.9))
    }

    @Test
    fun `given angles outside 0 to 360 when deriving the cardinal direction then they are normalized`() {
        assertEquals(CardinalDirection.N, CardinalDirection.fromDegrees(360.0))
        assertEquals(CardinalDirection.NW, CardinalDirection.fromDegrees(-45.0))
        assertEquals(CardinalDirection.E, CardinalDirection.fromDegrees(450.0))
    }
}
