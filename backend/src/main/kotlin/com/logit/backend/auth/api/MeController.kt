package com.logit.backend.auth.api

import com.logit.backend.auth.domain.AuthenticatedSession
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Current user; the app validates its stored session with this on start (FR-004, FR-005). */
@RestController
@RequestMapping("/api/v1")
class MeController {

    @GetMapping("/me")
    fun me(@AuthenticationPrincipal session: AuthenticatedSession): CurrentUserDto = CurrentUserDto.from(session.user)
}
