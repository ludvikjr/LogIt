package com.logit.backend.legal

import com.logit.backend.common.config.LogItProperties
import com.logit.backend.web.HtmlPages
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/** `GET /legal` response from contracts/auth-api.yaml. */
data class LegalDto(val version: String, val termsUrl: String, val privacyUrl: String)

/** Current Terms of Use and Privacy Policy (FR-010, FR-012, research R13). */
@RestController
class LegalController(private val properties: LogItProperties) {

    @GetMapping("/api/v1/legal")
    fun legal() = LegalDto(properties.legal.version, properties.termsUrl, properties.privacyUrl)

    @GetMapping("/legal/terms")
    fun terms(): ResponseEntity<String> = HtmlPages.render("legal/terms.html", mapOf("version" to properties.legal.version))

    @GetMapping("/legal/privacy")
    fun privacy(): ResponseEntity<String> = HtmlPages.render("legal/privacy.html", mapOf("version" to properties.legal.version))
}
