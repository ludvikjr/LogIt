package com.logit.backend.profile.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.profile.domain.ProfileService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/** The profile of the caller (009 contracts/profile-api.yaml); no identifier is accepted (FR-011). */
@RestController
class ProfileController(private val profiles: ProfileService) {
    @GetMapping("/api/v1/me/profile")
    fun profile(@AuthenticationPrincipal session: AuthenticatedSession): ClientProfileDto = profiles.client(session.user)
}

/** The coach's profile with the totals of their clients (009 FR-004, FR-005); needs the coach role. */
@RestController
class CoachProfileController(private val profiles: ProfileService) {
    @GetMapping("/api/v1/coach/profile")
    fun profile(@AuthenticationPrincipal session: AuthenticatedSession): CoachProfileDto = profiles.coach(session.user)
}
