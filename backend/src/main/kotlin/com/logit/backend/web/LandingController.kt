package com.logit.backend.web

import com.logit.backend.common.config.LogItProperties
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Landing page for the emailed reset link when the app does not open it directly
 * (FR-023a, contracts/deep-links.md). The token stays in the URL fragment and is never sent here.
 */
@RestController
class ResetLandingController(private val properties: LogItProperties) {

    @GetMapping("/r/reset-password")
    fun resetPassword(): ResponseEntity<String> = HtmlPages.render(
        "web/reset-password.html",
        mapOf(
            "iosDownloadUrl" to properties.iosDownloadUrl,
            "androidDownloadUrl" to properties.androidDownloadUrl,
        ),
    )
}
