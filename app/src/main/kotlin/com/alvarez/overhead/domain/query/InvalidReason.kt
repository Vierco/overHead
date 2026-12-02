package com.alvarez.overhead.domain.query

/** Por qué un texto no es un indicativo buscable (SPEC-0001 RN-11). Ninguno llega a la red. */
enum class InvalidReason {
    TOO_SHORT,
    INVALID_CHARACTERS,
    TOO_LONG,
}
