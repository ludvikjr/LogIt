package com.logit.backend.auth.domain

import java.util.Locale

/** Email normalization and format check (FR-008, FR-013, research R6). */
object EmailNormalizer {
    /** Maximum length of a stored email (data-model.md `user_account.email`). */
    const val MAX_LENGTH = 254

    /** Trims surrounding whitespace and lowercases, so that differently typed emails match. */
    fun normalize(raw: String): String = raw.trim().lowercase(Locale.ROOT)

    /** Pragmatic format check of an already normalized email. */
    fun isValid(email: String): Boolean {
        if (email.isEmpty() || email.length > MAX_LENGTH) return false
        if (email.any { it.isWhitespace() }) return false
        val at = email.indexOf('@')
        if (at <= 0 || at != email.lastIndexOf('@')) return false
        val domain = email.substring(at + 1)
        if (!domain.contains('.')) return false
        return domain.split('.').none { it.isEmpty() }
    }
}
