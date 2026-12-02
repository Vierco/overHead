package com.alvarez.overhead.domain.query

object Callsigns {
    private val VALID = Regex("[A-Z0-9]{2,8}")
    private val AIRLINE = Regex("([A-Z]{3})([0-9]+)([A-Z0-9]*)")

    fun toRouteFormat(callsign: String): String? {
        val normalized = callsign.trim().uppercase()
        if (!VALID.matches(normalized)) return null
        val match = AIRLINE.matchEntire(normalized) ?: return normalized
        val (airline, number, suffix) = match.destructured
        return airline + number.trimStart('0').ifEmpty { "0" } + suffix
    }

    fun airlineCode(callsign: String): String? = AIRLINE.matchEntire(callsign.trim().uppercase())?.groupValues?.get(1)
}
