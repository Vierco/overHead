package com.alvarez.overhead.domain.model

/**
 * Un avión tal como lo describe su transpondedor en el momento de la consulta.
 *
 * Todos los campos salvo [hex] son opcionales porque la API los omite cuando el avión no los emite.
 */
data class Aircraft(
    val hex: String,
    val callsign: String?,
    val registration: String?,
    val typeCode: String?,
    val altitude: Altitude?,
    val verticalRateFpm: Int?,
    val groundSpeedKt: Double?,
    val trackDeg: Double?,
    val squawk: String?,
    val position: GeoPoint?,
    val telemetry: Telemetry = Telemetry(),
) {
    /** Solo cuenta como «en vuelo» con altitud numérica (SPEC-0001 RN-3). */
    val isAirborne: Boolean get() = altitude is Altitude.Barometric

    val flightPhase: FlightPhase get() = FlightPhase.fromVerticalRate(verticalRateFpm)
}
