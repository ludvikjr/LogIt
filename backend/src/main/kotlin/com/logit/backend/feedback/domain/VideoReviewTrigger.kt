package com.logit.backend.feedback.domain

import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.feedback.persistence.WorkoutFeedbackRepository
import com.logit.backend.log.persistence.WorkoutLogExerciseRepository
import com.logit.backend.log.persistence.WorkoutLogRepository
import com.logit.backend.video.domain.VideoUploadListener
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * A video that finishes uploading after its workout was saved makes the log await review (010
 * FR-009, research R4), unless the coach logged it, it is the coach's own training or it was
 * already reviewed.
 */
@Component
class VideoReviewTrigger(
    private val logExercises: WorkoutLogExerciseRepository,
    private val logs: WorkoutLogRepository,
    private val blocks: TrainingBlockRepository,
    private val feedbacks: WorkoutFeedbackRepository,
) : VideoUploadListener {
    override fun uploaded(logExerciseId: UUID) {
        val exercise = logExercises.findByIdOrNull(logExerciseId) ?: return
        val log = logs.findByIdOrNull(exercise.logId) ?: return
        if (log.needsReview || log.loggedByCoach || feedbacks.findByLogId(log.id) != null) return
        val block = blocks.findByIdOrNull(log.blockId) ?: return
        if (block.clientId == block.coachId) return
        log.needsReview = true
    }
}
