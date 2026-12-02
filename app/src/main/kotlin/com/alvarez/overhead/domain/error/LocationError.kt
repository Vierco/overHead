package com.alvarez.overhead.domain.error

/** Por qué no se pudo obtener la ubicación del usuario (SPEC-0001 §Errores). */
sealed interface LocationError {
    /** Red de seguridad: la UI pide el permiso antes de llegar aquí. */
    data object PermissionMissing : LocationError

    /** La ubicación está desactivada en los ajustes del sistema. */
    data object Disabled : LocationError

    /** Sin posición dentro del tiempo límite y sin última posición conocida. */
    data object Unavailable : LocationError
}
