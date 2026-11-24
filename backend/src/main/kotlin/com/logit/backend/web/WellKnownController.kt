package com.logit.backend.web

import com.logit.backend.common.config.LogItProperties
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Association files that let Android App Links and iOS Universal Links open the app for
 * links under `/r/` (research R8, contracts/deep-links.md). Values come from environment variables.
 */
@RestController
class WellKnownController(private val properties: LogItProperties) {

    @GetMapping("/.well-known/assetlinks.json", produces = [MediaType.APPLICATION_JSON_VALUE])
    fun assetLinks(): List<Map<String, Any>> {
        val android = properties.android
        if (android.packageName.isBlank() || android.certSha256.isBlank()) return emptyList()
        return listOf(
            mapOf(
                "relation" to listOf("delegate_permission/common.handle_all_urls"),
                "target" to mapOf(
                    "namespace" to "android_app",
                    "package_name" to android.packageName,
                    "sha256_cert_fingerprints" to android.certSha256.split(',').map { it.trim() },
                ),
            ),
        )
    }

    @GetMapping("/.well-known/apple-app-site-association", produces = [MediaType.APPLICATION_JSON_VALUE])
    fun appleAppSiteAssociation(): Map<String, Any> {
        val appId = properties.apple.appId
        val details = if (appId.isBlank()) {
            emptyList()
        } else {
            listOf(mapOf("appIDs" to listOf(appId), "components" to listOf(mapOf("/" to "/r/*"))))
        }
        return mapOf("applinks" to mapOf("details" to details))
    }
}
