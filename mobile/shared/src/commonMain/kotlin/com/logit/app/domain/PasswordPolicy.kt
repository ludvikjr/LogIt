package com.logit.app.domain

enum class PasswordStrength { WEAK, FAIR, GOOD, STRONG }

enum class PasswordViolation { TOO_SHORT, TOO_LONG, TOO_COMMON }

data class PasswordAssessment(val strength: PasswordStrength, val violation: PasswordViolation?) {
    val acceptable: Boolean get() = violation == null
}

/**
 * The same password rules as the backend (FR-011, FR-011a, research R4), evaluated while the
 * user types: 8–128 characters counted as code points, not on the common-password list, no
 * mandatory character types; strength by length. The backend stays authoritative.
 */
object PasswordPolicy {
    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 128

    private val commonPasswords: Set<String> by lazy {
        COMMON_PASSWORD_CHUNKS.asSequence()
            .flatMap { it.splitToSequence('\n') }
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toHashSet()
    }

    val commonPasswordCount: Int get() = commonPasswords.size

    fun assess(password: String): PasswordAssessment {
        val length = password.count { !it.isLowSurrogate() }
        val common = password.lowercase() in commonPasswords
        val violation = when {
            length < MIN_LENGTH -> PasswordViolation.TOO_SHORT
            length > MAX_LENGTH -> PasswordViolation.TOO_LONG
            common -> PasswordViolation.TOO_COMMON
            else -> null
        }
        val strength = when {
            length < MIN_LENGTH || common -> PasswordStrength.WEAK
            length < 12 -> PasswordStrength.FAIR
            length < 15 -> PasswordStrength.GOOD
            else -> PasswordStrength.STRONG
        }
        return PasswordAssessment(strength, violation)
    }
}
