package com.alvarez.overhead.domain.model

import kotlin.math.abs

enum class FlightPhase {
    CLIMB,
    DESCENT,
    LEVEL,
    UNKNOWN,
    ;

    companion object {
        const val LEVEL_THRESHOLD_FPM = 300

        fun fromVerticalRate(verticalRateFpm: Int?): FlightPhase = when {
            verticalRateFpm == null -> UNKNOWN
            abs(verticalRateFpm) <= LEVEL_THRESHOLD_FPM -> LEVEL
            verticalRateFpm > 0 -> CLIMB
            else -> DESCENT
        }
    }
}
