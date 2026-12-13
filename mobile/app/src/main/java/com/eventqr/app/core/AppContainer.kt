package com.eventqr.app.core

import androidx.compose.runtime.staticCompositionLocalOf
import com.eventqr.app.core.network.ApiService
import com.eventqr.app.core.network.AuthInterceptor
import com.eventqr.app.core.network.ExtensionApi
import com.eventqr.app.core.network.eventQrJson
import com.eventqr.app.core.session.SessionStorage
import com.eventqr.app.core.session.SessionStore
import java.util.concurrent.TimeUnit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AppContainer(baseUrl: String, storage: SessionStorage) {
    val session = SessionStore(storage)

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        // A sleeping free-tier server takes a minute or more to answer its first request.
        .readTimeout(120, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor(session))
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(http)
        .addConverterFactory(eventQrJson.asConverterFactory("application/json".toMediaType()))
        .build()

    val api: ApiService = retrofit.create(ApiService::class.java)
    val ext: ExtensionApi = retrofit.create(ExtensionApi::class.java)
}

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("No container") }
