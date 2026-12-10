package com.logit.backend.log.domain

import com.logit.backend.log.api.LogRefDto
import com.logit.backend.log.persistence.WorkoutLog
import com.logit.backend.log.persistence.WorkoutLogRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** Logs of one block by week and workout (006 research R7). */
class BlockCompletion(
    logs: List<WorkoutLog>,
    private val withFeedback: Set<UUID> = emptySet(),
    private val reviewed: Set<UUID> = emptySet(),
) {
    private val byWeek: Map<Int, List<WorkoutLog>> = logs.groupBy { it.weekNumber }

    fun done(week: Int): Int = byWeek[week].orEmpty().size

    fun log(week: Int, workoutId: UUID): WorkoutLog? = byWeek[week].orEmpty().firstOrNull { it.workoutId == workoutId }

    fun refs(week: Int): List<LogRefDto> =
        byWeek[week].orEmpty().sortedBy { it.logDate }.map { LogRefDto(it.workoutId, it.id, it.logDate, it.loggedByCoach, hasFeedback(it.id), reviewState(it)) }

    /** The log has a sent exercise comment, a video review or the overall feedback (007 FR-037). */
    fun hasFeedback(logId: UUID): Boolean = logId in withFeedback

    /** Whether the coach opens the review of the log (007 FR-029, 008 FR-006). */
    fun reviewState(log: WorkoutLog): String = when {
        !log.needsReview -> "NONE"
        log.id in reviewed -> "REVIEWED"
        else -> "WAITING"
    }

    /** Logged workouts in [fromWeek] and later weeks, for the workouts left of a current block. */
    fun doneFrom(fromWeek: Int): Int = byWeek.filterKeys { it >= fromWeek }.values.sumOf { it.size }

    companion object {
        val EMPTY = BlockCompletion(emptyList())
    }
}

/** Completion of blocks from their logs, one query for all of them (006 research R7; constitution VII). */
@Service
class CompletionService(
    private val logs: WorkoutLogRepository,
    private val comments: com.logit.backend.feedback.persistence.ExerciseCommentRepository,
    private val feedbacks: com.logit.backend.feedback.persistence.WorkoutFeedbackRepository,
    private val videos: com.logit.backend.video.persistence.ExerciseVideoRepository,
) {

    @Transactional(readOnly = true)
    fun forBlocks(blockIds: Collection<UUID>): Map<UUID, BlockCompletion> {
        if (blockIds.isEmpty()) return emptyMap()
        val all = logs.findByBlockIdIn(blockIds)
        val ids = all.map { it.id }
        // 007 research R13: logs with coach feedback, read through the feedback repositories.
        val reviewed = if (ids.isEmpty()) emptySet() else feedbacks.findByLogIdIn(ids).map { it.logId }.toSet()
        val withFeedback = if (ids.isEmpty()) emptySet() else
            comments.findByLogIdIn(ids).map { it.logId }.toSet() + reviewed + videos.logIdsWithReview(ids)
        val byBlock = all.groupBy { it.blockId }
        return blockIds.associateWith { id -> byBlock[id]?.let { BlockCompletion(it, withFeedback, reviewed) } ?: BlockCompletion.EMPTY }
    }
}
