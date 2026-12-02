package com.alvarez.overhead.domain.query

import com.alvarez.overhead.core.Result

@ConsistentCopyVisibility
data class CallsignQuery private constructor(val value: String) {
    val cacheKey: String get() = "CALLSIGN:$value"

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

        fun normalize(raw: String): String = raw.replace(WHITESPACE, "").uppercase()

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
