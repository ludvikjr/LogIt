package com.logit.backend.progress.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.block.api.ClientBlockDto
import com.logit.backend.block.domain.CoachClientAccess
import com.logit.backend.block.domain.MyPlanService
import com.logit.backend.progress.domain.ActivityService
import com.logit.backend.progress.domain.ClientProgressService
import com.logit.backend.progress.domain.CoachProgressService
import com.logit.backend.progress.domain.ExerciseProgressService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** The caller's finished blocks and exercise progress (008 contracts/progress-api.yaml). */
@RestController
class MyProgressController(private val progress: ClientProgressService, private val exercises: ExerciseProgressService) {

    @GetMapping("/api/v1/me/progress")
    fun progress(@AuthenticationPrincipal session: AuthenticatedSession): ClientProgressDto = progress.progress(session.user)

    @GetMapping("/api/v1/me/exercises/{exerciseId}/progress")
    fun exercise(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable exerciseId: UUID,
        @RequestParam(required = false) plannedExerciseId: UUID?,
    ): ExerciseProgressDto = exercises.forClient(session.user, exerciseId, plannedExerciseId)
}

/** The coach's overview, activity, client progress and block history; role `COACH`. */
@RestController
class CoachProgressController(
    private val overview: CoachProgressService,
    private val activity: ActivityService,
    private val exercises: ExerciseProgressService,
    private val access: CoachClientAccess,
    private val plans: MyPlanService,
) {
    @GetMapping("/api/v1/coach/progress")
    fun progress(@AuthenticationPrincipal session: AuthenticatedSession): CoachProgressDto = overview.progress(session.user)

    @GetMapping("/api/v1/coach/activity")
    fun activity(@AuthenticationPrincipal session: AuthenticatedSession, @RequestParam(required = false) limit: Int?): ActivityDto =
        activity.activity(session.user, limit?.coerceIn(1, 500))

    @GetMapping("/api/v1/coach/clients/{clientId}/exercises/{exerciseId}/progress")
    fun exercise(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable clientId: UUID,
        @PathVariable exerciseId: UUID,
        @RequestParam(required = false) plannedExerciseId: UUID?,
    ): ExerciseProgressDto = exercises.forCoach(session.user, clientId, exerciseId, plannedExerciseId)

    @GetMapping("/api/v1/coach/blocks/{blockId}/history")
    fun history(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable blockId: UUID): ClientBlockDto =
        plans.history(access.block(session.user, blockId).first)
}
