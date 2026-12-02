package com.alvarez.overhead.data.cache

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class TtlCacheTest {
    private val timeSource = TestTimeSource()
    private val cache = TtlCache<String, String>(ttl = 2.minutes, maxEntries = 3, timeSource = timeSource)

    @Test
    fun `given a stored value when read within the ttl then it is returned`() = runTest {
        // Given
        cache.put("CALLSIGN:IBE0654", "vuelo")

        // When
        timeSource += 1.minutes + 59.seconds

        // Then
        assertEquals("vuelo", cache.get("CALLSIGN:IBE0654"))
    }

    @Test
    fun `given a stored value when the ttl has elapsed then it is expired`() = runTest {
        // Given
        cache.put("CALLSIGN:IBE0654", "vuelo")

        // When
        timeSource += 2.minutes

        // Then
        assertNull(cache.get("CALLSIGN:IBE0654"))
    }

    @Test
    fun `given an unknown key when read then there is no value`() = runTest {
        assertNull(cache.get("AREA:40.47,-3.56,50"))
    }

    @Test
    fun `given an expired value when stored again then the ttl starts over`() = runTest {
        // Given
        cache.put("key", "viejo")
        timeSource += 3.minutes

        // When
        cache.put("key", "nuevo")
        timeSource += 1.minutes

        // Then
        assertEquals("nuevo", cache.get("key"))
    }

    @Test
    fun `given the max entries is reached when storing a new one then the oldest is evicted`() = runTest {
        // Given
        cache.put("a", "1")
        cache.put("b", "2")
        cache.put("c", "3")

        // When
        cache.put("d", "4")

        // Then
        assertNull(cache.get("a"))
        assertEquals("4", cache.get("d"))
    }

    @Test
    fun `given an entry that is stored again when evicting then it counts as the newest`() = runTest {
        // Given
        cache.put("a", "1")
        cache.put("b", "2")
        cache.put("c", "3")
        cache.put("a", "1 bis")

        // When
        cache.put("d", "4")

        // Then
        assertEquals("1 bis", cache.get("a"))
        assertNull(cache.get("b"))
    }
}
