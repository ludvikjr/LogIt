package com.logit.backend.web

import org.springframework.core.io.ClassPathResource
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.util.HtmlUtils

/** Serves small HTML pages from `templates/` with `{{name}}` placeholders (HTML-escaped values). */
object HtmlPages {
    fun render(template: String, values: Map<String, String> = emptyMap()): ResponseEntity<String> {
        var html = ClassPathResource("templates/$template").inputStream.bufferedReader().use { it.readText() }
        values.forEach { (name, value) -> html = html.replace("{{$name}}", HtmlUtils.htmlEscape(value)) }
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(html)
    }
}
