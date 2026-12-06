package com.logit.backend.auth.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.auth.domain.LoginService
import com.logit.backend.auth.domain.SessionService
import com.logit.backend.auth.domain.SignupCommand
import com.logit.backend.auth.domain.SignupService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/** `SignupRequest` from contracts/auth-api.yaml; missing values are treated as empty. */
data class SignupRequest(
    val firstName: String? = null,
    val lastName: String? = null,
    val email: String? = null,
    val password: String? = null,
    val ownTrainingEnabled: Boolean = false,
    val consentVersion: String? = null,
    val healthDataConsent: Boolean = false,
) {
    override fun toString() = "SignupRequest(email=$email, ownTrainingEnabled=$ownTrainingEnabled, password=***)"
}

/** `LoginRequest` from contracts/auth-api.yaml. */
data class LoginRequest(val email: String? = null, val password: String? = null) {
    override fun toString() = "LoginRequest(email=$email, password=***)"
}

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val signupService: SignupService,
    private val loginService: LoginService,
    private val sessionService: SessionService,
) {

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    fun signup(@RequestBody request: SignupRequest): SessionResponse {
        val result = signupService.signup(
            SignupCommand(
                firstName = request.firstName.orEmpty(),
                lastName = request.lastName.orEmpty(),
                email = request.email.orEmpty(),
                password = request.password.orEmpty(),
                ownTrainingEnabled = request.ownTrainingEnabled,
                consentVersion = request.consentVersion,
                healthDataConsent = request.healthDataConsent,
            ),
        )
        return SessionResponse(result.sessionToken, CurrentUserDto.from(result.user))
    }

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): SessionResponse {
        val result = loginService.login(request.email.orEmpty(), request.password.orEmpty())
        return SessionResponse(result.sessionToken, CurrentUserDto.from(result.user))
    }

    /** Ends the login on this device only (UC10 5a, FR-024). */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(@AuthenticationPrincipal session: AuthenticatedSession) {
        sessionService.revoke(session.sessionId)
    }
}
