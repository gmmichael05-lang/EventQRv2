package com.eventqr.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.eventqr.app.core.LocalContainer
import com.eventqr.app.core.ui.EventQrTheme
import com.eventqr.app.navigation.AppNav

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as EventQrApp).container
        setContent {
            EventQrTheme {
                CompositionLocalProvider(LocalContainer provides container) { AppNav() }
            }
        }
    }
}
