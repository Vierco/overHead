package com.alvarez.overhead.data.remote

import kotlinx.serialization.json.Json

/**
 * Única configuración de `Json` (RULES.md §Serialización). La usan Retrofit y los tests de los mappers
 * con las fixtures reales, para que ambos lean exactamente igual.
 */
val networkJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}
