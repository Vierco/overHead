package com.alvarez.overhead.domain.model

import kotlin.math.floor

/** Ocho sectores de 45° centrados en cada punto cardinal (SPEC-0002 RN-7). */
enum class CardinalDirection {
    N,
    NE,
    E,
    SE,
    S,
    SW,
    W,
    NW,
    ;

    companion object {
        private const val FULL_CIRCLE = 360.0
        private const val SECTOR = 45.0

        /** `337,5 ≤ x < 22,5` es Norte. Acepta grados negativos o mayores de 360. */
        fun fromDegrees(degrees: Double): CardinalDirection {
            val normalized = ((degrees % FULL_CIRCLE) + FULL_CIRCLE) % FULL_CIRCLE
            val index = floor((normalized + SECTOR / 2) / SECTOR).toInt() % entries.size
            return entries[index]
        }
    }
}
