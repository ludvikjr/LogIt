package com.logit.backend.auth.domain

import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import org.springframework.http.HttpStatus

/** Rules for names shared by signup, invites and activation (data-model.md `user_account`). */
object NameRules {
    const val MAX_LENGTH = 100

    /** Error for a trimmed name, or null when it is valid. */
    fun error(field: String, value: String): FieldError? = when {
        value.isEmpty() -> FieldError(field, ProblemCode.NAME_REQUIRED)
        value.length > MAX_LENGTH -> FieldError(field, ProblemCode.NAME_TOO_LONG)
        else -> null
    }

    /** `409 EMAIL_TAKEN` with the error at the email field (001 FR-013, 002 FR-003). */
    fun emailTaken() = ApiException(
        HttpStatus.CONFLICT,
        ProblemCode.EMAIL_TAKEN,
        listOf(FieldError("email", ProblemCode.EMAIL_TAKEN)),
    )
}
