package com.alvarez.overhead.data.remote

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.data.Fixtures
import com.alvarez.overhead.domain.error.DataError
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SafeApiCallTest {
    private val dispatcher = StandardTestDispatcher()

    @Test
    fun `given a successful call when executed then it returns the value`() = runTest(dispatcher) {
        assertEquals(Result.Success("ok"), safeApiCall(dispatcher) { "ok" })
    }

    @Test
    fun `given a 429 with a plain text body when executed then it is rate limited`() = runTest(dispatcher) {
        // Given
        val body = Fixtures.read("adsblol/rate_limited_429.txt").toResponseBody("text/plain".toMediaType())

        // When
        val result = safeApiCall(dispatcher) { throw HttpException(Response.error<Unit>(429, body)) }

        // Then
        assertEquals(Result.Failure(DataError.RateLimited), result)
    }

    @Test
    fun `given a server error when executed then it keeps the http code`() = runTest(dispatcher) {
        val result = safeApiCall(dispatcher) { throw httpError(503) }

        assertEquals(Result.Failure(DataError.Server(503)), result)
    }

    @Test
    fun `given a socket or call timeout when executed then it is a timeout`() = runTest(dispatcher) {
        assertEquals(Result.Failure(DataError.Timeout), safeApiCall(dispatcher) { throw SocketTimeoutException() })
        assertEquals(Result.Failure(DataError.Timeout), safeApiCall(dispatcher) { throw InterruptedIOException() })
    }

    @Test
    fun `given no network when executed then it is no connection`() = runTest(dispatcher) {
        assertEquals(Result.Failure(DataError.NoConnection), safeApiCall(dispatcher) { throw UnknownHostException() })
        assertEquals(Result.Failure(DataError.NoConnection), safeApiCall(dispatcher) { throw ConnectException() })
    }

    @Test
    fun `given an unexpected payload when executed then it is an invalid response`() = runTest(dispatcher) {
        val result = safeApiCall(dispatcher) { throw SerializationException("campo inesperado") }

        assertEquals(Result.Failure(DataError.InvalidResponse), result)
    }

    @Test
    fun `given the coroutine is cancelled when executed then the cancellation is rethrown`() = runTest(dispatcher) {
        assertFailsWith<CancellationException> {
            safeApiCall(dispatcher) { throw CancellationException("búsqueda sustituida") }
        }
    }

    private fun httpError(code: Int): HttpException =
        HttpException(Response.error<Unit>(code, "".toResponseBody("text/plain".toMediaType())))
}
