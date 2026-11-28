package com.logit.backend.common.api

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.servlet.resource.NoResourceFoundException

/** Maps exceptions to RFC 9457 problem responses with a `code` (and `errors` for 422). */
@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(ApiException::class)
    fun handleApi(ex: ApiException): ResponseEntity<ProblemDetail> {
        val response = ResponseEntity.status(ex.status)
        ex.headers.forEach { (name, value) -> response.header(name, value) }
        return response.body(problem(ex.status, ex.code, ex.errors))
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadable(ex: HttpMessageNotReadableException): ResponseEntity<ProblemDetail> =
        ResponseEntity.badRequest().body(problem(HttpStatus.BAD_REQUEST, ProblemCode.MALFORMED_REQUEST))

    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNotFound(ex: NoResourceFoundException): ResponseEntity<ProblemDetail> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND))

    /** A video larger than `spring.servlet.multipart.max-file-size` (010 contracts/videos-api.yaml). */
    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun handleTooLarge(ex: MaxUploadSizeExceededException): ResponseEntity<ProblemDetail> =
        ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).body(problem(HttpStatus.CONTENT_TOO_LARGE, ProblemCode.VIDEO_TOO_LARGE))

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ResponseEntity<ProblemDetail> {
        // Only the exception type and message are logged; request bodies (passwords, tokens)
        // are never part of the log (FR-019).
        log.error("Unexpected error: {}", ex.javaClass.name, ex)
        return ResponseEntity.internalServerError()
            .body(problem(HttpStatus.INTERNAL_SERVER_ERROR, ProblemCode.INTERNAL_ERROR))
    }

    companion object {
        fun problem(status: HttpStatus, code: String, errors: List<FieldError> = emptyList()): ProblemDetail =
            ProblemDetail.forStatus(status).apply {
                setProperty("code", code)
                if (errors.isNotEmpty()) setProperty("errors", errors)
            }
    }
}
