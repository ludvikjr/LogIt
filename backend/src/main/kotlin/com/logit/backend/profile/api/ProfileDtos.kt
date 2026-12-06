package com.logit.backend.profile.api

import com.logit.backend.invite.domain.ClientDetailsDto
import java.time.LocalDate
import java.util.UUID

// Models of 009 contracts/profile-api.yaml.

data class ProfileCoachDto(val firstName: String)

data class ProfileBlockDto(val id: UUID, val name: String)

data class ClientProfileDto(
    val firstName: String,
    val clientSince: LocalDate,
    val coach: ProfileCoachDto?,
    val currentBlock: ProfileBlockDto?,
    /** The details entered at activation (012 FR-001); null without them. */
    val details: ClientDetailsDto? = null,
)

data class CoachProfileDto(
    val firstName: String,
    val lastName: String,
    val coachSince: LocalDate,
    val clients: Int,
    val blocksRunning: Int,
    val reviewed: Int,
)
