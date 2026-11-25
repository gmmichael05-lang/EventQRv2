package com.eventqr.app.core.session

import android.content.Context
import com.eventqr.app.core.network.SessionDto
import com.eventqr.app.core.network.eventQrJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString

interface SessionStorage {
    fun load(): String?
    fun save(value: String?)
}

/** App-private storage; backup is off in the manifest. */
class PreferencesStorage(context: Context) : SessionStorage {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)
    override fun load(): String? = prefs.getString("session", null)
    override fun save(value: String?) {
        prefs.edit().apply { if (value == null) remove("session") else putString("session", value) }.apply()
    }
}

class SessionStore(private val storage: SessionStorage) {
    private val state = MutableStateFlow(read())
    val session: StateFlow<SessionDto?> = state.asStateFlow()

    fun signIn(session: SessionDto) {
        storage.save(eventQrJson.encodeToString(session))
        state.value = session
    }

    fun signOut() {
        storage.save(null)
        state.value = null
    }

    /** A late reply to an old token must not sign out a newer session. */
    fun expire(token: String) {
        if (state.value?.token == token) signOut()
    }

    private fun read(): SessionDto? = storage.load()?.let {
        runCatching { eventQrJson.decodeFromString<SessionDto>(it) }.getOrNull()
    }
}
