package com.logit.backend.export.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.export.domain.ExportFileNames
import com.logit.backend.export.domain.ExportService
import org.springframework.http.CacheControl
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** Export of results for the coach (011 contracts/export-api.yaml); role `COACH`. */
@RestController
class ExportController(private val exports: ExportService) {

    @GetMapping("/api/v1/coach/exports/summary")
    fun summary(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @RequestParam(required = false) clientId: UUID?,
    ): ExportSummaryDto = exports.summary(session.user, clientId)

    @GetMapping("/api/v1/coach/exports/file")
    fun file(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @RequestParam(required = false) clientId: UUID?,
        @RequestParam(required = false) period: String?,
        @RequestParam(required = false) from: String?,
        @RequestParam(required = false) to: String?,
        @RequestParam(required = false) content: List<String>?,
        @RequestParam(required = false) format: String?,
    ): ResponseEntity<ByteArray> {
        val request = ExportRequestParser.parse(clientId, period, from, to, content, format)
        val file = exports.export(session.user, request)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(file.format.contentType))
            .header(HttpHeaders.CONTENT_DISPOSITION, ExportFileNames.contentDisposition(file.fileName))
            .cacheControl(CacheControl.noStore())
            .body(file.bytes)
    }
}
