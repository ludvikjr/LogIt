package com.logit.backend.log.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.log.domain.ChangeRequestService
import com.logit.backend.log.domain.WorkoutLogService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * The caller's own logs and change requests (006 contracts/logging-api.yaml). Scoped to the caller
 * as client in the services (research R11); a retry with an existing id answers `200`.
 */
@RestController
class MyLogController(private val logs: WorkoutLogService, private val requests: ChangeRequestService) {

    @PostMapping("/api/v1/me/workouts/{workoutId}/logs")
    fun save(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable workoutId: UUID,
        @RequestBody input: WorkoutLogInput,
    ): ResponseEntity<WorkoutLogDto> = logs.saveAsClient(session.user, workoutId, input).let {
        ResponseEntity.status(if (it.created) HttpStatus.CREATED else HttpStatus.OK).body(it.log)
    }

    @GetMapping("/api/v1/me/logs/{logId}")
    fun get(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable logId: UUID): WorkoutLogDto =
        logs.getForClient(session.user, logId)

    @GetMapping("/api/v1/me/activity")
    fun activity(@AuthenticationPrincipal session: AuthenticatedSession): List<ActivityItemDto> = logs.activity(session.user)

    @PostMapping("/api/v1/me/change-requests")
    fun requestChange(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @RequestBody input: ChangeRequestInput,
    ): ResponseEntity<ChangeRequestDto> = requests.send(session.user, input).let {
        ResponseEntity.status(if (it.created) HttpStatus.CREATED else HttpStatus.OK).body(it.request)
    }
}

/** Logging by the coach for a client (UC04 1a) and reading a client's log; role `COACH`. */
@RestController
class CoachLogController(private val logs: WorkoutLogService) {

    @PostMapping("/api/v1/coach/clients/{clientId}/workouts/{workoutId}/logs")
    fun save(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable clientId: UUID,
        @PathVariable workoutId: UUID,
        @RequestBody input: WorkoutLogInput,
    ): ResponseEntity<WorkoutLogDto> = logs.saveAsCoach(session.user, clientId, workoutId, input).let {
        ResponseEntity.status(if (it.created) HttpStatus.CREATED else HttpStatus.OK).body(it.log)
    }

    @GetMapping("/api/v1/coach/logs/{logId}")
    fun get(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable logId: UUID): WorkoutLogDto =
        logs.getForCoach(session.user, logId)
}
