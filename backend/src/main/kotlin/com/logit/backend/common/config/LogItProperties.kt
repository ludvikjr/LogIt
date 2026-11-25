package com.logit.backend.common.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.ZoneId

/** Application settings bound from `logit.*` (values come from environment variables). */
@ConfigurationProperties("logit")
data class LogItProperties(
    val publicBaseUrl: String,
    val mailFrom: String,
    val iosDownloadUrl: String = "",
    val androidDownloadUrl: String = "",
    val legal: Legal,
    val android: Android = Android(),
    val apple: Apple = Apple(),
    val devClient: DevClient = DevClient(),
    /** Zone of the calendar days of blocks (004 research R4). */
    val timeZone: ZoneId = ZoneId.of("Europe/Prague"),
) {
    data class Legal(val version: String)

    data class Android(val packageName: String = "", val certSha256: String = "")

    data class Apple(val appId: String = "")

    data class DevClient(val email: String = "", val password: String = "")

    val termsUrl: String get() = "${publicBaseUrl.trimEnd('/')}/legal/terms"
    val privacyUrl: String get() = "${publicBaseUrl.trimEnd('/')}/legal/privacy"
}
