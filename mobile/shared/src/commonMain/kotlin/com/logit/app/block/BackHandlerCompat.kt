package com.logit.app.block

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler

/** System back (Android back button, iOS edge swipe) routed to [onBack] while [enabled]. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun BackHandlerCompat(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}
