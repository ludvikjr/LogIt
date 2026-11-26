package com.logit.backend.block.domain

import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.common.config.LogItProperties
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.LocalDate

enum class BlockStatus { UPCOMING, CURRENT, FINISHED }

enum class WeekState { PAST, CURRENT, UPCOMING }

data class BlockWeek(val number: Int, val startDate: LocalDate, val endDate: LocalDate, val state: WeekState)

/**
 * Calendar days of blocks (research R4): today in `logit.time-zone`; week N of a block covers
 * `start + 7·(N−1)` to `start + 7·N − 1`. The status of a block follows from these dates.
 */
@Component
class BlockCalendar(private val clock: Clock, private val properties: LogItProperties) {

    fun today(): LocalDate = LocalDate.now(clock.withZone(properties.timeZone))

    /** The calendar day of an instant in `logit.time-zone`. */
    fun dateOf(instant: java.time.Instant): LocalDate = LocalDate.ofInstant(instant, properties.timeZone)

    fun status(block: TrainingBlock, today: LocalDate = today()): BlockStatus = when {
        today < block.startDate -> BlockStatus.UPCOMING
        today > block.endDate -> BlockStatus.FINISHED
        else -> BlockStatus.CURRENT
    }

    /** Week number containing [today], or null when the block is not current. */
    fun currentWeek(block: TrainingBlock, today: LocalDate = today()): Int? =
        if (status(block, today) == BlockStatus.CURRENT) (block.startDate.until(today).days / 7) + 1 else null

    fun weeks(block: TrainingBlock, today: LocalDate = today()): List<BlockWeek> {
        val current = currentWeek(block, today)
        return (1..block.weeks).map { n ->
            val start = block.startDate.plusDays(7L * (n - 1))
            val end = start.plusDays(6)
            val state = when {
                current != null && n == current -> WeekState.CURRENT
                end < today -> WeekState.PAST
                else -> WeekState.UPCOMING
            }
            BlockWeek(n, start, end, state)
        }
    }
}
