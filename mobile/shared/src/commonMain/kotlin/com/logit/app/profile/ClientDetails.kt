package com.logit.app.profile

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/**
 * The client's details entered at activation (012 contracts/client-details-api.yaml
 * `ClientDetails`): in the client's profile and in the coach's client detail; absent for the
 * coach's own training.
 */
@Serializable
data class ClientDetails(
    val email: String,
    val dateOfBirth: LocalDate,
    val heightCm: Int,
    val weightKg: Double,
    val phone: String? = null,
    val enteredAt: LocalDate,
) {
    /** Health-related values never reach a log (constitution III). */
    override fun toString() = "ClientDetails(***)"
}
