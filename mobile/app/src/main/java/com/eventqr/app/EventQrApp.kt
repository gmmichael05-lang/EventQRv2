package com.eventqr.app

import android.app.Application
import com.eventqr.app.core.AppContainer
import com.eventqr.app.core.session.PreferencesStorage

class EventQrApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(BuildConfig.BASE_URL, PreferencesStorage(this))
    }
}
