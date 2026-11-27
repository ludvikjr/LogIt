package com.logit.backend.feedback.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.block.domain.CoachClientAccess
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.log.persistence.WorkoutLog
import com.logit.backend.log.persistence.WorkoutLogRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * Who may read and give feedback on a log (007 FR-026, research R9). A coach reaches only logs of
 * their active clients that need a review; coach-logged logs and own training have none. A client
 * reaches only their own logs. Anything else answers `404 NOT_FOUND`.
 */
@Component
class ReviewAccess(private val logs: WorkoutLogRepository, private val clients: CoachClientAccess) {

    fun coachLog(coach: UserAccount, logId: UUID): WorkoutLog {
        val log = logs.findByIdOrNull(logId) ?: throw notFound()
        clients.client(coach, log.clientId)
        if (!log.needsReview) throw notFound()
        return log
    }

    fun clientLog(user: UserAccount, logId: UUID): WorkoutLog =
        logs.findByIdOrNull(logId)?.takeIf { it.clientId == user.id } ?: throw notFound()

    private fun notFound() = ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)
}
