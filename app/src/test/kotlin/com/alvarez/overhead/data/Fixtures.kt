package com.alvarez.overhead.data

import com.alvarez.overhead.data.remote.networkJson

/**
 * Respuestas reales de las APIs capturadas el 2026-12-01 (TESTING.md §5). Se decodifican con el mismo
 * `Json` que usa Retrofit en producción.
 */
object Fixtures {
    fun read(path: String): String {
        val resource = Fixtures::class.java.classLoader?.getResource("fixtures/$path")
        return requireNotNull(resource) { "No existe la fixture $path" }.readText()
    }

    inline fun <reified T> decode(path: String): T = networkJson.decodeFromString<T>(read(path))
}
