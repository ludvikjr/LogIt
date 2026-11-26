package com.logit.backend.block.domain

import com.logit.backend.block.api.BlockSummaryDto
import com.logit.backend.block.api.PlanStatusDto
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.block.persistence.WorkoutRepository
import com.logit.backend.log.domain.BlockCompletion
import com.logit.backend.log.domain.CompletionService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

/** `attention` of a plan status (data-model.md PlanStatus). */
enum class Attention { NONE, ENDING, ENDED }

/**
 * The plan status of clients shown in the client list, client detail, coach home and profile
 * (research R8). Completed workouts come with UC04; until then every workout counts as not done.
 */
@Service
class PlanStatusService(
    private val blocks: TrainingBlockRepository,
    private val workouts: WorkoutRepository,
    private val calendar: BlockCalendar,
    private val completion: CompletionService,
) {
    @Transactional(readOnly = true)
    fun status(clientId: UUID): PlanStatusDto = statuses(listOf(clientId)).getValue(clientId)

    @Transactional(readOnly = true)
    fun statuses(clientIds: Collection<UUID>): Map<UUID, PlanStatusDto> {
        if (clientIds.isEmpty()) return emptyMap()
        val byClient = blocks.findByClientIdInOrderByStartDate(clientIds).groupBy { it.clientId }
        val workoutCounts = workouts.findByBlockIdIn(byClient.values.flatten().map { it.id })
            .groupingBy { it.blockId }.eachCount()
        val today = calendar.today()
        val calculator = PlanStatusCalculator(calendar)
        val completions = completion.forBlocks(byClient.values.flatten().map { it.id })
        return clientIds.associateWith { calculator.compute(byClient[it].orEmpty(), workoutCounts, today, completions) }
    }
}

/** Pure computation of a plan status over the client's blocks sorted by start date. */
class PlanStatusCalculator(private val calendar: BlockCalendar) {

    fun compute(
        clientBlocks: List<TrainingBlock>,
        workoutCounts: Map<UUID, Int>,
        today: LocalDate,
        completions: Map<UUID, BlockCompletion> = emptyMap(),
    ): PlanStatusDto {
        val current = clientBlocks.firstOrNull { calendar.status(it, today) == BlockStatus.CURRENT }
        val next = clientBlocks.firstOrNull { calendar.status(it, today) == BlockStatus.UPCOMING }
        val latest = clientBlocks.maxByOrNull { it.startDate }
        fun summary(block: TrainingBlock): BlockSummaryDto {
            val perWeek = workoutCounts[block.id] ?: 0
            val week = calendar.currentWeek(block, today)
            return BlockSummaryDto(
                id = block.id,
                name = block.name,
                startDate = block.startDate,
                endDate = block.endDate,
                weeks = block.weeks,
                workoutCount = perWeek,
                currentWeek = week,
                workoutsLeft = week?.let { perWeek * (block.weeks - it + 1) - (completions[block.id] ?: BlockCompletion.EMPTY).doneFrom(it) },
            )
        }
        val currentSummary = current?.let(::summary)
        val attention = when {
            latest != null && calendar.status(latest, today) == BlockStatus.FINISHED -> Attention.ENDED
            currentSummary != null && next == null && (currentSummary.workoutsLeft ?: Int.MAX_VALUE) <= ENDING_THRESHOLD -> Attention.ENDING
            else -> Attention.NONE
        }
        val suggested = latest?.endDate?.plusDays(1)?.takeIf { it > today } ?: today
        return PlanStatusDto(
            currentBlock = currentSummary,
            nextBlock = next?.let(::summary),
            latestBlock = latest?.let(::summary),
            suggestedStartDate = suggested,
            attention = attention.name,
        )
    }

    companion object {
        /** Clients with this many workouts left or fewer need a new block (spec FR-040). */
        const val ENDING_THRESHOLD = 4
    }
}
