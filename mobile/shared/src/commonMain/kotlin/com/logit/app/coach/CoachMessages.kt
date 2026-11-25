package com.logit.app.coach

import com.logit.app.block.PlanStatus
import com.logit.app.core.format.Dates

/** UI texts of the coach invite screens (Figma 148:11061, 149:10835, 149:10901; derived states per 001 research R12). */
object CoachMessages {
    const val EMAIL_TAKEN = "This email already has an account or a pending invite."
    const val INVITE_STILL_PENDING = "This invite is still valid. You can send a new one after it expires."
    const val INVITE_GONE = "This invite no longer exists."
    const val LOAD_FAILED = "Can't load your clients. Check your connection and try again."
    const val INVITES_FOOTNOTE = "Invites are valid for 7 days. Resend an expired invite to send a new link."
    const val NO_CLIENTS = "No clients yet. Tap + to invite your first client."

    fun clientCount(count: Int) = if (count == 1) "1 client" else "$count clients"

    /** "Strength Foundations · Week 3 of 6", or [none] without a current block (004 FR-002, FR-043). */
    fun planCaption(plan: PlanStatus?, none: String): String =
        plan?.currentBlock?.let { "${it.name} · Week ${it.currentWeek} of ${it.weeks}" } ?: none

    fun inviteCaption(invite: InvitedClient): String = when (invite.status) {
        InviteStatus.PENDING -> "Invite sent ${Dates.shortIso(invite.sentAt)} · expires ${Dates.shortIso(invite.expiresAt)}"
        InviteStatus.NEW_INVITE_REQUESTED -> "Invite expired ${Dates.shortIso(invite.expiresAt)} · asked for a new link"
        else -> "Invite expired ${Dates.shortIso(invite.expiresAt)}"
    }

    fun inviteSent(invite: InvitedClient) =
        "${invite.firstName} ${invite.lastName} will get an email at ${invite.email}. The link expires on ${Dates.shortIso(invite.expiresAt)}."

    fun underInvites(firstName: String) = "You'll see $firstName under Invites until the account is activated."

    fun newInviteSent(invite: InvitedClient) =
        "${invite.firstName} ${invite.lastName} will get a new email at ${invite.email}. The link expires on ${Dates.shortIso(invite.expiresAt)}."

    const val REQUEST_REMOVED = "The request is removed from your home screen."

    fun resendIntro(firstName: String, expiredAt: String, requested: Boolean): String {
        val expired = Dates.shortIso(expiredAt).let { if (it.isEmpty()) "$firstName's invite expired" else "$firstName's invite expired on $it" }
        return if (requested) {
            "$expired and a new link was requested. Check the details and send a fresh invite."
        } else {
            "$expired. Check the details and send a fresh invite."
        }
    }

    const val REQUESTS_TITLE = "Invite requests"
    const val REQUESTS_FOOTNOTE = "Expired invites your clients asked to resend."
    const val REQUEST_CAPTION = "Invite expired · asked for a new link"
}
