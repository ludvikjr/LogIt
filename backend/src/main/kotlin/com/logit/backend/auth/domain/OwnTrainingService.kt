package com.logit.backend.auth.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Turns own training on for the calling coach (003 research R2, FR-010, FR-013): the coach becomes
 * their own coach (`coach_id = id`, 001 research R15). Idempotent; changes only the caller's row.
 */
@Service
class OwnTrainingService(private val users: UserAccountRepository) {

    @Transactional
    fun enable(caller: UserAccount): UserAccount {
        val account = requireNotNull(users.findByIdOrNull(caller.id)) { "Authenticated account no longer exists" }
        if (account.coachId == null) account.coachId = account.id
        return account
    }
}
