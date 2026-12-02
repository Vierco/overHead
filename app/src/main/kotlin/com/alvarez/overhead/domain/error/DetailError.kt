package com.alvarez.overhead.domain.error

/** Fallo al obtener el avión del detalle (SPEC-0002 §Errores). */
sealed interface DetailError {
    /** No está en memoria ni emitiendo, o el hex no es válido. */
    data object NotFound : DetailError

    data class Data(val error: DataError) : DetailError
}
