package com.logit.backend.invite.api

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.invite.domain.InviteStatus
import com.logit.backend.invite.domain.InvitedClient
import java.time.Instant
import java.util.UUID

/** `InviteRequest` from contracts/invites-api.yaml; missing values are treated as empty. */
data class InviteRequest(val firstName: String? = null, val lastName: String? = null, val email: String? = null)

/** `InvitedClient` from contracts/invites-api.yaml. */
data class InvitedClientDto(
    val clientId: UUID,
    val firstName: String,
    val lastName: String,
    val email: String,
    val sentAt: Instant,
    val expiresAt: Instant,
    val status: InviteStatus,
    val newInviteRequestedAt: Instant?,
) {
    companion object {
        fun from(invite: InvitedClient) = InvitedClientDto(
            clientId = invite.account.id,
            firstName = invite.account.firstName,
            lastName = invite.account.lastName,
            email = invite.account.email,
            sentAt = invite.token.createdAt,
            expiresAt = invite.token.expiresAt,
            status = invite.status,
            newInviteRequestedAt = invite.account.inviteRequestedAt.takeIf { invite.status == InviteStatus.NEW_INVITE_REQUESTED },
        )
    }
}

/** `ActiveClient` from contracts/invites-api.yaml. */
data class ActiveClientDto(val clientId: UUID, val firstName: String, val lastName: String) {
    companion object {
        fun from(account: UserAccount) = ActiveClientDto(account.id, account.firstName, account.lastName)
    }
}

data class CoachClientsDto(val invites: List<InvitedClientDto>, val active: List<ActiveClientDto>)
