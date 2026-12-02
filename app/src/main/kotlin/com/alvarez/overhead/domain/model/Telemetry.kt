package com.alvarez.overhead.domain.model

/** Datos de vuelo adicionales que el avión emite solo a veces (SPEC-0002 RF-6). */
data class Telemetry(
    val trueAirspeedKt: Int? = null,
    val mach: Double? = null,
    val wind: Wind? = null,
    val magneticHeadingDeg: Double? = null,
)

/** Viento estimado. Solo existe si la API da a la vez dirección (`wd`) y velocidad (`ws`). */
data class Wind(val directionDeg: Int, val speedKt: Int)
