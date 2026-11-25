package com.eventqr.app.core.network

import com.eventqr.app.core.session.SessionStore
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the token. Only UNAUTHENTICATED ends the session: the server also uses 401 for a wrong
 * password and, for marshals, a wrong event code.
 */
class AuthInterceptor(private val session: SessionStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = session.session.value?.token
            ?: return chain.proceed(chain.request())
        val response = chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $token").build())
        if (response.code == 401) {
            val code = runCatching {
                eventQrJson.decodeFromString<ErrorDto>(response.peekBody(4096).string()).code
            }.getOrNull()
            if (code == "UNAUTHENTICATED") session.expire(token)
        }
        return response
    }
}
