package com.alvarez.overhead.domain.model

/** Altitud barométrica. La API la da en pies o como la cadena `"ground"` (SPEC-0001). */
sealed interface Altitude {
    data object OnGround : Altitude

    data class Barometric(val feet: Int) : Altitude
}
