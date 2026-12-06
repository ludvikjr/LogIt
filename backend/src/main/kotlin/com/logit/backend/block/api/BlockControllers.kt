package com.logit.backend.block.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.block.domain.BlockService
import com.logit.backend.block.domain.CoachClientAccess
import com.logit.backend.block.domain.MyPlanService
import com.logit.backend.block.domain.PlanStatusService
import com.logit.backend.block.persistence.ExerciseRepository
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * Endpoints of contracts/blocks-api.yaml. All are coach endpoints (role `COACH`, 002 research R11) and
 * scoped to the caller's active clients and the caller themself with own training (research R9).
 */
@RestController
class ExerciseController(private val exercises: ExerciseRepository) {

    /**
     * The whole library; the app searches and filters it locally (research R2). Clients read it too,
     * for swaps and change requests (006), so it is also served outside `/coach`.
     */
    @GetMapping("/api/v1/coach/exercises", "/api/v1/exercises")
    @Transactional(readOnly = true)
    fun all(): List<ExerciseDto> = exercises.findAllWithGroups().map(ExerciseDto::from)
}

@RestController
class ClientDetailController(
    private val access: CoachClientAccess,
    private val plans: PlanStatusService,
    private val myPlans: MyPlanService,
    private val progress: com.logit.backend.progress.domain.ClientProgressService,
    private val details: com.logit.backend.invite.domain.ClientDetailsReader,
) {

    @GetMapping("/api/v1/coach/clients/{clientId}")
    fun detail(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable clientId: UUID): ClientDetailDto {
        val client = access.client(session.user, clientId)
        return ClientDetailDto(
            client.id, client.firstName, client.lastName, client.id == session.user.id, plans.status(client.id), myPlans.thisWeek(client.id),
            pastBlocks = progress.finishedBlocks(client.id),
            details = details.read(client),
        )
    }
}

@RestController
class BlockController(private val blocks: BlockService) {

    @PostMapping("/api/v1/coach/clients/{clientId}/blocks")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable clientId: UUID,
        @RequestBody input: BlockInput,
    ): BlockDto = blocks.create(session.user, clientId, input)

    @GetMapping("/api/v1/coach/blocks/{blockId}")
    fun get(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable blockId: UUID): BlockDto =
        blocks.get(session.user, blockId)

    @PutMapping("/api/v1/coach/blocks/{blockId}")
    fun update(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable blockId: UUID,
        @RequestBody input: BlockInput,
    ): BlockDto = blocks.update(session.user, blockId, input)
}
