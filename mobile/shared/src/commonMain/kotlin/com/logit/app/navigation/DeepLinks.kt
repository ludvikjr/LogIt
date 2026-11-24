package com.logit.app.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reads the reset token from the emailed link (contracts/deep-links.md): App Link / Universal
 * Link `https://<host>/r/reset-password#token=…` or custom scheme `logit://reset-password#token=…`.
 * The token is in the URL fragment and is only ever sent to the API in a request body.
 */
object DeepLinkParser {
    private val tokenPattern = Regex("^[A-Za-z0-9_-]{20,128}$")

    fun resetToken(url: String): String? {
        val hashIndex = url.indexOf('#')
        if (hashIndex < 0) return null
        val base = url.substring(0, hashIndex).substringBefore('?').trimEnd('/')
        val isReset = base.startsWith("logit://reset-password") ||
            (base.startsWith("https://") && base.endsWith("/r/reset-password"))
        if (!isReset) return null
        val token = url.substring(hashIndex + 1).split('&')
            .map { it.split('=', limit = 2) }
            .firstOrNull { it.size == 2 && it[0] == "token" }
            ?.get(1)
            ?: return null
        return token.takeIf { tokenPattern.matches(it) }
    }
}

/** Pending deep link handed over from the platform entry point (Activity intent, SwiftUI onOpenURL). */
object DeepLinks {
    private val _resetToken = MutableStateFlow<String?>(null)
    val resetToken: StateFlow<String?> = _resetToken.asStateFlow()

    fun handle(url: String): Boolean {
        val token = DeepLinkParser.resetToken(url) ?: return false
        _resetToken.value = token
        return true
    }

    fun consume() {
        _resetToken.value = null
    }
}
