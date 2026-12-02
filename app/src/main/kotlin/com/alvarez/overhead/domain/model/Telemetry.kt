package com.alvarez.overhead.domain.model

data class Telemetry(
    val trueAirspeedKt: Int? = null,
    val mach: Double? = null,
    val wind: Wind? = null,
    val magneticHeadingDeg: Double? = null,
)

data class Wind(val directionDeg: Int, val speedKt: Int)
