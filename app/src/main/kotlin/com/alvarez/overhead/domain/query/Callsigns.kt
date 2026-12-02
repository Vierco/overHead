package com.alvarez.overhead.domain.query

/** Reglas sobre indicativos que vienen de la propia API (SPEC-0001 RN-6 y RN-7). */
object Callsigns {
    private val VALID = Regex("[A-Z0-9]{2,8}")
    private val AIRLINE = Regex("([A-Z]{3})([0-9]+)([A-Z0-9]*)")

    /**
     * Formato que espera la fuente de rutas: sin ceros a la izquierda en el número de vuelo
     * (`IBE0621` → `IBE621`). Es la operación inversa de [CallsignQuery.zeroPadded], porque cada fuente
     * usa un formato. Devuelve `null` si el indicativo no es apto para construir la URL.
     */
    fun toRouteFormat(callsign: String): String? {
        val normalized = callsign.trim().uppercase()
        if (!VALID.matches(normalized)) return null
        val match = AIRLINE.matchEntire(normalized) ?: return normalized
        val (airline, number, suffix) = match.destructured
        return airline + number.trimStart('0').ifEmpty { "0" } + suffix
    }

    /** Código ICAO de la aerolínea (`IBE0654` → `IBE`), o `null` si no es un indicativo de aerolínea. */
    fun airlineCode(callsign: String): String? = AIRLINE.matchEntire(callsign.trim().uppercase())?.groupValues?.get(1)
}
