package com.logit.backend.common.api

import org.springframework.http.HttpStatus

/** A field-level validation error returned in the `errors` list of a problem response. */
data class FieldError(val field: String, val code: String)

/**
 * An error that is returned to the client as an RFC 9457 problem with a machine-readable
 * [code] (contracts/auth-api.yaml, `Problem`).
 */
open class ApiException(
    val status: HttpStatus,
    val code: String,
    val errors: List<FieldError> = emptyList(),
    val headers: Map<String, String> = emptyMap(),
) : RuntimeException(code)

class ValidationException(errors: List<FieldError>) :
    ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ProblemCode.VALIDATION_FAILED, errors)
