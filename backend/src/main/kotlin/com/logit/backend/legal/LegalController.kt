package com.logit.backend.legal

import com.logit.backend.common.config.LogItProperties
import com.logit.backend.web.HtmlPages
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/** `GET /legal` response from contracts/auth-api.yaml. */
data class LegalDto(val version: String, val privacyUrl: String)

/** Current Privacy Policy (FR-010, FR-012, research R13); the app has no Terms of Use yet. */
@RestController
class LegalController(private val properties: LogItProperties) {

    @GetMapping("/api/v1/legal")
    fun legal() = LegalDto(properties.legal.version, properties.privacyUrl)

    @GetMapping("/legal/privacy")
    fun privacy(): ResponseEntity<String> = HtmlPages.render(
        "legal/privacy.html",
        mapOf(
            "version" to properties.legal.version,
            "controller" to properties.legal.controller,
            "contactEmail" to properties.legal.contactEmail,
        ),
    )
}
