package com.logit.backend.log.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.block.domain.BlockCalendar
import com.logit.backend.block.domain.BlockStatus
import com.logit.backend.block.persistence.ExerciseRepository
import com.logit.backend.block.persistence.PlannedExerciseRepository
import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.block.persistence.WorkoutRepository
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.api.ValidationException
import com.logit.backend.log.api.ChangeRequestDto
import com.logit.backend.log.api.ChangeRequestInput
import com.logit.backend.log.persistence.ChangeRequest
import com.logit.backend.log.persistence.ChangeRequestRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

/** A change request and whether this request created it. */
data class SavedChangeRequest(val request: ChangeRequestDto, val created: Boolean)

/**
 * Change requests of clients (UC04 6a; 006 research R9): sent immediately with the workout they were
 * made in, to the client's coach, as `PENDING`. They never change the plan; answers are UC05.
 */
@Service
class ChangeRequestService(
    private val requests: ChangeRequestRepository,
    private val workouts: WorkoutRepository,
    private val blocks: TrainingBlockRepository,
    private val plannedExercises: PlannedExerciseRepository,
    private val exercises: ExerciseRepository,
    private val calendar: BlockCalendar,
    private val clock: Clock,
) {
    @Transactional
    fun send(user: UserAccount, input: ChangeRequestInput): SavedChangeRequest {
        val workout = input.workoutId?.let { workouts.findByIdOrNull(it) } ?: throw notFound()
        val block = blocks.findByIdOrNull(workout.blockId)?.takeIf { it.clientId == user.id } ?: throw notFound()
        if (calendar.status(block) == BlockStatus.FINISHED) throw notFound()
        input.id?.let { id -> requests.findByIdOrNull(id)?.let { if (it.clientId == user.id) return SavedChangeRequest(dto(it), false) else throw notFound() } }

        val errors = buildList {
            if (input.id == null) add(FieldError("id", ProblemCode.VALUE_OUT_OF_RANGE))
            val planned = plannedExercises.findByWorkoutIdInOrderByPosition(listOf(workout.id)).map { it.id }.toSet()
            if (input.plannedExerciseId != null && input.plannedExerciseId !in planned) add(FieldError("plannedExerciseId", ProblemCode.EXERCISE_NOT_IN_WORKOUT))
            val ids = listOfNotNull(input.originalExerciseId, input.proposedExerciseId).toSet()
            val known = exercises.findAllById(ids).map { it.id }.toSet()
            if (input.originalExerciseId == null || input.originalExerciseId !in known) add(FieldError("originalExerciseId", ProblemCode.EXERCISE_UNKNOWN))
            if (input.proposedExerciseId == null || input.proposedExerciseId !in known) add(FieldError("proposedExerciseId", ProblemCode.EXERCISE_UNKNOWN))
            if (input.proposedExerciseId != null && input.proposedExerciseId == input.originalExerciseId) add(FieldError("proposedExerciseId", ProblemCode.SAME_EXERCISE))
            val reason = input.reason?.trim().orEmpty()
            if (reason.isEmpty() || reason.length > REASON_MAX) add(FieldError("reason", ProblemCode.VALUE_OUT_OF_RANGE))
        }
        if (errors.isNotEmpty()) throw ValidationException(errors)

        val request = ChangeRequest(
            id = input.id!!, clientId = user.id, coachId = block.coachId, blockId = block.id, workoutId = workout.id,
            plannedExerciseId = input.plannedExerciseId, originalExerciseId = input.originalExerciseId!!,
            proposedExerciseId = input.proposedExerciseId!!, reason = input.reason!!.trim(), status = PENDING, createdAt = clock.instant(),
        )
        requests.insert(request)
        return SavedChangeRequest(dto(request), true)
    }

    private fun dto(r: ChangeRequest) = ChangeRequestDto(
        id = r.id,
        workoutId = r.workoutId,
        plannedExerciseId = r.plannedExerciseId,
        originalExerciseId = r.originalExerciseId,
        proposedExerciseId = r.proposedExerciseId,
        proposedExerciseName = exercises.findByIdOrNull(r.proposedExerciseId)?.name.orEmpty(),
        reason = r.reason,
        status = r.status,
        createdAt = r.createdAt,
    )

    private fun notFound() = ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)

    companion object {
        const val PENDING = "PENDING"
        const val REASON_MAX = 500
    }
}
