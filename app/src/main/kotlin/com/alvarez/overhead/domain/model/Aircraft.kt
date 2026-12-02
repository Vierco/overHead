package com.alvarez.overhead.domain.model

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
    val isAirborne: Boolean get() = altitude is Altitude.Barometric

    val flightPhase: FlightPhase get() = FlightPhase.fromVerticalRate(verticalRateFpm)
}
