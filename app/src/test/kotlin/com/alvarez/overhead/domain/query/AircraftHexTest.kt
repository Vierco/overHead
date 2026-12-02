package com.alvarez.overhead.domain.query

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AircraftHexTest {
    @Test
    fun `given six hexadecimal characters in any case when validating then the hex is valid`() {
        assertTrue(AircraftHex.isValid("345691"))
        assertTrue(AircraftHex.isValid("ABCDEF"))
    }

    @Test
    fun `given a non icao address with tilde when validating then it is valid but not icao`() {
        assertTrue(AircraftHex.isValid("~2a1b3c"))
        assertFalse(AircraftHex.isIcao("~2a1b3c"))
    }

    @Test
    fun `given a wrong length or characters when validating then the hex is invalid`() {
        assertFalse(AircraftHex.isValid("34569"))
        assertFalse(AircraftHex.isValid("3456911"))
        assertFalse(AircraftHex.isValid("zzzzzz"))
        assertFalse(AircraftHex.isValid("../abc"))
        assertFalse(AircraftHex.isIcao("../abc"))
    }

    @Test
    fun `given a valid icao hex when checking icao then it is icao`() {
        assertTrue(AircraftHex.isIcao("345691"))
    }
}
