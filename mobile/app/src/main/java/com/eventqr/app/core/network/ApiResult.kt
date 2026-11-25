package com.eventqr.app.core.network

import java.io.IOException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import retrofit2.Response

sealed interface ApiResult<out T> {
    data class Ok<T>(val value: T) : ApiResult<T>

    sealed interface Problem : ApiResult<Nothing> {
        val message: String
        val nextStep: String
    }

    data class Failure(
        val code: String,
        override val message: String,
        override val nextStep: String,
        val fieldErrors: Map<String, String>,
        val httpStatus: Int,
    ) : Problem

    data object NetworkError : Problem {
        override val message = "No connection to the server."
        override val nextStep = "Check your internet connection and try again."
    }
}

/** Turns a call into a result. Cancellation is not caught. */
suspend fun <T> apiCall(block: suspend () -> T): ApiResult<T> = try {
    val value = block()
    if (value is Response<*> && !value.isSuccessful) throw HttpException(value)
    ApiResult.Ok(value)
} catch (e: HttpException) {
    failure(e.code(), e.response()?.errorBody()?.string())
} catch (e: SerializationException) {
    failure(0, null)
} catch (e: IOException) {
    ApiResult.NetworkError
}

private fun failure(status: Int, body: String?): ApiResult.Failure {
    val error = body?.let { runCatching { eventQrJson.decodeFromString<ErrorDto>(it) }.getOrNull() }
        ?: ErrorDto(code = "SERVER_ERROR", message = "The server sent an unexpected reply.", nextStep = "Try again in a moment.")
    return ApiResult.Failure(error.code, error.message, error.nextStep, error.fieldErrors, status)
}
