package com.alvarez.overhead.domain.model

/** Un avión del radar, con su distancia y su rumbo desde la posición del usuario. */
data class NearbyAircraft(val aircraft: Aircraft, val distanceKm: Double, val bearingDeg: Double)
