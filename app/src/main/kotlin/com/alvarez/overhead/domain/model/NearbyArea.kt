package com.alvarez.overhead.domain.model

import kotlin.math.ceil
import kotlin.math.round

/**
 * Zona que consulta el radar: es la «query» del modo radar y su clave de caché (SPEC-0001 RN-1).
 *
 * El centro se redondea a 2 decimales (unos 1,1 km). Así, pequeños movimientos o la imprecisión de la
 * ubicación aproximada reutilizan la misma entrada de caché, y la posición exacta nunca sale del
 * dispositivo. Solo se construye con [around], que garantiza ese redondeo.
 */
@ConsistentCopyVisibility
data class NearbyArea private constructor(val center: GeoPoint, val radiusKm: Int) {
    /** La API recibe el radio en millas náuticas, redondeado hacia arriba (SPEC-0001 RN-2). */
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
