package com.logit.backend.block.domain

import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * Scoping of block endpoints by the caller (research R9): a coach reaches only their `ACTIVE`
 * clients and themselves when own training is on; anything else answers `404 NOT_FOUND`.
 */
@Component
class CoachClientAccess(
    private val users: UserAccountRepository,
    private val blocks: TrainingBlockRepository,
) {
    fun client(coach: UserAccount, clientId: UUID): UserAccount {
        if (clientId == coach.id) return coach.takeIf { it.ownTrainingEnabled } ?: throw notFound()
        val client = users.findByIdAndCoachId(clientId, coach.id) ?: throw notFound()
        return client.takeIf { it.status == AccountStatus.ACTIVE } ?: throw notFound()
    }

    fun block(coach: UserAccount, blockId: UUID): Pair<TrainingBlock, UserAccount> {
        val block = blocks.findByIdOrNull(blockId) ?: throw notFound()
        return block to client(coach, block.clientId)
    }

    private fun notFound() = ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)
}
