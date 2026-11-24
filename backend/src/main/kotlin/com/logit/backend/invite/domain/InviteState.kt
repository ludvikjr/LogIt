package com.logit.backend.invite.domain

import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.auth.persistence.AuthToken
import com.logit.backend.auth.persistence.UserAccount
import java.time.Instant

/** State of an invite in the coach's client list (data-model.md "Derived invite state"). */
enum class InviteStatus { PENDING, EXPIRED, NEW_INVITE_REQUESTED }

/** What the client sees when opening an invite link (data-model.md, FR-017). */
enum class LinkState { VALID, EXPIRED, USED, REPLACED, UNKNOWN }

object InviteState {
    /** State of the newest invite token of an invited account. */
    fun status(account: UserAccount, token: AuthToken, now: Instant): InviteStatus = when {
        token.isValidAt(now) -> InviteStatus.PENDING
        account.inviteRequestedAt != null -> InviteStatus.NEW_INVITE_REQUESTED
        else -> InviteStatus.EXPIRED
    }

    fun link(account: UserAccount?, token: AuthToken?, now: Instant): LinkState = when {
        token == null || account == null -> LinkState.UNKNOWN
        token.usedAt != null || account.status == AccountStatus.ACTIVE -> LinkState.USED
        token.revokedAt != null -> LinkState.REPLACED
        !now.isBefore(token.expiresAt) -> LinkState.EXPIRED
        else -> LinkState.VALID
    }

    /** An invited account whose newest invite can no longer be used blocks no email (FR-003). */
    fun canBeTakenOver(account: UserAccount, newest: AuthToken?, now: Instant): Boolean =
        account.status == AccountStatus.INVITED && (newest == null || !newest.isValidAt(now))
}
