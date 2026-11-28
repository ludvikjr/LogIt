package com.logit.backend.video.api

import com.jayway.jsonpath.JsonPath
import com.logit.backend.feedback.api.FeedbackTestSupport
import com.logit.backend.log.api.LogFixture
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.multipart
import org.springframework.test.web.servlet.post
import java.util.UUID

/** Helpers for the video tests (010 contracts/videos-api.yaml). */
abstract class VideoTestSupport : FeedbackTestSupport() {
    val videoBytes = ByteArray(1000) { (it % 251).toByte() }

    fun createVideo(token: String?, id: UUID = UUID.randomUUID(), set: Int = 2, duration: Int = 24): ResultActionsDsl =
        postJsonOrAnonymous("/api/v1/me/videos", token, """{"id":"$id","setNumber":$set,"durationSeconds":$duration}""")

    fun uploadVideo(token: String?, id: UUID): ResultActionsDsl =
        mockMvc.multipart(HttpMethod.PUT, "/api/v1/me/videos/$id/content") {
            token?.let { header("Authorization", "Bearer $it") }
            file(MockMultipartFile("video", "v.mp4", "video/mp4", videoBytes))
            file(MockMultipartFile("thumbnail", "t.jpg", "image/jpeg", byteArrayOf(1, 2, 3)))
        }

    fun deleteVideo(token: String?, id: UUID): ResultActionsDsl =
        mockMvc.delete("/api/v1/me/videos/$id") { token?.let { header("Authorization", "Bearer $it") } }

    /** An uploaded video of the fixture's client. */
    fun uploaded(f: LogFixture, set: Int = 2): UUID {
        val id = UUID.randomUUID()
        createVideo(f.clientToken, id, set).andExpect { status { isCreated() } }
        uploadVideo(f.clientToken, id).andExpect { status { isOk() } }
        return id
    }

    /** A log of the fixture's first workout whose first exercise has [videos]. */
    fun videoLog(f: LogFixture, videos: List<UUID>, comment: Boolean = false): UUID {
        val id = UUID.randomUUID()
        val list = videos.joinToString(",") { """{"id":"$it","setNumber":2}""" }
        val extra = ""","videos":[$list]""" + if (comment) ""","feedbackComment":"Depth?"""" else ""
        postLog(f.clientToken, f.workoutId, logJson(id, exercises = listOf(LoggedEx(f.planned[0], extra = extra)))).andExpect { status { isCreated() } }
        return id
    }

    fun streamUrl(json: String, path: String = "$.streamUrl"): String = JsonPath.read(json, path)

    private fun postJsonOrAnonymous(path: String, token: String?, json: String): ResultActionsDsl =
        mockMvc.post(path) { token?.let { header("Authorization", "Bearer $it") }; contentType = MediaType.APPLICATION_JSON; content = json }
}
