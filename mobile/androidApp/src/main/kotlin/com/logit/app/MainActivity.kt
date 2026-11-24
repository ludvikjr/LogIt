package com.logit.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.logit.app.navigation.DeepLinks

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleDeepLink(intent)
        val container = (application as LogItApplication).container
        setContent { App(container) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    /** App Link `https://<host>/r/reset-password#token=…` or `logit://reset-password#token=…` (FR-023). */
    private fun handleDeepLink(intent: Intent?) {
        intent?.dataString?.let(DeepLinks::handle)
    }
}
