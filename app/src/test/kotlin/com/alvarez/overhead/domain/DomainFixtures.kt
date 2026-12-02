package com.alvarez.overhead.domain

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.model.Aircraft
import com.alvarez.overhead.domain.model.Altitude
import com.alvarez.overhead.domain.model.NearbyAircraft
import com.alvarez.overhead.domain.query.CallsignQuery

/** Datos de prueba de domain. Los valores por defecto son de un vuelo real (fixture `callsign_ibe0654.json`). */
fun aircraft(
    hex: String = "345691",
    callsign: String? = "IBE0654",
    altitude: Altitude? = Altitude.Barometric(4900),
): Aircraft = Aircraft(
    hex = hex,
    callsign = callsign,
    registration = "EC-NZP",
    typeCode = "A20N",
    altitude = altitude,
    verticalRateFpm = 768,
    groundSpeedKt = 166.0,
    trackDeg = 359.3,
    squawk = "1000",
    position = null,
)

fun nearby(
    hex: String = "345691",
    distanceKm: Double = 10.0,
    altitude: Altitude? = Altitude.Barometric(4900),
): NearbyAircraft = NearbyAircraft(
    aircraft = aircraft(hex = hex, altitude = altitude),
    distanceKm = distanceKm,
    bearingDeg = 42.0,
)

/** Construye una [CallsignQuery] válida; falla el test si el texto no lo es. */
fun callsignQuery(raw: String): CallsignQuery {
    val query = (CallsignQuery.parse(raw) as? Result.Success)?.value
    return checkNotNull(query) { "«$raw» no es un indicativo válido" }
}
