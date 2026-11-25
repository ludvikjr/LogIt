package com.logit.app.invite

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Decides what happens when an invite link is opened (research R10): without a session the
 * invite opens directly; with a session the user is first asked to log out ([prompt] holds the
 * token while the question is shown).
 */
class InviteLinkGate {
    private val _prompt = MutableStateFlow<String?>(null)
    val prompt: StateFlow<String?> = _prompt.asStateFlow()

    /** Returns the token to open now, or null when the logout prompt is shown instead. */
    fun open(token: String, hasSession: Boolean): String? {
        if (!hasSession) return token
        _prompt.value = token
        return null
    }

    /** The user agreed to log out: returns the token to open. */
    fun confirm(): String? = _prompt.value.also { _prompt.value = null }

    /** The user kept the session; the link is ignored. */
    fun cancel() {
        _prompt.value = null
    }
}
