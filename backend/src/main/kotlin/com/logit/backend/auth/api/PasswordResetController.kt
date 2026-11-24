package com.logit.backend.auth.api

import com.logit.backend.auth.domain.PasswordResetService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

data class PasswordResetRequest(val email: String? = null)

data class ResetTokenRequest(val token: String? = null) {
    override fun toString() = "ResetTokenRequest(token=***)"
}

data class CompletePasswordResetRequest(val token: String? = null, val newPassword: String? = null) {
    override fun toString() = "CompletePasswordResetRequest(token=***, newPassword=***)"
}

data class EmailResponse(val email: String)

/** Password reset endpoints from contracts/auth-api.yaml (UC10 3a). Tokens only in bodies. */
@RestController
@RequestMapping("/api/v1/auth/password-reset")
class PasswordResetController(private val resets: PasswordResetService) {

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun request(@RequestBody body: PasswordResetRequest) = resets.request(body.email.orEmpty())

    @PostMapping("/verify")
    fun verify(@RequestBody body: ResetTokenRequest) = EmailResponse(resets.verify(body.token.orEmpty()))

    @PostMapping("/complete")
    fun complete(@RequestBody body: CompletePasswordResetRequest) =
        EmailResponse(resets.complete(body.token.orEmpty(), body.newPassword.orEmpty()))

    @PostMapping("/resend")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun resend(@RequestBody body: ResetTokenRequest) {
        val token = body.token.orEmpty()
        if (token.isNotEmpty()) resets.resend(token)
    }
}
