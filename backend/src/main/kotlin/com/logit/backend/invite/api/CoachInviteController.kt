package com.logit.backend.invite.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.invite.domain.InviteCommand
import com.logit.backend.invite.domain.InviteService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** Coach invites (contracts/invites-api.yaml, `/coach/invites`). Requires the `COACH` role. */
@RestController
@RequestMapping("/api/v1/coach/invites")
class CoachInviteController(private val invites: InviteService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun invite(@AuthenticationPrincipal session: AuthenticatedSession, @RequestBody request: InviteRequest): InvitedClientDto =
        InvitedClientDto.from(invites.invite(session.user, request.toCommand()))

    @PostMapping("/{clientId}/resend")
    @ResponseStatus(HttpStatus.CREATED)
    fun resend(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable clientId: String,
        @RequestBody request: InviteRequest,
    ): InvitedClientDto {
        val id = runCatching { UUID.fromString(clientId) }.getOrNull()
            ?: throw ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)
        return InvitedClientDto.from(invites.resend(session.user, id, request.toCommand()))
    }

    private fun InviteRequest.toCommand() = InviteCommand(firstName.orEmpty(), lastName.orEmpty(), email.orEmpty())
}
