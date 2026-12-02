package com.logit.backend.web

import com.logit.backend.common.config.LogItProperties
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController

/**
 * Landing page for emailed links when the app does not open them directly (001 FR-023a,
 * 001 contracts/deep-links.md, 002 contracts/invite-link.md). The token stays in the URL fragment
 * and is never sent here; the page copies it to the `logit://<kind>` link. Video links from exported
 * files (011 contracts/deep-links.md) carry the video id the same way.
 */
@RestController
class LandingController(private val properties: LogItProperties) {

    private class Kind(val title: String, val heading: String, val text: String)

    private val kinds = mapOf(
        "reset-password" to Kind(
            title = "Reset password",
            heading = "Reset your password",
            text = "Open the link in the LogIt app to set a new password.",
        ),
        "invite" to Kind(
            title = "Invite",
            heading = "Accept your invite",
            text = "Open the link in the LogIt app to accept the invite and activate your account.",
        ),
        "video" to Kind(
            title = "Video",
            heading = "Open the video",
            text = "Open the link in the LogIt app to watch the video.",
        ),
    )

    @GetMapping("/r/{kind}")
    fun landing(@PathVariable kind: String): ResponseEntity<String> {
        val page = kinds[kind] ?: return ResponseEntity.notFound().build()
        return HtmlPages.render(
            "web/landing.html",
            mapOf(
                "kind" to kind,
                "title" to page.title,
                "heading" to page.heading,
                "text" to page.text,
                "iosDownloadUrl" to properties.iosDownloadUrl,
                "androidDownloadUrl" to properties.androidDownloadUrl,
            ),
        )
    }
}
