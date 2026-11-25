package com.logit.backend.auth.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.auth.domain.OwnTrainingService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RestController

/**
 * `PUT /api/v1/coach/own-training` (003 contracts/own-training-api.yaml). The coach endpoint rule
 * (002 research R11) requires the `COACH` role; the endpoint takes no account id, so it changes
 * only the caller.
 */
@RestController
class OwnTrainingController(private val ownTraining: OwnTrainingService) {

    @PutMapping("/api/v1/coach/own-training")
    fun enable(@AuthenticationPrincipal session: AuthenticatedSession): CurrentUserDto =
        CurrentUserDto.from(ownTraining.enable(session.user))
}
