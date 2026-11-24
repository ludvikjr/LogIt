package com.logit.app.navigation

import kotlinx.serialization.Serializable

/** Type-safe navigation routes (plan, Design Mapping → Screens). */
@Serializable
sealed interface Route {
    @Serializable data class Login(val email: String? = null) : Route
    @Serializable data object Signup : Route
    @Serializable data class AccountCreated(val firstName: String) : Route
    @Serializable data class ForgotPassword(val email: String? = null) : Route
    @Serializable data class ResetLinkSent(val email: String? = null) : Route
    @Serializable data class SetNewPassword(val token: String) : Route {
        override fun toString() = "SetNewPassword(token=***)"
    }
    @Serializable data class ResetLinkExpired(val token: String) : Route {
        override fun toString() = "ResetLinkExpired(token=***)"
    }
    @Serializable data object Home : Route

    /** Invite form of the coach (002 US1). */
    @Serializable data object InviteClient : Route

    /** Resend form prefilled from the client list (002 US3). */
    @Serializable data class ResendInvite(
        val clientId: String,
        val firstName: String,
        val lastName: String,
        val email: String,
        val expiredAt: String,
        val requested: Boolean,
    ) : Route

    /** Opened invite link; the activation steps below share its view model (002 US2). */
    @Serializable data class Invite(val token: String) : Route {
        override fun toString() = "Invite(token=***)"
    }
    @Serializable data object InvitePassword : Route
    @Serializable data object InviteDetails : Route
    @Serializable data class InviteActivated(val firstName: String, val coachFirstName: String) : Route

    /** Confirmation after an invite was sent or resent. */
    @Serializable data class InviteSent(
        val firstName: String,
        val lastName: String,
        val email: String,
        val expiresAt: String,
        val resent: Boolean,
        val requestCleared: Boolean = false,
    ) : Route
}
