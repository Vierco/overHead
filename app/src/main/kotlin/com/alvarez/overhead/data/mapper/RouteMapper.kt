package com.alvarez.overhead.data.mapper

import com.alvarez.overhead.data.remote.dto.AirportDto
import com.alvarez.overhead.data.remote.dto.RouteDto
import com.alvarez.overhead.domain.model.Airport
import com.alvarez.overhead.domain.model.Route

private const val MIN_AIRPORTS = 2

/**
 * Origen = primer aeropuerto y destino = último; las escalas intermedias se omiten. Con menos de dos
 * aeropuertos no hay ruta (SPEC-0002 RN-4).
 */
fun RouteDto.toRoute(): Route? {
    if (airports.size < MIN_AIRPORTS) return null
    return Route(origin = airports.first().toAirport(), destination = airports.last().toAirport())
}

private fun AirportDto.toAirport(): Airport = Airport(
    icao = icao.cleaned(),
    iata = iata.cleaned(),
    name = name.cleaned(),
    city = location.cleaned(),
)

private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
