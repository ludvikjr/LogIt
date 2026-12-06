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
    /** Exercise videos (010 research R1, R5). */
    val videos: Videos = Videos(),
) {
    /**
     * [dir] holds the video files and thumbnails; [secret] signs the playback URLs. A blank secret
     * makes the backend use a random key per run, so URLs stop working after a restart.
     */
    data class Videos(val dir: String = "videos", val secret: String = "", val maxBytes: Long = 100L * 1024 * 1024)

    /**
     * The current Privacy Policy: its [version] and the controller named in it with the contact for
     * privacy requests (001 research R13).
     */
    data class Legal(val version: String, val controller: String = "", val contactEmail: String = "")

    data class Android(val packageName: String = "", val certSha256: String = "")

    data class Apple(val appId: String = "")

    data class DevClient(val email: String = "", val password: String = "")

    val privacyUrl: String get() = "${publicBaseUrl.trimEnd('/')}/legal/privacy"
}
