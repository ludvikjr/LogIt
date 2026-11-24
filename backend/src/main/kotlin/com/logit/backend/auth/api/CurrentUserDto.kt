package com.logit.backend.auth.api

import com.logit.backend.auth.persistence.UserAccount
import java.util.UUID

/** `CurrentUser` from contracts/auth-api.yaml. */
data class CurrentUserDto(
    val id: UUID,
    val email: String,
    val firstName: String,
    val lastName: String,
    val role: String,
    val ownTrainingEnabled: Boolean,
) {
    companion object {
        fun from(user: UserAccount) = CurrentUserDto(
            id = user.id,
            email = user.email,
            firstName = user.firstName,
            lastName = user.lastName,
            role = requireNotNull(user.role) { "Account without a role has no access" }.name,
            ownTrainingEnabled = user.ownTrainingEnabled,
        )
    }
}

/** `SessionResponse` from contracts/auth-api.yaml. */
data class SessionResponse(val token: String, val user: CurrentUserDto) {
    override fun toString() = "SessionResponse(token=***, user=$user)"
}
