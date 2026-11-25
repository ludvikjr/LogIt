package com.logit.backend.invite.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.invite.domain.InviteService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/** The coach's client list (contracts/invites-api.yaml, `/coach/clients`). Requires the `COACH` role. */
@RestController
class CoachClientsController(private val invites: InviteService) {

    @GetMapping("/api/v1/coach/clients")
    fun clients(@AuthenticationPrincipal session: AuthenticatedSession): CoachClientsDto {
        val clients = invites.clients(session.user)
        return CoachClientsDto(clients.invites.map(InvitedClientDto::from), clients.active.map(ActiveClientDto::from))
    }
}
