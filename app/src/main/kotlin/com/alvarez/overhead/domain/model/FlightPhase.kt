package com.alvarez.overhead.domain.model

import kotlin.math.abs

/** Fase de vuelo derivada de la tasa vertical (SPEC-0001 RN-4). */
enum class FlightPhase {
    CLIMB,
    DESCENT,
    LEVEL,
    UNKNOWN,
    ;

    companion object {
        /** Por encima de este valor absoluto (pies/minuto) se considera ascenso o descenso. */
        const val LEVEL_THRESHOLD_FPM = 300

        fun fromVerticalRate(verticalRateFpm: Int?): FlightPhase = when {
            verticalRateFpm == null -> UNKNOWN
            abs(verticalRateFpm) <= LEVEL_THRESHOLD_FPM -> LEVEL
            verticalRateFpm > 0 -> CLIMB
            else -> DESCENT
        }
    }
}
