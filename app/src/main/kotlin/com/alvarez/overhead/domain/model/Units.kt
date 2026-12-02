package com.alvarez.overhead.domain.model

import kotlin.math.roundToInt

const val KM_PER_NAUTICAL_MILE = 1.852

fun nauticalMilesToKm(nauticalMiles: Double): Double = nauticalMiles * KM_PER_NAUTICAL_MILE

fun knotsToKmh(knots: Double): Double = knots * KM_PER_NAUTICAL_MILE

fun flightLevel(feet: Int): Int = (feet / 100.0).roundToInt()
