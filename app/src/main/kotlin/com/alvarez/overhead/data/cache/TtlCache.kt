package com.alvarez.overhead.data.cache

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * Caché en memoria con caducidad (ADR-0004).
 *
 * - Una entrada es válida mientras `elapsedNow() < ttl`; caducada, [get] la descarta y devuelve `null`.
 * - El tiempo sale de un [TimeSource] monotónico inyectado: no le afecta que cambie la hora del sistema y
 *   en los tests se controla con `TestTimeSource`, sin esperas reales.
 * - Un [Mutex] hace atómicas las operaciones compuestas (purga y desalojo). Nunca se mantiene durante una
 *   llamada de red: quien usa la caché consulta, suelta el lock, va a red y después guarda.
 * - Con [maxEntries] alcanzado, se descarta la entrada más antigua.
 */
class TtlCache<K : Any, V : Any>(
    private val ttl: Duration,
    private val maxEntries: Int,
    private val timeSource: TimeSource.WithComparableMarks,
) {
    private val mutex = Mutex()
    private val entries = LinkedHashMap<K, Entry<V>>()

    suspend fun get(key: K): V? = mutex.withLock {
        val entry = entries[key] ?: return@withLock null
        if (entry.isValid()) {
            entry.value
        } else {
            entries.remove(key)
            null
        }
    }

    suspend fun put(key: K, value: V) {
        mutex.withLock {
            entries.values.removeAll { !it.isValid() }
            // Se quita antes de insertar para que la entrada pase a ser la más reciente.
            entries.remove(key)
            entries[key] = Entry(value, timeSource.markNow())
            while (entries.size > maxEntries) {
                entries.remove(entries.keys.first())
            }
        }
    }

    private fun Entry<V>.isValid(): Boolean = storedAt.elapsedNow() < ttl

    private class Entry<V>(val value: V, val storedAt: ComparableTimeMark)
}
