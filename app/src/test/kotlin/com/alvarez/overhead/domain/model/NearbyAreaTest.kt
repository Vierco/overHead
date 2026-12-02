package com.alvarez.overhead.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class NearbyAreaTest {
    @Test
    fun `given an exact location when building the area then the center is rounded to two decimals`() {
        // When
        val area = NearbyArea.around(GeoPoint(lat = 40.4719, lon = -3.5626))

        // Then
        assertEquals(GeoPoint(lat = 40.47, lon = -3.56), area.center)
        assertEquals(NearbyArea.DEFAULT_RADIUS_KM, area.radiusKm)
    }

    @Test
    fun `given an area when building the cache key then it contains the rounded center and the radius`() {
        val area = NearbyArea.around(GeoPoint(lat = 40.4719, lon = -3.5626))

        assertEquals("AREA:40.47,-3.56,50", area.cacheKey)
    }

    @Test
    fun `given two close locations that round the same when building the areas then they share the cache key`() {
        val first = NearbyArea.around(GeoPoint(lat = 40.4719, lon = -3.5626))
        val second = NearbyArea.around(GeoPoint(lat = 40.4731, lon = -3.5598))

        assertEquals(first.cacheKey, second.cacheKey)
    }

    @Test
    fun `given a location that rounds differently when building the area then the cache key changes`() {
        val first = NearbyArea.around(GeoPoint(lat = 40.4719, lon = -3.5626))
        val moved = NearbyArea.around(GeoPoint(lat = 40.4789, lon = -3.5626))

        assertNotEquals(first.cacheKey, moved.cacheKey)
    }

    @Test
    fun `given a radius of 50 km when converting to nautical miles then it is rounded up to 27`() {
        assertEquals(27, NearbyArea.around(GeoPoint(lat = 0.0, lon = 0.0)).radiusNm)
    }

    @Test
    fun `given distances around the radius when checking containment then the edge is included`() {
        val area = NearbyArea.around(GeoPoint(lat = 0.0, lon = 0.0))

        assertTrue(area.contains(50.0))
        assertFalse(area.contains(50.01))
    }
}
