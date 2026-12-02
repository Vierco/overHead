package com.alvarez.overhead.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

/** Respuesta común de `/v2/point`, `/v2/callsign` y `/v2/hex` de adsb.lol (SPEC-0001 y SPEC-0002). */
@Serializable
data class AircraftResponseDto(val ac: List<AircraftDto> = emptyList())

/**
 * Un avión según adsb.lol. Todos los campos son opcionales: la API omite los que el avión no emite.
 * Solo se declaran los que usa la app; el resto se ignora (`ignoreUnknownKeys`).
 */
@Serializable
data class AircraftDto(
    val hex: String? = null,
    val flight: String? = null,
    @SerialName("r") val registration: String? = null,
    @SerialName("t") val typeCode: String? = null,
    // Número en pies o la cadena "ground": se lee como primitivo y lo interpreta el mapper.
    @SerialName("alt_baro") val altBaro: JsonPrimitive? = null,
    @SerialName("baro_rate") val baroRate: Double? = null,
    @SerialName("gs") val groundSpeed: Double? = null,
    val track: Double? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val squawk: String? = null,
    // Solo en /v2/point: distancia (NM) y rumbo (grados) desde el punto consultado.
    val dst: Double? = null,
    val dir: Double? = null,
    val tas: Double? = null,
    val mach: Double? = null,
    @SerialName("wd") val windDirection: Double? = null,
    @SerialName("ws") val windSpeed: Double? = null,
    @SerialName("mag_heading") val magneticHeading: Double? = null,
)
