package com.logit.backend.auth.domain

import com.logit.backend.common.api.ProblemCode
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import java.util.Locale

enum class PasswordStrength { WEAK, FAIR, GOOD, STRONG }

enum class PasswordViolation(val code: String) {
    TOO_SHORT(ProblemCode.PASSWORD_TOO_SHORT),
    TOO_LONG(ProblemCode.PASSWORD_TOO_LONG),
    TOO_COMMON(ProblemCode.PASSWORD_TOO_COMMON),
}

/**
 * Password rules per OWASP ASVS 5.0 L1 (FR-011, FR-011a, research R4): 8–128 characters
 * counted as Unicode code points, not on the list of common passwords, no mandatory character
 * types. Strength levels are determined by length only.
 */
@Component
class PasswordPolicy(private val commonPasswords: Set<String>) {

    @Autowired
    constructor() : this(loadCommonPasswords())

    fun strength(password: String): PasswordStrength {
        val length = password.codePointLength()
        return when {
            length < MIN_LENGTH || isCommon(password) -> PasswordStrength.WEAK
            length < 12 -> PasswordStrength.FAIR
            length < 15 -> PasswordStrength.GOOD
            else -> PasswordStrength.STRONG
        }
    }

    /** Returns the rule the password breaks, or null when it can be saved. */
    fun violation(password: String): PasswordViolation? {
        val length = password.codePointLength()
        return when {
            length < MIN_LENGTH -> PasswordViolation.TOO_SHORT
            length > MAX_LENGTH -> PasswordViolation.TOO_LONG
            isCommon(password) -> PasswordViolation.TOO_COMMON
            else -> null
        }
    }

    private fun isCommon(password: String) = password.lowercase(Locale.ROOT) in commonPasswords

    private fun String.codePointLength() = codePointCount(0, length)

    companion object {
        const val MIN_LENGTH = 8
        const val MAX_LENGTH = 128
        private const val LIST_RESOURCE = "security/common-passwords.txt"

        fun loadCommonPasswords(): Set<String> =
            ClassPathResource(LIST_RESOURCE).inputStream.bufferedReader().useLines { lines ->
                lines.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toHashSet()
            }
    }
}
