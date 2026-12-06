package com.logit.backend.invite.api

import com.logit.backend.auth.api.CurrentUserDto
import com.logit.backend.auth.api.SessionResponse
import com.logit.backend.invite.domain.ActivationCommand
import com.logit.backend.invite.domain.ActivationService
import com.logit.backend.invite.domain.ClientDetailsInput
import com.logit.backend.invite.domain.InviteService
import com.logit.backend.invite.domain.LinkState
import com.fasterxml.jackson.annotation.JsonInclude
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.time.Instant

/** `TokenRequest` from contracts/invites-api.yaml. */
data class InviteTokenRequest(val token: String? = null) {
    override fun toString() = "InviteTokenRequest(token=***)"
}

/** `ActivationRequest` from contracts/invites-api.yaml; missing values are treated as empty. */
data class ActivationRequest(
    val token: String? = null,
    val password: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val dateOfBirth: String? = null,
    val heightCm: Int? = null,
    val weightKg: BigDecimal? = null,
    val phone: String? = null,
    val consentVersion: String? = null,
    val healthDataConsent: Boolean = false,
) {
    override fun toString() = "ActivationRequest(token=***, password=***, details=***)"
}

@JsonInclude(JsonInclude.Include.NON_NULL)
data class InviteInfoDto(
    val coachFirstName: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val expiresAt: Instant,
)

/** Response of `/invites/verify`: `invite` only for `VALID`, only `coachFirstName` for `EXPIRED` (FR-019). */
@JsonInclude(JsonInclude.Include.NON_NULL)
data class InviteVerifyResponse(val status: LinkState, val coachFirstName: String? = null, val invite: InviteInfoDto? = null)

/** Public invite endpoints opened from the emailed link (contracts/invites-api.yaml, `/invites`). */
@RestController
@RequestMapping("/api/v1/invites")
class InviteController(private val invites: InviteService, private val activation: ActivationService) {

    @PostMapping("/verify")
    fun verify(@RequestBody request: InviteTokenRequest): InviteVerifyResponse {
        val link = invites.verify(request.token.orEmpty())
        val coachName = link.coach?.firstName.orEmpty()
        return when (link.state) {
            LinkState.VALID -> InviteVerifyResponse(
                LinkState.VALID,
                coachFirstName = coachName,
                invite = InviteInfoDto(coachName, link.client!!.firstName, link.client.lastName, link.client.email, link.expiresAt!!),
            )
            LinkState.EXPIRED -> InviteVerifyResponse(LinkState.EXPIRED, coachFirstName = coachName)
            else -> InviteVerifyResponse(link.state)
        }
    }

    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.CREATED)
    fun activate(@RequestBody request: ActivationRequest): SessionResponse {
        val result = activation.activate(
            ActivationCommand(
                token = request.token.orEmpty(),
                password = request.password.orEmpty(),
                firstName = request.firstName.orEmpty(),
                lastName = request.lastName.orEmpty(),
                details = ClientDetailsInput(request.dateOfBirth, request.heightCm, request.weightKg, request.phone),
                consentVersion = request.consentVersion,
                healthDataConsent = request.healthDataConsent,
            ),
        )
        return SessionResponse(result.sessionToken, CurrentUserDto.from(result.user))
    }

    /** Always 202, so the response reveals nothing about the link (FR-018). */
    @PostMapping("/request-new")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun requestNew(@RequestBody request: InviteTokenRequest) {
        invites.requestNew(request.token.orEmpty())
    }
}
