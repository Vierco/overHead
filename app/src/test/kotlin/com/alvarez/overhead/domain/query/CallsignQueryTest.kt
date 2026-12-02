package com.alvarez.overhead.domain.query

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.callsignQuery
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CallsignQueryTest {
    @Test
    fun `given text with spaces and lowercase when parsing then it is normalized`() {
        // When
        val query = callsignQuery(" ibe 0654 ")

        // Then
        assertEquals("IBE0654", query.value)
    }

    @Test
    fun `given blank text when parsing then it is a success without query`() {
        // When
        val result = CallsignQuery.parse("   ")

        // Then
        assertEquals(Result.Success(null), result)
    }

    @Test
    fun `given a single character when parsing then it is too short`() {
        assertEquals(Result.Failure(InvalidReason.TOO_SHORT), CallsignQuery.parse("I"))
    }

    @Test
    fun `given characters outside A-Z and 0-9 when parsing then they are rejected`() {
        assertEquals(Result.Failure(InvalidReason.INVALID_CHARACTERS), CallsignQuery.parse("IB-3412"))
        assertEquals(Result.Failure(InvalidReason.INVALID_CHARACTERS), CallsignQuery.parse("../IBE"))
        assertEquals(Result.Failure(InvalidReason.INVALID_CHARACTERS), CallsignQuery.parse("IBE?1"))
    }

    @Test
    fun `given more than eight characters when parsing then it is too long`() {
        assertEquals(Result.Failure(InvalidReason.TOO_LONG), CallsignQuery.parse("IBE123456"))
    }

    @Test
    fun `given exactly two and eight characters when parsing then both are valid`() {
        assertEquals("P1", callsignQuery("p1").value)
        assertEquals("EZY93ZAB", callsignQuery("EZY93ZAB").value)
    }

    @Test
    fun `given texts that normalize the same when building the cache key then the key is shared`() {
        // Given
        val typed = callsignQuery(" ibe 654")
        val clean = callsignQuery("IBE654")

        // Then
        assertEquals("CALLSIGN:IBE654", clean.cacheKey)
        assertEquals(clean.cacheKey, typed.cacheKey)
    }

    @Test
    fun `given an airline callsign with fewer than four digits when padding then the number gets four digits`() {
        assertEquals("IBE0654", callsignQuery("IBE654").zeroPadded()?.value)
        assertEquals("IBE0065A", callsignQuery("IBE65A").zeroPadded()?.value)
    }

    @Test
    fun `given a callsign that already has four digits when padding then there is nothing to pad`() {
        assertNull(callsignQuery("IBE0654").zeroPadded())
    }

    @Test
    fun `given a padded callsign that would exceed eight characters when padding then it is not applied`() {
        assertNull(callsignQuery("IBB8AQ").zeroPadded())
    }

    @Test
    fun `given a callsign that is not from an airline when padding then it is not applied`() {
        assertNull(callsignQuery("P1").zeroPadded())
        assertNull(callsignQuery("N123AB").zeroPadded())
    }
}
