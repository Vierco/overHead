package com.alvarez.overhead.domain.model

import kotlin.math.roundToInt

/** Una milla náutica en kilómetros. También convierte nudos en km/h. */
const val KM_PER_NAUTICAL_MILE = 1.852

fun nauticalMilesToKm(nauticalMiles: Double): Double = nauticalMiles * KM_PER_NAUTICAL_MILE

fun knotsToKmh(knots: Double): Double = knots * KM_PER_NAUTICAL_MILE

/** Nivel de vuelo: centenas de pies, redondeado (34.000 ft → FL340). */
fun flightLevel(feet: Int): Int = (feet / 100.0).roundToInt()
