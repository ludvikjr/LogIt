package com.logit.backend.invite.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.block.domain.PlanStatusService
import com.logit.backend.invite.domain.InviteService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/**
 * The coach's client list (002 contracts/invites-api.yaml, extended by 004 contracts/blocks-api.yaml
 * with the plan status and own training). Requires the `COACH` role.
 */
@RestController
class CoachClientsController(private val invites: InviteService, private val plans: PlanStatusService) {

    @GetMapping("/api/v1/coach/clients")
    fun clients(@AuthenticationPrincipal session: AuthenticatedSession): CoachClientsDto {
        val coach = session.user
        val clients = invites.clients(coach)
        val ownTraining = coach.takeIf { it.ownTrainingEnabled }
        val statuses = plans.statuses(clients.active.map { it.id } + listOfNotNull(ownTraining?.id))
        return CoachClientsDto(
            invites = clients.invites.map(InvitedClientDto::from),
            active = clients.active.map { ActiveClientDto.from(it, statuses.getValue(it.id)) },
            ownTraining = ownTraining?.let { ActiveClientDto.from(it, statuses.getValue(it.id)) },
        )
    }
}
