package com.alvarez.overhead.domain.query

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CallsignsTest {
    @Test
    fun `given an airline callsign with leading zeros when converting to route format then they are removed`() {
        assertEquals("IBE621", Callsigns.toRouteFormat("IBE0621"))
        assertEquals("AEA56C", Callsigns.toRouteFormat("AEA056C"))
    }

    @Test
    fun `given callsigns without leading zeros when converting to route format then they do not change`() {
        assertEquals("IBB8AQ", Callsigns.toRouteFormat("IBB8AQ"))
        assertEquals("P1", Callsigns.toRouteFormat("P1"))
    }

    @Test
    fun `given a callsign with trailing spaces and lowercase when converting to route format then it is normalized`() {
        assertEquals("IBE654", Callsigns.toRouteFormat(" ibe0654  "))
    }

    @Test
    fun `given a number made only of zeros when converting to route format then one zero is kept`() {
        assertEquals("IBE0", Callsigns.toRouteFormat("IBE0000"))
    }

    @Test
    fun `given a callsign unsafe for a url when converting to route format then there is no route callsign`() {
        assertNull(Callsigns.toRouteFormat("X"))
        assertNull(Callsigns.toRouteFormat("IB/3412"))
        assertNull(Callsigns.toRouteFormat("IBE123456"))
    }

    @Test
    fun `given an airline callsign when getting the airline code then it is the three letters`() {
        assertEquals("IBE", Callsigns.airlineCode("IBE0654 "))
    }

    @Test
    fun `given a callsign that is not from an airline when getting the airline code then there is none`() {
        assertNull(Callsigns.airlineCode("P1"))
        assertNull(Callsigns.airlineCode("N123AB"))
    }
}
