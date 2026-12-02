package com.alvarez.overhead.domain.model

sealed interface Altitude {
    data object OnGround : Altitude

    data class Barometric(val feet: Int) : Altitude
}
