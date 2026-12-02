package com.alvarez.overhead.domain.model

import kotlin.math.ceil
import kotlin.math.round

@ConsistentCopyVisibility
data class NearbyArea private constructor(val center: GeoPoint, val radiusKm: Int) {
    val radiusNm: Int get() = ceil(radiusKm / KM_PER_NAUTICAL_MILE).toInt()

    val cacheKey: String get() = "AREA:${center.lat},${center.lon},$radiusKm"

    fun contains(distanceKm: Double): Boolean = distanceKm <= radiusKm

    companion object {
        const val DEFAULT_RADIUS_KM = 50
        private const val ROUNDING_FACTOR = 100.0

        fun around(location: GeoPoint, radiusKm: Int = DEFAULT_RADIUS_KM): NearbyArea =
            NearbyArea(GeoPoint(location.lat.roundedTo2(), location.lon.roundedTo2()), radiusKm)

        private fun Double.roundedTo2(): Double = round(this * ROUNDING_FACTOR) / ROUNDING_FACTOR
    }
}
