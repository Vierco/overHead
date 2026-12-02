package com.alvarez.overhead.core

/**
 * Resultado tipado de una operación que puede fallar de forma esperada (RULES.md §Errores).
 *
 * Se usa en lugar de `kotlin.Result` para que el error sea un tipo cerrado del dominio y no un
 * `Throwable`: así cada capa sabe exactamente qué fallos puede recibir.
 */
sealed interface Result<out T, out E> {
    data class Success<out T>(val value: T) : Result<T, Nothing>

    data class Failure<out E>(val error: E) : Result<Nothing, E>
}

inline fun <T, E, R> Result<T, E>.map(transform: (T) -> R): Result<R, E> = when (this) {
    is Result.Success -> Result.Success(transform(value))
    is Result.Failure -> this
}

inline fun <T, E, F> Result<T, E>.mapError(transform: (E) -> F): Result<T, F> = when (this) {
    is Result.Success -> this
    is Result.Failure -> Result.Failure(transform(error))
}

/** Ejecuta [action] solo si es un éxito y devuelve el mismo resultado. Es `inline`, así que admite `suspend`. */
inline fun <T, E> Result<T, E>.onSuccess(action: (T) -> Unit): Result<T, E> {
    if (this is Result.Success) action(value)
    return this
}

inline fun <T, E, R> Result<T, E>.fold(onSuccess: (T) -> R, onFailure: (E) -> R): R = when (this) {
    is Result.Success -> onSuccess(value)
    is Result.Failure -> onFailure(error)
}
