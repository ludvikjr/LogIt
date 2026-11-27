package com.logit.backend.profile.api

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
)

data class CoachProfileDto(
    val firstName: String,
    val lastName: String,
    val coachSince: LocalDate,
    val clients: Int,
    val blocksRunning: Int,
    val reviewed: Int,
)
