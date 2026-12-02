package com.alvarez.overhead.domain.model

import kotlin.math.floor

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

        fun fromDegrees(degrees: Double): CardinalDirection {
            val normalized = ((degrees % FULL_CIRCLE) + FULL_CIRCLE) % FULL_CIRCLE
            val index = floor((normalized + SECTOR / 2) / SECTOR).toInt() % entries.size
            return entries[index]
        }
    }
}
