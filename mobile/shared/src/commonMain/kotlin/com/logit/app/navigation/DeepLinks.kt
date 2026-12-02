package com.logit.app.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A link that the app opens: from an email (001 contracts/deep-links.md, 002 contracts/invite-link.md)
 * or a video link from an exported file (011 contracts/deep-links.md).
 */
sealed interface PendingLink {
    data class ResetPassword(val token: String) : PendingLink {
        override fun toString() = "ResetPassword(token=***)"
    }

    data class Invite(val token: String) : PendingLink {
        override fun toString() = "Invite(token=***)"
    }

    /** Opens a video after login; the id grants nothing by itself (011 FR-015). */
    data class Video(val videoId: String) : PendingLink
}

/**
 * Reads links: App Link / Universal Link `https://<host>/r/<kind>#token=…` or the custom scheme
 * `logit://<kind>#token=…`, where `<kind>` is `reset-password` or `invite`; video links
 * `…/r/video#id=<uuid>` (011). The token is in the URL fragment and is only ever sent to the API in
 * a request body.
 */
object DeepLinkParser {
    private val tokenPattern = Regex("^[A-Za-z0-9_-]{20,128}$")
    private val uuidPattern = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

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
        val params = url.substring(hashIndex + 1).split('&').map { it.split('=', limit = 2) }
        fun param(name: String) = params.firstOrNull { it.size == 2 && it[0] == name }?.get(1)
        if (kind == "video") return param("id")?.takeIf { uuidPattern.matches(it) }?.let { PendingLink.Video(it.lowercase()) }
        val create = kinds[kind] ?: return null
        val token = param("token") ?: return null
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
