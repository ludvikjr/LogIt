package com.logit.backend.profile.domain

import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.block.domain.PlanStatusService
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.feedback.persistence.WorkoutFeedbackRepository
import com.logit.backend.invite.domain.ClientDetailsReader
import com.logit.backend.profile.api.ClientProfileDto
import com.logit.backend.profile.api.CoachProfileDto
import com.logit.backend.profile.api.ProfileBlockDto
import com.logit.backend.profile.api.ProfileCoachDto
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate

/** The profile of the caller (009 FR-001 – FR-005; research R1 – R3). Only reads. */
@Service
class ProfileService(
    private val users: UserAccountRepository,
    private val plans: PlanStatusService,
    private val feedback: WorkoutFeedbackRepository,
    private val properties: LogItProperties,
    private val details: ClientDetailsReader,
) {
    @Transactional(readOnly = true)
    fun client(user: UserAccount): ClientProfileDto {
        val coach = user.coachId?.takeIf { it != user.id }?.let { users.findById(it).orElse(null) }
        val block = plans.status(user.id).currentBlock
        return ClientProfileDto(
            firstName = user.firstName,
            clientSince = date(user.activatedAt ?: user.createdAt),
            coach = coach?.let { ProfileCoachDto(it.firstName) },
            currentBlock = block?.let { ProfileBlockDto(it.id, it.name) },
            details = details.read(user),
        )
    }

    @Transactional(readOnly = true)
    fun coach(user: UserAccount): CoachProfileDto {
        val clients = users.findByCoachIdAndStatus(user.id, AccountStatus.ACTIVE).filter { it.id != user.id }
        val running = plans.statuses(clients.map { it.id }).values.count { it.currentBlock != null }
        return CoachProfileDto(
            firstName = user.firstName,
            lastName = user.lastName,
            coachSince = date(user.createdAt),
            clients = clients.size,
            blocksRunning = running,
            reviewed = feedback.countReviewed(user.id).toInt(),
        )
    }

    private fun date(instant: Instant): LocalDate = instant.atZone(properties.timeZone).toLocalDate()
}
