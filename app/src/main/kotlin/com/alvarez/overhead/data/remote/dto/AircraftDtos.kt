package com.alvarez.overhead.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class AircraftResponseDto(val ac: List<AircraftDto> = emptyList())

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
    val dst: Double? = null,
    val dir: Double? = null,
    val tas: Double? = null,
    val mach: Double? = null,
    @SerialName("wd") val windDirection: Double? = null,
    @SerialName("ws") val windSpeed: Double? = null,
    @SerialName("mag_heading") val magneticHeading: Double? = null,
)
