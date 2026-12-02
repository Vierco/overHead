package com.alvarez.overhead.domain.query

/** Dirección ICAO de 24 bits en hexadecimal: el identificador que viaja en la navegación (SPEC-0002 RN-1). */
object AircraftHex {
    private val VALID = Regex("~?[0-9a-f]{6}", RegexOption.IGNORE_CASE)
    private const val NON_ICAO_PREFIX = "~"

    fun isValid(hex: String): Boolean = VALID.matches(hex)

    /** Las direcciones con `~` no son ICAO (TIS-B y similares): no tienen foto en planespotters. */
    fun isIcao(hex: String): Boolean = isValid(hex) && !hex.startsWith(NON_ICAO_PREFIX)
}
