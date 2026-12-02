package com.alvarez.overhead.data.cache

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

object CachePolicy {
    val QUERY_TTL: Duration = 2.minutes
    const val QUERY_MAX_ENTRIES = 20

    val ROUTE_TTL: Duration = 6.hours
    const val ROUTE_MAX_ENTRIES = 200
}
