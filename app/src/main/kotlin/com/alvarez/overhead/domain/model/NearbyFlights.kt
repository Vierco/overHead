package com.alvarez.overhead.domain.model

/** Resultado del radar: la zona consultada (centro redondeado + radio) y los vuelos que hay en ella. */
data class NearbyFlights(val area: NearbyArea, val flights: List<NearbyAircraft>)
