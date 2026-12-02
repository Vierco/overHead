package com.alvarez.overhead.data.remote

import android.util.Log
import com.alvarez.overhead.core.Result
import com.alvarez.overhead.domain.error.DataError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "SafeApiCall"
private const val HTTP_TOO_MANY_REQUESTS = 429

/**
 * Ejecuta una llamada de red en [dispatcher] y traduce sus excepciones a [DataError] (RULES.md §Errores).
 *
 * - `CancellationException` se **relanza siempre**: la cancelación es el mecanismo de ADR-0005.
 * - Solo se registra el tipo de error, nunca la URL ni el cuerpo (contienen la ubicación).
 */
suspend fun <T> safeApiCall(dispatcher: CoroutineDispatcher, call: suspend () -> T): Result<T, DataError> =
    withContext(dispatcher) {
        try {
            Result.Success(call())
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            Result.Failure(e.toDataError())
        } catch (e: InterruptedIOException) {
            // SocketTimeoutException y el timeout de llamada de OkHttp heredan de esta clase.
            Result.Failure(DataError.Timeout).also { logFailure(e) }
        } catch (e: IOException) {
            // Sin red, DNS o conexión rechazada.
            Result.Failure(DataError.NoConnection).also { logFailure(e) }
        } catch (e: SerializationException) {
            Result.Failure(DataError.InvalidResponse).also { logFailure(e) }
        }
    }

internal fun HttpException.toDataError(): DataError = when (code()) {
    HTTP_TOO_MANY_REQUESTS -> DataError.RateLimited
    else -> DataError.Server(code())
}

private fun logFailure(e: Exception) {
    Log.w(TAG, "Fallo de red: ${e::class.simpleName}")
}
