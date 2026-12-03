package com.logit.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import com.logit.app.core.session.KeychainSessionStore
import com.logit.app.core.storage.KeychainTextStore
import com.logit.app.navigation.DeepLinks
import platform.Foundation.NSBundle

/** Backend address from Info.plist (`LogItApiBaseUrl`, set from `API_BASE_URL` in Config.xcconfig). */
private val container: AppContainer by lazy {
    val baseUrl = NSBundle.mainBundle.objectForInfoDictionaryKey("LogItApiBaseUrl") as? String ?: "http://localhost:8080"
    AppContainer(
        baseUrl,
        KeychainSessionStore(),
        KeychainTextStore("com.logit.app.workout", "current"),
        KeychainTextStore("com.logit.app.feedback", "drafts"),
        com.logit.app.video.IosVideoReducer(),
        com.logit.app.export.IosFileSharer(),
    )
}

/**
 * Screens handle the keyboard themselves (`imePadding` in LogItScreen), so the default iOS behavior
 * of shifting the whole view above the keyboard is turned off. With both active, the end of the
 * scrollable content ended up behind the keyboard and could not be reached.
 *
 * Parallel rendering encodes the frame on a separate thread, so a frame that is expensive to
 * compose (a screen entering during a transition) is less likely to be dropped.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun MainViewController() = ComposeUIViewController(
    configure = {
        onFocusBehavior = OnFocusBehavior.DoNothing
        parallelRendering = true
    },
) { App(container) }

/** Called from SwiftUI `onOpenURL` for Universal Links and the `logit://` scheme (research R8). */
fun handleDeepLink(url: String): Boolean = DeepLinks.handle(url)
