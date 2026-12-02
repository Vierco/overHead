package com.alvarez.overhead.domain.model

/**
 * Lo que necesita el detalle de un avión: el avión y, si venía del radar, su distancia al usuario
 * (SPEC-0002 RN-2).
 */
data class AircraftSnapshot(val aircraft: Aircraft, val distanceKm: Double? = null)
