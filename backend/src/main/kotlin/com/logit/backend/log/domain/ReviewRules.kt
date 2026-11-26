package com.logit.backend.log.domain

/**
 * Whether a saved log awaits the coach's review (007 FR-001, research R1): a log saved by the client
 * outside the coach's own training with at least one exercise with a comment or a change request.
 * Actual RPEs alone do not need a review.
 */
object ReviewRules {
    fun needsReview(loggedByCoach: Boolean, ownTraining: Boolean, comments: List<String?>, changeRequests: Int): Boolean =
        !loggedByCoach && !ownTraining && (changeRequests > 0 || comments.any { !it.isNullOrBlank() })
}
