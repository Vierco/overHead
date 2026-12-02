package com.alvarez.overhead.data.cache

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Único sitio donde se definen los TTL y los tamaños de las cachés (AGENTS.md §13, ADR-0004). */
object CachePolicy {
    /** Búsquedas por indicativo y zonas del radar. */
    val QUERY_TTL: Duration = 2.minutes
    const val QUERY_MAX_ENTRIES = 20

    /** Rutas: la de un indicativo no cambia durante una sesión. */
    val ROUTE_TTL: Duration = 6.hours
    const val ROUTE_MAX_ENTRIES = 200
}
