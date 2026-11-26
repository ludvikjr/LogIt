package com.logit.backend.log.domain

import com.logit.backend.log.api.LogRefDto
import com.logit.backend.log.persistence.WorkoutLog
import com.logit.backend.log.persistence.WorkoutLogRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** Logs of one block by week and workout (006 research R7). */
class BlockCompletion(logs: List<WorkoutLog>) {
    private val byWeek: Map<Int, List<WorkoutLog>> = logs.groupBy { it.weekNumber }

    fun done(week: Int): Int = byWeek[week].orEmpty().size

    fun log(week: Int, workoutId: UUID): WorkoutLog? = byWeek[week].orEmpty().firstOrNull { it.workoutId == workoutId }

    fun refs(week: Int): List<LogRefDto> =
        byWeek[week].orEmpty().sortedBy { it.logDate }.map { LogRefDto(it.workoutId, it.id, it.logDate, it.loggedByCoach) }

    /** Logged workouts in [fromWeek] and later weeks, for the workouts left of a current block. */
    fun doneFrom(fromWeek: Int): Int = byWeek.filterKeys { it >= fromWeek }.values.sumOf { it.size }

    companion object {
        val EMPTY = BlockCompletion(emptyList())
    }
}

/** Completion of blocks from their logs, one query for all of them (006 research R7; constitution VII). */
@Service
class CompletionService(private val logs: WorkoutLogRepository) {

    @Transactional(readOnly = true)
    fun forBlocks(blockIds: Collection<UUID>): Map<UUID, BlockCompletion> {
        if (blockIds.isEmpty()) return emptyMap()
        val byBlock = logs.findByBlockIdIn(blockIds).groupBy { it.blockId }
        return blockIds.associateWith { id -> byBlock[id]?.let(::BlockCompletion) ?: BlockCompletion.EMPTY }
    }
}
