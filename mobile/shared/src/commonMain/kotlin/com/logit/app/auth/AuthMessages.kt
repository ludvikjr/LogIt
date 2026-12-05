package com.logit.app.auth

import com.logit.app.domain.PasswordAssessment
import com.logit.app.domain.PasswordStrength
import com.logit.app.domain.PasswordViolation

/**
 * UI texts of the auth screens. Texts that are not in Figma (error states derived per
 * research R12) follow the tone of the Figma copy. English, prepared for localization.
 */
object AuthMessages {
    const val NETWORK_ERROR = "Can't connect. Check your connection and try again."
    const val INVALID_CREDENTIALS = "Email or password is incorrect."
    const val EMAIL_INVALID = "Enter a valid email address."
    const val EMAIL_TAKEN = "An account with this email already exists."
    const val NAME_REQUIRED = "This field is required."
    const val NAME_TOO_LONG = "Use at most 100 characters."
    const val CONSENT_REQUIRED = "Confirm that you have read the Privacy policy to continue."
    const val CONSENT_OUTDATED = "The Privacy policy was updated. Please read it and confirm again."
    const val HEALTH_DATA_CONSENT_REQUIRED = "Consent to the processing of your health data to continue."

    /** The health data a coach gives in own training (001 FR-010). */
    const val COACH_HEALTH_DATA = "workout check-ins"
    const val SOMETHING_WENT_WRONG = "Something went wrong. Please try again."
    const val OWN_TRAINING_FAILED = "Can't turn on your own training. Check your connection and try again."

    fun tooManyAttempts(retryAfterSeconds: Long?): String {
        val minutes = ((retryAfterSeconds ?: 900L) + 59) / 60
        return "Too many failed attempts. Try again in $minutes ${if (minutes == 1L) "minute" else "minutes"}."
    }

    fun passwordError(code: String): String = when (code) {
        "PASSWORD_TOO_SHORT" -> "Use at least 8 characters."
        "PASSWORD_TOO_LONG" -> "Use at most 128 characters."
        "PASSWORD_TOO_COMMON" -> "This password is too common. Choose another one."
        else -> SOMETHING_WENT_WRONG
    }

    fun passwordError(violation: PasswordViolation): String = passwordError("PASSWORD_${violation.name}")

    /** Hint under the strength indicator, e.g. "Good · use 15 or more characters to make it strong". */
    fun strengthHint(assessment: PasswordAssessment): String = when {
        assessment.violation == PasswordViolation.TOO_SHORT -> "Weak · use at least 8 characters"
        assessment.violation == PasswordViolation.TOO_COMMON -> "Weak · this password is too common"
        assessment.violation == PasswordViolation.TOO_LONG -> "Too long · use at most 128 characters"
        assessment.strength == PasswordStrength.FAIR -> "Fair · use 15 or more characters to make it strong"
        assessment.strength == PasswordStrength.GOOD -> "Good · use 15 or more characters to make it strong"
        else -> "Strong"
    }
}
