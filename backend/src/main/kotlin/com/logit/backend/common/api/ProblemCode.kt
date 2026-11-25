package com.logit.backend.common.api

/** Problem and field error codes from 001 contracts/auth-api.yaml and 002 contracts/invites-api.yaml. */
object ProblemCode {
    const val VALIDATION_FAILED = "VALIDATION_FAILED"
    const val MALFORMED_REQUEST = "MALFORMED_REQUEST"
    const val UNAUTHENTICATED = "UNAUTHENTICATED"
    const val FORBIDDEN = "FORBIDDEN"
    const val NOT_FOUND = "NOT_FOUND"
    const val INTERNAL_ERROR = "INTERNAL_ERROR"

    const val EMAIL_TAKEN = "EMAIL_TAKEN"
    const val INVALID_CREDENTIALS = "INVALID_CREDENTIALS"
    const val TOO_MANY_ATTEMPTS = "TOO_MANY_ATTEMPTS"
    const val RESET_LINK_INVALID = "RESET_LINK_INVALID"

    const val EMAIL_INVALID = "EMAIL_INVALID"
    const val PASSWORD_TOO_SHORT = "PASSWORD_TOO_SHORT"
    const val PASSWORD_TOO_LONG = "PASSWORD_TOO_LONG"
    const val PASSWORD_TOO_COMMON = "PASSWORD_TOO_COMMON"
    const val NAME_REQUIRED = "NAME_REQUIRED"
    const val NAME_TOO_LONG = "NAME_TOO_LONG"
    const val CONSENT_REQUIRED = "CONSENT_REQUIRED"
    const val CONSENT_VERSION_OUTDATED = "CONSENT_VERSION_OUTDATED"

    const val INVITE_STILL_PENDING = "INVITE_STILL_PENDING"
    const val INVITE_LINK_INVALID = "INVITE_LINK_INVALID"
    const val DATE_OF_BIRTH_INVALID = "DATE_OF_BIRTH_INVALID"
    const val TOO_YOUNG = "TOO_YOUNG"
    const val HEIGHT_OUT_OF_RANGE = "HEIGHT_OUT_OF_RANGE"
    const val WEIGHT_OUT_OF_RANGE = "WEIGHT_OUT_OF_RANGE"
    const val PHONE_INVALID = "PHONE_INVALID"
}
