package com.alvarez.overhead.core

import kotlinx.coroutines.CoroutineDispatcher

/** Todos los dispatchers apuntan al de test, para controlar el tiempo virtual desde `runTest`. */
class TestDispatcherProvider(dispatcher: CoroutineDispatcher) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
}
