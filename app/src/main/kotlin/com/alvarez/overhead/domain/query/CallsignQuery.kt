package com.alvarez.overhead.domain.query

import com.alvarez.overhead.core.Result

/**
 * Indicativo ICAO ya normalizado y validado: la «query» de la búsqueda (SPEC-0001 RN-10 a RN-13).
 *
 * Solo se construye con [parse], así que cualquier instancia es segura para usarla en una URL.
 */
@ConsistentCopyVisibility
data class CallsignQuery private constructor(val value: String) {
    val cacheKey: String get() = "CALLSIGN:$value"

    /**
     * Variante con el número rellenado a 4 cifras (`IBE654` → `IBE0654`), o `null` si no aplica.
     *
     * La API solo encuentra el indicativo exacto que emite el avión, y las aerolíneas suelen emitir el
     * número con 4 cifras (SPEC-0001 RN-13).
     */
    fun zeroPadded(): CallsignQuery? {
        val match = SHORT_AIRLINE_NUMBER.matchEntire(value) ?: return null
        val (airline, number, suffix) = match.destructured
        val padded = airline + number.padStart(AIRLINE_NUMBER_DIGITS, '0') + suffix
        return if (padded.length <= MAX_LENGTH) CallsignQuery(padded) else null
    }

    companion object {
        const val MIN_LENGTH = 2
        const val MAX_LENGTH = 8
        private const val AIRLINE_NUMBER_DIGITS = 4
        private val WHITESPACE = Regex("\\s+")
        private val ALLOWED = Regex("[A-Z0-9]+")
        private val SHORT_AIRLINE_NUMBER = Regex("([A-Z]{3})([0-9]{1,3})([A-Z]{0,2})")

        /** Quita todos los espacios, también los internos, y pasa a mayúsculas (RN-10). */
        fun normalize(raw: String): String = raw.replace(WHITESPACE, "").uppercase()

        /**
         * Normaliza y valida el texto del usuario (RN-11).
         *
         * Devuelve `Success(null)` si queda vacío: no es un error, significa «modo radar».
         */
        fun parse(raw: String): Result<CallsignQuery?, InvalidReason> {
            val normalized = normalize(raw)
            return when {
                normalized.isEmpty() -> Result.Success(null)
                !ALLOWED.matches(normalized) -> Result.Failure(InvalidReason.INVALID_CHARACTERS)
                normalized.length < MIN_LENGTH -> Result.Failure(InvalidReason.TOO_SHORT)
                normalized.length > MAX_LENGTH -> Result.Failure(InvalidReason.TOO_LONG)
                else -> Result.Success(CallsignQuery(normalized))
            }
        }
    }
}
