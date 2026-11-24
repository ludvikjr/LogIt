package com.logit.app.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A link from an email that the app opens (001 contracts/deep-links.md, 002 contracts/invite-link.md). */
sealed interface PendingLink {
    val token: String

    data class ResetPassword(override val token: String) : PendingLink {
        override fun toString() = "ResetPassword(token=***)"
    }

    data class Invite(override val token: String) : PendingLink {
        override fun toString() = "Invite(token=***)"
    }
}

/**
 * Reads emailed links: App Link / Universal Link `https://<host>/r/<kind>#token=…` or the custom
 * scheme `logit://<kind>#token=…`, where `<kind>` is `reset-password` or `invite`. The token is in
 * the URL fragment and is only ever sent to the API in a request body.
 */
object DeepLinkParser {
    private val tokenPattern = Regex("^[A-Za-z0-9_-]{20,128}$")

    private val kinds: Map<String, (String) -> PendingLink> = mapOf(
        "reset-password" to PendingLink::ResetPassword,
        "invite" to PendingLink::Invite,
    )

    fun parse(url: String): PendingLink? {
        val hashIndex = url.indexOf('#')
        if (hashIndex < 0) return null
        val base = url.substring(0, hashIndex).substringBefore('?').trimEnd('/')
        val kind = when {
            base.startsWith("logit://") -> base.removePrefix("logit://")
            base.startsWith("https://") && base.substringAfter("https://").substringAfter('/', "").startsWith("r/") ->
                base.substringAfter("https://").substringAfter('/').removePrefix("r/")
            else -> return null
        }
        val create = kinds[kind] ?: return null
        val token = url.substring(hashIndex + 1).split('&')
            .map { it.split('=', limit = 2) }
            .firstOrNull { it.size == 2 && it[0] == "token" }
            ?.get(1)
            ?: return null
        return token.takeIf { tokenPattern.matches(it) }?.let(create)
    }

    fun resetToken(url: String): String? = (parse(url) as? PendingLink.ResetPassword)?.token
}

/** Pending deep link handed over from the platform entry point (Activity intent, SwiftUI onOpenURL). */
object DeepLinks {
    private val _pending = MutableStateFlow<PendingLink?>(null)
    val pending: StateFlow<PendingLink?> = _pending.asStateFlow()

    fun handle(url: String): Boolean {
        val link = DeepLinkParser.parse(url) ?: return false
        _pending.value = link
        return true
    }

    fun consume() {
        _pending.value = null
    }
}
