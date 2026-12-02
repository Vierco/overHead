package com.alvarez.overhead.core

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Dispatchers inyectados (AGENTS.md §3): ninguna clase testeable escribe `Dispatchers.IO` a fuego. En los
 * tests se sustituyen por el dispatcher de `runTest`.
 */
interface DispatcherProvider {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
}
