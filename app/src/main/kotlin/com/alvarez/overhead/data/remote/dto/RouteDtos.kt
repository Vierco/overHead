package com.alvarez.overhead.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ruta de vrs-standing-data.adsb.lol (SPEC-0002 §Contratos de datos). */
@Serializable
data class RouteDto(
    val callsign: String? = null,
    @SerialName("_airports") val airports: List<AirportDto> = emptyList(),
)

@Serializable
data class AirportDto(
    val name: String? = null,
    val icao: String? = null,
    val iata: String? = null,
    val location: String? = null,
)
