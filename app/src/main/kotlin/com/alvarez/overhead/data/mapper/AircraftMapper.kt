package com.alvarez.overhead.data.mapper

import com.alvarez.overhead.data.remote.dto.AircraftDto
import com.alvarez.overhead.domain.model.Aircraft
import com.alvarez.overhead.domain.model.Altitude
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.model.NearbyAircraft
import com.alvarez.overhead.domain.model.Telemetry
import com.alvarez.overhead.domain.model.Wind
import com.alvarez.overhead.domain.model.nauticalMilesToKm
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlin.math.roundToInt

private const val ON_GROUND = "ground"

/** Un indicativo útil solo tiene `A-Z0-9`; ADS-B rellena con `@` los vacíos (`"@@@@@@@@"`). */
private val VALID_CALLSIGN = Regex("[A-Z0-9]{1,8}")

/** DTO de adsb.lol → [Aircraft]. `null` si no trae hex, que es el identificador obligatorio. */
fun AircraftDto.toAircraft(): Aircraft? {
    val id = hex?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
    return Aircraft(
        hex = id,
        callsign = flight?.trim()?.uppercase()?.takeIf { VALID_CALLSIGN.matches(it) },
        registration = registration.cleaned(),
        typeCode = typeCode.cleaned(),
        altitude = altBaro.toAltitude(),
        verticalRateFpm = baroRate?.roundToInt(),
        groundSpeedKt = groundSpeed,
        trackDeg = track,
        squawk = squawk.cleaned(),
        position = if (lat != null && lon != null) GeoPoint(lat, lon) else null,
        telemetry = Telemetry(
            trueAirspeedKt = tas?.roundToInt(),
            mach = mach,
            wind = toWind(),
            magneticHeadingDeg = magneticHeading,
        ),
    )
}

/**
 * DTO de `/v2/point` → [NearbyAircraft]. `null` si falta la distancia o el rumbo, porque sin ellos no se
 * puede situar en el radar (SPEC-0001 RN-3).
 */
fun AircraftDto.toNearbyAircraft(): NearbyAircraft? {
    val distanceNm = dst ?: return null
    val bearing = dir ?: return null
    val aircraft = toAircraft() ?: return null
    return NearbyAircraft(aircraft = aircraft, distanceKm = nauticalMilesToKm(distanceNm), bearingDeg = bearing)
}

/** `"ground"` → en tierra; número → pies; cualquier otra cosa → desconocida, sin romper el parseo. */
private fun JsonPrimitive?.toAltitude(): Altitude? = when {
    this == null -> null
    isString && content == ON_GROUND -> Altitude.OnGround
    isString -> null
    else -> doubleOrNull?.let { Altitude.Barometric(it.roundToInt()) }
}

/** El viento solo tiene sentido con dirección y velocidad a la vez (SPEC-0002 §Casos borde). */
private fun AircraftDto.toWind(): Wind? {
    val direction = windDirection ?: return null
    val speed = windSpeed ?: return null
    return Wind(directionDeg = direction.roundToInt(), speedKt = speed.roundToInt())
}

private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
