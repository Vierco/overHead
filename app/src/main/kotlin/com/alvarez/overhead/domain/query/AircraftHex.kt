package com.alvarez.overhead.domain.query

object AircraftHex {
    private val VALID = Regex("~?[0-9a-f]{6}", RegexOption.IGNORE_CASE)
    private const val NON_ICAO_PREFIX = "~"

    fun isValid(hex: String): Boolean = VALID.matches(hex)

    fun isIcao(hex: String): Boolean = isValid(hex) && !hex.startsWith(NON_ICAO_PREFIX)
}
