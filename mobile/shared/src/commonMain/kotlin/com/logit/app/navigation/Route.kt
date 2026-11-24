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
}
