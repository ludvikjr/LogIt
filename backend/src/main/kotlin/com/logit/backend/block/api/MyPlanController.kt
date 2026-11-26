package com.logit.backend.block.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.block.domain.MyPlanService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * Endpoints of 005 contracts/plan-api.yaml: the caller's own plan as a client. They need a session
 * and no role; [MyPlanService] scopes every query to the caller (005 research R1).
 */
@RestController
class MyPlanController(private val plans: MyPlanService) {

    @GetMapping("/api/v1/me/plan")
    fun plan(@AuthenticationPrincipal session: AuthenticatedSession): PlanDto = plans.plan(session.user)

    @GetMapping("/api/v1/me/blocks/{blockId}")
    fun block(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable blockId: UUID): ClientBlockDto =
        plans.block(session.user, blockId)

    @GetMapping("/api/v1/me/workouts/{workoutId}")
    fun workout(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable workoutId: UUID): ClientWorkoutDto =
        plans.workout(session.user, workoutId)
}
