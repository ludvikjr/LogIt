package com.logit.backend.video.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.auth.persistence.Role
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.block.domain.CoachClientAccess
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.feedback.persistence.WorkoutFeedbackRepository
import com.logit.backend.log.persistence.WorkoutLogExerciseRepository
import com.logit.backend.log.persistence.WorkoutLogRepository
import com.logit.backend.video.persistence.ExerciseVideoRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** Who opens a video link from an exported file (011 data-model.md `VideoLinkTarget`). */
data class VideoLinkTargetDto(val viewer: String, val logId: UUID, val reviewed: Boolean)

/**
 * Resolves `/r/video#id=…` links (011 FR-015, research R8, contracts/export-api.yaml): only the
 * client of the video and the coach of that active client get a target; anyone else, a deleted and
 * a not attached video get `404`. Grants no playback by itself.
 */
@RestController
class VideoLinkController(
    private val videos: ExerciseVideoRepository,
    private val logExercises: WorkoutLogExerciseRepository,
    private val logs: WorkoutLogRepository,
    private val feedback: WorkoutFeedbackRepository,
    private val access: CoachClientAccess,
) {
    @GetMapping("/api/v1/videos/{videoId}/link")
    @Transactional(readOnly = true)
    fun link(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable videoId: UUID): VideoLinkTargetDto {
        val video = videos.findByIdOrNull(videoId)?.takeIf { it.available } ?: throw notFound()
        val logExercise = video.logExerciseId?.let { logExercises.findByIdOrNull(it) } ?: throw notFound()
        val log = logs.findByIdOrNull(logExercise.logId) ?: throw notFound()
        val user = session.user
        val viewer = when {
            log.clientId == user.id -> "CLIENT"
            isCoachOf(user, log.clientId) -> "COACH"
            else -> throw notFound()
        }
        return VideoLinkTargetDto(viewer, log.id, feedback.findByLogId(log.id) != null)
    }

    private fun isCoachOf(user: UserAccount, clientId: UUID): Boolean =
        user.role == Role.COACH && runCatching { access.client(user, clientId) }.isSuccess

    private fun notFound() = ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)
}
