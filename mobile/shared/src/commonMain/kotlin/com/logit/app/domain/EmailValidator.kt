package com.logit.app.domain

/** Same normalization and format check as the backend (FR-008, FR-013, research R6). */
object EmailValidator {
    const val MAX_LENGTH = 254

    fun normalize(raw: String): String = raw.trim().lowercase()

    fun isValid(raw: String): Boolean {
        val email = normalize(raw)
        if (email.isEmpty() || email.length > MAX_LENGTH) return false
        if (email.any { it.isWhitespace() }) return false
        val at = email.indexOf('@')
        if (at <= 0 || at != email.lastIndexOf('@')) return false
        val domain = email.substring(at + 1)
        if (!domain.contains('.')) return false
        return domain.split('.').none { it.isEmpty() }
    }
}
